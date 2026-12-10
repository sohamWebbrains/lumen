package com.lumen.music.core.ui.overlay

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OverlayControllerTest {
    @Test
    fun given_sheetAndDialog_when_shown_then_stackedInOrder() {
        val controller = OverlayController()
        val sheet = controller.showSheet { }
        val dialog = controller.showDialog { }

        assertThat(controller.hasOverlay).isTrue()
        assertThat(controller.entries.map { it.id }).containsExactly(sheet, dialog).inOrder()
        assertThat(controller.entries.map { it.kind }).containsExactly(OverlayKind.Sheet, OverlayKind.Dialog).inOrder()
    }

    @Test
    fun given_stack_when_dismiss_then_onlyTopmostRequested() {
        val controller = OverlayController()
        controller.showSheet { }
        controller.showDialog { }

        controller.dismiss()

        assertThat(controller.entries.map { it.dismissRequested }).containsExactly(false, true).inOrder()

        controller.dismiss()

        assertThat(controller.entries.map { it.dismissRequested }).containsExactly(true, true).inOrder()
    }

    @Test
    fun given_stack_when_dismissAll_then_everyEntryRequested() {
        val controller = OverlayController()
        repeat(3) { controller.showSheet { } }

        controller.dismissAll()

        assertThat(controller.entries.all { it.dismissRequested }).isTrue()
    }

    @Test
    fun given_entry_when_removed_then_noOverlay() {
        val controller = OverlayController()
        val id = controller.showSheet { }
        controller.dismiss(id)
        controller.remove(controller.entries.single())

        assertThat(controller.hasOverlay).isFalse()
    }

    @Test
    fun given_toast_when_clearedWithStaleId_then_kept() {
        val controller = OverlayController()
        controller.showToast("First")
        val first = controller.toast!!.id
        controller.showToast("Second")

        controller.clearToast(first)

        assertThat(controller.toast?.text).isEqualTo("Second")

        controller.clearToast(controller.toast!!.id)

        assertThat(controller.toast).isNull()
    }
}
