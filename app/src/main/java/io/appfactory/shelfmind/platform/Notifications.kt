package io.appfactory.shelfmind.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.appfactory.shelfmind.MainActivity
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.ShelfMindApplication
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.model.PantryItem
import io.appfactory.shelfmind.domain.model.StorageZone
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object NotificationHelper {
    const val CHANNEL_ID = "expiry_alerts"
    const val ACTION_CONSUMED = "io.appfactory.shelfmind.action.CONSUMED"
    const val ACTION_FREEZE = "io.appfactory.shelfmind.action.FREEZE"
    const val ACTION_READD = "io.appfactory.shelfmind.action.READD"
    const val EXTRA_ITEM_ID = "item_id"
    private const val MAX_ALERTS = 8
    private const val ID_SPAN = 1_000_000L
    private const val ID_OFFSET = 1000
    private const val ACTION_SALT = 31

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val localized = LocalizedStrings.localizedContext(context)
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                localized.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = localized.getString(R.string.notif_channel_desc)
            }
        manager.createNotificationChannel(channel)
    }

    fun notificationId(itemId: Long): Int = ((itemId and Long.MAX_VALUE) % ID_SPAN).toInt() + ID_OFFSET

    fun hasPostPermission(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

    private fun actionIntent(context: Context, action: String, itemId: Long): PendingIntent {
        val intent =
            Intent(context, NotificationActionReceiver::class.java).apply {
                this.action = action
                putExtra(EXTRA_ITEM_ID, itemId)
            }
        val code = (itemId.hashCode() * ACTION_SALT) + action.hashCode()
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, code, intent, flags)
    }

    @SuppressLint("MissingPermission")
    fun postAlert(context: Context, item: PantryItem, today: Long = FreshnessCalculator.today()): Boolean {
        if (!hasPostPermission(context)) return false
        ensureChannel(context)
        val open =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val localized = LocalizedStrings.localizedContext(context)
        val left = FreshnessCalculator.daysLeft(item, today)
        val freshnessText = LocalizedStrings.describeFreshness(localized, left)
        val zoneLabel = localized.getString(item.zone.labelRes)
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_leaf)
                .setContentTitle(item.name)
                .setContentText(localized.getString(R.string.notif_content_format, freshnessText, zoneLabel))
                .setContentIntent(open)
                .setAutoCancel(true)
                .addAction(
                    0,
                    localized.getString(R.string.notif_action_consumed),
                    actionIntent(context, ACTION_CONSUMED, item.id),
                )
                .addAction(
                    0,
                    localized.getString(R.string.notif_action_freeze),
                    actionIntent(context, ACTION_FREEZE, item.id),
                )
                .addAction(
                    0,
                    localized.getString(R.string.notif_action_readd),
                    actionIntent(context, ACTION_READD, item.id),
                )
                .build()
        NotificationManagerCompat.from(context).notify(notificationId(item.id), notification)
        return true
    }

    fun postPreviewAlert(
        context: Context,
        activeItems: List<PantryItem>,
        today: Long = FreshnessCalculator.today(),
    ): Boolean {
        val localized = LocalizedStrings.localizedContext(context)
        val target =
            FreshnessCalculator.fifo(activeItems).firstOrNull()
                ?: PantryItem(
                    id = 99_999L,
                    name = localized.getString(R.string.notif_preview_item_name),
                    zone = StorageZone.FRIDGE,
                    addedDay = today - 4,
                    expiresDay = today + 1,
                    category = "Produce",
                )
        return postAlert(context, target, today)
    }

    fun alertCandidates(
        items: List<PantryItem>,
        leadDays: Int,
        today: Long = FreshnessCalculator.today(),
    ): List<PantryItem> = FreshnessCalculator.useWithin(items, leadDays, today).take(MAX_ALERTS)
}

class ExpiryAlertWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as ShelfMindApplication).container
        val settings = container.settings.settings.first()
        if (!settings.alertsEnabled) return Result.success()
        val items = container.repository.activeSnapshot()
        NotificationHelper.alertCandidates(items, settings.leadDays).forEach { candidate ->
            NotificationHelper.postAlert(applicationContext, candidate)
        }
        return Result.success()
    }
}

object ExpiryScheduler {
    private const val WORK_NAME = "shelfmind_expiry_alerts"

    fun delayUntilHour(hour: Int, now: LocalDateTime = LocalDateTime.now()): Duration {
        var next = now.toLocalDate().atTime(hour, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next)
    }

    fun apply(context: Context, enabled: Boolean, hour: Int, reconfigure: Boolean = false) {
        runCatching {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val policy = if (reconfigure) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP
            val request =
                PeriodicWorkRequestBuilder<ExpiryAlertWorker>(1, TimeUnit.DAYS)
                    .setInitialDelay(delayUntilHour(hour))
                    .build()
            wm.enqueueUniquePeriodicWork(WORK_NAME, policy, request)
        }
    }
}
