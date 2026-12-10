package com.lumen.music.gallery

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.component.CircleAvatar
import com.lumen.music.core.designsystem.component.EmptyState
import com.lumen.music.core.designsystem.component.EyebrowText
import com.lumen.music.core.designsystem.component.GlassSectionHeader
import com.lumen.music.core.designsystem.component.SourceBadge
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassIconButton
import com.lumen.music.core.designsystem.glass.GlassNavBar
import com.lumen.music.core.designsystem.glass.GlassRow
import com.lumen.music.core.designsystem.glass.GlassSnackbar
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.GlassSwitch
import com.lumen.music.core.designsystem.glass.GlassTextField
import com.lumen.music.core.designsystem.glass.GlassTopBar
import com.lumen.music.core.designsystem.glass.JellySlider
import com.lumen.music.core.designsystem.glass.LikeButton
import com.lumen.music.core.designsystem.glass.NavBarItem
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.glass.SeekBar
import com.lumen.music.core.designsystem.glass.SegmentedPills
import com.lumen.music.core.designsystem.glass.ShimmerGlass
import com.lumen.music.core.designsystem.glass.rememberCollapseFraction
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.LocalOverlayController
import com.lumen.music.domain.model.SourceId

val ComponentSections =
    listOf(
        GallerySection("brand", "Brand") { BrandSection() },
        GallerySection("typography", "Typography") { TypographySection() },
        GallerySection("surface", "GlassSurface tones") { SurfaceSection() },
        GallerySection("card", "GlassCard") { CardSection() },
        GallerySection("row", "GlassRow") { RowSection() },
        GallerySection("chip", "GlassChip · M5 chip pop") { ChipSection() },
        GallerySection("icon_button", "GlassIconButton") { IconButtonSection() },
        GallerySection("bubble_button", "BubbleButton") { BubbleButtonSection() },
        GallerySection("play_bubble", "PlayBubble · M8 breathe") { PlayBubbleSection() },
        GallerySection("like", "LikeButton · M9 like burst") { LikeSection() },
        GallerySection("text_field", "GlassTextField") { TextFieldSection() },
        GallerySection("switch", "GlassSwitch") { SwitchSection() },
        GallerySection("slider", "JellySlider · M4") { SliderSection() },
        GallerySection("seek_bar", "SeekBar · M4") { SeekBarSection() },
        GallerySection("segmented", "SegmentedPills · M3 liquid") { SegmentedSection() },
        GallerySection("header", "GlassSectionHeader · EyebrowText") { HeaderSection() },
        GallerySection("artwork", "ArtworkImage · CircleAvatar") { ArtworkSection() },
        GallerySection("source_badge", "SourceBadge") { SourceBadgeSection() },
        GallerySection("nav_bar", "GlassNavBar · M3 liquid") { NavBarSection() },
        GallerySection("top_bar", "GlassTopBar") { TopBarSection() },
        GallerySection("sheet", "GlassSheet · M6 stretchy sheet") { SheetSection() },
        GallerySection("dialog", "GlassDialog") { DialogSection() },
        GallerySection("snackbar", "GlassSnackbar") { SnackbarSection() },
        GallerySection("empty_state", "EmptyState") { EmptyStateSection() },
        GallerySection("shimmer", "ShimmerGlass") { ShimmerSection() },
    )

@Composable
private fun BrandSection() {
    val colors = LumenTheme.colors
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.lumen_orb), contentDescription = null, modifier = Modifier.size(72.dp))
        Image(
            painterResource(if (colors.isDark) R.drawable.lumen_wordmark_white else R.drawable.lumen_wordmark_ink),
            contentDescription = "Lumen wordmark",
            modifier = Modifier.width(120.dp),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.lumen_mark_flat), contentDescription = null, modifier = Modifier.size(40.dp))
        Image(
            painterResource(R.drawable.ic_launcher_monochrome),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.textPrimary),
            modifier = Modifier.size(48.dp),
        )
        Icon(painterResource(R.drawable.ic_stat_lumen), contentDescription = null, tint = colors.textPrimary)
        if (colors.isDark) {
            Image(painterResource(R.drawable.lumen_lockup_horizontal_white), contentDescription = null, modifier = Modifier.width(140.dp))
        }
    }
}

@Composable
private fun TypographySection() {
    val type = LumenTheme.typography
    val colors = LumenTheme.colors
    Column {
        Text("18,240", style = type.display, color = colors.textPrimary)
        Text("Good evening", style = type.bigTitle, color = colors.textPrimary)
        Text("Made for you", style = type.sectionTitle, color = colors.textPrimary)
        Text("Apricot Receiver", style = type.rowTitle, color = colors.textPrimary)
        Text("Paper boats of amber turn under the rain.", style = type.body, color = colors.textSecondary)
        Text("Iona Veyl · 3:48", style = type.caption, color = colors.textTertiary)
        EyebrowText("Playing from playlist")
    }
}

@Composable
private fun SurfaceSection() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassTone.entries.forEach { tone ->
            GlassSurface(Modifier.weight(1f).height(72.dp), tone = tone, contentAlignment = Alignment.Center) {
                Text(tone.name, style = LumenTheme.typography.caption, color = LumenTheme.colors.textPrimary)
            }
        }
    }
}

@Composable
private fun CardSection() {
    var taps by remember { mutableIntStateOf(0) }
    Row(horizontalArrangement = Arrangement.spacedBy(LumenTheme.dimens.shortcutGap)) {
        listOf("Afterglow Index", "Violet Current").forEach { title ->
            GlassCard(
                modifier = Modifier.weight(1f).height(LumenTheme.dimens.shortcutHeight),
                onClick = { taps++ },
                shape = LumenTheme.shapes.pill,
            ) {
                Row(Modifier.fillMaxSize().padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ArtworkImage(null, null, Modifier.size(36.dp), shape = LumenTheme.shapes.circle)
                    Spacer(Modifier.width(10.dp))
                    Text(title, style = LumenTheme.typography.bodyStrong, color = LumenTheme.colors.textPrimary, maxLines = 1)
                }
            }
        }
    }
    GlassCard(Modifier.fillMaxWidth().height(140.dp), onClick = { taps++ }) {
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
            Text("Daily Mix 1", style = LumenTheme.typography.sectionTitle, color = LumenTheme.colors.textPrimary)
            Text("Ambient · Lo-fi · tapped $taps", style = LumenTheme.typography.caption, color = LumenTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun RowSection() {
    Column(verticalArrangement = Arrangement.spacedBy(LumenTheme.dimens.rowGap)) {
        GlassRow(
            title = "Liked Songs",
            subtitle = "Pinned · 248 songs",
            onClick = {},
            artwork = { ArtworkImage(null, null, Modifier.fillMaxSize()) },
            trailing = { Icon(LumenIcons.ChevronRight, null, tint = LumenTheme.colors.textSecondary) },
        )
        GlassRow(
            title = "Apricot Receiver",
            subtitle = "Iona Veyl",
            onClick = {},
            artwork = { ArtworkImage(R.drawable.lumen_orb, null, Modifier.fillMaxSize()) },
            trailing = {
                SourceBadge(SourceId.AUDIUS)
                Spacer(Modifier.width(8.dp))
                Icon(LumenIcons.MoreHoriz, "More", tint = LumenTheme.colors.textSecondary)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipSection() {
    val genres = listOf("Lo-fi", "Electronic", "Hip-Hop", "Ambient", "Indie", "Jazz")
    var selected by remember { mutableStateOf(setOf("Lo-fi", "Ambient")) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        genres.forEach { genre ->
            GlassChip(
                label = genre,
                selected = genre in selected,
                onSelectedChange = { on -> selected = if (on) selected + genre else selected - genre },
            )
        }
    }
}

@Composable
private fun IconButtonSection() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassIconButton(LumenIcons.Back, stringResource(R.string.cd_back), onClick = {})
        GlassIconButton(LumenIcons.Search, stringResource(R.string.nav_search), onClick = {})
        GlassIconButton(LumenIcons.MoreHoriz, stringResource(R.string.cd_more), onClick = {})
        GlassIconButton(LumenIcons.Settings, "Settings", onClick = {})
        GlassIconButton(LumenIcons.Add, "Add", onClick = {}, tone = GlassTone.Accent, tint = LumenTheme.colors.onAccent)
    }
}

@Composable
private fun BubbleButtonSection() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BubbleButton("Continue", onClick = {}, modifier = Modifier.fillMaxWidth(), leadingIcon = LumenIcons.ChevronRight)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BubbleButton("Cancel", onClick = {}, modifier = Modifier.weight(1f), tone = GlassTone.Regular)
            BubbleButton("Create", onClick = {}, modifier = Modifier.weight(1f))
        }
        BubbleButton("Disabled", onClick = {}, modifier = Modifier.fillMaxWidth(), enabled = false)
    }
}

@Composable
private fun PlayBubbleSection() {
    var playing by remember { mutableStateOf(true) }
    val dimens = LumenTheme.dimens
    Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
        PlayBubble(isPlaying = playing, onClick = { playing = !playing }, size = dimens.playBubbleSmall)
        PlayBubble(isPlaying = playing, onClick = { playing = !playing }, size = dimens.playBubbleHero)
        PlayBubble(isPlaying = !playing, onClick = { playing = !playing }, size = dimens.playBubbleLarge)
    }
}

@Composable
private fun LikeSection() {
    var liked by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        LikeButton(liked = liked, onLikedChange = { liked = it }, size = 56.dp)
        Text(
            if (liked) "Liked" else "Tap the heart",
            style = LumenTheme.typography.body,
            color = LumenTheme.colors.textSecondary,
        )
    }
}

@Composable
private fun TextFieldSection() {
    var query by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("Aperture Hours") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassTextField(value = query, onValueChange = { query = it }, placeholder = "What do you want to hear?")
        GlassTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Playlist name",
            leadingIcon = null,
            shape = LumenTheme.shapes.md,
        )
    }
}

@Composable
private fun SwitchSection() {
    var crossfade by remember { mutableStateOf(true) }
    var mono by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LabeledSwitch("Crossfade", crossfade) { crossfade = it }
        LabeledSwitch("Mono audio", mono) { mono = it }
    }
}

@Composable
private fun LabeledSwitch(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    GlassCard(Modifier.fillMaxWidth(), shape = LumenTheme.shapes.md) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = LumenTheme.typography.rowTitle, color = LumenTheme.colors.textPrimary, modifier = Modifier.weight(1f))
            GlassSwitch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun SliderSection() {
    var volume by remember { mutableFloatStateOf(0.68f) }
    var crossfade by remember { mutableFloatStateOf(6f) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Volume ${(volume * 100).toInt()}%", style = LumenTheme.typography.caption, color = LumenTheme.colors.textSecondary)
        JellySlider(value = volume, onValueChange = { volume = it })
        Text("Crossfade ${crossfade.toInt()} s (stepped)", style = LumenTheme.typography.caption, color = LumenTheme.colors.textSecondary)
        JellySlider(value = crossfade, onValueChange = { crossfade = it }, valueRange = 0f..12f, steps = 11)
    }
}

@Composable
private fun SeekBarSection() {
    var position by remember { mutableFloatStateOf(83_000f) }
    SeekBar(positionMs = position.toLong(), durationMs = 228_000L, onSeek = { position = it.toFloat() })
}

@Composable
private fun SegmentedSection() {
    var quality by remember { mutableIntStateOf(2) }
    var filter by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SegmentedPills(listOf("Low", "Normal", "High", "Very high"), quality, { quality = it }, Modifier.fillMaxWidth())
        SegmentedPills(listOf("Albums", "Singles"), filter, { filter = it }, Modifier.width(200.dp))
    }
}

@Composable
private fun HeaderSection() {
    Column {
        EyebrowText("Listening preferences")
        GlassSectionHeader("Made for you", onMore = {})
        GlassSectionHeader("Recently played")
    }
}

@Composable
private fun ArtworkSection() {
    var selected by remember { mutableStateOf(true) }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        ArtworkImage(R.drawable.lumen_orb, "Artwork", Modifier.size(84.dp), shape = LumenTheme.shapes.lg)
        ArtworkImage(null, "Placeholder", Modifier.size(84.dp), shape = LumenTheme.shapes.lg)
        Box(Modifier.clip(LumenTheme.shapes.circle)) {
            CircleAvatar(null, "Iona Veyl", glowRing = selected, selected = selected, modifier = Modifier.padding(4.dp))
        }
        BubbleButton(if (selected) "Unpick" else "Pick", onClick = { selected = !selected }, height = 40.dp, tone = GlassTone.Regular)
    }
}

@Composable
private fun SourceBadgeSection() {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SourceId.Remote.forEach { SourceBadge(it) }
    }
}

@Composable
private fun NavBarSection() {
    var selected by remember { mutableIntStateOf(0) }
    val items =
        listOf(
            NavBarItem(stringResource(R.string.nav_home), LumenIcons.Home, LumenIcons.HomeFilled),
            NavBarItem(stringResource(R.string.nav_search), LumenIcons.Search, LumenIcons.SearchFilled),
            NavBarItem(stringResource(R.string.nav_library), LumenIcons.Library, LumenIcons.LibraryFilled),
            NavBarItem(stringResource(R.string.nav_profile), LumenIcons.Person, LumenIcons.PersonFilled),
        )
    Box(Modifier.fillMaxWidth().padding(horizontal = 0.dp)) {
        GlassNavBar(items = items, selectedIndex = selected, onSelect = { selected = it }, modifier = Modifier.padding(0.dp))
    }
}

@Composable
private fun TopBarSection() {
    val listState = rememberLazyListState()
    val fraction = rememberCollapseFraction(listState, distance = 48.dp)
    GlassCard(Modifier.fillMaxWidth().height(280.dp)) {
        LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
            item { Spacer(Modifier.height(64.dp)) }
            items(12) { index ->
                Text(
                    "Track ${index + 1}",
                    style = LumenTheme.typography.rowTitle,
                    color = LumenTheme.colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
            }
        }
        GlassTopBar(
            title = "Afterglow Index",
            collapseFraction = fraction,
            navigationIcon = { GlassIconButton(LumenIcons.Back, "Back", onClick = {}, size = 40.dp) },
            actions = { GlassIconButton(LumenIcons.MoreHoriz, "More", onClick = {}, size = 40.dp) },
        )
    }
}

@Composable
private fun SheetSection() {
    val overlays = LocalOverlayController.current
    BubbleButton(
        "Open track options",
        onClick = {
            overlays.showSheet { scope ->
                SheetDemoContent(onAction = { label ->
                    scope.dismiss()
                    overlays.showToast("$label tapped")
                })
            }
        },
        modifier = Modifier.fillMaxWidth(),
        tone = GlassTone.Regular,
    )
}

@Composable
fun SheetDemoContent(onAction: (String) -> Unit) {
    val colors = LumenTheme.colors
    Column(Modifier.padding(horizontal = 20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtworkImage(R.drawable.lumen_orb, null, Modifier.size(52.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text("Apricot Receiver", style = LumenTheme.typography.rowTitle, color = colors.textPrimary)
                Text("Iona Veyl", style = LumenTheme.typography.caption, color = colors.textSecondary)
            }
        }
        Spacer(Modifier.height(12.dp))
        listOf(
            LumenIcons.Favorite to "Like",
            LumenIcons.PlaylistAdd to "Add to playlist",
            LumenIcons.QueueMusic to "Add to queue",
            LumenIcons.Share to "Share",
            LumenIcons.Bedtime to "Sleep timer",
        ).forEach { (icon, label) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .then(Modifier),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, tint = colors.textSecondary)
                Spacer(Modifier.width(16.dp))
                Text(label, style = LumenTheme.typography.body, color = colors.textPrimary, modifier = Modifier.weight(1f))
                GlassIconButton(LumenIcons.ChevronRight, label, onClick = { onAction(label) }, size = 32.dp)
            }
        }
    }
}

@Composable
private fun DialogSection() {
    val overlays = LocalOverlayController.current
    BubbleButton(
        "Create playlist",
        onClick = { overlays.showDialog { scope -> DialogDemoContent(onDone = { scope.dismiss() }) } },
        modifier = Modifier.fillMaxWidth(),
        tone = GlassTone.Regular,
    )
}

@Composable
fun DialogDemoContent(onDone: () -> Unit) {
    var name by remember { mutableStateOf("") }
    Text("Give your playlist a name", style = LumenTheme.typography.rowTitle, color = LumenTheme.colors.textPrimary)
    Spacer(Modifier.height(14.dp))
    GlassTextField(value = name, onValueChange = {
        name = it
    }, placeholder = "Aperture Hours", leadingIcon = null, shape = LumenTheme.shapes.md)
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BubbleButton("Cancel", onClick = onDone, modifier = Modifier.weight(1f), height = 44.dp, tone = GlassTone.Regular)
        BubbleButton("Create", onClick = onDone, modifier = Modifier.weight(1f), height = 44.dp)
    }
}

@Composable
private fun SnackbarSection() {
    val overlays = LocalOverlayController.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlassSnackbar("Added to queue")
        BubbleButton("Show toast", onClick = { overlays.showToast("Added to queue") }, tone = GlassTone.Regular, height = 44.dp)
    }
}

@Composable
private fun EmptyStateSection() {
    var variant by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SegmentedPills(listOf("Offline", "Library", "Search"), variant, { variant = it }, Modifier.fillMaxWidth())
        when (variant) {
            0 -> {
                EmptyState(
                    icon = LumenIcons.CloudOff,
                    title = "You're offline",
                    body = "Your saved music is ready to play.",
                    actionLabel = "Go to Downloads",
                    actionIcon = LumenIcons.Download,
                    onAction = {},
                )
            }

            1 -> {
                EmptyState(
                    icon = LumenIcons.LibraryMusic,
                    title = "Your library is empty",
                    body = "Save a song or a playlist to start your collection.",
                    actionLabel = "Find music",
                    actionIcon = LumenIcons.Search,
                    onAction = {},
                )
            }

            else -> {
                EmptyState(LumenIcons.Search, "No results for 'xyz'", "Try a different spelling or search for an artist.")
            }
        }
    }
}

@Composable
private fun ShimmerSection() {
    Column(verticalArrangement = Arrangement.spacedBy(LumenTheme.dimens.rowGap)) {
        repeat(3) { ShimmerGlass(Modifier.fillMaxWidth().height(LumenTheme.dimens.rowHeight)) }
    }
}
