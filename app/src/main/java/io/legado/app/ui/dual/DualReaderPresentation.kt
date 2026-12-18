package io.legado.app.ui.dual

import android.app.Presentation
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.databinding.ViewDualReaderBinding
import io.legado.app.ui.book.read.ReadBookActivity

/**
 * 阅读时下屏的章节 / 控制面板（Presentation）。
 *
 * 上屏是正常的阅读界面；下屏显示当前书、当前章节、目录和翻页/换章按钮。
 * 触摸目录与按钮都能操作；下屏获得焦点时也会处理手柄按键：
 * 十字键上下选章、左右翻页、A 跳章、L1/R1 换章、B 返回、Start 菜单。
 */
class DualReaderPresentation(
    host: ReadBookActivity,
    display: Display,
    private val callback: Callback
) : Presentation(host, display, R.style.DualScreenPresentation) {

    interface Callback {
        fun onChapterSelected(index: Int)
        fun onTurnPage(next: Boolean)
        fun onPrevChapter()
        fun onNextChapter()
        fun onBack()
        fun onShowMenu()
    }

    private val binding = ViewDualReaderBinding.inflate(LayoutInflater.from(context))

    var bookUrl: String? = null
        private set

    private var currentChapterIndex = -1

    private val adapter = DualChapterAdapter { chapter ->
        callback.onChapterSelected(chapter.index)
    }

    init {
        setCancelable(false)
        setCanceledOnTouchOutside(false)
        setContentView(binding.root)
        binding.rvChapters.itemAnimator = null
        binding.rvChapters.layoutManager = LinearLayoutManager(context)
        binding.rvChapters.adapter = adapter
        binding.btnPrevChapter.setOnClickListener { callback.onPrevChapter() }
        binding.btnPrevPage.setOnClickListener { callback.onTurnPage(false) }
        binding.btnNextPage.setOnClickListener { callback.onTurnPage(true) }
        binding.btnNextChapter.setOnClickListener { callback.onNextChapter() }
        showLoading()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window?.apply {
            addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            setBackgroundDrawableResource(R.color.background)
            setLayout(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT
            )
        }
        hideSystemBars()
    }

    override fun onStart() {
        super.onStart()
        hideSystemBars()
    }

    private fun hideSystemBars() {
        val window = window ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            // Android 16 下屏有 NavigationBar2；关闭 inset 适配并隐藏系统栏，避免内容被压扁
            WindowCompat.setDecorFitsSystemWindows(window, false)
            window.attributes = window.attributes.apply { fitInsetsTypes = 0 }
            WindowInsetsControllerCompat(window, window.decorView).apply {
                hide(WindowInsetsCompat.Type.systemBars())
                systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    fun showLoading() {
        binding.rvChapters.visibility = View.INVISIBLE
        binding.tvChapterEmpty.visibility = View.VISIBLE
        binding.tvChapterEmpty.text = context.getString(R.string.dual_loading_chapters)
    }

    fun update(book: Book, chapterIndex: Int, chapterTitle: String?, chapterCount: Int) {
        bookUrl = book.bookUrl
        binding.tvBookName.text = book.name
        binding.tvChapterTitle.text = chapterTitle ?: book.durChapterTitle.orEmpty()
        binding.tvReaderProgress.text = if (chapterCount > 0) {
            context.getString(R.string.dual_chapter_progress, chapterIndex + 1, chapterCount)
        } else {
            ""
        }
        if (chapterIndex != currentChapterIndex) {
            currentChapterIndex = chapterIndex
            val position = adapter.positionOfChapter(chapterIndex)
            if (position >= 0) {
                adapter.setSelected(position)
                scrollToPosition(position)
            }
        }
    }

    fun submitChapters(chapters: List<BookChapter>, currentChapterIndex: Int) {
        this.currentChapterIndex = currentChapterIndex
        adapter.submit(chapters, currentChapterIndex)
        val empty = chapters.isEmpty()
        binding.rvChapters.visibility = if (empty) View.INVISIBLE else View.VISIBLE
        binding.tvChapterEmpty.visibility = if (empty) View.VISIBLE else View.GONE
        binding.tvChapterEmpty.text = context.getString(R.string.dual_no_chapters)
        val position = adapter.selectedPositionIndex()
        if (position >= 0) scrollToPosition(position)
    }

    private fun scrollToPosition(position: Int) {
        val layoutManager = binding.rvChapters.layoutManager as? LinearLayoutManager ?: return
        val first = layoutManager.findFirstVisibleItemPosition()
        val last = layoutManager.findLastVisibleItemPosition()
        if (position < first || position > last) {
            binding.rvChapters.scrollToPosition(position)
        }
    }

    private fun moveSelection(delta: Int) {
        val count = adapter.chapterCount()
        if (count == 0) return
        val current = adapter.selectedPositionIndex().let { if (it < 0) 0 else it }
        val next = (current + delta).coerceIn(0, count - 1)
        if (next == current) return
        adapter.setSelected(next)
        scrollToPosition(next)
    }

    private fun activateSelected() {
        if (adapter.chapterCount() == 0) return
        val position = adapter.selectedPositionIndex()
        val chapter = if (position >= 0) adapter.chapterAt(position) else null
        // 列表里找不到当前章时，不要误跳到第 0 章
        val index = chapter?.index ?: currentChapterIndex
        if (index >= 0) callback.onChapterSelected(index)
    }

    fun handleKey(event: KeyEvent): Boolean {
        val code = event.keyCode
        val down = event.action == KeyEvent.ACTION_DOWN
        when (code) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (down) moveSelection(-1)
                return true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (down) moveSelection(1)
                return true
            }

            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_PAGE_UP -> {
                if (down && event.repeatCount == 0) callback.onTurnPage(false)
                return true
            }

            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_PAGE_DOWN -> {
                if (down && event.repeatCount == 0) callback.onTurnPage(true)
                return true
            }

            KeyEvent.KEYCODE_BUTTON_L1 -> {
                if (down && event.repeatCount == 0) callback.onPrevChapter()
                return true
            }

            KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (down && event.repeatCount == 0) callback.onNextChapter()
                return true
            }

            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (down && event.repeatCount == 0) activateSelected()
                return true
            }

            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BACK -> {
                if (down && event.repeatCount == 0) callback.onBack()
                return true
            }

            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_MENU -> {
                if (down && event.repeatCount == 0) callback.onShowMenu()
                return true
            }
        }
        return false
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return handleKey(event) || super.dispatchKeyEvent(event)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        callback.onBack()
    }
}
