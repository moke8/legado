package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.widget.SwitchCompat
import io.legado.app.R
import io.legado.app.databinding.ItemDualRowBinding

/**
 * 下屏通用列表行：图标 + 标题/副标题 + 开关或箭头。
 */
class DualRowAdapter(
    private val onClick: (DualRowItem) -> Unit,
    private val onSwitch: ((DualRowItem, Boolean) -> Unit)? = null,
    private val onEdit: ((DualRowItem) -> Unit)? = null
) : androidx.recyclerview.widget.RecyclerView.Adapter<DualRowAdapter.ViewHolder>() {

    enum class Trail { NONE, CHEVRON, SWITCH }

    data class DualRowItem(
        val id: String = "",
        val title: String,
        val subtitle: String = "",
        val iconRes: Int = R.drawable.ic_cfg_other,
        val color: Int = 0xFF5B5BFF.toInt(),
        val trail: Trail = Trail.CHEVRON,
        val checked: Boolean = false,
        val enabled: Boolean = true,
        val editable: Boolean = false,
        val payload: Any? = null
    )

    private var items: List<DualRowItem> = emptyList()
    private var selectedPosition = 0

    @SuppressLint("NotifyDataSetChanged")
    fun submit(items: List<DualRowItem>, resetSelection: Boolean = true) {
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

    fun selectedPositionIndex(): Int = selectedPosition

    fun itemCount(): Int = items.size

    fun itemAt(position: Int): DualRowItem? = items.getOrNull(position)

    fun activateSelected() {
        itemAt(selectedPosition)?.let(onClick)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDualRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemDualRowBinding) :
        androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DualRowItem, position: Int) = binding.run {
            val selected = position == selectedPosition
            tvRowTitle.text = item.title
            tvRowSub.text = item.subtitle
            tvRowSub.visibility = if (item.subtitle.isBlank()) View.GONE else View.VISIBLE
            ivRowIcon.setImageResource(item.iconRes)
            ivRowIcon.setColorFilter(item.color, PorterDuff.Mode.SRC_IN)
            ivRowIcon.backgroundTintList = ColorStateList.valueOf(
                (item.color and 0x00FFFFFF) or 0x1F000000
            )
            root.alpha = if (item.enabled) 1f else 0.45f
            when (item.trail) {
                Trail.SWITCH -> {
                    swRow.visibility = View.VISIBLE
                    ivRowChevron.visibility = if (item.editable) View.VISIBLE else View.GONE
                    // ViewHolder 被复用时先清掉旧监听，避免 setChecked 触发上一行的回调。
                    swRow.setOnCheckedChangeListener(null)
                    DualTheme.tintSwitch(swRow)
                    swRow.isChecked = item.checked
                    swRow.setOnCheckedChangeListener { _, isChecked ->
                        onSwitch?.invoke(item, isChecked)
                    }
                }

                Trail.CHEVRON -> {
                    swRow.visibility = View.GONE
                    ivRowChevron.visibility = View.VISIBLE
                }

                Trail.NONE -> {
                    swRow.visibility = View.GONE
                    ivRowChevron.visibility = View.GONE
                }
            }
            root.setBackgroundResource(
                if (selected) R.drawable.bg_dual_item_selected else R.drawable.bg_dual_card
            )
            root.isSelected = selected
            root.setOnClickListener {
                setSelected(position)
                onClick(item)
            }
            ivRowChevron.setOnClickListener {
                setSelected(position)
                onEdit?.invoke(item)
            }
        }
    }
}
