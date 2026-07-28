# 4 · Paging + RecyclerView (and Compose)

> **Goal:** load a long list **incrementally** (a page at a time) instead of all at once, and render
> it two ways from the **same** data source: a classic **RecyclerView + `PagingDataAdapter`**, and a
> **Compose `LazyColumn`**.

Files involved (shared core, then two UIs):
- `learn/paging/CurrencyItem.kt` — the row model + `CurrencyCatalog` (data)
- `learn/paging/CurrencyPagingSource.kt` — where pages come from
- `learn/paging/PagingViewModel.kt` — the `Pager` → `Flow<PagingData>` (**shared by both UIs**)
- `learn/paging/PagingComposeScreen.kt` — Compose UI
- `learn/paging/view/CurrencyPagingAdapter.kt` + `CurrencyPagingActivity.kt` — View/XML UI

---

## The mental model

**Paging 3** has three layers:

```
PagingSource   →   Pager / PagingData   →   UI presenter
(where pages     (config: page size,       (PagingDataAdapter  OR
 come from)       caching, the Flow)        LazyPagingItems)
```

You implement the **`PagingSource`** (one `load()` function). The library handles *when* to call it
as the user scrolls, caching, retries, and diffing. The UI just presents whatever `PagingData` it's
given.

The headline of this demo: **one `PagingViewModel` feeds both UIs**. Only the last layer differs.

---

## Step-by-step: the shared core

### Step 1 — The data & row model (`CurrencyItem.kt`)

`CurrencyCatalog` turns the app's ~340-entry currency map into a **stable, sorted** list once:

```kotlin
object CurrencyCatalog {
    val all: List<CurrencyItem> by lazy {
        NetworkModule.mapOfCurrency
            .filterValues { it.isNotBlank() }
            .map { (code, name) -> CurrencyItem(code, name) }
            .sortedBy { it.code }
    }
}
```

> **Why sort/stabilize?** Paging diffs items by identity. If index → item weren't deterministic,
> DiffUtil would glitch. A real API gives you a stable order for free (by id, by cursor).

### Step 2 — The `PagingSource` (`CurrencyPagingSource.kt`)

The heart of it. `load()` returns one page:

```kotlin
override suspend fun load(params: LoadParams<Int>): LoadResult<Int, CurrencyItem> {
    val page = params.key ?: 0            // first load: key is null → page 0
    val pageSize = params.loadSize
    delay(400)                            // simulate network latency (so spinners are visible)

    val start = page * pageSize
    val end = minOf(start + pageSize, CurrencyCatalog.all.size)
    val items = if (start >= size) emptyList() else CurrencyCatalog.all.subList(start, end)

    return LoadResult.Page(
        data = items,
        prevKey = if (page == 0) null else page - 1,
        nextKey = if (end >= size) null else page + 1   // null nextKey = end of list
    )
}
```

- **`params.key`** is the page you're being asked to load (`null` = the first/refresh load).
- **`nextKey = null`** is how you signal "no more pages" — that's what stops the endless scroll.
- Returning **`LoadResult.Error(e)`** surfaces as an error state in the UI (no crash).
- `getRefreshKey()` decides where to reload after invalidation (swipe-to-refresh) so the user stays
  roughly in place.

> Swapping this for a REST API is a one-line change in spirit: replace the `subList` with a
> `apiService.getPage(page)` call. The rest of the stack is identical.

### Step 3 — The `Pager` (`PagingViewModel.kt`)

```kotlin
val currencies: Flow<PagingData<CurrencyItem>> = Pager(
    config = PagingConfig(
        pageSize = 20,          // items per load()
        prefetchDistance = 5,   // begin loading next page 5 items before the end
        enablePlaceholders = false
    ),
    pagingSourceFactory = { CurrencyPagingSource() }
).flow.cachedIn(viewModelScope)
```

- **`cachedIn(viewModelScope)`** keeps loaded pages across rotation **and** makes the flow shareable
  by multiple collectors — that's what lets the same flow drive both UIs.
- **`enablePlaceholders = false`** → not-yet-loaded items are simply absent (no null rows). With
  placeholders on, the list reports its full count up front and hands you `null` for unloaded rows.

---

## UI A — Compose (`PagingComposeScreen.kt`)

```kotlin
val items = viewModel.currencies.collectAsLazyPagingItems()

LazyColumn {
    items(count = items.itemCount, key = { i -> items.peek(i)?.code ?: i }) { index ->
        val item = items[index]     // touching an index triggers the next page load
        if (item != null) { ListItem(headlineContent = { Text(item.name) }, ...) }
    }
    if (items.loadState.append is LoadState.Loading) { item { CircularProgressIndicator() } }
}
if (items.loadState.refresh is LoadState.Loading) { /* full-screen spinner */ }
```

`collectAsLazyPagingItems()` gives you:
- `itemCount`, indexed access (`items[i]`) that **auto-triggers** loading as you scroll,
- `peek(i)` — read an item **without** triggering a load (used for stable `key`s),
- `loadState.refresh` / `loadState.append` — first-load vs next-page load/error states.

## UI B — RecyclerView (`CurrencyPagingAdapter.kt` + `CurrencyPagingActivity.kt`)

The adapter extends **`PagingDataAdapter`** (not `RecyclerView.Adapter`) and takes a
`DiffUtil.ItemCallback`:

```kotlin
class CurrencyPagingAdapter :
    PagingDataAdapter<CurrencyItem, CurrencyPagingAdapter.CurrencyViewHolder>(DIFF) {

    override fun onBindViewHolder(holder, position) {
        val item = getItem(position) ?: return   // null only when placeholders are enabled
        holder.binding.nameText.text = item.name
        holder.binding.codeText.text = item.code.uppercase()
    }
    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<CurrencyItem>() {
            override fun areItemsTheSame(o, n) = o.code == n.code   // identity
            override fun areContentsTheSame(o, n) = o == n          // full equality
        }
    }
}
```

The Activity feeds data in and reacts to load state — the collection **must** be lifecycle-scoped:

```kotlin
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.currencies.collect { pagingData -> adapter.submitData(pagingData) }
    }
}
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        adapter.loadStateFlow.collect { states ->
            progressBar.isVisible = states.refresh is LoadState.Loading
        }
    }
}
```

> `repeatOnLifecycle(STARTED)` is the View-world equivalent of `collectAsStateWithLifecycle()` — it
> cancels collection when the Activity is stopped and restarts it on return. (See
> [03-livedata-and-flows.md](03-livedata-and-flows.md) for why this matters.)

---

## Compose vs RecyclerView — the same thing, two dialects

| Concern | Compose | RecyclerView |
|---|---|---|
| Get the data | `collectAsLazyPagingItems()` | `adapter.submitData(pagingData)` |
| Render a row | `items(count) { ListItem(...) }` | `onCreate/BindViewHolder` + ViewBinding |
| Diffing | built into `LazyPagingItems` | `DiffUtil.ItemCallback` you provide |
| First-load spinner | `loadState.refresh is LoadState.Loading` | `adapter.loadStateFlow` → refresh |
| Next-page spinner | `loadState.append is LoadState.Loading` | `adapter.loadStateFlow` → append |
| Lifecycle safety | `collectAsStateWithLifecycle` (internal) | `repeatOnLifecycle(STARTED)` (manual) |
| Trigger next load | accessing `items[index]` | RecyclerView scroll + `prefetchDistance` |

**Everything above the last layer — `PagingSource`, `Pager`, the `ViewModel` — is shared verbatim.**

---

## Try it

1. Open the app → **4a · Paging (Compose)**. Scroll: rows load in batches of 20, a footer spinner
   appears while the next page loads (the 400 ms delay makes it visible).
2. Back out → **4b · Paging (RecyclerView)**. Same data, same paging behaviour, classic View UI.
3. Rotate either screen: thanks to `cachedIn(viewModelScope)`, already-loaded pages are retained.

---

## Common pitfalls

- **List never stops loading** → you forgot to return `nextKey = null` at the end.
- **Janky scrolling / wrong rows** → `areItemsTheSame` compares the wrong field. It must compare a
  **stable identity** (here `code`), not the whole object.
- **`IllegalStateException: cannot collect twice`** → collect the `Pager.flow` from a lifecycle
  scope with `repeatOnLifecycle`, and always `cachedIn(...)` before sharing.
- **Crash on `getItem` returning null** → only happens with `enablePlaceholders = true`; null-check
  in `onBindViewHolder` (the adapter already does).
- **No spinner ever shows** → in a local/instant source, loads finish too fast to see; that's why
  this demo adds a `delay(400)`.

## Further reading
- Paging 3 overview: https://developer.android.com/topic/libraries/architecture/paging/v3-overview
- Paging in Compose: https://developer.android.com/develop/ui/compose/lists#large-datasets
- RemoteMediator (network + DB paging): https://developer.android.com/topic/libraries/architecture/paging/v3-network-db
