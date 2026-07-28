# 6 · Coroutines Fundamentals

> **Goal:** understand coroutines as a *mechanism* — builders (`launch` vs `async`), structured
> concurrency, `coroutineScope` vs `supervisorScope`, cooperative cancellation, and the three
> named dispatchers — by reading a live, timestamped, thread-tagged event log. This topic is
> deliberately NOT about how the UI observes state (see `learn/flows` /
> [03-livedata-and-flows.md](03-livedata-and-flows.md) for that); it's about what coroutines
> actually do underneath.

Files involved:
- `learn/coroutines/CoroutinesDemoViewModel.kt` — every function below, each appending to one log
- `learn/coroutines/CoroutinesDemoScreen.kt` — one button per function, rendering the log live

---

## The mental model

A **coroutine builder** starts a coroutine:

- `launch { }` — fire-and-forget. Returns a `Job`. Use it when you don't need a result back.
- `async { }` — fire-and-*get-a-result*-later. Returns a `Deferred<T>`; call `.await()` to get `T`
  (suspending until it's ready).

**Structured concurrency** is the rule that a coroutine can never outlive the scope that launched
it: every `launch`/`async` becomes a *child* of the scope's `Job`. The scope's job won't complete
until all its children do, and cancelling the scope cancels every child, recursively. This is what
makes `viewModelScope` safe — when the `ViewModel` is cleared, its scope is cancelled, and every
coroutine started with `viewModelScope.launch { ... }` is torn down with it. There is no way for a
coroutine to "leak" outside the scope that created it (unless you explicitly break the rule — see
`GlobalScope` in Common pitfalls).

`coroutineScope { }` and `supervisorScope { }` both create a new scope tied to the *current*
coroutine's context, then suspend until every child inside the block finishes. They differ only in
how a child's failure affects its siblings:

| | `coroutineScope` | `supervisorScope` |
|---|---|---|
| Child throws | cancels **all other children**, then the scope itself rethrows | only that child fails; siblings keep running |
| Underlying job | plain `Job` | `SupervisorJob` |
| Use when | the children are a single unit of work (all-or-nothing) | the children are independent (one failing shouldn't kill the rest) |

**Cooperative cancellation**: calling `job.cancel()` does not forcibly stop a thread — it marks the
coroutine's job as "cancelling" and throws a `CancellationException` at the next **suspension
point** the coroutine reaches (`delay()`, `yield()`, any other `suspend` function that checks
`isActive`). A tight loop with no suspension point (e.g. `while (true) { /* pure CPU work */ }`
with no `delay`/`yield`/`ensureActive()` inside) will **not** respond to cancellation — it has no
opportunity to notice. That's why every long-running loop in real code needs a suspension point or
an explicit `ensureActive()` check.

**Dispatchers** decide which thread pool a coroutine's code actually runs on:

- `Dispatchers.Main` — the UI thread. `viewModelScope`'s coroutines start here by default.
- `Dispatchers.IO` — a large, elastic thread pool meant for blocking I/O (disk, network calls that
  block, database access).
- `Dispatchers.Default` — a pool sized to the number of CPU cores, meant for CPU-bound work
  (sorting, parsing, heavy computation).

`IO` and `Default` actually share an underlying worker pool in `kotlinx.coroutines` (`IO` is a
*view* over the same scheduler with a much higher thread limit), so their thread names can look
similar. What matters for this demo is simpler: neither is the main thread.

---

## Step-by-step: what each button proves

### 1 · Sequential (2 awaits) → `runSequential()`

```kotlin
fun runSequential() = viewModelScope.launch {
    log("== runSequential: two awaits, back to back ==")
    fakeNetworkCall("fetchA")
    fakeNetworkCall("fetchB")
    log("== runSequential done (~2s total) ==")
}

private suspend fun fakeNetworkCall(label: String) {
    log("started $label")
    delay(1000)
    log("finished $label")
}
```

Each `fakeNetworkCall` is a plain suspend function call — it must complete before the next line
runs. Reading the log, `finished fetchA` and `started fetchB` are ~0ms apart, and the whole thing
takes ~2 seconds: two 1-second delays, back to back.

### 2 · Concurrent (async + awaitAll) → `runConcurrent()`

```kotlin
fun runConcurrent() = viewModelScope.launch {
    log("== runConcurrent: async + awaitAll ==")
    val deferredA = async { fakeNetworkCall("fetchA") }
    val deferredB = async { fakeNetworkCall("fetchB") }
    awaitAll(deferredA, deferredB)
    log("== runConcurrent done (~1s total) ==")
}
```

Both `async` calls **start immediately** — `awaitAll` only suspends until *both* are done. The log
shows `started fetchA` and `started fetchB` almost simultaneously, and the total time is ~1 second,
not ~2 — the two delays overlap. This is the direct, timestamped contrast with `runSequential()`.

### 3 · Start cancellable job / Cancel job

```kotlin
fun startCancellableJob() {
    tickerJob = viewModelScope.launch {
        log("== startCancellableJob: launched (20 x 300ms ticks) ==")
        try {
            repeat(20) { i ->
                delay(300) // <- suspension point: cancellation is checked here
                log("tick $i")
            }
            log("== ticker finished all 20 ticks unaided ==")
        } finally {
            log("== ticker finally: cleanup ran (cooperative cancellation via delay()) ==")
        }
    }
}

fun cancelRunningJob() {
    log("== cancelRunningJob: requesting cancellation ==")
    tickerJob?.cancel()
}
```

Tap **Start cancellable job**, wait for a few ticks, then tap **Cancel job**. The tick log stops
almost immediately (at most 300ms later, at the next `delay()`), and the very next line is the
`finally` block's log — proof that `cancel()` didn't just kill the coroutine silently, it unwound
through the `try/finally` exactly like a thrown exception would, letting cleanup code run.

### 4 · coroutineScope vs supervisorScope → `demonstrateScopeFailure()`

```kotlin
try {
    coroutineScope {
        launch { throw RuntimeException("boom") }
        launch {
            delay(500)
            log("[coroutineScope] sibling A: did I run?")
        }
    }
} catch (e: Exception) {
    log("[coroutineScope] caught: ${e.message} -- sibling A's line above should be MISSING")
}

supervisorScope {
    launch(supervisorExceptionHandler) { throw RuntimeException("boom") }
    launch {
        delay(500)
        log("[supervisorScope] sibling A: did I run?")
    }
}
```

In the `coroutineScope` section, the first child throws immediately; because a plain `Job`
propagates a child's failure to cancel all its siblings, the second `launch` (which is still
waiting out its `delay(500)`) gets cancelled before it can log its line — **"sibling A: did I
run?" never appears**, and the exception is re-thrown out of `coroutineScope` for the surrounding
`try/catch` to observe.

In the `supervisorScope` section, the same shape runs — but because the scope's job is a
`SupervisorJob`, the first child's failure is isolated: it does not cancel the second `launch`.
Sibling A's `delay(500)` completes normally and **its line DOES appear** in the log. The failing
child's exception is routed to the `CoroutineExceptionHandler` attached to it (`supervisorExceptionHandler`)
instead of crashing the app — that handler exists specifically because direct children of a
`supervisorScope`/`SupervisorJob` are treated as "roots" for exception handling, so nothing else
would catch that exception otherwise.

### 5 · Show dispatcher thread names → `demonstrateDispatchers()`

```kotlin
fun demonstrateDispatchers() = viewModelScope.launch {
    log("running under Dispatchers.Main (ViewModel default)")
    withContext(Dispatchers.IO) {
        log("running under Dispatchers.IO (blocking I/O, large thread pool)")
    }
    withContext(Dispatchers.Default) {
        log("running under Dispatchers.Default (CPU-bound, pool sized to cores)")
    }
    log("back on Dispatchers.Main after both withContext calls")
}
```

Read the `[thread name]` tag on each of the four lines: the first and last say `[main]`, the
middle two say something like `[DefaultDispatcher-worker-N]` — proving `withContext` actually
hopped the coroutine to a different thread pool and back, without you managing any threads
yourself.

---

## Try it

1. Open the app → **Coroutines Fundamentals**.
2. Tap **Sequential (2 awaits)**, and watch the log — notice the ~2 second gap between the first
   `started fetchA` and the final `finished fetchB`.
3. Tap **Concurrent (async + awaitAll)** — same shape of work, but the `started` lines land almost
   together and the whole thing finishes in ~1 second.
4. Tap **Start cancellable job**, let a few `tick N` lines print, then tap **Cancel job** before
   all 20 ticks complete. Confirm the `finally` cleanup line appears right after.
5. Tap **coroutineScope vs supervisorScope** and compare the two sections in the log: sibling A's
   line is missing under `coroutineScope`, present under `supervisorScope`.
6. Tap **Show dispatcher thread names** and read the `[thread]` tag on each of the four lines.
7. Tap **Clear log** to reset and try any of the above again.

---

## Common pitfalls

- **`GlobalScope.launch { }` instead of a proper scope** — it isn't tied to any lifecycle, so it
  keeps running (and can leak memory/work) even after the screen or ViewModel is gone. Always
  launch from `viewModelScope`, `lifecycleScope`, or a scope you cancel yourself.
- **Assuming `async { }.await()` runs concurrently by default** — calling `.await()` right after
  starting one `async` before starting the next makes it sequential again, since `.await()`
  suspends immediately. Start *all* the `async`s first, then `await`/`awaitAll` them.
- **Forgetting `withContext` for blocking calls on `Dispatchers.Main`** — running disk/network/DB
  work directly on the main-thread-backed scope freezes the UI. Wrap blocking work in
  `withContext(Dispatchers.IO) { ... }`.
- **Swallowing `CancellationException` in a broad `catch (e: Exception)`** — this breaks
  cooperative cancellation, because the coroutine machinery relies on that exception propagating
  to actually finish cancelling. Either rethrow it (`if (e is CancellationException) throw e`) or,
  better, use `finally { }` for cleanup instead of a catch-all.

## Further reading
- Coroutines on Android: https://developer.android.com/kotlin/coroutines
- Coroutines guide: https://kotlinlang.org/docs/coroutines-guide.html
- Exception handling: https://kotlinlang.org/docs/exception-handling.html
