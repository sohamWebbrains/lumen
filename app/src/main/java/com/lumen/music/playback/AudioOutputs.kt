package com.lumen.music.playback

import android.content.Context
import android.database.ContentObserver
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.mediarouter.app.SystemOutputSwitcherDialogController
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlin.math.roundToInt

enum class OutputKind {
    Phone,
    Bluetooth,
    Wired,
    Usb,
}

data class RawOutput(
    val id: Int,
    val type: Int,
    val name: String,
)

data class OutputDevice(
    val id: Int,
    val name: String,
    val kind: OutputKind,
    val active: Boolean,
)

data class OutputState(
    val devices: List<OutputDevice> = emptyList(),
    val volume: Float = 0f,
) {
    val activeDevice: OutputDevice? get() = devices.firstOrNull { it.active } ?: devices.firstOrNull()
}

object OutputDeviceMapper {
    fun kindOf(type: Int): OutputKind? =
        when (type) {
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> OutputKind.Phone

            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_HEARING_AID,
            TYPE_BLE_HEADSET,
            TYPE_BLE_SPEAKER,
            -> OutputKind.Bluetooth

            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            -> OutputKind.Wired

            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE,
            -> OutputKind.Usb

            else -> null
        }

    fun map(
        raw: List<RawOutput>,
        activeId: Int?,
        phoneName: String,
    ): List<OutputDevice> {
        val devices =
            raw
                .mapNotNull { output ->
                    val kind = kindOf(output.type) ?: return@mapNotNull null
                    val name = if (kind == OutputKind.Phone) phoneName else output.name.ifBlank { phoneName }
                    output to OutputDevice(output.id, name, kind, active = false)
                }.distinctBy { (_, device) -> device.kind to device.name.lowercase() }
                .map { it.second }
                .sortedBy { it.kind.ordinal }
        if (devices.isEmpty()) return devices
        val active = devices.firstOrNull { it.id == activeId } ?: fallbackActive(devices)
        return devices.map { it.copy(active = it.id == active.id) }
    }

    private fun fallbackActive(devices: List<OutputDevice>): OutputDevice =
        devices.firstOrNull { it.kind == OutputKind.Wired }
            ?: devices.firstOrNull { it.kind == OutputKind.Usb }
            ?: devices.firstOrNull { it.kind == OutputKind.Bluetooth }
            ?: devices.first()

    private const val TYPE_BLE_HEADSET = 26
    private const val TYPE_BLE_SPEAKER = 27
}

fun interface AudioRouteTarget {
    fun setPreferredAudioDevice(device: AudioDeviceInfo?)
}

class AudioOutputs(
    private val context: Context,
    private val phoneName: String,
) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val preferredId = MutableStateFlow<Int?>(null)
    private var target: AudioRouteTarget? = null
    private val streamVolume = StreamVolume(context, audioManager)

    fun attach(target: AudioRouteTarget) {
        this.target = target
        preferredId.value?.let { id -> target.setPreferredAudioDevice(deviceInfo(id)) }
    }

    fun detach(target: AudioRouteTarget) {
        if (this.target === target) this.target = null
    }

    fun observe(): Flow<OutputState> =
        combine(rawDevices(), streamVolume.observe(), preferredId) { raw, volume, preferred ->
            val connected = raw.map { it.id }.toSet()
            val activeId = preferred?.takeIf { it in connected } ?: systemActiveId()
            OutputState(OutputDeviceMapper.map(raw, activeId, phoneName), volume)
        }.conflate()

    fun select(device: OutputDevice) {
        preferredId.value = device.id
        target?.setPreferredAudioDevice(deviceInfo(device.id))
    }

    fun setVolume(fraction: Float) = streamVolume.set(fraction)

    fun showSystemSwitcher(context: Context): Boolean = SystemOutputSwitcherDialogController.showDialog(context)

    private fun outputs(): List<RawOutput> =
        audioManager
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .map { RawOutput(it.id, it.type, it.productName?.toString().orEmpty()) }

    private fun deviceInfo(id: Int): AudioDeviceInfo? =
        audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.id == id }

    private fun systemActiveId(): Int? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) mediaRouteId() else null

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun mediaRouteId(): Int? {
        val attributes =
            AudioAttributes
                .Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        val routed = audioManager.getAudioDevicesForAttributes(attributes).firstOrNull() ?: return null
        return outputs().firstOrNull { it.type == routed.type && it.name == routed.productName?.toString().orEmpty() }?.id
            ?: outputs().firstOrNull { it.type == routed.type }?.id
    }

    private fun rawDevices(): Flow<List<RawOutput>> =
        callbackFlow {
            val callback =
                object : AudioDeviceCallback() {
                    override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                        trySend(outputs())
                    }

                    override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                        trySend(outputs())
                    }
                }
            trySend(outputs())
            audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
            awaitClose { audioManager.unregisterAudioDeviceCallback(callback) }
        }
}

private class StreamVolume(
    private val context: Context,
    private val audioManager: AudioManager,
) {
    fun current(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    fun set(fraction: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (fraction.coerceIn(0f, 1f) * max).roundToInt(), 0)
    }

    fun observe(): Flow<Float> =
        callbackFlow {
            val observer =
                object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) {
                        trySend(current())
                    }
                }
            trySend(current())
            context.contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
            awaitClose { context.contentResolver.unregisterContentObserver(observer) }
        }
}
