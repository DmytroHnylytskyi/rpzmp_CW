package ua.kpi.receptariy.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ua.kpi.receptariy.data.model.CookingTimer
import ua.kpi.receptariy.data.model.TimerStatus

/** Круговий векторний індикатор прогресу кухонного таймера на Jetpack Compose Canvas. */
@Composable
fun TimerRingCanvas(
    timer: CookingTimer,
    modifier: Modifier = Modifier,
    diameter: Dp = 112.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = timer.progress,
        animationSpec = tween(durationMillis = 320),
        label = "TimerProgress"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val activeColor = when (timer.status) {
        TimerStatus.RUNNING -> MaterialTheme.colorScheme.primary
        TimerStatus.PAUSED -> MaterialTheme.colorScheme.secondary
        TimerStatus.FINISHED -> MaterialTheme.colorScheme.tertiary
        TimerStatus.READY -> MaterialTheme.colorScheme.outline
    }

    Box(
        modifier = modifier.size(diameter),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(diameter)) {
            val strokePx = 7.dp.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = timer.formattedRemaining(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = timer.status.title,
                style = MaterialTheme.typography.labelSmall,
                color = activeColor
            )
        }
    }
}
