package com.focusapp.viewmodel

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusapp.data.model.AppMode
import com.focusapp.data.model.TimerState
import com.focusapp.data.repository.PreferencesRepository
import com.focusapp.service.TimerService
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesRepository = PreferencesRepository(application)

    private val _selectedMode = MutableStateFlow(AppMode.FOCUS)
    val selectedMode: StateFlow<AppMode> = _selectedMode.asStateFlow()

    private val _focusMinutes = MutableStateFlow(25)
    val focusMinutes: StateFlow<Int> = _focusMinutes.asStateFlow()

    private val _restMinutes = MutableStateFlow(5)
    val restMinutes: StateFlow<Int> = _restMinutes.asStateFlow()

    private val _timerState = MutableStateFlow<TimerState>(TimerState.Idle)
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    val currentMinutes: StateFlow<Int> = combine(
        selectedMode,
        focusMinutes,
        restMinutes
    ) { mode, focus, rest ->
        when (mode) {
            AppMode.FOCUS -> focus
            AppMode.REST -> rest
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 25)

    private val timerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                TimerService.BROADCAST_TIMER_UPDATE -> {
                    val remaining = intent.getIntExtra(TimerService.EXTRA_REMAINING_MINUTES, 0)
                    updateTimerState(remaining)
                }
                TimerService.BROADCAST_TIMER_FINISHED -> {
                    resetTimer()
                }
            }
        }
    }

    init {
        loadPreferences()
        registerTimerReceiver()
    }

    private fun loadPreferences() {
        viewModelScope.launch {
            preferencesRepository.getFocusMinutes().collect { minutes ->
                _focusMinutes.value = minutes
            }
        }

        viewModelScope.launch {
            preferencesRepository.getRestMinutes().collect { minutes ->
                _restMinutes.value = minutes
            }
        }

        viewModelScope.launch {
            preferencesRepository.getLastMode().collect { mode ->
                _selectedMode.value = mode
            }
        }

        viewModelScope.launch {
            preferencesRepository.isSoundEnabled().collect { enabled ->
                _soundEnabled.value = enabled
            }
        }
    }

    private fun registerTimerReceiver() {
        val filter = IntentFilter().apply {
            addAction(TimerService.BROADCAST_TIMER_UPDATE)
            addAction(TimerService.BROADCAST_TIMER_FINISHED)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getApplication<Application>().registerReceiver(
                timerReceiver,
                filter,
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            getApplication<Application>().registerReceiver(timerReceiver, filter)
        }
    }

    fun selectMode(mode: AppMode) {
        if (_timerState.value is TimerState.Idle) {
            _selectedMode.value = mode
            viewModelScope.launch {
                preferencesRepository.saveLastMode(mode)
            }
        }
    }

    fun setFocusMinutes(minutes: Int) {
        _focusMinutes.value = minutes
        viewModelScope.launch {
            preferencesRepository.saveFocusMinutes(minutes)
        }
    }

    fun setRestMinutes(minutes: Int) {
        _restMinutes.value = minutes
        viewModelScope.launch {
            preferencesRepository.saveRestMinutes(minutes)
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        _soundEnabled.value = enabled
        viewModelScope.launch {
            preferencesRepository.setSoundEnabled(enabled)
        }
    }

    fun startTimer() {
        val mode = _selectedMode.value
        val minutes = when (mode) {
            AppMode.FOCUS -> _focusMinutes.value
            AppMode.REST -> _restMinutes.value
        }

        _timerState.value = TimerState.Running(
            mode = mode,
            totalMinutes = minutes,
            remainingMinutes = minutes
        )

        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_START
            putExtra(TimerService.EXTRA_MODE, mode)
            putExtra(TimerService.EXTRA_MINUTES, minutes)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getApplication<Application>().startForegroundService(intent)
        } else {
            getApplication<Application>().startService(intent)
        }
    }

    fun resetTimer() {
        _timerState.value = TimerState.Idle

        val intent = Intent(getApplication(), TimerService::class.java).apply {
            action = TimerService.ACTION_STOP
        }
        getApplication<Application>().startService(intent)
    }

    private fun updateTimerState(remainingMinutes: Int) {
        val currentState = _timerState.value
        if (currentState is TimerState.Running) {
            _timerState.value = currentState.copy(remainingMinutes = remainingMinutes)
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            getApplication<Application>().unregisterReceiver(timerReceiver)
        } catch (e: Exception) {
            // Receiver already unregistered
        }
    }
}