package com.avero.atomicreminder.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.data.prefs.UserSettings
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AtomicReminderApplication
    val settings: StateFlow<UserSettings> = app.container.preferences.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        UserSettings(),
    )

    fun completeOnboarding() {
        viewModelScope.launch { app.container.preferences.setOnboardingComplete(true) }
    }
}
