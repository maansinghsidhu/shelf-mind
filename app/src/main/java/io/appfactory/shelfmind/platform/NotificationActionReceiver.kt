package io.appfactory.shelfmind.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import io.appfactory.shelfmind.ShelfMindApplication
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException

/** Handles the rich notification actions without opening the app. */
class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(NotificationHelper.EXTRA_ITEM_ID, -1L)
        val action = intent.action
        val container = (context.applicationContext as? ShelfMindApplication)?.container
        if (id >= 0 && action != null && container != null) {
            val pending = goAsync()
            val errorHandler = CoroutineExceptionHandler { _, _ -> }
            CoroutineScope(SupervisorJob() + Dispatchers.IO + errorHandler).launch {
                try {
                    withTimeoutOrNull(ACTION_TIMEOUT_MS) {
                        when (action) {
                            NotificationHelper.ACTION_CONSUMED -> container.repository.consume(id)
                            NotificationHelper.ACTION_FREEZE -> container.repository.moveToFreezer(id)
                            NotificationHelper.ACTION_READD -> container.groceryRepository.readdFromPantry(id)
                        }
                        NotificationManagerCompat.from(context).cancel(NotificationHelper.notificationId(id))
                    }
                } catch (_: RuntimeException) {
                    // Prevent broadcast receiver crashes on unexpected runtime failures
                } catch (_: IOException) {
                    // Prevent broadcast receiver crashes on IO failures
                } finally {
                    pending.finish()
                }
            }
        }
    }

    private companion object {
        const val ACTION_TIMEOUT_MS = 8_000L
    }
}
