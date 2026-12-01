package io.appfactory.shelfmind.ui.screens

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.domain.ExportCodec
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.ExpiryScheduler
import io.appfactory.shelfmind.platform.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface PreferenceChange {
    data class Alerts(val enabled: Boolean) : PreferenceChange

    data class AlertHour(val hour: Int) : PreferenceChange

    data class LeadDays(val days: Int) : PreferenceChange

    data class DynamicColor(val enabled: Boolean) : PreferenceChange

    data class Haptics(val enabled: Boolean) : PreferenceChange
}

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settings = container.settings.settings
    val learnedBarcodes = container.barcodeRepository.learnedBarcodes
    val learnedCount = container.barcodeRepository.learnedCount
    val message = MutableStateFlow<String?>(null)

    fun onPreference(change: PreferenceChange) = viewModelScope.launch {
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
        }
    }

    suspend fun exportBackup(isCsv: Boolean): String {
        val snap = container.backupRepository.snapshot()
        return withContext(Dispatchers.Default) {
            if (isCsv) ExportCodec.toCsv(snap.items) else ExportCodec.toJson(snap)
        }
    }

    fun importBackup(text: String, isCsv: Boolean = ExportCodec.isCsvContent(text)) = viewModelScope.launch {
        if (text.isBlank()) {
            message.value = "Could not read that backup file"
            return@launch
        }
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
        message.value = count.fold({ "Imported $it item(s)" }, { "Could not read that backup file" })
    }

    fun sendTestAlert() = viewModelScope.launch {
        val items = container.repository.activeSnapshot()
        val posted = NotificationHelper.postPreviewAlert(container.appContext, items)
        message.value =
            if (posted) {
                "Sent interactive expiry alert — check your notification shade"
            } else {
                "Enable notification permission to preview alerts"
            }
    }

    fun forgetBarcode(barcode: String) = viewModelScope.launch {
        container.barcodeRepository.forget(barcode)
        message.value = "Forgot saved barcode $barcode"
    }

    fun signIn(activity: Activity?) = viewModelScope.launch {
        val result = container.auth.signIn(activity)
        message.value = result.fold({ "Signed in as ${it.displayName}" }, { "Sign-in unavailable: ${it.message}" })
    }

    fun signOut() = viewModelScope.launch { container.auth.signOut() }

    fun setTier(pro: Boolean) = viewModelScope.launch {
        container.entitlements.setPreviewTier(if (pro) AppTier.PRO else AppTier.FREE)
    }

    fun consumeMessage() {
        message.value = null
    }
}
