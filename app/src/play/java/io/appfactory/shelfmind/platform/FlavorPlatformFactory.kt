package io.appfactory.shelfmind.platform

import android.content.Context
import io.appfactory.shelfmind.data.BackupRepository
import io.appfactory.shelfmind.data.SettingsRepository

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository(context.applicationContext)

    fun createCloudSyncRepository(
        context: Context,
        backupRepository: BackupRepository,
        settingsRepository: SettingsRepository,
    ): CloudSyncRepository = PlayFirestoreCloudSyncRepository(
        context = context.applicationContext,
        backupRepository = backupRepository,
        settingsRepository = settingsRepository,
    )

    @Suppress("UNUSED_PARAMETER")
    fun createVisionEngine(context: Context): VisionEngine = PlayMlKitVisionEngine()

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
