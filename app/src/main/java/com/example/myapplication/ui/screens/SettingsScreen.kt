package com.focusapp.ui.screens

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focusapp.R
import com.focusapp.data.model.AppMode
import com.focusapp.data.model.BlockedApp
import com.focusapp.data.repository.PreferencesRepository
import com.focusapp.ui.theme.BackgroundDark
import com.focusapp.ui.theme.GreenPrimary
import com.focusapp.ui.theme.RedPrimary
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    soundEnabled: Boolean,
    onSoundEnabledChange: (Boolean) -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferencesRepository = remember { PreferencesRepository(context) }

    var selectedTab by remember { mutableStateOf(0) }
    var installedApps by remember { mutableStateOf<List<BlockedApp>>(emptyList()) }
    var blockedAppsFocus by remember { mutableStateOf<Set<String>>(emptySet()) }
    var blockedAppsRest by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(Unit) {
        // Загружаем список приложений
        val packageManager = context.packageManager
        val apps = packageManager.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { app ->
                // Только пользовательские приложения
                (app.flags and ApplicationInfo.FLAG_SYSTEM) == 0
            }
            .map { app ->
                BlockedApp(
                    packageName = app.packageName,
                    appName = app.loadLabel(packageManager).toString()
                )
            }
            .sortedBy { it.appName }

        installedApps = apps

        // Загружаем заблокированные приложения
        blockedAppsFocus = preferencesRepository.getBlockedAppsFocus().first()
        blockedAppsRest = preferencesRepository.getBlockedAppsRest().first()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        },
        containerColor = BackgroundDark
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Настройка звука
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF2D2D2D)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_sound_enabled),
                        fontSize = 16.sp,
                        color = Color.White
                    )
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = onSoundEnabledChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = GreenPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Заголовок блокировки
            Text(
                text = stringResource(R.string.settings_blocked_apps),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Табы для режимов
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color(0xFF2D2D2D),
                contentColor = Color.White
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Фокус", color = if (selectedTab == 0) RedPrimary else Color.Gray) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Отдых", color = if (selectedTab == 1) GreenPrimary else Color.Gray) }
                )
            }

            // Список приложений
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(BackgroundDark)
            ) {
                items(installedApps) { app ->
                    val isBlocked = if (selectedTab == 0) {
                        app.packageName in blockedAppsFocus
                    } else {
                        app.packageName in blockedAppsRest
                    }

                    AppListItem(
                        app = app.copy(isBlocked = isBlocked),
                        onToggle = { blocked ->
                            scope.launch {
                                if (selectedTab == 0) {
                                    val newSet = if (blocked) {
                                        blockedAppsFocus + app.packageName
                                    } else {
                                        blockedAppsFocus - app.packageName
                                    }
                                    blockedAppsFocus = newSet
                                    preferencesRepository.saveBlockedAppsFocus(newSet)
                                } else {
                                    val newSet = if (blocked) {
                                        blockedAppsRest + app.packageName
                                    } else {
                                        blockedAppsRest - app.packageName
                                    }
                                    blockedAppsRest = newSet
                                    preferencesRepository.saveBlockedAppsRest(newSet)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AppListItem(
    app: BlockedApp,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!app.isBlocked) }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = app.appName,
            fontSize = 16.sp,
            color = Color.White,
            modifier = Modifier.weight(1f)
        )

        Switch(
            checked = app.isBlocked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = RedPrimary
            )
        )
    }
    Divider(color = Color(0xFF3D3D3D), thickness = 1.dp)
}