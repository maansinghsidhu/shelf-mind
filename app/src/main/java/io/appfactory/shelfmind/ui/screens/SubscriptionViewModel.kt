package io.appfactory.shelfmind.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.BillingPlan
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.platform.EntitlementSource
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
        val msg =
            when {
                state.tier == AppTier.PRO ->
                    "ShelfMind Pro is already active on this device."
                state.isFoss ->
                    "FOSS builds include zero Play Billing. " +
                        "You can try all Pro tools in Settings → Developer & Preview."
                state.isBillingLive ->
                    "Starting Play Store checkout for ${state.selectedPlan.title}..."
                else ->
                    "Google Play checkout opens soon. Test every Pro tool anytime in Settings → Developer & Preview."
            }
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun restorePurchases() {
        if (_uiState.value.isProcessing) return
        viewModelScope.launch {
            _uiState.update { it.copy(isProcessing = true) }
            val result = container.entitlements.restorePurchases()
            val msg =
                result.fold(
                    onSuccess = { restoredTier ->
                        if (restoredTier == AppTier.PRO) {
                            "ShelfMind Pro access restored."
                        } else {
                            "Checked saved purchases — currently on the Free Plan."
                        }
                    },
                    onFailure = { "Unable to verify purchases right now. Please try again." },
                )
            _uiState.update { it.copy(isProcessing = false, statusMessage = msg) }
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
