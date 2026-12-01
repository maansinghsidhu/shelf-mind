package io.appfactory.shelfmind.platform

import android.content.Context

object FlavorPlatformFactory {
    fun createAccountAuthRepository(context: Context): AccountAuthRepository =
        PlatformAccountAuthRepository(context.applicationContext)

    @Suppress("UNUSED_PARAMETER")
    fun createVisionEngine(context: Context): VisionEngine = PlayMlKitVisionEngine()
}
