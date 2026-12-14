package com.lumen.music.detekt

import com.google.common.truth.Truth.assertThat
import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.Test

class HardCodedColorTest {
    private val rule = HardCodedColor(Config.empty)

    @Test
    fun given_hexColor_when_linted_then_reported() {
        val findings = rule.lint("""val accent = Color(0xFF8B7CFF)""", compile = false)

        assertThat(findings).hasSize(1)
    }

    @Test
    fun given_hexColorInsideAnotherCall_when_linted_then_reported() {
        val findings = rule.lint("""val fill = listOf(Color(0XFF000000), Color(0xFFFFFFFF).copy(alpha = 0.4f))""", compile = false)

        assertThat(findings).hasSize(2)
    }

    @Test
    fun given_namedOrComputedColor_when_linted_then_notReported() {
        val findings =
            rule.lint(
                """
                val a = Color.White
                val b = Color(swatch)
                val c = LumenTheme.colors.accent
                val mask = 0xFF
                """.trimIndent(),
                compile = false,
            )

        assertThat(findings).isEmpty()
    }
}
