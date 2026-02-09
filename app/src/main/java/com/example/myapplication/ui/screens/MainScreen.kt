package com.focusapp.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusapp.R
import com.focusapp.data.model.AppMode
import com.focusapp.data.model.TimerState
import com.focusapp.ui.components.CircularTimer
import com.focusapp.ui.components.ModeSelector
import com.focusapp.ui.components.TimeSelector
import com.focusapp.ui.theme.BackgroundDark
import com.focusapp.ui.theme.GreenPrimary
import com.focusapp.ui.theme.RedPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    selectedMode: AppMode,
    currentMinutes: Int,
    timerState: TimerState,
    onModeSelected: (AppMode) -> Unit,
    onMinutesChanged: (Int) -> Unit,
    onStartTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val view = LocalView.current
    val isRunning = timerState is TimerState.Running

    // Keep screen on when timer is running
    DisposableEffect(isRunning) {
        if (isRunning) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = false
        }
    }

    val backgroundColor by animateColorAsState(
        targetValue = when {
            isRunning && selectedMode == AppMode.FOCUS -> BackgroundDark
            isRunning && selectedMode == AppMode.REST -> BackgroundDark
            else -> BackgroundDark
        },
        animationSpec = tween(500),
        label = "background_color"
    )

    val timerColor by animateColorAsState(
        targetValue = when {
            isRunning && selectedMode == AppMode.FOCUS -> RedPrimary
            selectedMode == AppMode.FOCUS -> RedPrimary.copy(alpha = 0.6f)
            else -> GreenPrimary
        },
        animationSpec = tween(500),
        label = "timer_color"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Настройки",
                            tint = Color.Gray
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        },
        containerColor = backgroundColor
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(backgroundColor),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            // Селектор режима
            ModeSelector(
                selectedMode = selectedMode,
                onModeSelected = onModeSelected,
                enabled = !isRunning
            )

            Spacer(modifier = Modifier.weight(1f))

            // Таймер
            val displayMinutes = when (timerState) {
                is TimerState.Idle -> currentMinutes
                is TimerState.Running -> timerState.remainingMinutes
            }

            val totalMinutes = when (timerState) {
                is TimerState.Idle -> currentMinutes
                is TimerState.Running -> timerState.totalMinutes
            }

            CircularTimer(
                totalMinutes = totalMinutes,
                remainingMinutes = displayMinutes,
                timerColor = timerColor,
                isRunning = isRunning,
                onTimerClick = onStartTimer
            )

            Spacer(modifier = Modifier.weight(1f))

            // Селектор времени
            if (!isRunning) {
                TimeSelector(
                    minutes = currentMinutes,
                    mode = selectedMode,
                    onMinutesChanged = onMinutesChanged,
                    enabled = !isRunning
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Надпись "Фокус" или кнопка сброса
            if (isRunning) {
                OutlinedButton(
                    onClick = onResetTimer,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    modifier = Modifier.padding(bottom = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.button_reset),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                Text(
                    text = when (selectedMode) {
                        AppMode.FOCUS -> stringResource(R.string.mode_focus)
                        AppMode.REST -> stringResource(R.string.mode_rest)
                    },
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Medium,
                    color = timerColor,
                    modifier = Modifier.padding(bottom = 48.dp)
                )
            }
        }
    }
}