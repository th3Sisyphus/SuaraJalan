package com.suarajalan.wareader.domain

enum class BluetoothTriggerAction {
    NONE,
    ENABLE_RIDING_MODE,
    DISABLE_RIDING_MODE
}

/**
 * Emits ENABLE / DISABLE only on actual connect/disconnect transitions of a trigger
 * Bluetooth device, so a manual override by the rider is never overwritten mid-trip.
 */
class BluetoothTriggerMatcher {

    private var wasTriggerDeviceConnected: Boolean? = null

    @Synchronized
    fun onAudioDevicesChanged(
        autoEnabled: Boolean,
        autoDisableOnDisconnect: Boolean,
        triggerDevices: Set<String>,
        connectedBluetoothNames: Set<String>,
        isCurrentlyRiding: Boolean
    ): BluetoothTriggerAction {
        if (!autoEnabled || triggerDevices.isEmpty()) {
            wasTriggerDeviceConnected = false
            return BluetoothTriggerAction.NONE
        }

        val isTriggerConnected = connectedBluetoothNames.any { connected ->
            triggerDevices.any { trigger -> trigger.equals(connected.trim(), ignoreCase = true) }
        }

        val previous = wasTriggerDeviceConnected
        wasTriggerDeviceConnected = isTriggerConnected

        if (previous == null) {
            return if (isTriggerConnected && !isCurrentlyRiding) {
                BluetoothTriggerAction.ENABLE_RIDING_MODE
            } else {
                BluetoothTriggerAction.NONE
            }
        }

        if (!previous && isTriggerConnected && !isCurrentlyRiding) {
            return BluetoothTriggerAction.ENABLE_RIDING_MODE
        }
        if (previous && !isTriggerConnected && autoDisableOnDisconnect && isCurrentlyRiding) {
            return BluetoothTriggerAction.DISABLE_RIDING_MODE
        }
        return BluetoothTriggerAction.NONE
    }
}
