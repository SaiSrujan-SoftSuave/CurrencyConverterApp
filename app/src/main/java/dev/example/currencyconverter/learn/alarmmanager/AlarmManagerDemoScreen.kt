package dev.example.currencyconverter.learn.alarmmanager

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.example.currencyconverter.learn.fcm.NotificationHelper

private const val EXACT_REQUEST_CODE = 1001
private const val INEXACT_REQUEST_CODE = 1002

/** True below API 31 (the restriction doesn't exist there) or when the user has granted it. */
private fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(AlarmManager::class.java)
    return alarmManager.canScheduleExactAlarms()
}

private fun exactPendingIntent(context: Context): PendingIntent =
    PendingIntent.getBroadcast(
        context,
        EXACT_REQUEST_CODE,
        Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_ALARM_KIND, "exact"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

private fun inexactPendingIntent(context: Context): PendingIntent =
    PendingIntent.getBroadcast(
        context,
        INEXACT_REQUEST_CODE,
        Intent(context, AlarmReceiver::class.java).putExtra(AlarmReceiver.EXTRA_ALARM_KIND, "inexact"),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmManagerDemoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val alarmManager = remember { context.getSystemService(AlarmManager::class.java) }

    var hasNotifPermission by remember { mutableStateOf(NotificationHelper.hasPermission(context)) }
    var canScheduleExact by remember { mutableStateOf(canScheduleExactAlarms(context)) }
    var status by remember { mutableStateOf("") }
    var lastScheduled by remember { mutableStateOf("Nothing scheduled yet.") }

    // Android 13+ notification permission request — identical in spirit to FcmDemoScreen's.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        status = if (granted) "Notification permission granted ✅" else "Permission denied ❌"
    }

    // The exact-alarm special permission has no runtime dialog and no ActivityResultContract —
    // the user grants it (or not) in a Settings screen, then comes back on their own. So we
    // re-check canScheduleExactAlarms() whenever this screen resumes.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = NotificationHelper.hasPermission(context)
                canScheduleExact = canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AlarmManager") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Notification permission granted: $hasNotifPermission")
            Text("Can schedule EXACT alarms: $canScheduleExact")

            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        status = "No runtime permission needed below Android 13."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Request notification permission") }

            if (!canScheduleExact) {
                Button(
                    onClick = {
                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        context.startActivity(intent)
                        status = "Opened Settings — grant \"Alarms & reminders\", then come back."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Grant exact-alarm permission") }

                OutlinedButton(
                    onClick = {
                        canScheduleExact = canScheduleExactAlarms(context)
                        status = "Rechecked exact-alarm permission."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Recheck exact-alarm permission") }
            }

            Button(
                onClick = {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        System.currentTimeMillis() + 10_000,
                        exactPendingIntent(context)
                    )
                    lastScheduled = "EXACT alarm scheduled for ~10s from now."
                    status = lastScheduled
                },
                enabled = canScheduleExact,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Schedule EXACT alarm in 10s") }
            if (!canScheduleExact) {
                Text(
                    "Grant the exact-alarm permission above to enable this button.",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        System.currentTimeMillis() + 10_000,
                        inexactPendingIntent(context)
                    )
                    lastScheduled =
                        "INEXACT alarm scheduled for ~10s from now (OS may batch/delay it)."
                    status = lastScheduled
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Schedule INEXACT alarm in 10s") }

            OutlinedButton(
                onClick = {
                    alarmManager.cancel(exactPendingIntent(context))
                    alarmManager.cancel(inexactPendingIntent(context))
                    lastScheduled = "Nothing scheduled (both alarms cancelled)."
                    status = "Cancelled both pending alarms."
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cancel both alarms") }

            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodyMedium)
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Last scheduling action", style = MaterialTheme.typography.titleSmall)
                    Text(
                        lastScheduled,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Text(
                "Tip: after scheduling, press Home to background the app. The notification should " +
                    "still arrive ~10s later — that's the whole point of AlarmManager over a plain " +
                    "coroutine. See docs/08-alarmmanager.md.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
