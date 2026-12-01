package io.appfactory.shelfmind.platform

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.appfactory.shelfmind.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private val Context.entitlementDataStore by preferencesDataStore(
    name = "entitlements",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Local DataStore-backed EntitlementRepository for pre-Play-Console builds and FOSS builds.
 * Lets users and QA toggle between FREE and PRO_PREVIEW at runtime with zero billing dependency.
 */
class LocalPreviewEntitlementRepository(
    private val context: Context,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : EntitlementRepository {
    private val tierKey = stringPreferencesKey("preview_tier")
    private val persistMutex = Mutex()
    private val stateLock = Any()

    @Volatile
    private var hasExplicitOverride = false
    private val _tier = MutableStateFlow(AppTier.FREE)
    private val _source = MutableStateFlow(EntitlementSource.DEFAULT_FREE)

    override val tier: StateFlow<AppTier> = _tier.asStateFlow()
    override val source: StateFlow<EntitlementSource> = _source.asStateFlow()
    override val isBillingLive: Boolean = BuildConfig.BILLING_ENABLED

    init {
        scope.launch { restoreInitialTier() }
    }

    override suspend fun setPreviewTier(tier: AppTier) {
        hasExplicitOverride = true
        synchronized(stateLock) {
            applyTier(tier)
        }
        persistMutex.withLock {
            withContext(Dispatchers.IO) {
                context.entitlementDataStore.edit { prefs ->
                    prefs[tierKey] = tier.name
                }
            }
        }
    }

    override suspend fun refreshEntitlements() {
        val parsed = readSavedTier()
        synchronized(stateLock) {
            applyTier(parsed)
        }
    }

    override suspend fun restorePurchases(): Result<AppTier> {
        refreshEntitlements()
        return Result.success(_tier.value)
    }

    fun close() {
        scope.cancel()
    }

    private suspend fun restoreInitialTier() {
        if (hasExplicitOverride) return
        val parsed = readSavedTier()
        synchronized(stateLock) {
            if (!hasExplicitOverride) {
                applyTier(parsed)
            }
        }
    }

    private suspend fun readSavedTier(): AppTier = withContext(Dispatchers.IO) {
        val saved = context.entitlementDataStore.data.first()[tierKey]
        runCatching { AppTier.valueOf(saved ?: AppTier.FREE.name) }.getOrDefault(AppTier.FREE)
    }

    private fun applyTier(newTier: AppTier) {
        _tier.value = newTier
        _source.value =
            if (newTier == AppTier.PRO) {
                EntitlementSource.LOCAL_PREVIEW_UNLOCK
            } else {
                EntitlementSource.DEFAULT_FREE
            }
    }
}
