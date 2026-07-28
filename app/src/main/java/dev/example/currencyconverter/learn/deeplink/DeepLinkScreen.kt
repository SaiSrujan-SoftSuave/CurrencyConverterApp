package dev.example.currencyconverter.learn.deeplink

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import dev.example.currencyconverter.data.NetworkModule
import dev.example.currencyconverter.learn.LearnDestinations

/**
 * Deeplinking demo target.
 *
 * The [itemId] here arrives from ONE of three sources, and the code below cannot tell them apart —
 * which is exactly the point:
 *   1. In-app navigation: `navController.navigate(LearnDestinations.deeplink("eur"))`
 *   2. Custom-scheme link:  `currencyapp://learn/deeplink/eur`
 *   3. https App Link:      `https://currency.example.dev/learn/deeplink/eur`
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeepLinkScreen(itemId: String, onBack: () -> Unit) {
    // Resolve the code (e.g. "eur") to a human name using the existing currency map.
    val prettyName = NetworkModule.mapOfCurrency[itemId.lowercase()]
        ?.takeIf { it.isNotBlank() }
        ?: "Unknown currency"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Deeplinking") },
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
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Opened via deep link 🎯", style = MaterialTheme.typography.headlineSmall)

            Text("itemId argument = \"$itemId\"", style = MaterialTheme.typography.titleMedium)
            Text("Resolved currency = $prettyName", style = MaterialTheme.typography.titleMedium)

            Text(
                "Try it yourself from a terminal (device/emulator connected):",
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                "adb shell am start -a android.intent.action.VIEW \\\n" +
                    "  -d \"${LearnDestinations.SCHEME}://learn/deeplink/jpy\"",
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall
            )
            Text(
                "adb shell am start -a android.intent.action.VIEW \\\n" +
                    "  -d \"https://${LearnDestinations.WEB_HOST}/learn/deeplink/gbp\"",
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
