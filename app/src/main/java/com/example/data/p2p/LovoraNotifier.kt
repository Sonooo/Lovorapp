package com.example.data.p2p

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
import com.example.MainActivity
import com.example.R

/**
 * Posts visible system notifications for real-time partner events (pairing, pings,
 * replies, doodles, game invites) even when the Android app is in the background.
 */
object LovoraNotifier {
    private const val EVENTS_CHANNEL_ID = "lovora_events_channel"
    private const val ID_PAIRING = 5001
    private const val ID_EVENT_BASE = 5100
    private var nextEventId = 0

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(EVENTS_CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    EVENTS_CHANNEL_ID,
                    "Lovora Partner Alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts when your partner pairs via web link or sends a message, ping, or doodle."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun notifyPaired(context: Context, partnerName: String, isWeb: Boolean) {
        val source = if (isWeb) "via web link" else "directly"
        post(
            context = context,
            notificationId = ID_PAIRING,
            title = "Partner Connected!",
            body = "$partnerName paired $source — live sync is active now.",
            targetTab = "home"
        )
    }

    fun notifyEvent(context: Context, title: String, body: String, targetTab: String = "home") {
        val id = ID_EVENT_BASE + (nextEventId++ % 20)
        post(
            context = context,
            notificationId = id,
            title = title,
            body = body,
            targetTab = targetTab
        )
    }

    private fun post(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        targetTab: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_TARGET_TAB, targetTab)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, EVENTS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    const val EXTRA_TARGET_TAB = "lovora_target_tab"
}
