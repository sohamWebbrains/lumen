@file:Suppress("MatchingDeclarationName")

package com.lumen.music.feature.settings

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassSwitch
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.feature.shell.LocalBottomChromePadding

object SettingsPageTags {
    const val BACK = "settings_page_back"
}

@Composable
fun SettingsPage(
    eyebrow: String,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scroll: ScrollState = rememberScrollState(),
    backTag: String = SettingsPageTags.BACK,
    trailing: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .statusBarsPadding()
            .padding(horizontal = SettingsSide)
            .padding(bottom = LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap),
    ) {
        SettingsHeader(eyebrow, title, onBack, backTag = backTag, trailing = trailing)
        content()
    }
}

@Composable
fun SettingsHeader(
    eyebrow: String,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backTag: String = SettingsPageTags.BACK,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.height(BAR_HEIGHT.withText()), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = LumenIcons.ChevronLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = onBack,
                size = BUBBLE,
                modifier = Modifier.testTag(backTag),
            )
            Spacer(Modifier.width(EYEBROW_GAP))
            EyebrowText(eyebrow, Modifier.weight(1f))
            trailing()
        }
        Text(
            title,
            style =
                LumenTheme.typography.bigTitle.copy(
                    fontSize = TITLE_SIZE.sp,
                    lineHeight = TITLE_LINE.sp,
                    fontWeight = FontWeight.Bold,
                ),
            color = LumenTheme.colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP, bottom = TITLE_BOTTOM).semantics { heading() },
        )
    }
}

@Composable
fun SettingsSection(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text,
        style = LumenTheme.typography.sectionTitle.copy(fontSize = SECTION_SIZE.sp, fontWeight = FontWeight.Bold),
        color = LumenTheme.colors.textPrimary,
        modifier = modifier.padding(top = SECTION_TOP, bottom = SECTION_BOTTOM).semantics { heading() },
    )
}

@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    GlassSurface(modifier.fillMaxWidth(), shape = LumenTheme.shapes.lg, tone = GlassTone.Regular) {
        Column(Modifier.padding(vertical = GROUP_PADDING), content = content)
    }
}

@Composable
fun SettingsLink(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = ROW_HEIGHT.withText())
            .bubblyClickable(onClick = onClick, depth = BubbleDepth.Subtle)
            .padding(horizontal = ROW_SIDE),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.eyebrow, modifier = Modifier.size(ROW_ICON))
        Spacer(Modifier.width(ROW_ICON_GAP))
        Text(
            label,
            style = LumenTheme.typography.rowTitle.copy(fontWeight = FontWeight.Medium),
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Icon(LumenIcons.ChevronRight, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(CHEVRON))
    }
}

@Composable
fun SettingsToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().heightIn(min = TOGGLE_HEIGHT), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            style = LumenTheme.typography.body,
            color = LumenTheme.colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        GlassSwitch(checked, onCheckedChange, Modifier.testTag(tag), label = label)
    }
}

val SettingsSide = 21.dp
val SettingsCardGap = 18.dp
private const val TITLE_SIZE = 30
private const val TITLE_LINE = 38
private const val SECTION_SIZE = 21
private val BAR_HEIGHT = 60.dp
private val BUBBLE = 36.dp
private val EYEBROW_GAP = 12.dp
private val TITLE_TOP = 4.dp
private val TITLE_BOTTOM = 18.dp
private val SECTION_TOP = 26.dp
private val SECTION_BOTTOM = 10.dp
private val GROUP_PADDING = 4.dp
private val ROW_HEIGHT = 48.dp
private val TOGGLE_HEIGHT = 48.dp
private val ROW_SIDE = 14.dp
private val ROW_ICON = 20.dp
private val ROW_ICON_GAP = 12.dp
private val CHEVRON = 18.dp
