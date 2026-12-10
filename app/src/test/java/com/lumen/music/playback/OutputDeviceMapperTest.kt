package com.lumen.music.playback

import android.media.AudioDeviceInfo
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class OutputDeviceMapperTest {
    private val speaker = RawOutput(1, AudioDeviceInfo.TYPE_BUILTIN_SPEAKER, "Pixel")
    private val earpiece = RawOutput(2, AudioDeviceInfo.TYPE_BUILTIN_EARPIECE, "Pixel")
    private val headphones = RawOutput(3, AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, "Nimbus Buds")
    private val headphonesSco = RawOutput(4, AudioDeviceInfo.TYPE_BLUETOOTH_SCO, "Nimbus Buds")
    private val wired = RawOutput(5, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, "")

    @Test
    fun given_rawOutputs_when_mapping_then_keepsMediaRoutesSortedByKind() {
        val devices = OutputDeviceMapper.map(listOf(headphones, earpiece, headphonesSco, speaker), activeId = 3, phoneName = "This phone")

        assertThat(devices.map { it.name }).containsExactly("This phone", "Nimbus Buds").inOrder()
        assertThat(devices.map { it.kind }).containsExactly(OutputKind.Phone, OutputKind.Bluetooth).inOrder()
        assertThat(devices.single { it.active }.id).isEqualTo(3)
    }

    @Test
    fun given_duplicateNames_when_mapping_then_firstOfEachKindKept() {
        val devices =
            OutputDeviceMapper.map(
                listOf(speaker, headphones, headphones.copy(id = 9)),
                activeId = null,
                phoneName = "This phone",
            )

        assertThat(devices.map { it.id }).containsExactly(1, 3).inOrder()
    }

    @Test
    fun given_unknownActive_when_mapping_then_prefersWiredThenBluetoothThenPhone() {
        val wiredFirst = OutputDeviceMapper.map(listOf(speaker, headphones, wired), activeId = 42, phoneName = "This phone")
        val bluetoothFirst = OutputDeviceMapper.map(listOf(speaker, headphones), activeId = null, phoneName = "This phone")
        val phoneOnly = OutputDeviceMapper.map(listOf(speaker), activeId = null, phoneName = "This phone")

        assertThat(wiredFirst.single { it.active }.kind).isEqualTo(OutputKind.Wired)
        assertThat(wiredFirst.single { it.kind == OutputKind.Wired }.name).isEqualTo("This phone")
        assertThat(bluetoothFirst.single { it.active }.kind).isEqualTo(OutputKind.Bluetooth)
        assertThat(phoneOnly.single().active).isTrue()
    }

    @Test
    fun given_noMediaOutputs_when_mapping_then_emptyAndStateHasNoActiveDevice() {
        val devices = OutputDeviceMapper.map(listOf(earpiece), activeId = 2, phoneName = "This phone")

        assertThat(devices).isEmpty()
        assertThat(OutputState(devices).activeDevice).isNull()
    }
}
