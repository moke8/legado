package io.legado.app.ui.book.read

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.content.res.Resources
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.provider.Settings
import android.view.Display
import android.view.Gravity
import android.view.InputDevice
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.MotionEvent
import android.view.OrientationEventListener
import android.view.Surface
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.PopupMenu
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.get
import androidx.core.view.size
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer
import androidx.lifecycle.lifecycleScope
import com.jaredrummler.android.colorpicker.ColorPickerDialogListener
import io.legado.app.BuildConfig
import io.legado.app.R
import io.legado.app.constant.AppConst
import io.legado.app.constant.AppLog
import io.legado.app.constant.BookType
import io.legado.app.constant.EventBus
import io.legado.app.constant.PageAnim
import io.legado.app.constant.PreferKey
import io.legado.app.constant.Status
import io.legado.app.data.appDb
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.data.entities.BookProgress
import io.legado.app.data.entities.BookSource
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.AppWebDav
import io.legado.app.help.IntentData
import io.legado.app.help.TTS
import io.legado.app.help.book.BookHelp
import io.legado.app.help.book.ContentProcessor
import io.legado.app.help.book.isAudio
import io.legado.app.help.book.isEpub
import io.legado.app.help.book.isImage
import io.legado.app.help.book.isLocal
import io.legado.app.help.book.isLocalTxt
import io.legado.app.help.book.isMobi
import io.legado.app.help.book.removeType
import io.legado.app.help.book.update
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.help.config.ReadTipConfig
import io.legado.app.help.exoplayer.ExoPlayerHelper
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.help.source.getSourceType
import io.legado.app.help.storage.Backup
import io.legado.app.lib.dialogs.SelectItem
import io.legado.app.lib.dialogs.alert
import io.legado.app.lib.dialogs.selector
import io.legado.app.lib.theme.accentColor
import io.legado.app.model.ReadAloud
import io.legado.app.model.ReadBook
import io.legado.app.model.analyzeRule.AnalyzeRule
import io.legado.app.model.analyzeRule.AnalyzeRule.Companion.setChapter
import io.legado.app.model.analyzeRule.AnalyzeRule.Companion.setCoroutineContext
import io.legado.app.model.localBook.EpubFile
import io.legado.app.model.localBook.MobiFile
import io.legado.app.receiver.NetworkChangedListener
import io.legado.app.receiver.TimeBatteryReceiver
import io.legado.app.service.BaseReadAloudService
import io.legado.app.service.DualMusicNotificationListenerService
import io.legado.app.ui.about.AppLogDialog
import io.legado.app.ui.book.bookmark.BookmarkDialog
import io.legado.app.ui.book.changesource.ChangeBookSourceDialog
import io.legado.app.ui.book.changesource.ChangeChapterSourceDialog
import io.legado.app.ui.book.info.BookInfoActivity
import io.legado.app.ui.book.read.config.AutoReadDialog
import io.legado.app.ui.book.read.config.BgTextConfigDialog.Companion.BG_COLOR
import io.legado.app.ui.book.read.config.BgTextConfigDialog.Companion.TEXT_COLOR
import io.legado.app.ui.book.read.config.MoreConfigDialog
import io.legado.app.ui.book.read.config.ReadAloudConfigDialog
import io.legado.app.ui.book.read.config.ReadAloudDialog
import io.legado.app.ui.book.read.config.ReadStyleDialog
import io.legado.app.ui.book.read.config.TipConfigDialog
import io.legado.app.ui.book.read.config.TipConfigDialog.Companion.TIP_COLOR
import io.legado.app.ui.book.read.config.TipConfigDialog.Companion.TIP_DIVIDER_COLOR
import io.legado.app.ui.font.FontSelectDialog
import io.legado.app.ui.book.read.page.ContentTextView
import io.legado.app.ui.book.read.page.ReadView
import io.legado.app.ui.book.read.page.entities.PageDirection
import io.legado.app.ui.book.read.page.entities.TextPage
import io.legado.app.ui.book.read.page.entities.column.ImageColumn
import io.legado.app.ui.book.read.page.provider.ChapterProvider
import io.legado.app.ui.book.read.page.provider.LayoutProgressListener
import io.legado.app.ui.book.searchContent.SearchContentActivity
import io.legado.app.ui.book.searchContent.SearchResult
import io.legado.app.ui.book.source.edit.BookSourceEditActivity
import io.legado.app.ui.book.toc.TocActivityResult
import io.legado.app.ui.book.toc.rule.TxtTocRuleDialog
import io.legado.app.ui.browser.WebViewActivity
import io.legado.app.ui.dict.DictDialog
import io.legado.app.ui.dual.DualMangaController
import io.legado.app.ui.dual.DualNovelLayoutState
import io.legado.app.ui.dual.DualReaderPresentation
import io.legado.app.ui.dual.DualScreenshotController
import io.legado.app.ui.dual.DualShelfPresentation
import io.legado.app.ui.dual.DualScreenHelper
import io.legado.app.ui.file.HandleFileContract
import io.legado.app.ui.login.SourceLoginActivity
import io.legado.app.ui.replace.ReplaceRuleActivity
import io.legado.app.ui.replace.edit.ReplaceEditActivity
import io.legado.app.ui.widget.PopupAction
import io.legado.app.ui.widget.dialog.PhotoDialog
import io.legado.app.utils.ACache
import io.legado.app.utils.Debounce
import io.legado.app.utils.LogUtils
import io.legado.app.utils.NetworkUtils
import io.legado.app.utils.StartActivityContract
import io.legado.app.utils.applyOpenTint
import io.legado.app.utils.buildMainHandler
import io.legado.app.utils.dismissDialogFragment
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.getPrefString
import io.legado.app.utils.hexString
import io.legado.app.utils.iconItemOnLongClick
import io.legado.app.utils.invisible
import io.legado.app.utils.isAbsUrl
import io.legado.app.utils.isTrue
import io.legado.app.utils.launch
import io.legado.app.utils.longToastOnUi
import io.legado.app.utils.navigationBarGravity
import io.legado.app.utils.observeEvent
import io.legado.app.utils.observeEventSticky
import io.legado.app.utils.postEvent
import io.legado.app.utils.showDialogFragment
import io.legado.app.utils.showHelp
import io.legado.app.utils.startActivity
import io.legado.app.utils.startActivityForBook
import io.legado.app.utils.sysScreenOffTime
import io.legado.app.utils.throttle
import io.legado.app.utils.toastOnUi
import io.legado.app.utils.visible
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.math.abs

/**
 * 阅读界面
 */
class ReadBookActivity : BaseReadBookActivity(),
    View.OnTouchListener,
    ReadView.CallBack,
    TextActionMenu.CallBack,
    ContentTextView.CallBack,
    PopupMenu.OnMenuItemClickListener,
    ReadMenu.CallBack,
    SearchMenu.CallBack,
    ReadAloudDialog.CallBack,
    ChangeBookSourceDialog.CallBack,
    ChangeChapterSourceDialog.CallBack,
    ReadBook.CallBack,
    AutoReadDialog.CallBack,
    FontSelectDialog.CallBack,
    TxtTocRuleDialog.CallBack,
    ColorPickerDialogListener,
    LayoutProgressListener {

    private val tocActivity =
        registerForActivityResult(TocActivityResult()) {
            it?.let {
                viewModel.openChapter(it.first, it.second)
            }
        }
    private val sourceEditActivity =
        registerForActivityResult(StartActivityContract(BookSourceEditActivity::class.java)) {
            if (it.resultCode == RESULT_OK) {
                viewModel.upBookSource {
                    upMenuView()
                }
            }
        }
    private val replaceActivity =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) {
                viewModel.replaceRuleChanged()
            }
        }
    private val searchContentActivity =
        registerForActivityResult(StartActivityContract(SearchContentActivity::class.java)) {
            val data = it.data ?: return@registerForActivityResult
            val key = data.getLongExtra("key", System.currentTimeMillis())
            val index = data.getIntExtra("index", 0)
            val searchResult = IntentData.get<SearchResult>("searchResult$key")
            val searchResultList = IntentData.get<List<SearchResult>>("searchResultList$key")
            if (searchResult != null && searchResultList != null) {
                viewModel.searchContentQuery = searchResult.query
                binding.searchMenu.upSearchResultList(searchResultList)
                isShowingSearchResult = true
                viewModel.searchResultIndex = index
                binding.searchMenu.updateSearchResultIndex(index)
                binding.searchMenu.selectedSearchResult?.let { currentResult ->
                    ReadBook.saveCurrentBookProgress() //退出全文搜索恢复此时进度
                    skipToSearch(currentResult)
                    showActionMenu()
                }
            }
        }
    private val bookInfoActivity =
        registerForActivityResult(StartActivityContract(BookInfoActivity::class.java)) {
            if (it.resultCode == RESULT_OK) {
                setResult(RESULT_DELETED)
                super.finish()
            } else {
                ReadBook.loadOrUpContent()
            }
        }
    private val selectImageDir = registerForActivityResult(HandleFileContract()) {
        it.uri?.let { uri ->
            ACache.get().put(AppConst.imagePathKey, uri.toString())
            viewModel.saveImage(it.value, uri)
        }
    }
    private var menu: Menu? = null
    private var backupJob: Job? = null
    private var tts: TTS? = null
    val textActionMenu: TextActionMenu by lazy {
        TextActionMenu(this, this)
    }
    private val popupAction: PopupAction by lazy {
        PopupAction(this)
    }
    override val isInitFinish: Boolean get() = viewModel.isInitFinish
    override val isScroll: Boolean get() = binding.readView.isScroll
    private val isAutoPage get() = binding.readView.isAutoPage
    override var isShowingSearchResult = false
    override var isSelectingSearchResult = false
        set(value) {
            field = value && isShowingSearchResult
        }
    private val timeBatteryReceiver = TimeBatteryReceiver()
    private var screenTimeOut: Long = 0
    private var loadStates: Boolean = false
    override val pageFactory get() = binding.readView.pageFactory
    override val pageDelegate get() = binding.readView.pageDelegate
    override val headerHeight: Int get() = binding.readView.curPage.headerHeight
    private val nextPageDebounce by lazy { Debounce { keyPage(PageDirection.NEXT) } }
    private val prevPageDebounce by lazy { Debounce { keyPage(PageDirection.PREV) } }
    private var joystickScrollAxis = 0f
    private var joystickScrollRemainder = 0f
    private var joystickScrollLastFrameNs = 0L
    private var joystickScrollLoopRunning = false
    private val joystickScrollRunnable = object : Runnable {
        override fun run() {
            if (!joystickScrollLoopRunning) return
            if (!isJoystickScrollAvailable()) {
                stopJoystickScroll()
                return
            }
            val now = System.nanoTime()
            val dt = if (joystickScrollLastFrameNs == 0L) {
                0f
            } else {
                ((now - joystickScrollLastFrameNs) / 1_000_000_000f)
                    .coerceIn(0f, 0.05f)
            }
            joystickScrollLastFrameNs = now
            if (dt > 0f) {
                val speed = joystickScrollSpeed(joystickScrollAxis)
                if (speed != 0f) {
                    val delta = speed * dt + joystickScrollRemainder
                    val offset = delta.toInt()
                    joystickScrollRemainder = delta - offset
                    if (offset != 0) {
                        if (dualMangaActive) {
                            dualMangaController.scrollBy(-offset.toFloat())
                        } else {
                            binding.readView.scrollByDual(offset)
                        }
                    }
                } else {
                    joystickScrollRemainder = 0f
                }
            }
            if (joystickScrollLoopRunning) {
                binding.readView.postOnAnimation(this)
            }
        }
    }
    private var bookChanged = false
    private var dualPortraitMode = false
    private var dualPortraitRestoreOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    private var dualPortraitReverse = false
    private var dualDisplayListenerRegistered = false
    private val dualDisplayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == Display.DEFAULT_DISPLAY && dualPortraitMode) {
                updateDualPortraitDirection()
                window.decorView.post { updateDualPortraitDirection() }
            }
        }
    }
    private var dualPortraitOrientationCheck: Runnable? = null
    private var dualMangaActive = false
    private var dualNovelPreviewChapter = Int.MIN_VALUE
    private var dualNovelPreviewPage = Int.MIN_VALUE
    private var dualOrientationLocked = false
    private val dualSensorLandscapeTarget = 4
    private var dualOrientationSensorEnabled = false
    private var lastDualSensorTarget: Int? = null
    private var lastDualSensorPortrait: Boolean? = null
    private var dualPortraitReminderTarget: Int? = null
    private var dualTempPageAnimBook: Book? = null
    private var dualTempPageAnimOriginalBookValue: Int? = null
    private var dualTempPageAnimOriginalEffective: Int? = null
    private var dualTempPageAnimActive = false
    private val dualOrientationListener by lazy {
        object : OrientationEventListener(this) {
            override fun onOrientationChanged(orientation: Int) {
                onDualOrientationChanged(orientation)
            }
        }
    }
    private val dualMangaController by lazy { DualMangaController(applicationContext) }
    private var pageChanged = false
    private val handler by lazy { buildMainHandler() }
    private val screenOffRunnable by lazy { Runnable { keepScreenOn(false) } }
    private val executor = ReadBook.executor
    private val upSeekBarThrottle = throttle(200) {
        runOnUiThread {
            upSeekBarProgress()
            binding.readMenu.upSeekBar()
        }
    }

    //恢复跳转前进度对话框的交互结果
    private var confirmRestoreProcess: Boolean? = null
    private val networkChangedListener by lazy {
        NetworkChangedListener(this)
    }
    private var justInitData: Boolean = false
    private var syncDialog: AlertDialog? = null

    // 双屏：阅读时下屏的章节/控制面板
    private var dualReaderPresentation: DualReaderPresentation? = null
    private var screenshotCapturing = false
    private var dualConfigShelf: DualShelfPresentation? = null
    private var dualConfigActive = false
    private val dualConfigHost by lazy { ReaderShelfHost(this) }
    private var dualChaptersJob: Job? = null
    private var dualChaptersBookUrl: String? = null
    private var dualPanelResumed = false
    private var dualTargetBookUrl: String? = null
    private var dualInitialBook: Book? = null
    private var dualChaptersExpected = -1
    private var dualChaptersRequest = 0
    private var dualScreenMonitor: DualScreenHelper.Monitor? = null
    private var lastDualScreenActive: Boolean? = null
    private val dualScreenRefreshRunnable = Runnable { refreshDualScreenState() }
    private var dualReadTimeJob: Job? = null
    private var dualReadTimeBookUrl: String? = null
    private var videoPlayer: ExoPlayer? = null
    private var videoUrl: String? = null
    private var videoStatusHideJob: Runnable? = null
    private var videoPausedByLifecycle = false
    private var videoHintShown = false
    private var videoAspectRatio = 0f
    private var videoFillScreen = false
    private var videoFixedSpeed = 1f
    private var videoAutoNext = true
    private var videoBoostActive = false
    private var videoEndedHandled = false
    private var videoBuffering = false
    private var videoErrorText: String? = null
    private var videoPortraitMode = false
    private var videoOrientationManual = false
    private var videoOrientationAutoDone = false
    private var videoOrientationRestore: Int? = null
    private var videoPortraitReminderShown = false
    private var videoPortraitOrientationCheck: Runnable? = null
    private var videoPortraitRequestId = 0
    private val videoLongPressRunnable = Runnable { startVideoLongPressBoost() }
    private val videoProgressRunnable = object : Runnable {
        override fun run() {
            if (videoPlayer == null) return
            updateDualVideoState()
            handler.postDelayed(this, 500L)
        }
    }
    private val videoUrlRegex = Regex(
        """https?://[^\s"'<>]+\.m3u8(?:\?[^\s"'<>]*)?""",
        RegexOption.IGNORE_CASE
    )

    @SuppressLint("ClickableViewAccessibility")
    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)
        dualTargetBookUrl = intent.getStringExtra("bookUrl")
        dualInitialBook = intent.getParcelableExtra<Book>("book")
        binding.cursorLeft.setColorFilter(accentColor)
        binding.cursorRight.setColorFilter(accentColor)
        binding.cursorLeft.setOnTouchListener(this)
        binding.cursorRight.setOnTouchListener(this)
        // 上屏视频画面只负责显示与长按临时 2× 倍速；单击不切换播放/暂停。
        binding.videoContainer.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    view.removeCallbacks(videoLongPressRunnable)
                    view.postDelayed(videoLongPressRunnable, 450L)
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    view.removeCallbacks(videoLongPressRunnable)
                    stopVideoLongPressBoost()
                }
            }
            true
        }
        binding.videoContainer.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            applyVideoAspectLayout()
            if (videoPortraitMode && isDualPortraitDisplayed()) {
                cancelVideoPortraitOrientationCheck()
            }
        }
        binding.dualMangaView.apply {
            screenIndex = 0
            controller = dualMangaController
        }
        binding.readView.setDualScrollListener {
            if (dualPortraitMode && ReadBook.book?.isImage != true &&
                !isDualPortraitDisplayed()
            ) {
                syncDualNovelLowerScroll()
            }
        }
        dualMangaController.onTurnPage = { next ->
            if (dualMangaActive) {
                // ReadView 在漫画模式下不可见，keyPage 依赖翻页动画结束才会推进
                // 阅读页；隐藏视图不会绘制，动画可能永远不结束。直接从 PageFactory
                // 推进，并跳过只有标题、没有图片的空白页。
                advanceMangaPage(next)
            }
        }
        window.setBackgroundDrawable(null)
        upScreenTimeOut()
        ReadBook.register(this)
        onBackPressedDispatcher.addCallback(this) {
            if (dualPortraitMode) {
                exitDualPortraitReading()
                return@addCallback
            }
            if (isShowingSearchResult) {
                exitSearchMenu()
                restoreLastBookProcess()
                return@addCallback
            }
            //拦截返回供恢复阅读进度
            if (ReadBook.lastBookProgress != null && confirmRestoreProcess != false) {
                restoreLastBookProcess()
                return@addCallback
            }
            if (BaseReadAloudService.isPlay()) {
                ReadAloud.pause(this@ReadBookActivity)
                toastOnUi(R.string.read_aloud_pause)
                return@addCallback
            }
            if (isAutoPage) {
                autoPageStop()
                return@addCallback
            }
            if (getPrefBoolean("disableReturnKey") && !menuLayoutIsVisible) {
                return@addCallback
            }
            finish()
        }
    }

    // ---- 双屏：阅读时下屏的章节 / 控制面板 ----

    private fun startDualScreenMonitor() {
        stopDualScreenMonitor()
        dualScreenMonitor = DualScreenHelper.Monitor(this) {
            handler.removeCallbacks(dualScreenRefreshRunnable)
            handler.postDelayed(dualScreenRefreshRunnable, 100L)
        }.also { it.start() }
    }

    private fun stopDualScreenMonitor() {
        dualScreenMonitor?.stop()
        dualScreenMonitor = null
        handler.removeCallbacks(dualScreenRefreshRunnable)
    }

    private fun syncDualScreenChrome() {
        val active = DualScreenHelper.isSupportedDevice(this)
        if (lastDualScreenActive != active) {
            lastDualScreenActive = active
            WindowCompat.setDecorFitsSystemWindows(window, !active)
            binding.readView.upStyle()
            upSystemUiVisibility()
        }
    }

    private fun refreshDualScreenState() {
        if (!dualPanelResumed || isFinishing || isDestroyed) return
        syncDualScreenChrome()
        if (DualScreenHelper.otherDisplay(this) == null) {
            if (dualPortraitMode) exitDualPortraitReading()
            dismissDualReaderPanel()
        } else {
            showDualReaderPanel()
        }
    }

    private fun showDualReaderPanel() {
        updateDualPortraitPageStep()
        if (!dualPanelResumed) return
        val targetBookUrl = dualTargetBookUrl
        val liveBook = ReadBook.book?.takeIf {
            targetBookUrl.isNullOrEmpty() || it.bookUrl == targetBookUrl
        }
        val book = liveBook ?: dualInitialBook?.takeIf {
            targetBookUrl.isNullOrEmpty() || it.bookUrl == targetBookUrl
        } ?: return
        val display = DualScreenHelper.otherDisplay(this) ?: return
        if (videoPlayer == null && !dualPortraitMode && !dualOrientationLocked &&
            requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        ) {
            // 双屏阅读默认横屏；竖屏模式由方向传感器（或手动按钮）触发。
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        var presentation = dualReaderPresentation
        if (presentation != null &&
            (!presentation.isShowing || presentation.bookUrl != book.bookUrl ||
                presentation.display?.displayId != display.displayId)
        ) {
            dismissDualReaderPanel()
            presentation = null
        }
        if (presentation == null) {
            val created = try {
                DualReaderPresentation(
                    this,
                    display,
                    object : DualReaderPresentation.Callback {
                        private fun canControl(): Boolean =
                            !menuLayoutIsVisible && !isShowingSearchResult

                        override fun onChapterSelected(index: Int) {
                            if (canControl()) viewModel.openChapter(index)
                        }

                        override fun onTurnPage(next: Boolean) {
                            if (canControl()) {
                                handleKeyPage(
                                    if (next) PageDirection.NEXT else PageDirection.PREV,
                                    false
                                )
                            }
                        }

                        override fun onPrevChapter() {
                            if (!canControl()) return
                            val index = ReadBook.durChapterIndex
                            if (index > 0) viewModel.openChapter(index - 1)
                        }

                        override fun onNextChapter() {
                            if (!canControl()) return
                            val index = ReadBook.durChapterIndex
                            if (index < ReadBook.chapterSize - 1) viewModel.openChapter(index + 1)
                        }

                        override fun onVideoPlayPause() {
                            if (canControl()) toggleVideoPlayback()
                        }

                        override fun onVideoSeekTo(positionMs: Long) {
                            if (canControl()) seekVideoTo(positionMs)
                        }

                        override fun onVideoSeekBy(deltaMs: Long) {
                            if (canControl()) seekVideoBy(deltaMs)
                        }

                        override fun onVideoPrevEpisode() {
                            if (!canControl()) return
                            val index = ReadBook.durChapterIndex
                            if (index > 0) viewModel.openChapter(index - 1)
                        }

                        override fun onVideoNextEpisode() {
                            if (!canControl()) return
                            val index = ReadBook.durChapterIndex
                            if (index < ReadBook.chapterSize - 1) viewModel.openChapter(index + 1)
                        }

                        override fun onVideoRatioToggle(fill: Boolean) {
                            if (canControl()) setVideoFill(fill)
                        }

                        override fun onVideoSpeedCycle() {
                            if (canControl()) cycleVideoSpeed()
                        }

                        override fun onVideoAutoNextToggle(enabled: Boolean) {
                            if (canControl()) setVideoAutoNext(enabled)
                        }

                        override fun onVideoRotate() {
                            if (canControl()) toggleVideoOrientation()
                        }

                        override fun onBack() {
                            if (dualPortraitMode) {
                                exitDualPortraitReading()
                            } else {
                                onBackPressedDispatcher.onBackPressed()
                            }
                        }

                        override fun isUpperConfigActive(): Boolean = dualConfigActive

                        override fun handleUpperConfigKey(event: KeyEvent): Boolean =
                            handleDualConfigKey(event)

                        override fun onOpenTtsTimer() {
                            openDualTtsTimer()
                        }

                        override fun onOpenStyleMenu() {
                            openDualReaderStyleMenu()
                        }

                        override fun onShowMenu() {
                            if (!isShowingSearchResult) showMenuBar()
                        }

                        override fun onToggleReadAloud() {
                            if (canControl()) this@ReadBookActivity.onClickReadAloud()
                        }

                        override fun onPrevSentence() {
                            ReadAloud.prevParagraph(this@ReadBookActivity)
                        }

                        override fun onNextSentence() {
                            ReadAloud.nextParagraph(this@ReadBookActivity)
                        }

                        override fun onStopReadAloud() {
                            ReadAloud.stop(this@ReadBookActivity)
                        }

                        override fun onSetReadAloudTimer(minute: Int) {
                            ReadAloud.setTimer(this@ReadBookActivity, minute)
                        }

                        override fun onReadAloudSpeedChanged() {
                            ReadAloud.upTtsSpeechRate(this@ReadBookActivity)
                        }

                        override fun onOpenReadAloudConfig() {
                            openDualConfig("tts")
                        }

                        override fun onOpenFontSelect() {
                            openDualConfig("font_select")
                        }

                        override fun onOpenPaddingConfig() {
                            openDualConfig("padding")
                        }

                        override fun onOpenBgTextConfig() {
                            openDualConfig("appearance")
                        }

                        override fun onOpenTipConfig() {
                            openDualConfig("tip")
                        }

                        override fun onOpenMoreSettings() {
                            openDualConfig("reader_more")
                        }

                        override fun onPageAnimChanged() {
                            this@ReadBookActivity.upPageAnim()
                            ReadBook.loadContent(false)
                        }

                        override fun onAutoPageToggle() {
                            if (this@ReadBookActivity.isDualAutoPage()) {
                                this@ReadBookActivity.autoPageStop()
                            } else {
                                this@ReadBookActivity.autoPage()
                            }
                        }

                        override fun isAutoPageEnabled(): Boolean =
                            this@ReadBookActivity.isDualAutoPage()

                        override fun onRequestReadTime() {
                            val currentBook = ReadBook.book ?: return
                            val panel = this@ReadBookActivity.dualReaderPresentation ?: return
                            if (panel.bookUrl != currentBook.bookUrl) return
                            this@ReadBookActivity.dualReadTimeBookUrl = currentBook.bookUrl
                            this@ReadBookActivity.loadDualReadTime(currentBook, panel)
                        }

                        override fun onOpenNotificationAccess() {
                            this@ReadBookActivity.openDualNotificationAccess()
                        }

                        override fun onEnterDualPortraitReading() {
                            this@ReadBookActivity.enterDualPortraitReading()
                        }

                        override fun onExitDualPortraitReading() {
                            this@ReadBookActivity.exitDualPortraitReading()
                        }

                        override fun onDualPortraitOrientationBlocked() {
                            this@ReadBookActivity.showDualPortraitForceLandscapeReminder()
                        }

                        override fun onDualPortraitPageModeChanged() {
                            this@ReadBookActivity.updateDualPortraitPageStep()
                        }

                        override fun onToggleOrientationLock() {
                            this@ReadBookActivity.toggleDualOrientationLock()
                        }

                        override fun onLowerNovelScrollProgress(delta: Float) {
                            this@ReadBookActivity.handleLowerNovelScrollProgress(delta)
                        }
                    },
                    dualMangaController
                )
            } catch (e: Exception) {
                AppLog.put("创建下屏阅读面板失败", e)
                return
            }
            created.setOnDismissListener {
                if (dualReaderPresentation === created) {
                    dualReaderPresentation = null
                    dualChaptersJob?.cancel()
                    dualChaptersJob = null
                    dualChaptersBookUrl = null
                    dualChaptersExpected = -1
                    dualChaptersRequest++
                    if (dualMangaActive) {
                        dualMangaActive = false
                        binding.dualMangaView.visibility = View.GONE
                        binding.readView.visibility =
                            if (videoPlayer != null) View.INVISIBLE else View.VISIBLE
                        dualMangaController.clear()
                    }
                }
            }
            try {
                created.show()
            } catch (e: Exception) {
                kotlin.runCatching { created.dismiss() }
                AppLog.put("打开下屏阅读面板失败", e)
                return
            }
            dualReaderPresentation = created
            created.setOrientationLocked(dualOrientationLocked)
            dualChaptersBookUrl = null
            dualChaptersExpected = -1
            presentation = created
        }
        val current = presentation ?: return
        // ReadBook 初始化在 IO 线程完成前，先用首页传入的书籍信息占位，
        // 这样进入阅读的瞬间下屏已经有阅读面板，不会露出桌面。
        val imageBook = book.isImage
        val dualContent = dualPortraitMode
        val topManga = dualContent && imageBook
        val lowerManga = dualContent && imageBook
        val contentPortrait = dualContent && isDualPortraitDisplayed()
        val chapterIndex = liveBook?.durChapterIndex ?: book.durChapterIndex
        val chapterTitle = if (liveBook != null) {
            ReadBook.curTextChapter?.title ?: book.durChapterTitle
        } else {
            book.durChapterTitle
        }
        val chapterCount = if (liveBook != null) ReadBook.chapterSize else book.totalChapterNum
        dualMangaActive = topManga
        binding.dualMangaView.visibility = if (topManga) View.VISIBLE else View.GONE
        binding.readView.visibility =
            if (topManga || videoPlayer != null) View.INVISIBLE else View.VISIBLE
        dualMangaController.setPortraitMode(contentPortrait)
        dualMangaController.setLowerScreenEnabled(lowerManga)
        current.setMangaMode(lowerManga)
        current.setVideoMode(videoPlayer != null)
        if (videoPlayer != null) {
            current.setVideoPortrait(videoPortraitMode)
        }
        if (topManga) {
            normalizeMangaCurrentPage()
            dualMangaController.setPages(
                book,
                mangaPageImageSources(0),
                mangaPageImageSources(1)
            )
        } else {
            dualMangaController.clear()
        }
        current.update(
            book,
            chapterIndex,
            chapterTitle,
            chapterCount
        )
        if (videoPlayer != null) updateDualVideoState()
        if (dualPortraitMode) {
            current.setDualContentOrientation(contentPortrait)
            current.setPortraitReadingMode(true)
            if (contentPortrait) {
                current.setPortraitOrientation(dualPortraitReverse)
                updateDualPortraitDirection(current)
            } else {
                dualPortraitReverse = false
                current.setPortraitOrientation(false)
            }
        }
        if (dualReadTimeBookUrl != book.bookUrl) {
            dualReadTimeBookUrl = book.bookUrl
            loadDualReadTime(book, current)
        }
        if (liveBook != null && (
                dualChaptersBookUrl != book.bookUrl ||
                    (dualChaptersJob?.isActive != true && dualChaptersExpected != chapterCount)
                )
        ) {
            loadDualChapters(book, current)
        }
        applyDualPageAnimConfig()
        syncDualNovelLowerScroll()
        refreshDualNovelLayoutState()
        startDualOrientationSensor()
    }

    private fun refreshDualNovelLayoutState() {
        val enabled = dualPortraitMode && isDualPortraitDisplayed() &&
            getPrefBoolean(PreferKey.dualPortraitDoublePage) &&
            ReadBook.book?.isImage != true && videoPlayer == null
        val landscapeFullPage = dualPortraitMode && !isDualPortraitDisplayed() &&
            ReadBook.pageAnim() == PageAnim.scrollPageAnim &&
            ReadBook.book?.isImage != true && videoPlayer == null
        val portraitImageFit = dualPortraitMode && isDualPortraitDisplayed() &&
            ReadBook.book?.isImage != true && videoPlayer == null
        val changed = DualNovelLayoutState.update(
            this,
            enabled,
            dualPortraitReverse,
            landscapeFullPage,
            portraitImageFit
        )
        binding.readView.dualPortraitPageScroll = portraitImageFit
        if (changed && ReadBook.book != null) {
            ReadBook.reloadForLayoutMode()
        }
    }

    private fun syncDualNovelLowerScroll() {
        val presentation = dualReaderPresentation ?: return
        if (!dualPortraitMode || ReadBook.book?.isImage == true ||
            isDualPortraitDisplayed()
        ) {
            return
        }
        val chapter = ReadBook.durChapterIndex
        val page = ReadBook.durPageIndex
        if (chapter != dualNovelPreviewChapter || page != dualNovelPreviewPage) {
            dualNovelPreviewChapter = chapter
            dualNovelPreviewPage = page
            presentation.updatePortraitPreview()
        }
        val height = binding.readView.currentScrollHeight().coerceAtLeast(1)
        val progress = (-binding.readView.currentScrollOffset().toFloat() / height)
            .coerceIn(0f, 1f)
        presentation.updatePortraitScroll(progress)
    }

    private fun handleLowerNovelScrollProgress(delta: Float) {
        if (!dualPortraitMode || ReadBook.book?.isImage == true ||
            isDualPortraitDisplayed()
        ) {
            return
        }
        val height = binding.readView.currentScrollHeight().coerceAtLeast(1)
        val offset = (-delta * height).roundToInt()
        if (offset != 0) {
            binding.readView.scrollByDual(offset)
        }
    }

    private fun loadDualReadTime(book: Book, presentation: DualReaderPresentation) {
        dualReadTimeJob?.cancel()
        dualReadTimeJob = lifecycleScope.launch {
            val time = withContext(IO) {
                try {
                    appDb.readRecordDao.getReadTime(book.name) ?: 0L
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLog.put("读取下屏阅读时长失败", e)
                    0L
                }
            }
            if (dualReaderPresentation === presentation && presentation.isShowing) {
                presentation.updateReadTime(time)
            }
        }
    }

    private fun loadDualChapters(book: Book, presentation: DualReaderPresentation) {
        dualChaptersJob?.cancel()
        val request = ++dualChaptersRequest
        dualChaptersBookUrl = book.bookUrl
        dualChaptersExpected = ReadBook.chapterSize
        dualChaptersJob = lifecycleScope.launch {
            val chapters = withContext(IO) {
                try {
                    appDb.bookChapterDao.getChapterList(book.bookUrl)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    AppLog.put("读取下屏目录失败", e)
                    emptyList()
                }
            }
            if (dualReaderPresentation === presentation &&
                dualChaptersRequest == request &&
                presentation.isShowing
            ) {
                presentation.submitChapters(chapters, ReadBook.durChapterIndex)
            }
        }
    }

    private fun dismissDualReaderPanel() {
        dualChaptersRequest++
        dualChaptersJob?.cancel()
        dualChaptersJob = null
        dualChaptersBookUrl = null
        dualChaptersExpected = -1
        dualReadTimeJob?.cancel()
        dualReadTimeJob = null
        dualReadTimeBookUrl = null
        stopDualOrientationSensor()
        val pageAnimChanged = restoreDualPageAnimConfig()
        val presentation = dualReaderPresentation ?: return
        dualReaderPresentation = null
        if (dualMangaActive) {
            dualMangaActive = false
            binding.dualMangaView.visibility = View.GONE
            binding.readView.visibility =
                if (videoPlayer != null) View.INVISIBLE else View.VISIBLE
            dualMangaController.clear()
        }
        try {
            presentation.dismiss()
        } catch (e: Exception) {
            AppLog.put("关闭下屏阅读面板失败", e)
        }
        if (pageAnimChanged && dualPanelResumed && ReadBook.book != null) {
            binding.readView.upPageAnim()
            ReadBook.loadContent(false)
        }
    }

    private fun updateDualReaderPanel() {
        if (dualPanelResumed) showDualReaderPanel()
    }

    private fun findVideoUrl(): String? {
        if (ReadBook.book?.isImage == true) return null
        val chapter = ReadBook.curTextChapter ?: return null
        val text = buildString {
            val count = minOf(chapter.pageSize, 8)
            for (i in 0 until count) {
                chapter.getPage(i)?.text?.let { append(it).append('\n') }
            }
        }.replace("\\/", "/").replace("&amp;", "&")
        return videoUrlRegex.find(text)?.value?.trimEnd(')', ']', '}', ',', '，', '。', '”', '"')
    }

    private fun updateVideoForCurrentChapter() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            handler.post { updateVideoForCurrentChapter() }
            return
        }
        if (isFinishing || isDestroyed) return
        if (ReadBook.book?.isImage == true) {
            if (videoPlayer != null) stopVideoPlayback()
            return
        }
        val url = findVideoUrl()
        if (url == null) {
            if (videoPlayer != null) stopVideoPlayback()
            return
        }
        if (url == videoUrl && videoPlayer != null) return
        startVideoPlayback(url)
    }

    @SuppressLint("UnsafeOptInUsageError")
    private fun startVideoPlayback(url: String) {
        if (dualPortraitMode) {
            exitDualPortraitReading()
        }
        stopVideoPlayback()
        if (videoOrientationRestore == null) {
            videoOrientationRestore = requestedOrientation
        }
        videoPortraitMode = false
        videoOrientationManual = false
        videoOrientationAutoDone = false
        videoPortraitReminderShown = false
        cancelVideoPortraitOrientationCheck()
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        binding.videoContainer.visibility = View.VISIBLE
        binding.readView.visibility = View.INVISIBLE
        videoUrl = url
        videoHintShown = false
        videoAspectRatio = 0f
        videoBoostActive = false
        videoBuffering = true
        videoErrorText = null
        videoEndedHandled = false
        showVideoStatus(getString(R.string.dual_video_loading), false)
        val headers: Map<String, String> = runCatching {
            ReadBook.bookSource?.getHeaderMap(true) ?: emptyMap<String, String>()
        }.getOrDefault(emptyMap())
        val player = ExoPlayerHelper.createVideoPlayer(this, headers)
        videoPlayer = player
        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (videoPlayer !== player) return
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        videoBuffering = true
                        if (!player.isPlaying) {
                            showVideoStatus(getString(R.string.dual_video_loading), false)
                        }
                    }

                    Player.STATE_READY -> {
                        videoBuffering = false
                        if (!videoHintShown) {
                            videoHintShown = true
                            showVideoStatus(
                                getString(R.string.dual_video_hint),
                                true,
                                3000
                            )
                        }
                    }

                    Player.STATE_ENDED -> {
                        videoBuffering = false
                        showVideoStatus(getString(R.string.dual_video_ended), false)
                        if (videoAutoNext && !videoEndedHandled) {
                            videoEndedHandled = true
                            val nextIndex = ReadBook.durChapterIndex + 1
                            if (nextIndex < ReadBook.chapterSize) {
                                viewModel.openChapter(nextIndex)
                            }
                        }
                    }
                }
                updateDualVideoState(player)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (videoPlayer !== player) return
                updateDualVideoState(player)
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoPlayer !== player) return
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspectRatio = videoSize.width.toFloat() / videoSize.height
                    applyVideoAspectLayout()
                    maybeAutoVideoOrientation(videoSize)
                }
                updateDualVideoState(player)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (videoPlayer !== player) return
                videoBuffering = false
                val detail = error.errorCodeName.ifBlank { error.localizedMessage.orEmpty() }
                videoErrorText = if (detail.isBlank()) {
                    getString(R.string.dual_video_error)
                } else {
                    "${getString(R.string.dual_video_error)}: $detail"
                }
                showVideoStatus(videoErrorText.orEmpty(), false)
                updateDualVideoState(player)
            }
        })
        player.setVideoTextureView(binding.videoTexture)
        player.setMediaItem(
            MediaItem.Builder()
                .setUri(url)
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .build()
        )
        player.setPlaybackParameters(PlaybackParameters(videoFixedSpeed))
        player.playWhenReady = true
        player.prepare()
        applyVideoAspectLayout()
        dualReaderPresentation?.setVideoMode(true)
        dualReaderPresentation?.setVideoPortrait(videoPortraitMode)
        updateDualVideoState(player)
        updateDualReaderPanel()
        handler.removeCallbacks(videoProgressRunnable)
        handler.post(videoProgressRunnable)
    }

    @SuppressLint("UnsafeOptInUsageError")
    private fun stopVideoPlayback() {
        handler.removeCallbacks(videoProgressRunnable)
        binding.videoContainer.removeCallbacks(videoLongPressRunnable)
        cancelVideoPortraitOrientationCheck()
        videoPortraitRequestId++
        val restoreOrientation = videoOrientationRestore
        videoOrientationRestore = null
        if (restoreOrientation != null) {
            requestedOrientation = restoreOrientation
        }
        videoPortraitMode = false
        videoOrientationManual = false
        videoOrientationAutoDone = false
        videoPortraitReminderShown = false
        videoBoostActive = false
        videoBuffering = false
        videoErrorText = null
        videoEndedHandled = false
        videoAspectRatio = 0f
        dualReaderPresentation?.setVideoMode(false)
        dualReaderPresentation?.setVideoPortrait(false)
        val player = videoPlayer
        videoPlayer = null
        player?.release()
        videoUrl = null
        videoPausedByLifecycle = false
        videoHintShown = false
        videoStatusHideJob?.let { handler.removeCallbacks(it) }
        videoStatusHideJob = null
        binding.videoContainer.visibility = View.GONE
        binding.tvVideoStatus.visibility = View.GONE
        binding.videoTexture.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        if (!dualMangaActive) {
            binding.readView.visibility = View.VISIBLE
        }
    }

    private fun maybeAutoVideoOrientation(videoSize: VideoSize) {
        if (videoPlayer == null || videoOrientationManual || videoOrientationAutoDone) {
            return
        }
        if (videoSize.width <= 0 || videoSize.height <= 0) return
        videoOrientationAutoDone = true
        val rotated = videoSize.unappliedRotationDegrees % 180 != 0
        val width = if (rotated) videoSize.height else videoSize.width
        val height = if (rotated) videoSize.width else videoSize.height
        val portrait = height > width
        if (portrait != videoPortraitMode) {
            applyVideoOrientation(portrait)
        }
    }

    private fun toggleVideoOrientation() {
        if (videoPlayer == null) return
        videoOrientationManual = true
        videoOrientationAutoDone = true
        applyVideoOrientation(!videoPortraitMode)
    }

    /**
     * 视频播放模式使用独立于双屏阅读的方向；竖屏请求被系统强制横屏拦住时
     * 回退到横屏，并复用双屏阅读已有的强制横屏提示。
     */
    private fun applyVideoOrientation(portrait: Boolean) {
        if (videoPlayer == null) return
        videoPortraitRequestId++
        videoPortraitMode = portrait
        videoPortraitReminderShown = false
        cancelVideoPortraitOrientationCheck()
        requestedOrientation = if (portrait) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        dualReaderPresentation?.setVideoPortrait(portrait)
        binding.videoContainer.post { applyVideoAspectLayout() }
        if (portrait) {
            scheduleVideoPortraitOrientationCheck(videoPortraitRequestId)
        }
    }

    private fun scheduleVideoPortraitOrientationCheck(requestId: Int) {
        cancelVideoPortraitOrientationCheck()
        var attempts = 0
        val check = object : Runnable {
            override fun run() {
                videoPortraitOrientationCheck = null
                if (requestId != videoPortraitRequestId) return
                if (videoPlayer == null || !videoPortraitMode ||
                    isFinishing || isDestroyed
                ) {
                    return
                }
                if (isDualPortraitDisplayed()) return
                attempts++
                if (attempts < VIDEO_PORTRAIT_CHECK_MAX_ATTEMPTS) {
                    videoPortraitOrientationCheck = this
                    window.decorView.postDelayed(this, VIDEO_PORTRAIT_CHECK_INTERVAL_MS)
                    return
                }
                showVideoPortraitForceLandscapeReminder()
                videoPortraitMode = false
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                dualReaderPresentation?.setVideoPortrait(false)
                binding.videoContainer.post { applyVideoAspectLayout() }
            }
        }
        videoPortraitOrientationCheck = check
        window.decorView.postDelayed(check, VIDEO_PORTRAIT_CHECK_DELAY_MS)
    }

    private fun cancelVideoPortraitOrientationCheck() {
        videoPortraitOrientationCheck?.let {
            window.decorView.removeCallbacks(it)
        }
        videoPortraitOrientationCheck = null
    }

    private fun showVideoPortraitForceLandscapeReminder() {
        if (videoPlayer == null || isFinishing || isDestroyed) return
        if (videoPortraitReminderShown) return
        videoPortraitReminderShown = true
        longToastOnUi(R.string.dual_portrait_force_landscape_hint)
    }

    private fun toggleVideoPlayback() {
        val player = videoPlayer ?: return
        if (player.playWhenReady) {
            player.pause()
            showVideoStatus(getString(R.string.dual_video_paused), true)
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
                videoEndedHandled = false
            }
            player.play()
            showVideoStatus(getString(R.string.dual_video_playing), true)
        }
        updateDualVideoState(player)
    }

    private fun seekVideoBy(deltaMs: Long) {
        val player = videoPlayer ?: return
        val duration = player.duration.takeIf { it > 0L } ?: 0L
        var target = (player.currentPosition + deltaMs).coerceAtLeast(0L)
        if (duration > 0L) target = target.coerceAtMost(duration)
        player.seekTo(target)
        updateDualVideoState(player)
    }

    private fun seekVideoTo(positionMs: Long) {
        val player = videoPlayer ?: return
        val duration = player.duration.takeIf { it > 0L } ?: 0L
        var target = positionMs.coerceAtLeast(0L)
        if (duration > 0L) target = target.coerceAtMost(duration)
        player.seekTo(target)
        updateDualVideoState(player)
    }

    private fun setVideoFill(fill: Boolean) {
        if (videoFillScreen == fill) return
        videoFillScreen = fill
        applyVideoAspectLayout()
        updateDualVideoState()
    }

    private fun cycleVideoSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val index = speeds.indexOfFirst { kotlin.math.abs(it - videoFixedSpeed) < 0.01f }
        videoFixedSpeed = speeds[(index + 1).mod(speeds.size)]
        applyVideoPlaybackSpeed()
        updateDualVideoState()
    }

    private fun setVideoAutoNext(enabled: Boolean) {
        videoAutoNext = enabled
        updateDualVideoState()
    }

    private fun applyVideoPlaybackSpeed() {
        val speed = if (videoBoostActive) 2.0f else videoFixedSpeed
        videoPlayer?.setPlaybackParameters(PlaybackParameters(speed))
    }

    private fun startVideoLongPressBoost() {
        if (videoPlayer == null) return
        videoBoostActive = true
        applyVideoPlaybackSpeed()
        showVideoStatus("2.0× 倍速", true, 900)
        updateDualVideoState()
    }

    private fun stopVideoLongPressBoost() {
        if (!videoBoostActive) return
        videoBoostActive = false
        applyVideoPlaybackSpeed()
        updateDualVideoState()
    }

    private fun applyVideoAspectLayout() {
        val container = binding.videoContainer
        val texture = binding.videoTexture
        val width = container.width
        val height = container.height
        if (width <= 0 || height <= 0) return
        val params = if (!videoFillScreen && videoAspectRatio > 0f) {
            val containerAspect = width.toFloat() / height
            var textureWidth = width
            var textureHeight = height
            if (videoAspectRatio > containerAspect) {
                textureHeight = (width / videoAspectRatio).toInt().coerceAtLeast(1)
            } else {
                textureWidth = (height * videoAspectRatio).toInt().coerceAtLeast(1)
            }
            FrameLayout.LayoutParams(textureWidth, textureHeight, Gravity.CENTER)
        } else {
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
                Gravity.CENTER
            )
        }
        texture.layoutParams = params
    }

    private fun updateDualVideoState(player: ExoPlayer? = videoPlayer) {
        val currentPlayer = player ?: return
        val duration = currentPlayer.duration.takeIf { it > 0L } ?: 0L
        val playing = currentPlayer.playWhenReady &&
            currentPlayer.playbackState != Player.STATE_ENDED
        dualReaderPresentation?.updateVideoState(
            playing = playing,
            positionMs = currentPlayer.currentPosition,
            durationMs = duration,
            speed = videoFixedSpeed,
            boosting = videoBoostActive,
            fill = videoFillScreen,
            autoNext = videoAutoNext,
            buffering = videoBuffering,
            error = videoErrorText
        )
    }

    private fun showVideoStatus(
        text: String,
        autoHide: Boolean,
        durationMs: Long = 1800L
    ) {
        videoStatusHideJob?.let { handler.removeCallbacks(it) }
        videoStatusHideJob = null
        binding.tvVideoStatus.text = text
        binding.tvVideoStatus.visibility = View.VISIBLE
        if (autoHide) {
            val hide = Runnable {
                videoStatusHideJob = null
                binding.tvVideoStatus.visibility = View.GONE
            }
            videoStatusHideJob = hide
            handler.postDelayed(hide, durationMs)
        }
    }

    private fun pageImageSources(page: TextPage?): List<String> {
        return page?.lines?.flatMap { line ->
            line.columns.filterIsInstance<ImageColumn>().map { it.src }
        } ?: emptyList()
    }

    private fun mangaPageImageSources(offset: Int): List<String> {
        val chapter = ReadBook.curTextChapter ?: return emptyList()
        var pageIndex = ReadBook.durPageIndex + offset
        // offset=0 只取当前页，避免“当前页没有图片”时阅读进度长期停在文字页。
        if (offset <= 0) {
            if (pageIndex !in 0 until chapter.pageSize) return emptyList()
            return pageImageSources(chapter.getPage(pageIndex))
        }
        var targetChapter = chapter
        var allowNextChapter = true
        var guard = 0
        while (guard++ < 32) {
            if (pageIndex < 0) return emptyList()
            if (pageIndex >= targetChapter.pageSize) {
                if (!allowNextChapter) return emptyList()
                val next = ReadBook.nextTextChapter ?: return emptyList()
                pageIndex = if (targetChapter.pageSize > 0) {
                    pageIndex - targetChapter.pageSize
                } else {
                    0
                }
                targetChapter = next
                allowNextChapter = false
            }
            val images = pageImageSources(targetChapter.getPage(pageIndex))
            if (images.isNotEmpty()) return images
            pageIndex++
        }
        return emptyList()
    }

    /** 漫画章节的开头/卷首可能只有标题文字，没有图片；跳过这些空白页。 */
    private fun normalizeMangaCurrentPage() {
        if (!dualMangaActive) return
        val factory = binding.readView.pageFactory
        var guard = 0
        while (mangaPageImageSources(0).isEmpty() && guard++ < 32 && factory.hasNext()) {
            if (!factory.moveToNext(upContent = true)) break
        }
    }

    private fun advanceMangaPage(next: Boolean) {
        val factory = binding.readView.pageFactory
        var moved = if (next) {
            factory.moveToNext(upContent = true)
        } else {
            factory.moveToPrev(upContent = true)
        }
        if (!moved) return
        var guard = 0
        while (mangaPageImageSources(0).isEmpty() && guard++ < 32) {
            val nextMoved = if (next) {
                factory.moveToNext(upContent = true)
            } else {
                factory.moveToPrev(upContent = true)
            }
            if (!nextMoved) break
        }
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        viewModel.initReadBookConfig(intent)
        Looper.myQueue().addIdleHandler {
            viewModel.initData(intent)
            false
        }
        justInitData = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        dualTargetBookUrl = intent.getStringExtra("bookUrl")
        dualInitialBook = intent.getParcelableExtra<Book>("book")
        viewModel.initData(intent)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        upSystemUiVisibility()
        if (hasFocus) {
            binding.readMenu.upBrightnessState()
        } else {
            if (dualReaderPresentation?.isShowing != true) {
                stopJoystickScroll()
            }
            if (!menuLayoutIsVisible) {
                ReadBook.cancelPreDownloadTask()
            }
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        upSystemUiVisibility()
        binding.readView.upStatusBar()
        if (dualPortraitMode) {
            val actualPortrait = newConfig.orientation == Configuration.ORIENTATION_PORTRAIT
            dualNovelPreviewChapter = Int.MIN_VALUE
            dualNovelPreviewPage = Int.MIN_VALUE
            if (actualPortrait) {
                cancelDualPortraitOrientationCheck()
                updateDualPortraitDirection()
            } else {
                dualPortraitReverse = false
                dualReaderPresentation?.setPortraitOrientation(false)
            }
            binding.readView.post {
                if (!dualPortraitMode) return@post
                if (actualPortrait) updateDualPortraitDirection()
                showDualReaderPanel()
                dualReaderPresentation?.upStyleState()
                dualReaderPresentation?.updatePortraitPreview()
                applyDualPageAnimConfig()
            }
        }
        if (videoPlayer != null) {
            binding.videoContainer.post { applyVideoAspectLayout() }
            dualReaderPresentation?.setVideoPortrait(videoPortraitMode)
            if (videoPortraitMode && isDualPortraitDisplayed()) {
                cancelVideoPortraitOrientationCheck()
            }
        }
    }

    override fun onTopResumedActivityChanged(isTopResumedActivity: Boolean) {
        if (!isTopResumedActivity) {
            ReadBook.cancelPreDownloadTask()
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onResume() {
        super.onResume()
        if (videoPausedByLifecycle) {
            videoPausedByLifecycle = false
            videoPlayer?.play()
        }
        ReadBook.readStartTime = System.currentTimeMillis()
        if (bookChanged) {
            bookChanged = false
            ReadBook.callBack = this
            viewModel.initData(intent)
            justInitData = true
        } else {
            //web端阅读时，app处于阅读界面，本地记录会覆盖web保存的进度，在此处恢复
            ReadBook.webBookProgress?.let {
                ReadBook.setProgress(it)
                ReadBook.webBookProgress = null
            }
        }
        upSystemUiVisibility()
        registerReceiver(timeBatteryReceiver, timeBatteryReceiver.filter)
        binding.readView.upTime()
        screenOffTimerStart()
        // 网络监听，当从无网切换到网络环境时同步进度（注意注册的同时就会收到监听，因此界面激活时无需重复执行同步操作）
        networkChangedListener.register()
        networkChangedListener.onNetworkChanged = {
            // 当网络是可用状态且无需初始化时同步进度（初始化中已有同步进度逻辑）
            if (AppConfig.syncBookProgressPlus && NetworkUtils.isAvailable() && !justInitData && ReadBook.inBookshelf) {
                ReadBook.syncProgress({ progress -> sureNewProgress(progress) })
            }
        }
        dualPanelResumed = true
        startDualScreenMonitor()
        syncDualScreenChrome()
        showDualReaderPanel()
        startDualOrientationSensor()
        dualReaderPresentation?.upMusicState()
    }

    override fun onPause() {
        stopJoystickScroll()
        stopDualOrientationSensor()
        cancelDualPortraitOrientationCheck()
        cancelVideoPortraitOrientationCheck()
        // 恢复临时翻页配置，避免离开界面时把强制值写入书籍配置。
        restoreDualPageAnimConfig()
        stopDualScreenMonitor()
        stopVideoLongPressBoost()
        videoPlayer?.let {
            if (it.isPlaying) {
                videoPausedByLifecycle = true
                it.pause()
            }
        }
        closeDualConfig()
        dualPanelResumed = false
        super.onPause()
        autoPageStop()
        backupJob?.cancel()
        ReadBook.saveRead()
        ReadBook.cancelPreDownloadTask()
        unregisterReceiver(timeBatteryReceiver)
        upSystemUiVisibility()
        if (!BuildConfig.DEBUG && ReadBook.inBookshelf) {
            if (AppConfig.syncBookProgressPlus) {
                ReadBook.syncProgress()
            } else {
                ReadBook.uploadProgress()
            }
        }
        if (!BuildConfig.DEBUG) {
            Backup.autoBack(this)
        }
        justInitData = false
        networkChangedListener.unRegister()
    }

    override fun onStop() {
        // 退出阅读时等宿主下屏先恢复，再撤掉阅读面板，避免下屏短暂露出桌面。
        dismissDualReaderPanel()
        super.onStop()
    }

    override fun onCompatCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.book_read, menu)
        menu.iconItemOnLongClick(R.id.menu_change_source) {
            PopupMenu(this, it).apply {
                inflate(R.menu.book_read_change_source)
                this.menu.applyOpenTint(this@ReadBookActivity)
                setOnMenuItemClickListener(this@ReadBookActivity)
            }.show()
        }
        menu.iconItemOnLongClick(R.id.menu_refresh) {
            PopupMenu(this, it).apply {
                inflate(R.menu.book_read_refresh)
                this.menu.applyOpenTint(this@ReadBookActivity)
                setOnMenuItemClickListener(this@ReadBookActivity)
            }.show()
        }
        binding.readMenu.refreshMenuColorFilter()
        return super.onCompatCreateOptionsMenu(menu)
    }

    override fun onPrepareOptionsMenu(menu: Menu): Boolean {
        this.menu = menu
        upMenu()
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onMenuOpened(featureId: Int, menu: Menu): Boolean {
        menu.findItem(R.id.menu_same_title_removed)?.isChecked =
            ReadBook.curTextChapter?.sameTitleRemoved == true
        return super.onMenuOpened(featureId, menu)
    }

    /**
     * 更新菜单
     */
    private fun upMenu() {
        val menu = menu ?: return
        val book = ReadBook.book ?: return
        val onLine = !book.isLocal
        for (i in 0 until menu.size) {
            val item = menu[i]
            when (item.groupId) {
                R.id.menu_group_on_line -> item.isVisible = onLine
                R.id.menu_group_local -> item.isVisible = !onLine
                R.id.menu_group_text -> item.isVisible = book.isLocalTxt
                R.id.menu_group_epub -> item.isVisible = book.isEpub
                else -> when (item.itemId) {
                    R.id.menu_enable_replace -> item.isChecked = book.getUseReplaceRule()
                    R.id.menu_re_segment -> item.isChecked = book.getReSegment()
//                    R.id.menu_enable_review -> {
//                        item.isVisible = BuildConfig.DEBUG
//                        item.isChecked = AppConfig.enableReview
//                    }

                    R.id.menu_reverse_content -> item.isVisible = onLine
                    R.id.menu_del_ruby_tag -> item.isChecked = book.getDelTag(Book.rubyTag)
                    R.id.menu_del_h_tag -> item.isChecked = book.getDelTag(Book.hTag)
                }
            }
        }
        lifecycleScope.launch {
            val show = ReadBook.inBookshelf && withContext(IO) {
                AppWebDav.isOk
            }
            menu.findItem(R.id.menu_get_progress)?.isVisible = show
            menu.findItem(R.id.menu_cover_progress)?.isVisible = show
        }
    }

    /**
     * 菜单
     */
    override fun onCompatOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_change_source,
            R.id.menu_book_change_source -> {
                binding.readMenu.runMenuOut()
                ReadBook.book?.let {
                    showDialogFragment(ChangeBookSourceDialog(it.name, it.author))
                }
            }

            R.id.menu_chapter_change_source -> lifecycleScope.launch {
                val book = ReadBook.book ?: return@launch
                val chapter =
                    appDb.bookChapterDao.getChapter(book.bookUrl, ReadBook.durChapterIndex)
                        ?: return@launch
                binding.readMenu.runMenuOut()
                showDialogFragment(
                    ChangeChapterSourceDialog(book.name, book.author, chapter.index, chapter.title)
                )
            }

            R.id.menu_refresh,
            R.id.menu_refresh_dur -> {
                if (ReadBook.bookSource == null) {
                    upContent()
                } else {
                    ReadBook.book?.let {
                        ReadBook.curTextChapter = null
                        binding.readView.upContent()
                        viewModel.refreshContentDur(it)
                    }
                }
            }

            R.id.menu_refresh_after -> {
                if (ReadBook.bookSource == null) {
                    upContent()
                } else {
                    ReadBook.book?.let {
                        ReadBook.clearTextChapter()
                        binding.readView.upContent()
                        viewModel.refreshContentAfter(it)
                    }
                }
            }

            R.id.menu_refresh_all -> {
                if (ReadBook.bookSource == null) {
                    upContent()
                } else {
                    ReadBook.book?.let {
                        refreshContentAll(it)
                    }
                }
            }

            R.id.menu_download -> showDownloadDialog()
            R.id.menu_add_bookmark -> addBookmark()
            R.id.menu_simulated_reading -> showSimulatedReading()
            R.id.menu_edit_content -> showDialogFragment(ContentEditDialog())
            R.id.menu_update_toc -> ReadBook.book?.let {
                if (it.isEpub) {
                    BookHelp.clearCache(it)
                    EpubFile.clear()
                }
                if (it.isMobi) {
                    MobiFile.clear()
                }
                loadChapterList(it)
            }

            R.id.menu_enable_replace -> changeReplaceRuleState()
            R.id.menu_re_segment -> ReadBook.book?.let {
                it.setReSegment(!it.getReSegment())
                item.isChecked = it.getReSegment()
                ReadBook.loadContent(false)
            }

//            R.id.menu_enable_review -> {
//                AppConfig.enableReview = !AppConfig.enableReview
//                item.isChecked = AppConfig.enableReview
//                ReadBook.loadContent(false)
//            }

            R.id.menu_del_ruby_tag -> ReadBook.book?.let {
                item.isChecked = !item.isChecked
                if (item.isChecked) {
                    it.addDelTag(Book.rubyTag)
                } else {
                    it.removeDelTag(Book.rubyTag)
                }
                refreshContentAll(it)
            }

            R.id.menu_del_h_tag -> ReadBook.book?.let {
                item.isChecked = !item.isChecked
                if (item.isChecked) {
                    it.addDelTag(Book.hTag)
                } else {
                    it.removeDelTag(Book.hTag)
                }
                refreshContentAll(it)
            }

            R.id.menu_page_anim -> showPageAnimConfig {
                upPageAnim()
                ReadBook.loadContent(false)
            }

            R.id.menu_log -> showDialogFragment<AppLogDialog>()
            R.id.menu_toc_regex -> showDialogFragment(
                TxtTocRuleDialog(ReadBook.book?.tocUrl)
            )

            R.id.menu_reverse_content -> ReadBook.book?.let {
                viewModel.reverseContent(it)
            }

            R.id.menu_set_charset -> showCharsetConfig()
            R.id.menu_image_style -> {
                val imgStyles =
                    arrayListOf(
                        Book.imgStyleDefault, Book.imgStyleFull, Book.imgStyleText,
                        Book.imgStyleSingle
                    )
                selector(
                    R.string.image_style,
                    imgStyles
                ) { _, index ->
                    val imageStyle = imgStyles[index]
                    ReadBook.book?.setImageStyle(imageStyle)
                    if (imageStyle == Book.imgStyleSingle) {
                        ReadBook.book?.setPageAnim(0)  // 切换图片样式single后，自动切换为覆盖
                        upPageAnim()
                    }
                    ReadBook.loadContent(false)
                }
            }

            R.id.menu_get_progress -> ReadBook.book?.let {
                viewModel.syncBookProgress(it) { progress ->
                    sureSyncProgress(progress)
                }
            }

            R.id.menu_cover_progress -> ReadBook.book?.let {
                ReadBook.uploadProgress(true) { toastOnUi(R.string.upload_book_success) }
            }

            R.id.menu_same_title_removed -> {
                ReadBook.book?.let {
                    val contentProcessor = ContentProcessor.get(it)
                    val textChapter = ReadBook.curTextChapter
                    if (textChapter != null
                        && !textChapter.sameTitleRemoved
                        && !contentProcessor.removeSameTitleCache.contains(
                            textChapter.chapter.getFileName("nr")
                        )
                    ) {
                        toastOnUi("未找到可移除的重复标题")
                    }
                }
                viewModel.reverseRemoveSameTitle()
            }

            R.id.menu_effective_replaces -> showDialogFragment<EffectiveReplacesDialog>()

            R.id.menu_help -> showHelp()
        }
        return super.onCompatOptionsItemSelected(item)
    }

    private fun refreshContentAll(book: Book) {
        ReadBook.clearTextChapter()
        binding.readView.upContent()
        viewModel.refreshContentAll(book)
    }

    override fun onMenuItemClick(item: MenuItem): Boolean {
        return onCompatOptionsItemSelected(item)
    }

    /**
     * 双屏：上屏收到的方向键/A/L1/R1/Start 等交给下屏目录面板。
     * 用户配置为翻页键的按键仍优先走原有翻页逻辑；菜单/搜索/选字时不转发。
     */
    fun isDualConfigActive(): Boolean = dualConfigActive

    fun handleDualConfigKey(event: KeyEvent): Boolean {
        if (!dualConfigActive) return false
        return dualConfigShelf?.handleKey(event) ?: false
    }

    fun closeDualConfig() {
        dualConfigActive = false
        binding.flSecondary.visibility = View.GONE
    }

    private fun ensureDualConfigShelf(): DualShelfPresentation? {
        dualConfigShelf?.let { return it }
        @Suppress("DEPRECATION")
        val display = windowManager.defaultDisplay
        return try {
            val created = DualShelfPresentation(dualConfigHost, display, embeddedUpper = true)
            val root = created.takeEmbeddedRoot()
            binding.flSecondary.addView(root)
            dualConfigShelf = created
            created
        } catch (e: Exception) {
            AppLog.put("创建阅读上屏配置页失败", e)
            toastOnUi("${e.javaClass.simpleName}: ${e.localizedMessage ?: ""}")
            null
        }
    }

    private fun openDualConfig(pageKey: String) {
        val config = ensureDualConfigShelf() ?: return
        if (!config.openEmbeddedPage(pageKey)) return
        dualConfigActive = true
        binding.flSecondary.visibility = View.VISIBLE
        binding.flSecondary.bringToFront()
    }

    private fun openDualChoice(title: String, labels: List<String>, onPick: (Int) -> Unit) {
        val config = ensureDualConfigShelf() ?: return
        config.openEmbeddedChoice(title, labels = labels) { index ->
            closeDualConfig()
            onPick(index)
        }
        dualConfigActive = true
        binding.flSecondary.visibility = View.VISIBLE
        binding.flSecondary.bringToFront()
    }

    private fun openDualTtsTimer() {
        val times = intArrayOf(0, 5, 10, 15, 30, 60, 90, 180)
        val labels = times.map { getString(R.string.timer_m, it) }
        openDualChoice(getString(R.string.set_timer), labels) { index ->
            val minute = times.getOrNull(index) ?: return@openDualChoice
            ReadAloud.setTimer(this, minute)
            dualReaderPresentation?.upTtsState()
        }
    }

    private fun openDualReaderStyleMenu() {
        openDualChoice(
            getString(R.string.dual_reader_style_title),
            listOf(getString(R.string.edit), getString(R.string.dual_reset_default))
        ) { index ->
            when (index) {
                0 -> openDualConfig("appearance")
                1 -> resetDualReaderStyle()
            }
        }
    }

    private fun resetDualReaderStyle() {
        val index = ReadBookConfig.styleSelect
        val old = ReadBookConfig.configList.getOrNull(index)
        if (index in ReadBookConfig.configList.indices) {
            ReadBookConfig.configList[index] = ReadBookConfig.Config(
                name = old?.name.orEmpty()
            )
        }
        ReadBookConfig.save()
        postEvent(EventBus.UP_CONFIG, arrayListOf(1, 2, 5, 8))
        dualReaderPresentation?.upStyleState()
    }

    private fun handleDualPanelKey(event: KeyEvent): Boolean {
        if (!dualPanelResumed) return false
        val panel = dualReaderPresentation ?: return false
        if (!panel.isShowing) return false
        // 弹窗显示时，左右键/确认键/返回键都必须先交给弹窗，
        // 不能让左右键被配置成翻页键后抢走上屏。
        if (panel.isReadingExitPromptShowing) {
            return panel.handleKey(event)
        }
        if (menuLayoutIsVisible || isShowingSearchResult || binding.readView.isTextSelected) {
            return false
        }
        val keyCode = event.keyCode
        if (dualMangaActive && panel.isMangaHome()) {
            val isDirection = keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                keyCode == KeyEvent.KEYCODE_PAGE_UP ||
                keyCode == KeyEvent.KEYCODE_PAGE_DOWN
            if (isDirection) {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    dualMangaController.handleDirection(keyCode, event.repeatCount)
                }
                return true
            }
        }
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BUTTON_START,
            KeyEvent.KEYCODE_BUTTON_L1,
            KeyEvent.KEYCODE_BUTTON_R1,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (isPrevKey(keyCode) || isNextKey(keyCode)) return false
                return panel.handleKey(event)
            }
        }
        return false
    }

    fun startDualScreenshot() {
        if (screenshotCapturing) return
        val lower = dualReaderPresentation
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
                        onShare = { DualScreenshotController.share(this@ReadBookActivity, uri) },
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

    fun isDualAutoPage(): Boolean = binding.readView.isAutoPage

    private fun openDualNotificationAccess() {
        val component = ComponentName(this, DualMusicNotificationListenerService::class.java)
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    component.flattenToString()
                )
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }
        try {
            startActivity(intent)
        } catch (e: Exception) {
            AppLog.put("打开通知使用权设置失败", e)
            try {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } catch (e2: Exception) {
                AppLog.put("打开通知使用权设置失败", e2)
            }
        }
    }

    override val curFontPath: String
        get() = ReadBookConfig.textFont

    override fun selectFont(path: String) {
        if (path != ReadBookConfig.textFont || path.isEmpty()) {
            ReadBookConfig.textFont = path
            postEvent(EventBus.UP_CONFIG, arrayListOf(2, 5))
        }
    }

    /**
     * 按键拦截,显示菜单
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (dualReaderPresentation?.isScreenshotResultShowing() == true) {
            return dualReaderPresentation?.handleKey(event) ?: true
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
        if (dualConfigActive) return handleDualConfigKey(event)
        if (videoPlayer != null && event.action == KeyEvent.ACTION_DOWN &&
            !menuLayoutIsVisible
        ) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_BUTTON_L1 -> {
                    seekVideoBy(-10_000L)
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    seekVideoBy(10_000L)
                    return true
                }
            }
        }
        if (videoPlayer != null && event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0 && !menuLayoutIsVisible
        ) {
            val videoKey = event.keyCode == KeyEvent.KEYCODE_BUTTON_X ||
                event.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
                (event.keyCode == KeyEvent.KEYCODE_BUTTON_A &&
                    dualReaderPresentation?.isShowing != true)
            if (videoKey) {
                toggleVideoPlayback()
                return true
            }
        }
        if (handleDualPanelKey(event)) return true
        val keyCode = event.keyCode
        val action = event.action
        val isDown = action == 0

        if (keyCode == KeyEvent.KEYCODE_MENU) {
            if (isDown && !binding.readMenu.canShowMenu) {
                binding.readMenu.runMenuIn()
                return true
            }
            if (!isDown && !binding.readMenu.canShowMenu) {
                binding.readMenu.canShowMenu = true
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    /**
     * 鼠标滚轮事件
     */
    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        // 手柄/摇杆事件优先在 Activity 层处理，避免被阅读视图或菜单子视图拦截。
        if (handleJoystickScrollEvent(ev)) {
            return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (handleJoystickScrollEvent(event)) {
            return true
        }
        if (0 != (event.source and InputDevice.SOURCE_CLASS_POINTER)) {
            if (event.action == MotionEvent.ACTION_SCROLL) {
                val axisValue = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
                LogUtils.d("onGenericMotionEvent", "axisValue = $axisValue")
                // 获得垂直坐标上的滚动方向
                if (axisValue < 0.0f) { // 滚轮向下滚
                    mouseWheelPage(PageDirection.NEXT)
                } else { // 滚轮向上滚
                    mouseWheelPage(PageDirection.PREV)
                }
                return true
            }
        }
        return super.onGenericMotionEvent(event)
    }

    fun handleJoystickScrollEvent(event: MotionEvent): Boolean {
        if (!isJoystickScrollAvailable()) return false
        val sources = event.source or (event.device?.sources ?: 0)
        if ((sources and InputDevice.SOURCE_CLASS_JOYSTICK) == 0 &&
            (sources and InputDevice.SOURCE_GAMEPAD) == 0
        ) {
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                val axis = rightStickVerticalValue(event)
                if (abs(axis) > JOYSTICK_SCROLL_DEADZONE) {
                    updateJoystickScroll(axis)
                    return true
                }
                if (joystickScrollLoopRunning) {
                    stopJoystickScroll()
                    return true
                }
            }

            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> {
                if (joystickScrollLoopRunning) {
                    stopJoystickScroll()
                    return true
                }
            }
        }
        return false
    }

    private fun rightStickVerticalValue(event: MotionEvent): Float {
        val ry = event.getAxisValue(MotionEvent.AXIS_RY)
        val rz = event.getAxisValue(MotionEvent.AXIS_RZ)
        return if (abs(rz) > abs(ry)) rz else ry
    }

    private fun isJoystickScrollAvailable(): Boolean {
        if (dualPortraitMode && isDualPortraitDisplayed()) return false
        val readScroll = binding.readView.isScroll &&
            ReadBook.pageAnim() == PageAnim.scrollPageAnim
        if (!readScroll && !dualMangaActive) return false
        if (menuLayoutIsVisible || isShowingSearchResult ||
            binding.readView.isTextSelected
        ) {
            return false
        }
        if (dualConfigActive || videoPlayer != null) return false
        if (isLocalScreenshotShowing() ||
            dualReaderPresentation?.isScreenshotResultShowing() == true
        ) {
            return false
        }
        return true
    }

    private fun joystickScrollSpeed(axis: Float): Float {
        val strength = ((abs(axis) - JOYSTICK_SCROLL_DEADZONE) /
            (1f - JOYSTICK_SCROLL_DEADZONE)).coerceIn(0f, 1f)
        if (strength <= 0f) return 0f
        val speed = strength * JOYSTICK_SCROLL_MAX_SPEED
        return if (axis < 0f) speed else -speed
    }

    private fun updateJoystickScroll(axis: Float) {
        if (abs(axis) <= JOYSTICK_SCROLL_DEADZONE) {
            stopJoystickScroll()
            return
        }
        val delegate = binding.readView.pageDelegate
        if (delegate?.isRunning == true) {
            delegate.abortAnim()
        }
        joystickScrollAxis = axis
        if (!joystickScrollLoopRunning) {
            joystickScrollLoopRunning = true
            joystickScrollRemainder = 0f
            joystickScrollLastFrameNs = System.nanoTime()
            binding.readView.postOnAnimation(joystickScrollRunnable)
        }
    }

    private fun stopJoystickScroll() {
        if (!joystickScrollLoopRunning && joystickScrollAxis == 0f) return
        joystickScrollLoopRunning = false
        joystickScrollAxis = 0f
        joystickScrollRemainder = 0f
        joystickScrollLastFrameNs = 0L
        binding.readView.removeCallbacks(joystickScrollRunnable)
    }

    /**
     * 按键事件
     */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (menuLayoutIsVisible) {
            return super.onKeyDown(keyCode, event)
        }
        val longPress = event.repeatCount > 0
        when {
            isPrevKey(keyCode) -> {
                handleKeyPage(PageDirection.PREV, longPress)
                return true
            }

            isNextKey(keyCode) -> {
                handleKeyPage(PageDirection.NEXT, longPress)
                return true
            }
        }
        when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> if (volumeKeyPage(PageDirection.PREV, longPress)) {
                return true
            }

            KeyEvent.KEYCODE_VOLUME_DOWN -> if (volumeKeyPage(PageDirection.NEXT, longPress)) {
                return true
            }

            KeyEvent.KEYCODE_PAGE_UP -> {
                handleKeyPage(PageDirection.PREV, longPress)
                return true
            }

            KeyEvent.KEYCODE_PAGE_DOWN -> {
                handleKeyPage(PageDirection.NEXT, longPress)
                return true
            }

            KeyEvent.KEYCODE_SPACE -> {
                handleKeyPage(PageDirection.NEXT, longPress)
                return true
            }
        }

        return super.onKeyDown(keyCode, event)
    }

    /**
     * 松开按键事件
     */
    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (volumeKeyPage(PageDirection.NONE, false)) {
                    return true
                }
            }

        }
        return super.onKeyUp(keyCode, event)
    }

    /**
     * view触摸,文字选择
     */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(v: View, event: MotionEvent): Boolean = binding.run {
        if (!binding.readView.isTextSelected) {
            return false
        }
        when (event.action) {
            MotionEvent.ACTION_DOWN -> textActionMenu.dismiss()
            MotionEvent.ACTION_MOVE -> {
                when (v.id) {
                    R.id.cursor_left -> if (!readView.curPage.getReverseStartCursor()) {
                        readView.curPage.selectStartMove(
                            event.rawX + cursorLeft.width,
                            event.rawY - cursorLeft.height
                        )
                    } else {
                        readView.curPage.selectEndMove(
                            event.rawX - cursorRight.width,
                            event.rawY - cursorRight.height
                        )
                    }

                    R.id.cursor_right -> if (readView.curPage.getReverseEndCursor()) {
                        readView.curPage.selectStartMove(
                            event.rawX + cursorLeft.width,
                            event.rawY - cursorLeft.height
                        )
                    } else {
                        readView.curPage.selectEndMove(
                            event.rawX - cursorRight.width,
                            event.rawY - cursorRight.height
                        )
                    }
                }
            }

            MotionEvent.ACTION_UP -> {
                readView.curPage.resetReverseCursor()
                showTextActionMenu()
            }
        }
        return true
    }

    /**
     * 更新文字选择开始位置
     */
    override fun upSelectedStart(x: Float, y: Float, top: Float) = binding.run {
        cursorLeft.x = x - cursorLeft.width
        cursorLeft.y = y
        cursorLeft.visible(true)
        textMenuPosition.x = x
        textMenuPosition.y = top
    }

    /**
     * 更新文字选择结束位置
     */
    override fun upSelectedEnd(x: Float, y: Float) = binding.run {
        cursorRight.x = x
        cursorRight.y = y
        cursorRight.visible(true)
    }

    /**
     * 取消文字选择
     */
    override fun onCancelSelect() = binding.run {
        cursorLeft.invisible()
        cursorRight.invisible()
        textActionMenu.dismiss()
    }

    override fun onLongScreenshotTouchEvent(event: MotionEvent): Boolean {
        return binding.readView.onTouchEvent(event)
    }

    /**
     * 显示文本操作菜单
     */
    override fun showTextActionMenu() {
        val navigationBarHeight =
            if (!ReadBookConfig.hideNavigationBar && navigationBarGravity == Gravity.BOTTOM)
                binding.navigationBar.height else 0
        textActionMenu.show(
            binding.textMenuPosition,
            binding.root.height + navigationBarHeight,
            binding.textMenuPosition.x.toInt(),
            binding.textMenuPosition.y.toInt(),
            binding.cursorLeft.y.toInt() + binding.cursorLeft.height,
            binding.cursorRight.x.toInt(),
            binding.cursorRight.y.toInt() + binding.cursorRight.height
        )
    }

    /**
     * 当前选择的文本
     */
    override val selectedText: String get() = binding.readView.getSelectText()

    /**
     * 文本选择菜单操作
     */
    override fun onMenuItemSelected(itemId: Int): Boolean {
        when (itemId) {
            R.id.menu_aloud -> when (AppConfig.contentSelectSpeakMod) {
                1 -> lifecycleScope.launch {
                    binding.readView.aloudStartSelect()
                }

                else -> speak(binding.readView.getSelectText())
            }

            R.id.menu_bookmark -> binding.readView.curPage.let {
                val bookmark = it.createBookmark()
                if (bookmark == null) {
                    toastOnUi(R.string.create_bookmark_error)
                } else {
                    showDialogFragment(BookmarkDialog(bookmark))
                }
                return true
            }

            R.id.menu_replace -> {
                val scopes = arrayListOf<String>()
                ReadBook.book?.name?.let {
                    scopes.add(it)
                }
                ReadBook.bookSource?.bookSourceUrl?.let {
                    scopes.add(it)
                }
                val text = selectedText.lineSequence().joinToString("\n") { it.trim() }
                replaceActivity.launch(
                    ReplaceEditActivity.startIntent(
                        this,
                        pattern = text,
                        scope = scopes.joinToString(";")
                    )
                )
                return true
            }

            R.id.menu_search_content -> {
                viewModel.searchContentQuery = selectedText
                openSearchActivity(selectedText)
                return true
            }

            R.id.menu_dict -> {
                showDialogFragment(DictDialog(selectedText))
                return true
            }
        }
        return false
    }

    /**
     * 文本选择菜单操作完成
     */
    override fun onMenuActionFinally() = binding.run {
        textActionMenu.dismiss()
        readView.cancelSelect()
    }

    private fun speak(text: String) {
        if (tts == null) {
            tts = TTS()
        }
        tts?.speak(text)
    }

    /**
     * 鼠标滚轮翻页
     */
    private fun mouseWheelPage(direction: PageDirection) {
        if (menuLayoutIsVisible || !AppConfig.mouseWheelPage) {
            return
        }
        keyPageDebounce(direction, mouseWheel = true, longPress = false)
    }

    /**
     * 音量键翻页
     */
    private fun volumeKeyPage(direction: PageDirection, longPress: Boolean): Boolean {
        if (!AppConfig.volumeKeyPage) {
            return false
        }
        if (!AppConfig.volumeKeyPageOnPlay && BaseReadAloudService.isPlay()) {
            return false
        }
        handleKeyPage(direction, longPress)
        return true
    }

    private fun handleKeyPage(direction: PageDirection, longPress: Boolean) {
        if (AppConfig.keyPageOnLongPress || direction == PageDirection.NONE) {
            keyPage(direction)
        } else {
            keyPageDebounce(direction, longPress = longPress)
        }
    }

    private fun keyPageDebounce(
        direction: PageDirection,
        mouseWheel: Boolean = false,
        longPress: Boolean
    ) {
        if (longPress) {
            return
        }
        nextPageDebounce.apply {
            wait = if (mouseWheel) 200L else 600L
            leading = !mouseWheel
            trailing = mouseWheel
        }
        prevPageDebounce.apply {
            wait = if (mouseWheel) 200L else 600L
            leading = !mouseWheel
            trailing = mouseWheel
        }
        when (direction) {
            PageDirection.NEXT -> nextPageDebounce.invoke()
            PageDirection.PREV -> prevPageDebounce.invoke()
            else -> {}
        }
    }

    private fun keyPage(direction: PageDirection) {
        binding.readView.cancelSelect()
        binding.readView.pageDelegate?.isCancel = false
        binding.readView.pageDelegate?.keyTurnPage(direction)
    }

    override fun upMenuView() {
        handler.post {
            upMenu()
            binding.readMenu.upBookView()
            updateDualReaderPanel()
        }
    }

    override fun loadChapterList(book: Book) {
        ReadBook.upMsg(getString(R.string.toc_updateing))
        viewModel.loadChapterList(book)
    }

    /**
     * 内容加载完成
     */
    override fun contentLoadFinish() {
        updateVideoForCurrentChapter()
        if (intent.getBooleanExtra("readAloud", false)) {
            intent.removeExtra("readAloud")
            ReadBook.readAloud()
        }
        loadStates = true
    }

    /**
     * 更新内容
     */
    override fun upContent(
        relativePosition: Int,
        resetPageOffset: Boolean,
        success: (() -> Unit)?
    ) {
        lifecycleScope.launch {
            binding.readView.upContent(relativePosition, resetPageOffset)
            if (relativePosition == 0) {
                upSeekBarProgress()
            }
            loadStates = false
            updateVideoForCurrentChapter()
            success?.invoke()
            updateDualReaderPanel()
        }
    }

    override suspend fun upContentAwait(
        relativePosition: Int,
        resetPageOffset: Boolean,
        success: (() -> Unit)?
    ) = withContext(Main.immediate) {
        binding.readView.upContent(relativePosition, resetPageOffset)
        if (relativePosition == 0) {
            upSeekBarProgress()
        }
        loadStates = false
        updateVideoForCurrentChapter()
        updateDualReaderPanel()
    }

    override fun upPageAnim(upRecorder: Boolean) {
        syncDualPageAnimConfig()
        lifecycleScope.launch {
            binding.readView.upPageAnim(upRecorder)
        }
    }

    /**
     * 双屏阅读临时改变当前书籍的翻页选项：
     * 横屏固定滚动；竖屏在原选项为滚动时临时改成覆盖，其他保持原选项。
     * 进入双屏时记住原始书籍选项，退出/暂停时恢复，避免污染用户的阅读配置。
     */
    private fun syncDualPageAnimConfig(): Boolean {
        val book = ReadBook.book
        if (book == null || !dualPanelResumed ||
            dualReaderPresentation?.isShowing != true || !dualPortraitMode
        ) {
            return restoreDualPageAnimConfig()
        }
        if (!dualTempPageAnimActive || dualTempPageAnimBook !== book) {
            restoreDualPageAnimConfig()
            dualTempPageAnimBook = book
            dualTempPageAnimOriginalBookValue = book.config.pageAnim
            dualTempPageAnimOriginalEffective = book.getPageAnim()
            dualTempPageAnimActive = true
        }
        val original = dualTempPageAnimOriginalEffective ?: ReadBookConfig.pageAnim
        val target = if (isDualPortraitDisplayed()) {
            if (original == PageAnim.scrollPageAnim) {
                PageAnim.coverPageAnim
            } else {
                original
            }
        } else {
            PageAnim.scrollPageAnim
        }
        if (book.config.pageAnim == target) return false
        book.setPageAnim(target)
        return true
    }

    private fun restoreDualPageAnimConfig(): Boolean {
        if (!dualTempPageAnimActive) return false
        val book = dualTempPageAnimBook
        val changed = book != null &&
            book.config.pageAnim != dualTempPageAnimOriginalBookValue
        book?.setPageAnim(dualTempPageAnimOriginalBookValue)
        dualTempPageAnimActive = false
        dualTempPageAnimBook = null
        dualTempPageAnimOriginalBookValue = null
        dualTempPageAnimOriginalEffective = null
        return changed
    }

    private fun applyDualPageAnimConfig() {
        if (!syncDualPageAnimConfig()) return
        binding.readView.upPageAnim()
        if (ReadBook.book != null) {
            ReadBook.loadContent(false)
        }
    }

    override fun notifyBookChanged() {
        bookChanged = true
        if (!ReadBook.inBookshelf) {
            viewModel.removeFromBookshelf { super.finish() }
        }
    }

    override fun cancelSelect() {
        runOnUiThread {
            binding.readView.cancelSelect()
        }
    }

    /**
     * 页面改变
     */
    override fun pageChanged() {
        pageChanged = true
        binding.readView.onPageChange()
        if (dualPortraitMode && isDualPortraitDisplayed() && !binding.readView.isScroll) {
            binding.readView.curPage.resetPageOffset()
        }
        if (dualPortraitMode && isDualPortraitDisplayed() && videoPlayer == null) {
            // 竖屏双屏翻页时立刻重建下屏，避免上屏已翻页而下屏还停留在旧页造成闪屏。
            dualReaderPresentation?.updatePortraitPreview()
        }
        handler.post {
            upSeekBarProgress()
            updateDualReaderPanel()
        }
        executor.execute {
            startBackupJob()
        }
    }

    /**
     * 更新进度条位置
     */
    private fun upSeekBarProgress() {
        val progress = when (AppConfig.progressBarBehavior) {
            "page" -> ReadBook.durPageIndex
            else /* chapter */ -> ReadBook.durChapterIndex
        }
        binding.readMenu.setSeekPage(progress)
    }

    /**
     * 显示菜单
     */
    override fun showMenuBar() {
        binding.readMenu.runMenuIn()
    }

    override val oldBook: Book?
        get() = ReadBook.book

    override fun changeTo(source: BookSource, book: Book, toc: List<BookChapter>) {
        if (!book.isAudio) {
            viewModel.changeTo(book, toc)
        } else {
            ReadAloud.stop(this)
            lifecycleScope.launch {
                withContext(IO) {
                    ReadBook.book?.migrateTo(book, toc)
                    book.removeType(BookType.updateError)
                    ReadBook.book?.delete()
                    appDb.bookDao.insert(book)
                }
                startActivityForBook(book)
                finish()
            }
        }
    }

    override fun replaceContent(content: String) {
        ReadBook.book?.let {
            viewModel.saveContent(it, content)
        }
    }

    override fun showActionMenu() {
        when {
            BaseReadAloudService.isRun -> showReadAloudDialog()
            isAutoPage -> showDialogFragment<AutoReadDialog>()
            isShowingSearchResult -> binding.searchMenu.runMenuIn()
            else -> binding.readMenu.runMenuIn()
        }
    }

    /**
     * 显示朗读菜单
     */
    override fun showReadAloudDialog() {
        showDialogFragment<ReadAloudDialog>()
    }

    /**
     * 自动翻页
     */
    override fun autoPage() {
        ReadAloud.stop(this)
        if (isAutoPage) {
            autoPageStop()
        } else {
            binding.readView.autoPager.start()
            binding.readMenu.setAutoPage(true)
            screenTimeOut = -1L
            screenOffTimerStart()
        }
    }

    override fun autoPageStop() {
        if (isAutoPage) {
            binding.readView.autoPager.stop()
            binding.readMenu.setAutoPage(false)
            dismissDialogFragment<AutoReadDialog>()
            upScreenTimeOut()
        }
    }

    override fun openSourceEditActivity() {
        ReadBook.bookSource?.let {
            sourceEditActivity.launch {
                putExtra("sourceUrl", it.bookSourceUrl)
            }
        }
    }

    override fun openBookInfoActivity() {
        ReadBook.book?.let {
            bookInfoActivity.launch {
                putExtra("name", it.name)
                putExtra("author", it.author)
            }
        }
    }

    /**
     * 替换
     */
    override fun openReplaceRule() {
        replaceActivity.launch(Intent(this, ReplaceRuleActivity::class.java))
    }

    /**
     * 打开目录
     */
    override fun openChapterList() {
        ReadBook.book?.let {
            tocActivity.launch(it.bookUrl)
        }
    }

    /**
     * 打开搜索界面
     */
    override fun openSearchActivity(searchWord: String?) {
        val book = ReadBook.book ?: return
        searchContentActivity.launch {
            putExtra("bookUrl", book.bookUrl)
            putExtra("searchWord", searchWord ?: viewModel.searchContentQuery)
            putExtra("searchResultIndex", viewModel.searchResultIndex)
            viewModel.searchResultList?.first()?.let {
                if (it.query == viewModel.searchContentQuery) {
                    IntentData.put("searchResultList", viewModel.searchResultList)
                }
            }
        }
    }

    /**
     * 禁用书源
     */
    override fun disableSource() {
        viewModel.disableSource()
    }

    /**
     * 显示阅读样式配置
     */
    override fun showReadStyle() {
        showDialogFragment<ReadStyleDialog>()
    }

    /**
     * 显示更多设置
     */
    override fun showMoreSetting() {
        showDialogFragment<MoreConfigDialog>()
    }

    override fun showSearchSetting() {
        showDialogFragment<MoreConfigDialog>()
    }

    /**
     * 更新状态栏,导航栏
     */
    override fun upSystemUiVisibility() {
        upSystemUiVisibility(isInMultiWindow, !menuLayoutIsVisible, bottomDialog > 0)
        upNavigationBarColor()
    }

    // 退出全文搜索
    override fun exitSearchMenu() {
        if (isShowingSearchResult) {
            isShowingSearchResult = false
            binding.searchMenu.invalidate()
            binding.searchMenu.invisible()
            ReadBook.clearSearchResult()
            binding.readView.cancelSelect(true)
        }
    }

    /* 恢复到 全文搜索/进度条跳转前的位置 */
    private fun restoreLastBookProcess() {
        if (confirmRestoreProcess == true) {
            ReadBook.restoreLastBookProgress()
        } else if (confirmRestoreProcess == null) {
            alert(R.string.draw) {
                setMessage(R.string.restore_last_book_process)
                yesButton {
                    confirmRestoreProcess = true
                    ReadBook.restoreLastBookProgress() //恢复启动全文搜索前的进度
                }
                noButton {
                    ReadBook.lastBookProgress = null
                    confirmRestoreProcess = false
                }
                onCancelled {
                    ReadBook.lastBookProgress = null
                    confirmRestoreProcess = false
                }
            }
        }
    }

    override fun showLogin() {
        ReadBook.bookSource?.let {
            startActivity<SourceLoginActivity> {
                putExtra("type", "bookSource")
                putExtra("key", it.bookSourceUrl)
            }
        }
    }

    override fun payAction() {
        val book = ReadBook.book ?: return
        if (book.isLocal) return
        val chapter = appDb.bookChapterDao.getChapter(book.bookUrl, ReadBook.durChapterIndex)
        if (chapter == null) {
            toastOnUi("no chapter")
            return
        }
        alert(R.string.chapter_pay) {
            setMessage(chapter.title)
            yesButton {
                Coroutine.async(lifecycleScope) {
                    val source =
                        ReadBook.bookSource ?: throw NoStackTraceException("no book source")
                    val payAction = source.getContentRule().payAction
                    if (payAction.isNullOrBlank()) {
                        throw NoStackTraceException("no pay action")
                    }
                    val analyzeRule = AnalyzeRule(book, source)
                    analyzeRule.setCoroutineContext(coroutineContext)
                    analyzeRule.setBaseUrl(chapter.url)
                    analyzeRule.setChapter(chapter)
                    analyzeRule.evalJS(payAction).toString()
                }.onSuccess(IO) {
                    if (it.isAbsUrl()) {
                        startActivity<WebViewActivity> {
                            val bookSource = ReadBook.bookSource
                            putExtra("title", getString(R.string.chapter_pay))
                            putExtra("url", it)
                            putExtra("sourceOrigin", bookSource?.bookSourceUrl)
                            putExtra("sourceName", bookSource?.bookSourceName)
                            putExtra("sourceType", bookSource?.getSourceType())
                        }
                    } else if (it.isTrue()) {
                        //购买成功后刷新目录
                        ReadBook.book?.let {
                            ReadBook.curTextChapter = null
                            BookHelp.delContent(book, chapter)
                            loadChapterList(book)
                        }
                    }
                }.onError {
                    AppLog.put("执行购买操作出错\n${it.localizedMessage}", it, true)
                }
            }
            noButton()
        }
    }

    /**
     * 朗读按钮
     */
    override fun onClickReadAloud() {
        autoPageStop()
        when {
            !BaseReadAloudService.isRun -> {
                ReadAloud.upReadAloudClass()
                val scrollPageAnim = ReadBook.pageAnim() == 3
                if (scrollPageAnim) {
                    val pos = binding.readView.getReadAloudPos()
                    if (pos != null) {
                        val (index, line) = pos
                        if (ReadBook.durChapterIndex != index) {
                            ReadBook.openChapter(index, line.chapterPosition, false) {
                                ReadBook.readAloud(startPos = line.pagePosition)
                            }
                        } else {
                            ReadBook.durChapterPos = line.chapterPosition
                            ReadBook.readAloud(startPos = line.pagePosition)
                        }
                    } else {
                        ReadBook.readAloud()
                    }
                } else {
                    ReadBook.readAloud()
                }
            }

            BaseReadAloudService.pause -> {
                val scrollPageAnim = ReadBook.pageAnim() == 3
                if (scrollPageAnim && pageChanged) {
                    pageChanged = false
                    val pos = binding.readView.getReadAloudPos()
                    if (pos != null) {
                        val (index, line) = pos
                        if (ReadBook.durChapterIndex != index) {
                            ReadBook.openChapter(index, line.chapterPosition, false) {
                                ReadBook.readAloud(startPos = line.pagePosition)
                            }
                        } else {
                            ReadBook.durChapterPos = line.chapterPosition
                            ReadBook.readAloud(startPos = line.pagePosition)
                        }
                    } else {
                        ReadBook.readAloud()
                    }
                } else {
                    ReadAloud.resume(this)
                }
            }

            else -> ReadAloud.pause(this)
        }
    }

    override fun showHelp() {
        showHelp("readMenuHelp")
    }

    /**
     * 长按图片
     */
    @SuppressLint("RtlHardcoded")
    override fun onImageLongPress(x: Float, y: Float, src: String) {
        popupAction.setItems(
            listOf(
                SelectItem(getString(R.string.show), "show"),
                SelectItem(getString(R.string.refresh), "refresh"),
                SelectItem(getString(R.string.action_save), "save"),
                SelectItem(getString(R.string.menu), "menu"),
                SelectItem(getString(R.string.select_folder), "selectFolder")
            )
        )
        popupAction.onActionClick = {
            when (it) {
                "show" -> showDialogFragment(PhotoDialog(src))
                "refresh" -> viewModel.refreshImage(src)
                "save" -> {
                    val path = ACache.get().getAsString(AppConst.imagePathKey)
                    if (path.isNullOrEmpty()) {
                        selectImageDir.launch {
                            value = src
                        }
                    } else {
                        viewModel.saveImage(src, path.toUri())
                    }
                }

                "menu" -> showActionMenu()
                "selectFolder" -> selectImageDir.launch()
            }
            popupAction.dismiss()
        }
        val navigationBarHeight =
            if (!ReadBookConfig.hideNavigationBar && navigationBarGravity == Gravity.BOTTOM)
                binding.navigationBar.height else 0
        popupAction.showAtLocation(
            binding.readView, Gravity.BOTTOM or Gravity.LEFT, x.toInt(),
            binding.root.height + navigationBarHeight - y.toInt()
        )
    }

    /**
     * colorSelectDialog
     */
    override fun onColorSelected(dialogId: Int, color: Int) = ReadBookConfig.durConfig.run {
        when (dialogId) {
            TEXT_COLOR -> {
                setCurTextColor(color)
                postEvent(EventBus.UP_CONFIG, arrayListOf(2, 6, 9, 11))
                if (AppConfig.readBarStyleFollowPage) {
                    postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
                }
            }

            BG_COLOR -> {
                setCurBg(0, "#${color.hexString}")
                postEvent(EventBus.UP_CONFIG, arrayListOf(1))
                if (AppConfig.readBarStyleFollowPage) {
                    postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
                }
            }

            TIP_COLOR -> {
                ReadTipConfig.tipColor = color
                postEvent(EventBus.TIP_COLOR, "")
                postEvent(EventBus.UP_CONFIG, arrayListOf(2))
            }

            TIP_DIVIDER_COLOR -> {
                ReadTipConfig.tipDividerColor = color
                postEvent(EventBus.TIP_COLOR, "")
                postEvent(EventBus.UP_CONFIG, arrayListOf(2))
            }
        }
    }

    /**
     * colorSelectDialog
     */
    override fun onDialogDismissed(dialogId: Int) = Unit

    override fun onTocRegexDialogResult(tocRegex: String) {
        ReadBook.book?.let {
            it.tocUrl = tocRegex
            loadChapterList(it)
        }
    }

    private fun sureSyncProgress(progress: BookProgress) {
        alert(R.string.get_book_progress) {
            setMessage(R.string.current_progress_exceeds_cloud)
            okButton {
                ReadBook.setProgress(progress)
            }
            noButton()
        }
    }

    /* 进度条跳转到指定章节 */
    override fun skipToChapter(index: Int) {
        ReadBook.saveCurrentBookProgress() //退出章节跳转恢复此时进度
        viewModel.openChapter(index)
    }

    /* 全文搜索跳转 */
    override fun navigateToSearch(searchResult: SearchResult, index: Int) {
        viewModel.searchResultIndex = index
        skipToSearch(searchResult)
    }

    override fun onMenuShow() {
        binding.readView.autoPager.pause()
    }

    override fun onMenuHide() {
        binding.readView.autoPager.resume()
    }

    override fun onLayoutPageCompleted(index: Int, page: TextPage) {
        upSeekBarThrottle.invoke()
        binding.readView.onLayoutPageCompleted(index, page)
    }

    /* 全文搜索跳转 */
    private fun skipToSearch(searchResult: SearchResult) {
        if (searchResult.chapterIndex != ReadBook.durChapterIndex) {
            viewModel.openChapter(searchResult.chapterIndex) {
                jumpToPosition(searchResult)
            }
        } else {
            jumpToPosition(searchResult)
        }
    }

    private fun jumpToPosition(searchResult: SearchResult) {
        val curTextChapter = ReadBook.curTextChapter ?: return
        binding.searchMenu.updateSearchInfo()
        val (pageIndex, lineIndex, charIndex, addLine, charIndex2) =
            viewModel.searchResultPositions(curTextChapter, searchResult)
        ReadBook.skipToPage(pageIndex) {
            isSelectingSearchResult = true
            binding.readView.curPage.selectStartMoveIndex(0, lineIndex, charIndex)
            when (addLine) {
                0 -> binding.readView.curPage.selectEndMoveIndex(
                    0,
                    lineIndex,
                    charIndex + viewModel.searchContentQuery.length - 1
                )

                1 -> binding.readView.curPage.selectEndMoveIndex(
                    0, lineIndex + 1, charIndex2
                )
                //consider change page, jump to scroll position
                -1 -> binding.readView.curPage.selectEndMoveIndex(1, 0, charIndex2)
            }
            binding.readView.isTextSelected = true
            isSelectingSearchResult = false
        }
    }

    override fun addBookmark() {
        val book = ReadBook.book
        val page = ReadBook.curTextChapter?.getPage(ReadBook.durPageIndex)
        if (book != null && page != null) {
            val bookmark = book.createBookMark().apply {
                chapterIndex = ReadBook.durChapterIndex
                chapterPos = ReadBook.durChapterPos
                chapterName = page.title
                bookText = page.text.trim()
            }
            showDialogFragment(BookmarkDialog(bookmark))
        }
    }

    override fun changeReplaceRuleState() {
        ReadBook.book?.let {
            it.setUseReplaceRule(!it.getUseReplaceRule())
            ReadBook.saveRead()
            menu?.findItem(R.id.menu_enable_replace)?.isChecked = it.getUseReplaceRule()
            viewModel.replaceRuleChanged()
        }
    }

    private fun startBackupJob() {
        backupJob?.cancel()
        backupJob = lifecycleScope.launch(IO) {
            delay(300000)
            ReadBook.book?.let {
                AppWebDav.uploadBookProgress(it)
                ensureActive()
                it.update()
                Backup.autoBack(this@ReadBookActivity)
            }
        }
    }

    override fun sureNewProgress(progress: BookProgress) {
        syncDialog?.dismiss()
        syncDialog = alert(R.string.get_book_progress) {
            setMessage(R.string.cloud_progress_exceeds_current)
            okButton {
                ReadBook.setProgress(progress)
            }
            noButton()
        }
    }

    override fun finish() {
        val book = ReadBook.book ?: return super.finish()

        if (ReadBook.inBookshelf) {
            return super.finish()
        }

        val panel = dualReaderPresentation
        if (panel != null && panel.isShowing) {
            if (panel.isReadingExitPromptShowing) return
            panel.showReadingExitPrompt(
                bookName = book.name,
                onAdd = {
                    ReadBook.book?.removeType(BookType.notShelf)
                    ReadBook.book?.save()
                    ReadBook.inBookshelf = true
                    setResult(RESULT_OK)
                    finishDirect()
                },
                onLater = {
                    viewModel.removeFromBookshelf { finishDirect() }
                }
            )
            return
        }

        if (!AppConfig.showAddToShelfAlert) {
            viewModel.removeFromBookshelf { super.finish() }
        } else {
            alert(title = getString(R.string.add_to_bookshelf)) {
                setMessage(getString(R.string.check_add_bookshelf, book.name))
                okButton {
                    ReadBook.book?.removeType(BookType.notShelf)
                    ReadBook.book?.save()
                    ReadBook.inBookshelf = true
                    setResult(RESULT_OK)
                }
                noButton { viewModel.removeFromBookshelf { super.finish() } }
            }
        }
    }

    private fun enterDualPortraitReading() {
        if (dualPortraitMode || dualOrientationLocked || videoPlayer != null) return
        val panel = dualReaderPresentation ?: return
        dualPortraitMode = true
        dualPortraitReverse = false
        dualNovelPreviewChapter = Int.MIN_VALUE
        dualNovelPreviewPage = Int.MIN_VALUE
        registerDualDisplayListener()
        dualPortraitRestoreOrientation = requestedOrientation
        // 双屏阅读模式默认横屏，进入后由方向传感器决定是否切换竖屏。
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        panel.setDualContentOrientation(false)
        panel.setPortraitReadingMode(true)
        panel.setPortraitOrientation(false)
        panel.updatePortraitPreview()
        showDualReaderPanel()
    }

    private fun exitDualPortraitReading() {
        if (!dualPortraitMode) return
        stopDualOrientationSensor()
        dualPortraitMode = false
        updateDualPortraitPageStep()
        dualPortraitReverse = false
        dualNovelPreviewChapter = Int.MIN_VALUE
        dualNovelPreviewPage = Int.MIN_VALUE
        dualPortraitReminderTarget = null
        unregisterDualDisplayListener()
        cancelDualPortraitOrientationCheck()
        if (dualOrientationLocked) {
            dualOrientationLocked = false
            dualReaderPresentation?.setOrientationLocked(false)
        }
        requestedOrientation = if (DualScreenHelper.otherDisplay(this) != null) {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            dualPortraitRestoreOrientation
        }
        dualReaderPresentation?.setPortraitReadingMode(false)
        dualReaderPresentation?.setDualContentOrientation(false)
        // 退出双屏内容模式后恢复单屏面板和用户原来的翻页选项。
        showDualReaderPanel()
    }

    private fun toggleDualOrientationLock() {
        val locked = !dualOrientationLocked
        dualOrientationLocked = locked
        dualReaderPresentation?.setOrientationLocked(locked)
        if (locked) {
            stopDualOrientationSensor()
            cancelDualPortraitOrientationCheck()
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
        } else {
            requestedOrientation = if (dualPortraitMode && isDualPortraitDisplayed()) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
            startDualOrientationSensor()
            if (dualPortraitMode && isDualPortraitDisplayed()) {
                scheduleDualPortraitOrientationCheck()
            }
        }
    }

    private fun startDualOrientationSensor() {
        if (dualOrientationLocked || dualOrientationSensorEnabled) return
        if (!dualPortraitMode) return
        if (!dualPanelResumed || dualReaderPresentation?.isShowing != true) return
        if (!dualOrientationListener.canDetectOrientation()) return
        lastDualSensorTarget = null
        lastDualSensorPortrait = null
        dualPortraitReminderTarget = null
        dualOrientationListener.enable()
        dualOrientationSensorEnabled = true
    }

    private fun stopDualOrientationSensor() {
        if (!dualOrientationSensorEnabled) return
        dualOrientationListener.disable()
        dualOrientationSensorEnabled = false
        lastDualSensorTarget = null
        lastDualSensorPortrait = null
        dualPortraitReminderTarget = null
    }

    private fun onDualOrientationChanged(orientation: Int) {
        if (orientation == OrientationEventListener.ORIENTATION_UNKNOWN) return
        if (videoPlayer != null) return
        if (dualOrientationLocked || !dualPanelResumed) return
        if (dualReaderPresentation?.isShowing != true) return
        val quadrant = ((orientation + 45) / 90) % 4
        val naturalLandscape = isDualNaturalLandscape()
        val portrait = if (naturalLandscape) {
            quadrant % 2 == 1
        } else {
            quadrant % 2 == 0
        }
        // 设备不支持反向横屏：两块横屏方向视为同一个目标，仅竖屏区分正反向。
        val sensorTarget = if (portrait) quadrant else dualSensorLandscapeTarget
        if (lastDualSensorTarget == sensorTarget && lastDualSensorPortrait == portrait) {
            return
        }
        lastDualSensorTarget = sensorTarget
        lastDualSensorPortrait = portrait
        if (!dualPortraitMode) return
        if (portrait) {
            // 同一竖屏方向不再重复检查；切换到另一侧竖屏或新的竖屏需求才重新检查。
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            scheduleDualPortraitOrientationCheck()
        } else {
            dualPortraitReminderTarget = null
            cancelDualPortraitOrientationCheck()
            if (isDualPortraitDisplayed()) {
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun isDualNaturalLandscape(): Boolean {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            this.display
        } else {
            windowManager.defaultDisplay
        }
        val mode = display?.mode
        if (mode != null) {
            return mode.physicalWidth > mode.physicalHeight
        }
        val metrics = resources.displayMetrics
        return metrics.widthPixels > metrics.heightPixels
    }

    private fun registerDualDisplayListener() {
        if (dualDisplayListenerRegistered) return
        val manager = getSystemService(android.content.Context.DISPLAY_SERVICE) as? DisplayManager
            ?: return
        manager.registerDisplayListener(dualDisplayListener, android.os.Handler(Looper.getMainLooper()))
        dualDisplayListenerRegistered = true
    }

    private fun unregisterDualDisplayListener() {
        if (!dualDisplayListenerRegistered) return
        val manager = getSystemService(android.content.Context.DISPLAY_SERVICE) as? DisplayManager
        manager?.unregisterDisplayListener(dualDisplayListener)
        dualDisplayListenerRegistered = false
    }

    /**
     * 上屏使用 SENSOR_PORTRAIT 自己旋转；这里把上屏实际 display rotation
     * 映射回副屏窗口需要的固定 PORTRAIT / REVERSE_PORTRAIT，避免下屏不跟随。
     * 180 度翻转时 Configuration.orientation 可能仍然是 portrait，
     * 所以必须同时监听 DisplayManager.onDisplayChanged。
     */
    private fun updateDualPortraitDirection(panel: DualReaderPresentation? = dualReaderPresentation) {
        if (!dualPortraitMode) return
        val display = windowManager.defaultDisplay
        val naturalLandscape = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            display.mode.physicalWidth > display.mode.physicalHeight
        } else {
            // Android 6 以下拿不到稳定的 natural mode；按当前显示方向兜底。
            display.width > display.height
        }
        val rotation = display.rotation
        val reverse = if (naturalLandscape) {
            val reverseDefault = runCatching {
                val res = Resources.getSystem()
                val id = res.getIdentifier("config_reverseDefaultRotation", "bool", "android")
                id != 0 && res.getBoolean(id)
            }.getOrDefault(false)
            when (rotation) {
                Surface.ROTATION_90 -> !reverseDefault
                Surface.ROTATION_270 -> reverseDefault
                else -> return
            }
        } else {
            when (rotation) {
                Surface.ROTATION_0 -> false
                Surface.ROTATION_180 -> true
                else -> return
            }
        }
        dualPortraitReverse = reverse
        panel?.setPortraitOrientation(reverse)
        refreshDualNovelLayoutState()
    }

    private fun scheduleDualPortraitOrientationCheck() {
        cancelDualPortraitOrientationCheck()
        val check = Runnable {
            dualPortraitOrientationCheck = null
            if (!dualPanelResumed || isFinishing || isDestroyed) return@Runnable
            if (!dualPortraitMode || dualOrientationLocked) return@Runnable
            // 仅在陀螺仪仍要求竖屏、但实际屏幕仍为横屏时提示一次。
            if (lastDualSensorPortrait == true && !isDualPortraitDisplayed()) {
                showDualPortraitForceLandscapeReminder()
            }
        }
        dualPortraitOrientationCheck = check
        window.decorView.postDelayed(check, 900L)
    }

    private fun cancelDualPortraitOrientationCheck() {
        dualPortraitOrientationCheck?.let { window.decorView.removeCallbacks(it) }
        dualPortraitOrientationCheck = null
    }

    private fun isDualPortraitDisplayed(): Boolean {
        return resources.configuration.orientation == Configuration.ORIENTATION_PORTRAIT ||
            window.decorView.height > window.decorView.width
    }

    private fun updateDualPortraitPageStep() {
        binding.readView.dualPortraitDoublePage = dualPortraitMode &&
            isDualPortraitDisplayed() &&
            getPrefBoolean(PreferKey.dualPortraitDoublePage)
        refreshDualNovelLayoutState()
    }

    private fun showDualPortraitForceLandscapeReminder() {
        if (!dualPortraitMode || isFinishing || isDestroyed) return
        // 必须确实是陀螺仪当前要求竖屏；同一竖屏方向只提示一次。
        if (lastDualSensorPortrait != true) return
        val target = lastDualSensorTarget ?: return
        if (dualPortraitReminderTarget == target) return
        dualPortraitReminderTarget = target
        longToastOnUi(R.string.dual_portrait_force_landscape_hint)
    }

    private fun finishDirect() {
        super.finish()
    }

    override fun onDestroy() {
        stopJoystickScroll()
        stopDualScreenMonitor()
        stopVideoPlayback()
        DualNovelLayoutState.update(this, false, false)
        unregisterDualDisplayListener()
        cancelDualPortraitOrientationCheck()
        dualMangaController.release()
        closeDualConfig()
        dismissDualReaderPanel()
        super.onDestroy()
        tts?.clearTts()
        textActionMenu.dismiss()
        popupAction.dismiss()
        binding.readView.onDestroy()
        ReadBook.unregister(this)
        if (!ReadBook.inBookshelf && !isChangingConfigurations) {
            viewModel.removeFromBookshelf(null)
        }
        if (!BuildConfig.DEBUG) {
            Backup.autoBack(this)
        }
    }

    override fun observeLiveBus() = binding.run {
        observeEvent<String>(EventBus.TIME_CHANGED) { readView.upTime() }
        observeEvent<Int>(EventBus.BATTERY_CHANGED) { readView.upBattery(it) }
        observeEvent<Boolean>(EventBus.MEDIA_BUTTON) {
            if (it) {
                onClickReadAloud()
            } else {
                ReadBook.readAloud(!BaseReadAloudService.pause)
            }
        }
        observeEvent<ArrayList<Int>>(EventBus.UP_CONFIG) {
            it.forEach { value ->
                when (value) {
                    0 -> upSystemUiVisibility()
                    1 -> readView.upBg()
                    2 -> readView.upStyle()
                    3 -> readView.upBgAlpha()
                    4 -> readView.upPageSlopSquare()
                    5 -> if (isInitFinish) ReadBook.loadContent(resetPageOffset = false)
                    6 -> readView.upContent(resetPageOffset = false)
                    8 -> ChapterProvider.upStyle()
                    9 -> readView.invalidateTextPage()
                    10 -> ChapterProvider.upLayout()
                    11 -> readView.submitRenderTask()
                    12 -> upPageAnim()
                }
            }
            dualReaderPresentation?.upStyleState()
        }
        observeEvent<Int>(EventBus.ALOUD_STATE) {
            if (it == Status.STOP || it == Status.PAUSE) {
                ReadBook.curTextChapter?.let { textChapter ->
                    val page = textChapter.getPageByReadPos(ReadBook.durChapterPos)
                    if (page != null) {
                        page.removePageAloudSpan()
                        readView.upContent(resetPageOffset = false)
                    }
                }
            }
            dualReaderPresentation?.upTtsState()
        }
        observeEventSticky<Int>(EventBus.TTS_PROGRESS) { chapterStart ->
            lifecycleScope.launch(IO) {
                if (BaseReadAloudService.isPlay()) {
                    ReadBook.curTextChapter?.let { textChapter ->
                        ReadBook.durChapterPos = chapterStart
                        val pageIndex = ReadBook.durPageIndex
                        val aloudSpanStart = chapterStart - textChapter.getReadLength(pageIndex)
                        textChapter.getPage(pageIndex)
                            ?.upPageAloudSpan(aloudSpanStart)
                        upContent()
                    }
                }
            }
        }
        observeEvent<Boolean>(PreferKey.keepLight) {
            upScreenTimeOut()
        }
        observeEvent<Boolean>(PreferKey.textSelectAble) {
            readView.curPage.upSelectAble(it)
        }
        observeEvent<String>(PreferKey.showBrightnessView) {
            readMenu.upBrightnessState()
        }
        observeEvent<List<SearchResult>>(EventBus.SEARCH_RESULT) {
            viewModel.searchResultList = it
        }
        observeEvent<Boolean>(EventBus.UPDATE_READ_ACTION_BAR) {
            readMenu.reset()
        }
        observeEvent<Boolean>(EventBus.UP_SEEK_BAR) {
            readMenu.upSeekBar()
        }
    }

    private fun upScreenTimeOut() {
        val keepLightPrefer = getPrefString(PreferKey.keepLight)?.toInt() ?: 0
        screenTimeOut = keepLightPrefer * 1000L
        screenOffTimerStart()
    }

    /**
     * 重置黑屏时间
     */
    override fun screenOffTimerStart() {
        handler.post {
            if (screenTimeOut < 0) {
                keepScreenOn(true)
                return@post
            }
            val t = screenTimeOut - sysScreenOffTime
            if (t > 0) {
                keepScreenOn(true)
                handler.removeCallbacks(screenOffRunnable)
                handler.postDelayed(screenOffRunnable, screenTimeOut)
            } else {
                keepScreenOn(false)
            }
        }
    }

    companion object {
        const val RESULT_DELETED = 100
        private const val JOYSTICK_SCROLL_DEADZONE = 0.15f
        private const val JOYSTICK_SCROLL_MAX_SPEED = 1200f
        private const val VIDEO_PORTRAIT_CHECK_DELAY_MS = 600L
        private const val VIDEO_PORTRAIT_CHECK_INTERVAL_MS = 500L
        private const val VIDEO_PORTRAIT_CHECK_MAX_ATTEMPTS = 6
    }

}
