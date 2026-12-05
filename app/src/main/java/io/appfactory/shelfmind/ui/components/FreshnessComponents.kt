package io.appfactory.shelfmind.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.shelfmind.R
import io.appfactory.shelfmind.domain.model.Freshness
import io.appfactory.shelfmind.ui.theme.freshnessColor
import io.appfactory.shelfmind.ui.theme.tabular
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Spring-animated freshness meter arc: sweeps down from sage toward terracotta as the date nears. */
@Composable
fun FreshnessArc(fraction: Float, freshness: Freshness, label: String, modifier: Modifier = Modifier) {
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(fraction) {
        val spec = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        sweep.animateTo(fraction, spec)
    }
    val urgent = freshness == Freshness.URGENT || freshness == Freshness.EXPIRED
    val color = freshnessColor(freshness)
    val track = MaterialTheme.colorScheme.outlineVariant
    val context = LocalContext.current
    val displayLabel = remember(label, context) { formatArcLabel(context, label) }
    val semanticsLabel = remember(displayLabel, label, freshness, context) {
        arcSemantics(context, displayLabel, label.endsWith("d"), freshness)
    }
    val arcSizeDp = maxOf(62.dp, (44f * LocalDensity.current.fontScale).dp)
    Box(
        modifier = modifier.size(arcSizeDp).semantics(mergeDescendants = true) { contentDescription = semanticsLabel },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(arcSizeDp)) {
            if (urgent) {
                drawCircle(color = color.copy(alpha = 0.14f), radius = size.minDimension * 0.48f)
            }
            val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            val inset = stroke.width / 2
            val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
            drawArc(track, START_ANGLE, FULL_SWEEP, false, Offset(inset, inset), arcSize, style = stroke)
            val activeSweep = FULL_SWEEP * sweep.value.coerceIn(MIN_VISIBLE, 1f)
            drawArc(color, START_ANGLE, activeSweep, false, Offset(inset, inset), arcSize, style = stroke)
        }
        Text(
            text = displayLabel,
            style = MaterialTheme.typography.labelMedium.tabular(),
            color = color,
            maxLines = 1,
        )
    }
}

private fun formatArcLabel(context: android.content.Context, raw: String): String {
    val days = raw.removeSuffix("d").toLongOrNull()
    return when {
        days == null -> raw
        days < 0L -> "!"
        days > MAX_ARC_DAYS -> context.getString(R.string.freshness_arc_days_max)
        else -> context.getString(R.string.freshness_arc_days_format, days)
    }
}

private fun arcSemantics(
    context: android.content.Context,
    displayLabel: String,
    isRemainingDays: Boolean,
    freshness: Freshness,
): String = when {
    displayLabel == "!" || freshness == Freshness.EXPIRED -> context.getString(R.string.freshness_arc_cd_expired)
    isRemainingDays -> context.getString(R.string.freshness_arc_cd_remaining_format, displayLabel)
    else -> context.getString(R.string.freshness_arc_cd_format, displayLabel)
}

private const val START_ANGLE = 135f
private const val FULL_SWEEP = 270f
private const val MIN_VISIBLE = 0.04f
private const val COMMIT_FRACTION = 0.35f
private const val MAX_ARC_DAYS = 99L

/** Drag toward end to consume; rubber-bands with a spring, ticks at the commit threshold, thuds on release. */
@Composable
fun SwipeToConsume(onConsume: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dragSign = if (isRtl) -1f else 1f
    var widthPx by remember { mutableFloatStateOf(1f) }
    var armed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(24.dp)
    Box(modifier.fillMaxWidth().onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }) {
        val trackModifier =
            Modifier
                .matchParentSize()
                .clip(shape)
                .background(
                    if (armed) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                )
                .padding(start = 20.dp)
        Row(trackModifier, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(
                text =
                stringResource(
                    if (armed) R.string.swipe_release_to_consume else R.string.swipe_to_consume,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .pointerInput(dragSign) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                if (offset.value > widthPx * COMMIT_FRACTION) {
                                    haptics.confirm()
                                    onConsume()
                                }
                                armed = false
                                val rebound = spring<Float>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
                                offset.animateTo(0f, rebound)
                            }
                        },
                        onDragCancel = {
                            armed = false
                            scope.launch { offset.animateTo(0f, spring()) }
                        },
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            val next = (offset.value + dragAmount * dragSign * RUBBER).coerceIn(0f, widthPx * MAX_PULL)
                            offset.snapTo(next)
                            val past = offset.value > widthPx * COMMIT_FRACTION
                            if (past && !armed) haptics.tick()
                            armed = past
                        }
                    }
                },
        ) { content() }
    }
}

/** Custom organic garden Canvas motif for calm empty states. */
@Composable
fun BotanicalEmptyGarden(modifier: Modifier = Modifier) {
    val sage = MaterialTheme.colorScheme.primary
    val moss = MaterialTheme.colorScheme.primaryContainer
    val terracotta = MaterialTheme.colorScheme.tertiary
    Canvas(modifier.size(96.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(color = moss, radius = w * 0.44f, center = Offset(w * 0.5f, h * 0.52f))
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        drawArc(
            color = sage.copy(alpha = 0.35f),
            startAngle = 140f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.16f),
            size = Size(w * 0.72f, h * 0.72f),
            style = stroke,
        )
        val leaf = Path().apply {
            moveTo(w * 0.5f, h * 0.28f)
            cubicTo(w * 0.70f, h * 0.34f, w * 0.72f, h * 0.56f, w * 0.58f, h * 0.68f)
            cubicTo(w * 0.46f, h * 0.75f, w * 0.34f, h * 0.68f, w * 0.34f, h * 0.54f)
            cubicTo(w * 0.34f, h * 0.42f, w * 0.42f, h * 0.32f, w * 0.5f, h * 0.28f)
            close()
        }
        drawPath(leaf, color = sage)
        drawLine(
            color = moss,
            start = Offset(w * 0.41f, h * 0.68f),
            end = Offset(w * 0.57f, h * 0.40f),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(color = terracotta, radius = w * 0.065f, center = Offset(w * 0.76f, h * 0.26f))
    }
}

private const val RUBBER = 0.8f
private const val MAX_PULL = 0.6f
