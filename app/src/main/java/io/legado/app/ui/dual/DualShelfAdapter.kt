package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.databinding.ItemDualShelfBookBinding

/**
 * 下屏书架：简洁封面网格。
 * 选中状态由 [DualShelfPresentation] 控制；点击已选中的书由回调决定打开还是选中。
 */
class DualShelfAdapter(
    private val onBookClick: (Book) -> Unit,
    private val onBookLongClick: (Book) -> Unit
) : RecyclerView.Adapter<DualShelfAdapter.ViewHolder>() {

    private var books: List<Book> = emptyList()
    private var selectedUrl: String? = null

    @SuppressLint("NotifyDataSetChanged")
    fun submit(books: List<Book>, selectedUrl: String?) {
        this.books = books
        this.selectedUrl = selectedUrl
        notifyDataSetChanged()
    }

    fun setSelected(url: String?) {
        if (url == selectedUrl) return
        val oldIndex = indexOf(selectedUrl)
        selectedUrl = url
        val newIndex = indexOf(url)
        if (oldIndex in books.indices) notifyItemChanged(oldIndex)
        if (newIndex in books.indices) notifyItemChanged(newIndex)
    }

    fun indexOf(url: String?): Int {
        if (url == null) return -1
        return books.indexOfFirst { it.bookUrl == url }
    }

    fun bookAt(position: Int): Book? = books.getOrNull(position)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDualShelfBookBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.onBind(books[position])
    }

    override fun getItemCount(): Int = books.size

    inner class ViewHolder(val binding: ItemDualShelfBookBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun onBind(book: Book) = binding.run {
            tvName.text = book.name
            ivCover.load(book.getDisplayCover(), book.name, book.author, false, book.origin)
            root.isSelected = book.bookUrl == selectedUrl
            root.setBackgroundResource(
                if (book.bookUrl == selectedUrl) {
                    R.drawable.bg_dual_item_selected
                } else {
                    android.R.color.transparent
                }
            )
            root.setOnClickListener { onBookClick(book) }
            root.setOnLongClickListener {
                onBookLongClick(book)
                true
            }
        }
    }
}
