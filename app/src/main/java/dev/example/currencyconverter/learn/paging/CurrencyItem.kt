package dev.example.currencyconverter.learn.paging

import dev.example.currencyconverter.data.NetworkModule

/** One row in the paged list. [code] is the ISO/crypto code, [name] the human label. */
data class CurrencyItem(
    val code: String,
    val name: String
)

/**
 * Turns the ~340-entry [NetworkModule.mapOfCurrency] into a stable, ordered list once.
 *
 * Paging needs a deterministic order (same index -> same item) or DiffUtil misbehaves, so we
 * sort by code and cache the result.
 */
object CurrencyCatalog {
    val all: List<CurrencyItem> by lazy {
        NetworkModule.mapOfCurrency
            .filterValues { it.isNotBlank() }              // drop the empty-name entries
            .map { (code, name) -> CurrencyItem(code, name) }
            .sortedBy { it.code }
    }
}
