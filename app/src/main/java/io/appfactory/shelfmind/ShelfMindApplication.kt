package io.appfactory.shelfmind

import android.app.Application
import io.appfactory.shelfmind.platform.NotificationHelper

class ShelfMindApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
    }
}
