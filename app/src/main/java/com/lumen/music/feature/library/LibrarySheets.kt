package com.lumen.music.feature.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumen.music.R
import com.lumen.music.core.designsystem.component.rememberArtworkPlaceholder
import com.lumen.music.core.designsystem.glass.OverlayScope
import com.lumen.music.core.designsystem.icon.LumenIcons
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.designsystem.theme.withText
import com.lumen.music.core.motion.BubblyIndication
import com.lumen.music.core.ui.overlay.OverlayController
import com.lumen.music.domain.model.LibraryItem
import com.lumen.music.domain.model.LibraryItemKind
import com.lumen.music.domain.model.LibrarySort
import com.lumen.music.feature.detail.CollectionHeader
import com.lumen.music.feature.detail.CollectionOption
import com.lumen.music.feature.detail.CollectionOptionsContent

fun OverlayController.showLibraryOptions(
    item: LibraryItem,
    handlers: LibraryOptionHandlers,
) {
    val overlays = this
    showSheet { scope -> LibraryOptionsSheet(item, handlers, overlays, scope) }
}

@Composable
private fun LibraryOptionsSheet(
    item: LibraryItem,
    handlers: LibraryOptionHandlers,
    overlays: OverlayController,
    scope: OverlayScope,
) {
    val pinnedText = stringResource(R.string.library_pinned_toast)
    val unpinnedText = stringResource(R.string.library_unpinned_toast)
    val removedText = stringResource(R.string.library_removed_toast)
    val deletedText = stringResource(R.string.library_deleted_toast)
    val deleteTitle = stringResource(R.string.library_delete_title, item.title)
    val deleteBody = stringResource(R.string.library_delete_body)
    val deleteLabel = stringResource(R.string.action_delete)
    val cancelLabel = stringResource(R.string.action_cancel)
    val removeIcon = LumenIcons.Delete
    val options =
        buildList {
            add(
                CollectionOption(
                    LumenIcons.PushPin,
                    stringResource(if (item.pinned) R.string.library_unpin else R.string.library_pin),
                    LibraryTags.OPTION_PIN,
                ) {
                    scope.dismiss()
                    handlers.onPin()
                    overlays.showToast(if (item.pinned) unpinnedText else pinnedText)
                },
            )
            if (item.local) {
                add(
                    CollectionOption(LumenIcons.Edit, stringResource(R.string.library_edit_playlist), LibraryTags.OPTION_EDIT) {
                        scope.dismiss()
                        handlers.onEdit()
                    },
                )
            }
            val removeLabel =
                stringResource(
                    when {
                        item.local -> R.string.library_delete_playlist
                        item.kind == LibraryItemKind.Artist -> R.string.library_unfollow
                        else -> R.string.library_remove
                    },
                )
            add(
                CollectionOption(removeIcon, removeLabel, LibraryTags.OPTION_REMOVE) {
                    scope.dismiss()
                    if (item.local) {
                        overlays.showConfirm(deleteTitle, deleteBody, deleteLabel, cancelLabel) {
                            handlers.onRemove()
                            overlays.showToast(deletedText, removeIcon)
                        }
                    } else {
                        handlers.onRemove()
                        overlays.showToast(removedText)
                    }
                },
            )
        }
    Column(Modifier.testTag(LibraryTags.OPTIONS_SHEET)) {
        CollectionOptionsContent(
            header = CollectionHeader(item.title, subtitleOf(item), item.artwork, rememberArtworkPlaceholder(item.key, null)),
            options = options,
        )
    }
}

fun OverlayController.showSortSheet(
    current: LibrarySort,
    onSelect: (LibrarySort) -> Unit,
) {
    showSheet { scope ->
        val colors = LumenTheme.colors
        Text(
            stringResource(R.string.library_sort_title),
            style = LumenTheme.typography.sectionTitle.copy(fontSize = SORT_TITLE.sp, fontWeight = FontWeight.Bold),
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = SIDE).padding(bottom = SORT_TITLE_BOTTOM).semantics { heading() },
        )
        LibrarySort.entries.forEach { sort ->
            val selected = sort == current
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(SORT_ROW.withText())
                    .selectable(
                        selected = selected,
                        interactionSource = null,
                        indication = BubblyIndication.Subtle,
                        role = Role.RadioButton,
                        onClick = {
                            scope.dismiss()
                            onSelect(sort)
                        },
                    ).padding(horizontal = SIDE)
                    .testTag(LibraryTags.SORT_OPTION + sort.name),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(sort.label),
                    style = LumenTheme.typography.rowTitle.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                    color = if (selected) colors.accent else colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Spacer(Modifier.width(SIDE))
                    Icon(LumenIcons.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(CHECK))
                }
            }
        }
        Spacer(Modifier.height(SORT_BOTTOM))
    }
}

private const val SORT_TITLE = 22
private val SIDE = 22.dp
private val SORT_TITLE_BOTTOM = 8.dp
private val SORT_ROW = 54.dp
private val SORT_BOTTOM = 8.dp
private val CHECK = 22.dp
