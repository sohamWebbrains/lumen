package com.lumen.music.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.lumen.music.journeys.TARGET_PACKAGE
import com.lumen.music.journeys.collapsePlayer
import com.lumen.music.journeys.launchToHome
import com.lumen.music.journeys.openCollection
import com.lumen.music.journeys.playAndExpand
import com.lumen.music.journeys.scroll
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() =
        rule.collect(packageName = TARGET_PACKAGE, includeInStartupProfile = true) {
            pressHome()
            launchToHome()
        }

    @Test
    fun listeningJourney() =
        rule.collect(packageName = TARGET_PACKAGE) {
            pressHome()
            launchToHome()
            scroll("lumen_home")
            openCollection()
            playAndExpand()
            collapsePlayer()
        }
}
