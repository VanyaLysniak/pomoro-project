package com.focusapp.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusapp.data.model.AppMode

@Composable
fun TimeSelector(
    minutes: Int,
    mode: AppMode,
    onMinutesChanged: (Int) -> Unit,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val minMinutes = if (mode == AppMode.FOCUS) 5 else 5
    val maxMinutes = if (mode == AppMode.FOCUS) 90 else 30
    val step = 5

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Стрелка вверх
        IconButton(
            onClick = {
                val newValue = (minutes + step).coerceAtMost(maxMinutes)
                onMinutesChanged(newValue)
            },
            enabled = enabled && minutes < maxMinutes
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowUp,
                contentDescription = "Увеличить",
                tint = if (enabled && minutes < maxMinutes) Color.White else Color.Gray,
                modifier = Modifier.size(48.dp)
            )
        }

        Spacer(modifier = Modifier.width(160.dp))

        // Стрелка вниз
        IconButton(
            onClick = {
                val newValue = (minutes - step).coerceAtLeast(minMinutes)
                onMinutesChanged(newValue)
            },
            enabled = enabled && minutes > minMinutes
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Уменьшить",
                tint = if (enabled && minutes > minMinutes) Color.White else Color.Gray,
                modifier = Modifier.size(48.dp)
            )
        }
    }
}