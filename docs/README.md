# Android Learning Topics — Master Guide

This project is a **hands-on learning playground**. On top of the original CurrencyConverter app,
it now contains nine topics, each teaching one core Android concept — eight with **real, runnable
code** plus a deep-dive document, and one (App Functions) documented as reference material only
(see why in its doc).

Open the app → you land on a **launcher menu** (`LearnHomeScreen`). Every menu item opens one demo.

| # | Topic | Demo screen(s) | Deep-dive doc |
|---|-------|----------------|---------------|
| 1 | **Deeplinking** | `DeepLinkScreen` (Compose) | [01-deeplinking.md](01-deeplinking.md) |
| 2 | **FCM & Notifications** | `FcmDemoScreen` + `CurrencyFirebaseMessagingService` | [02-fcm-notifications.md](02-fcm-notifications.md) |
| 3 | **LiveData & Flows** | `LiveDataFlowScreen` + `LiveDataFlowViewModel` | [03-livedata-and-flows.md](03-livedata-and-flows.md) |
| 4 | **Paging + RecyclerView** | `PagingComposeScreen` **and** `CurrencyPagingActivity` | [04-paging-recyclerview.md](04-paging-recyclerview.md) |
| 5 | **AIDL / IPC (Binder)** | `AidlDemoScreen` + `CurrencyExchangeService` (`:remote` process) | [05-aidl-ipc-binder.md](05-aidl-ipc-binder.md) |
| 6 | **Coroutines fundamentals** | `CoroutinesDemoScreen` + `CoroutinesDemoViewModel` | [06-coroutines-fundamentals.md](06-coroutines-fundamentals.md) |
| 7 | **WorkManager** | `WorkManagerDemoScreen` + `RateRefreshWorker` | [07-workmanager.md](07-workmanager.md) |
| 8 | **AlarmManager** | `AlarmManagerDemoScreen` + `AlarmReceiver` | [08-alarmmanager.md](08-alarmmanager.md) |
| — | **Background tasks: which tool to use** | *(decision guide, no demo)* | [09-background-tasks-decision-guide.md](09-background-tasks-decision-guide.md) |
| 9 | **App Functions** *(reference only)* | `AppFunctionsInfoScreen` | [10-appfunctions.md](10-appfunctions.md) |

---

## How the project is wired together

```
MainActivity
  └── LearnNavHost            (Navigation Compose graph — single source of truth for routes)
        ├── LearnHomeScreen   (the menu)
        ├── DeepLinkScreen    (route "deeplink/{itemId}" + deep links)
        ├── FcmDemoScreen     (route "fcm")
        ├── LiveDataFlowScreen(route "livedata_flows")
        ├── PagingComposeScreen(route "paging_compose")
        ├── AidlDemoScreen    (route "aidl_ipc")
        ├── CoroutinesDemoScreen(route "coroutines")
        ├── WorkManagerDemoScreen(route "workmanager")
        ├── AlarmManagerDemoScreen(route "alarmmanager")
        ├── AppFunctionsInfoScreen(route "appfunctions_info")
        └── MainScreen        (route "currency" — the original app)

CurrencyPagingActivity        (separate Activity, launched via Intent — the View/XML demo)
CurrencyExchangeService       (bound Service, android:process=":remote" — the AIDL demo's "server")
```

Everything is a **single-activity** app (`MainActivity`) except the RecyclerView demo, which is a
second Activity on purpose — it shows the classic View-system approach side by side with Compose.

### Key files by topic

| Topic | Files |
|-------|-------|
| Navigation shell | `learn/LearnDestinations.kt`, `learn/LearnNavHost.kt`, `learn/LearnHomeScreen.kt` |
| Deeplinking | `learn/deeplink/DeepLinkScreen.kt`, `AndroidManifest.xml` (intent-filters), NavHost `deepLinks` |
| FCM | `learn/fcm/CurrencyFirebaseMessagingService.kt`, `learn/fcm/NotificationHelper.kt`, `learn/fcm/FcmDemoScreen.kt`, `app/google-services.json` |
| LiveData & Flows | `learn/flows/LiveDataFlowViewModel.kt`, `learn/flows/LiveDataFlowScreen.kt` |
| Paging | `learn/paging/CurrencyItem.kt`, `CurrencyPagingSource.kt`, `PagingViewModel.kt`, `PagingComposeScreen.kt`, `learn/paging/view/CurrencyPagingAdapter.kt`, `CurrencyPagingActivity.kt` |
| AIDL / IPC (Binder) | `app/src/main/aidl/.../ICurrencyExchangeService.aidl`, `learn/aidl/CurrencyExchangeService.kt`, `learn/aidl/AidlDemoScreen.kt`, `AndroidManifest.xml` (`<service android:process=":remote">`) |
| Coroutines fundamentals | `learn/coroutines/CoroutinesDemoViewModel.kt`, `learn/coroutines/CoroutinesDemoScreen.kt` |
| WorkManager | `learn/workmanager/RateRefreshWorker.kt`, `learn/workmanager/WorkManagerDemoScreen.kt` |
| AlarmManager | `learn/alarmmanager/AlarmReceiver.kt`, `learn/alarmmanager/AlarmManagerDemoScreen.kt`, `AndroidManifest.xml` (`<receiver>` + `SCHEDULE_EXACT_ALARM`) |
| App Functions (reference only) | `learn/appfunctions/AppFunctionsInfoScreen.kt` (no `androidx.appfunctions` code compiles in this app — see its doc) |

---

## Dependencies added for these topics

All declared in `gradle/libs.versions.toml` and used in `app/build.gradle.kts`:

- **Navigation Compose** (`navigation-compose`) — routing + deep links
- **Paging 3** (`paging-runtime` + `paging-compose`) — one `PagingSource`, two UIs
- **RecyclerView + Fragment** — the View-based paging demo
- **Lifecycle** (`viewmodel-compose`, `runtime-compose`, `livedata-ktx`) + `runtime-livedata` — LiveData/Flow observation
- **Firebase BOM + Messaging** (`firebase-bom`, `firebase-messaging`) + the `google-services` Gradle plugin — FCM
- **WorkManager** (`androidx.work:work-runtime`, `2.11.2`) — no `-ktx` artifact needed anymore; `CoroutineWorker` and Kotlin extensions live in the base artifact now
- **kotlinx-coroutines-core** (already present from the start) — Coroutines fundamentals topic needs no new dependency

`viewBinding` is enabled in `app/build.gradle.kts` for the RecyclerView demo. `buildFeatures.aidl = true`
is enabled for the AIDL/IPC demo (AGP 8+ requires explicitly opting in to AIDL compilation).

> Also fixed along the way: the app was **missing the `INTERNET` permission**, so the currency
> API could never have worked at runtime. It's now declared in `AndroidManifest.xml`.

> **App Functions is the one exception**: `androidx.appfunctions` is deliberately **not** wired into
> the build. See [10-appfunctions.md](10-appfunctions.md) for the toolchain incompatibility
> (AGP 9.2.1 "built-in Kotlin" + this project's pinned Kotlin 2.2.10 vs. the KSP version that
> supports it) that this project ran into.

---

## How to build & run

```bash
# Build the debug APK
./gradlew :app:assembleDebug

# Install on a connected device/emulator
./gradlew :app:installDebug
```

Then launch the app and tap through the menu. Each deep-dive doc has a **"Try it"** section with
`adb` commands or console steps.

### A note on Firebase / FCM

`app/google-services.json` is a **placeholder** so the project builds out of the box. Getting a
real FCM token or receiving a push requires your own Firebase project — see
[02-fcm-notifications.md](02-fcm-notifications.md#step-1-create-the-firebase-project). Everything
else (permission flow, channels, **local** notifications) works immediately without Firebase.

---

## Suggested learning order

1. **LiveData & Flows** — the state primitives everything else builds on.
2. **Coroutines fundamentals** — the mechanics (builders, structured concurrency, dispatchers,
   cancellation) underneath everything in step 1 and everything below.
3. **Paging + RecyclerView** — see the same data in both Compose and the View system.
4. **Deeplinking** — how Navigation resolves external URIs to screens.
5. **FCM & Notifications** — ties together services, permissions, and channels.
6. **AIDL / IPC (Binder)** — how two processes call each other, proven with real PIDs.
7. **WorkManager** → **AlarmManager** → **Background tasks decision guide** — three ways to run
   work outside the screen the user is looking at, and how to choose between them.
8. **App Functions** — read as reference material; see why it isn't a working demo here.
