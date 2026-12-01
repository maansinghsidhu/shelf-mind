package io.appfactory.shelfmind.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository = PlatformAccountAuthRepository()

    fun createVisionEngine(context: Context): VisionEngine = FossVisionEngine(context.applicationContext)
}
