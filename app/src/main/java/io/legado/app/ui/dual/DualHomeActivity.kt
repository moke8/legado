package io.legado.app.ui.dual

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.TextUtils
import android.text.format.DateUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.core.view.doOnLayout
import io.legado.app.R
import io.legado.app.ui.main.MainActivity
import io.legado.app.base.BaseActivity
import io.legado.app.constant.AppLog
import io.legado.app.constant.EventBus
import io.legado.app.constant.PreferKey
import io.legado.app.constant.BookType
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookSource
import io.legado.app.data.entities.BookSourcePart
import io.legado.app.data.entities.SearchBook
import io.legado.app.data.entities.RssSource
import io.legado.app.data.entities.RssArticle
import io.legado.app.data.entities.BookGroup
import io.legado.app.databinding.ActivityDualHomeBinding
import io.legado.app.databinding.ViewDualTopContextBinding
import io.legado.app.help.AppWebDav
import io.legado.app.help.book.addType
import io.legado.app.help.book.isAudio
import io.legado.app.help.book.isNotShelf
import io.legado.app.help.book.removeType
import io.legado.app.help.book.isLocal
import io.legado.app.help.book.simulatedTotalChapterNum
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.LocalConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.help.config.ThemeConfig
import io.legado.app.help.source.SourceSearchTypes
import io.legado.app.model.BookCover
import io.legado.app.ui.book.read.ReadBookActivity
import io.legado.app.ui.rss.article.ReadRecordDialog
import io.legado.app.ui.book.read.config.PaddingConfigDialog
import io.legado.app.ui.book.read.config.TipConfigDialog
import io.legado.app.ui.book.changesource.ChangeBookSourceDialog
import io.legado.app.ui.book.search.SearchActivity
import io.legado.app.ui.book.search.SearchScope
import io.legado.app.ui.login.SourceLoginActivity
import io.legado.app.ui.font.FontSelectDialog
import io.legado.app.ui.main.MainViewModel
import io.legado.app.ui.widget.dialog.VariableDialog
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.observeEvent
import io.legado.app.utils.postEvent
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.viewbindingdelegate.viewBinding
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 双屏主页（上屏）：书架/阅读时展示当前书籍详情，管理时展示阅读总览或模块概览，
 * 设置时展示阅读界面实时预览。下屏由 [DualShelfPresentation] 承接全部交互。
 */
class DualHomeActivity : BaseActivity<ActivityDualHomeBinding>(),
    FontSelectDialog.CallBack,
    ChangeBookSourceDialog.CallBack,
    VariableDialog.Callback {

    override val binding by viewBinding(ActivityDualHomeBinding::inflate)
    private val mainViewModel by viewModels<MainViewModel>()

    override fun initTheme() {
        // 双屏界面暂未做深色主题适配，先固定使用浅色资源。
        delegate.localNightMode = AppCompatDelegate.MODE_NIGHT_NO
        super.initTheme()
    }

    private enum class TopMode { BOOK, EDIT, DASHBOARD, DISCOVER, MODULE, PREVIEW, EXPLORE }

    private data class DashboardData(
        val bookCount: Int,
        val groupCount: Int,
        val totalRead: Long,
        val weekRead: Long,
        val streak: Int,
        val dailyMinutes: IntArray,
        val topName: String,
        val topAuthor: String,
        val topRead: Long,
        val topBook: Book?
    )

    private data class ModuleTopData(
        val title: String,
        val desc: String,
        val iconRes: Int,
        val color: Int,
        val stat1Label: String,
        val stat1Value: String,
        val stat2Label: String,
        val stat2Value: String,
        val stat3Label: String,
        val stat3Value: String,
        val preview: String
    )

    private data class DiscoverTypeStat(
        val label: String,
        val count: Int,
        val percent: Int,
        val color: Int
    )

    private data class DiscoverTopSource(
        val name: String,
        val count: Int,
        val percent: Int
    )

    private data class DiscoverBarRow(
        val label: String,
        val value: String,
        val percent: Int,
        val color: Int
    )

    private data class DiscoverStatsData(
        val totalSources: Int,
        val enabledSources: Int,
        val invalidSources: Int,
        val invalidPercent: Int,
        val discoverableSources: Int,
        val exploreFlaggedSources: Int,
        val exploreMissingUrlSources: Int,
        val usedSourceCount: Int,
        val onlineBookCount: Int,
        val types: List<DiscoverTypeStat>,
        val topSources: List<DiscoverTopSource>,
        val topSharePercent: Int,
        val loginSources: List<String>
    )

    private var books: List<Book> = emptyList()
    private var groups: List<BookGroup> = emptyList()
    private var selectedUrl: String? = null
    private var shelf: DualShelfPresentation? = null
    private var screenshotCapturing = false
    private val shelfHost by lazy { HomeShelfHost(this) }
    private var upperSecondary: DualShelfPresentation? = null
    private var upperSecondaryActive = false
    private var readTimeJob: Job? = null
    private var keepShelfOnPause = false
    private var pendingShelfNavigation: DualShelfNavigationState? = null
    private var booksFlowStarted = false
    private var groupsFlowStarted = false

    private var topBinding: ViewDualTopContextBinding? = null
    private var topMode = TopMode.BOOK
    private var explorePreviewBook: SearchBook? = null
    private var topModule: String? = null
    private var topRequestId = 0
    private var lastDiscoverStats: DiscoverStatsData? = null
    private var discoverTopBindToken = 0
    private var lastDiscoverRootWidth = 0
    private var lastDiscoverRootHeight = 0
    private var lastShelfError: String? = null
    private var dualScreenMonitor: DualScreenHelper.Monitor? = null
    private var leavingForSingleScreen = false
    private val displayRefreshRunnable = Runnable { refreshDisplays() }
    private var editDraftName = ""
    private var editDraftAuthor = ""
    private var editDraftCover: String? = null
    private var discoverLoginBindToken = 0
    private var changeSourceTarget: Book? = null

    // 系统文件选择器返回时，下屏 Presentation 会因 onPause 已被关闭；
    // 先暂存结果，等 onResume 重建下屏并恢复当前页面后再交给它。
    private var pendingImportUris: List<Uri>? = null
    private var topCoverKey: String? = null
    private var topBackgroundKey: String? = null

    private val importPicker = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (!uris.isNullOrEmpty()) {
            pendingImportUris = uris
            deliverPendingImport()
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        if (savedInstanceState == null) {
            DualShelfNavigationMemory.pending = null
        }
        hideSystemBars()
        val accent = ColorStateList.valueOf(DualTheme.ACCENT)
        binding.pbProgress.progressTintList = accent
        binding.btnContinue.backgroundTintList = accent
        binding.btnContinue.setOnClickListener {
            selectedBook()?.let { openBook(it) }
        }
        binding.btnInfo.setOnClickListener {
            shelf?.openBookEditFromHost()
        }
        topBinding = ViewDualTopContextBinding.inflate(layoutInflater, binding.flContext, false)
        binding.flContext.addView(topBinding!!.root)
        topBinding!!.root.addOnLayoutChangeListener { _, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
            if (topMode == TopMode.DISCOVER &&
                (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop)
            ) {
                fitDiscoverGroupHeight()
            }
        }
        observeEvent<ArrayList<Int>>(EventBus.UP_CONFIG) {
            if (topMode == TopMode.PREVIEW) renderTopPreview()
            shelf?.restorePageAfterConfigChanged()
        }
        observeEvent<Triple<Int, Int, Int>>(EventBus.CHECK_SOURCE_PROGRESS) { (done, total, failed) ->
            shelf?.onCheckSourceProgress(done, total, failed)
            upperSecondary?.onCheckSourceProgress(done, total, failed)
        }
        observeEvent<Int>(EventBus.CHECK_SOURCE_DONE) {
            shelf?.onCheckSourceFinished()
            upperSecondary?.onCheckSourceFinished()
            if (topMode == TopMode.DISCOVER) loadDiscoverStats()
        }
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
            startGroupsFlow()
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
                    shelf?.submitBooks(books, selectedUrl, groups)
                    render()
                    if (topMode == TopMode.DISCOVER) loadDiscoverStats()
                }
        }
    }

    private fun startGroupsFlow() {
        if (groupsFlowStarted) return
        groupsFlowStarted = true
        lifecycleScope.launch {
            appDb.bookGroupDao.flowAll()
                .catch { AppLog.put("双屏分组加载失败", it) }
                .collect { list ->
                    groups = list
                    shelf?.submitBooks(books, selectedUrl, groups)
                    if (topMode == TopMode.MODULE && topModule == "groups") {
                        loadModuleContext("groups")
                    }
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
        hideSystemBars()
        startDisplayMonitor()
        if (DualScreenHelper.otherDisplay(this) == null) {
            leaveForSingleScreen()
            return
        }
        if (LocalConfig.privacyPolicyOk) {
            if (!booksFlowStarted) startBooksFlow()
            if (!groupsFlowStarted) startGroupsFlow()
        }
        val returningFromRead = keepShelfOnPause
        keepShelfOnPause = false
        if (!returningFromRead && !upperSecondaryActive) {
            ensureSelection()
            topMode = TopMode.BOOK
            binding.flContext.visibility = View.GONE
        }
        showShelf()
        val pendingNavigation = pendingShelfNavigation ?: DualShelfNavigationMemory.pending
        pendingShelfNavigation = null
        DualShelfNavigationMemory.pending = null
        if (pendingNavigation != null &&
            (shelf?.currentPageName() != pendingNavigation.pageName ||
                pendingNavigation.searchState != null)
        ) {
            shelf?.restoreNavigationState(pendingNavigation)
        }
        render()
        deliverPendingImport()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    override fun onPause() {
        stopDisplayMonitor()
        // 普通切到后台/桌面时保留下上屏二级页面，返回后继续原来的浏览状态；
        // 进入阅读时仍按原逻辑关闭，避免遮挡阅读界面。
        if (keepShelfOnPause) {
            closeUpperSecondary()
        }
        // 保存下屏发现页状态，宿主暂停后 Presentation 被回收也能恢复。
        val navigation = shelf?.captureNavigationState()
        if (navigation != null) pendingShelfNavigation = navigation
        DualShelfNavigationMemory.pending = pendingShelfNavigation
        // 进入阅读时先把书架保留到 onStop，等阅读面板显示后再撤掉，
        // 避免下屏在两个 Activity 切换的间隙露出桌面。
        if (!keepShelfOnPause) {
            dismissShelf()
        }
        super.onPause()
    }

    override fun onStop() {
        // 阅读面板已在 ReadBookActivity.onResume 中显示，此时再撤掉旧书架。
        if (keepShelfOnPause) {
            closeUpperSecondary()
        }
        dismissShelf()
        super.onStop()
    }

    override fun onDestroy() {
        stopDisplayMonitor()
        readTimeJob?.cancel()
        closeUpperSecondary()
        dismissShelf()
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (shelf?.isScreenshotResultShowing() == true) {
            return shelf?.handleKey(event) ?: super.dispatchKeyEvent(event)
        }
        if (shelf?.isUpdateDialogShowing() == true) {
            return shelf?.handleKey(event) ?: super.dispatchKeyEvent(event)
        }
        if (shelf?.isCoverPickerShowing() == true) {
            return shelf?.handleKey(event) ?: super.dispatchKeyEvent(event)
        }
        if (isLocalScreenshotShowing()) {
            return handleLocalScreenshotKey(event)
        }
        if (event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0 &&
            event.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT
        ) {
            startDualScreenshot()
            return true
        }
        if (upperSecondaryActive) {
            return upperSecondary?.handleKey(event) ?: super.dispatchKeyEvent(event)
        }
        val presentation = shelf
        if (presentation != null) {
            return presentation.handleKey(event) || super.dispatchKeyEvent(event)
        }
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    selectedBook()?.let { openBook(it) }
                }

                KeyEvent.KEYCODE_BUTTON_X -> shelf?.openBookEditFromHost()
                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_MENU -> {
                    // 下屏初始化失败时，Start 重试创建；失败原因已经以 Toast 提示。
                    if (shelf == null) {
                        showShelf()
                    }
                    if (shelf != null) {
                        shelf?.handleKey(event)
                    }
                }

                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BACK -> finish()
                else -> return super.dispatchKeyEvent(event)
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    fun onShelfChangeSource(book: Book) {
        showChangeSourceDialog(book)
    }

    private fun showChangeSourceDialog(book: Book) {
        if (book.isLocal) return
        changeSourceTarget = book
        showDialogFragment(ChangeBookSourceDialog(book.name, book.author))
    }

    private fun bookSourceLabel(book: Book): String {
        if (book.isLocal) {
            return getString(R.string.origin_format, getString(R.string.local))
        }
        return sourceLabel(book.originName, book.origin)
    }

    private fun sourceLabel(originName: String?, origin: String?): String {
        val source = originName?.takeIf { it.isNotBlank() }
            ?: origin?.takeIf { it.isNotBlank() }
            ?: getString(R.string.dual_book_source_empty)
        return getString(R.string.origin_format, source)
    }

    override val oldBook: Book?
        get() = changeSourceTarget ?: selectedBook()

    override fun changeTo(source: BookSource, book: Book, toc: List<BookChapter>) {
        val old = changeSourceTarget ?: selectedBook() ?: return
        changeSourceTarget = null
        val oldUrl = old.bookUrl
        val wasShelf = !old.isNotShelf
        lifecycleScope.launch {
            withContext(IO) {
                if (toc.isNotEmpty()) {
                    old.migrateTo(book, toc)
                    appDb.bookChapterDao.insert(*toc.toTypedArray())
                }
                book.origin = source.bookSourceUrl
                book.originName = source.bookSourceName
                if (wasShelf) {
                    book.removeType(BookType.updateError)
                    book.removeType(BookType.notShelf)
                } else {
                    book.addType(BookType.notShelf)
                }
                old.delete()
                appDb.bookDao.insert(book)
            }
            if (wasShelf) {
                books = books.map { if (it.bookUrl == oldUrl) book else it }
            }
            selectedUrl = book.bookUrl
            closeUpperSecondary()
            shelf?.submitBooks(books, selectedUrl, groups)
            render()
            postEvent(EventBus.SOURCE_CHANGED, book.bookUrl)
        }
    }

    private fun selectedBook(): Book? {
        val url = selectedUrl ?: return null
        return books.firstOrNull { it.bookUrl == url }
    }

    private fun isDualShelfBook(book: Book): Boolean {
        // 双屏阅读同时支持文字书和图片/漫画书，类型判断沿用 Book.isImage。
        return !book.isAudio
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

    fun isUpperSecondaryActive(): Boolean = upperSecondaryActive

    fun handleUpperSecondaryKey(event: KeyEvent): Boolean {
        if (!upperSecondaryActive) return false
        return upperSecondary?.handleKey(event) ?: false
    }

    private fun ensureUpperSecondary(): DualShelfPresentation? {
        upperSecondary?.let { return it }
        @Suppress("DEPRECATION")
        val display = windowManager.defaultDisplay
        return try {
            val created = DualShelfPresentation(shelfHost, display, embeddedUpper = true)
            val root = created.takeEmbeddedRoot()
            binding.flSecondary.addView(root)
            upperSecondary = created
            created
        } catch (e: Exception) {
            AppLog.put("创建上屏二级页面失败", e)
            toastShelfError("${e.javaClass.simpleName}: ${e.localizedMessage ?: ""}")
            null
        }
    }

    private fun showUpperSecondary(secondary: DualShelfPresentation) {
        upperSecondaryActive = true
        binding.flSecondary.visibility = View.VISIBLE
        binding.flSecondary.bringToFront()
        setUpperBackdropBlur(true)
        binding.tvUpperHints.visibility = View.GONE
        secondary.bindUpperHost()
    }

    private fun setUpperBackdropBlur(enabled: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val targets = listOf(
            binding.ivBackground, binding.vwScrim, binding.clContent,
            binding.llEmpty, binding.flContext
        )
        if (enabled) {
            val radius = 18f * resources.displayMetrics.density
            targets.forEach {
                it.setRenderEffect(
                    RenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
                )
            }
        } else {
            targets.forEach { it.setRenderEffect(null) }
        }
    }

    fun onShelfOpenExternalUrl(url: String) {
        closeUpperSecondary()
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            toastOnUi(getString(R.string.dual_open_url_failed))
        }
    }

    fun onShelfOpenBookInfo(book: Book) {
        val secondary = ensureUpperSecondary() ?: return
        secondary.submitBooks(books, selectedUrl, groups)
        showUpperSecondary(secondary)
        secondary.openEmbeddedBookInfo(book)
    }

    fun onShelfScreenshotRequested() {
        startDualScreenshot()
    }

    fun startDualScreenshot() {
        if (screenshotCapturing) return
        val lower = shelf
        if (lower == null || !lower.isShowing) {
            startLocalScreenshot()
            return
        }
        if (lower.isScreenshotResultShowing()) return
        screenshotCapturing = true
        DualScreenshotController.capture(
            activity = this,
            upperWindow = window,
            lowerWindow = lower.window,
            onCaptured = { bitmap ->
                DualScreenshotController.saveToGallery(this, bitmap) { uri, savedToGallery ->
                    screenshotCapturing = false
                    if (isFinishing || isDestroyed || !lower.isShowing) return@saveToGallery
                    lower.showScreenshotResult(
                        bitmap,
                        uri,
                        savedToGallery,
                        onShare = { DualScreenshotController.share(this@DualHomeActivity, uri) },
                        onRetake = {
                            lower.hideScreenshotResult()
                            window.decorView.postDelayed({
                                if (!isFinishing && !isDestroyed) startDualScreenshot()
                            }, 180)
                        }
                    )
                }
            },
            onError = {
                screenshotCapturing = false
                toastOnUi("截屏失败，请重试")
            }
        )
    }

    fun onShelfOpenRssArticle(source: RssSource, sortName: String, article: RssArticle) {
        val secondary = ensureUpperSecondary() ?: return
        secondary.submitBooks(books, selectedUrl, groups)
        showUpperSecondary(secondary)
        secondary.openEmbeddedRssArticle(source, sortName, article)
    }

    fun showUpperChooser(
        title: String,
        summary: String,
        rows: List<DualRowAdapter.DualRowItem>,
        onBack: (() -> Unit)? = null,
        onPick: (String) -> Unit
    ) {
        val hadContent = upperSecondaryActive
        val secondary = ensureUpperSecondary() ?: return
        showUpperSecondary(secondary)
        secondary.showHostModalChooser(title, summary, rows, hadContent, onBack, onPick)
    }

    fun openUpperSecondary(pageKey: String) {
        val secondary = ensureUpperSecondary() ?: return
        secondary.submitBooks(books, selectedUrl, groups)
        if (!secondary.openEmbeddedPage(pageKey)) return
        showUpperSecondary(secondary)
    }

    fun onShelfOpenBookEdit(book: Book) {
        val secondary = ensureUpperSecondary() ?: return
        secondary.submitBooks(books, selectedUrl, groups)
        secondary.openEmbeddedBookEdit(book)
        showUpperSecondary(secondary)
    }

    fun onShelfRequestGroupPicker(ids: Set<String>) {
        if (groups.none { it.groupId > 0 }) {
            toastOnUi(R.string.dual_no_groups)
            return
        }
        val secondary = ensureUpperSecondary() ?: return
        secondary.submitBooks(books, selectedUrl, groups)
        showUpperSecondary(secondary)
        secondary.openEmbeddedGroupPicker(ids)
    }

    fun onShelfRequestRemoveSelected(ids: Set<String>) {
        val secondary = ensureUpperSecondary() ?: return
        secondary.submitBooks(books, selectedUrl, groups)
        showUpperSecondary(secondary)
        secondary.openEmbeddedRemoveConfirm(ids)
    }

    fun onShelfRequestBookMenu(book: Book) {
        val secondary = ensureUpperSecondary() ?: return
        secondary.submitBooks(books, selectedUrl, groups)
        showUpperSecondary(secondary)
        secondary.openEmbeddedBookMenu(book)
    }

    fun onShelfOpenSourceLogin(sourceUrl: String, type: String = "bookSource") {
        closeUpperSecondary()
        startActivity(
            Intent(this, SourceLoginActivity::class.java).apply {
                putExtra("type", type)
                putExtra("key", sourceUrl)
            }
        )
    }

    fun onShelfShowRssSourceVariable(sourceUrl: String) {
        closeUpperSecondary()
        lifecycleScope.launch {
            val data = withContext(IO) {
                appDb.rssSourceDao.getByKey(sourceUrl)?.let { source ->
                    Triple(
                        source.getDisplayVariableComment(
                            "源变量可在js中通过source.getVariable()获取"
                        ),
                        source.getVariable(),
                        source.sourceName
                    )
                }
            } ?: return@launch
            showDialogFragment(
                VariableDialog(
                    getString(R.string.set_source_variable),
                    sourceUrl,
                    data.second,
                    data.first
                )
            )
        }
    }

    fun onShelfShowRssReadRecords() {
        closeUpperSecondary()
        showDialogFragment<ReadRecordDialog>()
    }

    override fun setVariable(key: String, variable: String?) {
        lifecycleScope.launch {
            withContext(IO) {
                appDb.rssSourceDao.getByKey(key)?.let { source ->
                    source.setVariable(variable)
                    appDb.rssSourceDao.update(source)
                }
            }
            toastOnUi(R.string.dual_saved)
            shelf?.refreshCurrentRssSource()
        }
    }

    fun onShelfOpenSourceSearch(source: BookSourcePart) {
        closeUpperSecondary()
        startActivity(
            Intent(this, SearchActivity::class.java).apply {
                putExtra("searchScope", SearchScope(source).toString())
            }
        )
    }

    fun onUpperBookMenuMulti() {
        closeUpperSecondary()
        shelf?.enterMultiMode()
        shelf?.refreshTopContext()
    }

    fun onShelfRequestMultiMenu(ids: Set<String>, allSelected: Boolean) {
        val secondary = ensureUpperSecondary() ?: return
        secondary.submitBooks(books, selectedUrl, groups)
        showUpperSecondary(secondary)
        secondary.openEmbeddedMultiMenu(ids, allSelected)
    }

    fun onUpperMultiSelectAll() {
        closeUpperSecondary()
        shelf?.toggleSelectAllExternal()
        shelf?.refreshTopContext()
    }

    fun onUpperGroupActionFinished() {
        closeUpperSecondary()
        shelf?.exitMultiMode()
        shelf?.refreshTopContext()
    }

    fun onUpperSecondaryClosed() {
        closeUpperSecondary()
        shelf?.refreshTopContext()
    }

    private fun closeUpperSecondary() {
        upperSecondaryActive = false
        binding.flSecondary.visibility = View.GONE
        setUpperBackdropBlur(false)
        binding.tvUpperHints.visibility =
            if (topMode == TopMode.EXPLORE) View.VISIBLE else View.GONE
    }

    private fun startDisplayMonitor() {
        stopDisplayMonitor()
        dualScreenMonitor = DualScreenHelper.Monitor(this) {
            binding.root.removeCallbacks(displayRefreshRunnable)
            binding.root.postDelayed(displayRefreshRunnable, 80L)
        }.also { it.start() }
    }

    private fun stopDisplayMonitor() {
        dualScreenMonitor?.stop()
        dualScreenMonitor = null
        binding.root.removeCallbacks(displayRefreshRunnable)
    }

    private fun refreshDisplays() {
        if (isFinishing || isDestroyed) return
        if (DualScreenHelper.otherDisplay(this) == null) {
            leaveForSingleScreen()
        } else {
            showShelf()
        }
    }

    private fun leaveForSingleScreen() {
        if (leavingForSingleScreen || isFinishing || isDestroyed) return
        leavingForSingleScreen = true
        dismissShelf()
        startActivity(
            Intent(this, MainActivity::class.java)
                .putExtra(DualScreenHelper.EXTRA_WAIT_FOR_DUAL, true)
        )
        finish()
    }

    private fun showShelf() {
        val other = DualScreenHelper.otherDisplay(this)
        if (other == null) {
            dismissShelf()
            lastShelfError = "未找到副屏显示"
            return
        }
        val existing = shelf
        if (existing != null) {
            if (existing.isShowing && existing.display?.displayId == other.displayId) {
                existing.submitBooks(books, selectedUrl, groups)
                return
            }
            dismissShelf()
        }
        val created = try {
            DualShelfPresentation(shelfHost, other)
        } catch (e: Exception) {
            AppLog.put("创建下屏书架失败", e)
            lastShelfError = "${e.javaClass.simpleName}: ${e.localizedMessage ?: ""}"
            toastShelfError(lastShelfError)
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
            lastShelfError = "${e.javaClass.simpleName}: ${e.localizedMessage ?: ""}"
            toastShelfError(lastShelfError)
            return
        }
        lastShelfError = null
        shelf = created
        created.submitBooks(books, selectedUrl, groups)
    }

    private fun toastShelfError(detail: String?) {
        val message = getString(
            R.string.dual_shelf_create_failed,
            detail ?: getString(R.string.dual_loading)
        )
        toastOnUi(message)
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
        if (topMode == TopMode.EXPLORE) {
            val preview = explorePreviewBook
            if (preview != null) {
                renderExploreBook(preview)
            } else {
                topMode = TopMode.BOOK
                render()
            }
            return
        }
        if (topMode == TopMode.DASHBOARD ||
            topMode == TopMode.DISCOVER ||
            topMode == TopMode.MODULE ||
            topMode == TopMode.PREVIEW
        ) {
            return
        }
        val book = selectedBook()
        if (book == null) {
            readTimeJob?.cancel()
            binding.clContent.visibility = View.GONE
            binding.llEmpty.visibility = View.VISIBLE
            binding.ivBackground.setImageDrawable(null)
            binding.ivBackground.setBackgroundColor(Color.TRANSPARENT)
            topCoverKey = null
            topBackgroundKey = null
            binding.tvUpperHints.visibility = View.GONE
            return
        }
        binding.flContext.visibility = View.GONE
        binding.clContent.visibility = View.VISIBLE
        binding.llEmpty.visibility = View.GONE
        renderBook(book)
    }

    private fun renderBook(book: Book) {
        val editMode = topMode == TopMode.EDIT
        val intro = book.intro.orEmpty()
        binding.tvDescription.text = intro
        binding.tvDescription.visibility = if (intro.isBlank()) View.GONE else View.VISIBLE
        binding.tvReadTime.visibility = View.VISIBLE
        binding.tvLastRead.visibility = View.VISIBLE
        binding.tvProgressLabel.visibility = View.VISIBLE
        binding.pbProgress.visibility = View.VISIBLE
        binding.btnContinue.visibility = View.GONE
        binding.btnInfo.visibility = View.GONE
        binding.tvHints.visibility = View.GONE
        binding.tvUpperHints.text = getString(R.string.dual_home_key_hints)
        binding.tvUpperHints.visibility = if (editMode) View.GONE else View.VISIBLE
        binding.tvTitle.text = if (editMode) editDraftName.ifBlank { book.name } else book.name
        binding.tvAuthor.text = if (editMode) editDraftAuthor else book.author
        binding.tvAuthor.visibility =
            if (binding.tvAuthor.text.isNullOrBlank()) View.GONE else View.VISIBLE
        binding.tvSource.text = bookSourceLabel(book)
        binding.tvSource.visibility = View.VISIBLE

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

        val displayCover = if (editMode) {
            editDraftCover ?: book.getDisplayCover()
        } else {
            book.getDisplayCover()
        }
        loadTopCover(displayCover, book.name, book.author, book.origin)

        loadReadStats(book)
    }

    fun onShelfShowExploreBookPreview(book: SearchBook?) {
        if (upperSecondaryActive) return
        if (book == null) {
            explorePreviewBook = null
            binding.tvUpperHints.visibility = View.GONE
            if (topMode == TopMode.EXPLORE) {
                topMode = TopMode.BOOK
                render()
            }
            return
        }
        explorePreviewBook = book
        topMode = TopMode.EXPLORE
        binding.flContext.visibility = View.GONE
        binding.tvUpperHints.visibility = View.VISIBLE
        render()
    }

    private fun renderExploreBook(book: SearchBook) {
        readTimeJob?.cancel()
        binding.flContext.visibility = View.GONE
        binding.clContent.visibility = View.VISIBLE
        binding.llEmpty.visibility = View.GONE
        binding.tvTitle.text = book.name
        binding.tvAuthor.text = book.author
        binding.tvAuthor.visibility = if (book.author.isBlank()) View.GONE else View.VISIBLE
        binding.tvSource.text = sourceLabel(book.originName, book.origin)
        binding.tvSource.visibility = View.VISIBLE
        val intro = book.intro.orEmpty()
        binding.tvDescription.text = intro
        binding.tvDescription.visibility = if (intro.isBlank()) View.GONE else View.VISIBLE
        binding.tvReadTime.visibility = View.GONE
        binding.tvLastRead.visibility = View.GONE
        binding.tvProgressLabel.visibility = View.GONE
        binding.pbProgress.visibility = View.GONE
        binding.tvChapterProgress.visibility = View.GONE
        binding.tvChapterTitle.visibility = View.GONE
        binding.btnContinue.visibility = View.GONE
        binding.btnInfo.visibility = View.GONE
        binding.tvHints.visibility = View.GONE
        binding.tvUpperHints.text = getString(R.string.dual_explore_key_hints)
        binding.tvUpperHints.visibility = View.VISIBLE
        loadTopCover(book.coverUrl, book.name, book.author, book.origin)
    }

    private fun loadTopCover(cover: String?, name: String, author: String, origin: String?) {
        val coverKey = listOf(cover.orEmpty(), name, author, origin.orEmpty())
            .joinToString("\u0000")
        if (coverKey != topCoverKey) {
            topCoverKey = coverKey
            binding.ivCover.load(cover, name, author, false, origin)
        }
        val backgroundKey = listOf(cover.orEmpty(), origin.orEmpty()).joinToString("\u0000")
        if (backgroundKey != topBackgroundKey) {
            topBackgroundKey = backgroundKey
            if (cover.isNullOrBlank() && !AppConfig.useDefaultCover) {
                // 纯文字自动封面没有图片，不能回退到默认浅色封面作背景，否则选中时会整块变白。
                binding.ivBackground.setImageDrawable(null)
                binding.ivBackground.setBackgroundColor(0xFF191928.toInt())
            } else {
                binding.ivBackground.setBackgroundColor(Color.TRANSPARENT)
                BookCover.loadBlur(this, cover, false, origin).into(binding.ivBackground)
            }
        }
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

    // ---- 上屏上下文：管理总览 / 模块概览 / 阅读预览 ----

    fun onShelfShowBookContext() {
        if (upperSecondaryActive) return
        explorePreviewBook = null
        topRequestId++
        topMode = TopMode.BOOK
        binding.flContext.visibility = View.GONE
        render()
    }

    fun onShelfShowBookEdit(name: String, author: String, coverUrl: String? = null) {
        if (upperSecondaryActive) return
        editDraftName = name
        editDraftAuthor = author
        editDraftCover = coverUrl
        topMode = TopMode.EDIT
        binding.flContext.visibility = View.GONE
        render()
    }

    fun onShelfShowReaderPreviewContext() {
        if (upperSecondaryActive) return
        explorePreviewBook = null
        topMode = TopMode.PREVIEW
        showContextOverlay()
        val top = topBinding ?: return
        top.dashboardGroup.visibility = View.GONE
        top.discoverGroup.visibility = View.GONE
        top.moduleGroup.visibility = View.GONE
        top.previewGroup.visibility = View.VISIBLE
        renderTopPreview()
    }

    fun onShelfRefreshReaderPreview() {
        if (topMode == TopMode.PREVIEW) {
            renderTopPreview()
        }
    }

    private fun renderTopPreview() {
        val top = topBinding ?: return
        val config = ReadBookConfig.config
        val dm = top.previewPaper.resources.displayMetrics
        top.previewPaper.background = config.curBgDrawable(
            dm.widthPixels.coerceAtLeast(1),
            dm.heightPixels.coerceAtLeast(1)
        )
        val textColor = config.curTextColor()
        val mutedColor = Color.argb(
            160, Color.red(textColor), Color.green(textColor), Color.blue(textColor)
        )
        // 设置页上屏只用固定预览文案，避免书籍简介过长把预览标志挤出屏幕。
        top.tvPreviewBook.text = getString(R.string.dual_top_preview_title)
        top.tvPreviewChapter.text = getString(R.string.dual_preview_chapter_title)
        top.tvPreviewBook.setTextColor(mutedColor)
        top.tvPreviewChapter.setTextColor(mutedColor)
        top.tvPreviewBody.setTextColor(textColor)
        top.tvPreviewBody.textSize = ReadBookConfig.textSize.toFloat()
        top.tvPreviewBody.letterSpacing = ReadBookConfig.letterSpacing
        top.tvPreviewBody.setLineSpacing(ReadBookConfig.lineSpacingExtra.toFloat(), 1f)
        val screenHeightDp = dm.heightPixels / dm.density
        val lineHeightDp = (ReadBookConfig.textSize *
            (dm.scaledDensity / dm.density) * 1.4f +
            ReadBookConfig.lineSpacingExtra.coerceAtLeast(0)).coerceAtLeast(1f)
        val availableHeightDp = (screenHeightDp - 150f).coerceAtLeast(60f)
        top.tvPreviewBody.maxLines = (availableHeightDp / lineHeightDp)
            .toInt()
            .coerceIn(3, 8)
        top.tvPreviewBody.ellipsize = TextUtils.TruncateAt.END
        top.tvPreviewBody.text = getString(R.string.dual_preview_text)
    }

    fun onShelfShowDashboardContext() {
        if (upperSecondaryActive) return
        explorePreviewBook = null
        topMode = TopMode.DASHBOARD
        showContextOverlay()
        val top = topBinding ?: return
        top.dashboardGroup.visibility = View.VISIBLE
        top.discoverGroup.visibility = View.GONE
        top.moduleGroup.visibility = View.GONE
        top.previewGroup.visibility = View.GONE
        loadDashboard()
    }

    fun onShelfShowModuleContext(module: String) {
        if (upperSecondaryActive) return
        if (module == "discover") {
            showDiscoverContext()
            return
        }
        explorePreviewBook = null
        topMode = TopMode.MODULE
        topModule = module
        showContextOverlay()
        val top = topBinding ?: return
        top.dashboardGroup.visibility = View.GONE
        top.discoverGroup.visibility = View.GONE
        top.moduleGroup.visibility = View.VISIBLE
        top.previewGroup.visibility = View.GONE
        loadModuleContext(module)
    }

    private fun showDiscoverContext() {
        explorePreviewBook = null
        topMode = TopMode.DISCOVER
        topModule = "discover"
        showContextOverlay()
        val top = topBinding ?: return
        top.dashboardGroup.visibility = View.GONE
        top.discoverGroup.visibility = View.VISIBLE
        top.moduleGroup.visibility = View.GONE
        top.previewGroup.visibility = View.GONE
        fitDiscoverGroupHeight()
        loadDiscoverStats()
    }

    private fun fitDiscoverGroupHeight() {
        val top = topBinding ?: return
        val width = top.root.width
        val height = top.root.height
        if (width <= 0 || height <= 0) return
        val changed = width != lastDiscoverRootWidth || height != lastDiscoverRootHeight
        lastDiscoverRootWidth = width
        lastDiscoverRootHeight = height
        val lp = top.discoverGroup.layoutParams
        if (lp.height != height) {
            lp.height = height
            top.discoverGroup.layoutParams = lp
        }
        if (changed && topMode == TopMode.DISCOVER) {
            top.root.post {
                if (topMode == TopMode.DISCOVER) {
                    lastDiscoverStats?.let(::bindDiscoverStats)
                }
            }
        }
    }

    private fun loadDiscoverStats() {
        val requestId = ++topRequestId
        lifecycleScope.launch {
            val data = withContext(IO) { buildDiscoverStats() }
            if (requestId != topRequestId ||
                topMode != TopMode.DISCOVER ||
                topModule != "discover"
            ) return@launch
            bindDiscoverStats(data)
        }
    }

    private suspend fun buildDiscoverStats(): DiscoverStatsData {
        val parts = appDb.bookSourceDao.allPart
        val total = parts.size
        val invalid = parts.count { SourceSearchTypes.isInvalid(it) }
        val enabled = parts.count { it.enabled }
        val exploreFlagged = parts.count { it.enabledExplore }
        val discoverable = parts.count { it.enabledExplore && it.hasExploreUrl }
        val exploreMissingUrl = parts.count { it.enabledExplore && !it.hasExploreUrl }
        val typeColors = mapOf(
            SourceSearchTypes.NOVEL to 0xFFA78BFA.toInt(),
            SourceSearchTypes.COMIC to 0xFF5FB8FF.toInt(),
            SourceSearchTypes.VIDEO to 0xFFF5A86A.toInt(),
            SourceSearchTypes.AUDIO to 0xFF5AD6B4.toInt(),
            "mixed" to 0xFFF28CB8.toInt()
        )
        val typeCounts = linkedMapOf(
            SourceSearchTypes.NOVEL to 0,
            SourceSearchTypes.COMIC to 0,
            SourceSearchTypes.VIDEO to 0,
            SourceSearchTypes.AUDIO to 0,
            "mixed" to 0
        )
        parts.forEach { part ->
            val kinds = SourceSearchTypes.supports(part)
                .filter { it in SourceSearchTypes.codes }
            when {
                kinds.size > 1 -> typeCounts["mixed"] = typeCounts.getValue("mixed") + 1
                kinds.size == 1 -> {
                    val kind = kinds.first()
                    if (typeCounts.containsKey(kind)) {
                        typeCounts[kind] = typeCounts.getValue(kind) + 1
                    }
                }
                else -> typeCounts["mixed"] = typeCounts.getValue("mixed") + 1
            }
        }
        val types = typeCounts.mapNotNull { (code, count) ->
            if (code == SourceSearchTypes.AUDIO && count == 0) {
                null
            } else {
                DiscoverTypeStat(
                    label = if (code == "mixed") {
                        getString(R.string.dual_discover_mixed)
                    } else {
                        SourceSearchTypes.label(code)
                    },
                    count = count,
                    percent = sharePercent(count, total),
                    color = typeColors[code] ?: 0xFF9CA3AF.toInt()
                )
            }
        }
        val sourceNames = parts.associate { it.bookSourceUrl to it.bookSourceName }
        val onlineBooks = books.filter { !it.isLocal && !it.origin.isNullOrBlank() }
        val usage = onlineBooks
            .groupBy { it.origin.orEmpty() }
            .map { (origin, list) ->
                val name = sourceNames[origin]?.takeIf { it.isNotBlank() }
                    ?: list.firstOrNull()?.originName?.takeIf { it.isNotBlank() }
                    ?: origin
                name to list.size
            }
            .sortedWith(
                compareByDescending<Pair<String, Int>> { it.second }
                    .thenBy { it.first }
            )
        val topUsage = usage.take(5)
        val onlineCount = onlineBooks.size
        val loginSources = parts
            .filter { it.hasLoginUrl }
            .map { it.bookSourceName.ifBlank { it.bookSourceUrl } }
        return DiscoverStatsData(
            totalSources = total,
            enabledSources = enabled,
            invalidSources = invalid,
            invalidPercent = sharePercent(invalid, total),
            discoverableSources = discoverable,
            exploreFlaggedSources = exploreFlagged,
            exploreMissingUrlSources = exploreMissingUrl,
            usedSourceCount = usage.size,
            onlineBookCount = onlineCount,
            types = types,
            topSources = topUsage.map { (name, count) ->
                DiscoverTopSource(
                    name = name,
                    count = count,
                    percent = sharePercent(count, onlineCount)
                )
            },
            topSharePercent = sharePercent(topUsage.sumOf { it.second }, onlineCount),
            loginSources = loginSources
        )
    }

    private fun bindDiscoverStats(data: DiscoverStatsData) {
        val top = topBinding ?: return
        lastDiscoverStats = data
        top.tvDiscoverBadge.text =
            getString(R.string.dual_discover_badge, data.totalSources)
        top.tvDiscoverTotal.text =
            getString(R.string.dual_discover_count, data.totalSources)
        top.tvDiscoverTotalSub.text =
            getString(R.string.dual_discover_enabled_sub, data.enabledSources)
        top.tvDiscoverInvalid.text =
            getString(R.string.dual_discover_count, data.invalidSources)
        top.tvDiscoverInvalidSub.text =
            getString(R.string.dual_discover_invalid_sub, data.invalidPercent)
        top.tvDiscoverExplore.text =
            getString(R.string.dual_discover_count, data.discoverableSources)
        top.tvDiscoverExploreSub.text = getString(
            R.string.dual_discover_explore_sub,
            data.exploreFlaggedSources,
            data.exploreMissingUrlSources
        )
        top.tvDiscoverUsed.text =
            getString(R.string.dual_discover_count, data.usedSourceCount)
        top.tvDiscoverUsedSub.text =
            getString(R.string.dual_discover_used_sub, data.onlineBookCount)
        top.tvDiscoverDonutTotal.text = data.totalSources.toString()
        top.discoverDonut.setSlices(
            if (data.totalSources > 0) {
                data.types.map { type ->
                    DiscoverDonutView.Slice(
                        type.count * 100f / data.totalSources,
                        type.color
                    )
                }
            } else {
                emptyList()
            }
        )
        top.tvDiscoverValid.text = getString(
            R.string.dual_discover_count,
            (data.totalSources - data.invalidSources).coerceAtLeast(0)
        )
        bindDiscoverLegend(top.llDiscoverTypeLegend, data.types)
        fitDiscoverTypeCard(top)
        top.tvDiscoverTopFooterCount.text = getString(
            R.string.dual_discover_books_count,
            data.onlineBookCount
        )
        if (data.topSources.isEmpty()) {
            discoverTopBindToken++
            top.tvDiscoverTopSub.setText(R.string.dual_discover_top_sub_empty)
            top.llDiscoverTopSources.visibility = View.GONE
            top.tvDiscoverTopEmpty.visibility = View.VISIBLE
            top.llDiscoverTopSources.removeAllViews()
        } else {
            top.tvDiscoverTopSub.text =
                getString(R.string.dual_discover_top_sub, data.topSharePercent)
            top.llDiscoverTopSources.visibility = View.VISIBLE
            top.tvDiscoverTopEmpty.visibility = View.GONE
            val rows = data.topSources.mapIndexed { index, source ->
                DiscoverBarRow(
                    label = "${index + 1}  ${source.name}",
                    value = getString(
                        R.string.dual_discover_source_value,
                        source.count,
                        source.percent
                    ),
                    percent = source.percent,
                    color = 0xFFB58CFF.toInt()
                )
            }
            val token = ++discoverTopBindToken
            top.flDiscoverTopBody.doOnLayout { body ->
                if (token != discoverTopBindToken) return@doOnLayout
                bindDiscoverBars(top.llDiscoverTopSources, rows, body.height)
            }
        }
        bindDiscoverLoginList(top, data.loginSources)
    }

    private fun fitDiscoverTypeCard(top: ViewDualTopContextBinding) {
        val body = top.llDiscoverTypeBody
        val legend = top.llDiscoverTypeLegend
        val frame = top.flDiscoverDonut
        body.doOnLayout {
            if (topMode != TopMode.DISCOVER) return@doOnLayout
            val margin = dp(4)
            val size = (body.height - legend.height - margin)
                .coerceIn(dp(40), dp(104))
            val lp = frame.layoutParams
            if (lp.width != size || lp.height != size) {
                lp.width = size
                lp.height = size
                frame.layoutParams = lp
            }
        }
    }

    private fun bindDiscoverLegend(
        container: LinearLayout,
        types: List<DiscoverTypeStat>
    ) {
        container.removeAllViews()
        if (types.isEmpty()) return
        val split = (types.size + 1) / 2
        val columns = listOf(types.take(split), types.drop(split))
            .filter { it.isNotEmpty() }
        columns.forEachIndexed { columnIndex, columnTypes ->
            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                ).apply {
                    if (columnIndex == 0 && columns.size > 1) {
                        marginEnd = dp(6)
                    }
                }
            }
            columnTypes.forEachIndexed { index, type ->
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(16)
                    ).apply {
                        topMargin = if (index == 0) 0 else dp(2)
                    }
                }
                val dot = View(this).apply {
                    background = roundedShape(type.color, dp(4))
                    layoutParams = LinearLayout.LayoutParams(dp(6), dp(6))
                }
                val name = TextView(this).apply {
                    text = type.label
                    textSize = 9.5f
                    includeFontPadding = false
                    setTextColor(0xD9FFFFFF.toInt())
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        marginStart = dp(5)
                    }
                }
                val value = TextView(this).apply {
                    text = getString(
                        R.string.dual_discover_type_value,
                        type.count,
                        type.percent
                    )
                    textSize = 9f
                    includeFontPadding = false
                    setTextColor(0x6EFFFFFF.toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginStart = dp(4)
                    }
                }
                row.addView(dot)
                row.addView(name)
                row.addView(value)
                column.addView(row)
            }
            container.addView(column)
        }
    }

    private fun bindDiscoverLoginList(
        top: ViewDualTopContextBinding,
        sources: List<String>
    ) {
        val total = sources.size
        val token = ++discoverLoginBindToken
        top.llDiscoverLoginList.removeAllViews()
        top.llDiscoverLoginMore.visibility = View.INVISIBLE
        top.tvDiscoverLoginMoreText.text = ""
        top.tvDiscoverLoginCount.text =
            getString(R.string.dual_discover_login_count, total, total)
        if (total == 0) {
            top.llDiscoverLoginList.visibility = View.GONE
            top.tvDiscoverLoginEmpty.visibility = View.VISIBLE
            return
        }
        top.llDiscoverLoginList.visibility = View.VISIBLE
        top.tvDiscoverLoginEmpty.visibility = View.GONE
        top.flDiscoverLoginBody.doOnLayout { body ->
            if (token != discoverLoginBindToken) return@doOnLayout
            val rowHeight = dp(27)
            val maxRows = (body.height / rowHeight).coerceAtLeast(1)
            val show = total.coerceAtMost(maxRows)
            top.llDiscoverLoginList.removeAllViews()
            sources.take(show).forEach { addDiscoverLoginRow(top.llDiscoverLoginList, it) }
            top.tvDiscoverLoginCount.text =
                getString(R.string.dual_discover_login_count, show, total)
            if (show < total) {
                top.llDiscoverLoginMore.visibility = View.VISIBLE
                top.tvDiscoverLoginMoreText.text =
                    getString(R.string.dual_discover_login_more, total - show)
            } else {
                top.llDiscoverLoginMore.visibility = View.INVISIBLE
                top.tvDiscoverLoginMoreText.text = ""
            }
        }
    }

    private fun addDiscoverLoginRow(container: LinearLayout, name: String) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(27)
            )
        }
        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_lock_closed)
            setColorFilter(0xFFF0A6C4.toInt())
            setBackgroundResource(R.drawable.bg_dual_discover_lock)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(dp(4), dp(4), dp(4), dp(4))
            contentDescription = null
            layoutParams = LinearLayout.LayoutParams(dp(20), dp(20))
        }
        val nameView = TextView(this).apply {
            text = name
            textSize = 10.5f
            includeFontPadding = false
            setTextColor(0xD9FFFFFF.toInt())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                0,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                marginStart = dp(8)
            }
        }
        val need = TextView(this).apply {
            setText(R.string.dual_discover_login_need)
            textSize = 9f
            includeFontPadding = false
            setTextColor(0x66FFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                marginStart = dp(8)
            }
        }
        row.addView(icon)
        row.addView(nameView)
        row.addView(need)
        container.addView(row)
    }

    private fun bindDiscoverBars(
        container: LinearLayout,
        rows: List<DiscoverBarRow>,
        availableHeight: Int
    ) {
        container.removeAllViews()
        if (rows.isEmpty()) return
        val minRowHeight = dp(22)
        val minGap = dp(2)
        val visibleCount = ((availableHeight + minGap) / (minRowHeight + minGap))
            .coerceAtLeast(1)
            .coerceAtMost(rows.size)
        val visibleRows = rows.take(visibleCount)
        val gap = if (visibleRows.size <= 1) {
            0
        } else {
            val spare = availableHeight - visibleRows.size * minRowHeight
            (spare / (visibleRows.size - 1)).coerceIn(minGap, dp(8))
        }
        visibleRows.forEachIndexed { index, row ->
            val block = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = if (index == visibleRows.lastIndex) 0 else gap
                }
            }
            val meta = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val label = TextView(this).apply {
                text = row.label
                textSize = 11f
                includeFontPadding = false
                setTextColor(0xE6FFFFFF.toInt())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
            }
            val value = TextView(this).apply {
                text = row.value
                textSize = 10f
                includeFontPadding = false
                setTextColor(0xB3FFFFFF.toInt())
                gravity = Gravity.END
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    marginStart = dp(8)
                }
            }
            meta.addView(label)
            meta.addView(value)
            block.addView(meta)
            val track = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                weightSum = 100f
                background = roundedShape(0x1FFFFFFF.toInt(), dp(2))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    dp(4)
                ).apply {
                    topMargin = dp(4)
                }
            }
            val barPercent = row.percent.coerceIn(0, 100)
            if (barPercent > 0) {
                track.addView(
                    View(this).apply {
                        background = roundedShape(row.color, dp(2))
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            barPercent.toFloat()
                        )
                    }
                )
            }
            block.addView(track)
            container.addView(block)
        }
    }

    private fun roundedShape(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius.toFloat()
            setColor(color)
        }
    }

    private fun sharePercent(value: Int, total: Int): Int =
        if (total <= 0) 0 else (value * 100.0 / total).roundToInt()

    private fun showContextOverlay() {
        binding.tvUpperHints.visibility = View.GONE
        binding.flContext.visibility = View.VISIBLE
        binding.clContent.visibility = View.GONE
        binding.llEmpty.visibility = View.GONE
    }

    private fun loadDashboard() {
        val requestId = ++topRequestId
        lifecycleScope.launch {
            val data = withContext(IO) { buildDashboardData() }
            if (requestId != topRequestId || topMode != TopMode.DASHBOARD) return@launch
            bindDashboard(data)
        }
    }

    private fun buildDashboardData(): DashboardData {
        val records = appDb.readRecordDao.allShow
        val total = appDb.readRecordDao.allTime
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis
        val dayMs = 24L * 60 * 60 * 1000
        val minutes = IntArray(7)
        var week = 0L
        for (i in 0..6) {
            val start = todayStart - (6 - i) * dayMs
            val end = start + dayMs
            val sum = records.filter { it.lastRead in start until end }
                .sumOf { it.readTime }
            week += sum
            minutes[i] = (sum / 60000L).toInt().coerceAtLeast(0)
        }
        val daySet = HashSet<Long>()
        records.forEach { record ->
            if (record.lastRead > 0) {
                val start = ((record.lastRead + 8 * 60 * 60 * 1000L) / dayMs) * dayMs -
                    8 * 60 * 60 * 1000L
                daySet.add(start)
            }
        }
        var streak = 0
        var cursor = todayStart
        if (!daySet.contains(todayStart)) cursor -= dayMs
        while (daySet.contains(cursor)) {
            streak++
            cursor -= dayMs
        }
        val topRecord = records.maxByOrNull { it.readTime }
        val topBook = topRecord?.let { record ->
            books.firstOrNull { it.name == record.bookName }
        }
        return DashboardData(
            bookCount = books.size,
            groupCount = groups.count { it.groupId > 0 },
            totalRead = total,
            weekRead = week,
            streak = streak,
            dailyMinutes = minutes,
            topName = topRecord?.bookName.orEmpty(),
            topAuthor = topBook?.author.orEmpty(),
            topRead = topRecord?.readTime ?: 0L,
            topBook = topBook
        )
    }

    private fun bindDashboard(data: DashboardData) {
        val top = topBinding ?: return
        top.tvDashboardDate.text = SimpleDateFormat("M 月 d 日 · E", Locale.CHINA)
            .format(Date())
        top.tvDashboardBooks.text = getString(R.string.dual_shelf_count, data.bookCount)
        top.tvDashboardGroups.text = getString(R.string.dual_group_count_format, data.groupCount)
        top.tvDashboardTotal.text = formatDuration(data.totalRead)
        top.tvDashboardWeek.text = formatDuration(data.weekRead)
        top.tvDashboardWeekSub.text = getString(R.string.dual_dashboard_week_sub)
        top.tvDashboardStreak.text =
            getString(R.string.dual_dashboard_streak_value, data.streak)
        bindDashboardBars(top.llDashboardBars, data.dailyMinutes)
        if (data.topBook != null) {
            val cover = data.topBook.getDisplayCover()
            top.ivTopBookCover.load(
                cover,
                data.topBook.name,
                data.topBook.author,
                false,
                data.topBook.origin
            )
        } else {
            top.ivTopBookCover.setImageResource(R.drawable.image_cover_default)
        }
        top.tvTopBookTitle.text = data.topName.ifBlank { "—" }
        top.tvTopBookAuthor.text = data.topAuthor
        top.tvTopBookTime.text = formatDuration(data.topRead)
        top.tvTopBookAuthor.visibility =
            if (data.topAuthor.isBlank()) View.GONE else View.VISIBLE
    }

    private fun bindDashboardBars(container: LinearLayout, minutes: IntArray) {
        container.removeAllViews()
        val max = minutes.maxOrNull()?.coerceAtLeast(1) ?: 1
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val todayStart = cal.timeInMillis
        val dayMs = 24L * 60 * 60 * 1000
        val dayFormat = SimpleDateFormat("E", Locale.CHINA)
        for (i in 0..6) {
            val start = todayStart - (6 - i) * dayMs
            val column = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
            }
            val value = TextView(this).apply {
                text = if (minutes[i] > 0) minutes[i].toString() else ""
                textSize = 9f
                setTextColor(Color.parseColor("#99FFFFFF"))
                includeFontPadding = false
                gravity = Gravity.CENTER
            }
            column.addView(value)
            val height = if (minutes[i] <= 0) {
                dp(4)
            } else {
                (dp(8) + (dp(52) * minutes[i] / max)).coerceAtMost(dp(62))
            }
            val bar = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(18), height).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                }
                setBackgroundColor(
                    if (i == 6) Color.parseColor("#FFB58CFF")
                    else Color.parseColor("#66FFFFFF")
                )
            }
            column.addView(bar)
            val label = TextView(this).apply {
                text = dayFormat.format(Date(start)).replace("周", "")
                textSize = 10f
                setTextColor(Color.parseColor("#99FFFFFF"))
                includeFontPadding = false
                gravity = Gravity.CENTER
            }
            column.addView(label)
            container.addView(column)
        }
    }

    private fun loadModuleContext(module: String) {
        val requestId = ++topRequestId
        lifecycleScope.launch {
            val data = withContext(IO) { buildModuleData(module) }
            if (requestId != topRequestId || topMode != TopMode.MODULE || topModule != module) return@launch
            bindModuleData(data)
        }
    }

    private suspend fun buildModuleData(module: String): ModuleTopData {
        val title: String
        val desc: String
        val icon: Int
        val color: Int
        val s1l: String
        val s1v: String
        val s2l: String
        val s2v: String
        val s3l: String
        val s3v: String
        val preview: String
        when (module) {
            "groups" -> {
                val userGroups = appDb.bookGroupDao.flowAll().first()
                    .filter { it.groupId > 0 }.sortedBy { it.order }
                title = getString(R.string.dual_groups_title)
                desc = getString(R.string.dual_module_groups_desc)
                icon = R.drawable.ic_groups
                color = 0xFF5B5BFF.toInt()
                s1l = getString(R.string.dual_group_count_label)
                s1v = getString(R.string.dual_group_count_format, userGroups.size)
                s2l = getString(R.string.dual_dashboard_books)
                s2v = getString(R.string.dual_shelf_count, books.size)
                s3l = getString(R.string.dual_manage_title)
                s3v = "下屏切换"
                preview = userGroups.joinToString("\n") { group ->
                    "${group.groupName}  ·  ${books.count { (it.group and group.groupId) > 0 }} 本"
                }.ifBlank { getString(R.string.dual_no_groups) }
            }
            "sources" -> {
                val parts = appDb.bookSourceDao.allPart
                title = getString(R.string.dual_hub_sources_title)
                desc = getString(R.string.dual_module_sources_desc)
                icon = R.drawable.ic_cfg_source
                color = 0xFF0E8F9E.toInt()
                s1l = getString(R.string.dual_source_total)
                s1v = getString(R.string.dual_source_count_format, parts.count { it.enabled }, parts.size)
                s2l = getString(R.string.dual_source_enabled)
                s2v = parts.count { it.enabled }.toString()
                s3l = getString(R.string.dual_source_disabled)
                s3v = parts.count { !it.enabled }.toString()
                preview = parts.take(6).joinToString("\n") { part ->
                    "${if (part.enabled) "●" else "○"} ${part.bookSourceName}"
                }.ifBlank { getString(R.string.dual_no_sources) }
            }
            "import" -> {
                title = getString(R.string.dual_hub_import_title)
                desc = getString(R.string.dual_module_import_desc)
                icon = R.drawable.ic_download
                color = 0xFFC77A1A.toInt()
                s1l = getString(R.string.dual_local_books)
                s1v = books.count { it.isLocal }.toString()
                s2l = getString(R.string.dual_supported_formats)
                s2v = "EPUB · TXT"
                s3l = getString(R.string.dual_import_location)
                s3v = "下屏书架"
                preview = getString(R.string.dual_import_preview_hint)
            }
            "replace" -> {
                val rules = appDb.replaceRuleDao.all
                title = getString(R.string.dual_hub_replace_title)
                desc = getString(R.string.dual_module_replace_desc)
                icon = R.drawable.ic_cfg_replace
                color = 0xFF1F9478.toInt()
                s1l = getString(R.string.dual_replace_total)
                s1v = rules.size.toString()
                s2l = getString(R.string.dual_source_enabled)
                s2v = rules.count { it.isEnabled }.toString()
                s3l = getString(R.string.dual_scope)
                s3v = "全部书籍"
                preview = rules.take(6).joinToString("\n") { rule ->
                    "${if (rule.isEnabled) "●" else "○"} ${rule.name}"
                }.ifBlank { getString(R.string.dual_no_rules) }
            }
            "backup" -> {
                val last = LocalConfig.lastBackup
                title = getString(R.string.dual_hub_backup_title)
                desc = getString(R.string.dual_module_backup_desc)
                icon = R.drawable.ic_cfg_backup
                color = 0xFF3F7EE8.toInt()
                s1l = getString(R.string.dual_backup_webdav)
                s1v = getString(
                    if (AppWebDav.isOk) R.string.dual_backup_webdav_ok
                    else R.string.dual_backup_webdav_none
                )
                s2l = getString(R.string.dual_backup_last)
                s2v = if (last > 0) formatRelative(last) else getString(R.string.dual_backup_never)
                s3l = getString(R.string.dual_backup_local)
                s3v = "已启用"
                preview = if (AppWebDav.isOk) {
                    "WebDAV 已连接\n书架与进度\n书源与设置"
                } else {
                    "WebDAV 未配置\n本地备份可用"
                }
            }
            "tts" -> {
                title = getString(R.string.dual_manage_tts_title)
                desc = getString(R.string.dual_module_tts_desc)
                icon = R.drawable.ic_read_aloud
                color = 0xFFC04F9F.toInt()
                s1l = getString(R.string.dual_tts_current)
                s1v = currentTtsVoice()
                s2l = getString(R.string.dual_tts_speed)
                s2v = formatSpeed(AppConfig.ttsSpeechRate)
                s3l = getString(R.string.dual_tts_engine)
                s3v = "系统 TTS"
                preview = "▁ ▃ ▅ ▂ ▆ ▃ ▁\n" +
                    (selectedBook()?.durChapterTitle ?: selectedBook()?.name.orEmpty())
            }
            "storage" -> {
                val cache = dirSize(cacheDir)
                val db = runCatching {
                    File(appDb.openHelper.writableDatabase.path ?: "").length()
                }.getOrDefault(0L)
                val bookBytes = localBooksSize()
                val total = cache + db + bookBytes
                title = getString(R.string.dual_storage_title)
                desc = getString(R.string.dual_module_storage_desc)
                icon = R.drawable.ic_storage_black_24dp
                color = 0xFF5C6274.toInt()
                s1l = getString(R.string.dual_storage_cache)
                s1v = formatBytes(cache)
                s2l = getString(R.string.dual_storage_books)
                s2v = formatBytes(bookBytes)
                s3l = getString(R.string.dual_storage_database)
                s3v = formatBytes(db)
                preview = "已用空间 ${formatBytes(total)}\n缓存 ${formatBytes(cache)} · 书籍 ${formatBytes(bookBytes)} · 数据库 ${formatBytes(db)}"
            }
            "discover" -> {
                val parts = appDb.bookSourceDao.flowExplore().first()
                title = getString(R.string.dual_hub_discover_title)
                desc = getString(R.string.dual_module_discover_desc)
                icon = R.drawable.ic_bottom_explore
                color = 0xFF3F7EE8.toInt()
                s1l = getString(R.string.dual_explore_total)
                s1v = parts.size.toString()
                s2l = getString(R.string.dual_source_enabled)
                s2v = parts.count { it.enabled }.toString()
                s3l = getString(R.string.dual_manage_title)
                s3v = "下屏进入"
                preview = parts.take(6).joinToString("\n") { it.bookSourceName }
                    .ifBlank { getString(R.string.dual_no_sources) }
            }
            "rss" -> {
                val all = appDb.rssSourceDao.all
                title = getString(R.string.dual_hub_rss_title)
                desc = getString(R.string.dual_module_rss_desc)
                icon = R.drawable.ic_bottom_rss_feed
                color = 0xFFE07B39.toInt()
                s1l = getString(R.string.dual_rss_enabled)
                s1v = all.count { it.enabled }.toString()
                s2l = getString(R.string.dual_source_total)
                s2v = all.size.toString()
                s3l = getString(R.string.dual_rss_articles)
                s3v = "下屏阅读"
                preview = all.filter { it.enabled }.take(6).joinToString("\n") { it.sourceName }
                    .ifBlank { getString(R.string.dual_no_rss_sources) }
            }
            "rss_source" -> {
                val all = appDb.rssSourceDao.all
                title = getString(R.string.dual_hub_rss_source_title)
                desc = getString(R.string.dual_module_rss_source_desc)
                icon = R.drawable.ic_cfg_web
                color = 0xFF0E8F9E.toInt()
                s1l = getString(R.string.dual_source_total)
                s1v = all.size.toString()
                s2l = getString(R.string.dual_source_enabled)
                s2v = all.count { it.enabled }.toString()
                s3l = getString(R.string.dual_source_disabled)
                s3v = all.count { !it.enabled }.toString()
                preview = all.take(6).joinToString("\n") { source ->
                    "${if (source.enabled) "●" else "○"} ${source.sourceName}"
                }.ifBlank { getString(R.string.dual_no_rss_sources) }
            }
            "rule_sub" -> {
                val subs = appDb.ruleSubDao.all
                title = getString(R.string.dual_hub_rule_sub_title)
                desc = getString(R.string.dual_module_rule_sub_desc)
                icon = R.drawable.ic_web_outline
                color = 0xFF7C5CFF.toInt()
                s1l = getString(R.string.dual_rule_sub_count_label)
                s1v = subs.size.toString()
                s2l = getString(R.string.dual_rule_sub_auto)
                s2v = subs.count { it.autoUpdate }.toString()
                s3l = getString(R.string.dual_rule_sub_types)
                s3v = "书源 · RSS · 替换"
                preview = subs.take(6).joinToString("\n") { sub ->
                    "${sub.name.ifBlank { sub.url }}"
                }.ifBlank { getString(R.string.dual_no_rules) }
            }
            else -> {
                title = getString(R.string.dual_hub_more_title)
                desc = getString(R.string.dual_module_more_desc)
                icon = R.drawable.ic_more
                color = 0xFF5C6274.toInt()
                s1l = getString(R.string.dual_more_rows_read_records)
                s1v = appDb.readRecordDao.allShow.size.toString()
                s2l = getString(R.string.dual_more_rows_bookmarks)
                s2v = appDb.bookmarkDao.all.size.toString()
                s3l = getString(R.string.dual_more_rows_dict_rules) + " / TXT"
                s3v = "${appDb.dictRuleDao.all.size} / ${appDb.txtTocRuleDao.all.size}"
                preview = getString(R.string.dual_more_preview_hint)
            }
        }
        return ModuleTopData(
            title, desc, icon, color,
            s1l, s1v, s2l, s2v, s3l, s3v,
            preview
        )
    }

    private fun bindModuleData(data: ModuleTopData) {
        val top = topBinding ?: return
        top.ivModuleIcon.setImageResource(data.iconRes)
        top.ivModuleIcon.setColorFilter(data.color)
        top.tvModuleTitle.text = data.title
        top.tvModuleDesc.text = data.desc
        top.tvModuleStat1Label.text = data.stat1Label
        top.tvModuleStat1Value.text = data.stat1Value
        top.tvModuleStat2Label.text = data.stat2Label
        top.tvModuleStat2Value.text = data.stat2Value
        top.tvModuleStat3Label.text = data.stat3Label
        top.tvModuleStat3Value.text = data.stat3Value
        top.tvModulePreview.text = data.preview
    }

    // ---- 下屏回调 ----

    private fun currentTtsVoice(): String {
        val engine = AppConfig.ttsEngine
        if (engine.isNullOrBlank()) return getString(R.string.dual_tts_system_default)
        val id = engine.toLongOrNull()
        if (id != null) {
            val name = appDb.httpTTSDao.getName(id)
            if (!name.isNullOrBlank()) return name
        }
        return getString(R.string.dual_tts_system_default)
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun localBooksSize(): Long {
        var total = 0L
        books.filter { it.isLocal && it.bookUrl.startsWith("file://") }.forEach { book ->
            runCatching {
                val file = File(Uri.parse(book.bookUrl).path ?: return@runCatching)
                if (file.exists()) total += file.length()
            }
        }
        return total
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
        return String.format(Locale.US, "%.1f MB", kb / 1024.0)
    }

    private fun formatSpeed(value: Int): String =
        String.format(Locale.US, "%.1fx", (value + 5) / 10f)

    private fun formatRelative(millis: Long): String =
        DateUtils.getRelativeTimeSpanString(
            millis,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()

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

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    // ---- 下屏回调 ----

    fun onShelfBookSelected(book: Book) {
        selectedUrl = book.bookUrl
        topMode = TopMode.BOOK
        binding.flContext.visibility = View.GONE
        render()
    }

    fun onShelfBookActivated(book: Book, inBookshelf: Boolean = true) {
        openBook(book, inBookshelf)
    }

    fun onShelfBookUpdated(book: Book) {
        books = books.map { if (it.bookUrl == book.bookUrl) book else it }
        selectedUrl = book.bookUrl
        topMode = TopMode.BOOK
        binding.flContext.visibility = View.GONE
        render()
        shelf?.submitBooks(books, selectedUrl, groups)
    }

    fun onShelfPickImportFiles() {
        importPicker.launch(arrayOf("*/*"))
    }

    private fun deliverPendingImport() {
        val uris = pendingImportUris ?: return
        val target = if (upperSecondaryActive) upperSecondary else shelf
        if (target == null) return
        pendingImportUris = null
        target.onImportFilesPicked(uris)
    }

    fun onShelfApplyTheme(config: ThemeConfig.Config) {
        dismissShelf()
        ThemeConfig.applyConfig(this, config)
        toastOnUi(R.string.dual_saved)
        recreate()
    }

    fun onShelfRecreate() {
        dismissShelf()
        recreate()
    }

    fun onShelfOpenFontSelect() {
        showDialogFragment<FontSelectDialog>()
    }

    fun onShelfShowPaddingConfig() {
        showDialogFragment<PaddingConfigDialog>()
    }

    fun onShelfShowTipConfig() {
        showDialogFragment<TipConfigDialog>()
    }

    fun onShelfBack() {
        val secondary = ensureUpperSecondary()
        if (secondary == null) {
            finish()
            return
        }
        secondary.submitBooks(books, selectedUrl, groups)
        showUpperSecondary(secondary)
        secondary.openEmbeddedExitConfirm()
    }

    fun onShelfExitConfirmed() {
        finish()
    }

    // ---- FontSelectDialog.CallBack ----

    override val curFontPath: String
        get() = ReadBookConfig.textFont

    override fun selectFont(path: String) {
        if (path != ReadBookConfig.textFont || path.isEmpty()) {
            ReadBookConfig.textFont = path
            postEvent(EventBus.UP_CONFIG, arrayListOf(2, 5))
        }
        shelf?.restorePageAfterConfigChanged()
        if (topMode == TopMode.PREVIEW) renderTopPreview()
    }

    private fun openBook(book: Book, inBookshelf: Boolean = true) {
        if (inBookshelf) {
            selectedUrl = book.bookUrl
            shelf?.select(book.bookUrl)
        }
        // 阅读期间保留下屏书架/发现页的状态，退出阅读后回到原来的页面。
        val navigation = shelf?.captureNavigationState()
        pendingShelfNavigation = navigation
        DualShelfNavigationMemory.pending = navigation
        keepShelfOnPause = true
        startActivity(
            Intent(this, ReadBookActivity::class.java)
                .putExtra("bookUrl", book.bookUrl)
                .putExtra("inBookshelf", inBookshelf)
                .putExtra("book", book)
        )
    }
}
