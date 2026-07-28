package dev.example.currencyconverter.learn.paging.view

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.paging.LoadState
import androidx.recyclerview.widget.LinearLayoutManager
import dev.example.currencyconverter.databinding.ActivityCurrencyPagingBinding
import dev.example.currencyconverter.learn.paging.PagingViewModel
import kotlinx.coroutines.launch

/**
 * View-system half of the Paging demo — a plain Activity + RecyclerView, no Compose.
 *
 * Note it uses the exact same [PagingViewModel] as the Compose screen. The only difference is
 * the presentation layer: `submitData()` + a RecyclerView here vs. `collectAsLazyPagingItems()`
 * + LazyColumn there.
 */
class CurrencyPagingActivity : ComponentActivity() {

    private lateinit var binding: ActivityCurrencyPagingBinding
    private val viewModel: PagingViewModel by viewModels()
    private val adapter = CurrencyPagingAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCurrencyPagingBinding.inflate(layoutInflater)
        setContentView(binding.root)
        title = "Paging · RecyclerView"

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        // 1. Feed PagingData into the adapter. Collection must be lifecycle-scoped and
        //    restarted with the STARTED state so we don't leak while backgrounded.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.currencies.collect { pagingData ->
                    adapter.submitData(pagingData)
                }
            }
        }

        // 2. Drive the initial progress bar from the adapter's load states.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                adapter.loadStateFlow.collect { states ->
                    binding.progressBar.visibility =
                        if (states.refresh is LoadState.Loading) View.VISIBLE else View.GONE
                }
            }
        }
    }
}
