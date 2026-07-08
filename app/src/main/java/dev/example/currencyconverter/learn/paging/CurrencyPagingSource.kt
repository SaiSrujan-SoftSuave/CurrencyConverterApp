package dev.example.currencyconverter.learn.paging

import androidx.paging.PagingSource
import androidx.paging.PagingState
import kotlinx.coroutines.delay

/**
 * A [PagingSource] that serves [CurrencyItem]s from the in-memory [CurrencyCatalog] one page
 * at a time. In a real app this would call a REST endpoint; the shape is identical.
 *
 * Key = page index (Int). Value = CurrencyItem.
 */
class CurrencyPagingSource : PagingSource<Int, CurrencyItem>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, CurrencyItem> {
        // First load has key == null; treat it as page 0.
        val page = params.key ?: 0
        val pageSize = params.loadSize

        return try {
            // Simulate network latency so the loading spinners are actually visible.
            delay(400)

            val all = CurrencyCatalog.all
            val start = page * pageSize
            val end = minOf(start + pageSize, all.size)
            val items = if (start >= all.size) emptyList() else all.subList(start, end)

            LoadResult.Page(
                data = items,
                // No previous page for the first page; Paging handles prepend if provided.
                prevKey = if (page == 0) null else page - 1,
                // No next page once we've handed out the last item.
                nextKey = if (end >= all.size) null else page + 1
            )
        } catch (e: Exception) {
            LoadResult.Error(e)
        }
    }

    /**
     * Called after invalidation (e.g. swipe-to-refresh) to decide which page to reload so the
     * user stays roughly in place. Returning null restarts from the beginning.
     */
    override fun getRefreshKey(state: PagingState<Int, CurrencyItem>): Int? {
        val anchor = state.anchorPosition ?: return null
        val closest = state.closestPageToPosition(anchor) ?: return null
        return closest.prevKey?.plus(1) ?: closest.nextKey?.minus(1)
    }
}
