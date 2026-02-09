package com.focusapp.data.model

sealed class TimerState {
    object Idle : TimerState()
    data class Running(
        val mode: AppMode,
        val totalMinutes: Int,
        val remainingMinutes: Int
    ) : TimerState()
}