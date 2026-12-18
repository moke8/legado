package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.databinding.ItemReadStyleBinding
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.lib.theme.accentColor

/**
 * 下屏阅读界面设置中的文字颜色/背景预设列表，复用原版的 item_read_style。
 */
class DualStyleAdapter(
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<DualStyleAdapter.ViewHolder>() {

    private var items: List<ReadBookConfig.Config> = emptyList()
    private var selectedIndex = 0

    @SuppressLint("NotifyDataSetChanged")
    fun submit(items: List<ReadBookConfig.Config>, selectedIndex: Int) {
        this.items = items
        this.selectedIndex = selectedIndex
        notifyDataSetChanged()
    }

    fun setSelected(index: Int) {
        if (index == selectedIndex) return
        val old = selectedIndex
        selectedIndex = index
        if (old in items.indices) notifyItemChanged(old)
        if (index in items.indices) notifyItemChanged(index)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemReadStyleBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], position)
    }

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemReadStyleBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: ReadBookConfig.Config, position: Int) = binding.run {
            ivStyle.setText(item.name.ifBlank { "文字" })
            ivStyle.setTextColor(item.curTextColor())
            ivStyle.setImageDrawable(item.curBgDrawable(100, 150))
            if (position == selectedIndex) {
                ivStyle.borderColor = android.graphics.Color.parseColor("#5B5BDC")
                ivStyle.setTextBold(true)
            } else {
                ivStyle.borderColor = item.curTextColor()
                ivStyle.setTextBold(false)
            }
            ivStyle.setOnClickListener { onClick(position) }
        }
    }
}
