package com.focusapp.service

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.LayoutInflater
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.focusapp.R
import com.focusapp.data.model.AppMode
import com.focusapp.data.repository.PreferencesRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class AppBlockingService : AccessibilityService() {

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private lateinit var preferencesRepository: PreferencesRepository

    private var isBlocking = false
    private var currentMode: AppMode? = null
    private var blockedApps: Set<String> = emptySet()

    private var overlayView: android.view.View? = null
    private var windowManager: WindowManager? = null

    private val blockingReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                "com.focusapp.START_BLOCKING" -> {
                    val modeName = intent.getStringExtra("MODE")
                    currentMode = modeName?.let { AppMode.valueOf(it) }
                    startBlocking()
                }
                "com.focusapp.STOP_BLOCKING" -> {
                    stopBlocking()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = PreferencesRepository(this)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val filter = IntentFilter().apply {
            addAction("com.focusapp.START_BLOCKING")
            addAction("com.focusapp.STOP_BLOCKING")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(blockingReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(blockingReceiver, filter)
        }
    }

    private fun startBlocking() {
        isBlocking = true
        serviceScope.launch {
            blockedApps = when (currentMode) {
                AppMode.FOCUS -> preferencesRepository.getBlockedAppsFocus().first()
                AppMode.REST -> preferencesRepository.getBlockedAppsRest().first()
                null -> emptySet()
            }
        }
    }

    private fun stopBlocking() {
        isBlocking = false
        currentMode = null
        blockedApps = emptySet()
        hideOverlay()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!isBlocking || event == null) return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val packageName = event.packageName?.toString() ?: return

            if (packageName in blockedApps && packageName != this.packageName) {
                showBlockingOverlay()
            }
        }
    }

    private fun showBlockingOverlay() {
        if (overlayView != null) return // Уже показан

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        overlayView = createOverlayView()
        windowManager?.addView(overlayView, params)

        // Возвращаем пользователя в наше приложение
        returnToApp()
    }

    private fun createOverlayView(): android.view.View {
        val view = LayoutInflater.from(this).inflate(
            android.R.layout.simple_list_item_1,
            null
        )

        // Создаем простой overlay вручную
        val layout = android.widget.FrameLayout(this).apply {
            setBackgroundColor(0xCC000000.toInt()) // Полупрозрачный черный
            layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setPadding(48, 96, 48, 96)
        }

        val container = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            layoutParams = android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val message = TextView(this).apply {
            text = getString(R.string.blocking_message)
            textSize = 24f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 48)
        }

        val button = Button(this).apply {
            text = getString(R.string.blocking_button_ok)
            textSize = 18f
            setPadding(64, 24, 64, 24)
            setOnClickListener {
                hideOverlay()
            }
        }

        container.addView(message)
        container.addView(button)
        layout.addView(container)

        return layout
    }

    private fun hideOverlay() {
        overlayView?.let {
            windowManager?.removeView(it)
            overlayView = null
        }
    }

    private fun returnToApp() {
        val intent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        // Требуется для AccessibilityService
    }

    override fun onDestroy() {
        super.onDestroy()
        unregisterReceiver(blockingReceiver)
        hideOverlay()
        serviceScope.cancel()
    }
}