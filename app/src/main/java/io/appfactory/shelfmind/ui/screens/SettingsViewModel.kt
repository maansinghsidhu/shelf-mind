package io.appfactory.shelfmind.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.data.AppThemeMode
import io.appfactory.shelfmind.domain.ExportCodec
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.DeleteAccountResult
import io.appfactory.shelfmind.platform.ExpiryScheduler
import io.appfactory.shelfmind.platform.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    fun sendTestAlert() = viewModelScope.launch {
        val items = container.repository.activeSnapshot()
        val posted = NotificationHelper.postPreviewAlert(container.appContext, items)
        _message.value =
            if (posted) {
                "Sent interactive expiry alert — check your notification shade"
            } else {
                "Enable notification permission to preview alerts"
            }
    }

    fun forgetBarcode(barcode: String) = viewModelScope.launch {
        container.barcodeRepository.forget(barcode)
        _message.value = "Forgot saved barcode $barcode"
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
    if (text.isBlank()) return "Could not read that backup file"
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
    return count.fold({ "Imported $it item(s)" }, { "Could not read that backup file" })
}

private suspend fun executeSyncNow(container: AppContainer, messageFlow: MutableStateFlow<String?>) {
    val account = container.auth.accountState.value
    val uid = (account as? AccountState.SignedIn)?.uid
    if (uid.isNullOrBlank()) {
        messageFlow.value = "Sign in to sync your pantry across devices"
        return
    }
    val res = container.cloudSync.syncNow(uid)
    messageFlow.value =
        res.fold(
            onSuccess = { state -> state.message ?: "Cloud backup up to date" },
            onFailure = { err -> err.message ?: "Cloud sync couldn't finish right now" },
        )
}

private suspend fun executeSignOut(container: AppContainer, messageFlow: MutableStateFlow<String?>) {
    container.auth.signOut()
    container.cloudSync.resetLocalSyncMetadata()
    messageFlow.value = "Signed out. Your local pantry stays safe offline."
}

private suspend fun executeAccountDeletion(
    container: AppContainer,
    deletingFlow: MutableStateFlow<Boolean>,
    messageFlow: MutableStateFlow<String?>,
    reauthFlow: MutableStateFlow<DeleteAccountResult.RequiresRecentLogin?>,
) {
    if (deletingFlow.value) return
    deletingFlow.value = true
    val result =
        container.auth.deleteAccount { uid ->
            container.cloudSync.deleteUserCloudData(uid)
        }
    deletingFlow.value = false
    when (result) {
        DeleteAccountResult.Success -> {
            container.cloudSync.resetLocalSyncMetadata()
            messageFlow.value = "Account and cloud data permanently deleted. Local pantry stays offline."
        }
        is DeleteAccountResult.RequiresRecentLogin -> reauthFlow.value = result
        is DeleteAccountResult.Failure -> messageFlow.value = result.message
    }
}

private suspend fun executeCacheClear(container: AppContainer, messageFlow: MutableStateFlow<String?>) {
    val freed = container.clearTemporaryCache()
    val kb = (freed / 1024L).coerceAtLeast(0L)
    messageFlow.value =
        if (kb > 0L) {
            "Cleared $kb KB of temporary cache; pantry records untouched"
        } else {
            "Cache cleared; pantry records untouched"
        }
}
