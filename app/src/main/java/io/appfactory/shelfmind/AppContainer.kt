package io.appfactory.shelfmind

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.room.Room
import io.appfactory.shelfmind.data.BackupRepository
import io.appfactory.shelfmind.data.BarcodeMemoryRepository
import io.appfactory.shelfmind.data.GroceryRepository
import io.appfactory.shelfmind.data.PantryRepository
import io.appfactory.shelfmind.data.SettingsRepository
import io.appfactory.shelfmind.data.ShelfMindDatabase
import io.appfactory.shelfmind.domain.StaplesCatalog
import io.appfactory.shelfmind.platform.AccountAuthRepository
import io.appfactory.shelfmind.platform.EntitlementRepository
import io.appfactory.shelfmind.platform.FlavorPlatformFactory
import io.appfactory.shelfmind.platform.LocalPreviewEntitlementRepository
import io.appfactory.shelfmind.platform.UseTodayWidget
import io.appfactory.shelfmind.platform.VisionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Lightweight manual DI: zero annotation processing, instant cold start. */
class AppContainer(context: Context, inMemoryDb: Boolean = false) {
    val appContext: Context = context.applicationContext
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val database: ShelfMindDatabase =
        if (inMemoryDb) {
            Room.inMemoryDatabaseBuilder(appContext, ShelfMindDatabase::class.java)
                .allowMainThreadQueries()
                .build()
        } else {
            Room.databaseBuilder(appContext, ShelfMindDatabase::class.java, "shelfmind.db").build()
        }

    val catalog: StaplesCatalog by lazy {
        val text = appContext.assets.open("staples.json").bufferedReader().use { it.readText() }
        StaplesCatalog.fromJson(text)
    }

    private var visionInitialized = false

    val groceryRepository: GroceryRepository by lazy {
        GroceryRepository(database, catalog, onPantryChanged = { refreshWidget() })
    }

    val repository: PantryRepository by lazy {
        PantryRepository(database, groceryRepository, onChanged = { refreshWidget() })
    }

    val barcodeRepository: BarcodeMemoryRepository by lazy {
        BarcodeMemoryRepository(database, catalog)
    }

    val backupRepository: BackupRepository by lazy {
        BackupRepository(database, onChanged = { refreshWidget() })
    }

    val settings = SettingsRepository(appContext)
    val entitlements: EntitlementRepository = LocalPreviewEntitlementRepository(appContext)
    val auth: AccountAuthRepository = FlavorPlatformFactory.createAccountAuthRepository(appContext)
    val visionEngine: VisionEngine by lazy {
        visionInitialized = true
        FlavorPlatformFactory.createVisionEngine(appContext)
    }

    init {
        scope.launch { catalog }
    }

    fun close() {
        scope.cancel()
        (entitlements as? LocalPreviewEntitlementRepository)?.close()
        if (visionInitialized) {
            runCatching { visionEngine.close() }
        }
        runCatching { database.close() }
    }

    private fun refreshWidget() {
        scope.launch { runCatching { UseTodayWidget().updateAll(appContext) } }
    }
}
