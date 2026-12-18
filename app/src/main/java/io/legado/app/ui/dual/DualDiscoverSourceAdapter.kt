package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import io.legado.app.R
import io.legado.app.databinding.ItemDualDiscoverSourceBinding

/**
 * 发现页书源卡片：选中不会改变尺寸，只切换描边背景。
 */
class DualDiscoverSourceAdapter(
    private val onClick: (Int) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<DualDiscoverSourceAdapter.ViewHolder>() {

    data class Item(
        val bookSourceUrl: String,
        val title: String,
        val subtitle: String,
        val expanded: Boolean,
        val loading: Boolean
    )

    private var items: List<Item> = emptyList()
    private var selectedIndex = 0

    @SuppressLint("NotifyDataSetChanged")
    fun submit(items: List<Item>, selectedIndex: Int) {
        this.items = items
        this.selectedIndex = selectedIndex.coerceIn(0, maxOf(items.lastIndex, 0))
        notifyDataSetChanged()
    }

    fun setSelected(index: Int) {
        if (items.isEmpty()) return
        val next = index.coerceIn(0, items.lastIndex)
        if (next == selectedIndex) return
        val old = selectedIndex
        selectedIndex = next
        if (old in items.indices) notifyItemChanged(old)
        if (next in items.indices) notifyItemChanged(next)
    }

    fun selectedPositionIndex() = selectedIndex
    fun itemCount() = items.size
    fun itemAt(index: Int) = items.getOrNull(index)
    fun activateSelected() {
        if (items.isNotEmpty()) onClick(selectedIndex)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemDualDiscoverSourceBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount() = items.size

    inner class ViewHolder(private val binding: ItemDualDiscoverSourceBinding) :
        androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Item, position: Int) = binding.run {
            tvDiscoverSourceTitle.text = item.title
            tvDiscoverSourceSubtitle.text = item.subtitle
            tvDiscoverSourceStatus.text = binding.root.context.getString(
                if (item.loading) R.string.dual_loading else R.string.dual_discover_source_available
            )
            tvDiscoverSourceState.text = binding.root.context.getString(
                when {
                    item.loading -> R.string.dual_loading
                    item.expanded -> R.string.dual_discover_source_expanded
                    else -> R.string.dual_discover_source_collapsed
                }
            )
            ivDiscoverSourceChevron.rotation = if (item.expanded) -90f else 0f
            root.setBackgroundResource(
                if (position == selectedIndex) R.drawable.bg_dual_item_selected
                else R.drawable.bg_dual_hub_card
            )
            root.isSelected = position == selectedIndex
            root.setOnClickListener { onClick(position) }
        }
    }
}
