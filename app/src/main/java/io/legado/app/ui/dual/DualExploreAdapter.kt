package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import io.legado.app.R
import io.legado.app.data.entities.SearchBook
import io.legado.app.databinding.ItemDualShelfBookBinding

private const val PAYLOAD_SELECTION = "selection"

/**
 * 发现页书籍列表：复用书架书籍卡片，保持与主页一致的封面、标题、作者和选中样式。
 */
class DualExploreAdapter(
    private val onClick: (Int) -> Unit
) : androidx.recyclerview.widget.RecyclerView.Adapter<DualExploreAdapter.ViewHolder>() {

    private var books: List<SearchBook> = emptyList()
    private var selectedIndex = 0

    @SuppressLint("NotifyDataSetChanged")
    fun submit(items: List<SearchBook>, selected: Int = 0) {
        books = items
        selectedIndex = selected.coerceIn(0, maxOf(items.lastIndex, 0))
        notifyDataSetChanged()
    }

    /** 懒加载追加时不重绑已有项，保留当前选中和焦点状态。 */
    fun append(items: List<SearchBook>) {
        if (items.isEmpty()) return
        val start = books.size
        books = books + items
        notifyItemRangeInserted(start, items.size)
    }

    fun setSelected(index: Int) {
        if (books.isEmpty()) return
        val next = index.coerceIn(0, books.lastIndex)
        if (next == selectedIndex) return
        val old = selectedIndex
        selectedIndex = next
        if (old in books.indices) notifyItemChanged(old, PAYLOAD_SELECTION)
        if (next in books.indices) notifyItemChanged(next, PAYLOAD_SELECTION)
    }

    fun selectedIndex() = selectedIndex
    fun itemCount() = books.size
    fun itemAt(index: Int) = books.getOrNull(index)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemDualShelfBookBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(books[position], position)
    }

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.isNotEmpty() && payloads.all { it == PAYLOAD_SELECTION }) {
            holder.bindSelection(position)
        } else {
            onBindViewHolder(holder, position)
        }
    }

    override fun getItemCount() = books.size

    inner class ViewHolder(private val binding: ItemDualShelfBookBinding) :
        androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

        fun bind(book: SearchBook, position: Int) = binding.run {
            tvName.text = book.name
            tvSub.text = book.author
            ivCover.load(book.coverUrl, book.name, book.author, false, book.origin)
            pbCoverProgress.visibility = View.GONE
            tvAction.visibility = View.GONE
            ivEdit.visibility = View.GONE
            tvCheck.visibility = View.GONE
            bindSelection(position)
        }

        fun bindSelection(position: Int) = binding.run {
            val selected = position == selectedIndex
            tvAction.visibility = View.GONE
            ivEdit.visibility = View.GONE
            tvCheck.visibility = View.GONE
            val density = root.resources.displayMetrics.density
            coverWrap.background = null
            DualCoverClip.apply(coverWrap, selected)
            coverWrap.foreground = if (selected) {
                GradientBorderDrawable(4f * density, 14f * density)
            } else {
                null
            }
            root.background = null
            // 选中态只由描边和操作按钮表达，不向子 View 传播 selected 状态，
            // 避免纯文字自动封面在选中时被状态化绘制成白色。
            root.isSelected = false
            root.setOnClickListener { onClick(position) }
        }
    }
}
