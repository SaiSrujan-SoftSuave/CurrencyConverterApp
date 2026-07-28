package dev.example.currencyconverter.learn.coroutines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext

/**
 * Coroutines *mechanics*, not state observation (that's `learn/flows`). Every action below
 * appends timestamped, thread-tagged lines to [log] so the demo screen can show — in plain
 * text — exactly when and on which thread each coroutine ran.
 *
 * Every public function is fire-and-forget: it starts a [viewModelScope] coroutine and returns
 * immediately, mirroring how a real ViewModel kicks off work from a button click.
 */
class CoroutinesDemoViewModel : ViewModel() {

    private val _log = MutableStateFlow<List<String>>(emptyList())
    val log: StateFlow<List<String>> = _log.asStateFlow()

    /** The job backing [startCancellableJob], so [cancelRunningJob] has something to cancel. */
    private var tickerJob: Job? = null

    /**
     * Only children of a `supervisorScope` are treated as "roots" for exception handling, so a
     * [CoroutineExceptionHandler] attached to one of them is actually invoked instead of the
     * exception crashing the app. See [demonstrateScopeFailure].
     */
    private val supervisorExceptionHandler = CoroutineExceptionHandler { _, throwable ->
        log("[supervisorScope] child failed but was ISOLATED via CoroutineExceptionHandler: ${throwable.message}")
    }

    // ---- logging helper ------------------------------------------------------------------

    private fun log(message: String) {
        val line = "${now()} [${Thread.currentThread().name}] $message"
        _log.update { it + line }
    }

    private fun now(): String =
        // A fresh SimpleDateFormat per call: it is NOT thread-safe, and several of the demos
        // below deliberately log from multiple threads at once.
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())

    fun clearLog() {
        _log.value = emptyList()
    }

    // ---- 1. sequential vs concurrent ------------------------------------------------------

    /** A fake suspending network call: log, suspend for ~1s, log again. */
    private suspend fun fakeNetworkCall(label: String) {
        log("started $label")
        delay(1000)
        log("finished $label")
    }

    /**
     * Two "network calls" awaited one after the other. Each `delay(1000)` fully completes
     * before the next one starts, so the log timestamps show ~2s between start and finish.
     */
    fun runSequential() = viewModelScope.launch {
        log("== runSequential: two awaits, back to back ==")
        fakeNetworkCall("fetchA")
        fakeNetworkCall("fetchB")
        log("== runSequential done (~2s total) ==")
    }

    /**
     * The same two calls, but both are STARTED (via `async`) before either is awaited. They run
     * concurrently, so the log shows both "started" lines close together and both "finished"
     * lines ~1s later — half the time of [runSequential].
     */
    fun runConcurrent() = viewModelScope.launch {
        log("== runConcurrent: async + awaitAll ==")
        val deferredA = async { fakeNetworkCall("fetchA") }
        val deferredB = async { fakeNetworkCall("fetchB") }
        awaitAll(deferredA, deferredB)
        log("== runConcurrent done (~1s total) ==")
    }

    // ---- 2. cooperative cancellation -------------------------------------------------------

    /**
     * Launches a ticking coroutine that would run for 20 * 300ms = 6s if left alone. Each
     * `delay(300)` is a suspension point where cancellation is checked, which is exactly what
     * makes [cancelRunningJob] able to stop it cooperatively.
     */
    fun startCancellableJob() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            log("== startCancellableJob: launched (20 x 300ms ticks) ==")
            try {
                repeat(20) { i ->
                    delay(300) // <- suspension point: cancellation is checked here
                    log("tick $i")
                }
                log("== ticker finished all 20 ticks unaided ==")
            } finally {
                // Runs whether the loop finished normally OR the job was cancelled — proof that
                // cancellation is cooperative (delay() throws CancellationException, which
                // unwinds the coroutine like any other exception and still runs `finally`).
                log("== ticker finally: cleanup ran (cooperative cancellation via delay()) ==")
            }
        }
    }

    fun cancelRunningJob() {
        log("== cancelRunningJob: requesting cancellation ==")
        tickerJob?.cancel()
    }

    // ---- 3. coroutineScope vs supervisorScope ---------------------------------------------

    /**
     * Same shape run twice:
     *  - `coroutineScope { launch { throw ... }; launch { delay(500); log(...) } }` — a plain
     *    child failure cancels ALL siblings, so sibling A's line must NOT appear.
     *  - `supervisorScope { ... }` with the same two children — a `SupervisorJob` isolates
     *    child failures, so sibling A's line MUST appear.
     */
    fun demonstrateScopeFailure() = viewModelScope.launch {
        log("== coroutineScope: a child failure cancels ALL siblings ==")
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

        log("== supervisorScope: a child failure is ISOLATED, siblings keep running ==")
        supervisorScope {
            launch(supervisorExceptionHandler) { throw RuntimeException("boom") }
            launch {
                delay(500)
                log("[supervisorScope] sibling A: did I run?")
            }
        }

        log("== demonstrateScopeFailure finished -- compare the two sections above ==")
    }

    // ---- 4. dispatchers ---------------------------------------------------------------------

    /**
     * Logs the thread name under three dispatchers so the contrast is visible in the log:
     * `Main` (the ViewModel's default), `IO` (blocking calls, large thread pool) and `Default`
     * (CPU-bound work, pool sized to CPU cores). IO and Default share an underlying worker
     * pool in kotlinx.coroutines, so their thread *names* can look similar -- what matters is
     * that neither one is the main thread.
     */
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
}
