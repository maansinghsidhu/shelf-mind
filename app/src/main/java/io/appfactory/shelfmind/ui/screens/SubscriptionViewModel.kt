package io.appfactory.shelfmind.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.BillingPlan
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.platform.EntitlementSource
import io.appfactory.shelfmind.platform.LocalizedStrings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubscriptionUiState(
    val tier: AppTier = AppTier.FREE,
    val source: EntitlementSource = EntitlementSource.DEFAULT_FREE,
    val isBillingLive: Boolean = false,
    val isFoss: Boolean = DistributionInfo.IS_FOSS,
    val selectedPlan: BillingPlan = BillingPlan.YEARLY,
    val isProcessing: Boolean = false,
    val statusMessage: String? = null,
)

class SubscriptionViewModel(private val container: AppContainer) : ViewModel() {
    private val _uiState =
        MutableStateFlow(
            SubscriptionUiState(
                tier = container.entitlements.tier.value,
                source = container.entitlements.source.value,
                isBillingLive = container.entitlements.isBillingLive,
            ),
        )
    val uiState: StateFlow<SubscriptionUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            container.entitlements.tier.collect { currentTier ->
                _uiState.update { it.copy(tier = currentTier) }
            }
        }
        viewModelScope.launch {
            container.entitlements.source.collect { currentSource ->
                _uiState.update { it.copy(source = currentSource) }
            }
        }
    }

    fun selectPlan(plan: BillingPlan) {
        _uiState.update { it.copy(selectedPlan = plan) }
    }

    fun requestUpgrade() {
        val state = _uiState.value
        val localized = LocalizedStrings.localizedContext(container.appContext)
        val msg =
            when {
                state.tier == AppTier.PRO ->
                    localized.getString(R.string.sub_msg_already_pro)
                state.isFoss ->
                    localized.getString(R.string.sub_msg_foss_preview)
                state.isBillingLive ->
                    localized.getString(
                        R.string.sub_msg_checkout_starting_format,
                        localized.getString(state.selectedPlan.titleRes),
                    )
                else ->
                    localized.getString(R.string.sub_msg_checkout_soon)
            }
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun restorePurchases() {
        if (_uiState.value.isProcessing) return
        val localized = LocalizedStrings.localizedContext(container.appContext)
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val result = container.entitlements.restorePurchases()
            val msg =
                result.fold(
                    onSuccess = { restoredTier ->
                        if (restoredTier == AppTier.PRO) {
                            localized.getString(R.string.sub_msg_restored_pro)
                        } else {
                            localized.getString(R.string.sub_msg_restored_free)
                        }
                    },
                    onFailure = { localized.getString(R.string.sub_msg_restore_failed) },
                )
            _uiState.update { it.copy(isProcessing = false, statusMessage = msg) }
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
