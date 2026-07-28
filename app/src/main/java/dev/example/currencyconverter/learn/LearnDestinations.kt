package dev.example.currencyconverter.learn

/**
 * Central list of navigation routes for the "Android Learning" demos.
 *
 * Keeping every route string in one place means the NavHost, the launcher menu, and the
 * deep-link intent-filters can never drift out of sync.
 */
object LearnDestinations {

    /** The launcher menu that lists every topic. This is the start destination. */
    const val HOME = "learn_home"

    /** The original currency-converter screen, kept as a normal destination. */
    const val CURRENCY = "currency"

    /**
     * Deeplinking demo. Takes an {itemId} path argument so we can prove that a link like
     * `currencyapp://learn/deeplink/eur` opens straight onto EUR.
     */
    const val DEEPLINK_ROUTE = "deeplink/{itemId}"
    fun deeplink(itemId: String) = "deeplink/$itemId"

    /** FCM + notifications demo. */
    const val FCM = "fcm"

    /** LiveData vs StateFlow vs SharedFlow demo. */
    const val LIVEDATA_FLOWS = "livedata_flows"

    /** Paging 3 demo rendered with Compose (LazyColumn). */
    const val PAGING_COMPOSE = "paging_compose"

    /** AIDL / IPC (Binder) demo — a same-app remote-process bound Service. */
    const val AIDL_IPC = "aidl_ipc"

    /** Coroutine builders, structured concurrency, dispatchers, cancellation. */
    const val COROUTINES = "coroutines"

    /** WorkManager — deferrable, guaranteed background work. */
    const val WORKMANAGER = "workmanager"

    /** AlarmManager — precise wall-clock alarms, exact vs inexact. */
    const val ALARMMANAGER = "alarmmanager"

    /** App Functions — reference-only (no working demo, see docs/10-appfunctions.md). */
    const val APPFUNCTIONS_INFO = "appfunctions_info"

    // ---- Deep-link URIs (must match the <intent-filter> entries in AndroidManifest.xml) ----

    /** Custom scheme, always available, no domain verification needed. */
    const val SCHEME = "currencyapp"

    /** https App Link host used for the auto-verified deep link. */
    const val WEB_HOST = "currency.example.dev"
}
