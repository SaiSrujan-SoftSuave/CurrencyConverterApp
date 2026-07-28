# 8 · AlarmManager

> **Goal:** understand the one Android tool that reliably wakes the device and runs code at (or
> near) a precise wall-clock time — even from Doze — and the special permission Android 12+
> requires before you can schedule an *exact* alarm.

Files involved:
- `learn/alarmmanager/AlarmReceiver.kt` — the `BroadcastReceiver` the alarm actually fires into
- `learn/alarmmanager/AlarmManagerDemoScreen.kt` — UI: permissions, schedule/cancel exact & inexact alarms
- `learn/fcm/NotificationHelper.kt` — reused to post the "alarm fired" notification
- `AndroidManifest.xml` — `SCHEDULE_EXACT_ALARM` permission + receiver registration

---

## The mental model

Three different Android tools claim to "do something later," and they solve different problems:

| Tool | Guarantees precise timing? | Survives process death? | Deferrable by the OS? |
|---|---|---|---|
| A coroutine / `Handler.postDelayed` | Yes, while alive | **No** — dies with the process | No, but doesn't survive anyway |
| `WorkManager` | No — by design | Yes | **Yes** — batched for battery, can slip by minutes/hours |
| `AlarmManager` | **Yes** (exact variants) | Yes — wakes the process via `BroadcastReceiver` | Only if you use the inexact APIs |

`AlarmManager` is the only one of the three that can promise "run this at 14:32:00, plus or minus
a few milliseconds, even if the device is asleep and my app isn't running." That precision is
exactly why Android gates it behind extra ceremony starting in Android 12 — it's a battery-life and
Doze-bypass superpower, so the platform makes sure the user opted in.

---

## Exact vs inexact alarms

- **Inexact** (`set`, `setAndAllowWhileIdle`) — "run this *around* this time." The OS is free to
  batch it with other apps' alarms and nearby system wake-ups to save battery, and can delay it by
  seconds to minutes, especially in Doze. **No special permission needed at any API level.**
- **Exact** (`setExact`, `setExactAndAllowWhileIdle`) — "run this as close to this instant as
  possible." From API 31 (Android 12) onward this requires the app to hold the
  `SCHEDULE_EXACT_ALARM` special permission (see below). Below API 31, declaring the permission in
  the manifest was enough.

This demo schedules one of each so you can compare: **"Schedule EXACT alarm in 10s"** uses
`setExactAndAllowWhileIdle`; **"Schedule INEXACT alarm in 10s"** uses `setAndAllowWhileIdle`.

---

## `RTC` vs `RTC_WAKEUP`

Both use wall-clock time (`System.currentTimeMillis()`-based), as opposed to `ELAPSED_REALTIME`
which counts since boot. The difference:

- `RTC` — fires at that wall-clock time *if the device happens to be awake*; otherwise it waits
  until the next time something else wakes the CPU.
- `RTC_WAKEUP` — **wakes the CPU** from sleep to fire on time. This demo always uses
  `RTC_WAKEUP`, since the whole point is "prove the notification arrives even if I backgrounded
  the app."

---

## The API 31+ `SCHEDULE_EXACT_ALARM` special permission

This is the headline difference from every other permission you've seen in this app. Compare it
directly to the `POST_NOTIFICATIONS` runtime permission from the FCM topic (`docs/02-fcm-notifications.md`):

| | `POST_NOTIFICATIONS` (normal runtime permission) | `SCHEDULE_EXACT_ALARM` (special permission) |
|---|---|---|
| Declared in manifest? | Yes | Yes |
| Granted via | A system **dialog** your app triggers with `ActivityResultContracts.RequestPermission()` | A **Settings screen** ("Alarms & reminders") the user must navigate to manually |
| Can your app show the OS grant dialog? | Yes — `permissionLauncher.launch(...)` | **No such dialog exists.** All you can do is *deep-link* the user to Settings via `Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)` |
| Result delivered to a callback? | Yes — the lambda passed to `rememberLauncherForActivityResult` | **No.** You get no callback at all — you must re-check `canScheduleExactAlarms()` yourself (e.g. when the screen resumes) |
| Granted by default on install (on some OS/OEM configurations)? | Never | On API 31–32, often pre-granted for apps targeting those APIs; API 33+ tightened this further |

In code, requesting it is just opening Settings and hoping the user flips the switch:

```kotlin
if (!alarmManager.canScheduleExactAlarms()) {
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
    startActivity(intent)
}
```

Then, because there's no result callback, `AlarmManagerDemoScreen` re-checks
`canScheduleExactAlarms()` in a `DisposableEffect` + `LifecycleEventObserver` listening for
`ON_RESUME` — i.e. "when the user comes back from Settings, look again." This is the general
pattern for *every* special permission (exact alarms, "Display over other apps," notification
listener access, etc.): manifest declaration + a Settings deep link + manual re-check, no dialog,
no callback.

`canScheduleExactAlarms()` itself doesn't exist before API 31, so the demo (and this doc) treats
the restriction as simply not applying below API 31 — `canScheduleExactAlarms()` is only called
when `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S`.

---

## Why a `BroadcastReceiver`, not a lambda

`AlarmManager.set*` takes a `PendingIntent`, never a callback or coroutine. That's not an
arbitrary API choice: **the process that scheduled the alarm might not exist anymore** by the time
it fires — the user could have swiped the app away, or the system could have killed it under
memory pressure. A `PendingIntent` wrapping an explicit `Intent(context, AlarmReceiver::class.java)`
lets the *system* — not your process — hold onto "what to do," and the system will start (or
briefly wake) your `AlarmReceiver` component on demand, creating a fresh minimal process just to
run `onReceive()` if needed. That's why `AlarmReceiver.onReceive()` re-runs
`NotificationHelper.createChannels()` before posting: it cannot assume any of `MainActivity`'s
one-time startup work already happened in this process instance.

---

## `PendingIntent` flags on API 31+

Since API 31, every `PendingIntent` **must** specify either `FLAG_IMMUTABLE` or `FLAG_MUTABLE` —
omitting both is no longer allowed and the app will crash. This demo always uses:

```kotlin
PendingIntent.getBroadcast(
    context,
    requestCode,
    intent,
    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)
```

`FLAG_IMMUTABLE` is correct here because the receiving component (the system, refiring our exact
`Intent`) never needs to fill in extra `Intent` fields itself — we're not handing this
`PendingIntent` to another app to mutate (e.g. for a notification action that the system needs to
customize). Use `FLAG_MUTABLE` only when something outside your app legitimately needs to modify
the wrapped `Intent` before delivering it.

`FLAG_UPDATE_CURRENT` keeps the request-code-keyed `PendingIntent` "canonical": scheduling with the
same request code + matching `Intent` again reuses/updates the existing one rather than creating a
duplicate, which is also what lets `alarmManager.cancel(pendingIntent)` find and remove it later
without needing to keep the original object reference around.

---

## Try it

1. Open the app → **AlarmManager**.
2. Tap **"Request notification permission"** (Android 13+) and allow it.
3. If **"Can schedule EXACT alarms"** shows `false`, tap **"Grant exact-alarm permission"** →
   toggle on **Alarms & reminders** for this app in Settings → press Back. The status line updates
   automatically (`ON_RESUME`).
4. Tap **"Schedule EXACT alarm in 10s"**, then immediately press **Home** to background the app.
   Within ~10 seconds, a "Alarm fired" notification should appear — proving delivery didn't depend
   on the app staying in the foreground (or even alive).
5. While an alarm is pending, run:

   ```bash
   adb shell dumpsys alarm | grep -A 3 currencyconverter
   ```

   to see it registered in the system's own alarm list (this is the ground truth for "is my alarm
   actually scheduled," independent of your app's UI state).
6. Try **"Schedule INEXACT alarm in 10s"** the same way and compare — on a device sitting in Doze
   it may arrive noticeably later than 10s, or batched alongside other apps' alarms.

---

## Common pitfalls

- **Forgetting `FLAG_IMMUTABLE`/`FLAG_MUTABLE`** — on API 31+, a `PendingIntent` built without
  specifying one of these flags throws at creation time. Always pick one explicitly; default to
  `FLAG_IMMUTABLE` unless you have a specific reason not to.
- **Assuming the manifest `<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />`
  is sufficient** — declaring it is necessary but not sufficient on API 31+; the user must also
  grant it via the `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` Settings screen. `canScheduleExactAlarms()`
  is the only reliable way to know whether you actually have it right now.
- **Scheduling lots of small exact alarms** — each one is a battery cost (it can wake the CPU from
  Doze) and, since exact-alarm scheduling is a scrutinized permission, Play Store review may ask
  you to justify `SCHEDULE_EXACT_ALARM` usage. Prefer inexact alarms or `WorkManager` unless the
  precision genuinely matters (e.g. an alarm clock ringing, a calendar reminder at the exact
  minute).
- **`USE_EXACT_ALARM`** — a manifest-only alternative permission (no Settings grant needed) that
  exists specifically for a narrow set of app categories that are fundamentally about precise
  timing (alarm clocks, calendar/reminder apps). It is **not appropriate for a general app like
  this currency converter** — using it outside its intended category risks Play Store rejection.
- **Losing track of `PendingIntent` request codes** — `cancel()` only works if you reconstruct (or
  keep) a `PendingIntent` with a matching request code and equivalent wrapped `Intent`. This demo
  keeps the request codes as constants (`EXACT_REQUEST_CODE` / `INEXACT_REQUEST_CODE`) and rebuilds
  the `PendingIntent` on demand rather than trying to keep long-lived references across
  recompositions.

## Further reading
- Schedule alarms: https://developer.android.com/develop/background-work/services/alarms/schedule
- Exact alarm permission check: https://developer.android.com/develop/background-work/services/alarms/schedule#exact-permission-check
- Android 12 behavior change — exact alarm permission: https://developer.android.com/about/versions/12/behavior-changes-12#exact-alarm-permission
