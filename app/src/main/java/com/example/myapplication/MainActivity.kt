package com.focusapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.focusapp.data.model.AppMode
import com.focusapp.data.model.TimerState
import com.focusapp.ui.screens.MainScreen
import com.focusapp.ui.screens.PermissionsScreen
import com.focusapp.ui.screens.SettingsScreen
import com.focusapp.ui.theme.FocusAppTheme
import com.focusapp.util.PermissionHelper
import com.focusapp.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            FocusAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FocusApp(viewModel)
                }
            }
        }
    }
}

@Composable
fun FocusApp(viewModel: MainViewModel) {
    val context = LocalContext.current

    var showSettings by remember { mutableStateOf(false) }
    var hasPermissions by remember {
        mutableStateOf(PermissionHelper.allPermissionsGranted(context))
    }

    val selectedMode by viewModel.selectedMode.collectAsState()
    val currentMinutes by viewModel.currentMinutes.collectAsState()
    val focusMinutes by viewModel.focusMinutes.collectAsState()
    val restMinutes by viewModel.restMinutes.collectAsState()
    val timerState by viewModel.timerState.collectAsState()
    val soundEnabled by viewModel.soundEnabled.collectAsState()

    when {
        !hasPermissions -> {
            PermissionsScreen(
                onAllPermissionsGranted = {
                    hasPermissions = true
                }
            )
        }
        showSettings -> {
            SettingsScreen(
                soundEnabled = soundEnabled,
                onSoundEnabledChange = { viewModel.setSoundEnabled(it) },
                onBackClick = { showSettings = false }
            )
        }
        else -> {
            MainScreen(
                selectedMode = selectedMode,
                currentMinutes = currentMinutes,
                timerState = timerState,
                onModeSelected = { mode -> viewModel.selectMode(mode) },
                onMinutesChanged = { minutes ->
                    when (selectedMode) {
                        AppMode.FOCUS -> viewModel.setFocusMinutes(minutes)
                        AppMode.REST -> viewModel.setRestMinutes(minutes)
                    }
                },
                onStartTimer = { viewModel.startTimer() },
                onResetTimer = { viewModel.resetTimer() },
                onSettingsClick = { showSettings = true }
            )
        }
    }
}