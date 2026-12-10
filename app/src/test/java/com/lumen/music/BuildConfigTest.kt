package com.lumen.music

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class BuildConfigTest {
    @Test
    fun given_localProperties_when_buildConfigGenerated_then_jamendoClientIdIsPresent() {
        assertThat(BuildConfig.JAMENDO_CLIENT_ID).isNotEmpty()
    }

    @Test
    fun given_localProperties_when_buildConfigGenerated_then_audiusAppNameIsLumen() {
        assertThat(BuildConfig.AUDIUS_APP_NAME).isEqualTo("Lumen")
    }

    @Test
    fun given_debugBuild_when_buildConfigGenerated_then_fixtureModeIsAvailable() {
        assertThat(BuildConfig.FIXTURE_MODE_AVAILABLE).isTrue()
    }
}
