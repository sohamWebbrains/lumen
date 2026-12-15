package com.lumen.music.core.ui.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.lumen.music.core.designsystem.backdrop.LocalSharedBackdrop
import com.lumen.music.core.designsystem.glass.GlassDialog
import com.lumen.music.core.designsystem.glass.GlassLayers
import com.lumen.music.core.designsystem.glass.GlassSheet
import com.lumen.music.core.designsystem.glass.GlassSnackbar
import com.lumen.music.core.designsystem.glass.LocalGlassLayersBelow
import com.lumen.music.core.designsystem.glass.OverlayScope
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LocalHazeState
import com.lumen.music.core.designsystem.theme.LumenTheme
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay

enum class OverlayKind {
    Sheet,
    Dialog,
}

@Stable
class OverlayEntry internal constructor(
    val id: Long,
    val kind: OverlayKind,
    internal val scrollable: Boolean,
    internal val content: @Composable ColumnScope.(OverlayScope) -> Unit,
) {
    var dismissRequested by mutableStateOf(false)
        internal set
}

@Immutable
data class ToastMessage(
    val id: Long,
    val text: String,
    val icon: ImageVector?,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
)

@Stable
class OverlayController {
    private var nextId = 0L
    internal val entries = mutableStateListOf<OverlayEntry>()
    var toast by mutableStateOf<ToastMessage?>(null)
        private set

    val hasOverlay: Boolean get() = entries.isNotEmpty()

    internal var toastOnScreen by mutableStateOf(false)

    internal val needsBackdrop: Boolean get() = hasOverlay || toast != null || toastOnScreen

    fun showSheet(
        scrollable: Boolean = true,
        content: @Composable ColumnScope.(OverlayScope) -> Unit,
    ): Long = add(OverlayKind.Sheet, scrollable, content)

    fun showDialog(content: @Composable ColumnScope.(OverlayScope) -> Unit): Long = add(OverlayKind.Dialog, true, content)

    fun dismiss() {
        entries.lastOrNull { !it.dismissRequested }?.dismissRequested = true
    }

    fun dismiss(id: Long) {
        entries.firstOrNull { it.id == id }?.dismissRequested = true
    }

    fun dismissAll() {
        entries.forEach { it.dismissRequested = true }
    }

    fun showToast(
        text: String,
        icon: ImageVector? = null,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ) {
        toast = ToastMessage(nextId++, text, icon, actionLabel, onAction)
    }

    internal fun clearToast(id: Long) {
        if (toast?.id == id) toast = null
    }

    internal fun remove(entry: OverlayEntry) {
        entries.remove(entry)
    }

    private fun add(
        kind: OverlayKind,
        scrollable: Boolean,
        content: @Composable ColumnScope.(OverlayScope) -> Unit,
    ): Long {
        val entry = OverlayEntry(nextId++, kind, scrollable, content)
        entries.add(entry)
        return entry.id
    }
}

val LocalOverlayController = staticCompositionLocalOf<OverlayController> { error("OverlayHost is missing") }

@Composable
fun OverlayHost(
    modifier: Modifier = Modifier,
    controller: OverlayController = remember { OverlayController() },
    content: @Composable () -> Unit,
) {
    val overlayHaze = rememberHazeState()
    CompositionLocalProvider(LocalOverlayController provides controller) {
        Box(modifier.fillMaxSize()) {
            Box(if (controller.needsBackdrop) Modifier.fillMaxSize().hazeSource(overlayHaze) else Modifier.fillMaxSize()) { content() }
            CompositionLocalProvider(
                LocalHazeState provides overlayHaze,
                LocalSharedBackdrop provides null,
                LocalGlassLayersBelow provides GlassLayers.OVERLAY,
            ) {
                val top = controller.entries.lastOrNull { !it.dismissRequested }
                controller.entries.forEach { entry ->
                    key(entry.id) {
                        when (entry.kind) {
                            OverlayKind.Sheet -> {
                                GlassSheet(
                                    scrollable = entry.scrollable,
                                    onDismissed = { controller.remove(entry) },
                                    dismissRequested = entry.dismissRequested,
                                    isTopmost = entry === top,
                                    content = entry.content,
                                )
                            }

                            OverlayKind.Dialog -> {
                                GlassDialog(
                                    onDismissed = { controller.remove(entry) },
                                    dismissRequested = entry.dismissRequested,
                                    isTopmost = entry === top,
                                    content = entry.content,
                                )
                            }
                        }
                    }
                }
                ToastLayer(controller)
            }
        }
    }
}

@Composable
private fun ToastLayer(controller: OverlayController) {
    val toast = controller.toast
    var shown by remember { mutableStateOf<ToastMessage?>(null) }
    if (toast != null) shown = toast
    LaunchedEffect(toast?.id) {
        val current = toast ?: return@LaunchedEffect
        delay(if (current.onAction != null) ACTION_TOAST_MILLIS else TOAST_MILLIS)
        controller.clearToast(current.id)
    }
    val motion = LumenTheme.motion
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = TOAST_BOTTOM), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = toast != null,
            enter = fadeIn() + scaleIn(motion.bubble(), initialScale = TOAST_START_SCALE) + slideInVertically { it / 2 },
            exit = fadeOut() + scaleOut(targetScale = TOAST_START_SCALE),
        ) {
            DisposableEffect(controller) {
                controller.toastOnScreen = true
                onDispose { controller.toastOnScreen = false }
            }
            shown?.let { message ->
                GlassSnackbar(
                    message = message.text,
                    icon = message.icon ?: LumenIcons.CheckCircleFilled,
                    actionLabel = message.actionLabel,
                    onAction =
                        message.onAction?.let { action ->
                            {
                                action()
                                controller.clearToast(message.id)
                            }
                        },
                )
            }
        }
    }
}

private const val TOAST_MILLIS = 2500L
private const val ACTION_TOAST_MILLIS = 4500L
private const val TOAST_START_SCALE = 0.8f
private val TOAST_BOTTOM = 104.dp
