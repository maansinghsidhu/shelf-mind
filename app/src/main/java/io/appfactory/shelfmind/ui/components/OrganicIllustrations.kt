package io.appfactory.shelfmind.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Bespoke ShelfMind botanical herbarium crest: layered sage leaf sprig framed by
 * a freshness arc and terracotta harvest dot.
 */
@Composable
fun HerbariumPantryEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
) {
    val sage = MaterialTheme.colorScheme.primary
    val moss = MaterialTheme.colorScheme.primaryContainer
    val cream = MaterialTheme.colorScheme.surface
    val terracotta = MaterialTheme.colorScheme.tertiary
    val amber = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        drawCircle(
            color = moss,
            radius = w * 0.46f,
            center = Offset(w * 0.5f, h * 0.52f),
        )
        drawArc(
            color = sage.copy(alpha = 0.28f),
            startAngle = 140f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.10f),
            size = Size(w * 0.84f, h * 0.84f),
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = sage,
            startAngle = 140f,
            sweepAngle = 195f,
            useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.10f),
            size = Size(w * 0.84f, h * 0.84f),
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        )

        val mainLeaf =
            Path().apply {
                moveTo(w * 0.52f, h * 0.24f)
                cubicTo(w * 0.72f, h * 0.30f, w * 0.75f, h * 0.54f, w * 0.60f, h * 0.69f)
                cubicTo(w * 0.47f, h * 0.78f, w * 0.34f, h * 0.70f, w * 0.34f, h * 0.54f)
                cubicTo(w * 0.34f, h * 0.40f, w * 0.42f, h * 0.29f, w * 0.52f, h * 0.24f)
                close()
            }
        drawPath(mainLeaf, color = sage)

        val sideLeaf =
            Path().apply {
                moveTo(w * 0.26f, h * 0.44f)
                cubicTo(w * 0.34f, h * 0.43f, w * 0.40f, h * 0.50f, w * 0.38f, h * 0.59f)
                cubicTo(w * 0.31f, h * 0.60f, w * 0.24f, h * 0.54f, w * 0.26f, h * 0.44f)
                close()
            }
        drawPath(sideLeaf, color = sage.copy(alpha = 0.72f))

        drawLine(
            color = cream,
            start = Offset(w * 0.42f, h * 0.70f),
            end = Offset(w * 0.58f, h * 0.38f),
            strokeWidth = 2.6.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(color = terracotta, radius = w * 0.065f, center = Offset(w * 0.78f, h * 0.26f))
        drawCircle(color = amber, radius = w * 0.038f, center = Offset(w * 0.22f, h * 0.31f))
    }
}

@Composable
fun StatusPillBadge(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
