package dev.example.currencyconverter.learn.fcm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dev.example.currencyconverter.R

/**
 * Everything notification-related in one place.
 *
 * Two responsibilities:
 *  1. [createChannels] — register the channel(s) once at startup (required on Android 8.0+).
 *  2. [showNotification] — build and post a notification, respecting the Android 13+ runtime grant.
 */
object NotificationHelper {

    /** Must match the value referenced by the FCM meta-data in AndroidManifest.xml. */
    const val CHANNEL_ID = "currency_alerts"

    private var nextId = 1000

    /** Idempotent: safe to call on every launch. Channels created before 8.0 are a no-op. */
    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.fcm_default_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.fcm_default_channel_desc)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Posts a simple notification. Returns false if the POST_NOTIFICATIONS permission is missing
     * (Android 13+), so callers can prompt the user.
     */
    fun showNotification(context: Context, title: String, body: String): Boolean {
        if (!hasPermission(context)) return false

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_home) // reuse an existing vector; swap for a real icon in prod
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH) // pre-8.0 heads-up behaviour
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(nextId++, notification)
        return true
    }

    /** POST_NOTIFICATIONS only exists as a runtime permission from Android 13 (API 33). */
    fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}
