package com.focusapp.data.model

data class BlockedApp(
    val packageName: String,
    val appName: String,
    val isBlocked: Boolean = false
)