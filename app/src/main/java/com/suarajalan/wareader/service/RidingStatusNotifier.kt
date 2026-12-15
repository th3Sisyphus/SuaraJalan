package com.suarajalan.wareader.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.suarajalan.wareader.MainActivity
import com.suarajalan.wareader.R
import com.suarajalan.wareader.audio.AudioOutputStatus

class RidingStatusNotifier(private val context: Context) {

    init {
        createChannel()
    }

    private fun createChannel() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.channel_riding_status_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_riding_status_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun update(isRidingModeEnabled: Boolean, audioStatus: AudioOutputStatus) {
        if (!isRidingModeEnabled) {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val openAppIntent = PendingIntent.getActivity(
            context,
            100,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val disableIntent = PendingIntent.getBroadcast(
            context,
            101,
            Intent(context, RidingModeActionReceiver::class.java).apply {
                action = RidingModeActionReceiver.ACTION_DISABLE_RIDING_MODE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopSpeechIntent = PendingIntent.getBroadcast(
            context,
            102,
            Intent(context, RidingModeActionReceiver::class.java).apply {
                action = RidingModeActionReceiver.ACTION_STOP_SPEAKING
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val repeatLastIntent = PendingIntent.getBroadcast(
            context,
            103,
            Intent(context, RidingModeActionReceiver::class.java).apply {
                action = RidingModeActionReceiver.ACTION_REPEAT_LAST_MESSAGE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (audioStatus.isHeadsetConnected) {
            "Mode Berkendara Aktif"
        } else {
            "Mode Berkendara Menunggu Headset"
        }

        val content = if (audioStatus.isHeadsetConnected) {
            val device = audioStatus.deviceName ?: audioStatus.deviceTypeLabel ?: "Headset"
            "Terhubung ke $device • Siap membacakan WhatsApp"
        } else {
            "Hubungkan Bluetooth / headset untuk mulai membacakan pesan"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_riding)
            .setContentTitle(title)
            .setContentText(content)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openAppIntent)
            .addAction(0, "Ulangi", repeatLastIntent)
            .addAction(0, "Hentikan Suara", stopSpeechIntent)
            .addAction(0, "Matikan Mode", disableIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "riding_mode_status"
        const val NOTIFICATION_ID = 4021
    }
}
