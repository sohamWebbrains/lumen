package com.lumen.music.detekt

import com.intellij.psi.PsiComment
import com.intellij.psi.PsiElement
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule

class NoComments(
    config: Config,
) : Rule(config, DESCRIPTION) {
    override fun visitElement(element: PsiElement) {
        if (element is PsiComment) {
            report(Finding(Entity.from(element), DESCRIPTION))
            return
        }
        super.visitElement(element)
    }

    companion object {
        const val DESCRIPTION = "Comments are not allowed. Express intent through naming and structure instead."
    }
}
