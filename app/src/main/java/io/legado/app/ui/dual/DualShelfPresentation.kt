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
import androidx.recyclerview.widget.GridLayoutManager
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.databinding.ViewDualShelfBinding

/**
 * 下屏书架（Presentation）。
 *
 * 主 Activity 留在上屏；下屏用 Presentation 显示简洁封面网格。
 * 这个窗口和上屏都会把实体按键交给 [handleKey]，所以手柄无论焦点在哪块屏
 * 都能操作书架。触摸下屏时，点未选中的书是选中，再点一次（或按 A）打开。
 */
class DualShelfPresentation(
    private val host: DualHomeActivity,
    display: Display
) : Presentation(host, display, R.style.DualScreenPresentation) {

    private val binding = ViewDualShelfBinding.inflate(LayoutInflater.from(context))

    private var books: List<Book> = emptyList()
    private var selectedUrl: String? = null

    private val adapter = DualShelfAdapter(
        onBookClick = { book ->
            if (book.bookUrl == selectedUrl) {
                host.onShelfBookActivated(book)
            } else {
                select(book.bookUrl)
                host.onShelfBookSelected(book)
            }
        },
        onBookLongClick = { book -> host.onShelfBookInfo(book) }
    )

    init {
        setCancelable(false)
        setCanceledOnTouchOutside(false)
        setContentView(binding.root)
        binding.rvShelf.itemAnimator = null
        binding.rvShelf.layoutManager = GridLayoutManager(context, gridSpanCount(display))
        binding.rvShelf.adapter = adapter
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

    private fun gridSpanCount(display: Display): Int {
        val mode = display.mode
        val rotated = display.rotation == android.view.Surface.ROTATION_90 ||
            display.rotation == android.view.Surface.ROTATION_270
        val widthPx = if (rotated) mode.physicalHeight else mode.physicalWidth
        val density = context.resources.displayMetrics.density
        return (widthPx / (96f * density)).toInt().coerceAtLeast(3)
    }

    fun submitBooks(books: List<Book>, selectedUrl: String?) {
        this.books = books
        this.selectedUrl = selectedUrl?.takeIf { url -> books.any { it.bookUrl == url } }
        adapter.submit(books, this.selectedUrl)
        binding.tvShelfCount.text = context.getString(R.string.dual_shelf_count, books.size)
        val empty = books.isEmpty()
        binding.rvShelf.visibility = if (empty) View.INVISIBLE else View.VISIBLE
        binding.tvShelfEmpty.visibility = if (empty) View.VISIBLE else View.GONE
        if (!empty) scrollToSelected()
    }

    fun select(url: String?) {
        if (url == selectedUrl) return
        selectedUrl = url?.takeIf { u -> books.any { it.bookUrl == u } }
        adapter.setSelected(selectedUrl)
        scrollToSelected()
    }

    private fun selectedBook(): Book? {
        val index = adapter.indexOf(selectedUrl)
        return if (index >= 0) books.getOrNull(index) else null
    }

    private fun scrollToSelected() {
        val position = adapter.indexOf(selectedUrl)
        if (position < 0) return
        val layoutManager = binding.rvShelf.layoutManager as? GridLayoutManager ?: return
        val first = layoutManager.findFirstVisibleItemPosition()
        val last = layoutManager.findLastVisibleItemPosition()
        if (position < first || position > last) {
            binding.rvShelf.scrollToPosition(position)
        }
    }

    private fun moveSelection(keyCode: Int) {
        if (books.isEmpty()) return
        val columns = (binding.rvShelf.layoutManager as? GridLayoutManager)?.spanCount ?: 1
        val current = adapter.indexOf(selectedUrl).let { if (it >= 0) it else 0 }
        val next = when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> current - 1
            KeyEvent.KEYCODE_DPAD_RIGHT -> current + 1
            KeyEvent.KEYCODE_DPAD_UP -> current - columns
            KeyEvent.KEYCODE_DPAD_DOWN -> current + columns
            else -> current
        }.coerceIn(0, books.lastIndex)
        if (next == current) return
        val book = books[next]
        select(book.bookUrl)
        host.onShelfBookSelected(book)
    }

    /**
     * 处理上屏或下屏收到的实体按键。不认识的键返回 false，交给上层。
     */
    fun handleKey(event: KeyEvent): Boolean {
        val code = event.keyCode
        val down = event.action == KeyEvent.ACTION_DOWN

        when (code) {
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (down) moveSelection(code)
                return true
            }

            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (down && event.repeatCount == 0) {
                    val book = selectedBook()
                    if (book != null) {
                        host.onShelfBookActivated(book)
                    } else {
                        host.onShelfOpenFullUi()
                    }
                }
                return true
            }

            KeyEvent.KEYCODE_BUTTON_X -> {
                if (down && event.repeatCount == 0) {
                    selectedBook()?.let { host.onShelfBookInfo(it) }
                }
                return true
            }

            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_MENU -> {
                if (down && event.repeatCount == 0) host.onShelfOpenFullUi()
                return true
            }

            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BACK -> {
                if (down && event.repeatCount == 0) host.onShelfBack()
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
        host.onShelfBack()
    }
}
