package com.kingtech1120.gravity.feature.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kingtech1120.gravity.core.datastore.GravityPreferencesDataSource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class SplashUiState(
    val isLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val startupSoundEnabled: Boolean = true,
)

@HiltViewModel
class SplashViewModel @Inject constructor(
    preferencesDataSource: GravityPreferencesDataSource,
) : ViewModel() {
    val uiState: StateFlow<SplashUiState> = preferencesDataSource.preferences
        .map { prefs ->
            SplashUiState(
                isLoaded = true,
                onboardingCompleted = prefs.onboardingCompleted,
                startupSoundEnabled = prefs.startupSoundEnabled,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SplashUiState(),
        )
}
