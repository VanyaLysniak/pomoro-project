package com.focusapp.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CircularTimer(
    totalMinutes: Int,
    remainingMinutes: Int,
    timerColor: Color,
    isRunning: Boolean,
    onTimerClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progress = if (totalMinutes > 0) {
        remainingMinutes.toFloat() / totalMinutes.toFloat()
    } else {
        0f
    }

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 300),
        label = "timer_progress"
    )

    Box(
        modifier = modifier
            .size(280.dp)
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                if (!isRunning) {
                    onTimerClick()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Фоновый круг
        Canvas(modifier = Modifier.size(280.dp)) {
            drawArc(
                color = timerColor.copy(alpha = 0.2f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 32.dp.toPx(), cap = StrokeCap.Round),
                size = Size(size.width, size.height)
            )
        }

        // Прогресс
        Canvas(modifier = Modifier.size(280.dp)) {
            drawArc(
                color = timerColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = 32.dp.toPx(), cap = StrokeCap.Round),
                size = Size(size.width, size.height)
            )
        }

        // Число в центре
        Text(
            text = if (isRunning) remainingMinutes.toString() else totalMinutes.toString(),
            fontSize = 96.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}