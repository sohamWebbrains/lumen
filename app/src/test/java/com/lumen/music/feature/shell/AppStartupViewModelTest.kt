package com.lumen.music.feature.shell

import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.ThemeMode
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.testutil.MainDispatcherRule
import com.lumen.music.testutil.testPreferences
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppStartupViewModelTest {
    @get:Rule
    val mainRule = MainDispatcherRule(StandardTestDispatcher())

    private fun TestScope.viewModel(
        prefs: UserPreferences? = null,
        vararg tasks: StartupTask,
    ) = AppStartupViewModel(testPreferences(prefs), tasks.toSet(), backgroundScope)

    @Test
    fun given_firstLaunch_when_tasksFinish_then_readyForOnboarding() =
        runTest(mainRule.dispatcher) {
            var ran = 0
            val viewModel = viewModel(null, StartupTask { ran++ }, StartupTask { ran++ })

            assertThat(viewModel.state.value).isEqualTo(StartupState.Loading)
            advanceUntilIdle()

            assertThat(ran).isEqualTo(2)
            assertThat(viewModel.state.value).isEqualTo(StartupState.Ready(StartDestination.Onboarding, timedOut = false))
        }

    @Test
    fun given_onboardingDone_when_startupFinishes_then_readyForHome() =
        runTest(mainRule.dispatcher) {
            val viewModel = viewModel(UserPreferences(onboardingDone = true), StartupTask { delay(500) })

            advanceUntilIdle()

            assertThat(viewModel.state.value).isEqualTo(StartupState.Ready(StartDestination.Home, timedOut = false))
        }

    @Test
    fun given_slowTask_when_budgetElapses_then_continuesAnyway() =
        runTest(mainRule.dispatcher) {
            val viewModel = viewModel(UserPreferences(onboardingDone = true), StartupTask { awaitCancellation() })

            advanceTimeBy(AppStartupViewModel.STARTUP_BUDGET_MS - 1)
            runCurrent()
            assertThat(viewModel.state.value).isEqualTo(StartupState.Loading)

            advanceTimeBy(2)
            runCurrent()
            assertThat(viewModel.state.value).isEqualTo(StartupState.Ready(StartDestination.Home, timedOut = true))
        }

    @Test
    fun given_failingTask_when_startupRuns_then_stillReady() =
        runTest(mainRule.dispatcher) {
            val viewModel = viewModel(null, StartupTask { error("host discovery failed") })

            advanceUntilIdle()

            assertThat(viewModel.state.value).isEqualTo(StartupState.Ready(StartDestination.Onboarding, timedOut = false))
        }

    @Test
    fun given_savedAppearance_when_collected_then_preferencesExposeTheme() =
        runTest(mainRule.dispatcher) {
            val viewModel = viewModel(UserPreferences(themeMode = ThemeMode.Light, reduceMotion = true))

            advanceUntilIdle()

            assertThat(viewModel.preferences.value.themeMode).isEqualTo(ThemeMode.Light)
            assertThat(viewModel.preferences.value.reduceMotion).isTrue()
        }
}
