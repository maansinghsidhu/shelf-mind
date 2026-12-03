package io.appfactory.shelfmind.platform

import android.content.Context
import io.appfactory.shelfmind.data.BackupRepository
import io.appfactory.shelfmind.data.SettingsRepository

object FlavorPlatformFactory {
    @Suppress("UNUSED_PARAMETER")
    fun createAccountAuthRepository(context: Context): AccountAuthRepository = PlatformAccountAuthRepository()

    @Suppress("UNUSED_PARAMETER")
    fun createCloudSyncRepository(
        context: Context,
        backupRepository: BackupRepository,
        settingsRepository: SettingsRepository,
    ): CloudSyncRepository = FossCloudSyncRepository()

    fun createVisionEngine(context: Context): VisionEngine = FossVisionEngine(context.applicationContext)

    fun createInAppReviewHelper(): InAppReviewHelper = PlatformInAppReviewHelper()
}
