package com.lumen.music.feature.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.GlassSectionHeader
import com.lumen.music.core.designsystem.component.LumenWordmark
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.rememberArtworkHandoff
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.domain.model.LocalPlaylistSummary
import com.lumen.music.feature.detail.trackCountText
import com.lumen.music.feature.home.ArtistBubble
import com.lumen.music.feature.shell.LocalBottomChromePadding
import com.lumen.music.feature.shell.LumenRootTags
import com.lumen.music.navigation.ContentTarget
import java.text.NumberFormat

object ProfileTags {
    const val SETTINGS = "profile_settings"
    const val AVATAR = "profile_avatar"
    const val NAME = "profile_name"
    const val EDIT = "profile_edit"
    const val PERIOD = "profile_period"
    const val MINUTES = "profile_minutes"
    const val GENRE = "profile_genre"
    const val ARTIST = "profile_artist"
    const val YEAR_BANNER = "profile_year_banner"
    const val PLAYLIST = "profile_playlist"
    const val EDIT_SHEET = "profile_edit_sheet"
    const val EDIT_PHOTO = "profile_edit_photo"
    const val EDIT_REMOVE = "profile_edit_remove"
    const val EDIT_NAME = "profile_edit_name"
    const val EDIT_SAVE = "profile_edit_save"
}

data class ProfileActions(
    val onSettings: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onPeriod: () -> Unit = {},
    val onYearInMusic: (Int) -> Unit = {},
    val onOpen: (ContentTarget) -> Unit = {},
    val onLibrary: () -> Unit = {},
    val onRecentlyPlayed: () -> Unit = {},
)

@Composable
fun ProfileScreen(
    onSettings: () -> Unit,
    onYearInMusic: (Int) -> Unit,
    onOpen: (ContentTarget) -> Unit,
    onLibrary: () -> Unit,
    onRecentlyPlayed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val overlays = LocalOverlayController.current
    val savedText = stringResource(R.string.edit_profile_saved)
    val failedText = stringResource(R.string.edit_profile_photo_failed)
    val errorIcon = LumenIcons.Error
    LaunchedEffect(viewModel, overlays) {
        viewModel.events.collect { event ->
            when (event) {
                ProfileEvent.Saved -> overlays.showToast(savedText)
                ProfileEvent.PhotoFailed -> overlays.showToast(failedText, errorIcon)
            }
        }
    }
    ProfileContent(
        state = state,
        actions =
            ProfileActions(
                onSettings = onSettings,
                onEdit = { if (state.loaded) overlays.showEditProfile(viewModel) },
                onPeriod = viewModel::nextPeriod,
                onYearInMusic = onYearInMusic,
                onOpen = onOpen,
                onLibrary = onLibrary,
                onRecentlyPlayed = onRecentlyPlayed,
            ),
        modifier = modifier,
    )
}

@Composable
fun ProfileContent(
    state: ProfileUiState,
    actions: ProfileActions,
    modifier: Modifier = Modifier,
) {
    val side = Modifier.padding(horizontal = LumenTheme.dimens.screenPadding)
    LazyColumn(
        modifier = modifier.fillMaxSize().testTag(LumenRootTags.PROFILE),
        contentPadding = PaddingValues(bottom = LocalBottomChromePadding.current + LumenTheme.dimens.sectionGap),
    ) {
        item(key = "header") { ProfileHeader(state, actions, side) }
        item(key = "stats") { StatCards(state, actions, side) }
        state.reviewYear?.let { year ->
            item(key = "year") { YearBanner(year, { actions.onYearInMusic(year) }, side.padding(top = BANNER_TOP)) }
        }
        if (state.playlists.isNotEmpty()) {
            item(key = "playlists") { PlaylistCards(state.playlists, actions, side) }
        }
        if (state.recentArtists.isNotEmpty()) {
            item(key = "artists") {
                GlassSectionHeader(
                    stringResource(R.string.profile_recent_artists),
                    side.padding(top = SECTION_TOP),
                    onMore = actions.onRecentlyPlayed,
                )
                Row(side.fillMaxWidth().padding(top = ARTISTS_TOP)) {
                    state.recentArtists.forEach { artist ->
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            ArtistBubble(artist, onClick = { actions.onOpen(ContentTarget.Artist(artist.key)) })
                        }
                    }
                    repeat(ProfileViewModel.RECENT_ARTISTS - state.recentArtists.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun ProfileHeader(
    state: ProfileUiState,
    actions: ProfileActions,
    modifier: Modifier,
) {
    val colors = LumenTheme.colors
    val playlists = pluralStringResource(R.plurals.profile_playlists, state.playlists.size, state.playlists.size)
    val following = stringResource(R.string.profile_following, state.followingCount)
    Column(modifier.fillMaxWidth().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().height(BAR_HEIGHT.withText()), verticalAlignment = Alignment.CenterVertically) {
            LumenWordmark()
            Spacer(Modifier.weight(1f))
            GlassIconButton(
                icon = LumenIcons.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                onClick = actions.onSettings,
                size = GEAR,
                modifier = Modifier.testTag(ProfileTags.SETTINGS),
            )
        }
        ProfileAvatar(
            uri = state.avatarUri,
            name = state.name,
            size = AVATAR,
            contentDescription = null,
            modifier = Modifier.testTag(ProfileTags.AVATAR),
        )
        Spacer(Modifier.height(NAME_TOP))
        Text(
            state.name.ifBlank { stringResource(R.string.profile_default_name) },
            style =
                LumenTheme.typography.bigTitle.copy(
                    fontSize = NAME_SIZE.sp,
                    lineHeight = NAME_LINE.sp,
                    fontWeight = FontWeight.Bold,
                ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.semantics { heading() }.testTag(ProfileTags.NAME),
        )
        Spacer(Modifier.height(SUMMARY_TOP))
        Text(
            stringResource(R.string.profile_summary, playlists, following),
            style = LumenTheme.typography.body,
            color = colors.textSecondary,
        )
        Spacer(Modifier.height(EDIT_TOP))
        BubbleButton(
            text = stringResource(R.string.profile_edit),
            onClick = actions.onEdit,
            leadingIcon = LumenIcons.Edit,
            height = EDIT_HEIGHT,
            tone = GlassTone.Thin,
            compact = true,
            modifier = Modifier.testTag(ProfileTags.EDIT),
        )
    }
}

@Composable
fun ProfileAvatar(
    uri: String?,
    name: String,
    size: Dp,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        CircleAvatar(
            model = uri,
            contentDescription = contentDescription,
            size = size,
            glowRing = true,
        )
        if (uri == null) {
            val initial = name.trim().firstOrNull()?.uppercase()
            if (initial == null) {
                Icon(
                    LumenIcons.PersonFilled,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * PERSON_FRACTION),
                )
            } else {
                Text(
                    initial,
                    style = LumenTheme.typography.display.copy(fontSize = (size.value * INITIAL_FRACTION).sp, fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
    }
}

@Composable
private fun StatCards(
    state: ProfileUiState,
    actions: ProfileActions,
    modifier: Modifier,
) {
    val summary = state.stats.summary
    val missing = stringResource(R.string.profile_no_value)
    val periodLabel =
        stringResource(
            when (state.stats.period) {
                ProfilePeriod.Year -> R.string.profile_period_year
                ProfilePeriod.Recent -> R.string.profile_period_recent
                ProfilePeriod.All -> R.string.profile_period_all
            },
        )
    val periodDescription = stringResource(R.string.cd_profile_period, periodLabel)
    Column(modifier) {
        Row(
            Modifier
                .height(PERIOD_HEIGHT.withText())
                .bubblyClickable(onClick = actions.onPeriod, depth = BubbleDepth.Subtle)
                .semantics(mergeDescendants = true) { contentDescription = periodDescription }
                .testTag(ProfileTags.PERIOD),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EyebrowText(periodLabel)
            Icon(LumenIcons.ExpandMore, null, tint = LumenTheme.colors.eyebrow, modifier = Modifier.size(PERIOD_ICON))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(STAT_GAP)) {
            StatCard(
                LumenIcons.Schedule,
                NumberFormat.getIntegerInstance().format(summary.minutes),
                stringResource(R.string.profile_minutes),
                Modifier.weight(1f).testTag(ProfileTags.MINUTES),
            )
            StatCard(
                LumenIcons.GraphicEq,
                summary.topGenre?.name ?: missing,
                stringResource(R.string.profile_top_genre),
                Modifier.weight(1f).testTag(ProfileTags.GENRE),
            )
            StatCard(
                LumenIcons.Mic,
                summary.topArtists.firstOrNull()?.artistName ?: missing,
                stringResource(R.string.profile_top_artist),
                Modifier.weight(1f).testTag(ProfileTags.ARTIST),
            )
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier,
) {
    val colors = LumenTheme.colors
    GlassCard(modifier.height(STAT_HEIGHT.withText()).semantics(mergeDescendants = true) {}, shape = LumenTheme.shapes.lg) {
        Column(Modifier.fillMaxSize().padding(horizontal = STAT_PADDING, vertical = STAT_VERTICAL)) {
            Icon(icon, contentDescription = null, tint = colors.eyebrow, modifier = Modifier.size(STAT_ICON))
            Spacer(Modifier.weight(1f))
            AnimatedContent(
                targetState = value,
                transitionSpec = { fadeIn() togetherWith fadeOut() using SizeTransform(clip = false) },
                label = "statValue",
            ) { shown ->
                BasicText(
                    text = shown,
                    style = LumenTheme.typography.rowTitle.copy(color = colors.textPrimary, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = STAT_MIN.sp, maxFontSize = STAT_MAX.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            BasicText(
                text = label,
                style = LumenTheme.typography.captionSmall.copy(color = colors.textSecondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = LABEL_MIN.sp, maxFontSize = LABEL_MAX.sp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun YearBanner(
    year: Int,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = LumenTheme.colors
    GlassCard(
        modifier.fillMaxWidth().height(BANNER_HEIGHT.withText()).testTag(ProfileTags.YEAR_BANNER),
        onClick = onClick,
        tone = GlassTone.Accent,
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = BANNER_PADDING), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.lumen_orb), contentDescription = null, modifier = Modifier.size(BANNER_ORB))
            Spacer(Modifier.width(BANNER_GAP))
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.profile_year_banner_title),
                    style = LumenTheme.typography.rowTitle,
                    color = colors.onAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.profile_year_banner_body, year),
                    style = LumenTheme.typography.caption,
                    color = colors.onAccent.copy(alpha = BANNER_BODY_ALPHA),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(LumenIcons.ChevronRight, contentDescription = null, tint = colors.onAccent)
        }
    }
}

@Composable
private fun PlaylistCards(
    playlists: List<LocalPlaylistSummary>,
    actions: ProfileActions,
    modifier: Modifier,
) {
    val padding = LumenTheme.dimens.screenPadding
    Column {
        GlassSectionHeader(
            stringResource(R.string.profile_public_playlists),
            modifier.padding(top = SECTION_TOP),
            onMore = actions.onLibrary,
        )
        Spacer(Modifier.height(CARDS_TOP))
        BoxWithConstraints {
            val width = (maxWidth - padding * 2 - STAT_GAP) / 2
            LazyRow(
                contentPadding = PaddingValues(horizontal = padding),
                horizontalArrangement = Arrangement.spacedBy(STAT_GAP),
            ) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistCard(playlist, width) {
                        actions.onOpen(ContentTarget.Playlist(LibraryRepository.localKey(playlist.id)))
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistCard(
    playlist: LocalPlaylistSummary,
    width: Dp,
    onClick: () -> Unit,
) {
    val handoff = rememberArtworkHandoff(playlist.artwork.best)
    GlassCard(
        Modifier.size(width, CARD_HEIGHT.withText()).testTag(ProfileTags.PLAYLIST),
        onClick = handoff.opening(onClick),
        tone = GlassTone.Thin,
        depth = BubbleDepth.Regular,
    ) {
        ArtworkImage(
            playlist.artwork.best,
            contentDescription = null,
            modifier = handoff.modifier.fillMaxSize(),
            shape = LumenTheme.shapes.lg,
            placeholder = rememberArtworkPlaceholder(playlist.id, null),
        )
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(Brush.verticalGradient(SCRIM_START to Color.Transparent, 1f to Color.Black.copy(alpha = SCRIM_ALPHA)))
            },
        )
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = CARD_INSET, vertical = CARD_BOTTOM)) {
            Text(
                playlist.title,
                style = LumenTheme.typography.rowTitle.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                trackCountText(playlist.trackCount),
                style = LumenTheme.typography.captionSmall,
                color = Color.White.copy(alpha = CARD_BODY_ALPHA),
                maxLines = 1,
            )
        }
    }
}

private const val NAME_SIZE = 30
private const val NAME_LINE = 38
private const val STAT_MAX = 19
private const val STAT_MIN = 12
private const val LABEL_MAX = 12
private const val LABEL_MIN = 9
private const val PERSON_FRACTION = 0.46f
private const val INITIAL_FRACTION = 0.42f
private const val SCRIM_START = 0.3f
private const val SCRIM_ALPHA = 0.65f
private const val CARD_BODY_ALPHA = 0.85f
private const val BANNER_BODY_ALPHA = 0.85f
private val BAR_HEIGHT = 48.dp
private val GEAR = 38.dp
private val AVATAR = 120.dp
private val NAME_TOP = 14.dp
private val SUMMARY_TOP = 4.dp
private val EDIT_TOP = 16.dp
private val EDIT_HEIGHT = 32.dp
private val PERIOD_HEIGHT = 36.dp
private val PERIOD_ICON = 16.dp
private val STAT_GAP = 8.dp
private val STAT_HEIGHT = 92.dp
private val STAT_PADDING = 12.dp
private val STAT_VERTICAL = 12.dp
private val STAT_ICON = 16.dp
private val BANNER_TOP = 14.dp
private val BANNER_HEIGHT = 72.dp
private val BANNER_PADDING = 16.dp
private val BANNER_ORB = 44.dp
private val BANNER_GAP = 12.dp
private val SECTION_TOP = 22.dp
private val CARDS_TOP = 6.dp
private val CARD_HEIGHT = 99.dp
private val CARD_INSET = 12.dp
private val CARD_BOTTOM = 9.dp
private val ARTISTS_TOP = 10.dp
