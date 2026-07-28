package dev.example.currencyconverter.learn.workmanager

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.flowOf

/** The unique name for the periodic job — see docs/07-workmanager.md for why "unique" matters. */
private const val PERIODIC_WORK_NAME = "rate_refresh_periodic"

/** OS-enforced floor for periodic work; anything shorter is silently clamped up to this. */
private val MIN_PERIODIC_INTERVAL_MINUTES = 15L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkManagerDemoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val workManager = remember { WorkManager.getInstance(context) }

    var oneTimeRequestId by remember { mutableStateOf<UUID?>(null) }
    var status by remember { mutableStateOf("") }

    // Live status of the most recently enqueued one-time request. getWorkInfoByIdFlow() emits
    // a fresh WorkInfo every time WorkManager's internal DB row for this id changes, so the UI
    // updates automatically as the job moves ENQUEUED -> RUNNING -> SUCCEEDED/FAILED.
    val workInfo: WorkInfo? by (oneTimeRequestId?.let { id ->
        workManager.getWorkInfoByIdFlow(id)
    } ?: flowOf<WorkInfo?>(null)).collectAsStateWithLifecycle(initialValue = null)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("WorkManager") },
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
            Text(
                "WorkManager schedules deferrable, guaranteed background work: it survives " +
                    "process death and device reboot, and respects constraints like " +
                    "\"only when there's network\". Use it for \"this must eventually run\", " +
                    "not for precise-time alarms.",
                style = MaterialTheme.typography.bodyMedium
            )

            Button(
                onClick = {
                    // A single run, constrained to only start once network is available.
                    val request = OneTimeWorkRequestBuilder<RateRefreshWorker>()
                        .setConstraints(
                            Constraints.Builder()
                                .setRequiredNetworkType(NetworkType.CONNECTED)
                                .build()
                        )
                        .build()
                    oneTimeRequestId = request.id
                    workManager.enqueue(request)
                    status = "Enqueued one-time refresh (id=${request.id})"
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("1 · Enqueue one-time refresh") }

            Button(
                onClick = {
                    // enqueueUniquePeriodicWork + KEEP: if a periodic job with this name is
                    // already scheduled, this call is a no-op instead of scheduling a duplicate.
                    val request = PeriodicWorkRequestBuilder<RateRefreshWorker>(
                        MIN_PERIODIC_INTERVAL_MINUTES, TimeUnit.MINUTES
                    ).build()
                    workManager.enqueueUniquePeriodicWork(
                        PERIODIC_WORK_NAME,
                        ExistingPeriodicWorkPolicy.KEEP,
                        request
                    )
                    status = "Enqueued periodic refresh every $MIN_PERIODIC_INTERVAL_MINUTES " +
                        "min (that's the OS-enforced minimum — you can't go shorter)."
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("2 · Enqueue periodic refresh (15 min, min allowed)") }

            Button(
                onClick = {
                    workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
                    status = "Cancelled periodic work \"$PERIODIC_WORK_NAME\"."
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("3 · Cancel periodic work") }

            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodyMedium)
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("One-time request status", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "State: ${workInfo?.state?.name ?: "(nothing enqueued yet)"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (workInfo?.state == WorkInfo.State.SUCCEEDED) {
                        val data = workInfo?.outputData
                        val date = data?.getString("date")
                        val rateCount = data?.getInt("rate_count", 0)
                        Text(
                            "Output data -> date: $date, rate_count: $rateCount",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Text(
                "See docs/07-workmanager.md for the full mental model, retry/backoff " +
                    "behavior, and how to inspect the underlying JobScheduler job via adb.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
