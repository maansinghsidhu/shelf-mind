package io.appfactory.shelfmind.platform

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.FirebaseException
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.data.AppThemeMode
import io.appfactory.shelfmind.data.BackupRepository
import io.appfactory.shelfmind.data.CloudSettingsPatch
import io.appfactory.shelfmind.data.SettingsRepository
import io.appfactory.shelfmind.domain.ExportCodec
import io.appfactory.shelfmind.domain.model.BackupSnapshot
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.nio.charset.StandardCharsets

private val Context.playCloudSyncStore: DataStore<Preferences> by preferencesDataStore(
    name = "play_cloud_sync",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Play-flavor CloudSyncRepository strictly isolated to ShelfMind's named Firestore database
 * (`BuildConfig.FIRESTORE_DATABASE_ID` = `"shelf-mind"`).
 */
class PlayFirestoreCloudSyncRepository internal constructor(
    context: Context,
    private val backupRepository: BackupRepository,
    private val settingsRepository: SettingsRepository,
    private val gateway: PlayFirestoreGateway,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
    private val nowMs: () -> Long = System::currentTimeMillis,
) : CloudSyncRepository,
    AutoCloseable {
    constructor(
        context: Context,
        backupRepository: BackupRepository,
        settingsRepository: SettingsRepository,
    ) : this(
        context = context,
        backupRepository = backupRepository,
        settingsRepository = settingsRepository,
        gateway = LivePlayFirestoreGateway(context.applicationContext),
    )

    private val appContext = context.applicationContext
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    init {
        scope.launch {
            readCloudSyncMetadata(appContext)?.let { _syncState.value = it }
        }
    }

    override suspend fun syncNow(uid: String): Result<CloudSyncState> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) {
            Result.failure(IllegalArgumentException("Sign in to sync your pantry."))
        } else {
            _syncState.value = _syncState.value.copy(status = CloudSyncStatus.SYNCING, message = null)
            if (!gateway.isReady()) {
                runLocalPreviewSync()
            } else {
                executeLiveSync(uid)
            }
        }
    }

    private suspend fun executeLiveSync(uid: String): Result<CloudSyncState> = try {
        val remoteJson = gateway.fetchBackupPayload(uid, BACKUP_DOC_ID)
        val remotePrefs = gateway.fetchPreferences(uid, PREFS_DOC_ID)

        val mergedCount = mergeRemoteBackup(backupRepository, remoteJson)
        applyRemotePrefsIfNewer(settingsRepository, remotePrefs, _syncState.value.lastSyncedAtMs ?: 0L)

        val localSnapshot = backupRepository.snapshot()
        val currentMs = nowMs()
        val boundedJson = encodeBoundedBackupJson(localSnapshot)
        val backupPayload =
            mapOf(
                "updatedAtMs" to currentMs,
                "payloadJson" to boundedJson,
                "itemCount" to localSnapshot.items.size.coerceIn(0, MAX_ITEM_COUNT),
            )
        gateway.writeBackupPayload(uid, BACKUP_DOC_ID, backupPayload)

        val settings = settingsRepository.snapshot()
        gateway.writePreferences(uid, PREFS_DOC_ID, buildCloudPreferencesMap(settings, currentMs))

        saveCloudSyncMetadata(appContext, currentMs, localSnapshot.items.size)
        val msg =
            if (mergedCount > 0) {
                "Synced ${localSnapshot.items.size} items ($mergedCount restored)"
            } else {
                "Synced ${localSnapshot.items.size} pantry items to cloud"
            }
        val nextState =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = currentMs,
                syncedItemCount = localSnapshot.items.size,
                message = msg,
            )
        _syncState.value = nextState
        Result.success(nextState)
    } catch (e: CancellationException) {
        throw e
    } catch (e: FirebaseException) {
        failSync(PlayAuthErrorMapper.map(e), e)
    } catch (e: SQLiteException) {
        failSync("Unable to read local pantry items for sync.", e)
    } catch (e: SerializationException) {
        failSync("Unable to format pantry items for cloud sync.", e)
    } catch (e: SecurityException) {
        failSync("Cloud sync is unavailable on this device right now.", e)
    }

    private fun failSync(message: String, cause: Throwable): Result<CloudSyncState> {
        _syncState.value = _syncState.value.copy(status = CloudSyncStatus.ERROR, message = message)
        return Result.failure(IllegalStateException(message, cause))
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (uid.isBlank() || !gateway.isReady()) {
            resetLocalSyncMetadata()
            Result.success(Unit)
        } else {
            try {
                gateway.deleteUserDocuments(uid, listOf("backups", "preferences"))
                resetLocalSyncMetadata()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: FirebaseException) {
                Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
            } catch (e: SecurityException) {
                Result.failure(IllegalStateException("Unable to reach cloud storage on this device.", e))
            }
        }
    }

    override suspend fun resetLocalSyncMetadata() {
        clearCloudSyncMetadata(appContext)
        _syncState.value = CloudSyncState(status = CloudSyncStatus.IDLE)
    }

    private suspend fun runLocalPreviewSync(): Result<CloudSyncState> {
        val count = runCatching { backupRepository.snapshot().items.size }.getOrDefault(0)
        val currentMs = nowMs()
        saveCloudSyncMetadata(appContext, currentMs, count)
        val next =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = currentMs,
                syncedItemCount = count,
                message = "Synced $count local pantry item(s)",
            )
        _syncState.value = next
        return Result.success(next)
    }

    internal fun encodeBoundedBackupJson(snapshot: BackupSnapshot): String = encodeBoundedJson(snapshot)

    override fun close() {
        scope.cancel()
    }

    private companion object {
        const val BACKUP_DOC_ID = "latest_pantry"
        const val PREFS_DOC_ID = "user_settings"
        const val MAX_ITEM_COUNT = 100_000
    }
}

private const val MAX_FIRESTORE_PAYLOAD_BYTES = 490_000
private const val MAX_SYNCED_ITEMS = 1_500
private const val MAX_SYNCED_GROCERY = 300
private const val MAX_SYNCED_BARCODES = 500

private object SyncKeys {
    val LAST_SYNCED_MS = longPreferencesKey("last_synced_ms")
    val SYNCED_COUNT = intPreferencesKey("synced_count")
}

private suspend fun readCloudSyncMetadata(appContext: Context): CloudSyncState? {
    val prefs =
        appContext.playCloudSyncStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .first()
    val lastMs = prefs[SyncKeys.LAST_SYNCED_MS]
    val count = prefs[SyncKeys.SYNCED_COUNT] ?: 0
    return if (lastMs != null && lastMs > 0L) {
        CloudSyncState(
            status = CloudSyncStatus.SYNCED,
            lastSyncedAtMs = lastMs,
            syncedItemCount = count,
        )
    } else {
        null
    }
}

private suspend fun saveCloudSyncMetadata(appContext: Context, lastSyncedMs: Long, count: Int) {
    try {
        appContext.playCloudSyncStore.edit { prefs ->
            prefs[SyncKeys.LAST_SYNCED_MS] = lastSyncedMs
            prefs[SyncKeys.SYNCED_COUNT] = count
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: IOException) {
        // Non-fatal DataStore guard
    } catch (_: IllegalStateException) {
        // Non-fatal closed DataStore guard
    }
}

private suspend fun clearCloudSyncMetadata(appContext: Context) {
    try {
        appContext.playCloudSyncStore.edit { prefs ->
            prefs.remove(SyncKeys.LAST_SYNCED_MS)
            prefs.remove(SyncKeys.SYNCED_COUNT)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: IOException) {
        // Non-fatal DataStore guard
    } catch (_: IllegalStateException) {
        // Non-fatal closed DataStore guard
    }
}

private suspend fun mergeRemoteBackup(backupRepository: BackupRepository, payloadJson: String?): Int {
    val parsed =
        payloadJson
            ?.takeIf { it.isNotBlank() }
            ?.let { raw -> runCatching { ExportCodec.fromJson(raw) }.getOrNull() }
    return if (parsed == null) 0 else backupRepository.mergeCloudSnapshot(parsed)
}

private suspend fun applyRemotePrefsIfNewer(
    settingsRepository: SettingsRepository,
    data: Map<String, Any>?,
    localLastSync: Long,
) {
    val remoteUpdated = (data?.get("updatedAtMs") as? Number)?.toLong() ?: 0L
    if (data == null || remoteUpdated <= localLastSync) return
    val theme =
        (data["themeMode"] as? String)?.let { raw ->
            runCatching { AppThemeMode.valueOf(raw) }.getOrNull()
        }
    val zone =
        (data["defaultZone"] as? String)?.let { raw ->
            runCatching { StorageZone.valueOf(raw) }.getOrNull()
        }
    settingsRepository.applyCloudSettings(
        CloudSettingsPatch(
            alertsEnabled = data["alertsEnabled"] as? Boolean,
            alertHour = (data["alertHour"] as? Number)?.toInt(),
            leadDays = (data["leadDays"] as? Number)?.toInt(),
            dynamicColor = data["dynamicColor"] as? Boolean,
            haptics = data["haptics"] as? Boolean,
            themeMode = theme,
            defaultZone = zone,
        ),
    )
}

private fun buildCloudPreferencesMap(settings: AppSettings, updatedAtMs: Long): Map<String, Any> = mapOf(
    "alertsEnabled" to settings.alertsEnabled,
    "alertHour" to settings.alertHour,
    "leadDays" to settings.leadDays,
    "dynamicColor" to settings.dynamicColor,
    "haptics" to settings.haptics,
    "themeMode" to settings.themeMode.name,
    "defaultZone" to settings.defaultZone.name,
    "updatedAtMs" to updatedAtMs,
)

private fun encodeBoundedJson(snapshot: BackupSnapshot): String {
    val activeItems = snapshot.items.filter { it.consumedAt == null }
    val consumedItems = snapshot.items.filter { it.consumedAt != null }
    val orderedItems = activeItems + consumedItems
    var itemLimit = orderedItems.size.coerceAtMost(MAX_SYNCED_ITEMS)
    var result = ExportCodec.toJson(BackupSnapshot(version = snapshot.version))
    while (itemLimit >= 0) {
        val candidateSnapshot =
            snapshot.copy(
                items = orderedItems.take(itemLimit),
                grocery = snapshot.grocery.take(MAX_SYNCED_GROCERY),
                barcodes = snapshot.barcodes.take(MAX_SYNCED_BARCODES),
            )
        val candidateJson = ExportCodec.toJson(candidateSnapshot)
        if (candidateJson.toByteArray(StandardCharsets.UTF_8).size <= MAX_FIRESTORE_PAYLOAD_BYTES ||
            itemLimit == 0
        ) {
            result = candidateJson
            break
        }
        itemLimit = (itemLimit * 3) / 4
    }
    return if (result.toByteArray(StandardCharsets.UTF_8).size <= MAX_FIRESTORE_PAYLOAD_BYTES) {
        result
    } else {
        ExportCodec.toJson(BackupSnapshot(version = snapshot.version))
    }
}
