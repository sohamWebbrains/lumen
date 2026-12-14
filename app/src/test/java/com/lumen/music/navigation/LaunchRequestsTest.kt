package com.lumen.music.navigation

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LaunchRequestsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val requests = LaunchRequests()

    @Test
    fun given_notificationIntent_when_handled_then_pendingUntilConsumed() {
        requests.handle(LaunchRequests.whatsNewIntent(context))
        assertThat(requests.pending.value).isEqualTo(LaunchRequest.WhatsNew)

        requests.consumed()
        assertThat(requests.pending.value).isNull()
    }

    @Test
    fun given_ordinaryOrRecentsLaunch_when_handled_then_ignored() {
        requests.handle(null)
        requests.handle(Intent(Intent.ACTION_MAIN))
        requests.handle(LaunchRequests.whatsNewIntent(context).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY))

        assertThat(requests.pending.value).isNull()
    }
}
