# 2 · FCM & Notifications

> **Goal:** understand how a server (or the Firebase console) can push a message to this specific
> device, and how the app turns that message — or a purely local trigger — into a notification the
> user sees.

Files involved:
- `learn/fcm/CurrencyFirebaseMessagingService.kt` — receives tokens & messages
- `learn/fcm/NotificationHelper.kt` — channels + building/posting notifications
- `learn/fcm/FcmDemoScreen.kt` — UI: request permission, get token, post a local test
- `AndroidManifest.xml` — service registration, permissions, default channel
- `app/google-services.json` — Firebase config (**placeholder** in this repo)

---

## The mental model

There are **two independent halves** — you can learn them separately:

1. **Notifications** (100% local, no server): create a *channel*, build a `Notification`, post it
   with `NotificationManagerCompat`. On Android 13+ you must first hold the
   `POST_NOTIFICATIONS` runtime permission.
2. **FCM** (the transport): Firebase gives each app install a **registration token**. Your backend
   sends a message to that token via Firebase; Firebase delivers it to the device, waking your
   `FirebaseMessagingService`. You then usually *show a notification* — i.e. half #1.

The demo lets you exercise half #1 immediately (the **"Post a LOCAL test notification"** button)
even without a real Firebase project.

---

## Message types (this trips everyone up)

| | **Notification** message | **Data** message |
|---|---|---|
| JSON key | `"notification": { ... }` | `"data": { ... }` |
| App in **foreground** | `onMessageReceived()` is called | `onMessageReceived()` is called |
| App in **background/killed** | **System** draws it automatically; `onMessageReceived` NOT called | `onMessageReceived()` still called (if app alive) — **you** draw it |
| Control over UI | Limited | Full |

Takeaway: if you need guaranteed custom handling, send **data** messages. Our
`onMessageReceived()` reads from *both* payloads so either works:

```kotlin
val title = message.notification?.title ?: message.data["title"] ?: "Currency update"
val body  = message.notification?.body  ?: message.data["body"]  ?: "You have a new rate alert."
```

---

## Step-by-step: how it's wired

### Step 1 — Notification channel (required on Android 8.0+)

`NotificationHelper.createChannels()` is called once from `MainActivity.onCreate()`. A channel is a
user-visible category ("Currency Alerts") they can independently mute. Posting to a non-existent
channel on 8.0+ silently fails.

```kotlin
val channel = NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_HIGH)
context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
```

### Step 2 — Runtime permission (required on Android 13+)

`POST_NOTIFICATIONS` is declared in the manifest **and** must be granted at runtime. In
`FcmDemoScreen.kt`:

```kotlin
val permissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission()
) { granted -> hasPermission = granted }
// ...
permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
```

`NotificationHelper.hasPermission()` returns `true` automatically below API 33, so you don't branch
everywhere.

### Step 3 — Build & post a notification

```kotlin
val n = NotificationCompat.Builder(context, CHANNEL_ID)
    .setSmallIcon(R.drawable.ic_home)
    .setContentTitle(title)
    .setContentText(body)
    .setAutoCancel(true)
    .build()
NotificationManagerCompat.from(context).notify(id, n)
```

### Step 4 — The FirebaseMessagingService

Registered in the manifest:

```xml
<service android:name=".learn.fcm.CurrencyFirebaseMessagingService" android:exported="false">
    <intent-filter><action android:name="com.google.firebase.MESSAGING_EVENT" /></intent-filter>
</service>
```

Two callbacks:
- `onNewToken(token)` — the device token, called on first run and whenever it rotates. **Send it to
  your server here.** Never hard-code or permanently cache it.
- `onMessageReceived(message)` — an incoming push; we forward it to `NotificationHelper`.

---

## End-to-end flow of a real push

```
Your backend  ──POST──►  Firebase (FCM)  ──push──►  Device
   (targets a token)                                   │
                                                        ▼
                              CurrencyFirebaseMessagingService.onMessageReceived()
                                                        │
                                                        ▼
                              NotificationHelper.showNotification()
                                                        │
                                                        ▼
                                          🔔 user sees the notification
```

---

## Try it — the local path (works right now, no Firebase)

1. Open the app → **FCM & Notifications**.
2. Tap **"1 · Request notification permission"** (Android 13+), allow it.
3. Tap **"2 · Post a LOCAL test notification"** → a notification appears.

This exercises channels, permission, and `NotificationCompat` without any server.

---

## Try it — the real FCM path (needs your Firebase project)

### Step 1 — Create the Firebase project
1. Go to https://console.firebase.google.com → **Add project**.
2. **Add app → Android**, package name **`dev.example.currencyconverter`**.
3. Download the generated **`google-services.json`** and **replace** the placeholder at
   `app/google-services.json`.
4. Rebuild. The `com.google.gms.google-services` Gradle plugin (already applied) reads it at build
   time.

### Step 2 — Get this device's token
In the app, tap **"3 · Get FCM registration token"**. With a real config it prints a long token;
with the placeholder it fails on purpose (expected). Copy the token.

### Step 3 — Send a test message
Easiest: Firebase console → **Cloud Messaging → Send test message**, paste the token.

Or via the HTTP v1 API (server key from a service account):

```bash
curl -X POST https://fcm.googleapis.com/v1/projects/<PROJECT_ID>/messages:send \
  -H "Authorization: Bearer <OAUTH_ACCESS_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "message": {
      "token": "<DEVICE_TOKEN>",
      "data": { "title": "USD → EUR", "body": "Rate moved 1.2%" }
    }
  }'
```

Using `data` (not `notification`) guarantees `onMessageReceived()` runs your code.

---

## Why the placeholder google-services.json?

I can't create a Firebase project for you, but the build fails if the file is missing or malformed.
The placeholder is **structurally valid** with the correct package name, so:
- ✅ the project compiles and installs,
- ✅ notifications (the local half) work,
- ❌ real token fetch / push delivery won't work until you swap in a real file (expected).

---

## Common pitfalls

- **No notification on Android 13+** → permission not granted. Check `hasPermission()`.
- **Nothing on Android 8+** → channel not created, or `CHANNEL_ID` mismatch between builder and
  channel. They must be identical (`"currency_alerts"`).
- **`onMessageReceived` never fires when app is backgrounded** → you sent a *notification* message;
  the system tray handled it. Switch to a *data* message.
- **Token is null / task fails** → still on the placeholder `google-services.json`.

## Further reading
- FCM overview: https://firebase.google.com/docs/cloud-messaging
- Notifications & channels: https://developer.android.com/develop/ui/views/notifications
- Notification runtime permission: https://developer.android.com/develop/ui/views/notifications/notification-permission
