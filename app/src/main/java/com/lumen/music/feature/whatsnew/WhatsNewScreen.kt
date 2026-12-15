package com.lumen.music.feature.whatsnew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassPill
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.StretchyPullRefresh
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.data.releases.description
import com.lumen.music.data.releases.eyebrow
import com.lumen.music.domain.model.MusicUpdate
import com.lumen.music.domain.model.UpdateTarget
import com.lumen.music.domain.model.UpdateTargetKind
import com.lumen.music.domain.releases.AgedUpdate
import com.lumen.music.domain.releases.UpdateAge
import com.lumen.music.feature.library.currentLocale
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.navigation.ContentTarget
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object WhatsNewTags {
    const val SCREEN = "whats_new_screen"
    const val BACK = "whats_new_back"
    const val MARK_ALL = "whats_new_mark_all"
    const val CARD = "whats_new_card"
    const val UNREAD = "whats_new_unread"
    const val EMPTY = "whats_new_empty"
}

data class WhatsNewActions(
    val onBack: () -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onMarkAll: () -> Unit = {},
    val onOpen: (MusicUpdate) -> Unit = {},
)

fun UpdateTarget.contentTarget(): ContentTarget =
    when (kind) {
        UpdateTargetKind.Album -> ContentTarget.Album(key)
        UpdateTargetKind.Artist -> ContentTarget.Artist(key)
        UpdateTargetKind.Playlist -> ContentTarget.Playlist(key)
    }

@Composable
fun WhatsNewScreen(
    onBack: () -> Unit,
    onOpen: (ContentTarget) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WhatsNewViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    val nothingNew = stringResource(R.string.updates_none_found)
    val offline = stringResource(R.string.updates_offline)
    val failed = stringResource(R.string.updates_failed)
    val offlineIcon = LumenIcons.CloudOff
    val errorIcon = LumenIcons.Error
    LaunchedEffect(viewModel, overlays) {
        viewModel.events.collect { event ->
            when (event) {
                WhatsNewEvent.NothingNew -> overlays.showToast(nothingNew)
                WhatsNewEvent.Offline -> overlays.showToast(offline, offlineIcon)
                WhatsNewEvent.Failed -> overlays.showToast(failed, errorIcon)
            }
        }
    }
    WhatsNewContent(
        state = state,
        actions =
            WhatsNewActions(
                onBack = onBack,
                onRefresh = viewModel::refresh,
                onMarkAll = viewModel::markAllRead,
                onOpen = { update ->
                    viewModel.markRead(update)
                    update.target?.let { onOpen(it.contentTarget()) }
                },
            ),
        modifier = modifier,
    )
}

@Composable
fun WhatsNewContent(
    state: WhatsNewUiState,
    actions: WhatsNewActions,
    modifier: Modifier = Modifier,
) {
    StretchyPullRefresh(isRefreshing = state.refreshing, onRefresh = actions.onRefresh, modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(WhatsNewTags.SCREEN),
            contentPadding = PaddingValues(bottom = LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap),
        ) {
            item(key = "top") { Header(state.sections.hasUnread, actions) }
            if (state.loaded && state.sections.isEmpty) {
                item(key = "empty") {
                    EmptyState(
                        icon = LumenIcons.Notifications,
                        title = stringResource(R.string.updates_empty_title),
                        body = stringResource(R.string.updates_empty_body),
                        modifier = Modifier.padding(top = EMPTY_TOP).testTag(WhatsNewTags.EMPTY),
                    )
                }
            }
            section("today", R.string.updates_today, state.sections.today, actions)
            section("earlier", R.string.updates_earlier, state.sections.earlier, actions)
        }
    }
}

private fun LazyListScope.section(
    key: String,
    title: Int,
    updates: List<AgedUpdate>,
    actions: WhatsNewActions,
) {
    if (updates.isEmpty()) return
    item(key = key) {
        EyebrowText(
            stringResource(title),
            Modifier.padding(horizontal = SIDE).padding(top = SECTION_TOP, bottom = SECTION_BOTTOM).semantics { heading() },
        )
    }
    items(updates, key = { it.update.id }) { aged ->
        UpdateCard(
            aged,
            onClick = { actions.onOpen(aged.update) },
            modifier = Modifier.animateItem().padding(horizontal = SIDE).padding(bottom = CARD_GAP),
        )
    }
}

@Composable
private fun Header(
    hasUnread: Boolean,
    actions: WhatsNewActions,
) {
    Column(Modifier.statusBarsPadding().padding(horizontal = SIDE)) {
        Row(Modifier.height(BAR_HEIGHT.withText()), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = LumenIcons.ChevronLeft,
                contentDescription = stringResource(R.string.cd_back),
                onClick = actions.onBack,
                size = BUBBLE,
                modifier = Modifier.testTag(WhatsNewTags.BACK),
            )
            Spacer(Modifier.width(EYEBROW_GAP))
            EyebrowText(stringResource(R.string.updates_eyebrow), Modifier.weight(1f))
            if (hasUnread) {
                GlassPill(
                    label = stringResource(R.string.updates_mark_all),
                    onClick = actions.onMarkAll,
                    height = MARK_HEIGHT,
                    modifier = Modifier.testTag(WhatsNewTags.MARK_ALL),
                )
            }
        }
        Text(
            stringResource(R.string.updates_title),
            style =
                LumenTheme.typography.bigTitle.copy(
                    fontSize = TITLE_SIZE.sp,
                    lineHeight = TITLE_LINE.sp,
                    fontWeight = FontWeight.Bold,
                ),
            color = LumenTheme.colors.textPrimary,
            modifier = Modifier.padding(top = TITLE_TOP).semantics { heading() },
        )
    }
}

@Composable
private fun UpdateCard(
    aged: AgedUpdate,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LumenTheme.colors
    val typography = LumenTheme.typography
    val resources = LocalResources.current
    val update = aged.update
    val handoff = rememberArtworkHandoff(update.artworkUrl, enabled = update.target != null)
    GlassCard(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = CARD_HEIGHT)
                .testTag(WhatsNewTags.CARD),
        onClick = handoff.opening(onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(Modifier.padding(CARD_PADDING), verticalAlignment = Alignment.CenterVertically) {
            ArtworkImage(
                update.artworkUrl,
                contentDescription = null,
                modifier = handoff.modifier.size(ART),
                shape = LumenTheme.shapes.sm,
                placeholder = rememberArtworkPlaceholder(update.target?.key ?: update.title, null),
            )
            Spacer(Modifier.width(ART_GAP))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NEW_GAP)) {
                    EyebrowText(update.eyebrow(resources), Modifier.weight(1f))
                    if (!update.read) NewMark()
                }
                Text(
                    update.title,
                    style = typography.rowTitle.copy(fontSize = CARD_TITLE.sp, lineHeight = CARD_TITLE_LINE.sp),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = CARD_TITLE_TOP),
                )
                Text(
                    update.description(resources),
                    style = typography.caption,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    ageText(aged.age),
                    style = typography.captionSmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(top = AGE_TOP),
                )
            }
        }
    }
}

@Composable
private fun NewMark() {
    val glow = LumenTheme.colors.accentGlow
    Text(
        stringResource(R.string.updates_new),
        style = LumenTheme.typography.captionSmall.copy(fontWeight = FontWeight.Medium),
        color = LumenTheme.colors.eyebrow,
        modifier = Modifier.testTag(WhatsNewTags.UNREAD),
    )
    Spacer(
        Modifier.size(DOT).drawBehind {
            drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = GLOW_ALPHA), Color.Transparent), radius = size.width), size.width)
            drawCircle(glow)
        },
    )
}

@Composable
private fun ageText(
    age: UpdateAge,
    locale: Locale = currentLocale(),
): String =
    when (age) {
        UpdateAge.JustNow -> stringResource(R.string.updates_just_now)
        is UpdateAge.Minutes -> stringResource(R.string.updates_minutes_ago, age.count)
        is UpdateAge.Hours -> stringResource(R.string.updates_hours_ago, age.count)
        UpdateAge.Yesterday -> stringResource(R.string.updates_yesterday)
        is UpdateAge.Weekday -> age.day.getDisplayName(TextStyle.SHORT, locale)
        is UpdateAge.OnDate -> DateTimeFormatter.ofPattern("d MMM", locale).format(age.date)
    }

private const val TITLE_SIZE = 34
private const val TITLE_LINE = 42
private const val CARD_TITLE = 18
private const val CARD_TITLE_LINE = 24
private const val GLOW_ALPHA = 0.55f
private val SIDE = 20.dp
private val BAR_HEIGHT = 48.dp
private val BUBBLE = 36.dp
private val EYEBROW_GAP = 10.dp
private val MARK_HEIGHT = 32.dp
private val TITLE_TOP = 8.dp
private val SECTION_TOP = 14.dp
private val SECTION_BOTTOM = 10.dp
private val CARD_GAP = 14.dp
private val CARD_HEIGHT = 110.dp
private val CARD_PADDING = 12.dp
private val CARD_TITLE_TOP = 6.dp
private val ART = 70.dp
private val ART_GAP = 12.dp
private val AGE_TOP = 4.dp
private val NEW_GAP = 7.dp
private val DOT = 6.dp
private val EMPTY_TOP = 48.dp
