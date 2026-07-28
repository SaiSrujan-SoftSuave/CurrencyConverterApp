package dev.example.currencyconverter.learn.appfunctions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

// NOTE: This screen intentionally has NO `androidx.appfunctions` imports anywhere in this
// project — that dependency isn't wired into the build (see docs/10-appfunctions.md for why).
// This is pure static, informational Compose content.

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppFunctionsInfoScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("App Functions (reference only)") },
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
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("What is App Functions?", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "App Functions let this app expose specific capabilities — like " +
                            "converting an amount between currencies — directly to system AI " +
                            "agents and assistants. A user could ask an assistant to \"convert " +
                            "100 dollars to euros\" and have it call straight into the app's " +
                            "logic and get a structured answer back, without ever opening this " +
                            "app's UI.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Why there's no working demo here", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "This topic is documentation-only in this project. We tried wiring in " +
                            "the real App Functions library, but it can't build with this " +
                            "project's current Android Gradle Plugin and Kotlin versions — a " +
                            "known tooling gap between them that isn't fixed yet for this " +
                            "Kotlin version. Rather than bump the whole app's Kotlin version " +
                            "just for one demo, this screen and the linked doc describe the " +
                            "correct real-world implementation instead.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Shape of the real code", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "@AppFunction(isDescribedByKDoc = true)\n" +
                            "suspend fun convertCurrency(\n" +
                            "    appFunctionContext: AppFunctionContext,\n" +
                            "    amount: Double,\n" +
                            "    fromCurrency: String,\n" +
                            "    toCurrency: String\n" +
                            "): ConvertedAmount",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Text(
                "See docs/10-appfunctions.md for the full walkthrough — prerequisites, the real " +
                    "Gradle setup, annotation rules, and a complete illustrative code sample.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
