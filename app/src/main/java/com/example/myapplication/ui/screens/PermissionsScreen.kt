package com.focusapp.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.focusapp.ui.theme.BackgroundDark
import com.focusapp.ui.theme.GreenPrimary
import com.focusapp.util.PermissionHelper

@Composable
fun PermissionsScreen(
    onAllPermissionsGranted: () -> Unit
) {
    val context = LocalContext.current

    var hasUsageStats by remember { mutableStateOf(PermissionHelper.hasUsageStatsPermission(context)) }
    var hasOverlay by remember { mutableStateOf(PermissionHelper.hasOverlayPermission(context)) }
    var hasAccessibility by remember { mutableStateOf(PermissionHelper.hasAccessibilityPermission(context)) }
    var hasNotification by remember { mutableStateOf(PermissionHelper.hasNotificationPermission(context)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotification = isGranted
    }

    LaunchedEffect(hasUsageStats, hasOverlay, hasAccessibility, hasNotification) {
        if (hasUsageStats && hasOverlay && hasAccessibility && hasNotification) {
            onAllPermissionsGranted()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = stringResource(R.string.permission_title),
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Text(
                text = "Приложению нужны эти разрешения для работы",
                fontSize = 16.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Usage Stats Permission
            PermissionCard(
                title = stringResource(R.string.permission_usage_stats_title),
                description = stringResource(R.string.permission_usage_stats_desc),
                isGranted = hasUsageStats,
                onGrantClick = {
                    PermissionHelper.openUsageStatsSettings(context)
                },
                onCheckAgain = {
                    hasUsageStats = PermissionHelper.hasUsageStatsPermission(context)
                }
            )

            // Overlay Permission
            PermissionCard(
                title = stringResource(R.string.permission_overlay_title),
                description = stringResource(R.string.permission_overlay_desc),
                isGranted = hasOverlay,
                onGrantClick = {
                    PermissionHelper.openOverlaySettings(context)
                },
                onCheckAgain = {
                    hasOverlay = PermissionHelper.hasOverlayPermission(context)
                }
            )

            // Accessibility Permission
            PermissionCard(
                title = stringResource(R.string.permission_accessibility_title),
                description = stringResource(R.string.permission_accessibility_desc),
                isGranted = hasAccessibility,
                onGrantClick = {
                    PermissionHelper.openAccessibilitySettings(context)
                },
                onCheckAgain = {
                    hasAccessibility = PermissionHelper.hasAccessibilityPermission(context)
                }
            )

            // Notification Permission (Android 13+)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionCard(
                    title = stringResource(R.string.permission_notification_title),
                    description = stringResource(R.string.permission_notification_desc),
                    isGranted = hasNotification,
                    onGrantClick = {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                    onCheckAgain = {
                        hasNotification = PermissionHelper.hasNotificationPermission(context)
                    }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    isGranted: Boolean,
    onGrantClick: () -> Unit,
    onCheckAgain: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF2D2D2D)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )

            Text(
                text = description,
                fontSize = 14.sp,
                color = Color.Gray
            )

            if (isGranted) {
                Text(
                    text = stringResource(R.string.permission_granted),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = GreenPrimary
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onGrantClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GreenPrimary
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.permission_grant))
                    }

                    OutlinedButton(
                        onClick = onCheckAgain,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Проверить", color = Color.White)
                    }
                }
            }
        }
    }
}