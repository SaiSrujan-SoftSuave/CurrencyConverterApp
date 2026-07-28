package dev.example.currencyconverter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.example.currencyconverter.learn.LearnNavHost
import dev.example.currencyconverter.learn.fcm.NotificationHelper
import dev.example.currencyconverter.ui.theme.CurrencyConverterTheme

/**
 * Single-activity host for every demo.
 *
 * The whole app now lives inside one [LearnNavHost]; individual topics are destinations.
 * Because it is a single activity, deep links resolve here and Navigation Compose routes
 * them to the right screen (see the `deepLinks = [...]` block in LearnNavHost).
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Notification channels must exist before any notification is posted (see FCM demo).
        NotificationHelper.createChannels(this)

        enableEdgeToEdge()
        setContent {
            CurrencyConverterTheme {
                LearnNavHost()
            }
        }
    }
}
