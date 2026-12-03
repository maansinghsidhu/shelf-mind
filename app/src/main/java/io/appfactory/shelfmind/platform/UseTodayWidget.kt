package io.appfactory.shelfmind.platform

import android.content.Context
import android.content.Intent
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.shelfmind.MainActivity
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.ShelfMindApplication
import io.appfactory.shelfmind.domain.FreshnessCalculator
import io.appfactory.shelfmind.domain.model.PantryItem

private val WidgetColors =
    ColorProviders(
        light =
        lightColorScheme(
            primary = Color(0xFF2D6A4F),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFFDCEBDD),
            onPrimaryContainer = Color(0xFF0B2A1B),
            surface = Color(0xFFFBF8F1),
            onSurface = Color(0xFF1E2A22),
            secondary = Color(0xFFC85A32),
        ),
        dark =
        darkColorScheme(
            primary = Color(0xFF8FD0A9),
            onPrimary = Color(0xFF0B2A1B),
            primaryContainer = Color(0xFF1F4A37),
            onPrimaryContainer = Color(0xFFC6EBD3),
            surface = Color(0xFF121613),
            onSurface = Color(0xFFE3E8E2),
            secondary = Color(0xFFF0936D),
        ),
    )

/** Resizable "Use Today / 48h" Glance widget: counts on small sizes, FIFO stack when stretched. */
class UseTodayWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as ShelfMindApplication).container
        val items = runCatching { container.repository.activeSnapshot() }.getOrDefault(emptyList())
        provideContent {
            GlanceTheme(colors = WidgetColors) {
                WidgetBody(context = context, items = items)
            }
        }
    }

    companion object {
        val SMALL = DpSize(110.dp, 110.dp)
        val MEDIUM = DpSize(220.dp, 110.dp)
        val LARGE = DpSize(220.dp, 240.dp)
    }
}

@Composable
private fun WidgetBody(context: Context, items: List<PantryItem>) {
    val localized = LocalizedStrings.localizedContext(context)
    val size = LocalSize.current
    val today = FreshnessCalculator.today()
    val useToday = FreshnessCalculator.useWithin(items, 0, today)
    val use48 = FreshnessCalculator.useWithin(items, FreshnessCalculator.URGENT_DAYS, today)
    val openShelf =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_TAB, "shelf")
        }
    val openScan =
        Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_TAB, "scan")
        }

    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(24.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(openShelf)),
    ) {
        WidgetHeader(context = localized, showAddPill = size.width >= 180.dp, onAddIntent = openScan)
        Spacer(GlanceModifier.height(6.dp))
        WidgetCounters(context = localized, todayCount = useToday.size, soonCount = use48.size)
        if (size.height >= 160.dp) {
            Spacer(GlanceModifier.height(8.dp))
            WidgetUrgentList(context = localized, use48 = use48, today = today)
        } else if (use48.isNotEmpty() && size.width >= 180.dp) {
            Spacer(GlanceModifier.height(4.dp))
            val top = use48.first()
            val left = FreshnessCalculator.daysLeft(top, today)
            val freshnessText = LocalizedStrings.describeFreshness(localized, left)
            Text(
                text = localized.getString(R.string.widget_next_format, top.name, freshnessText),
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun WidgetHeader(context: Context, showAddPill: Boolean, onAddIntent: Intent) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = context.getString(R.string.widget_header_title),
            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp),
            modifier = GlanceModifier.defaultWeight(),
        )
        if (showAddPill) {
            Box(
                modifier =
                GlanceModifier
                    .background(GlanceTheme.colors.primaryContainer)
                    .cornerRadius(16.dp)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .clickable(actionStartActivity(onAddIntent)),
            ) {
                Text(
                    text = context.getString(R.string.widget_btn_scan),
                    style =
                    TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun WidgetCounters(context: Context, todayCount: Int, soonCount: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$todayCount",
            style = TextStyle(color = GlanceTheme.colors.secondary, fontWeight = FontWeight.Bold, fontSize = 26.sp),
        )
        Text(
            text = context.getString(R.string.widget_count_today_suffix),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
        )
        Spacer(GlanceModifier.width(10.dp))
        Text(
            text = "$soonCount",
            style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 26.sp),
        )
        Text(
            text = context.getString(R.string.widget_count_48h_suffix),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
        )
    }
}

@Composable
private fun WidgetUrgentList(context: Context, use48: List<PantryItem>, today: Long) {
    if (use48.isEmpty()) {
        Text(
            text = context.getString(R.string.widget_all_fresh),
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
        )
        return
    }
    LazyColumn(modifier = GlanceModifier.fillMaxWidth()) {
        items(use48.take(MAX_ROWS)) { item ->
            val left = FreshnessCalculator.daysLeft(item, today)
            val freshnessText = LocalizedStrings.describeFreshness(context, left)
            val zoneLabel = context.getString(item.zone.labelRes)
            Text(
                text = context.getString(R.string.widget_row_format, item.name, freshnessText, zoneLabel),
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
                modifier = GlanceModifier.padding(vertical = 2.dp),
                maxLines = 1,
            )
        }
    }
}

private const val MAX_ROWS = 12

class UseTodayWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = UseTodayWidget()
}
