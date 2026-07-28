package dev.example.currencyconverter.learn.aidl

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.Process
import android.os.RemoteException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AidlDemoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // This app's own PID — available immediately, no binding required.
    val localPid = remember { Process.myPid() }

    var status by remember { mutableStateOf("") }
    var isBound by remember { mutableStateOf(false) }
    var service by remember { mutableStateOf<ICurrencyExchangeService?>(null) }
    var remotePid by remember { mutableStateOf<Int?>(null) }

    var amountText by remember { mutableStateOf("100") }
    var rateText by remember { mutableStateOf("83.12") }
    var convertResult by remember { mutableStateOf<Double?>(null) }

    // A real ServiceConnection: onServiceConnected hands us a raw IBinder that we turn back into
    // a typed interface via Stub.asInterface(). If asInterface() detects the binder is actually
    // local (same process), it hands back the real object directly instead of a Proxy — but here
    // the manifest's android:process=":remote" guarantees we always get a cross-process Proxy.
    val connection = remember {
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                service = ICurrencyExchangeService.Stub.asInterface(binder)
                isBound = true
                status = "Bound to remote service ✅"
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                service = null
                isBound = false
                remotePid = null
                status = "Service disconnected (remote process died?)"
            }
        }
    }

    // Always unbind when leaving the screen — otherwise the connection (and the remote process
    // it's keeping alive) leaks past this Composable's lifetime.
    DisposableEffect(Unit) {
        onDispose {
            if (isBound) {
                context.unbindService(connection)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AIDL / IPC (Binder)") },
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
            Text("This app's PID (main process): $localPid")
            Text("Bound to remote service: $isBound")

            Button(
                onClick = {
                    status = "Binding…"
                    val intent = Intent(context, CurrencyExchangeService::class.java)
                    val bound = context.bindService(
                        intent,
                        connection,
                        Context.BIND_AUTO_CREATE
                    )
                    if (!bound) {
                        status = "bindService() returned false — check the manifest entry."
                    }
                },
                enabled = !isBound,
                modifier = Modifier.fillMaxWidth()
            ) { Text("1 · Bind to remote service") }

            Button(
                onClick = {
                    val currentService = service
                    if (currentService == null) {
                        status = "Not bound yet — tap step 1 first."
                        return@Button
                    }
                    scope.launch {
                        try {
                            // A real Binder call: this blocks the calling thread until the
                            // driver returns a reply from the OTHER process, so it must never
                            // run on the main thread.
                            val pid = withContext(Dispatchers.IO) {
                                currentService.getServicePid()
                            }
                            remotePid = pid
                            status = "Got remote PID via a real cross-process Binder call."
                        } catch (e: RemoteException) {
                            status = "RemoteException: ${e.message} (remote process died mid-call?)"
                        }
                    }
                },
                enabled = isBound,
                modifier = Modifier.fillMaxWidth()
            ) { Text("2 · Get remote service PID") }

            remotePid?.let { pid ->
                Text("Remote service PID: $pid")
                Text(
                    if (pid != localPid) {
                        "✅ PIDs differ → this proved real cross-process IPC!"
                    } else {
                        "⚠️ still same process? Check android:process=\":remote\" in the manifest."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = rateText,
                onValueChange = { rateText = it },
                label = { Text("Rate") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    val currentService = service
                    val amount = amountText.toDoubleOrNull()
                    val rate = rateText.toDoubleOrNull()
                    when {
                        currentService == null -> status = "Not bound yet — tap step 1 first."
                        amount == null || rate == null -> status = "Enter valid numbers for amount and rate."
                        else -> {
                            scope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) {
                                        currentService.convert(amount, rate)
                                    }
                                    convertResult = result
                                    status = "Converted via the remote service's AIDL method."
                                } catch (e: RemoteException) {
                                    status = "RemoteException: ${e.message} (remote process died mid-call?)"
                                }
                            }
                        }
                    }
                },
                enabled = isBound,
                modifier = Modifier.fillMaxWidth()
            ) { Text("3 · Convert via AIDL call") }

            convertResult?.let { result ->
                Text("Result: $result", fontFamily = FontFamily.Monospace)
            }

            if (status.isNotBlank()) {
                Text(status, style = MaterialTheme.typography.bodyMedium)
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("What just happened", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "CurrencyExchangeService runs in a second OS process " +
                            "(dev.example.currencyconverter:remote), started the first time you " +
                            "bind. bindService() + ServiceConnection hand you an IBinder; " +
                            "Stub.asInterface(binder) wraps it in a generated Proxy. Every call " +
                            "on that Proxy — getServicePid(), convert() — marshals its arguments " +
                            "into a Parcel, sends them through the Binder kernel driver into the " +
                            "remote process, runs your real Stub implementation there, and " +
                            "marshals the result back. Comparing the two PIDs on screen is proof " +
                            "this round trip really crossed a process boundary, not just a " +
                            "function call inside one process. See docs/05-aidl-ipc-binder.md.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
