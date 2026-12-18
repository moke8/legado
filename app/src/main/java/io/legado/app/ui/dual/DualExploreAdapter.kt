package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import io.legado.app.data.entities.SearchBook
import io.legado.app.databinding.ItemDualExploreBookBinding

/**
 * 下屏发现书籍 5 列网格。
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

    fun setSelected(index: Int) {
        if (books.isEmpty()) return
        val next = index.coerceIn(0, books.lastIndex)
        if (next == selectedIndex) return
        val old = selectedIndex
        selectedIndex = next
        if (old in books.indices) notifyItemChanged(old)
        if (next in books.indices) notifyItemChanged(next)
    }

    fun selectedIndex() = selectedIndex
    fun itemCount() = books.size
    fun itemAt(index: Int) = books.getOrNull(index)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemDualExploreBookBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(books[position], position)
    }

    override fun getItemCount() = books.size

    inner class ViewHolder(private val binding: ItemDualExploreBookBinding) :
        androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

        fun bind(book: SearchBook, position: Int) = binding.run {
            ivExploreCover.load(book.coverUrl, book.name, book.author, false, book.origin)
            tvExploreBookName.text = book.name
            tvExploreBookAuthor.text = book.author
            tvExploreBookAuthor.visibility = if (book.author.isBlank()) android.view.View.GONE else android.view.View.VISIBLE
            val density = root.resources.displayMetrics.density
            exploreCoverWrap.foreground = if (position == selectedIndex) {
                GradientBorderDrawable(4f * density, 14f * density)
            } else {
                null
            }
            exploreCoverWrap.background = null
            root.background = null
            root.setOnClickListener { onClick(position) }
        }
    }
}
