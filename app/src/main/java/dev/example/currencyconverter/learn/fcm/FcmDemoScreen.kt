package dev.example.currencyconverter.learn.fcm

import android.Manifest
import android.os.Build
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.google.firebase.messaging.FirebaseMessaging

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FcmDemoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var token by remember { mutableStateOf("(tap “Get token”)") }
    var status by remember { mutableStateOf("") }
    var hasPermission by remember { mutableStateOf(NotificationHelper.hasPermission(context)) }

    // Android 13+ notification permission request.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        status = if (granted) "Notification permission granted ✅" else "Permission denied ❌"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FCM & Notifications") },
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
            Text("Permission granted: $hasPermission")

            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        status = "No runtime permission needed below Android 13."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("1 · Request notification permission") }

            Button(
                onClick = {
                    // Local test — proves the channel + builder without needing a server.
                    val posted = NotificationHelper.showNotification(
                        context,
                        title = "USD → EUR",
                        body = "Local test notification (no server involved)."
                    )
                    status = if (posted) "Local notification posted 🔔" else "Grant permission first."
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("2 · Post a LOCAL test notification") }

            Button(
                onClick = {
                    // Ask Firebase for this device's registration token.
                    FirebaseMessaging.getInstance().token
                        .addOnCompleteListener { task ->
                            token = if (task.isSuccessful) {
                                task.result
                            } else {
                                "Failed: ${task.exception?.message}\n" +
                                    "(Expected until you add a real google-services.json)"
                            }
                        }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("3 · Get FCM registration token") }

            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodyMedium)
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Device FCM token", style = MaterialTheme.typography.titleSmall)
                    Text(
                        token,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            Text(
                "To push a real message: copy the token above, then use the Firebase console " +
                    "(Cloud Messaging → “Send test message”) or the HTTP v1 API. See docs/02-fcm-notifications.md.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
