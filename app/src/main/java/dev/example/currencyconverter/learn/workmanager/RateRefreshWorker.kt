package dev.example.currencyconverter.learn.workmanager

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dev.example.currencyconverter.data.NetworkModule
import dev.example.currencyconverter.domain.GetLatestRateUseCase

/**
 * A [CoroutineWorker] that fetches the latest "usd" exchange rates and reports the result back
 * to WorkManager.
 *
 * ### `CoroutineWorker` vs the legacy `Worker`
 * [CoroutineWorker.doWork] is a `suspend fun`, so it's safe to call other suspend functions
 * (like our [GetLatestRateUseCase]) directly. By default it runs on
 * [kotlinx.coroutines.Dispatchers.Default] (configurable via `Configuration.Builder` /
 * `withContext()` inside `doWork()`). The older `Worker` base class, by contrast, exposes a
 * synchronous `doWork()` that always runs on a single WorkManager-managed background thread —
 * calling suspend functions there requires `runBlocking`, which defeats the point of coroutines
 * and can starve WorkManager's thread pool.
 *
 * ### Two `Result` types — do not confuse them!
 * This file touches **two unrelated types both named `Result`**:
 * 1. [kotlin.Result] — returned by [GetLatestRateUseCase.invoke] (our domain layer's
 *    success/failure wrapper).
 * 2. [androidx.work.ListenableWorker.Result] — WorkManager's own success/failure/retry
 *    signal, which `doWork()` must return.
 *
 * Because `RateRefreshWorker` extends `CoroutineWorker` extends `ListenableWorker`, the nested
 * `Result` class is *inherited* and would normally be usable unqualified as just `Result` — but
 * that would collide with `kotlin.Result` (always in scope from the standard library) the moment
 * this file also needs to talk about the domain layer's result. So both are spelled out in full
 * below (`kotlin.Result` / `androidx.work.ListenableWorker.Result`) rather than relying on bare
 * `Result`. An explicit import alias (e.g. `import kotlin.Result as KResult`) is another good way
 * to make the split obvious if you copy this pattern elsewhere.
 */
class RateRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): androidx.work.ListenableWorker.Result {
        val useCase = GetLatestRateUseCase(NetworkModule.provideCurrencyRepository())

        // This is kotlin.Result — our domain layer's success/failure wrapper. It must be
        // qualified here: RateRefreshWorker inherits ListenableWorker's nested `Result` class,
        // which shadows the implicit kotlin.Result import for any *unqualified* `Result` inside
        // this class body (inherited nested types win over the default kotlin.* import).
        val domainResult: kotlin.Result<dev.example.currencyconverter.data.CurrencyResponse> =
            useCase.invoke("usd")

        val response = domainResult.getOrNull()
        return if (domainResult.isSuccess && response != null && response.rates.isNotEmpty()) {
            // This is androidx.work.ListenableWorker.Result — WorkManager's signal, distinct
            // from the kotlin.Result above.
            val outputData = workDataOf(
                "date" to response.date,
                "rate_count" to response.rates.size
            )
            androidx.work.ListenableWorker.Result.success(outputData)
        } else if (runAttemptCount < 3) {
            // Transient failure (e.g. no network) — ask WorkManager to retry with backoff.
            androidx.work.ListenableWorker.Result.retry()
        } else {
            // Given up after 3 attempts.
            androidx.work.ListenableWorker.Result.failure()
        }
    }
}
