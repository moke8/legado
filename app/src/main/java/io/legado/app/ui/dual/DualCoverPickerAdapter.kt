package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import io.legado.app.data.entities.SearchBook
import io.legado.app.databinding.ItemDualCoverPickerBinding

private const val PAYLOAD_SELECTION = "selection"

class DualCoverPickerAdapter(
    private val onClick: (Int) -> Unit
) : RecyclerView.Adapter<DualCoverPickerAdapter.ViewHolder>() {

    private var items: List<SearchBook> = emptyList()
    private var selectedIndex = 0
    private var usingCoverUrl: String? = null

    @SuppressLint("NotifyDataSetChanged")
    fun submit(
        items: List<SearchBook>,
        selected: Int = 0,
        usingCoverUrl: String? = null
    ) {
        this.items = items
        this.usingCoverUrl = usingCoverUrl
        selectedIndex = if (items.isEmpty()) 0 else selected.coerceIn(0, items.lastIndex)
        notifyDataSetChanged()
    }

    fun setSelected(index: Int) {
        if (items.isEmpty()) return
        val next = index.coerceIn(0, items.lastIndex)
        if (next == selectedIndex) return
        val old = selectedIndex
        selectedIndex = next
        if (old in items.indices) notifyItemChanged(old, PAYLOAD_SELECTION)
        if (next in items.indices) notifyItemChanged(next, PAYLOAD_SELECTION)
    }

    fun selectedIndex(): Int = selectedIndex

    fun itemCount(): Int = items.size

    fun itemAt(index: Int): SearchBook? = items.getOrNull(index)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        return ViewHolder(
            ItemDualCoverPickerBinding.inflate(
                LayoutInflater.from(parent.context), parent, false
            )
        )
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position], position)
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

    override fun getItemCount(): Int = items.size

    inner class ViewHolder(private val binding: ItemDualCoverPickerBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(book: SearchBook, position: Int) = binding.run {
            ivCoverPickerCover.load(
                book.coverUrl,
                book.name,
                book.author,
                false,
                book.origin
            )
            tvCoverPickerSource.text = book.originName
            tvCoverPickerUsing.visibility =
                if (!usingCoverUrl.isNullOrBlank() && book.coverUrl == usingCoverUrl) {
                    View.VISIBLE
                } else {
                    View.GONE
                }
            bindSelection(position)
            root.setOnClickListener { onClick(position) }
        }

        fun bindSelection(position: Int) = binding.run {
            val selected = position == selectedIndex
            coverPickerWrap.background = null
            DualCoverClip.apply(coverPickerWrap, selected)
            coverPickerWrap.foreground = if (selected) {
                val density = root.resources.displayMetrics.density
                GradientBorderDrawable(4f * density, 14f * density)
            } else {
                null
            }
            root.isSelected = false
        }
    }
}
