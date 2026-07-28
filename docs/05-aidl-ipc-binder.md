# 5 · AIDL / IPC (Binder)

> **Goal:** understand how AIDL + Binder let two processes — here, two processes of *this same
> app* — call each other's methods almost like a normal method call, and prove on screen that the
> call really crossed a process boundary by comparing OS process IDs (PIDs) on both sides.

Files involved:
- `app/src/main/aidl/dev/example/currencyconverter/learn/aidl/ICurrencyExchangeService.aidl` — the
  interface contract; the AIDL compiler generates `Stub` (server base class) and `Stub.Proxy`
  (client marshaling code) from it
- `learn/aidl/CurrencyExchangeService.kt` — the "server": a `Service` that runs in a second OS
  process and implements the generated `Stub`
- `learn/aidl/AidlDemoScreen.kt` — the "client" UI: binds to the service, calls its methods, shows
  both PIDs side by side
- `AndroidManifest.xml` — the `<service>` entry with `android:process=":remote"`

---

## The mental model

Normally, calling a method just jumps to another address in the same process's memory. AIDL exists
for the case where the code you want to call lives in **a different process** — a different app,
or (as in this demo) a second process of your own app. You can't just call a function pointer across
a process boundary, so the arguments have to be serialized, sent through the kernel, and the result
sent back. AIDL's job is to generate all of that plumbing for you from one `.aidl` contract:

- **`Stub`** — an abstract class generated on the *server* side. It implements `IBinder` and
  contains the code that receives a raw transaction, unmarshals the arguments out of a `Parcel`,
  and calls your real implementation. You subclass it and fill in the actual logic.
- **`Proxy`** — a class generated on the *client* side, returned by `Stub.asInterface(binder)` when
  the binder is remote. Every interface method on the `Proxy` marshals its arguments into a
  `Parcel` and calls `IBinder.transact()`, then **blocks the calling thread** until a reply comes
  back.
- **The Binder kernel driver** — sits between the two processes. `transact()` hands the `Parcel` to
  the driver, which wakes up a thread in the service process's Binder thread pool, delivers the
  data, and that thread invokes your real `Stub` method. The return value is marshaled back the
  same way.

So one call to `service.convert(amount, rate)` on the client actually does: marshal → `transact()`
→ kernel driver → unmarshal on a Binder thread in the *other* process → run your real code → marshal
the result → deliver it back to the blocked client thread. `Stub.asInterface()` is the one bit of
magic that hides all of this: if the binder happens to be in the *same* process, it just hands back
the real object with no marshaling at all — which is exactly why this demo forces the service into
`android:process=":remote"`, so we're guaranteed to exercise the full cross-process path and not
accidentally get the same-process shortcut.

---

## Step-by-step

### Step 1 — Define the contract (AIDL)

`ICurrencyExchangeService.aidl`:

```
package dev.example.currencyconverter.learn.aidl;

interface ICurrencyExchangeService {
    double convert(double amount, double rate);
    int getServicePid();
}
```

The AGP AIDL compiler turns this into a Java interface `ICurrencyExchangeService` with a nested
`Stub` (abstract, implements `IBinder`) and `Stub.Proxy` (the marshaling client), all in package
`dev.example.currencyconverter.learn.aidl` — the same package `CurrencyExchangeService.kt` and
`AidlDemoScreen.kt` live in, so both can reference `ICurrencyExchangeService` with **no import**.

### Step 2 — Implement the server (`CurrencyExchangeService.kt`)

```kotlin
class CurrencyExchangeService : Service() {

    private val binder = object : ICurrencyExchangeService.Stub() {

        override fun getServicePid(): Int {
            // Runs on a Binder thread inside THIS process.
            return Process.myPid()
        }

        override fun convert(amount: Double, rate: Double): Double {
            return amount * rate
        }
    }

    override fun onBind(intent: Intent): IBinder = binder
}
```

`onBind()` hands the framework the `Stub` implementation; everything about marshaling arguments in
and results out is handled by the generated `Stub` base class — you only write the real logic.

### Step 3 — Make it a genuinely separate process (already wired into the manifest for you)

A plain `Service` still runs in your app's main process by default — that would make this demo
meaningless, since "cross-process" would really just be "cross-class." The integrator already
added the piece that makes it real:

```xml
<service
    android:name=".learn.aidl.CurrencyExchangeService"
    android:process=":remote"
    android:exported="false" />
```

`android:process=":remote"` tells the OS to start a **second process** for this component —
`dev.example.currencyconverter:remote` — with its own PID, its own heap, its own Binder thread
pool. Without this one attribute, the service would run in-process and `getServicePid()` would
return the *same* PID as the caller, silently defeating the whole point of the demo.

The Gradle side is also already applied for you: AGP 8+ requires opting in to AIDL compilation
explicitly, so `app/build.gradle.kts` has:

```kotlin
android {
    buildFeatures {
        aidl = true
    }
}
```

Without it, the `.aidl` file under `app/src/main/aidl/` is simply ignored by the build.

### Step 4 — Bind from the client (`AidlDemoScreen.kt`)

```kotlin
val connection = remember {
    object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = ICurrencyExchangeService.Stub.asInterface(binder)
            isBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            isBound = false
        }
    }
}

DisposableEffect(Unit) {
    onDispose {
        if (isBound) {
            context.unbindService(connection)
        }
    }
}
```

```kotlin
context.bindService(
    Intent(context, CurrencyExchangeService::class.java),
    connection,
    Context.BIND_AUTO_CREATE
)
```

`Stub.asInterface(binder)` is what turns the raw `IBinder` you get in `onServiceConnected` into a
typed `ICurrencyExchangeService` — concretely, a `Proxy` instance here, because the binder came
from another process.

### Step 5 — Call it off the main thread

```kotlin
scope.launch {
    try {
        val pid = withContext(Dispatchers.IO) {
            currentService.getServicePid()
        }
        remotePid = pid
    } catch (e: RemoteException) {
        status = "RemoteException: ${e.message}"
    }
}
```

`Proxy` methods call `IBinder.transact()`, which **blocks the calling thread** until the driver
delivers a reply from the other process — indistinguishable, from the thread's point of view, from
a slow synchronous network call. Doing this on the main thread would jank (or ANR) the UI, so every
AIDL call in this demo is dispatched to `Dispatchers.IO`. The same pattern is used for
`convert(amount, rate)`.

Every call is also wrapped in `try { ... } catch (e: RemoteException)` — the remote process can be
killed by the system (low memory, force-stop, etc.) at any moment, including mid-transaction, and
`RemoteException` is how the framework surfaces that to the caller.

### Step 6 — Compare PIDs on screen

The screen shows this app's own PID immediately via `Process.myPid()` (no binding needed), and
once bound, the remote PID obtained through `getServicePid()`. If they differ, the round trip
really left the calling process — that's the proof.

---

## Try it

1. Build and install the app (`./gradlew :app:installDebug`, or run it from Android Studio).
2. Open the app → **AIDL / IPC (Binder)**. Note the PID shown at the top — that's the main process.
3. Tap **"1 · Bind to remote service"**, then **"2 · Get remote service PID"**. The screen should
   show a *different* PID and the "✅ PIDs differ" message.
4. Enter an amount/rate and tap **"3 · Convert via AIDL call"** — the result comes back from the
   remote process's `convert()` implementation.
5. Confirm independently from a terminal while the app is running:

   ```bash
   adb shell ps -A | grep dev.example.currencyconverter
   ```

   (or `adb shell ps | grep currencyconverter` on older devices). You should see **two rows**:

   ```
   u0_a123   12345  ...  dev.example.currencyconverter
   u0_a123   12489  ...  dev.example.currencyconverter:remote
   ```

   Two different PIDs, two separate processes — matching what steps 1–3 showed on screen. The
   second row (and its PID) only appears **after** you tap "Bind"; it disappears again once the
   remote process is stopped (e.g. by the system, or by leaving the screen and letting it idle out).

---

## Common pitfalls

- **Forgetting `android.buildFeatures.aidl = true`** — the `.aidl` file is silently ignored, no
  `ICurrencyExchangeService` class is generated, and the client/server code fails to compile with
  "unresolved reference."
- **Forgetting `android:process=":remote"`** — the service quietly runs in the main process. The
  code still compiles and runs, but `getServicePid()` returns the *same* PID as the caller, and the
  demo's whole point (proving cross-process IPC) silently fails.
- **Calling AIDL methods on the main thread** — `transact()` blocks until the other process
  replies. On the main thread this janks the UI at best and triggers an ANR at worst. Always hop to
  a background dispatcher.
- **Not unbinding** — an unmatched `bindService()` leaks the `ServiceConnection` and keeps the
  remote process alive indefinitely, wasting memory and battery. Always unbind in
  `DisposableEffect`'s `onDispose` (or the equivalent lifecycle callback outside Compose).
- **Ignoring `RemoteException`** — the remote process can die between binding and any given call
  (low memory kill, force-stop, crash). Every AIDL call can throw `RemoteException` and should be
  wrapped accordingly, exactly like a flaky network call.

## Further reading
- AIDL overview: https://developer.android.com/develop/background-work/services/aidl
- Bound services: https://developer.android.com/guide/components/bound-services
- Processes and threads: https://developer.android.com/guide/components/processes-and-threads
