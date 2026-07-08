package dev.example.currencyconverter.learn.paging.view

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import dev.example.currencyconverter.databinding.ItemCurrencyBinding
import dev.example.currencyconverter.learn.paging.CurrencyItem

/**
 * Classic RecyclerView adapter — except it extends [PagingDataAdapter] instead of
 * RecyclerView.Adapter. That base class:
 *  - accepts data via `submitData(pagingData)` (a suspend/coroutine call), not a plain list,
 *  - diffs items on a background thread using the [DiffUtil.ItemCallback] below,
 *  - can hand back `null` for a not-yet-loaded item when placeholders are enabled
 *    (disabled here, so getItem never returns null in practice).
 */
class CurrencyPagingAdapter :
    PagingDataAdapter<CurrencyItem, CurrencyPagingAdapter.CurrencyViewHolder>(DIFF) {

    class CurrencyViewHolder(val binding: ItemCurrencyBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CurrencyViewHolder {
        val binding = ItemCurrencyBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return CurrencyViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CurrencyViewHolder, position: Int) {
        val item = getItem(position) ?: return  // null only with placeholders enabled
        holder.binding.nameText.text = item.name
        holder.binding.codeText.text = item.code.uppercase()
    }

    companion object {
        /** How Paging decides what changed — keeps scrolling smooth without notifyDataSetChanged. */
        private val DIFF = object : DiffUtil.ItemCallback<CurrencyItem>() {
            override fun areItemsTheSame(old: CurrencyItem, new: CurrencyItem) =
                old.code == new.code

            override fun areContentsTheSame(old: CurrencyItem, new: CurrencyItem) =
                old == new
        }
    }
}
