package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.ViewGroup
import io.legado.app.databinding.ItemDualHubCardBinding

/**
 * 管理总览卡片（H5 原型两列卡片，storage/更多可整行）。
 */
class DualHubAdapter(
    private val onClick: (DualHubItem) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<DualHubAdapter.ViewHolder>() {

    data class DualHubItem(
        val id: String,
        val title: String,
        val subtitle: String,
        val iconRes: Int,
        val color: Int,
        val wide: Boolean = false,
        val progress: Int? = null
    )

    private var items: List<DualHubItem> = emptyList()
    private var selectedPosition = 0

    @SuppressLint("NotifyDataSetChanged")
    fun submit(items: List<DualHubItem>) {
        this.items = items
        selectedPosition = selectedPosition.coerceIn(0, maxOf(items.lastIndex, 0))
        notifyDataSetChanged()
    }

    fun setSelected(position: Int) {
        if (items.isEmpty()) return
        val next = position.coerceIn(0, items.lastIndex)
        if (next == selectedPosition) return
        val old = selectedPosition
        selectedPosition = next
        if (old in items.indices) notifyItemChanged(old)
        if (next in items.indices) notifyItemChanged(next)
    }

    fun selectedPositionIndex(): Int = selectedPosition

    fun itemCount(): Int = items.size

    fun itemAt(position: Int): DualHubItem? = items.getOrNull(position)

    fun activateSelected() {
        itemAt(selectedPosition)?.let(onClick)
    }

    fun findPosition(id: String): Int = items.indexOfFirst { it.id == id }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDualHubCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemDualHubCardBinding) :
        androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DualHubItem, position: Int) = binding.run {
            val selected = position == selectedPosition
            tvHubTitle.text = item.title
            tvHubSub.text = item.subtitle
            ivHubIcon.setImageResource(item.iconRes)
            ivHubIcon.setColorFilter(item.color, PorterDuff.Mode.SRC_IN)
            ivHubIcon.backgroundTintList = ColorStateList.valueOf(
                (item.color and 0x00FFFFFF) or 0x1F000000
            )
            if (item.progress != null) {
                pbHub.visibility = android.view.View.VISIBLE
                pbHub.progress = item.progress
            } else {
                pbHub.visibility = android.view.View.GONE
            }
            root.setBackgroundResource(
                if (selected) io.legado.app.R.drawable.bg_dual_item_selected
                else io.legado.app.R.drawable.bg_dual_hub_card
            )
            root.isSelected = selected
            root.setOnClickListener {
                setSelected(position)
                onClick(item)
            }
        }
    }
}
