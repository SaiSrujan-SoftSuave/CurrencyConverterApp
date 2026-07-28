package dev.example.currencyconverter.learn

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.example.currencyconverter.learn.paging.view.CurrencyPagingActivity

/**
 * A topic that the launcher menu can open. Either a Compose [route] inside the NavHost,
 * or a full-screen [activity] Intent (used by the View-based RecyclerView demo).
 */
private data class Topic(
    val title: String,
    val subtitle: String,
    val route: String? = null,
    val launchesActivity: Boolean = false
)

private val topics = listOf(
    Topic(
        "1 · Deeplinking",
        "Open a specific screen from an external URI (custom scheme + https App Link).",
        route = LearnDestinations.deeplink("eur")
    ),
    Topic(
        "2 · FCM & Notifications",
        "Firebase Cloud Messaging, notification channels, runtime permission.",
        route = LearnDestinations.FCM
    ),
    Topic(
        "3 · LiveData & Flows",
        "LiveData vs StateFlow vs SharedFlow, observed the lifecycle-safe way.",
        route = LearnDestinations.LIVEDATA_FLOWS
    ),
    Topic(
        "4a · Paging (Compose)",
        "Paging 3 + LazyColumn via collectAsLazyPagingItems().",
        route = LearnDestinations.PAGING_COMPOSE
    ),
    Topic(
        "4b · Paging (RecyclerView)",
        "The SAME PagingSource driving a classic PagingDataAdapter + RecyclerView.",
        launchesActivity = true
    ),
    Topic(
        "5 · AIDL / IPC (Binder)",
        "Two OS processes, one interface: prove real cross-process IPC by comparing PIDs.",
        route = LearnDestinations.AIDL_IPC
    ),
    Topic(
        "6 · Coroutines fundamentals",
        "Builders, structured concurrency, dispatchers, and cooperative cancellation via a live thread-tagged log.",
        route = LearnDestinations.COROUTINES
    ),
    Topic(
        "7 · WorkManager",
        "Deferrable, guaranteed background work that survives process death and reboot.",
        route = LearnDestinations.WORKMANAGER
    ),
    Topic(
        "8 · AlarmManager",
        "Precise wall-clock alarms: exact vs inexact, and the Android 12+ special permission.",
        route = LearnDestinations.ALARMMANAGER
    ),
    Topic(
        "9 · App Functions (reference only)",
        "Why this demo can't build here, and the real implementation shape.",
        route = LearnDestinations.APPFUNCTIONS_INFO
    ),
    Topic(
        "Currency Converter",
        "The original app screen, now just another destination.",
        route = LearnDestinations.CURRENCY
    ),
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun LearnHomeScreen(onOpenTopic: (String) -> Unit) {
    val context = LocalContext.current
    Scaffold(
        topBar = { TopAppBar(title = { Text("Android Learning Topics") }) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(topics) { topic ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            when {
                                topic.launchesActivity ->
                                    context.startActivity(Intent(context, CurrencyPagingActivity::class.java))
                                topic.route != null -> onOpenTopic(topic.route)
                            }
                        }
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(
                            topic.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            topic.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
