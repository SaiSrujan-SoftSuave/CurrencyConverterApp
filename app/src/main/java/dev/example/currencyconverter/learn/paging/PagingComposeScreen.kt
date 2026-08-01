package dev.example.currencyconverter.learn.paging

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Compose half of the Paging demo. Same [PagingViewModel] as the RecyclerView version.
 *
 * `collectAsLazyPagingItems()` turns the `Flow<PagingData<T>>` into a `LazyPagingItems` that:
 *  - exposes `itemCount` and index access for LazyColumn,
 *  - triggers the next page load automatically as you scroll,
 *  - surfaces load states via `loadState.refresh` / `loadState.append`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PagingComposeScreen(
    onBack: () -> Unit,
    viewModel: PagingViewModel = viewModel()
) {
    val items = viewModel.currencies.collectAsLazyPagingItems()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Paging · Compose") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {

            LazyColumn(Modifier.fillMaxSize()) {
                items(
                    count = items.itemCount,
                    key = { index -> items.peek(index)?.code ?: index }
                ) { index ->
                    val item = items[index]  // accessing an index tells Paging to keep loading
                    if (item != null) {
                        ListItem(
                            headlineContent = { Text(item.name) },
                            supportingContent = { Text(item.code.uppercase()) }
                        )
                        HorizontalDivider()
                    }
                }

                // Footer spinner while the NEXT page is loading.
                if (items.loadState.append is LoadState.Loading) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) { CircularProgressIndicator() }
                    }
                }
            }

            // Full-screen spinner for the FIRST load.
            if (items.loadState.refresh is LoadState.Loading) {
                CircularProgressIndicator(Modifier.align(Alignment.Center))
            }

            // Error state for the first load.
            val refresh = items.loadState.refresh
            if (refresh is LoadState.Error) {
                Text(
                    "Error: ${refresh.error.message}",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center).padding(16.dp)
                )
            }
        }
    }
}
