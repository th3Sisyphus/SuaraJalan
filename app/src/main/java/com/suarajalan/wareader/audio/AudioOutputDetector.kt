package com.suarajalan.wareader.audio

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioOutputStatus(
    val isHeadsetConnected: Boolean = false,
    val deviceName: String? = null,
    val deviceTypeLabel: String? = null,
    val connectedBluetoothNames: Set<String> = emptySet()
)

class AudioOutputDetector(context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _status = MutableStateFlow(queryCurrentOutput())
    val status: StateFlow<AudioOutputStatus> = _status.asStateFlow()

    private val callback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refresh()
        }
    }

    init {
        audioManager.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
    }

    fun refresh(): AudioOutputStatus {
        val current = queryCurrentOutput()
        _status.value = current
        return current
    }

    fun isHeadsetConnectedNow(): Boolean = refresh().isHeadsetConnected

    private fun queryCurrentOutput(): AudioOutputStatus {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

        // Prioritize Bluetooth A2DP / BLE Headset / SCO (helmet intercom, TWS) over wired
        val matched = devices
            .filter { isSupportedHeadsetOrBluetooth(it) }
            .minByOrNull { devicePriority(it.type) }

        val connectedBtNames = devices
            .filter { isBluetoothDevice(it) }
            .mapNotNull { it.productName?.toString()?.trim()?.takeIf { n -> n.isNotEmpty() } }
            .toSet()

        if (matched == null) {
            return AudioOutputStatus(
                isHeadsetConnected = false,
                deviceName = null,
                deviceTypeLabel = null,
                connectedBluetoothNames = connectedBtNames
            )
        }

        val name = matched.productName?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        return AudioOutputStatus(
            isHeadsetConnected = true,
            deviceName = name,
            deviceTypeLabel = labelForType(matched.type),
            connectedBluetoothNames = connectedBtNames
        )
    }

    private fun isBluetoothDevice(device: AudioDeviceInfo): Boolean {
        val type = device.type
        if (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
            return true
        }
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
    }

    companion object {
        @SuppressLint("MissingPermission")
        fun getPairedBluetoothDeviceNames(context: Context): List<String> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return emptyList()
            }
            val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = btManager?.adapter ?: return emptyList()
            return try {
                adapter.bondedDevices
                    ?.mapNotNull { it.name?.trim()?.takeIf { n -> n.isNotEmpty() } }
                    ?.distinct()
                    ?.sortedBy { it.lowercase() }
                    .orEmpty()
            } catch (_: SecurityException) {
                emptyList()
            }
        }
    }

    private fun isSupportedHeadsetOrBluetooth(device: AudioDeviceInfo): Boolean {
        val type = device.type
        if (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
            type == AudioDeviceInfo.TYPE_USB_HEADSET
        ) {
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            type == AudioDeviceInfo.TYPE_HEARING_AID
        ) {
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER)
        ) {
            return true
        }
        return false
    }

    private fun devicePriority(type: Int): Int = when (type) {
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> 1
        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> 2
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> 3
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> 4
        AudioDeviceInfo.TYPE_USB_HEADSET -> 5
        else -> 2
    }

    private fun labelForType(type: Int): String = when {
        type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "Bluetooth Audio"
        type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Headset"
        type == AudioDeviceInfo.TYPE_WIRED_HEADSET -> "Headset Kabel"
        type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "Headphone Kabel"
        type == AudioDeviceInfo.TYPE_USB_HEADSET -> "Headset USB"
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (type == AudioDeviceInfo.TYPE_BLE_HEADSET || type == AudioDeviceInfo.TYPE_BLE_SPEAKER) ->
            "Bluetooth LE Audio"
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            type == AudioDeviceInfo.TYPE_HEARING_AID -> "Alat Bantu Dengar"
        else -> "Headset"
    }
}
