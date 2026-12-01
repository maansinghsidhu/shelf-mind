package io.appfactory.shelfmind.platform

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.glance.appwidget.SizeMode
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.MainActivity
import io.appfactory.shelfmind.ShelfMindApplication
import io.appfactory.shelfmind.data.BarcodeSource
import io.appfactory.shelfmind.domain.DemoBench
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.model.ChefFilter
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.ui.screens.ProPhotoTarget
import io.appfactory.shelfmind.ui.screens.ProToolsViewModel
import io.appfactory.shelfmind.ui.screens.ScanViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class MainActivityAndPlatformTest {
    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var context: Context
    private var localContainer: AppContainer? = null
    private var usedAppContainer = false

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        usedAppContainer = false
    }

    @After
    fun tearDown() {
        localContainer?.let {
            runBlocking { it.entitlements.setPreviewTier(AppTier.FREE) }
            it.close()
        }
        localContainer = null
        if (usedAppContainer) {
            val app = ApplicationProvider.getApplicationContext<ShelfMindApplication>()
            runBlocking { app.container.entitlements.setPreviewTier(AppTier.FREE) }
            app.container.close()
        }
    }

    @Test
    fun mainActivity_launchTabNewIntentAndRecreateGuard() {
        usedAppContainer = true
        val launchIntent = Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_TAB, "chef")
        val controller = Robolectric.buildActivity(MainActivity::class.java, launchIntent).setup()
        try {
            waitForText("Rescue Chef")
            composeRule.onNodeWithText("Rescue Chef").assertIsDisplayed()

            val sendIntent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "EXP 20 06 27")
                }
            controller.newIntent(sendIntent)
            waitForText("Add food")
            composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Save to shelf"))
            waitForText("Expires 2027-06-20")
            composeRule.onNodeWithContentDescription("Increase expiry by one day").performScrollTo().performClick()
            waitForText("Expires 2027-06-21")

            composeRule.onNode(hasText("Restock") and isSelectable()).performClick()
            waitForText("Restock list")

            controller.recreate()
            waitForText("Restock list")
            composeRule.onNodeWithText("Restock list").assertIsDisplayed()

            composeRule.onNode(hasText("Add") and isSelectable()).performClick()
            waitForText("Add food")
            composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Save to shelf"))
            waitForText("Expires 2027-06-21")
            assertTrue(composeRule.onAllNodesWithText("Expires 2027-06-20").fetchSemanticsNodes().isEmpty())
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun notificationActionReceiver_handlesActionsAndIgnoresInvalidInputs() {
        usedAppContainer = true
        val app = ApplicationProvider.getApplicationContext<ShelfMindApplication>()
        val today = FreshnessCalculator.today()
        val (spinachId, chickenId, oatsId) =
            runBlocking {
                Triple(
                    app.container.repository.addItem(
                        PantryItem(name = "Spinach", addedDay = today, expiresDay = today + 1),
                    ),
                    app.container.repository.addItem(
                        PantryItem(name = "Chicken", addedDay = today, expiresDay = today + 2),
                    ),
                    app.container.repository.addItem(
                        PantryItem(
                            name = "Oats",
                            zone = StorageZone.PANTRY,
                            addedDay = today,
                            expiresDay = today + 10,
                        ),
                    ),
                )
            }

        val receiver = NotificationActionReceiver()
        receiver.onReceive(
            app,
            Intent(NotificationHelper.ACTION_CONSUMED).putExtra(NotificationHelper.EXTRA_ITEM_ID, spinachId),
        )
        awaitUntil { runBlocking { app.container.repository.item(spinachId)?.consumedAt != null } }

        receiver.onReceive(
            app,
            Intent(NotificationHelper.ACTION_FREEZE).putExtra(NotificationHelper.EXTRA_ITEM_ID, chickenId),
        )
        awaitUntil { runBlocking { app.container.repository.item(chickenId)?.zone == StorageZone.FREEZER } }
        val frozen = runBlocking { app.container.repository.item(chickenId) }
        assertEquals(today + 2 + FreshnessCalculator.FREEZER_EXTENSION_DAYS, frozen?.expiresDay)

        receiver.onReceive(
            app,
            Intent(NotificationHelper.ACTION_READD).putExtra(NotificationHelper.EXTRA_ITEM_ID, oatsId),
        )
        awaitUntil { runBlocking { app.container.groceryRepository.entries.first().any { it.name == "Oats" } } }

        receiver.onReceive(
            app,
            Intent(NotificationHelper.ACTION_CONSUMED).putExtra(NotificationHelper.EXTRA_ITEM_ID, -1L),
        )
        receiver.onReceive(app, Intent())
        assertEquals(
            setOf(chickenId, oatsId),
            runBlocking { app.container.repository.activeSnapshot().map { it.id }.toSet() },
        )
    }

    @Test
    fun notificationsWidgetAndScheduler_smokeChecks() {
        val today = LocalDate.of(2026, 11, 30).toEpochDay()
        assertTrue(NotificationHelper.alertCandidates(emptyList(), leadDays = 2, today = today).isEmpty())

        val items =
            listOf(
                PantryItem(id = 1L, name = "Expired", addedDay = today - 5, expiresDay = today - 1),
                PantryItem(id = 2L, name = "Today", addedDay = today - 3, expiresDay = today),
                PantryItem(id = 3L, name = "Boundary", addedDay = today - 1, expiresDay = today + 2),
                PantryItem(id = 4L, name = "Outside", addedDay = today, expiresDay = today + 3),
                PantryItem(id = 5L, name = "Consumed", addedDay = today, expiresDay = today, consumedAt = 10L),
            )
        val candidates = NotificationHelper.alertCandidates(items, leadDays = 2, today = today)
        assertEquals(listOf(1L, 2L, 3L), candidates.map { it.id })

        listOf(0L, -1L, Long.MIN_VALUE, Long.MAX_VALUE).forEach { id ->
            assertTrue(NotificationHelper.notificationId(id) >= 1000)
        }

        NotificationHelper.ensureChannel(context)
        val channel = context.getSystemService(NotificationManager::class.java)
            ?.getNotificationChannel(NotificationHelper.CHANNEL_ID)
        assertNotNull(channel)

        val widget = UseTodayWidget()
        val sizeMode = widget.sizeMode as SizeMode.Responsive
        assertEquals(setOf(UseTodayWidget.SMALL, UseTodayWidget.MEDIUM, UseTodayWidget.LARGE), sizeMode.sizes)
        assertTrue(UseTodayWidgetReceiver().glanceAppWidget is UseTodayWidget)

        ExpiryScheduler.apply(context, enabled = false, hour = 9)
        ExpiryScheduler.apply(context, enabled = true, hour = 9, reconfigure = true)
    }

    @Test
    fun scanViewModel_savedStateUnknownBarcodePhotoErrorAndDoubleSave() {
        val container = AppContainer(context, inMemoryDb = true).also { localContainer = it }
        val handle = SavedStateHandle()
        val vm = ScanViewModel(container, handle)
        val customExpiry = FreshnessCalculator.today() + 15

        vm.onNameChanged("Homemade Granola")
        vm.setZone(StorageZone.PANTRY)
        vm.setQuantity(4)
        vm.setExpiryDay(customExpiry)
        vm.onBarcode("9990001112223")
        awaitUntil { vm.state.value.hud.barcode == "9990001112223" }

        assertEquals("Homemade Granola", vm.state.value.draft.name)
        assertEquals(BarcodeSource.UNKNOWN, runBlocking { container.barcodeRepository.lookup("9990001112223").source })

        val recreated = ScanViewModel(container, handle)
        assertEquals("Homemade Granola", recreated.state.value.draft.name)
        assertEquals("9990001112223", recreated.state.value.draft.barcode)
        assertEquals(StorageZone.PANTRY, recreated.state.value.draft.zone)
        assertEquals(4, recreated.state.value.draft.quantity)
        assertEquals(customExpiry, recreated.state.value.draft.expiresDay)
        assertTrue(recreated.state.value.draft.expiryManual)

        recreated.scanPhotoUri(Uri.parse("content://invalid/missing"), true)
        awaitUntil {
            !recreated.state.value.isScanningPhoto && recreated.state.value.message == "Could not open that image"
        }
        assertFalse(recreated.state.value.isScanningPhoto)
        assertEquals("Could not open that image", recreated.state.value.message)
        recreated.consumeMessage()

        recreated.save()
        recreated.save()
        awaitUntil { !recreated.state.value.isSaving && recreated.state.value.savedCount == 1 }
        assertEquals(1, recreated.state.value.savedCount)
        assertEquals(1, runBlocking { container.repository.activeSnapshot().size })
    }

    @Test
    fun proToolsViewModel_savedStateRestoreAndPhotoError() {
        val container = AppContainer(context, inMemoryDb = true).also { localContainer = it }
        val handle = SavedStateHandle()
        val vm = ProToolsViewModel(container, handle)

        vm.previewBatch("Whole Milk, Greek Yogurt", StorageZone.FREEZER)
        vm.previewReceipt(DemoBench.demoReceipt)
        vm.cook(ChefFilter.QUICK)
        awaitUntil { vm.state.value.chefFilter == ChefFilter.QUICK }

        val restored = ProToolsViewModel(container, handle)
        assertEquals("Whole Milk, Greek Yogurt", restored.state.value.batchText)
        assertEquals(StorageZone.FREEZER, restored.state.value.batchZone)
        assertEquals(listOf("Whole Milk", "Greek Yogurt"), restored.state.value.batchPreview.map { it.name })
        assertTrue(restored.state.value.batchPreview.all { it.zone == StorageZone.FREEZER })
        assertEquals(DemoBench.demoReceipt, restored.state.value.receiptRawText)
        assertEquals(7, restored.state.value.receiptPreview.size)
        assertEquals(ChefFilter.QUICK, restored.state.value.chefFilter)

        restored.scanPhoto(Uri.parse("content://invalid/missing"), ProPhotoTarget.BATCH)
        awaitUntil {
            !restored.state.value.isScanningPhoto && restored.state.value.message == "Could not open that photo"
        }
        assertFalse(restored.state.value.isScanningPhoto)
        assertEquals("Could not open that photo", restored.state.value.message)
    }

    private fun waitForText(text: String) {
        composeRule.waitUntil(timeoutMillis = TIMEOUT_MS) {
            composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun awaitUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + TIMEOUT_MS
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
