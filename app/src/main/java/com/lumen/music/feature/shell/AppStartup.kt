package com.lumen.music.feature.shell

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.data.local.prefs.UserPreferencesRepository
import com.lumen.music.data.repository.catching
import com.lumen.music.di.ApplicationScope
import com.lumen.music.navigation.LaunchRequest
import com.lumen.music.navigation.LaunchRequests
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

fun interface StartupTask {
    suspend fun run()
}

enum class StartDestination {
    Onboarding,
    Home,
}

sealed interface StartupState {
    data object Loading : StartupState

    data class Ready(
        val destination: StartDestination,
    ) : StartupState
}

@HiltViewModel
class AppStartupViewModel
    @Inject
    constructor(
        preferencesRepository: UserPreferencesRepository,
        tasks: Set<@JvmSuppressWildcards StartupTask>,
        @ApplicationScope appScope: CoroutineScope,
        private val launchRequests: LaunchRequests = LaunchRequests(),
    ) : ViewModel() {
        val launchRequest: StateFlow<LaunchRequest?> = launchRequests.pending

        fun launchRequestHandled() = launchRequests.consumed()

        private val mutableState = MutableStateFlow<StartupState>(StartupState.Loading)

        val state: StateFlow<StartupState> = mutableState.asStateFlow()

        val preferences: StateFlow<UserPreferences> =
            preferencesRepository.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

        init {
            viewModelScope.launch {
                tasks.forEach { task -> appScope.launch { catching { task.run() } } }
                val prefs = catching { preferencesRepository.current() }.getOrDefault(UserPreferences())
                val destination = if (prefs.onboardingDone) StartDestination.Home else StartDestination.Onboarding
                mutableState.value = StartupState.Ready(destination)
            }
        }
    }
