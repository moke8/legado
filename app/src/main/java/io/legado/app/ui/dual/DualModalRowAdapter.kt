package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import io.legado.app.R
import io.legado.app.databinding.ItemDualModalRowBinding

/**
 * 上屏居中弹窗的紧凑列表行，尺寸明显小于普通页面列表。
 */
class DualModalRowAdapter(
    private val onClick: (DualRowAdapter.DualRowItem) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<DualModalRowAdapter.ViewHolder>() {

    private var items: List<DualRowAdapter.DualRowItem> = emptyList()
    private var selectedPosition = 0

    @SuppressLint("NotifyDataSetChanged")
    fun submit(items: List<DualRowAdapter.DualRowItem>, resetSelection: Boolean = true) {
        this.items = items
        if (resetSelection) selectedPosition = 0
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

    fun selectedPositionIndex() = selectedPosition
    fun itemCount() = items.size
    fun itemAt(position: Int) = items.getOrNull(position)
    fun activateSelected() {
        itemAt(selectedPosition)?.let(onClick)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemDualModalRowBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount() = items.size

    inner class ViewHolder(private val binding: ItemDualModalRowBinding) :
        androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DualRowAdapter.DualRowItem, position: Int) = binding.run {
            val selected = position == selectedPosition
            tvModalRowTitle.text = item.title
            tvModalRowSub.text = item.subtitle
            tvModalRowSub.visibility = if (item.subtitle.isBlank()) View.GONE else View.VISIBLE
            ivModalRowIcon.setImageResource(item.iconRes)
            if (item.tintIcon) {
                ivModalRowIcon.setColorFilter(item.color, PorterDuff.Mode.SRC_IN)
            } else {
                ivModalRowIcon.clearColorFilter()
            }
            ivModalRowChevron.visibility =
                if (item.trail == DualRowAdapter.Trail.NONE) android.view.View.GONE
                else android.view.View.VISIBLE
            root.background = if (selected) {
                android.graphics.drawable.GradientDrawable().apply {
                    shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                    cornerRadius = 14f * root.resources.displayMetrics.density
                    setColor(0xFFE9EAFF.toInt())
                    setStroke((2f * root.resources.displayMetrics.density).toInt(), 0xFF5B5BDC.toInt())
                }
            } else {
                null
            }
            root.alpha = if (item.enabled) 1f else 0.4f
            root.setOnClickListener {
                setSelected(position)
                onClick(item)
            }
        }
    }
}
