# 9 · Background Tasks — Decision Guide

> **Goal:** given "I need to run some work outside the immediate UI-interaction path," pick the
> right tool the first time instead of discovering the wrong one three demos too late. This is a
> **reference/comparison doc, not a demo** — there's no new screen or code here. It ties together
> [06-coroutines-fundamentals.md](06-coroutines-fundamentals.md),
> [07-workmanager.md](07-workmanager.md), [08-alarmmanager.md](08-alarmmanager.md), and touches on
> Foreground Services, which this app doesn't demo at all.

---

## The four tools

### A plain coroutine scope (`viewModelScope`, `lifecycleScope`)

The default choice for "do some async work while the user is looking at this screen." A
`CoroutineScope` is tied to the lifecycle of the component that owns it: `viewModelScope` is
cancelled when the `ViewModel` is cleared, `lifecycleScope` when the `Lifecycle` it's attached to
is destroyed. Zero setup — no manifest entry, no scheduler, no permission.

The tradeoff is exactly its simplicity: the work **dies with the owning component**, and with the
whole process if the user swipes the app away or the OS kills it for memory. It has no idea about
network/charging/storage constraints and does nothing to survive a reboot. It is the *wrong* choice
for anything that must complete even if the user backgrounds or closes the app — that's what the
other three tools exist for. See
[06-coroutines-fundamentals.md](06-coroutines-fundamentals.md) for builders, structured
concurrency, and cancellation mechanics.

### WorkManager

The right choice for **deferrable, guaranteed** work: it doesn't matter exactly when it runs, only
that it *eventually* runs, even if that means after a reboot or a long delay. WorkManager persists
the work request to its own database, survives process death and device reboot (once the app has
run again, or immediately if `RECEIVE_BOOT_COMPLETED` + a boot receiver are involved), and lets you
attach constraints (`NetworkType`, `requiresCharging`, `requiresStorageNotLow`, ...) so the system
runs your work at a battery-friendly moment. The system — not you — decides the precise instant,
and periodic work has a **15-minute floor** (you cannot ask for anything more frequent).

Wrong choice when you need a *precise* time ("fire at exactly 09:00:00") or need work to start
*immediately* and stay in the foreground with a visible notification. See
[07-workmanager.md](07-workmanager.md).

### AlarmManager

The **only** reliable way to wake the device at or near an exact wall-clock moment, including
waking it out of Doze for `setExactAndAllowWhileIdle` / `setAlarmClock`. It is deliberately
low-level: AlarmManager's job ends at delivering a broadcast at (approximately) the right time —
**you** still have to do the actual work, typically from a `BroadcastReceiver.onReceive()` by
kicking off a short coroutine, starting a short-lived service, or enqueuing WorkManager work from
there (a `BroadcastReceiver` itself only gets a few seconds before the OS may kill it).

Exact alarms (`setExact`, `setExactAndAllowWhileIdle`, `setAlarmClock`) require the
`SCHEDULE_EXACT_ALARM` special permission on API 31+, which the user grants in system settings, not
via a runtime prompt — and Play policy actively scrutinizes exact-alarm overuse, so reach for this
only when the time genuinely must be exact (an alarm clock, a calendar reminder), not as a generic
scheduler. See [08-alarmmanager.md](08-alarmmanager.md).

### Foreground Service

*(No demo in this app — covered here for completeness.)* The right tool when work is **user-visible,
immediate, and possibly long-running**: active music playback, turn-by-turn navigation, a file
upload/download the user is watching progress on. A foreground service must show a persistent
notification for as long as it runs, and in exchange it gets a much stronger process-priority
guarantee than a plain background component — the system is far less likely to kill it. Since
Android 14 (API 34), you must declare a **foreground service type** (`mediaPlayback`, `location`,
`dataSync`, ...) and modern platform versions increasingly restrict which types are allowed and how
long a "short" foreground service may run without one. It is the wrong choice for anything that
should run silently with no user-facing indicator — a persistent notification is not optional here.

---

## Comparison table

| | Survives process death? | Survives reboot? | Precise timing? | Needs special permission? | Typical use case |
|---|---|---|---|---|---|
| **Coroutine scope** (`viewModelScope`/`lifecycleScope`) | No | No | No — runs immediately, best-effort | No | Fetch-and-show data while a screen is open |
| **WorkManager** | Yes | Yes (once persisted; app must have run at least once) | No — deferrable, system-chosen timing, 15-min floor on periodic work | No (constraints like network are not "permissions") | Upload logs when back on Wi-Fi; sync data nightly |
| **AlarmManager** | Yes (alarm survives; your code must re-register after reboot) | Only if you re-register via a boot receiver | Yes — the whole point | Yes — `SCHEDULE_EXACT_ALARM` on API 31+ for exact alarms | Alarm clock, calendar reminder, "remind me at 3pm" |
| **Foreground Service** | No (dies with the process, but the process is protected while it runs) | No | No | Yes — foreground service type declaration (API 34+), notification permission | Music playback, navigation, visible upload/download |

---

## Decision tree

```
Do you need the work to happen at an exact wall-clock time (or near it, even through Doze)?
 └─ YES → AlarmManager
 └─ NO
     └─ Must it survive the app being closed / the process dying / a reboot,
        and does it just need to eventually run (no exact time)?
         └─ YES → WorkManager
         └─ NO
             └─ Is it tied to a screen or ViewModel the user is actively looking at right now?
                 └─ YES → Coroutine scope (viewModelScope / lifecycleScope)
                 └─ NO → Is it user-visible, immediate, and possibly long-running,
                          needing a persistent notification?
                          └─ YES → Foreground Service
                          └─ NO  → Re-examine — you probably want WorkManager after all
```

---

## Doze mode & App Standby Buckets — the thing that touches all four

Once a device is idle and stationary long enough, Android enters **Doze**, which defers network
access, wakelocks, and most background work in waves. **App Standby Buckets** further throttle how
often an app's background jobs and alarms run based on how recently/often the user has interacted
with it (an "active" app is barely throttled; a "rare" bucket app can be delayed for hours).

- **Coroutine scopes** aren't directly Doze-aware — they simply don't run at all once their owning
  component/process is gone, Doze or not.
- **WorkManager** work is explicitly deferred by Doze/App Standby; this is by design — it's what
  "deferrable, battery-friendly" means, and is the main reason WorkManager exists instead of
  everyone reaching for exact alarms.
- **AlarmManager** is the one API with an explicit *escape hatch* — `setExactAndAllowWhileIdle` /
  `setAlarmClock` — built specifically to still fire (rate-limited) during Doze, which is exactly
  why it's policy-scrutinized: it's a deliberate exception to a battery-saving system.
- **Foreground Services** are the least affected while actively running (the visible notification
  is effectively a signal to the system "the user knows this is active"), but starting a *new*
  foreground service from the background is itself restricted on modern API levels.

Further reading:
- https://developer.android.com/develop/background-work/background-tasks
- https://developer.android.com/topic/performance/power/power-details

## See also

- [05-aidl-ipc-binder.md](05-aidl-ipc-binder.md) — AIDL/Binder cross-process IPC demo
- [06-coroutines-fundamentals.md](06-coroutines-fundamentals.md) — coroutine builders, structured
  concurrency, dispatchers, cancellation
- [07-workmanager.md](07-workmanager.md) — WorkManager: deferrable, guaranteed, survives process
  death, 15-minute periodic floor
- [08-alarmmanager.md](08-alarmmanager.md) — AlarmManager: precise wall-clock time, exact vs
  inexact, API 31+ special permission
