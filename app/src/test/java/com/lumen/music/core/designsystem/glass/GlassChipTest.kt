package com.lumen.music.core.designsystem.glass

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.core.designsystem.theme.LumenTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class GlassChipTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun given_unselectedChip_when_clicked_then_togglesOnAndOff() {
        var changes = 0
        composeRule.setContent {
            LumenTheme {
                var selected by remember { mutableStateOf(false) }
                GlassChip(label = "Lo-fi", selected = selected, onSelectedChange = {
                    selected = it
                    changes++
                })
            }
        }
        val chip = composeRule.onNodeWithText("Lo-fi")

        chip.assertIsOff().performClick()
        chip.assertIsOn().performClick()
        chip.assertIsOff()
        assertThat(changes).isEqualTo(2)
    }

    @Test
    fun given_chip_when_inspected_then_exposesCheckboxRole() {
        composeRule.setContent {
            LumenTheme { GlassChip(label = "Jazz", selected = true, onSelectedChange = {}) }
        }

        composeRule
            .onNodeWithText("Jazz")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
            .assertIsOn()
    }

    @Test
    fun given_disabledChip_when_clicked_then_noChange() {
        var changed = false
        composeRule.setContent {
            LumenTheme { GlassChip(label = "Indie", selected = false, onSelectedChange = { changed = true }, enabled = false) }
        }

        composeRule.onNodeWithText("Indie").assertIsNotEnabled().performClick()

        assertThat(changed).isFalse()
    }
}
