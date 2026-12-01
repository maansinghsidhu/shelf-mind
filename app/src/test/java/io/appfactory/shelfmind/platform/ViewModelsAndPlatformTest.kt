package io.appfactory.shelfmind.platform

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import io.appfactory.shelfmind.AppContainer
import io.appfactory.shelfmind.data.BarcodeSource
import io.appfactory.shelfmind.domain.DemoBench
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.domain.model.ChefFilter
import io.appfactory.shelfmind.domain.model.FreshnessBucket
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import io.appfactory.shelfmind.ui.screens.PreferenceChange
import io.appfactory.shelfmind.ui.screens.ProToolsViewModel
import io.appfactory.shelfmind.ui.screens.ScanViewModel
import io.appfactory.shelfmind.ui.screens.SettingsViewModel
import io.appfactory.shelfmind.ui.screens.ShelfViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLooper
import java.nio.ByteBuffer
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
class ViewModelsAndPlatformTest {
    private lateinit var context: Context
    private lateinit var container: AppContainer

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        container = AppContainer(context, inMemoryDb = true)
        runBlocking {
            container.entitlements.setPreviewTier(AppTier.FREE)
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            container.entitlements.setPreviewTier(AppTier.FREE)
        }
        container.close()
    }

    @Test
    fun entitlementRepository_persistsFreeAndProAcrossRefresh() = runBlocking {
        val repo1 = LocalPreviewEntitlementRepository(context)
        repo1.setPreviewTier(AppTier.PRO)
        assertEquals(AppTier.PRO, repo1.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo1.source.value)

        val repo2 = LocalPreviewEntitlementRepository(context)
        repo2.refreshEntitlements()
        assertEquals(AppTier.PRO, repo2.tier.value)
        assertEquals(EntitlementSource.LOCAL_PREVIEW_UNLOCK, repo2.source.value)

        repo2.setPreviewTier(AppTier.FREE)
        repo1.refreshEntitlements()
        assertEquals(AppTier.FREE, repo1.tier.value)
        assertEquals(EntitlementSource.DEFAULT_FREE, repo1.source.value)
    }

    @Test
    fun notificationHelper_capsOrdersIdsAndComputesSchedulerDelay() {
        val today = LocalDate.of(2026, 11, 30).toEpochDay()
        val items =
            (1..12).map { idx ->
                PantryItem(
                    id = idx.toLong(),
                    name = "Item $idx",
                    addedDay = today - idx,
                    expiresDay = today + (13 - idx) % 3,
                )
            } +
                listOf(
                    PantryItem(id = 50, name = "Consumed", addedDay = today - 2, expiresDay = today, consumedAt = 1L),
                    PantryItem(id = 51, name = "Far Out", addedDay = today, expiresDay = today + 10),
                )

        val candidates = NotificationHelper.alertCandidates(items, leadDays = 3, today = today)
        assertEquals(8, candidates.size)
        assertFalse(candidates.any { it.id == 50L || it.id == 51L })
        assertTrue(candidates.zipWithNext().all { (a, b) -> a.expiresDay <= b.expiresDay })

        val edgeIds = listOf(0L, 1L, -1L, -999_999L, 1_000_000L, Long.MIN_VALUE, Long.MAX_VALUE)
        edgeIds.forEach { rawId ->
            assertTrue("Expected positive notificationId for $rawId", NotificationHelper.notificationId(rawId) > 0)
        }

        val beforeNine = LocalDateTime.of(2026, 11, 30, 8, 30)
        val atNine = LocalDateTime.of(2026, 11, 30, 9, 0)
        val afterNine = LocalDateTime.of(2026, 11, 30, 21, 0)
        assertEquals(Duration.ofMinutes(30), ExpiryScheduler.delayUntilHour(9, beforeNine))
        assertEquals(Duration.ofHours(24), ExpiryScheduler.delayUntilHour(9, atNine))
        assertEquals(Duration.ofHours(12), ExpiryScheduler.delayUntilHour(9, afterNine))
    }

    @Test
    fun imageBitmapUtils_enhancesContrastCreatesThumbnailsAndConvertsYuv() {
        val src = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        val contrasted = ImageBitmapUtils.enhanceDotMatrixContrast(src)
        assertNotNull(contrasted)
        assertNotSame(src, contrasted)
        assertEquals(16, contrasted?.width)
        assertEquals(16, contrasted?.height)
        contrasted?.recycle()

        val large = Bitmap.createBitmap(1200, 600, Bitmap.Config.ARGB_8888)
        val thumb = ImageBitmapUtils.createPreviewThumbnail(large, maxDim = 300)
        assertNotNull(thumb)
        assertEquals(300, thumb?.width)
        assertEquals(150, thumb?.height)
        thumb?.recycle()
        large.recycle()

        val smallThumb = ImageBitmapUtils.createPreviewThumbnail(src, maxDim = 300)
        assertNotNull(smallThumb)
        assertEquals(16, smallThumb?.width)
        smallThumb?.recycle()

        assertNull(ImageBitmapUtils.createPreviewThumbnail(src, maxDim = 0))
        src.recycle()
        assertNull(ImageBitmapUtils.enhanceDotMatrixContrast(src))
        assertNull(ImageBitmapUtils.createPreviewThumbnail(src))

        val yPlane = YuvPlaneData(ByteBuffer.wrap(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8)), rowStride = 4, pixelStride = 1)
        val uPlane = YuvPlaneData(ByteBuffer.wrap(byteArrayOf(10, 20)), rowStride = 2, pixelStride = 1)
        val vPlane = YuvPlaneData(ByteBuffer.wrap(byteArrayOf(30, 40)), rowStride = 2, pixelStride = 1)
        val nv21 = ImageBitmapUtils.convertYuv420PlanesToNv21(4, 2, yPlane, uPlane, vPlane)
        assertNotNull(nv21)
        assertArrayEquals(byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 30, 10, 40, 20), nv21)
        assertNull(ImageBitmapUtils.convertYuv420PlanesToNv21(0, 2, yPlane, uPlane, vPlane))
        assertNull(
            ImageBitmapUtils.convertYuv420PlanesToNv21(
                width = 4,
                height = 2,
                y = YuvPlaneData(ByteBuffer.wrap(byteArrayOf(1, 2)), rowStride = 4, pixelStride = 1),
                u = uPlane,
                v = vPlane,
            ),
        )
    }

    @Test
    fun scanViewModel_udfTransitionsSaveAndLearnBarcode() {
        val vm = ScanViewModel(container)
        val code = DemoBench.barcodes.first().code
        vm.onBarcode(code)
        awaitUntil { vm.state.value.draft.name == "Whole Milk" && vm.state.value.hud.barcode == code }

        assertTrue(vm.applyExpiryText("EXP 15 03 27"))
        assertEquals(LocalDate.of(2027, 3, 15).toEpochDay(), vm.state.value.draft.expiresDay)
        assertTrue(vm.state.value.hud.locked)

        vm.onNameChanged("milk")
        assertTrue(vm.state.value.draft.suggestions.isNotEmpty())
        vm.setZone(StorageZone.FREEZER)
        assertEquals(StorageZone.FREEZER, vm.state.value.draft.zone)
        vm.setQuantity(3)
        assertEquals(3, vm.state.value.draft.quantity)

        vm.save()
        awaitUntil { vm.state.value.savedCount == 1 && vm.state.value.draft.name.isEmpty() }
        assertTrue(vm.state.value.message?.startsWith("Saved ") == true)
        vm.consumeMessage()
        assertNull(vm.state.value.message)

        runBlocking {
            assertEquals(1, container.repository.activeSnapshot().size)
            assertEquals(BarcodeSource.PERSONAL_MEMORY, container.barcodeRepository.lookup(code).source)
        }
    }

    @Test
    fun proToolsViewModel_batchReceiptAndRescueChefTransitions() {
        val vm = ProToolsViewModel(container)
        vm.previewBatch("Whole Milk, whole milk, Greek Yogurt", StorageZone.FRIDGE)
        assertEquals(2, vm.state.value.batchPreview.size)

        vm.toggleBatchCandidate(0)
        assertFalse(vm.state.value.batchPreview[0].selected)

        vm.addBatch()
        awaitUntil {
            vm.state.value.batchPreview.isEmpty() &&
                vm.state.value.message == "Added 1 item(s) to shelf"
        }

        vm.previewReceipt(DemoBench.demoReceipt)
        assertEquals(7, vm.state.value.receiptPreview.size)
        val originalZone = vm.state.value.receiptPreview[0].zone
        vm.editReceiptLine(0, cycleZone = true)
        assertFalse(vm.state.value.receiptPreview[0].zone == originalZone)
        vm.editReceiptLine(1, remove = true)
        assertEquals(6, vm.state.value.receiptPreview.size)

        vm.importReceipt()
        awaitUntil {
            vm.state.value.receiptPreview.isEmpty() &&
                vm.state.value.message == "Imported 6 item(s) from receipt"
        }

        vm.cook(ChefFilter.ALL)
        awaitUntil { vm.state.value.plans.isNotEmpty() }
        val plan = vm.state.value.plans.first()
        vm.consumeMessage()
        vm.markPlanConsumed(plan)
        awaitUntil { vm.state.value.message?.startsWith("Rescued ") == true }
    }

    @Test
    fun shelfViewModel_loadsFiltersConsumesRestoresAndFreezes() {
        val vm = ShelfViewModel(container)
        val collectScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val job = collectScope.launch { vm.state.collect {} }
        try {
            vm.loadSampleKitchen()
            awaitUntil { vm.state.value.totalCount == 6 && vm.state.value.items.size == 6 }

            vm.setZone(StorageZone.PANTRY)
            awaitUntil { vm.state.value.items.size == 2 && vm.state.value.items.all { it.zone == StorageZone.PANTRY } }

            vm.setQuery("oats")
            awaitUntil { vm.state.value.items.map { it.name } == listOf("Rolled Oats") }

            vm.setZone(null)
            vm.setQuery("")
            awaitUntil { vm.state.value.items.size == 6 }

            vm.toggleBucketFilter(FreshnessBucket.USE_TODAY)
            awaitUntil { vm.state.value.items.map { it.name } == listOf("Baby Spinach") }
            val todayCount = vm.state.value.useToday
            assertEquals(todayCount, vm.state.value.items.size)

            vm.toggleBucketFilter(FreshnessBucket.NEXT_48H)
            awaitUntil { vm.state.value.items.size == vm.state.value.use48h }

            vm.toggleBucketFilter(FreshnessBucket.THIS_WEEK)
            awaitUntil { vm.state.value.items.size == vm.state.value.thisWeek }

            vm.toggleBucketFilter(FreshnessBucket.THIS_WEEK)
            awaitUntil { vm.state.value.items.size == 6 }

            val spinachId = vm.state.value.items.first { it.name == "Baby Spinach" }.id
            vm.consume(spinachId)
            awaitUntil { vm.state.value.totalCount == 5 && vm.snackEvent.value?.undoItemId == spinachId }
            vm.consumeSnack()

            vm.restore(spinachId)
            awaitUntil { vm.state.value.totalCount == 6 }

            val milkId = vm.state.value.items.first { it.name == "Whole Milk" }.id
            vm.moveToFreezer(milkId)
            awaitUntil {
                vm.state.value.items.first { it.id == milkId }.zone == StorageZone.FREEZER
            }
        } finally {
            job.cancel()
            collectScope.cancel()
        }
    }

    @Test
    fun settingsViewModel_updatesPreferencesTierAndBackupRoundTrip() {
        val vm = SettingsViewModel(container)
        vm.onPreference(PreferenceChange.LeadDays(5))
        vm.onPreference(PreferenceChange.DynamicColor(true))
        awaitUntil {
            val s = runBlocking { container.settings.settings.first() }
            s.leadDays == 5 && s.dynamicColor
        }

        vm.setTier(true)
        awaitUntil { container.entitlements.tier.value == AppTier.PRO }

        runBlocking {
            val today = FreshnessCalculator.today()
            container.repository.addItem(
                PantryItem(name = "Oats", zone = StorageZone.PANTRY, addedDay = today, expiresDay = today + 30),
            )
            container.barcodeRepository.learn(
                BarcodeMemory("1112223334445", "Oats", StorageZone.PANTRY, 30, "Grains"),
            )
        }
        val exportedJson = runBlocking { vm.exportBackup(isCsv = false) }
        vm.importBackup(exportedJson, isCsv = false)
        awaitUntil { vm.message.value == "Imported 1 item(s)" }
        vm.consumeMessage()

        vm.forgetBarcode("1112223334445")
        awaitUntil { vm.message.value == "Forgot saved barcode 1112223334445" }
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
