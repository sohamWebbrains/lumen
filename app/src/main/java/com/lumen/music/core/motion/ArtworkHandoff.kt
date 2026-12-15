package com.lumen.music.core.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import com.lumen.music.core.designsystem.theme.LumenTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

@OptIn(ExperimentalSharedTransitionApi::class)
private val LocalSharedTransition = staticCompositionLocalOf<SharedTransitionScope?> { null }
private val LocalScreenVisibility = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }
private val LocalArtworkHandoffs = staticCompositionLocalOf<ArtworkHandoffs?> { null }

class ArrivingArtwork(
    val id: String,
    val preview: String?,
)

@Stable
class ArtworkHandoffs(
    private val scope: CoroutineScope,
) {
    private val departed = mutableStateMapOf<String, Unit>()
    private var arriving: ArrivingArtwork? = null

    fun hasDeparted(id: String): Boolean = id in departed

    fun send(
        id: String,
        preview: String?,
        open: () -> Unit,
    ) {
        departed[id] = Unit
        scope.launch {
            repeat(FRAMES_TO_ATTACH) { withFrameNanos { } }
            val artwork = ArrivingArtwork(id, preview)
            arriving = artwork
            open()
            delay(EXPIRY_MILLIS)
            if (arriving === artwork) arriving = null
        }
    }

    fun receive(): ArrivingArtwork? = arriving.also { arriving = null }

    private companion object {
        const val FRAMES_TO_ATTACH = 2
        const val EXPIRY_MILLIS = 600L
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun ArtworkHandoffLayout(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val handoffs = remember(scope) { ArtworkHandoffs(scope) }
    SharedTransitionLayout(modifier) {
        CompositionLocalProvider(
            LocalSharedTransition provides this,
            LocalArtworkHandoffs provides handoffs,
            content = content,
        )
    }
}

@Composable
fun HandoffScreen(
    visibility: AnimatedVisibilityScope,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalScreenVisibility provides visibility, content = content)
}

@Stable
class ArtworkHandoff(
    val modifier: Modifier,
    private val send: ((() -> Unit) -> Unit)?,
) {
    fun opening(onClick: () -> Unit): () -> Unit = send?.let { { it(onClick) } } ?: onClick
}

private val NoHandoff = ArtworkHandoff(Modifier, null)

@Composable
fun rememberArtworkHandoff(
    artwork: String?,
    enabled: Boolean = true,
): ArtworkHandoff {
    val handoffs = LocalArtworkHandoffs.current
    if (handoffs == null || !enabled || LumenTheme.reduceMotion) return NoHandoff
    val id = rememberSaveable { UUID.randomUUID().toString() }
    val shared = if (handoffs.hasDeparted(id)) sharedArtwork(id) else Modifier
    return ArtworkHandoff(shared) { open -> handoffs.send(id, artwork, open) }
}

@Stable
class HeroHandoff(
    val modifier: Modifier,
    val arriving: ArrivingArtwork?,
    val holding: Boolean,
)

@Composable
fun rememberHeroHandoff(loaded: Boolean): HeroHandoff {
    val handoffs = LocalArtworkHandoffs.current
    val visibility = LocalScreenVisibility.current
    val reduceMotion = LumenTheme.reduceMotion
    val arriving = remember { handoffs?.receive()?.takeUnless { reduceMotion } }
    val id = rememberSaveable { arriving?.id.orEmpty() }
    var holding by remember { mutableStateOf(arriving != null && visibility != null && !loaded) }
    if (holding && visibility != null) {
        LaunchedEffect(visibility) {
            snapshotFlow { visibility.transition.currentState == EnterExitState.Visible && !visibility.transition.isRunning }.first { it }
            holding = false
        }
    }
    return HeroHandoff(if (id.isNotEmpty() && !reduceMotion) sharedArtwork(id) else Modifier, arriving, holding)
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun sharedArtwork(id: String): Modifier {
    val shared = LocalSharedTransition.current
    val visibility = LocalScreenVisibility.current
    if (shared == null || visibility == null) return Modifier
    return with(shared) {
        Modifier.sharedBounds(
            sharedContentState = rememberSharedContentState(id),
            animatedVisibilityScope = visibility,
            boundsTransform = { _, _ ->
                spring(HANDOFF_DAMPING, HANDOFF_STIFFNESS, Rect.VisibilityThreshold)
            },
        )
    }
}

private const val HANDOFF_DAMPING = 0.82f
private const val HANDOFF_STIFFNESS = 500f
