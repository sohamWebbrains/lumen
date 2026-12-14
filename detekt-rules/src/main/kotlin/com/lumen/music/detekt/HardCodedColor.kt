package com.lumen.music.detekt

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression

class HardCodedColor(
    config: Config,
) : Rule(config, DESCRIPTION) {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        if (expression.calleeExpression?.text != COLOR) return
        val argument =
            expression.valueArguments
                .firstOrNull()
                ?.getArgumentExpression()
                ?.text ?: return
        if (argument.startsWith(HEX, ignoreCase = true)) report(Finding(Entity.from(expression), DESCRIPTION))
    }

    companion object {
        const val DESCRIPTION = "Hard-coded colors are not allowed outside the theme files. Add a token to the theme instead."
        private const val COLOR = "Color"
        private const val HEX = "0x"
    }
}
