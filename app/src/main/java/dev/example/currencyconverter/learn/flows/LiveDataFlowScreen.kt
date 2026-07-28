package dev.example.currencyconverter.learn.flows

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.livedata.observeAsState

/**
 * Observes all three primitives the lifecycle-safe way:
 *  - LiveData   -> observeAsState()
 *  - StateFlow  -> collectAsStateWithLifecycle()   (pauses collection when app is backgrounded)
 *  - SharedFlow -> LaunchedEffect { collect { ... } }  (events, shown once in a snackbar)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveDataFlowScreen(
    onBack: () -> Unit,
    viewModel: LiveDataFlowViewModel = viewModel()
) {
    // 1. LiveData -> Compose State. Initial value while LiveData is still null.
    val liveValue by viewModel.liveCounter.observeAsState(0)

    // 2. StateFlow -> Compose State, collection tied to the composable's lifecycle.
    val stateValue by viewModel.stateCounter.collectAsStateWithLifecycle()

    // 3. SharedFlow -> handled as transient events, not state.
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            snackbarHostState.showSnackbar(event)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("LiveData & Flows") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ValueCard("LiveData", liveValue, "observeAsState()")
            ValueCard("StateFlow", stateValue, "collectAsStateWithLifecycle()")

            Text(
                "SharedFlow emits a one-shot event every 5th tick — watch the snackbar. " +
                    "It has no stored value, so there is nothing to display as a number.",
                style = MaterialTheme.typography.bodyMedium
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = viewModel::increment) { Text("Increment") }
                OutlinedButton(onClick = viewModel::reset) { Text("Reset") }
            }
        }
    }
}

@Composable
private fun ValueCard(name: String, value: Int, observedVia: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text("$value", style = MaterialTheme.typography.headlineLarge)
            Text("observed via $observedVia", style = MaterialTheme.typography.bodySmall)
        }
    }
}
