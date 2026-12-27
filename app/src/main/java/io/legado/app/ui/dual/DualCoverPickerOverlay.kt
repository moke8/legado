package io.legado.app.ui.dual

import android.app.Application
import android.content.Context
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.SearchBook
import io.legado.app.databinding.ViewDualCoverPickerBinding
import io.legado.app.ui.book.changecover.ChangeCoverViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * 书籍编辑页的下屏封面选择弹窗。
 * 复用封面换源搜索，只保留其他书源中带图片的结果。
 */
class DualCoverPickerOverlay(
    private val context: Context,
    private val root: ViewGroup,
    private val lifecycleOwner: LifecycleOwner
) {

    private val binding = ViewDualCoverPickerBinding.inflate(
        LayoutInflater.from(context), root, false
    )
    private val adapter = DualCoverPickerAdapter { applyIndex(it) }
    private var book: Book? = null
    private var onApply: ((String) -> Unit)? = null
    private var viewModelStore: ViewModelStore? = null
    private var searchViewModel: ChangeCoverViewModel? = null
    private var searchJob: Job? = null
    private var stateObserver: Observer<Boolean>? = null
    private var results: List<SearchBook> = emptyList()
    private var searching = false
    private var currentCoverUrl: String? = null

    init {
        root.addView(binding.root)
        binding.root.visibility = View.GONE
        binding.root.setOnClickListener { }
        binding.btnCoverPickerClose.setOnClickListener { dismiss() }
        binding.btnCoverEmptyClose.setOnClickListener { dismiss() }
        binding.btnCoverRetry.setOnClickListener { retrySearch() }
        binding.rvCoverPicker.layoutManager = GridLayoutManager(context, 5)
        binding.rvCoverPicker.adapter = adapter
        binding.rvCoverPicker.itemAnimator = null
        binding.pbCoverSearch.isAutoLoading = false
        buildSkeletons()
    }

    val isShowing: Boolean
        get() = binding.root.visibility == View.VISIBLE

    fun show(
        book: Book,
        currentCoverUrl: String? = book.getDisplayCover(),
        onApply: (String) -> Unit
    ) {
        this.book = book
        this.currentCoverUrl = currentCoverUrl
        this.onApply = onApply
        binding.tvCoverPickerBook.text = if (book.author.isBlank()) {
            book.name
        } else {
            context.getString(
                R.string.dual_cover_picker_book,
                book.name,
                book.author
            )
        }
        fitCardSize()
        binding.root.visibility = View.VISIBLE
        binding.root.bringToFront()
        startSearch(book)
    }

    fun handleKey(event: KeyEvent): Boolean {
        if (!isShowing) return false
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val code = event.keyCode
        if (DualKeyBindings.matches(context, DualKeyBindings.BACK, code)) {
            if (event.repeatCount == 0) dismiss()
            return true
        }
        if (results.isEmpty()) {
            if (!searching &&
                DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)
            ) {
                if (event.repeatCount == 0) retrySearch()
            }
            return true
        }
        if (DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code)) {
            if (event.repeatCount == 0) applyIndex(adapter.selectedIndex())
            return true
        }
        val span = 5
        val delta = when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT -> -1
            KeyEvent.KEYCODE_DPAD_RIGHT -> 1
            KeyEvent.KEYCODE_DPAD_UP -> -span
            KeyEvent.KEYCODE_DPAD_DOWN -> span
            else -> 0
        }
        if (delta != 0 && event.repeatCount == 0) {
            val count = adapter.itemCount()
            if (count > 0) {
                val next = (adapter.selectedIndex() + delta).coerceIn(0, count - 1)
                adapter.setSelected(next)
                binding.rvCoverPicker.scrollToPosition(next)
            }
        }
        return true
    }

    fun dismiss() {
        if (!isShowing) return
        cleanupSearch()
        binding.root.visibility = View.GONE
        book = null
        currentCoverUrl = null
        onApply = null
    }

    private fun startSearch(book: Book) {
        cleanupSearch()
        results = emptyList()
        searching = true
        adapter.submit(emptyList(), 0, currentCoverUrl)
        binding.rvCoverPicker.scrollToPosition(0)
        renderState()
        val app = context.applicationContext as Application
        val store = ViewModelStore().also { viewModelStore = it }
        val vm = ViewModelProvider(
            store,
            ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        )[ChangeCoverViewModel::class.java]
        searchViewModel = vm
        vm.initData(Bundle().apply {
            putString("name", book.name)
            putString("author", book.author)
        })
        val observer = Observer<Boolean> { value ->
            searching = value == true
            renderState()
        }
        stateObserver = observer
        vm.searchStateData.observeForever(observer)
        searchJob = lifecycleOwner.lifecycleScope.launch {
            vm.dataFlow.collect { items ->
                val filtered = filterResults(items, book)
                results = filtered
                if (filtered.isNotEmpty() && vm.searchStateData.value != true) {
                    searching = false
                }
                renderState()
            }
        }
    }

    private fun retrySearch() {
        if (book == null) return
        val vm = searchViewModel ?: return
        results = emptyList()
        searching = true
        adapter.submit(emptyList(), 0, currentCoverUrl)
        renderState()
        vm.startOrStopSearch()
        if (!vm.searchStateData.value.orFalse()) {
            searching = true
            renderState()
        }
    }

    private fun filterResults(items: List<SearchBook>, book: Book): List<SearchBook> {
        val currentOrigin = book.origin
        return items.filter { item ->
            val coverUrl = item.coverUrl
            !coverUrl.isNullOrBlank() &&
                coverUrl != "use_default_cover" &&
                item.originName != "默认封面" &&
                (currentOrigin.isNullOrBlank() || item.origin != currentOrigin)
        }
    }

    private fun renderState() {
        val hasResults = results.isNotEmpty()
        binding.rvCoverPicker.visibility =
            if (hasResults) View.VISIBLE else View.GONE
        binding.llCoverSkeleton.visibility =
            if (!hasResults && searching) View.VISIBLE else View.GONE
        binding.llCoverEmpty.visibility =
            if (!hasResults && !searching) View.VISIBLE else View.GONE
        binding.pbCoverSearch.isAutoLoading = searching
        if (hasResults) {
            val selected = adapter.selectedIndex()
            adapter.submit(results, selected, currentCoverUrl)
            binding.tvCoverPickerStatus.text = if (searching) {
                context.getString(R.string.dual_cover_picker_searching)
            } else {
                context.getString(R.string.dual_cover_picker_found, results.size)
            }
            binding.tvCoverPickerNote.setText(
                if (searching) R.string.dual_cover_picker_note_searching
                else R.string.dual_cover_picker_note
            )
            binding.tvCoverPickerKeys.setText(R.string.dual_cover_picker_keys_grid)
        } else if (searching) {
            binding.tvCoverPickerStatus.setText(R.string.dual_cover_picker_searching)
            binding.tvCoverPickerNote.setText(R.string.dual_cover_picker_note_searching)
            binding.tvCoverPickerKeys.setText(R.string.dual_cover_picker_keys_grid)
        } else {
            binding.tvCoverPickerStatus.setText(R.string.dual_cover_picker_empty_status)
            binding.tvCoverPickerNote.setText(R.string.dual_cover_picker_note_empty)
            binding.tvCoverPickerKeys.setText(R.string.dual_cover_picker_keys_empty)
            binding.btnCoverRetry.isSelected = true
            binding.btnCoverEmptyClose.isSelected = false
        }
    }

    private fun applyIndex(index: Int) {
        val item = adapter.itemAt(index) ?: return
        val coverUrl = item.coverUrl?.takeIf { it.isNotBlank() } ?: return
        val callback = onApply
        dismiss()
        callback?.invoke(coverUrl)
    }

    private fun cleanupSearch() {
        searchJob?.cancel()
        searchJob = null
        stateObserver?.let { observer ->
            searchViewModel?.searchStateData?.removeObserver(observer)
        }
        stateObserver = null
        viewModelStore?.clear()
        viewModelStore = null
        searchViewModel = null
        binding.pbCoverSearch.isAutoLoading = false
    }

    private fun buildSkeletons() {
        binding.llCoverSkeleton.removeAllViews()
        repeat(2) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(10)
                }
            }
            repeat(5) {
                val cell = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                }
                val cover = View(context).apply {
                    background = ContextCompat.getDrawable(
                        context,
                        R.drawable.bg_dual_cover_skeleton
                    )
                }
                cell.addView(
                    cover,
                    LinearLayout.LayoutParams(dp(88), dp(120))
                )
                val label = View(context).apply {
                    background = ContextCompat.getDrawable(
                        context,
                        R.drawable.bg_dual_cover_skeleton
                    )
                }
                cell.addView(
                    label,
                    LinearLayout.LayoutParams(dp(38), dp(8)).apply {
                        topMargin = dp(6)
                    }
                )
                row.addView(cell)
            }
            binding.llCoverSkeleton.addView(row)
        }
    }

    private fun fitCardSize() {
        val rootWidth = root.width.takeIf { it > 0 }
            ?: context.resources.displayMetrics.widthPixels
        val rootHeight = root.height.takeIf { it > 0 }
            ?: context.resources.displayMetrics.heightPixels
        val lp = binding.llCoverPickerCard.layoutParams
        lp.width = minOf(dp(660), (rootWidth - dp(32)).coerceAtLeast(dp(300)))
        lp.height = minOf(dp(540), (rootHeight - dp(24)).coerceAtLeast(dp(320)))
        binding.llCoverPickerCard.layoutParams = lp
    }

    private fun Boolean?.orFalse(): Boolean = this == true

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()
}
