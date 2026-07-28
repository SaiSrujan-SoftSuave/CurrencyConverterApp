package dev.example.currencyconverter.learn.alarmmanager

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.example.currencyconverter.learn.fcm.NotificationHelper

/**
 * The alarm's actual target.
 *
 * `AlarmManager` cannot invoke a lambda or hold a reference to a running object — by the time the
 * alarm fires, the process that scheduled it may have been killed entirely. Instead, the OS starts
 * (or wakes) this component via the `PendingIntent` we registered, which is why a
 * [BroadcastReceiver] — not a plain callback — is the alarm's target.
 *
 * `onReceive` re-creates the channel (idempotent, cheap) and posts a notification so you can see
 * the alarm actually fired, distinguishing exact vs inexact via the `alarm_kind` extra.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(EXTRA_ALARM_KIND) ?: "unknown"
        val description = when (kind) {
            "exact" -> "This was the EXACT alarm — it fired at (near) the precise requested time."
            "inexact" -> "This was the INEXACT alarm — the OS may have batched/delayed it."
            else -> "Unknown alarm kind."
        }

        NotificationHelper.createChannels(context)
        NotificationHelper.showNotification(
            context,
            title = "Alarm fired",
            body = description
        )
    }

    companion object {
        const val EXTRA_ALARM_KIND = "alarm_kind"
    }
}
