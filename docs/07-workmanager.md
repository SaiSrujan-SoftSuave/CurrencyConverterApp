# 7 · WorkManager

> **Goal:** understand when to reach for **WorkManager** instead of a plain coroutine or an
> `AlarmManager` alarm — and see a real background job (refreshing USD exchange rates) go through
> `ENQUEUED → RUNNING → SUCCEEDED` while surviving app restarts.

Files involved:
- `learn/workmanager/RateRefreshWorker.kt` — the `CoroutineWorker` that does the actual fetch
- `learn/workmanager/WorkManagerDemoScreen.kt` — UI: enqueue one-time/periodic work, observe status
- `domain/GetLatestRateUseCase.kt` + `data/NetworkModule.kt` — the existing currency-fetching
  domain layer, reused here for a realistic unit of background work

---

## The mental model

WorkManager is for work that:
1. **Must eventually run** — even if the app is killed or the device reboots in the meantime.
2. **Doesn't need to run right now** — it's *deferrable*. "Sync these rates sometime in the next
   few minutes" is fine; "ring this alarm at exactly 7:00 AM" is not (see the AlarmManager topic
   for that case — WorkManager explicitly does **not** guarantee precise timing).
3. Should respect **constraints** — only run on Wi-Fi, only when charging, only when storage isn't
   low, etc.

| | Plain coroutine (e.g. `viewModelScope.launch`) | WorkManager | `AlarmManager` |
|---|---|---|---|
| Survives process death? | No | **Yes** | Yes |
| Survives device reboot? | No | **Yes** (re-schedules automatically) | Only if you re-register on `BOOT_COMPLETED` |
| Respects constraints (network, battery, storage)? | You'd write it yourself | **Built in** | No |
| Precise timing? | N/A (runs immediately) | No — deferrable by design | **Yes**, that's its job |
| Right tool for... | "Do this now, while my screen/ViewModel is alive" | "This must eventually happen, but timing is flexible" | "Fire at this exact wall-clock moment" |

Under the hood, WorkManager doesn't invent a new execution mechanism — on API 23+ it delegates to
the platform's own `JobScheduler` (and falls back to `AlarmManager` + a `BroadcastReceiver` on
older APIs). You get one consistent API regardless of API level.

---

## `CoroutineWorker` vs the legacy `Worker`

Every unit of work is a `ListenableWorker` subclass. Two flavors matter here:

- **`Worker`** — `doWork()` is a plain, blocking function that always runs on a single
  WorkManager-managed background thread. Calling suspend functions inside it needs `runBlocking`,
  which fights the coroutine model and can quietly monopolize WorkManager's thread pool.
- **`CoroutineWorker`** — `doWork()` is a `suspend fun`, so you can call other suspend functions
  (like our `GetLatestRateUseCase`) directly. By default it runs on `Dispatchers.Default`; you can
  point it elsewhere with `withContext(...)` inside `doWork()`, or via `Configuration.Builder`.

`RateRefreshWorker` is a `CoroutineWorker`:

```kotlin
class RateRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): androidx.work.ListenableWorker.Result {
        val useCase = GetLatestRateUseCase(NetworkModule.provideCurrencyRepository())
        val domainResult: kotlin.Result<CurrencyResponse> = useCase.invoke("usd")
        // ...
    }
}
```

### Two `Result` types in one file — a classic gotcha

`RateRefreshWorker` extends `CoroutineWorker` extends `ListenableWorker`, and `ListenableWorker`
declares a **nested** `Result` class (`Result.success()`, `.retry()`, `.failure()`) that describes
the *outcome of the worker*. Meanwhile `GetLatestRateUseCase.invoke()` returns `kotlin.Result` — the
standard library's success/failure wrapper — describing the *outcome of the network call*.

Because the nested class is inherited, a bare `Result` inside the worker body would resolve to
`ListenableWorker.Result`, silently shadowing `kotlin.Result`. `RateRefreshWorker.kt` avoids the
ambiguity by spelling both out in full (`kotlin.Result<CurrencyResponse>` and
`androidx.work.ListenableWorker.Result`) instead of relying on a bare `Result`. An import alias
(`import kotlin.Result as KResult`) is another clean way to make the split visible.

---

## Step-by-step: how it's wired

### Step 1 — Do the work and report an outcome

```kotlin
val response = domainResult.getOrNull()
return if (domainResult.isSuccess && response != null && response.rates.isNotEmpty()) {
    val outputData = workDataOf(
        "date" to response.date,
        "rate_count" to response.rates.size
    )
    androidx.work.ListenableWorker.Result.success(outputData)
} else if (runAttemptCount < 3) {
    androidx.work.ListenableWorker.Result.retry()
} else {
    androidx.work.ListenableWorker.Result.failure()
}
```

- `workDataOf(...)` builds a small, serializable `Data` payload (primitives + strings only — it's
  not a general-purpose data store, and has a size limit).
- `Result.retry()` asks WorkManager to try again later using **default exponential backoff**
  (starting at 10 seconds, doubling each time, capped at ~5 hours) — you can tune this with
  `.setBackoffCriteria(...)` on the request builder.
- `runAttemptCount` (inherited from `ListenableWorker`) tells you how many times this worker has
  already been attempted, so you can give up after N tries instead of retrying forever.

### Step 2 — Constraints

```kotlin
val request = OneTimeWorkRequestBuilder<RateRefreshWorker>()
    .setConstraints(
        Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
    )
    .build()
```

WorkManager won't even start the job until the constraint is satisfied — no network, no attempt,
no wasted battery on a call that would just fail.

### Step 3 — `OneTimeWorkRequest` vs `PeriodicWorkRequest`

```kotlin
// Run once.
val oneTime = OneTimeWorkRequestBuilder<RateRefreshWorker>().build()

// Run roughly every 15 minutes, forever (until cancelled).
val periodic = PeriodicWorkRequestBuilder<RateRefreshWorker>(15, TimeUnit.MINUTES).build()
```

**15 minutes is the OS-enforced floor** for periodic work — pass a shorter interval and the
platform silently clamps it up to 15 minutes. There's no way around this; it exists to protect
battery life across the whole device, not just your app.

### Step 4 — Unique work names prevent double-scheduling

```kotlin
workManager.enqueueUniquePeriodicWork(
    "rate_refresh_periodic",
    ExistingPeriodicWorkPolicy.KEEP,
    periodic
)
```

If you enqueue periodic work with a plain `enqueue()` every time the demo screen opens, you'll end
up with a new periodic job stacked on top of the last one — same worker, running multiple times
per interval. `enqueueUniqueWork` / `enqueueUniquePeriodicWork` name the job so there's only ever
one. The policy decides what happens if that name is already scheduled:

- `KEEP` — leave the existing schedule alone (what the demo uses — re-opening the screen and
  tapping "enqueue" again is a no-op if it's already scheduled).
- `REPLACE` — cancel the existing one and start fresh with the new request.
- `ExistingWorkPolicy` has the equivalent options (plus `APPEND`/`APPEND_OR_REPLACE`) for
  one-time unique work chains.

Cancelling by that same name is symmetric:

```kotlin
workManager.cancelUniqueWork("rate_refresh_periodic")
```

### Step 5 — Observing `WorkInfo` from Compose

```kotlin
val workInfo: WorkInfo? by (oneTimeRequestId?.let { id ->
    workManager.getWorkInfoByIdFlow(id)
} ?: flowOf(null)).collectAsStateWithLifecycle(initialValue = null)
```

`getWorkInfoByIdFlow(id)` returns a `Flow<WorkInfo?>` that re-emits whenever that work's row in
WorkManager's internal database changes — no manual polling. `collectAsStateWithLifecycle()` ties
the collection to the composable's lifecycle so it pauses while the screen is backgrounded.
`WorkInfo.state` is one of `ENQUEUED`, `RUNNING`, `SUCCEEDED`, `FAILED`, `CANCELLED`, `BLOCKED`
(waiting on a prerequisite in a work chain). On `SUCCEEDED`, `workInfo.outputData` carries whatever
`Data` the worker returned via `Result.success(outputData)`.

---

## Try it

1. Open the app → **WorkManager**.
2. Tap **"1 · Enqueue one-time refresh"**. Watch the status card: it should move
   `ENQUEUED → RUNNING → SUCCEEDED`, and once it succeeds you'll see the `date` and `rate_count`
   pulled straight from the worker's output data.
3. Tap **"2 · Enqueue periodic refresh"** to schedule the 15-minute recurring job, then
   **"3 · Cancel periodic work"** to tear it down again.
4. To see the real platform job WorkManager created underneath (API 23+ uses `JobScheduler`), run:
   ```bash
   adb shell dumpsys jobscheduler | grep -A 5 currencyconverter
   ```
   You should see an entry for this app's job, including its constraints.

---

## Common pitfalls

- **Expecting periodic work to run more often than every 15 minutes.** It won't — the platform
  clamps it. If you need tighter timing, this isn't the right tool (consider a foreground service
  or, for exact alarms, `AlarmManager`).
- **Forgetting `setRequiredNetworkType(NetworkType.CONNECTED)`** and being surprised when the job
  fails (or never even attempts the network call) with no connectivity.
- **Using a plain `Worker` and doing suspend/blocking work wrong** — either blocking WorkManager's
  shared thread pool for too long, or wrapping suspend calls in `runBlocking` instead of just using
  `CoroutineWorker` in the first place.
- **Not using a unique work name.** Calling `enqueue()` (instead of `enqueueUniqueWork` /
  `enqueueUniquePeriodicWork`) every time a screen opens schedules a brand-new, independent job
  each time — you end up with duplicates silently piling up.

---

## Further reading
- Getting started: https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started
- Defining work: https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/define-work
