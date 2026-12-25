package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.LampSoundEngine
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val lampSoundEngine: LampSoundEngine
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserPreferences()
        )

    fun toggleDarkModeWithLamp(currentDarkMode: Boolean) {
        val nextDark = !currentDarkMode
        if (preferences.value.isSoundEnabled) {
            lampSoundEngine.playLampToggle(turningDarkModeOn = nextDark)
        }
        viewModelScope.launch {
            preferencesRepository.setDarkMode(nextDark)
        }
    }

    fun toggleCalmMode() {
        val next = !preferences.value.isCalmMode
        viewModelScope.launch {
            preferencesRepository.setCalmMode(next)
        }
    }

    fun toggleSoundEnabled() {
        val next = !preferences.value.isSoundEnabled
        if (next) {
            lampSoundEngine.playLampToggle(turningDarkModeOn = false)
        }
        viewModelScope.launch {
            preferencesRepository.setSoundEnabled(next)
        }
    }

    fun playTestChime() {
        lampSoundEngine.playLampToggle(turningDarkModeOn = false)
    }
}
