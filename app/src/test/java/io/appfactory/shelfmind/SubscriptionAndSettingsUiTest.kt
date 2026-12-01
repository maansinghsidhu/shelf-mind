package io.appfactory.shelfmind

import android.content.Context
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.test.core.app.ApplicationProvider
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.data.AppThemeMode
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.BillingPlan
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.ui.screens.PreferenceChange
import io.appfactory.shelfmind.ui.screens.SettingsAccountAction
import io.appfactory.shelfmind.ui.screens.SettingsLegalSheet
import io.appfactory.shelfmind.ui.screens.SettingsLegalSheetContent
import io.appfactory.shelfmind.ui.screens.SettingsScreen
import io.appfactory.shelfmind.ui.screens.SettingsViewModel
import io.appfactory.shelfmind.ui.screens.SubscriptionScreen
import io.appfactory.shelfmind.ui.screens.SubscriptionViewModel
import io.appfactory.shelfmind.ui.theme.AppFactoryTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SubscriptionAndSettingsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var container: AppContainer
    private var composeActive by mutableStateOf(true)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context, inMemoryDb = true)
        composeActive = true
        runBlocking {
            container.entitlements.setPreviewTier(AppTier.FREE)
            container.auth.signOut()
            container.settings.setThemeMode(AppThemeMode.SYSTEM)
            container.settings.setDefaultZone(StorageZone.FRIDGE)
            container.settings.setAlertHour(AppSettings.DEFAULT_ALERT_HOUR)
            container.settings.setLeadDays(AppSettings.DEFAULT_LEAD_DAYS)
        }
    }

    @After
    fun tearDown() {
        composeActive = false
        composeRule.waitForIdle()
        runBlocking {
            container.entitlements.setPreviewTier(AppTier.FREE)
            container.auth.signOut()
            container.settings.setThemeMode(AppThemeMode.SYSTEM)
            container.settings.setDefaultZone(StorageZone.FRIDGE)
        }
        container.close()
    }

    @Test
    fun subscriptionViewModel_plansUpgradeCopyAndRestoreTier() {
        val vm = SubscriptionViewModel(container)

        vm.selectPlan(BillingPlan.MONTHLY)
        assertEquals(BillingPlan.MONTHLY, vm.uiState.value.selectedPlan)
        vm.selectPlan(BillingPlan.LIFETIME)
        assertEquals(BillingPlan.LIFETIME, vm.uiState.value.selectedPlan)
        vm.selectPlan(BillingPlan.YEARLY)
        assertEquals(BillingPlan.YEARLY, vm.uiState.value.selectedPlan)

        vm.requestUpgrade()
        val freeMsg = vm.uiState.value.statusMessage
        assertNotNull(freeMsg)
        assertFalse(freeMsg!!.contains("BILLING_ENABLED"))
        vm.clearStatus()
        assertNull(vm.uiState.value.statusMessage)

        runBlocking { container.entitlements.setPreviewTier(AppTier.PRO) }
        vm.restorePurchases()
        awaitUntil {
            vm.uiState.value.statusMessage == "ShelfMind Pro access restored." &&
                vm.uiState.value.tier == AppTier.PRO
        }
        vm.requestUpgrade()
        val proMsg = vm.uiState.value.statusMessage
        assertEquals("ShelfMind Pro is already active on this device.", proMsg)
        assertFalse(proMsg!!.contains("BILLING_ENABLED"))

        runBlocking { container.entitlements.setPreviewTier(AppTier.FREE) }
        vm.restorePurchases()
        awaitUntil {
            vm.uiState.value.statusMessage == "Checked saved purchases — currently on the Free Plan."
        }
    }

    @Test
    fun settingsViewModel_preferencesCacheSignOutAndDeleteAccount() {
        val vm = SettingsViewModel(container)
        vm.onPreference(PreferenceChange.ThemeMode(AppThemeMode.DARK))
        vm.onPreference(PreferenceChange.DefaultZone(StorageZone.PANTRY))
        awaitUntil {
            val s = runBlocking { container.settings.settings.first() }
            s.themeMode == AppThemeMode.DARK && s.defaultZone == StorageZone.PANTRY
        }

        val tempFile = File(context.cacheDir, "qa_temp_probe.tmp").apply { writeText("temp") }
        vm.performAccountAction(SettingsAccountAction.CLEAR_CACHE)
        awaitUntil { vm.message.value?.contains("pantry records untouched") == true }
        assertFalse(tempFile.exists())
        vm.consumeMessage()

        if (!DistributionInfo.IS_FOSS) {
            runBlocking { container.auth.signInWithEmail("qa@shelfmind.app", "secret12") }
        }
        vm.performAccountAction(SettingsAccountAction.SIGN_OUT)
        awaitUntil { vm.message.value == "Signed out. Your local pantry stays safe offline." }
        assertEquals(AccountState.SignedOut, container.auth.accountState.value)
        vm.consumeMessage()

        if (!DistributionInfo.IS_FOSS) {
            runBlocking { container.auth.signInWithEmail("qa@shelfmind.app", "secret12") }
        }
        vm.performAccountAction(SettingsAccountAction.DELETE_ACCOUNT)
        awaitUntil {
            vm.message.value == "Account and cloud data permanently deleted. Local pantry stays offline."
        }
        assertEquals(AccountState.SignedOut, container.auth.accountState.value)
    }

    @Test
    fun subscriptionScreen_uiComparisonLinksAndRestoreButton() {
        val vm = SubscriptionViewModel(container)
        var privacyClicked = false
        var termsClicked = false
        composeRule.setContent {
            if (composeActive) {
                AppFactoryTheme {
                    SubscriptionScreen(
                        viewModel = vm,
                        onBack = {},
                        onOpenPrivacy = { privacyClicked = true },
                        onOpenTerms = { termsClicked = true },
                        onSnack = {},
                    )
                }
            }
        }

        waitForText("Plans & ShelfMind Pro")
        composeRule.onNodeWithText("Plans & ShelfMind Pro").assertIsDisplayed()
        composeRule.onNodeWithText("Free vs. Pro").assertIsDisplayed()

        if (!DistributionInfo.IS_FOSS) {
            composeRule.onNodeWithText("Restore purchases").performScrollTo().assertIsDisplayed()
        }

        composeRule.onNodeWithText("Privacy Policy").performScrollTo().performClick()
        composeRule.onNodeWithText("Terms of Service").performScrollTo().performClick()
        assertTrue(privacyClicked)
        assertTrue(termsClicked)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun settingsScreen_uiThemeZonePreviewToggleAndLegalSheets() {
        val vm = SettingsViewModel(container)
        composeRule.setContent {
            if (composeActive) {
                AppFactoryTheme {
                    val tier by container.entitlements.tier.collectAsStateWithLifecycle()
                    var activeSheet by remember { mutableStateOf<SettingsLegalSheet?>(null) }
                    SettingsScreen(
                        viewModel = vm,
                        tier = tier,
                        engineName = "Test Engine",
                        onOpenAuth = {},
                        onOpenReauth = { _, _ -> },
                        onOpenSubscription = {},
                        onOpenLegalSheet = { activeSheet = it },
                        onSnack = {},
                    )
                    activeSheet?.let { sheet ->
                        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                        ModalBottomSheet(onDismissRequest = { activeSheet = null }, sheetState = sheetState) {
                            SettingsLegalSheetContent(
                                sheet = sheet,
                                engineName = "Test Engine",
                                onDismiss = { activeSheet = null },
                            )
                        }
                    }
                }
            }
        }

        waitForText("Settings")
        scrollToText("Dark")
        composeRule.onNodeWithText("Dark").performClick()
        awaitUntil { runBlocking { container.settings.settings.first().themeMode == AppThemeMode.DARK } }

        scrollToText("Pantry")
        composeRule.onNodeWithText("Pantry").performClick()
        awaitUntil { runBlocking { container.settings.settings.first().defaultZone == StorageZone.PANTRY } }

        scrollToText("Developer & Preview")
        composeRule.onNodeWithText("Developer & Preview").performClick()
        waitForText("Pro Preview")
        scrollToText("Pro Preview")
        composeRule.onNodeWithText("Pro Preview").performClick()
        awaitUntil { container.entitlements.tier.value == AppTier.PRO }

        scrollToText("Privacy Policy")
        composeRule.onNodeWithText("Privacy Policy").performClick()
        waitForText("1. Local-First Pantry Data", substring = true)
        composeRule.onNodeWithText("Done").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("1. Local-First Pantry Data", substring = true)
                .fetchSemanticsNodes().isEmpty()
        }

        scrollToText("Terms of Service")
        composeRule.onNodeWithText("Terms of Service").performClick()
        waitForText("1. Kitchen Guidance & Food Safety", substring = true)
        composeRule.onNodeWithText("Done").performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(TIMEOUT_MS) {
            composeRule.onAllNodesWithText("1. Kitchen Guidance & Food Safety", substring = true)
                .fetchSemanticsNodes().isEmpty()
        }
    }

    private fun awaitUntil(timeoutMs: Long = TIMEOUT_MS, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!condition() && System.currentTimeMillis() < deadline) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(POLL_MS)
        }
        ShadowLooper.idleMainLooper()
        assertTrue("Timed out waiting for condition", condition())
    }

    private fun scrollToText(text: String) {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val POLL_MS = 15L
    }
}
