package dev.example.currencyconverter.learn.paging

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * Exposes a single `Flow<PagingData<CurrencyItem>>`.
 *
 * The SAME ViewModel/flow feeds BOTH UIs:
 *  - Compose collects it with `collectAsLazyPagingItems()`
 *  - The RecyclerView Activity collects it and calls `adapter.submitData()`
 *
 * `cachedIn(viewModelScope)` keeps loaded pages across configuration changes (rotation) and
 * makes the flow shareable by multiple collectors.
 */
class PagingViewModel : ViewModel() {

    val currencies: Flow<PagingData<CurrencyItem>> = Pager(
        config = PagingConfig(
            pageSize = 20,          // items requested per load
            prefetchDistance = 5,   // start loading the next page 5 items before the end
            enablePlaceholders = false
        ),
        pagingSourceFactory = { CurrencyPagingSource() }
    ).flow.cachedIn(viewModelScope)
}
