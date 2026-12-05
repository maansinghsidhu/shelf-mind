package io.appfactory.shelfmind.ui.screens

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.data.AppThemeMode
import io.appfactory.shelfmind.domain.ExportCodec
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.DeleteAccountResult
import io.appfactory.shelfmind.platform.ExpiryScheduler
import io.appfactory.shelfmind.platform.LocalizedStrings
import io.appfactory.shelfmind.platform.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException

sealed interface PreferenceChange {
    data class Alerts(val enabled: Boolean) : PreferenceChange

    data class AlertHour(val hour: Int) : PreferenceChange

    data class LeadDays(val days: Int) : PreferenceChange

    data class DynamicColor(val enabled: Boolean) : PreferenceChange

    data class Haptics(val enabled: Boolean) : PreferenceChange

    data class ThemeMode(val mode: AppThemeMode) : PreferenceChange

    data class DefaultZone(val zone: StorageZone) : PreferenceChange
}

enum class SettingsAccountAction {
    SYNC_NOW,
    SIGN_OUT,
    DELETE_ACCOUNT,
    CLEAR_CACHE,
}

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settings = container.settings.settings
    val learnedBarcodes = container.barcodeRepository.learnedBarcodes
    val learnedCount = container.barcodeRepository.learnedCount
    val accountState = container.auth.accountState
    val authCapabilities = container.auth.capabilities
    val syncState = container.cloudSync.syncState
    val tier = container.entitlements.tier
    val entitlementSource = container.entitlements.source

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private val _reauthRequired = MutableStateFlow<DeleteAccountResult.RequiresRecentLogin?>(null)
    val reauthRequired: StateFlow<DeleteAccountResult.RequiresRecentLogin?> = _reauthRequired.asStateFlow()

    fun onPreference(change: PreferenceChange) = viewModelScope.launch {
        applyPreferenceChange(container, change)
    }

    suspend fun exportBackup(isCsv: Boolean): String {
        val snap = container.backupRepository.snapshot()
        return withContext(Dispatchers.Default) {
            if (isCsv) ExportCodec.toCsv(snap.items) else ExportCodec.toJson(snap)
        }
    }

    fun importBackup(text: String, isCsv: Boolean = ExportCodec.isCsvContent(text)) = viewModelScope.launch {
        _message.value = performBackupImport(container, text, isCsv)
    }

    fun exportBackupToUri(context: Context, uri: Uri, isCsv: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val localized = LocalizedStrings.localizedContext(appContext)
            val ok =
                try {
                    val text = exportBackup(isCsv)
                    withContext(Dispatchers.IO) {
                        val stream =
                            appContext.contentResolver.openOutputStream(uri)
                                ?: throw IOException("Unable to open output stream")
                        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                    }
                    true
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    false
                }
            _message.value =
                localized.getString(
                    if (ok) {
                        if (isCsv) R.string.settings_msg_exported_csv else R.string.settings_msg_exported_json
                    } else {
                        R.string.settings_msg_export_failed
                    },
                )
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val localized = LocalizedStrings.localizedContext(appContext)
            val text =
                try {
                    withContext(Dispatchers.IO) {
                        val stream =
                            appContext.contentResolver.openInputStream(uri)
                                ?: throw IOException("Unable to open input stream")
                        stream.use { input ->
                            val out = ByteArrayOutputStream()
                            val buffer = ByteArray(IO_BUFFER_BYTES)
                            var total = 0
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                total += read
                                if (total > MAX_IMPORT_BYTES) throw IOException("Backup exceeds 8 MiB limit")
                                out.write(buffer, 0, read)
                            }
                            out.toString(Charsets.UTF_8.name())
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    null
                }
            if (text == null) {
                _message.value = localized.getString(R.string.settings_msg_read_backup_failed)
            } else {
                val isCsv =
                    ExportCodec.isCsvContent(text) ||
                        uri.lastPathSegment?.endsWith(".csv", ignoreCase = true) == true
                _message.value = performBackupImport(container, text, isCsv)
            }
        }
    }

    private companion object {
        const val IO_BUFFER_BYTES = 8_192
        const val MAX_IMPORT_BYTES = 8 * 1024 * 1024
    }

    fun sendTestAlert() = viewModelScope.launch {
        val items = container.repository.activeSnapshot()
        val posted = NotificationHelper.postPreviewAlert(container.appContext, items)
        val localized = LocalizedStrings.localizedContext(container.appContext)
        _message.value =
            localized.getString(
                if (posted) R.string.settings_msg_test_alert_sent else R.string.settings_msg_test_alert_permission,
            )
    }

    fun forgetBarcode(barcode: String) = viewModelScope.launch {
        container.barcodeRepository.forget(barcode)
        val localized = LocalizedStrings.localizedContext(container.appContext)
        _message.value = localized.getString(R.string.settings_msg_forgot_barcode_format, barcode)
    }

    fun performAccountAction(action: SettingsAccountAction) = viewModelScope.launch {
        when (action) {
            SettingsAccountAction.SYNC_NOW -> executeSyncNow(container, _message)
            SettingsAccountAction.SIGN_OUT -> executeSignOut(container, _message)
            SettingsAccountAction.DELETE_ACCOUNT ->
                executeAccountDeletion(container, _isDeletingAccount, _message, _reauthRequired)
            SettingsAccountAction.CLEAR_CACHE -> executeCacheClear(container, _message)
        }
    }

    fun setTier(pro: Boolean) = viewModelScope.launch {
        container.entitlements.setPreviewTier(if (pro) AppTier.PRO else AppTier.FREE)
    }

    fun consumeMessage(clearReauth: Boolean = false) {
        _message.value = null
        if (clearReauth) {
            _reauthRequired.value = null
        }
    }
}

private suspend fun applyPreferenceChange(container: AppContainer, change: PreferenceChange) {
    when (change) {
        is PreferenceChange.Alerts -> {
            container.settings.setAlertsEnabled(change.enabled)
            val current = container.settings.settings.first()
            ExpiryScheduler.apply(container.appContext, change.enabled, current.alertHour, reconfigure = true)
        }
        is PreferenceChange.AlertHour -> {
            container.settings.setAlertHour(change.hour)
            val current = container.settings.settings.first()
            ExpiryScheduler.apply(container.appContext, current.alertsEnabled, change.hour, reconfigure = true)
        }
        is PreferenceChange.LeadDays -> container.settings.setLeadDays(change.days)
        is PreferenceChange.DynamicColor -> container.settings.setDynamicColor(change.enabled)
        is PreferenceChange.Haptics -> container.settings.setHaptics(change.enabled)
        is PreferenceChange.ThemeMode -> container.settings.setThemeMode(change.mode)
        is PreferenceChange.DefaultZone -> container.settings.setDefaultZone(change.zone)
    }
}

private suspend fun performBackupImport(container: AppContainer, text: String, isCsv: Boolean): String {
    val localized = LocalizedStrings.localizedContext(container.appContext)
    if (text.isBlank()) return localized.getString(R.string.settings_msg_read_backup_failed)
    val count =
        runCatching {
            if (isCsv) {
                val parsed = withContext(Dispatchers.Default) { ExportCodec.fromCsv(text) }
                container.backupRepository.importCsvItems(parsed)
            } else {
                val snap = withContext(Dispatchers.Default) { ExportCodec.fromJson(text) }
                container.backupRepository.importSnapshot(snap)
            }
        }
    return count.fold(
        { localized.getString(R.string.settings_msg_imported_format, it) },
        { localized.getString(R.string.settings_msg_read_backup_failed) },
    )
}

private suspend fun executeSyncNow(container: AppContainer, messageFlow: MutableStateFlow<String?>) {
    val localized = LocalizedStrings.localizedContext(container.appContext)
    val account = container.auth.accountState.value
    val uid = (account as? AccountState.SignedIn)?.uid
    if (uid.isNullOrBlank()) {
        messageFlow.value = localized.getString(R.string.settings_msg_sign_in_to_sync)
        return
    }
    val res = container.cloudSync.syncNow(uid)
    messageFlow.value =
        res.fold(
            onSuccess = { state -> state.message ?: localized.getString(R.string.settings_msg_cloud_up_to_date) },
            onFailure = { err -> err.message ?: localized.getString(R.string.settings_msg_cloud_sync_failed) },
        )
}

private suspend fun executeSignOut(container: AppContainer, messageFlow: MutableStateFlow<String?>) {
    val localized = LocalizedStrings.localizedContext(container.appContext)
    container.auth.signOut()
    container.cloudSync.resetLocalSyncMetadata()
    messageFlow.value = localized.getString(R.string.settings_msg_signed_out)
}

private suspend fun executeAccountDeletion(
    container: AppContainer,
    deletingFlow: MutableStateFlow<Boolean>,
    messageFlow: MutableStateFlow<String?>,
    reauthFlow: MutableStateFlow<DeleteAccountResult.RequiresRecentLogin?>,
) {
    if (deletingFlow.value) return
    val localized = LocalizedStrings.localizedContext(container.appContext)
    deletingFlow.value = true
    val result =
        container.auth.deleteAccount { uid ->
            container.cloudSync.deleteUserCloudData(uid)
        }
    deletingFlow.value = false
    when (result) {
        DeleteAccountResult.Success -> {
            container.cloudSync.resetLocalSyncMetadata()
            messageFlow.value = localized.getString(R.string.auth_msg_account_deleted)
        }
        is DeleteAccountResult.RequiresRecentLogin -> reauthFlow.value = result
        is DeleteAccountResult.Failure -> messageFlow.value = result.message
    }
}

private suspend fun executeCacheClear(container: AppContainer, messageFlow: MutableStateFlow<String?>) {
    val localized = LocalizedStrings.localizedContext(container.appContext)
    val freed = container.clearTemporaryCache()
    val kb = (freed / 1024L).coerceAtLeast(0L)
    messageFlow.value =
        if (kb > 0L) {
            localized.getString(R.string.settings_msg_cache_cleared_kb_format, kb)
        } else {
            localized.getString(R.string.settings_msg_cache_cleared)
        }
}
