package dev.example.currencyconverter.learn.aidl

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Process

/**
 * The "server" side of the AIDL / Binder demo.
 *
 * This Service is declared in the manifest with `android:process=":remote"` (already wired in
 * for you by the integrator) — that single attribute is what makes Android start this Service in
 * a **second, genuinely separate OS process** (`dev.example.currencyconverter:remote`), not just
 * a separate Kotlin object inside the same process as the rest of the app. Everything else about
 * writing the class is identical to any other bound Service; the cross-process behavior comes
 * entirely from that manifest attribute plus the AIDL-generated `Stub`/`Proxy` marshaling code.
 *
 * [ICurrencyExchangeService] is in the same package as this class (generated from
 * `app/src/main/aidl/.../ICurrencyExchangeService.aidl`), so it's visible here with no import.
 */
class CurrencyExchangeService : Service() {

    private val binder = object : ICurrencyExchangeService.Stub() {

        override fun getServicePid(): Int {
            // Runs on a Binder thread inside THIS process. If the caller lives in a different
            // process, this PID will differ from theirs — that's the whole point of the demo.
            return Process.myPid()
        }

        override fun convert(amount: Double, rate: Double): Double {
            return amount * rate
        }
    }

    override fun onBind(intent: Intent): IBinder = binder
}
