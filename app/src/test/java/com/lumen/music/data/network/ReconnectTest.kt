package com.lumen.music.data.network

import com.google.common.truth.Truth.assertThat
import com.lumen.music.testutil.FakeConnectivity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReconnectTest {
    private val connectivity = FakeConnectivity()
    private val failed = MutableStateFlow(false)
    private var reloads = 0

    @Test
    fun given_failedPage_when_connectionReturns_then_reloadsOnce() =
        runTest(UnconfinedTestDispatcher()) {
            backgroundScope.launch { connectivity.reloadAfterReconnect(failed) { reloads++ } }
            connectivity.isOnline.value = false
            failed.value = true

            connectivity.isOnline.value = true

            assertThat(reloads).isEqualTo(1)
        }

    @Test
    fun given_requestStillRunning_when_itFailsAfterTheConnectionReturned_then_reloadsThen() =
        runTest(UnconfinedTestDispatcher()) {
            backgroundScope.launch { connectivity.reloadAfterReconnect(failed) { reloads++ } }
            connectivity.isOnline.value = false
            connectivity.isOnline.value = true
            assertThat(reloads).isEqualTo(0)

            failed.value = true

            assertThat(reloads).isEqualTo(1)
        }

    @Test
    fun given_stillFailingAfterTheReload_when_noNewReconnect_then_doesNotLoop() =
        runTest(UnconfinedTestDispatcher()) {
            backgroundScope.launch { connectivity.reloadAfterReconnect(failed) { reloads++ } }
            connectivity.isOnline.value = false
            failed.value = true
            connectivity.isOnline.value = true

            failed.value = false
            failed.value = true

            assertThat(reloads).isEqualTo(1)
        }

    @Test
    fun given_failureWhileOnline_when_neverOffline_then_waitsForTheUser() =
        runTest(UnconfinedTestDispatcher()) {
            backgroundScope.launch { connectivity.reloadAfterReconnect(failed) { reloads++ } }

            failed.value = true

            assertThat(reloads).isEqualTo(0)
        }

    @Test
    fun given_runningLoad_when_launchedAgain_then_sharesTheFirst() =
        runTest(UnconfinedTestDispatcher()) {
            val flight = SingleFlight<String>(backgroundScope)
            val gate = CompletableDeferred<Unit>()
            var runs = 0

            repeat(3) {
                flight.launch("trending") {
                    runs++
                    gate.await()
                }
            }

            assertThat(runs).isEqualTo(1)
            gate.complete(Unit)
            flight.launch("trending") { runs++ }
            assertThat(runs).isEqualTo(2)
        }

    @Test
    fun given_runningLoadThatSucceeds_when_neededAgainMeanwhile_then_noSecondRequest() =
        runTest(UnconfinedTestDispatcher()) {
            val flight = SingleFlight<String>(backgroundScope)
            val gate = CompletableDeferred<Unit>()
            var runs = 0
            var loaded = false
            flight.launch("trending") {
                runs++
                gate.await()
                loaded = true
            }

            repeat(4) { flight.launchIfStillNeeded("trending", { !loaded }) { runs++ } }
            gate.complete(Unit)

            assertThat(runs).isEqualTo(1)
        }

    @Test
    fun given_runningLoadThatFails_when_neededAgainMeanwhile_then_exactlyOneRetry() =
        runTest(UnconfinedTestDispatcher()) {
            val flight = SingleFlight<String>(backgroundScope)
            val gate = CompletableDeferred<Unit>()
            var runs = 0
            var loaded = false
            flight.launch("trending") {
                runs++
                gate.await()
            }

            repeat(4) {
                flight.launchIfStillNeeded("trending", { !loaded }) {
                    runs++
                    loaded = true
                }
            }
            gate.complete(Unit)

            assertThat(runs).isEqualTo(2)
        }
}
