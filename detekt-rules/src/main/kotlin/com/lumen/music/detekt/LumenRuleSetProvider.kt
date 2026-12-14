package com.lumen.music.detekt

import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

class LumenRuleSetProvider : RuleSetProvider {
    override val ruleSetId: RuleSetId = RuleSetId("lumen")

    override fun instance(): RuleSet = RuleSet(ruleSetId, listOf(::NoComments, ::HardCodedColor))
}
