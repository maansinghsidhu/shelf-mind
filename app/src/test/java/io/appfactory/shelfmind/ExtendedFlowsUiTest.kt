package io.appfactory.shelfmind

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import io.appfactory.shelfmind.data.AppSettings
import io.appfactory.shelfmind.platform.AppTier
import io.appfactory.shelfmind.ui.AppRoot
import io.appfactory.shelfmind.ui.theme.AppFactoryTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ExtendedFlowsUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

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
            container.settings.setAlertHour(AppSettings.DEFAULT_ALERT_HOUR)
            container.settings.setLeadDays(AppSettings.DEFAULT_LEAD_DAYS)
            container.settings.setAlertsEnabled(true)
            container.settings.setDynamicColor(false)
            container.settings.setHaptics(true)
        }
    }

    @After
    fun tearDown() {
        composeActive = false
        composeRule.waitForIdle()
        runBlocking {
            container.entitlements.setPreviewTier(AppTier.FREE)
            container.auth.signOut()
            container.settings.setAlertHour(AppSettings.DEFAULT_ALERT_HOUR)
            container.settings.setLeadDays(AppSettings.DEFAULT_LEAD_DAYS)
        }
        container.close()
    }

    @Test
    fun shelfScreen_filterClearEditValidateAndConsumeRestore() {
        launchApp()
        waitForText("Load sample kitchen")
        scrollToText("Load sample kitchen")
        composeRule.onNodeWithText("Load sample kitchen").performClick()
        waitForText("Baby Spinach")

        composeRule.onNodeWithText("Pantry").performClick()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("zzzz")
        waitForText("Nothing matches those filters")
        composeRule.onNodeWithText("Nothing matches those filters").assertIsDisplayed()

        scrollToText("Clear filters")
        composeRule.onNodeWithText("Clear filters").performClick()
        waitForText("Whole Milk")

        scrollToText("Whole Milk")
        composeRule.onNodeWithText("Whole Milk").performClick()
        waitForText("Edit item")
        composeRule.waitForIdle()
        composeRule.onNode(hasText("Name") and hasSetTextAction()).performTextReplacement("")
        composeRule.onNodeWithText("Save changes")
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        composeRule.waitForIdle()
        waitForText("Give this item a name")
        composeRule.onNodeWithText("Give this item a name").assertIsDisplayed()

        composeRule.onNode(hasText("Name") and hasSetTextAction()).performTextReplacement("Oat Milk")
        composeRule.onNodeWithText("Save changes")
            .performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick)
        waitForText("Oat Milk")
        scrollToText("Oat Milk")
        composeRule.onNodeWithText("Oat Milk").assertIsDisplayed()

        scrollToText("Rolled Oats")
        composeRule.onNodeWithContentDescription("Consume Rolled Oats").performClick()
        waitForText("Recently finished")
        scrollToText("Recently finished")
        composeRule.onNodeWithText("Recently finished").assertIsDisplayed()

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Restore", substring = true))
        composeRule.onNodeWithText("Restore", substring = true).performSemanticsAction(SemanticsActions.OnClick)
        waitForText("Restored Rolled Oats to Pantry")
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            runBlocking { container.repository.activeSnapshot().any { it.name == "Rolled Oats" } }
        }
        scrollToText("Rolled Oats")
        composeRule.onNodeWithText("Rolled Oats").assertIsDisplayed()
    }

    @Test
    fun groceryScreen_addCheckClearAndRestockToShelf() {
        launchApp()
        clickTab("Restock")
        waitForText("Restock list")

        val addButton = hasText("Add") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)
        composeRule.onNode(hasSetTextAction()).performTextReplacement("Espresso")
        composeRule.onNode(addButton).performClick()
        waitForText("Espresso")

        composeRule.onAllNodes(isToggleable()).onFirst().performClick()
        waitForText("Clear checked")
        scrollToText("Clear checked")
        composeRule.onNodeWithText("Clear checked").performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Espresso").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNode(hasSetTextAction()).performTextReplacement("Butter")
        composeRule.onNode(addButton).performClick()
        waitForText("Butter")

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasContentDescription("Restock Butter"))
        composeRule.onNode(hasContentDescription("Restock Butter")).performClick()
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            runBlocking { container.repository.activeSnapshot().any { it.name == "Butter" } }
        }

        clickTab("Shelf")
        waitForText("Butter")
        scrollToText("Butter")
        composeRule.onNodeWithText("Butter").assertIsDisplayed()
    }

    @Test
    fun settingsAndProPreview_learnedBarcodesSteppersAndProModal() {
        launchApp()
        clickTab("Add")
        waitForText("Add food")

        scrollToText("Barcode number")
        composeRule.onNode(hasText("Barcode number") and hasSetTextAction())
            .performScrollTo()
            .performTextReplacement("9990001112223")
        composeRule.onNodeWithText("Look up").performScrollTo().performClick()
        scrollToText("New barcode - name it once and ShelfMind will remember it")
        waitForText("New barcode - name it once and ShelfMind will remember it")

        scrollToText("Save to shelf")
        composeRule.onNode(hasText("Name") and hasSetTextAction()).performScrollTo().performTextReplacement("Matcha")
        composeRule.onNodeWithText("Save to shelf").performScrollTo().performClick()
        waitForText("Saved Matcha to Fridge")
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            runBlocking { container.barcodeRepository.learnedCount.first() == 1 }
        }

        clickTab("Settings")
        scrollToText("1 barcodes")
        waitForText("1 barcodes")
        composeRule.onNodeWithText("1 barcodes").performSemanticsAction(SemanticsActions.OnClick)
        waitForText("Personal barcode memory")
        composeRule.onNodeWithText("Matcha").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Forget Matcha")).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            runBlocking { container.barcodeRepository.learnedCount.first() == 0 }
        }
        composeRule.onNode(isDialog()).performTouchInput { click(Offset(centerX, 40f)) }
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Personal barcode memory").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasContentDescription("Decrease Alert hour"))
        composeRule.onNodeWithContentDescription("Decrease Alert hour").performClick()
        waitForText("8:00")
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasContentDescription("Increase Warn ahead"))
        composeRule.onNodeWithContentDescription("Increase Warn ahead").performClick()
        waitForText("3 days")

        clickTab("Chef")
        waitForText("Preview Pro")
        composeRule.onNodeWithText("Preview Pro").performClick()
        waitForText("Switch to Pro Preview")
        composeRule.onNodeWithText("Switch to Pro Preview").assertIsDisplayed()
        composeRule.onNodeWithText("Not now").performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText("Switch to Pro Preview").fetchSemanticsNodes().isEmpty()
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
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 5_000L
    }
}
