package dev.example.currencyconverter.learn.coroutines

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Coroutine builders, structured concurrency, dispatchers, and cancellation -- shown as a live,
 * timestamped event log rather than a single number, since the whole point is *when* and on
 * *which thread* things happen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoroutinesDemoScreen(
    onBack: () -> Unit,
    viewModel: CoroutinesDemoViewModel = viewModel()
) {
    val log by viewModel.log.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    // Auto-scroll to the newest line whenever the log grows.
    LaunchedEffect(log.size) {
        if (log.isNotEmpty()) {
            listState.animateScrollToItem(log.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Coroutines Fundamentals") },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "Every button below appends timestamped, thread-tagged lines to the log so you " +
                    "can see how coroutines actually schedule work.",
                style = MaterialTheme.typography.bodyMedium
            )

            Button(
                onClick = { viewModel.runSequential() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Sequential (2 awaits)") }

            Button(
                onClick = { viewModel.runConcurrent() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Concurrent (async + awaitAll)") }

            Button(
                onClick = { viewModel.startCancellableJob() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Start cancellable job") }

            OutlinedButton(
                onClick = { viewModel.cancelRunningJob() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cancel job") }

            Button(
                onClick = { viewModel.demonstrateScopeFailure() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("coroutineScope vs supervisorScope") }

            Button(
                onClick = { viewModel.demonstrateDispatchers() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Show dispatcher thread names") }

            OutlinedButton(
                onClick = viewModel::clearLog,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Clear log") }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(log) { line ->
                        Text(
                            line,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
