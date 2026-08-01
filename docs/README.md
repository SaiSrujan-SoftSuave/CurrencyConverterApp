# Android Learning Topics — Master Guide

This project is a **hands-on learning playground**. On top of the original CurrencyConverter app,
it now contains four self-contained demos, each teaching one core Android topic with **real,
runnable code** plus a deep-dive document.

Open the app → you land on a **launcher menu** (`LearnHomeScreen`). Every menu item opens one demo.

| # | Topic | Demo screen(s) | Deep-dive doc |
|---|-------|----------------|---------------|
| 1 | **Deeplinking** | `DeepLinkScreen` (Compose) | [01-deeplinking.md](01-deeplinking.md) |
| 2 | **FCM & Notifications** | `FcmDemoScreen` + `CurrencyFirebaseMessagingService` | [02-fcm-notifications.md](02-fcm-notifications.md) |
| 3 | **LiveData & Flows** | `LiveDataFlowScreen` + `LiveDataFlowViewModel` | [03-livedata-and-flows.md](03-livedata-and-flows.md) |
| 4 | **Paging + RecyclerView** | `PagingComposeScreen` **and** `CurrencyPagingActivity` | [04-paging-recyclerview.md](04-paging-recyclerview.md) |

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
        └── MainScreen        (route "currency" — the original app)

CurrencyPagingActivity        (separate Activity, launched via Intent — the View/XML demo)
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

---

## Dependencies added for these topics

All declared in `gradle/libs.versions.toml` and used in `app/build.gradle.kts`:

- **Navigation Compose** (`navigation-compose`) — routing + deep links
- **Paging 3** (`paging-runtime` + `paging-compose`) — one `PagingSource`, two UIs
- **RecyclerView + Fragment** — the View-based paging demo
- **Lifecycle** (`viewmodel-compose`, `runtime-compose`, `livedata-ktx`) + `runtime-livedata` — LiveData/Flow observation
- **Firebase BOM + Messaging** (`firebase-bom`, `firebase-messaging`) + the `google-services` Gradle plugin — FCM

`viewBinding` is enabled in `app/build.gradle.kts` for the RecyclerView demo.

> Also fixed along the way: the app was **missing the `INTERNET` permission**, so the currency
> API could never have worked at runtime. It's now declared in `AndroidManifest.xml`.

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
2. **Paging + RecyclerView** — see the same data in both Compose and the View system.
3. **Deeplinking** — how Navigation resolves external URIs to screens.
4. **FCM & Notifications** — ties together services, permissions, and channels.
