package com.lumen.music.gallery

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.ArtworkImage
import com.lumen.music.core.designsystem.glass.BubbleButton
import com.lumen.music.core.designsystem.glass.GlassCard
import com.lumen.music.core.designsystem.glass.GlassChip
import com.lumen.music.core.designsystem.glass.GlassDial
import com.lumen.music.core.designsystem.glass.GlassRow
import com.lumen.music.core.designsystem.glass.GlassSurface
import com.lumen.music.core.designsystem.glass.JellySlider
import com.lumen.music.core.designsystem.glass.LikeButton
import com.lumen.music.core.designsystem.glass.PlayBubble
import com.lumen.music.core.designsystem.glass.SegmentedPills
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.GlassTone
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.motion.BubbleDepth
import com.lumen.music.core.motion.StretchyPullRefresh
import com.lumen.music.core.motion.animateDragLift
import com.lumen.music.core.motion.bubblyClickable
import com.lumen.music.core.motion.dragLift
import com.lumen.music.core.motion.rememberBubbleInState
import com.lumen.music.core.motion.staggeredBubbleIn
import kotlinx.coroutines.delay
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

val MotionSections =
    listOf(
        GallerySection("m1", "M1 · Bubble press") { BubblePressDemo() },
        GallerySection("m2", "M2 · Elastic stretch overscroll") { OverscrollDemo() },
        GallerySection("m3", "M3 · Liquid tab indicator") { LiquidDemo() },
        GallerySection("m4", "M4 · Jelly slider") { JellyDemo() },
        GallerySection("m5", "M5 · Chip pop") { ChipPopDemo() },
        GallerySection("m6", "M6 · Stretchy sheet") {
            Text(
                "See GlassSheet above: drag up to stretch, down to dismiss.",
                style = LumenTheme.typography.caption,
                color = LumenTheme.colors.textSecondary,
            )
        },
        GallerySection("m7", "M7 · Player morph (placeholder)") { PlayerMorphDemo() },
        GallerySection("m8", "M8 · Play bubble breathe") { BreatheDemo() },
        GallerySection("m9", "M9 · Like burst") { LikeBurstDemo() },
        GallerySection("m10", "M10 · Staggered bubble-in") { StaggerDemo() },
        GallerySection("m11", "M11 · Floating orbs") { controls -> OrbsDemo(controls) },
        GallerySection("m12", "M12 · Stretchy pull-to-refresh") { PullRefreshDemo() },
        GallerySection("m13", "M13 · Drag-reorder lift") { ReorderDemo() },
        GallerySection("m14", "M14 · Dial spring") { DialDemo() },
    )

@Composable
private fun DemoCaption(text: String) {
    Text(text, style = LumenTheme.typography.caption, color = LumenTheme.colors.textSecondary)
}

@Composable
private fun BubblePressDemo() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        BubbleDepth.entries.forEach { depth ->
            GlassSurface(
                modifier =
                    Modifier
                        .bubblyClickable(onClick = {}, depth = depth)
                        .weight(1f)
                        .height(64.dp),
                tone = GlassTone.Regular,
                contentAlignment = Alignment.Center,
            ) {
                Text(depth.name, style = LumenTheme.typography.bodyStrong, color = LumenTheme.colors.textPrimary)
            }
        }
    }
}

@Composable
private fun OverscrollDemo() {
    DemoCaption("Plain LazyColumn and LazyRow: the stretch comes from LumenTheme, with no per-list code.")
    GlassCard(Modifier.fillMaxWidth().height(220.dp)) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
            items(8) { index ->
                Text(
                    "Row ${index + 1}",
                    style = LumenTheme.typography.rowTitle,
                    color = LumenTheme.colors.textPrimary,
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                )
            }
        }
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(8) { index ->
            ArtworkImage(null, "Card ${index + 1}", Modifier.size(96.dp), shape = LumenTheme.shapes.lg)
        }
    }
}

@Composable
private fun LiquidDemo() {
    var tab by remember { mutableIntStateOf(0) }
    SegmentedPills(listOf("Playlists", "Albums", "Artists", "Downloads"), tab, { tab = it }, Modifier.fillMaxWidth())
    BubbleButton("Jump to the far tab", onClick = { tab = if (tab == 0) 3 else 0 }, tone = GlassTone.Regular, height = 40.dp)
}

@Composable
private fun JellyDemo() {
    var value by remember { mutableFloatStateOf(0.4f) }
    DemoCaption("Drag fast to see the thumb stretch.")
    JellySlider(value = value, onValueChange = { value = it }, steps = 9)
}

@Composable
private fun ChipPopDemo() {
    var selected by remember { mutableStateOf(false) }
    GlassChip(label = "Tap me", selected = selected, onSelectedChange = { selected = it })
}

@Composable
private fun PlayerMorphDemo() {
    var expanded by remember { mutableStateOf(false) }
    val motion = LumenTheme.motion
    val height by animateDpAsState(if (expanded) 300.dp else LumenTheme.dimens.miniPlayerHeight, motion.morph(), label = "morphHeight")
    val corner by animateDpAsState(if (expanded) 0.dp else 24.dp, motion.morph(), label = "morphCorner")
    val art by animateDpAsState(if (expanded) 180.dp else 44.dp, motion.morph(), label = "morphArt")
    val squash by animateFloatAsState(if (expanded) 1f else 0.97f, motion.morph(), label = "morphSquash")
    DemoCaption("Placeholder: the real shared-element player arrives in Phase 9.")
    GlassSurface(
        modifier =
            Modifier
                .bubblyClickable(onClick = { expanded = !expanded }, depth = BubbleDepth.Subtle)
                .fillMaxWidth()
                .height(height)
                .graphicsLayer { scaleX = squash },
        shape = RoundedCornerShape(corner),
        tone = GlassTone.Thick,
    ) {
        if (expanded) {
            Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                ArtworkImage(R.drawable.lumen_orb, null, Modifier.size(art), shape = LumenTheme.shapes.lg)
                Spacer(Modifier.height(12.dp))
                Text("Apricot Receiver", style = LumenTheme.typography.sectionTitle, color = LumenTheme.colors.textPrimary)
                Text("Iona Veyl", style = LumenTheme.typography.body, color = LumenTheme.colors.textSecondary)
            }
        } else {
            Row(Modifier.fillMaxSize().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                ArtworkImage(R.drawable.lumen_orb, null, Modifier.size(art))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Apricot Receiver", style = LumenTheme.typography.bodyStrong, color = LumenTheme.colors.textPrimary)
                    Text("Iona Veyl", style = LumenTheme.typography.caption, color = LumenTheme.colors.textSecondary)
                }
                PlayBubble(isPlaying = true, onClick = {}, size = 40.dp)
            }
        }
    }
}

@Composable
private fun BreatheDemo() {
    var playing by remember { mutableStateOf(true) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        PlayBubble(isPlaying = playing, onClick = { playing = !playing }, size = LumenTheme.dimens.playBubbleLarge)
        DemoCaption(if (playing) "Playing: the glow pulses about 0.6 Hz" else "Paused: no pulse")
    }
}

@Composable
private fun LikeBurstDemo() {
    var liked by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        LikeButton(liked = liked, onLikedChange = { liked = it }, size = 72.dp)
        DemoCaption("Heart 0 → 1.25 → 1 with a 7-bubble burst")
    }
}

@Composable
private fun StaggerDemo() {
    var generation by remember { mutableIntStateOf(0) }
    val state = rememberBubbleInState(generation)
    BubbleButton("Replay", onClick = { generation++ }, tone = GlassTone.Regular, height = 40.dp)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(5) { index ->
            GlassRow(
                title = "Item ${index + 1}",
                subtitle = "Bubbles in ${index * 28} ms after the first",
                modifier = Modifier.staggeredBubbleIn(index, state, "$generation-$index"),
                artwork = { ArtworkImage(null, null, Modifier.fillMaxSize()) },
            )
        }
    }
}

@Composable
private fun OrbsDemo(controls: GalleryControls) {
    DemoCaption("The backdrop behind this page drifts and picks up the artwork palette.")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GalleryPaletteNames.forEachIndexed { index, name ->
            GlassChip(label = name, selected = index == controls.paletteIndex, onSelectedChange = {
                controls.onPaletteIndexChange(index)
            }, showCheck = false)
        }
    }
}

@Composable
private fun PullRefreshDemo() {
    var refreshing by remember { mutableStateOf(false) }
    var count by remember { mutableIntStateOf(0) }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(1500)
            count++
            refreshing = false
        }
    }
    GlassCard(Modifier.fillMaxWidth().height(240.dp)) {
        StretchyPullRefresh(isRefreshing = refreshing, onRefresh = { refreshing = true }) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(10) { index ->
                    Text(
                        "Pull down · refreshed $count× · row ${index + 1}",
                        style = LumenTheme.typography.body,
                        color = LumenTheme.colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReorderDemo() {
    var tracks by remember { mutableStateOf(listOf("Afterglow", "Violet Current", "Paper Boats", "Slow Tide", "Night Index")) }
    val listState = rememberLazyListState()
    val reorderState =
        rememberReorderableLazyListState(listState) { from, to ->
            tracks = tracks.toMutableList().apply { add(to.index, removeAt(from.index)) }
        }
    val shadow = LumenTheme.colors.glassShadow
    val shape = LumenTheme.shapes.md
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().height(360.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        userScrollEnabled = false,
    ) {
        itemsIndexed(tracks, key = { _, title -> title }) { _, title ->
            ReorderableItem(reorderState, key = title) { isDragging ->
                val lift by animateDragLift(isDragging)
                GlassRow(
                    title = title,
                    subtitle = "Long-press the handle to lift",
                    modifier = Modifier.dragLift({ lift }, shape, shadow),
                    artwork = { ArtworkImage(null, null, Modifier.fillMaxSize()) },
                    trailing = {
                        Icon(
                            LumenIcons.DragHandle,
                            contentDescription = "Reorder $title",
                            tint = LumenTheme.colors.textSecondary,
                            modifier = Modifier.longPressDraggableHandle(),
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun DialDemo() {
    var bass by remember { mutableFloatStateOf(0.5f) }
    var timer by remember { mutableFloatStateOf(0.25f) }
    Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GlassDial(value = bass, onValueChange = { bass = it })
            DemoCaption("Bass ${((bass - 0.5f) * 24).toInt()} dB")
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GlassDial(value = timer, onValueChange = { timer = it }, steps = 12)
            DemoCaption("Timer ${(timer * 120).toInt()} min")
        }
    }
}
