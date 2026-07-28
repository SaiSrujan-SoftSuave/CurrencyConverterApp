# 3 · LiveData & Flows

> **Goal:** understand the three observable primitives Android apps use to push data to the UI —
> `LiveData`, `StateFlow`, and `SharedFlow` — when to use each, and how to observe them **safely**
> (without leaking or wasting work while the app is backgrounded).

Files involved:
- `learn/flows/LiveDataFlowViewModel.kt` — exposes the *same* counter three ways
- `learn/flows/LiveDataFlowScreen.kt` — observes all three, each with its correct API

---

## The one-paragraph summary

**`LiveData`** is the original lifecycle-aware value holder — great with the View system, a bit
legacy in Compose. **`StateFlow`** is the modern replacement: a Kotlin `Flow` that always holds
exactly one current value — perfect for **UI state**. **`SharedFlow`** is a hot stream with **no
stored value** — perfect for **one-shot events** (navigate, show a snackbar/toast) that must fire
*once* and not replay after rotation.

| | `LiveData` | `StateFlow` | `SharedFlow` |
|---|---|---|---|
| Holds a current value? | ✅ (last) | ✅ (last, needs initial) | ❌ (by default) |
| Needs an initial value? | no | **yes** | no |
| Lifecycle-aware by itself? | ✅ `observe(owner)` | ❌ needs `repeatOnLifecycle` | ❌ needs `repeatOnLifecycle` |
| Emits duplicates? | yes | **no** (conflates equal values) | yes |
| Best for | View/XML state | Compose/coroutine **state** | **events** |
| Threading | main thread only for `setValue` | any thread | any thread |

---

## The demo ViewModel

`LiveDataFlowViewModel` exposes one logical counter three different ways so you can watch them
behave. The private/public split (`_x` mutable, `x` read-only) is the standard encapsulation
pattern — the UI can observe but not mutate.

```kotlin
// 1. LiveData
private val _liveCounter = MutableLiveData(0)
val liveCounter: LiveData<Int> = _liveCounter

// 2. StateFlow — must supply an initial value (0)
private val _stateCounter = MutableStateFlow(0)
val stateCounter: StateFlow<Int> = _stateCounter.asStateFlow()

// 3. SharedFlow — replay = 0 → late subscribers don't see past events
private val _events = MutableSharedFlow<String>(replay = 0)
val events: SharedFlow<String> = _events.asSharedFlow()
```

Updating them:

```kotlin
_stateCounter.value = next          // StateFlow: plain assignment
_liveCounter.value = next           // LiveData: setValue (main thread)
viewModelScope.launch { _events.emit("Milestone reached: $next 🎉") }  // SharedFlow: emit suspends
```

Notice the difference in mechanics: assigning a `StateFlow.value` is synchronous; `SharedFlow.emit`
is a **suspend** function, so it runs inside `viewModelScope.launch`.

---

## Observing each one *correctly* in Compose

This is the part that matters most. All three are observed in `LiveDataFlowScreen`, each with the
API designed for it:

```kotlin
// 1. LiveData -> Compose State (needs the runtime-livedata artifact)
val liveValue by viewModel.liveCounter.observeAsState(0)

// 2. StateFlow -> Compose State, collection PAUSES when app is backgrounded
val stateValue by viewModel.stateCounter.collectAsStateWithLifecycle()

// 3. SharedFlow -> events, consumed once in a LaunchedEffect
LaunchedEffect(Unit) {
    viewModel.events.collect { event -> snackbarHostState.showSnackbar(event) }
}
```

### Why `collectAsStateWithLifecycle()` and not `collectAsState()`?

`collectAsState()` keeps collecting even when the app is in the background — wasted work, and for a
cold upstream it can keep resources alive. `collectAsStateWithLifecycle()` stops collecting below
the `STARTED` state and resumes when you return. **Prefer it for any `Flow`/`StateFlow` in Compose.**

### Why is `SharedFlow` handled as an *event*, not state?

Because state gets **re-read on every recomposition and after rotation**. If a "navigate now" signal
were state, it would re-fire after a config change. `SharedFlow` + `LaunchedEffect { collect }`
delivers it exactly once. That's why the demo shows milestone events in a **snackbar** rather than a
number on screen — there's deliberately no stored value to display.

---

## The View-system equivalents (for reference)

In a Fragment/Activity you'd observe the same primitives like this:

```kotlin
// LiveData — inherently lifecycle-aware
viewModel.liveCounter.observe(viewLifecycleOwner) { value -> textView.text = "$value" }

// StateFlow / SharedFlow — wrap in repeatOnLifecycle (see the Paging demo's Activity for a real use)
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.stateCounter.collect { value -> textView.text = "$value" }
    }
}
```

`LiveData` needs no ceremony — that's its main remaining advantage in View-based code.

---

## Try it

1. Open the app → **LiveData & Flows**.
2. Tap **Increment** repeatedly. Both the **LiveData** and **StateFlow** cards update in lockstep
   (they mirror the same counter).
3. Every **5th** tick, a **snackbar** pops up — that's the `SharedFlow` one-shot event. Note there's
   no number for it, because it stores nothing.
4. Rotate the device: the counters survive (they live in the `ViewModel`), and the snackbar event
   does **not** replay — exactly the event semantics you want.

---

## Choosing in real code — a quick decision guide

- Need the UI to render a **value** that can change? → `StateFlow` (new code) or `LiveData` (View/legacy).
- Need to tell the UI to **do something once** (navigate, toast, snackbar)? → `SharedFlow` (or a
  `Channel`).
- Bridging older `LiveData` into a coroutine world? `liveData.asFlow()` / `flow.asLiveData()` exist.

---

## Common pitfalls

- **`MutableStateFlow` conflates equal values** — emitting the same value twice notifies collectors
  only once. If you truly need every emission (e.g. repeated identical events), use `SharedFlow`.
- **Using `collectAsState()` everywhere** — leaks work in the background. Reach for
  `collectAsStateWithLifecycle()`.
- **Modelling events as state** — causes "the snackbar shows again after rotation" bugs. Use a
  `SharedFlow`/`LaunchedEffect`.
- **`observeAsState` won't resolve** — you need the `androidx.compose.runtime:runtime-livedata`
  dependency (added in `app/build.gradle.kts`).
- **`setValue` off the main thread** — `LiveData.value = x` must be on main; use `postValue` from
  background threads. `StateFlow.value` has no such restriction.

## Further reading
- StateFlow & SharedFlow: https://developer.android.com/kotlin/flow/stateflow-and-sharedflow
- Collecting flows safely: https://developer.android.com/topic/architecture/ui-layer#consume-ui-state
- LiveData: https://developer.android.com/topic/libraries/architecture/livedata
