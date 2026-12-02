package io.appfactory.shelfmind

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.core.app.ApplicationProvider
import io.appfactory.shelfmind.platform.AccountState
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.platform.DistributionInfo
import io.appfactory.shelfmind.ui.AppRoot
import io.appfactory.shelfmind.ui.theme.AppFactoryTheme
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class AppRootUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var container: AppContainer
    private var composeActive by mutableStateOf(true)

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        container = AppContainer(context, inMemoryDb = true)
        composeActive = true
        runBlocking {
            container.entitlements.setPreviewTier(AppTier.FREE)
            container.auth.signOut()
        }
    }

    @After
    fun tearDown() {
        composeActive = false
        composeRule.waitForIdle()
        runBlocking {
            container.entitlements.setPreviewTier(AppTier.FREE)
            container.auth.signOut()
        }
        container.close()
    }

    @Test
    fun launchesDirectlyToShelf_navTabs_loadSampleKitchen_consumeAndUndo() {
        launchApp()

        waitForText("Your shelf")
        composeRule.onNodeWithText("Your shelf").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Sign in with Google").fetchSemanticsNodes().isEmpty())

        listOf("Shelf", "Add", "Chef", "Restock", "Settings").forEach { tabLabel ->
            composeRule.onNode(hasText(tabLabel) and isSelectable()).assertIsDisplayed()
        }

        waitForText("Load sample kitchen")
        scrollToText("Load sample kitchen")
        composeRule.onNodeWithText("Load sample kitchen").performClick()

        waitForText("Baby Spinach")
        composeRule.onNodeWithText("Baby Spinach").assertIsDisplayed()
        scrollToText("Whole Milk")
        composeRule.onNodeWithText("Whole Milk").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Consume Baby Spinach").performClick()
        waitForText("Undo")
        composeRule.onNodeWithText("Undo").performClick()

        waitForText("Baby Spinach")
        composeRule.onNodeWithText("Baby Spinach").assertIsDisplayed()
    }

    @Test
    fun demoBenchBarcodeAndExpiry_savesItemToShelf() {
        launchApp()

        clickTab("Add")
        waitForText("Add food")

        scrollToText("Whole Milk 6463")
        composeRule.onNodeWithText("Whole Milk 6463").performScrollTo().performClick()

        scrollToText("EXP 03/15/2027")
        composeRule.onNodeWithText("EXP 03/15/2027").performScrollTo().performClick()
        waitForText("Expires 2027-03-15")

        scrollToText("Save to shelf")
        composeRule.onNodeWithText("Save to shelf").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            runBlocking { container.repository.activeSnapshot().any { it.name == "Whole Milk" } }
        }

        clickTab("Shelf")
        waitForText("Whole Milk")
        composeRule.onNodeWithText("Whole Milk").assertIsDisplayed()
    }

    @Test
    fun settingsProPreview_unlocksBatchReceiptAndRescueChef() {
        launchApp()

        clickTab("Settings")
        scrollToText("Developer & Preview")
        waitForText("Developer & Preview")
        composeRule.onNodeWithText("Developer & Preview").performClick()
        waitForText("Pro Preview")
        scrollToText("Pro Preview")
        composeRule.onNodeWithText("Pro Preview").performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            container.entitlements.tier.value == AppTier.PRO
        }

        clickTab("Add")
        waitForText("Dual-Target Vision HUD")
        composeRule.onNodeWithText("Dual-Target Vision HUD").assertIsDisplayed()

        scrollToText("Dairy Run")
        composeRule.onNodeWithText("Dairy Run").performScrollTo().performClick()
        waitForText("Add 4 items")
        scrollToText("Add 4 items")
        composeRule.onNodeWithText("Add 4 items").performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            runBlocking { container.repository.activeSnapshot().size == 4 }
        }

        scrollToText("Demo receipt")
        composeRule.onNodeWithText("Demo receipt").performClick()
        waitForText("Import 7 items")
        scrollToText("Import 7 items")
        composeRule.onNodeWithText("Import 7 items").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            runBlocking { container.repository.activeSnapshot().size == 11 }
        }

        clickTab("Chef")
        waitForText("Compose rescue recipes")
        composeRule.onNodeWithText("Compose rescue recipes").performClick()

        waitForText("Cooked! Mark rescued items consumed")
        scrollToText("Cooked! Mark rescued items consumed")
        composeRule.onAllNodesWithText("Cooked! Mark rescued items consumed").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            runBlocking { container.repository.activeSnapshot().size < 11 }
        }
    }

    @Test
    fun freeTier_chefLockedAndSettingsOptionalAccountFlow() {
        launchApp()

        clickTab("Chef")
        waitForText("On-device AI Rescue Chef")
        composeRule.onNodeWithText("On-device AI Rescue Chef").assertIsDisplayed()
        composeRule.onNodeWithText("Preview Pro").assertIsDisplayed()

        clickTab("Settings")
        if (DistributionInfo.IS_FOSS) {
            waitForText("100% Offline & Private (FOSS)")
            composeRule.onNodeWithText("100% Offline & Private (FOSS)").assertIsDisplayed()
            assertTrue(composeRule.onAllNodesWithText("Continue with Google").fetchSemanticsNodes().isEmpty())
        } else {
            waitForText("Sign in or create account")
            scrollToText("Sign in or create account")
            composeRule.onNodeWithText("Sign in or create account").performClick()
            waitForText("Keep your shelf in sync")
            composeRule.onNodeWithText("Continue with Google").performClick()
            awaitUntil {
                container.auth.accountState.value is AccountState.SignedIn
            }
            waitForText("Log out")
            scrollToText("Log out")
            composeRule.onNodeWithText("Log out").assertIsDisplayed()
            scrollToText("Delete account")
            composeRule.onNodeWithText("Delete account").assertIsDisplayed()
        }
    }

    private fun launchApp() {
        composeRule.setContent {
            if (composeActive) {
                AppFactoryTheme {
                    AppRoot(container = container)
                }
            }
        }
    }

    private fun clickTab(label: String) {
        composeRule.onNode(hasText(label) and isSelectable()).performClick()
    }

    private fun scrollToText(text: String) {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            ShadowLooper.idleMainLooper()
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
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

    private companion object {
        const val TIMEOUT_MS = 5_000L
        const val POLL_MS = 15L
    }
}
