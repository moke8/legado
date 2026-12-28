package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.databinding.ItemDualShelfBookBinding
import io.legado.app.help.book.simulatedTotalChapterNum
import kotlin.math.roundToInt

private const val PAYLOAD_SELECTION = "selection"

/**
 * 双屏书架封面网格，按 H5 原型显示封面进度、选中操作与多选标记。
 */
class DualShelfAdapter(
    private val onBookClick: (Book) -> Unit,
    private val onBookEdit: (Book) -> Unit
) : RecyclerViewAdapter<DualShelfAdapter.ViewHolder>() {

    private var books: List<Book> = emptyList()
    private var selectedUrl: String? = null
    private var multiMode = false
    private var checked: Set<String> = emptySet()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(books: List<Book>, selectedUrl: String?, multiMode: Boolean = false, checked: Set<String> = emptySet()) {
        this.books = books
        this.selectedUrl = selectedUrl
        this.multiMode = multiMode
        this.checked = checked
        notifyDataSetChanged()
    }

    fun setSelected(url: String?) {
        if (url == selectedUrl) return
        val oldIndex = indexOf(selectedUrl)
        selectedUrl = url
        val newIndex = indexOf(url)
        if (oldIndex in books.indices) notifyItemChanged(oldIndex, PAYLOAD_SELECTION)
        if (newIndex in books.indices) notifyItemChanged(newIndex, PAYLOAD_SELECTION)
    }

    fun setMulti(multiMode: Boolean, checked: Set<String>) {
        this.multiMode = multiMode
        this.checked = checked
        notifyItemRangeChanged(0, itemCount)
    }

    fun isMultiMode(): Boolean = multiMode

    fun checkedUrls(): Set<String> = checked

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

    override fun onBindViewHolder(
        holder: ViewHolder,
        position: Int,
        payloads: MutableList<Any>
    ) {
        if (payloads.isNotEmpty() && payloads.all { it == PAYLOAD_SELECTION }) {
            holder.bindSelection(books[position])
        } else {
            onBindViewHolder(holder, position)
        }
    }

    override fun getItemCount(): Int = books.size

    inner class ViewHolder(val binding: ItemDualShelfBookBinding) :
        androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root) {

        fun onBind(book: Book) = binding.run {
            val context = root.context
            val hasProgress = book.durChapterIndex > 0 || !book.durChapterTitle.isNullOrBlank()
            val total = book.simulatedTotalChapterNum()
            val percent = if (hasProgress && total > 0) {
                (((book.durChapterIndex + 1).coerceIn(1, total) * 100f) / total)
                    .roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            tvName.text = book.name
            tvSub.text = if (hasProgress) {
                "${book.author} · $percent%"
            } else {
                book.author
            }
            ivCover.load(book.getDisplayCover(), book.name, book.author, false, book.origin)
            pbCoverProgress.progress = percent
            pbCoverProgress.visibility = if (hasProgress && percent > 0) android.view.View.VISIBLE else android.view.View.GONE
            bindSelection(book)
        }

        fun bindSelection(book: Book) = binding.run {
            val context = root.context
            val hasProgress = book.durChapterIndex > 0 || !book.durChapterTitle.isNullOrBlank()
            val selected = book.bookUrl == selectedUrl
            val showActions = selected && !multiMode
            tvAction.visibility = if (showActions) android.view.View.VISIBLE else android.view.View.GONE
            tvAction.text = "A " + context.getString(
                if (hasProgress) R.string.continue_read else R.string.start_read
            )
            ivEdit.visibility = if (showActions) android.view.View.VISIBLE else android.view.View.GONE
            tvCheck.visibility = if (multiMode) android.view.View.VISIBLE else android.view.View.GONE
            val isChecked = multiMode && book.bookUrl in checked
            tvCheck.text = if (isChecked) "✓" else ""
            tvCheck.alpha = if (isChecked) 1f else 0.35f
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
            root.setOnClickListener { onBookClick(book) }
            ivEdit.setOnClickListener { onBookEdit(book) }
        }
    }
}

abstract class RecyclerViewAdapter<VH : androidx.recyclerview.widget.RecyclerView.ViewHolder> :
    androidx.recyclerview.widget.RecyclerView.Adapter<VH>()
