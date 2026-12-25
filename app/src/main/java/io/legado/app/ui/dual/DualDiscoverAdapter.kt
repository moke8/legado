package io.legado.app.ui.dual

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.FlexboxLayout
import io.legado.app.R
import io.legado.app.databinding.ItemDualDiscoverKindsBinding
import io.legado.app.databinding.ItemDualDiscoverSourceBinding

/**
 * 发现页单列表：
 * 一级书源是纵向整行卡片；展开后的二级分类作为流式标签直接插入同一列表。
 */
class DualDiscoverAdapter(
    private val onSourceClick: (Int) -> Unit,
    private val onKindClick: (Int) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    sealed class Row {
        data class Source(
            val sourceIndex: Int,
            val title: String,
            val subtitle: String,
            val expanded: Boolean,
            val loading: Boolean,
            val pinned: Boolean = false,
            val letter: String = "#",
            val invalid: Boolean = false
        ) : Row()

        data class Kinds(
            val tags: List<String>,
            val selectable: Boolean = true
        ) : Row()
    }

    private var rows: List<Row> = emptyList()
    private var selectedSource = -1
    private var selectedKind = -1
    private var tagViews: List<TextView> = emptyList()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(rows: List<Row>, selectedSource: Int, selectedKind: Int) {
        this.rows = rows
        this.selectedSource = selectedSource
        this.selectedKind = selectedKind
        this.tagViews = emptyList()
        notifyDataSetChanged()
    }

    fun setSelection(selectedSource: Int, selectedKind: Int) {
        if (this.selectedSource == selectedSource && this.selectedKind == selectedKind) return
        val oldSource = this.selectedSource
        val oldKind = this.selectedKind
        this.selectedSource = selectedSource
        this.selectedKind = selectedKind
        rows.forEachIndexed { position, row ->
            when (row) {
                is Row.Source -> if (row.sourceIndex == oldSource ||
                    row.sourceIndex == selectedSource
                ) {
                    notifyItemChanged(position)
                }

                is Row.Kinds -> if (oldKind != selectedKind) {
                    notifyItemChanged(position)
                }
            }
        }
    }

    fun sourceRowPosition(sourceIndex: Int): Int {
        return rows.indexOfFirst { it is Row.Source && it.sourceIndex == sourceIndex }
    }

    fun kindsRowPosition(): Int {
        return rows.indexOfFirst { it is Row.Kinds }
    }

    fun tagViewAt(index: Int): View? = tagViews.getOrNull(index)

    fun sourceLetterAt(position: Int): String? {
        if (position < 0) return null
        for (i in position..rows.lastIndex) {
            (rows[i] as? Row.Source)?.let { return it.letter }
        }
        for (i in position downTo 0) {
            (rows[i] as? Row.Source)?.let { return it.letter }
        }
        return null
    }

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int {
        return when (rows[position]) {
            is Row.Source -> TYPE_SOURCE
            is Row.Kinds -> TYPE_KINDS
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_SOURCE -> SourceViewHolder(
                ItemDualDiscoverSourceBinding.inflate(inflater, parent, false)
            )

            else -> KindsViewHolder(
                ItemDualDiscoverKindsBinding.inflate(inflater, parent, false)
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.Source -> (holder as SourceViewHolder).bind(row)
            is Row.Kinds -> (holder as KindsViewHolder).bind(row)
        }
    }

    inner class SourceViewHolder(
        private val binding: ItemDualDiscoverSourceBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Row.Source) = binding.run {
            tvDiscoverSourceTitle.text = item.title
            tvDiscoverSourceSubtitle.text = item.subtitle
            tvDiscoverSourceSubtitle.visibility =
                if (item.subtitle.isBlank()) View.GONE else View.VISIBLE
            tvDiscoverSourceState.visibility =
                if (item.loading || item.expanded) View.VISIBLE else View.GONE
            tvDiscoverSourceState.text = root.context.getString(
                if (item.loading) R.string.dual_loading
                else R.string.dual_discover_source_expanded
            )
            tvDiscoverSourcePinned.visibility = if (item.pinned) View.VISIBLE else View.GONE
            root.alpha = if (item.invalid) 0.55f else 1f
            ivDiscoverSourceChevron.rotation = if (item.expanded) -90f else 0f
            val selected = selectedSource >= 0 && item.sourceIndex == selectedSource
            if (item.pinned) {
                root.background = DualPinnedCardDrawable(root.context, selected)
            } else {
                root.setBackgroundResource(
                    if (selected) R.drawable.bg_dual_item_selected
                    else R.drawable.bg_dual_hub_card
                )
            }
            root.isSelected = selected
            root.setOnClickListener { onSourceClick(item.sourceIndex) }
        }
    }

    inner class KindsViewHolder(
        private val binding: ItemDualDiscoverKindsBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: Row.Kinds) = binding.run {
            val context = root.context
            val density = context.resources.displayMetrics.density
            fun dp(value: Float): Int = (value * density + 0.5f).toInt()
            flexKinds.removeAllViews()
            val views = ArrayList<TextView>(item.tags.size)
            item.tags.forEachIndexed { index, tag ->
                val selected = item.selectable && index == selectedKind
                val view = TextView(context).apply {
                    text = tag
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    includeFontPadding = false
                    gravity = Gravity.CENTER_VERTICAL
                    maxLines = 1
                    setPadding(dp(9f), dp(5f), dp(9f), dp(5f))
                    setTextColor(
                        when {
                            !item.selectable -> 0xFF7D8498.toInt()
                            selected -> 0xFF33339A.toInt()
                            else -> 0xFF1C2030.toInt()
                        }
                    )
                    setBackgroundResource(
                        if (selected) R.drawable.bg_dual_discover_tag_selected
                        else R.drawable.bg_dual_discover_tag
                    )
                    if (item.selectable) {
                        setCompoundDrawablesRelativeWithIntrinsicBounds(
                            R.drawable.ic_discover_kind_tag, 0, 0, 0
                        )
                        compoundDrawablePadding = dp(4f)
                        compoundDrawableTintList =
                            ColorStateList.valueOf(0xFF5B5BDC.toInt())
                    }
                    if (item.selectable) {
                        setOnClickListener { onKindClick(index) }
                    }
                }
                val params = FlexboxLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 0, dp(6f), dp(6f))
                }
                flexKinds.addView(view, params)
                views.add(view)
            }
            // 只保留当前展开分类行的标签，供键盘焦点滚动定位。
            tagViews = views
        }
    }

    private companion object {
        const val TYPE_SOURCE = 0
        const val TYPE_KINDS = 1
    }
}
