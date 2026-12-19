package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.R
import io.legado.app.data.entities.BookChapter
import io.legado.app.databinding.ItemDualChapterBinding

/**
 * 下屏目录列表。
 */
class DualChapterAdapter(
    private val onChapterClick: (BookChapter) -> Unit
) : RecyclerView.Adapter<DualChapterAdapter.ViewHolder>() {

    private var chapters: List<BookChapter> = emptyList()
    private var selectedPosition = -1

    @SuppressLint("NotifyDataSetChanged")
    fun submit(chapters: List<BookChapter>, currentChapterIndex: Int) {
        this.chapters = chapters
        this.selectedPosition = positionOfChapter(currentChapterIndex)
        notifyDataSetChanged()
    }

    fun setSelected(position: Int) {
        val newPosition = if (chapters.isEmpty()) -1 else position.coerceIn(0, chapters.lastIndex)
        if (newPosition == selectedPosition) return
        val oldPosition = selectedPosition
        selectedPosition = newPosition
        if (oldPosition in chapters.indices) notifyItemChanged(oldPosition)
        if (newPosition in chapters.indices) notifyItemChanged(newPosition)
    }

    fun selectedPositionIndex(): Int = selectedPosition

    fun chapterCount(): Int = chapters.size

    fun chapterAt(position: Int): BookChapter? = chapters.getOrNull(position)

    fun positionOfChapter(chapterIndex: Int): Int =
        chapters.indexOfFirst { it.index == chapterIndex }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDualChapterBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.onBind(chapters[position], position)
    }

    override fun getItemCount(): Int = chapters.size

    inner class ViewHolder(val binding: ItemDualChapterBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun onBind(chapter: BookChapter, position: Int) = binding.root.run {
            val selected = position == selectedPosition
            text = "${chapter.index + 1}. ${chapter.title}"
            isSelected = selected
            setBackgroundResource(
                if (selected) R.drawable.bg_dual_item_selected else android.R.color.transparent
            )
            val color = ContextCompat.getColor(
                context,
                if (selected) R.color.dual_accent else R.color.primaryText
            )
            setTextColor(color)
            setTypeface(null, if (selected) Typeface.BOLD else Typeface.NORMAL)
            setOnClickListener { onChapterClick(chapter) }
        }
    }
}
