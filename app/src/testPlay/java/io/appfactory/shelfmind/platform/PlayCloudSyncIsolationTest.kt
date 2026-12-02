package io.appfactory.shelfmind.platform

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.appfactory.shelfmind.data.BackupRepository
import io.appfactory.shelfmind.data.SettingsRepository
import io.appfactory.shelfmind.data.ShelfMindDatabase
import io.appfactory.shelfmind.domain.model.BackupSnapshot
import io.appfactory.shelfmind.domain.model.BarcodeMemory
import io.appfactory.shelfmind.domain.model.GroceryEntry
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
class PlayCloudSyncIsolationTest {
    private lateinit var context: Context
    private lateinit var db: ShelfMindDatabase
    private val scopes = mutableListOf<CoroutineScope>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db =
            Room
                .inMemoryDatabaseBuilder(context, ShelfMindDatabase::class.java)
                .allowMainThreadQueries()
                .build()
    }

    @After
    fun tearDown() {
        scopes.forEach { it.cancel() }
        scopes.clear()
        runCatching { db.close() }
    }

    @Test
    fun cloudSync_encodeBoundedBackupJsonKeepsLargeSnapshotsUnderLimit() {
        val gateway = FakePlayFirestoreGateway()
        val syncRepo = createSyncRepo(gateway)
        val longName = "Organic Heirloom Pantry Staple ".repeat(8)
        val hugeSnapshot =
            BackupSnapshot(
                items =
                (1..2_000).map { idx ->
                    PantryItem(
                        id = idx.toLong(),
                        name = "$longName #$idx",
                        zone = StorageZone.PANTRY,
                        addedDay = 20_000L,
                        expiresDay = 20_100L + idx,
                    )
                },
                grocery =
                (1..400).map { idx ->
                    GroceryEntry(id = idx.toLong(), name = "$longName Grocery $idx")
                },
                barcodes =
                (1..600).map { idx ->
                    BarcodeMemory(
                        barcode = "0000000000$idx",
                        name = "$longName Barcode $idx",
                        zone = StorageZone.FRIDGE,
                        shelfLifeDays = 14,
                    )
                },
            )

        val encoded = syncRepo.encodeBoundedBackupJson(hugeSnapshot)
        val utf8Bytes = encoded.toByteArray(StandardCharsets.UTF_8).size

        assertTrue("Expected <= 490_000 UTF-8 bytes, got $utf8Bytes", utf8Bytes <= MAX_BOUNDED_BYTES)
        assertTrue(encoded.isNotBlank())
    }

    @Test
    fun cloudSync_deleteUserCloudDataRequestsSubcollectionsAndResetsMetadata() = runBlocking {
        val gateway = FakePlayFirestoreGateway()
        val syncRepo = createSyncRepo(gateway)

        val syncRes = syncRepo.syncNow("uid-123")
        assertTrue(syncRes.isSuccess)
        assertEquals(CloudSyncStatus.SYNCED, syncRepo.syncState.value.status)

        val deleteRes = syncRepo.deleteUserCloudData("uid-123")
        assertTrue(deleteRes.isSuccess)
        assertEquals(listOf("uid-123" to listOf("backups", "preferences")), gateway.deletedRequests)
        assertEquals(CloudSyncStatus.IDLE, syncRepo.syncState.value.status)
        assertNull(syncRepo.syncState.value.lastSyncedAtMs)
    }

    private fun createSyncRepo(gateway: FakePlayFirestoreGateway): PlayFirestoreCloudSyncRepository {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined).also { scopes += it }
        return PlayFirestoreCloudSyncRepository(
            context = context,
            backupRepository = BackupRepository(db),
            settingsRepository = SettingsRepository(context),
            gateway = gateway,
            scope = scope,
            nowMs = { 10_000_000L },
        )
    }

    private companion object {
        const val MAX_BOUNDED_BYTES = 490_000
    }
}
