package io.legado.app.ui.dual

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.text.format.DateUtils
import android.view.KeyEvent
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import io.legado.app.R
import io.legado.app.base.BaseActivity
import io.legado.app.constant.AppLog
import io.legado.app.constant.PreferKey
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookGroup
import io.legado.app.databinding.ActivityDualHomeBinding
import io.legado.app.help.book.isAudio
import io.legado.app.help.book.isImage
import io.legado.app.help.book.isLocal
import io.legado.app.help.book.simulatedTotalChapterNum
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.LocalConfig
import io.legado.app.lib.theme.accentColor
import io.legado.app.model.BookCover
import io.legado.app.ui.book.info.BookInfoActivity
import io.legado.app.ui.book.read.ReadBookActivity
import io.legado.app.ui.main.MainActivity
import io.legado.app.ui.main.MainViewModel
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.viewbindingdelegate.viewBinding
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * 双屏主页（上屏）：显示当前选中书籍的封面、阅读时间、阅读进度。
 * 下屏由 [DualShelfPresentation] 显示简洁网格书架。
 *
 * 上屏不承载原来的探索/订阅/我的页面；按 Start 或点“完整界面”可以打开原版主界面。
 * 双屏首页绕过了 MainActivity，所以这里要补上它的全局启动流程（见 [DualHomeStartup]）。
 */
class DualHomeActivity : BaseActivity<ActivityDualHomeBinding>() {

    override val binding by viewBinding(ActivityDualHomeBinding::inflate)
    private val mainViewModel by viewModels<MainViewModel>()

    private var books: List<Book> = emptyList()
    private var selectedUrl: String? = null
    private var shelf: DualShelfPresentation? = null
    private var readTimeJob: Job? = null
    private var booksFlowStarted = false

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        val accent = ColorStateList.valueOf(accentColor)
        binding.pbProgress.progressTintList = accent
        binding.btnContinue.backgroundTintList = accent
        binding.btnEmptyFull.backgroundTintList = accent
        binding.btnContinue.setOnClickListener {
            selectedBook()?.let { openBook(it) }
        }
        binding.btnInfo.setOnClickListener {
            selectedBook()?.let { openBookInfo(it) }
        }
        binding.btnFull.setOnClickListener { openFullUi() }
        binding.btnEmptyFull.setOnClickListener { openFullUi() }

        startAppStartup(savedInstanceState)
    }

    /**
     * 与 MainActivity.onPostCreate 等价的全局启动流程。
     * 隐私协议必须先完成，之后才能加载书架/封面。
     */
    private fun startAppStartup(savedInstanceState: Bundle?) {
        lifecycleScope.launch {
            if (!DualHomeStartup.privacyPolicy(this@DualHomeActivity)) return@launch
            startBooksFlow()
            DualHomeStartup.upVersion(this@DualHomeActivity)
            DualHomeStartup.setLocalPassword(this@DualHomeActivity)
            DualHomeStartup.notifyAppCrash(this@DualHomeActivity)
            DualHomeStartup.backupSync(this@DualHomeActivity, mainViewModel)

            val isAutoRefreshedBook =
                savedInstanceState?.getBoolean("isAutoRefreshedBook") ?: false
            if (AppConfig.autoRefreshBook && !isAutoRefreshedBook) {
                mainViewModel.upAllBookToc()
            }
            mainViewModel.postLoad()

            // 原来 WelcomeActivity 会直接启动阅读页；双屏下等隐私等启动流程完成后再打开
            if (savedInstanceState == null && getPrefBoolean(PreferKey.defaultToRead)) {
                appDb.bookDao.lastReadBook?.let { book ->
                    if (isDualShelfBook(book)) openBook(book)
                }
            }
        }
    }

    private fun startBooksFlow() {
        if (booksFlowStarted) return
        booksFlowStarted = true
        lifecycleScope.launch {
            appDb.bookDao.flowByGroup(BookGroup.IdAll)
                .catch { AppLog.put("双屏书架加载失败", it) }
                .collect { list ->
                    books = list.filter(::isDualShelfBook)
                    ensureSelection()
                    shelf?.submitBooks(books, selectedUrl)
                    render()
                }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (AppConfig.autoRefreshBook) {
            outState.putBoolean("isAutoRefreshedBook", true)
        }
    }

    override fun onResume() {
        super.onResume()
        // 如果隐私协议是在“完整界面”里同意的，回到双屏主页后补启动书架加载
        if (LocalConfig.privacyPolicyOk && !booksFlowStarted) {
            startBooksFlow()
        }
        ensureSelection()
        showShelf()
        render()
    }

    override fun onPause() {
        dismissShelf()
        super.onPause()
    }

    override fun onDestroy() {
        readTimeJob?.cancel()
        dismissShelf()
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // 上屏获得焦点时，手柄也交给下屏书架处理。
        val presentation = shelf
        if (presentation != null) {
            return presentation.handleKey(event) || super.dispatchKeyEvent(event)
        }
        // 下屏不可用时也要能操作，避免困在双屏主页里。
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    val book = selectedBook()
                    if (book != null) openBook(book) else openFullUi()
                }

                KeyEvent.KEYCODE_BUTTON_X -> selectedBook()?.let { openBookInfo(it) }
                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_MENU -> openFullUi()

                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BACK -> finish()
                else -> return super.dispatchKeyEvent(event)
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun selectedBook(): Book? {
        val url = selectedUrl ?: return null
        return books.firstOrNull { it.bookUrl == url }
    }

    /**
     * 双屏下屏只放文字书；音频/漫画仍可在“完整界面”里打开。
     */
    private fun isDualShelfBook(book: Book): Boolean {
        if (book.isAudio) return false
        if (!book.isLocal && book.isImage && AppConfig.showMangaUi) return false
        return true
    }

    private fun ensureSelection() {
        if (books.isEmpty()) {
            selectedUrl = null
            return
        }
        if (selectedUrl == null || books.none { it.bookUrl == selectedUrl }) {
            selectedUrl = books.first().bookUrl
        }
    }

    private fun showShelf() {
        val existing = shelf
        if (existing != null) {
            if (existing.isShowing) {
                existing.submitBooks(books, selectedUrl)
                return
            }
            shelf = null
        }
        // 如果任务被移到下屏，书架要出现在另一块屏，避免盖住上屏内容
        val other = DualScreenHelper.otherDisplay(this) ?: return
        val created = try {
            DualShelfPresentation(this, other)
        } catch (e: Exception) {
            AppLog.put("创建下屏书架失败", e)
            return
        }
        created.setOnDismissListener {
            if (shelf === created) shelf = null
        }
        try {
            created.show()
        } catch (e: Exception) {
            kotlin.runCatching { created.dismiss() }
            AppLog.put("打开下屏书架失败", e)
            return
        }
        shelf = created
        created.submitBooks(books, selectedUrl)
    }

    private fun dismissShelf() {
        val presentation = shelf ?: return
        shelf = null
        try {
            presentation.dismiss()
        } catch (e: Exception) {
            AppLog.put("关闭下屏书架失败", e)
        }
    }

    private fun render() {
        val book = selectedBook()
        if (book == null) {
            readTimeJob?.cancel()
            binding.clContent.visibility = View.GONE
            binding.llEmpty.visibility = View.VISIBLE
            binding.ivBackground.setImageDrawable(null)
            return
        }
        binding.clContent.visibility = View.VISIBLE
        binding.llEmpty.visibility = View.GONE

        binding.tvTitle.text = book.name
        binding.tvAuthor.text = book.author
        binding.tvAuthor.visibility = if (book.author.isBlank()) View.GONE else View.VISIBLE

        // 新书的 durChapterTime 默认是加入书架的时间，不能据此判断“已开始阅读”。
        // 用已有的阅读进度字段判断；真正的阅读记录在 loadReadStats 里再补充。
        val hasProgress =
            book.durChapterIndex > 0 || !book.durChapterTitle.isNullOrBlank()
        if (hasProgress) {
            val lastRead = DateUtils.getRelativeTimeSpanString(
                book.durChapterTime,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            )
            binding.tvLastRead.text = getString(R.string.dual_last_read_format, lastRead)
        } else {
            binding.tvLastRead.text = getString(R.string.dual_not_started)
        }

        val total = book.simulatedTotalChapterNum()
        if (total > 0) {
            val current = (book.durChapterIndex + 1).coerceIn(1, total)
            val percent = if (hasProgress) {
                ((current * 100f) / total).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            binding.pbProgress.progress = percent
            binding.tvChapterProgress.visibility = View.VISIBLE
            binding.tvChapterProgress.text =
                getString(R.string.dual_chapter_progress_percent, current, total, percent)
        } else {
            binding.pbProgress.progress = 0
            binding.tvChapterProgress.visibility = View.GONE
        }

        val chapterTitle = book.durChapterTitle
        if (chapterTitle.isNullOrBlank()) {
            binding.tvChapterTitle.visibility = View.GONE
        } else {
            binding.tvChapterTitle.visibility = View.VISIBLE
            binding.tvChapterTitle.text = getString(R.string.dual_last_chapter_format, chapterTitle)
        }

        val cover = book.getDisplayCover()
        binding.ivCover.load(cover, book.name, book.author, false, book.origin)
        BookCover.loadBlur(this, cover, false, book.origin).into(binding.ivBackground)

        loadReadStats(book)
    }

    private fun loadReadStats(book: Book) {
        readTimeJob?.cancel()
        binding.tvReadTime.text = ""
        readTimeJob = lifecycleScope.launch {
            val (readTime, lastRead) = withContext(IO) {
                val time = appDb.readRecordDao.getReadTime(book.name) ?: 0L
                val last = appDb.readRecordDao.getLastReadTime(book.name) ?: 0L
                time to last
            }
            if (selectedBook()?.bookUrl != book.bookUrl) return@launch
            binding.tvReadTime.text =
                getString(R.string.dual_read_time_format, formatDuration(readTime))
            if (lastRead > 0) {
                val lastReadText = DateUtils.getRelativeTimeSpanString(
                    lastRead,
                    System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS,
                    DateUtils.FORMAT_ABBREV_RELATIVE
                )
                binding.tvLastRead.text = getString(R.string.dual_last_read_format, lastReadText)
            }
        }
    }

    private fun formatDuration(millis: Long): String {
        if (millis <= 0) return getString(R.string.dual_duration_seconds, 0)
        val totalSeconds = millis / 1000
        if (totalSeconds < 60) {
            return getString(R.string.dual_duration_seconds, totalSeconds)
        }
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        if (hours <= 0) return getString(R.string.dual_duration_minutes, minutes)
        return if (minutes == 0L) {
            getString(R.string.dual_duration_hours, hours)
        } else {
            getString(R.string.dual_duration_hours_minutes, hours, minutes)
        }
    }

    private fun openBook(book: Book) {
        selectedUrl = book.bookUrl
        shelf?.select(book.bookUrl)
        // 双屏书架已过滤为文字书；用普通 Intent，避免任务栈被 NEW_TASK 打乱
        startActivity(
            Intent(this, ReadBookActivity::class.java)
                .putExtra("bookUrl", book.bookUrl)
        )
    }

    private fun openBookInfo(book: Book) {
        startActivity(
            Intent(this, BookInfoActivity::class.java)
                .putExtra("name", book.name)
                .putExtra("author", book.author)
        )
    }

    private fun openFullUi() {
        startActivity(Intent(this, MainActivity::class.java))
    }

    // ---- 下屏书架回调 ----

    fun onShelfBookSelected(book: Book) {
        if (selectedUrl == book.bookUrl) return
        selectedUrl = book.bookUrl
        render()
    }

    fun onShelfBookActivated(book: Book) {
        openBook(book)
    }

    fun onShelfBookInfo(book: Book) {
        openBookInfo(book)
    }

    fun onShelfOpenFullUi() {
        openFullUi()
    }

    fun onShelfBack() {
        finish()
    }
}
