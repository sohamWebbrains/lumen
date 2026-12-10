package com.lumen.music.detekt

import com.google.common.truth.Truth.assertThat
import dev.detekt.api.Config
import dev.detekt.test.lint
import org.junit.Test

class NoCommentsTest {
    private val rule = NoComments(Config.empty)

    @Test
    fun given_lineComment_when_linted_then_reported() {
        val findings = rule.lint("""val a = 1 // note""", compile = false)

        assertThat(findings).hasSize(1)
    }

    @Test
    fun given_blockComment_when_linted_then_reported() {
        val findings =
            rule.lint(
                """
                /* note */
                val a = 1
                """.trimIndent(),
                compile = false,
            )

        assertThat(findings).hasSize(1)
    }

    @Test
    fun given_kdoc_when_linted_then_reported() {
        val findings =
            rule.lint(
                """
                /** Docs. */
                fun a() = Unit
                """.trimIndent(),
                compile = false,
            )

        assertThat(findings).hasSize(1)
    }

    @Test
    fun given_urlInsideString_when_linted_then_notReported() {
        val findings = rule.lint("""val url = "https://api.jamendo.com/v3.0/"""", compile = false)

        assertThat(findings).isEmpty()
    }

    @Test
    fun given_commentFreeCode_when_linted_then_notReported() {
        val findings = rule.lint("""fun sum(a: Int, b: Int) = a + b""", compile = false)

        assertThat(findings).isEmpty()
    }
}
