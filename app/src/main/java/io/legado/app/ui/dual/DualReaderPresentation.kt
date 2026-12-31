package io.legado.app.ui.dual

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Presentation
import android.content.pm.ActivityInfo
import android.content.res.ColorStateList
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.net.Uri
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.DisplayMetrics
import android.view.Display
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.get
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.github.liuyueyi.quick.transfer.constants.TransType
import io.legado.app.R
import io.legado.app.constant.EventBus
import io.legado.app.constant.PreferKey
import io.legado.app.data.entities.Book
import io.legado.app.data.entities.BookChapter
import io.legado.app.databinding.ViewDualReaderBinding
import io.legado.app.databinding.ViewDualReaderCardBookBinding
import io.legado.app.databinding.ViewDualReaderCardMusicBinding
import io.legado.app.databinding.ViewDualReaderHomeBinding
import io.legado.app.databinding.ViewDualReaderSettingsBinding
import io.legado.app.databinding.ViewDualReaderStyleBinding
import io.legado.app.databinding.ViewDualReaderStyleConfigBinding
import io.legado.app.databinding.ViewDualReaderTocBinding
import io.legado.app.databinding.ViewDualReaderTtsBinding
import io.legado.app.databinding.ViewDualReaderVideoBinding
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.help.glide.BlurTransformation
import io.legado.app.lib.theme.bottomBackground
import io.legado.app.lib.theme.view.ThemeRadioNoButton
import io.legado.app.lib.theme.getPrimaryTextColor
import io.legado.app.model.BookCover
import io.legado.app.model.ReadBook
import io.legado.app.service.BaseReadAloudService
import io.legado.app.service.DualMusicNotificationListenerService
import io.legado.app.ui.book.read.ReadBookActivity
import io.legado.app.ui.book.read.page.entities.TextPage
import io.legado.app.ui.book.read.page.entities.column.ImageColumn
import io.legado.app.ui.book.read.page.entities.column.TextColumn
import io.legado.app.utils.ChineseUtils
import io.legado.app.utils.getIndexById
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.postEvent
import io.legado.app.utils.putPrefBoolean
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 阅读时下屏的主页与二级面板。
 *
 * 主页显示当前阅读书籍的封面、阅读时间与阅读进度，底部固定
 * 「目录 / 朗读 / 界面 / 设置」四个入口；目录、朗读、界面（原版阅读样式配置）
 * 和设置都在下屏自己的页面里完成，上屏继续显示正文。
 */
class DualReaderPresentation(
    private val host: ReadBookActivity,
    display: Display,
    private val callback: Callback,
    private val mangaController: DualMangaController? = null
) : Presentation(DualTheme.lightContext(host), display, R.style.DualScreenPresentation) {

    interface Callback {
        fun onChapterSelected(index: Int)
        fun onTurnPage(next: Boolean)
        fun onPrevChapter()
        fun onNextChapter()
        fun onBack()
        fun onShowMenu()

        fun onToggleReadAloud()
        fun onPrevSentence()
        fun onNextSentence()
        fun onStopReadAloud()
        fun onSetReadAloudTimer(minute: Int)
        fun onReadAloudSpeedChanged()
        fun onOpenReadAloudConfig()

        fun onOpenFontSelect()
        fun onOpenPaddingConfig()
        fun onOpenBgTextConfig()
        fun onOpenTipConfig()
        fun onOpenMoreSettings()
        fun onOpenTtsTimer()
        fun onOpenStyleMenu()
        fun isUpperConfigActive(): Boolean = false
        fun handleUpperConfigKey(event: KeyEvent): Boolean = false
        fun onPageAnimChanged()

        fun onAutoPageToggle()
        fun isAutoPageEnabled(): Boolean
        fun onRequestReadTime()
        fun onOpenNotificationAccess()
        fun onEnterDualPortraitReading()
        fun onExitDualPortraitReading()
        fun onDualPortraitOrientationBlocked() {}
        fun onLowerNovelScrollProgress(delta: Float) {}
        fun onToggleOrientationLock()
        fun onDualPortraitPageModeChanged() {}

        fun onVideoPlayPause() {}
        fun onVideoSeekTo(positionMs: Long) {}
        fun onVideoSeekBy(deltaMs: Long) {}
        fun onVideoPrevEpisode() {}
        fun onVideoNextEpisode() {}
        fun onVideoRatioToggle(fill: Boolean) {}
        fun onVideoSpeedCycle() {}
        fun onVideoAutoNextToggle(enabled: Boolean) {}
        fun onVideoRotate() {}
    }

    private enum class Page { HOME, TOC, TTS, STYLE, SETTINGS }

    private data class MusicTrack(
        val packageName: String,
        val title: String,
        val artist: String?,
        val album: String?,
        val artwork: Any?,
        val duration: Long
    )

    private val presentationDisplay: Display = display
    private val binding = ViewDualReaderBinding.inflate(LayoutInflater.from(context))
    private var screenshotResultOverlay: DualScreenshotResultOverlay? = null
    private val binaryPrompt by lazy { DualBinaryPrompt(context, binding.root) }
    private val homeBinding = ViewDualReaderHomeBinding.inflate(
        LayoutInflater.from(context), binding.pageContainer, false
    )
    private val tocBinding = ViewDualReaderTocBinding.inflate(
        LayoutInflater.from(context), binding.pageContainer, false
    )
    private val ttsBinding = ViewDualReaderTtsBinding.inflate(
        LayoutInflater.from(context), binding.pageContainer, false
    )
    private val styleBinding = ViewDualReaderStyleBinding.inflate(
        LayoutInflater.from(context), binding.pageContainer, false
    )
    private val styleConfigBinding = ViewDualReaderStyleConfigBinding.inflate(LayoutInflater.from(context))
    private val settingsBinding = ViewDualReaderSettingsBinding.inflate(
        LayoutInflater.from(context), binding.pageContainer, false
    )
    private val videoLandscapeBinding = ViewDualReaderVideoBinding.inflate(
        LayoutInflater.from(context), binding.pageContainer, false
    )
    private val videoPortraitBinding = ViewDualReaderVideoBinding.bind(
        LayoutInflater.from(context).inflate(
            R.layout.view_dual_reader_video_portrait,
            binding.pageContainer,
            false
        )
    )
    private var videoBinding = videoLandscapeBinding
    private var videoPortrait = false
    private val portraitPreviewView = DualPortraitPreviewView(context).apply {
        setTextScale(previewTextScale())
    }
    private val mangaView = DualMangaView(context).apply {
        screenIndex = 1
        controller = mangaController
    }
    private val homeTouchLayer = View(context)

    private val chapterAdapter = DualChapterAdapter { chapter ->
        callback.onChapterSelected(chapter.index)
        showPage(Page.HOME)
    }
    private val styleAdapter = DualStyleAdapter(
        onClick = { index -> changeStyle(index) }
    )
    private val cardAdapter = DualReaderCardAdapter(
        onBookBinding = { card ->
            bookCardBinding = card
            renderBookCard()
        },
        onMusicBinding = { card ->
            musicCardBinding = card
            musicUiPlaying = null
            card.btnMusicPlayPause.setOnClickListener { toggleMusicPlayback() }
            renderMusicCard(reloadArtwork = true)
        }
    )
    private var bookCardBinding: ViewDualReaderCardBookBinding? = null
    private var musicCardBinding: ViewDualReaderCardMusicBinding? = null
    private var loadedBookCoverBinding: ViewDualReaderCardBookBinding? = null
    private var loadedBookCoverUrl: String? = null

    private val musicHandler = Handler(Looper.getMainLooper())
    private val musicPollRunnable = object : Runnable {
        override fun run() {
            updateMusicState()
            musicHandler.postDelayed(this, 500L)
        }
    }
    private var musicController: MediaController? = null
    private var musicTrack: MusicTrack? = null
    private var musicPlaying = false
    private var musicPosition = 0L
    private var musicDuration = 0L
    private var musicPageShown = false
    private var lastMusicPlaying = false
    private var pendingMusicAutoSwitch = false
    private var musicSwipeTriggered = false
    private var musicUiPlaying: Boolean? = null
    private var musicScrimRequest = 0
    private var vinylAnimator: ObjectAnimator? = null

    private var page = Page.HOME
    private var portraitMode = false
    /** 上下屏内容模式当前是否实际处于竖屏。 */
    private var contentPortrait = false
    private var portraitReverse = false
    private var portraitOrientationCheck: Runnable? = null
    private var portraitControlsVisible = false
    private var orientationLocked = false
    private var mangaMode = false
    private var mangaControlsVisible = false
    private var videoMode = false
    private var videoPlaying = false
    private var videoPosition = 0L
    private var videoDuration = 0L
    private var videoSpeed = 1f
    private var videoBoosting = false
    private var videoFill = false
    private var videoAutoNext = true
    private var videoBuffering = false
    private var videoError: String? = null
    private var videoSeeking = false
    private var loadedVideoCoverUrl: String? = null

    var bookUrl: String? = null
        private set

    private var currentBook: Book? = null
    private var currentChapterIndex = -1
    private var currentChapterTitle: String? = null
    private var chapterCount = 0
    private var readTimeMillis: Long? = null
    private var updatingStyle = false
    private var updatingSettings = false
    private var updatingTts = false

    init {
        setCancelable(false)
        setCanceledOnTouchOutside(false)
        setContentView(binding.root)
        binding.root.isFocusable = false
        binding.root.isFocusableInTouchMode = false
        binding.root.defaultFocusHighlightEnabled = false
        binding.pageContainer.addView(
            mangaView,
            0,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        mangaView.visibility = View.GONE
        mangaController?.onControlsChanged = { visible ->
            mangaControlsVisible = visible
            updateMangaChrome()
        }
        binding.pageContainer.addView(homeBinding.root)
        binding.pageContainer.addView(tocBinding.root)
        binding.pageContainer.addView(ttsBinding.root)
        binding.pageContainer.addView(styleBinding.root)
        binding.pageContainer.addView(settingsBinding.root)
        binding.pageContainer.addView(videoLandscapeBinding.root)
        videoLandscapeBinding.root.visibility = View.GONE
        binding.pageContainer.addView(videoPortraitBinding.root)
        videoPortraitBinding.root.visibility = View.GONE
        binding.pageContainer.addView(
            portraitPreviewView,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        portraitPreviewView.visibility = View.GONE
        portraitPreviewView.onTurnPage = { next -> callback.onTurnPage(next) }
        portraitPreviewView.onScrollProgress = { delta ->
            callback.onLowerNovelScrollProgress(delta)
        }
        portraitPreviewView.onToggleControls = {
            if (portraitMode && !mangaMode) {
                portraitControlsVisible = !portraitControlsVisible
                updatePortraitChrome()
            }
        }
        styleBinding.styleHost.addView(
            styleConfigBinding.root,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        )
        DualTheme.tintControls(binding.root)
        setupHome()
        setupToc()
        setupTts()
        setupStyle()
        setupSettings()
        setupVideo()
        showPageSilently(Page.HOME)
    }

    override fun dispatchGenericMotionEvent(event: MotionEvent): Boolean {
        // 下屏窗口获得焦点时也把摇杆事件交给阅读器统一处理，
        // 避免只有点击过上屏后右摇杆才生效。
        if (host.handleJoystickScrollEvent(event)) {
            return true
        }
        return super.dispatchGenericMotionEvent(event)
    }

    private fun setupHome() = homeBinding.run {
        root.setOnClickListener {
            when {
                mangaMode -> mangaController?.toggleControls()
                portraitMode && page == Page.HOME -> {
                    portraitControlsVisible = false
                    updatePortraitChrome()
                }
            }
        }
        val homeGestureDetector = GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: MotionEvent): Boolean {
                    musicSwipeTriggered = false
                    return true
                }

                override fun onScroll(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    distanceX: Float,
                    distanceY: Float
                ): Boolean {
                    // 有音乐页时，横向左滑优先切到音乐播放器，不再翻页。
                    if (musicPageShown && !musicSwipeTriggered &&
                        distanceX > 48f * context.resources.displayMetrics.density &&
                        kotlin.math.abs(distanceX) > kotlin.math.abs(distanceY)
                    ) {
                        musicSwipeTriggered = true
                        homeBinding.vpReaderCards.setCurrentItem(1, true)
                        return true
                    }
                    return false
                }

                override fun onFling(
                    e1: MotionEvent?,
                    e2: MotionEvent,
                    velocityX: Float,
                    velocityY: Float
                ): Boolean {
                    if (kotlin.math.abs(velocityX) > kotlin.math.abs(velocityY) &&
                        kotlin.math.abs(velocityX) > 300f
                    ) {
                        if (musicPageShown) {
                            if (velocityX < 0f && !musicSwipeTriggered) {
                                musicSwipeTriggered = true
                                homeBinding.vpReaderCards.setCurrentItem(1, true)
                            }
                        } else {
                            callback.onTurnPage(velocityX < 0)
                        }
                        return true
                    }
                    return false
                }

                override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                    val width = homeBinding.root.width
                    if (width <= 0) return false
                    when {
                        e.x < width / 3f -> callback.onTurnPage(false)
                        e.x > width * 2f / 3f -> callback.onTurnPage(true)
                        else -> return true
                    }
                    return true
                }
            }
        )
        homeTouchLayer.isClickable = true
        homeTouchLayer.setBackgroundColor(Color.TRANSPARENT)
        homeTouchLayer.setOnTouchListener { _, event ->
            homeGestureDetector.onTouchEvent(event)
            true
        }
        root.addView(
            homeTouchLayer,
            1,
            FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        )
        homeTouchLayer.visibility = View.GONE
        btnHomeBack.setOnClickListener { callback.onBack() }
        btnDualReading.setOnClickListener {
            if (videoMode) return@setOnClickListener
            if (mangaMode && portraitMode) {
                callback.onExitDualPortraitReading()
            } else {
                callback.onEnterDualPortraitReading()
            }
        }
        btnReaderToc.setOnClickListener { showPage(Page.TOC) }
        btnReaderReadAloud.setOnClickListener { showPage(Page.TTS) }
        btnReaderStyle.setOnClickListener { showPage(Page.STYLE) }
        btnReaderSettings.setOnClickListener { showPage(Page.SETTINGS) }
        btnReaderLock.setOnClickListener { callback.onToggleOrientationLock() }
        vpReaderCards.adapter = cardAdapter
        vpReaderCards.offscreenPageLimit = 1
        vpReaderCards.overScrollMode = View.OVER_SCROLL_NEVER
        vpReaderCards.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateReaderCardChrome()
            }
        })
        dotReaderBook.setOnClickListener { vpReaderCards.setCurrentItem(0, true) }
        dotReaderMusic.setOnClickListener {
            if (musicPageShown) vpReaderCards.setCurrentItem(1, true)
        }
        tvNotificationTip.setOnClickListener { callback.onOpenNotificationAccess() }
        updateReaderCardChrome()
    }

    private fun updateReaderCardChrome() {
        if (mangaMode) {
            updateMangaChrome()
            return
        }
        if (videoMode) return
        if (portraitMode) {
            updatePortraitChrome()
            return
        }
        val pageIndex = homeBinding.vpReaderCards.currentItem
        val hasMusicPage = cardAdapter.itemCount > 1
        val musicPage = pageIndex == 1 && hasMusicPage
        homeBinding.llHomeHeader.visibility = if (musicPage) View.GONE else View.VISIBLE
        homeBinding.llHomeButtons.visibility = if (musicPage) View.GONE else View.VISIBLE
        homeBinding.llReaderPageDots.visibility =
            if (hasMusicPage) View.VISIBLE else View.GONE
        homeTouchLayer.visibility =
            if (page == Page.HOME && !musicPage) View.VISIBLE else View.GONE
        val density = resources.displayMetrics.density
        val activeWidth = (22f * density).toInt()
        val inactiveWidth = (7f * density).toInt()
        val dotHeight = (7f * density).toInt()
        val bookActive = pageIndex == 0
        val bookParams = homeBinding.dotReaderBook.layoutParams as LinearLayout.LayoutParams
        bookParams.width = if (bookActive) activeWidth else inactiveWidth
        bookParams.height = dotHeight
        homeBinding.dotReaderBook.layoutParams = bookParams
        homeBinding.dotReaderBook.alpha = if (bookActive) 1f else 0.45f
        val musicParams = homeBinding.dotReaderMusic.layoutParams as LinearLayout.LayoutParams
        musicParams.width = if (bookActive) inactiveWidth else activeWidth
        musicParams.height = dotHeight
        homeBinding.dotReaderMusic.layoutParams = musicParams
        homeBinding.dotReaderMusic.alpha = if (bookActive) 0.45f else 1f
        val dotsParams = homeBinding.llReaderPageDots.layoutParams as FrameLayout.LayoutParams
        dotsParams.bottomMargin = ((if (musicPage) 14f else 100f) * density).toInt()
        homeBinding.llReaderPageDots.layoutParams = dotsParams
        updateDualReadingButtons()
    }

    private fun setupToc() = tocBinding.run {
        rvChapters.itemAnimator = null
        rvChapters.layoutManager = LinearLayoutManager(context)
        rvChapters.adapter = chapterAdapter
        btnTocBack.setOnClickListener { showPage(Page.HOME) }
        tvChapterEmpty.text = context.getString(R.string.dual_loading_chapters)
        rvChapters.visibility = View.INVISIBLE
        tvChapterEmpty.visibility = View.VISIBLE
    }

    private fun setupTts() = ttsBinding.run {
        btnTtsBack.setOnClickListener { showPage(Page.HOME) }
        btnTtsPrevChapter.setOnClickListener { callback.onPrevChapter() }
        btnTtsNextChapter.setOnClickListener { callback.onNextChapter() }
        btnTtsPrevSentence.setOnClickListener { callback.onPrevSentence() }
        btnTtsNextSentence.setOnClickListener { callback.onNextSentence() }
        btnTtsPlay.setOnClickListener {
            callback.onToggleReadAloud()
            binding.root.postDelayed({ if (isShowing) upTtsState() }, 150)
        }
        btnTtsStop.setOnClickListener {
            callback.onStopReadAloud()
            upTtsState()
        }
        btnTtsTimer.setOnClickListener { callback.onOpenTtsTimer() }
        btnTtsSpeedReduce.setOnClickListener { changeTtsSpeed(-1) }
        btnTtsSpeedAdd.setOnClickListener { changeTtsSpeed(1) }
        btnTtsConfig.setOnClickListener { callback.onOpenReadAloudConfig() }
        cbTtsFollowSys.setOnCheckedChangeListener { _, isChecked ->
            if (updatingTts) return@setOnCheckedChangeListener
            AppConfig.ttsFlowSys = isChecked
            callback.onReadAloudSpeedChanged()
            upTtsState()
        }
    }

    private fun setupSettings() = settingsBinding.run {
        btnSettingsBack.setOnClickListener { showPage(Page.HOME) }
        swAutoPage.setOnCheckedChangeListener { _, isChecked ->
            if (updatingSettings) return@setOnCheckedChangeListener
            if (isChecked != callback.isAutoPageEnabled()) {
                callback.onAutoPageToggle()
                binding.root.postDelayed({ if (isShowing) upSettingsState() }, 100)
            }
        }
        swDualPortraitDoublePage.setOnCheckedChangeListener { _, isChecked ->
            if (updatingSettings) return@setOnCheckedChangeListener
            context.putPrefBoolean(PreferKey.dualPortraitDoublePage, isChecked)
            tvDualPortraitPageMode.setText(
                if (isChecked) R.string.dual_portrait_page_double
                else R.string.dual_portrait_page_single
            )
            callback.onDualPortraitPageModeChanged()
        }
        swVolumeKeyPage.setOnCheckedChangeListener { _, isChecked ->
            if (updatingSettings) return@setOnCheckedChangeListener
            context.putPrefBoolean(PreferKey.volumeKeyPage, isChecked)
        }
        swHideStatusBar.setOnCheckedChangeListener { _, isChecked ->
            if (updatingSettings) return@setOnCheckedChangeListener
            context.putPrefBoolean(PreferKey.hideStatusBar, isChecked)
            ReadBookConfig.hideStatusBar = isChecked
            postEvent(EventBus.UP_CONFIG, arrayListOf(0, 2))
        }
        swHideNavigationBar.setOnCheckedChangeListener { _, isChecked ->
            if (updatingSettings) return@setOnCheckedChangeListener
            context.putPrefBoolean(PreferKey.hideNavigationBar, isChecked)
            ReadBookConfig.hideNavigationBar = isChecked
            postEvent(EventBus.UP_CONFIG, arrayListOf(0, 2))
        }
        btnMoreReadSettings.setOnClickListener { callback.onOpenMoreSettings() }
    }

    private fun applyStyleTextColors(view: View, textColor: Int) {
        when (view) {
            is ThemeRadioNoButton -> {
                view.setAccentColor(DualTheme.ACCENT)
                view.setTextColor(
                    ColorStateList(
                        arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                        intArrayOf(Color.WHITE, textColor)
                    )
                )
            }
            is TextView -> view.setTextColor(textColor)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                applyStyleTextColors(view.getChildAt(i), textColor)
            }
        }
    }

    private fun setupVideo() {
        setupVideo(videoLandscapeBinding)
        setupVideo(videoPortraitBinding)
        applyVideoLayoutSizes()
    }

    private fun setupVideo(b: ViewDualReaderVideoBinding) = b.run {
        btnVideoBack.setOnClickListener { callback.onBack() }
        btnVideoAuto.setOnClickListener { callback.onVideoAutoNextToggle(!videoAutoNext) }
        btnVideoEpisodes.setOnClickListener { showPage(Page.TOC) }
        btnVideoPlay.setOnClickListener { callback.onVideoPlayPause() }
        btnVideoPrev.setOnClickListener { callback.onVideoPrevEpisode() }
        btnVideoNext.setOnClickListener { callback.onVideoNextEpisode() }
        btnVideoRew.setOnClickListener { callback.onVideoSeekBy(-10_000L) }
        btnVideoFwd.setOnClickListener { callback.onVideoSeekBy(10_000L) }
        btnVideoRatio.setOnClickListener { callback.onVideoRatioToggle(!videoFill) }
        btnVideoSpeed.setOnClickListener { callback.onVideoSpeedCycle() }
        btnVideoRotate.setOnClickListener { callback.onVideoRotate() }
        sbVideoProgress.progressBackgroundTintList = ColorStateList.valueOf(0x33FFFFFF)
        sbVideoProgress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    b.tvVideoPosition.text = formatVideoTime(progress.toLong())
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                videoSeeking = true
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                videoSeeking = false
                callback.onVideoSeekTo(seekBar?.progress?.toLong() ?: 0L)
            }
        })
    }

    /**
     * 下屏尺寸不能写死为某一台掌机的像素；封面和播放键按当前 Display 的
     * 逻辑尺寸等比缩放，RP Duo 与 Thor 都能保持协调比例。
     */
    private fun applyVideoLayoutSizes() {
        val metrics = context.resources.displayMetrics
        val density = metrics.density.coerceAtLeast(0.01f)
        val coverWidth: Int
        val coverHeight: Int
        if (videoPortrait) {
            coverWidth = (metrics.widthPixels * 0.42f)
                .toInt()
                .coerceIn((96f * density).toInt(), (180f * density).toInt())
            coverHeight = coverWidth * 4 / 3
        } else {
            coverHeight = (metrics.heightPixels * 0.40f)
                .toInt()
                .coerceIn((120f * density).toInt(), (260f * density).toInt())
            coverWidth = coverHeight * 3 / 4
        }
        val coverParams =
            videoBinding.ivVideoCover.layoutParams as? LinearLayout.LayoutParams
        if (coverParams != null) {
            coverParams.width = coverWidth
            coverParams.height = coverHeight
            videoBinding.ivVideoCover.layoutParams = coverParams
        }
        val playSize = if (videoPortrait) {
            (metrics.widthPixels * 0.13f)
                .toInt()
                .coerceIn((40f * density).toInt(), (56f * density).toInt())
        } else {
            (metrics.widthPixels * 0.105f)
                .toInt()
                .coerceIn((40f * density).toInt(), (64f * density).toInt())
        }
        videoBinding.btnVideoPlay.layoutParams =
            FrameLayout.LayoutParams(playSize, playSize, android.view.Gravity.CENTER)
    }

    override fun onDisplayChanged() {
        super.onDisplayChanged()
        applyVideoLayoutSizes()
    }

    private fun setupStyle() = styleConfigBinding.run {
        styleBinding.btnStyleBack.setOnClickListener { showPage(Page.HOME) }
        styleBinding.btnStyleAdd.setOnClickListener {
            ReadBookConfig.configList.add(ReadBookConfig.Config())
            ReadBookConfig.styleSelect = ReadBookConfig.configList.lastIndex
            upStyleValues()
            postEvent(EventBus.UP_CONFIG, arrayListOf(1, 2, 5))
            callback.onOpenBgTextConfig()
        }
        // 界面设置页与其他下屏阅读页保持同一种页面背景，文字固定使用浅色页面上的深色。
        val textColor = Color.parseColor("#DE000000")
        styleBinding.btnStyleBack.setColorFilter(textColor)
        applyStyleTextColors(styleConfigBinding.root, textColor)
        applyStyleTextColors(styleBinding.root, textColor)
        textFontWeightConverter.setEnabledColor(DualTheme.ACCENT)
        chineseConverter.setEnabledColor(DualTheme.ACCENT)
        styleBinding.tvStyleTitle.setTextColor(textColor)
        tvPageAnim.setTextColor(textColor)
        tvBgTs.setTextColor(textColor)
        tvShareLayout.setTextColor(textColor)
        dsbTextSize.setContentColor(textColor)
        dsbTextLetterSpacing.setContentColor(textColor)
        dsbLineSize.setContentColor(textColor)
        dsbParagraphSpacing.setContentColor(textColor)
        dsbTextSize.valueFormat = { (it + 5).toString() }
        dsbTextLetterSpacing.valueFormat = { ((it - 50) / 100f).toString() }
        dsbLineSize.valueFormat = { ((it - 10) / 10f).toString() }
        dsbParagraphSpacing.valueFormat = { (it / 10f).toString() }
        rvStyle.adapter = styleAdapter

        textFontWeightConverter.onChanged {
            postEvent(EventBus.UP_CONFIG, arrayListOf(8, 9, 6))
        }
        chineseConverter.onChanged {
            ChineseUtils.unLoad(*TransType.entries.toTypedArray())
            postEvent(EventBus.UP_CONFIG, arrayListOf(5))
        }
        tvTextFont.setOnClickListener { callback.onOpenFontSelect() }
        tvTextIndent.setOnClickListener { callback.onOpenBgTextConfig() }
        tvPadding.setOnClickListener { callback.onOpenPaddingConfig() }
        tvTip.setOnClickListener { callback.onOpenTipConfig() }
        rgPageAnim.setOnCheckedChangeListener { _, checkedId ->
            if (updatingStyle) return@setOnCheckedChangeListener
            ReadBook.book?.setPageAnim(-1)
            ReadBookConfig.pageAnim = rgPageAnim.getIndexById(checkedId)
            callback.onPageAnimChanged()
            ReadBook.loadContent(false)
        }
        cbShareLayout.onCheckedChangeListener = shareLayoutListener@{ _, isChecked ->
            if (updatingStyle) return@shareLayoutListener
            ReadBookConfig.shareLayout = isChecked
            upStyleValues()
            postEvent(EventBus.UP_CONFIG, arrayListOf(1, 2, 5))
        }
        dsbTextSize.onChanged = {
            ReadBookConfig.textSize = it + 5
            postEvent(EventBus.UP_CONFIG, arrayListOf(8, 5))
        }
        dsbTextLetterSpacing.onChanged = {
            ReadBookConfig.letterSpacing = (it - 50) / 100f
            postEvent(EventBus.UP_CONFIG, arrayListOf(8, 5))
        }
        dsbLineSize.onChanged = {
            ReadBookConfig.lineSpacingExtra = it
            postEvent(EventBus.UP_CONFIG, arrayListOf(8, 5))
        }
        dsbParagraphSpacing.onChanged = {
            ReadBookConfig.paragraphSpacing = it
            postEvent(EventBus.UP_CONFIG, arrayListOf(8, 5))
        }
    }

    private fun upStyleValues() = styleConfigBinding.run {
        updatingStyle = true
        textFontWeightConverter.upUi(ReadBookConfig.textBold)
        ReadBook.pageAnim().let {
            if (it >= 0 && it < rgPageAnim.childCount) {
                rgPageAnim.check(rgPageAnim[it].id)
            }
        }
        ReadBookConfig.let {
            dsbTextSize.progress = it.textSize - 5
            dsbTextLetterSpacing.progress = (it.letterSpacing * 100).toInt() + 50
            dsbLineSize.progress = it.lineSpacingExtra
            dsbParagraphSpacing.progress = it.paragraphSpacing
        }
        cbShareLayout.isChecked = ReadBookConfig.shareLayout
        styleAdapter.submit(ReadBookConfig.configList, ReadBookConfig.styleSelect)
        updatingStyle = false
    }

    /** 原版 ReadStyleDialog 的第二个页面（边距、信息等）修改配置后刷新。 */
    fun upStyleState() {
        if (portraitMode && !mangaMode) {
            portraitPreviewView.refreshStyle()
            updatePortraitPreview()
        }
        if (page == Page.STYLE) upStyleValues()
    }

    private fun changeStyle(index: Int) {
        val oldIndex = ReadBookConfig.styleSelect
        if (index != oldIndex) {
            ReadBookConfig.styleSelect = index
            upStyleValues()
            postEvent(EventBus.UP_CONFIG, arrayListOf(1, 2, 5))
            if (AppConfig.readBarStyleFollowPage) {
                postEvent(EventBus.UPDATE_READ_ACTION_BAR, true)
            }
        }
    }

    private fun changeTtsSpeed(delta: Int) {
        if (AppConfig.ttsFlowSys) return
        val newRate = (AppConfig.ttsSpeechRate + delta).coerceIn(0, 45)
        if (newRate == AppConfig.ttsSpeechRate) return
        AppConfig.ttsSpeechRate = newRate
        callback.onReadAloudSpeedChanged()
        upTtsState()
    }

    fun update(book: Book, chapterIndex: Int, chapterTitle: String?, chapterCount: Int) {
        val bookChanged = bookUrl != book.bookUrl
        bookUrl = book.bookUrl
        currentBook = book
        currentChapterTitle = chapterTitle ?: book.durChapterTitle
        this.chapterCount = chapterCount
        val oldIndex = currentChapterIndex
        currentChapterIndex = chapterIndex
        updateHomePage()
        updateTocHeader()
        updateTtsChapter()
        if (chapterCount <= 0 && oldIndex < 0) {
            // 目录尚未加载时的占位状态
            tocBinding.tvChapterEmpty.text = context.getString(R.string.dual_loading_chapters)
        }
        if (bookChanged || oldIndex != chapterIndex) {
            val position = chapterAdapter.positionOfChapter(chapterIndex)
            if (position >= 0) {
                chapterAdapter.setSelected(position)
                if (page == Page.TOC) scrollToPosition(position)
            }
        }
        if (page == Page.TTS) upTtsState()
        if (portraitMode) updatePortraitPreview()
    }

    fun updateReadTime(millis: Long) {
        readTimeMillis = millis
        updateReadTimeText()
    }

    private fun updateReadTimeText() {
        val binding = bookCardBinding ?: return
        val millis = readTimeMillis
        binding.tvReaderReadTime.text = if (millis != null) {
            context.getString(R.string.dual_read_time_format, formatDuration(millis))
        } else {
            context.getString(R.string.dual_read_time_format, "—")
        }
    }

    fun updateVideoState(
        playing: Boolean,
        positionMs: Long,
        durationMs: Long,
        speed: Float,
        boosting: Boolean,
        fill: Boolean,
        autoNext: Boolean,
        buffering: Boolean,
        error: String?
    ) {
        videoPlaying = playing
        videoPosition = positionMs.coerceAtLeast(0L)
        videoDuration = durationMs.coerceAtLeast(0L)
        videoSpeed = speed
        videoBoosting = boosting
        videoFill = fill
        videoAutoNext = autoNext
        videoBuffering = buffering
        videoError = error
        updateVideoPage()
    }

    private fun updateVideoPage() {
        if (!videoMode) return
        val book = currentBook ?: return
        val b = videoBinding
        b.tvVideoTitle.text = book.name
        val author = book.author.takeIf { it.isNotBlank() }
        val meta = buildList {
            if (author != null) add(author)
            if (chapterCount > 0) add("共 $chapterCount 集")
        }.joinToString(" · ")
        b.tvVideoMeta.text = meta
        val ep = (currentChapterIndex + 1).coerceAtLeast(1)
        val title = currentChapterTitle?.takeIf { it.isNotBlank() }
        b.tvVideoEpisode.text = if (title != null) {
            "第 ${ep.toString().padStart(2, '0')} 集 · $title"
        } else {
            "第 ${ep.toString().padStart(2, '0')} 集"
        }
        b.tvVideoStatus.text = when {
            videoError != null -> videoError
            videoBuffering -> context.getString(R.string.dual_video_loading)
            videoBoosting -> "长按倍速 2.0×"
            videoPlaying -> context.getString(R.string.dual_video_playing)
            else -> context.getString(R.string.dual_video_paused)
        }
        b.btnVideoAuto.text = if (videoAutoNext) "连播 开" else "连播 关"
        b.tvVideoRatio.text = if (videoFill) "铺满" else "原始"
        b.tvVideoSpeed.text = formatVideoSpeed(videoSpeed)
        b.btnVideoPlay.setImageResource(
            if (videoPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
        )
        b.btnVideoPlay.contentDescription = context.getString(
            if (videoPlaying) R.string.dual_tts_pause else R.string.audio_play
        )
        val max = videoDuration.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        b.sbVideoProgress.max = maxOf(max, 1)
        if (!videoSeeking) {
            val progress = videoPosition
                .coerceAtMost(videoDuration)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
            b.sbVideoProgress.progress = progress.coerceIn(0, b.sbVideoProgress.max)
            b.tvVideoPosition.text = formatVideoTime(videoPosition)
        }
        b.tvVideoDuration.text = formatVideoTime(videoDuration)
        if (loadedVideoCoverUrl != book.bookUrl) {
            loadedVideoCoverUrl = book.bookUrl
            val cover = book.getDisplayCover()
            b.ivVideoCover.load(cover, book.name, book.author, false, book.origin)
            BookCover.loadBlur(context, cover, false, book.origin).into(b.ivVideoBackground)
        }
    }

    private fun updateHomePage() {
        if (videoMode) {
            updateVideoPage()
            return
        }
        if (mangaMode) {
            updateMangaChrome()
            return
        }
        updateHomePageHeader()
        renderBookCard()
    }

    private fun updateHomePageHeader() {
        if (mangaMode || videoMode) return
        homeBinding.run {
            val pageSize = ReadBook.curTextChapter?.pageSize ?: 0
            val pageIndex = ReadBook.durPageIndex
            if (pageSize > 0 && pageIndex >= 0) {
                tvHomePageInfo.text = context.getString(
                    R.string.dual_page_progress,
                    (pageIndex + 1).coerceIn(1, pageSize),
                    pageSize
                )
                tvHomePageInfo.visibility = View.VISIBLE
            } else {
                tvHomePageInfo.visibility = View.GONE
            }
        }
    }

    private fun renderBookCard() {
        val binding = bookCardBinding ?: return
        val book = currentBook ?: return
        val ctx = context
        with(binding) {
            tvReaderTitle.text = book.name
            tvReaderAuthor.text = book.author
            val metrics = context.resources.displayMetrics
            val coverWidth = (metrics.widthPixels * 0.235f)
                .toInt()
                .coerceIn(
                    (110f * metrics.density).toInt(),
                    (180f * metrics.density).toInt()
                )
            val coverParams = ivReaderCover.layoutParams
            if (coverParams != null && coverParams.width != coverWidth) {
                coverParams.width = coverWidth
                ivReaderCover.layoutParams = coverParams
            }
            if (loadedBookCoverBinding !== binding || loadedBookCoverUrl != book.bookUrl) {
                loadedBookCoverBinding = binding
                loadedBookCoverUrl = book.bookUrl
                val cover = book.getDisplayCover()
                ivReaderCover.load(cover, book.name, book.author, false, book.origin)
                BookCover.loadBlur(ctx, cover, false, book.origin).into(ivReaderBackground)
            }

            val total = chapterCount
            val current = (currentChapterIndex + 1).coerceIn(1, maxOf(total, 1))
            val percent = if (total > 0) {
                ((current * 100f) / total).roundToInt().coerceIn(0, 100)
            } else {
                0
            }
            pbReaderProgress.progress = percent
            tvReaderChapterProgress.text = if (total > 0) {
                ctx.getString(R.string.dual_chapter_progress_percent, current, total, percent)
            } else {
                ""
            }
            tvReaderChapterTitle.text = currentChapterTitle.orEmpty()
            tvReaderChapterTitle.visibility =
                if (currentChapterTitle.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        updateReadTimeText()
    }

    private fun updateTocHeader() = tocBinding.run {
        tvTocChapterTitle.text = currentChapterTitle.orEmpty()
        tvTocProgress.text = if (chapterCount > 0) {
            context.getString(R.string.dual_chapter_progress, currentChapterIndex + 1, chapterCount)
        } else {
            ""
        }
    }

    private fun updateTtsChapter() {
        val book = currentBook ?: return
        ttsBinding.tvTtsChapter.text =
            "${book.name} · ${currentChapterTitle.orEmpty()}"
    }

    fun submitChapters(chapters: List<BookChapter>, currentChapterIndex: Int) {
        this.currentChapterIndex = currentChapterIndex
        chapterAdapter.submit(chapters, currentChapterIndex)
        val empty = chapters.isEmpty()
        tocBinding.rvChapters.visibility = if (empty) View.INVISIBLE else View.VISIBLE
        tocBinding.tvChapterEmpty.visibility = if (empty) View.VISIBLE else View.GONE
        tocBinding.tvChapterEmpty.text = context.getString(R.string.dual_no_chapters)
        if (page == Page.TOC) {
            val position = chapterAdapter.selectedPositionIndex()
            if (position >= 0) scrollToPosition(position)
        }
    }

    private fun showPageSilently(target: Page) {
        page = target
        if (videoMode) {
            homeBinding.root.visibility = View.GONE
            showVideoRoot(target == Page.HOME)
            tocBinding.root.visibility =
                if (target == Page.TOC) View.VISIBLE else View.GONE
            ttsBinding.root.visibility = View.GONE
            styleBinding.root.visibility = View.GONE
            settingsBinding.root.visibility = View.GONE
            portraitPreviewView.visibility = View.GONE
            updateDualReadingButtons()
            if (target == Page.HOME) updateVideoPage()
            return
        }
        showVideoRoot(false)
        if (mangaMode) {
            tocBinding.root.visibility =
                if (target == Page.TOC) View.VISIBLE else View.GONE
            ttsBinding.root.visibility =
                if (target == Page.TTS) View.VISIBLE else View.GONE
            styleBinding.root.visibility =
                if (target == Page.STYLE) View.VISIBLE else View.GONE
            settingsBinding.root.visibility =
                if (target == Page.SETTINGS) View.VISIBLE else View.GONE
            portraitPreviewView.visibility = View.GONE
            updateMangaChrome()
            return
        }
        if (portraitMode) {
            // 竖屏双屏：小说下屏显示预览，触摸预览显示同一套控制覆盖层。
            homeBinding.root.visibility = View.GONE
            tocBinding.root.visibility =
                if (target == Page.TOC) View.VISIBLE else View.GONE
            ttsBinding.root.visibility =
                if (target == Page.TTS) View.VISIBLE else View.GONE
            styleBinding.root.visibility =
                if (target == Page.STYLE) View.VISIBLE else View.GONE
            settingsBinding.root.visibility =
                if (target == Page.SETTINGS) View.VISIBLE else View.GONE
            portraitPreviewView.visibility =
                if (target == Page.HOME) View.VISIBLE else View.GONE
            if (target == Page.HOME) {
                updatePortraitChrome()
                updateHomePageHeader()
            }
            updateDualReadingButtons()
            return
        }
        homeBinding.root.visibility =
            if (!portraitMode && target == Page.HOME) View.VISIBLE else View.GONE
        tocBinding.root.visibility =
            if (!portraitMode && target == Page.TOC) View.VISIBLE else View.GONE
        ttsBinding.root.visibility =
            if (!portraitMode && target == Page.TTS) View.VISIBLE else View.GONE
        styleBinding.root.visibility =
            if (!portraitMode && target == Page.STYLE) View.VISIBLE else View.GONE
        settingsBinding.root.visibility =
            if (!portraitMode && target == Page.SETTINGS) View.VISIBLE else View.GONE
        portraitPreviewView.visibility = if (portraitMode) View.VISIBLE else View.GONE
        if (portraitMode) portraitPreviewView.bringToFront()
        if (target == Page.HOME) updateReaderCardChrome()
    }

    /**
     * 漫画双屏模式：下屏不再显示封面/书名/进度，横屏时控制 UI 默认隐藏，
     * 点击漫画视图切换显示。
     */
    /** 视频播放时不需要竖屏双屏阅读入口，隐藏该按钮；切回文字章节后恢复。 */
    fun setVideoMode(enabled: Boolean) {
        if (videoMode == enabled) {
            updateVideoModeChrome()
            if (enabled) {
                applyVideoLayoutSizes()
                updateVideoPage()
                applyVideoWindowOrientation()
            }
            return
        }
        videoMode = enabled
        if (enabled) {
            // 视频播放时下屏只保留视频控制器，隐藏音乐监听页和通知提示。
            musicHandler.removeCallbacks(musicPollRunnable)
            clearMusic()
            showPageSilently(Page.HOME)
        } else {
            showPageSilently(page)
            musicHandler.removeCallbacks(musicPollRunnable)
            if (!mangaMode) musicHandler.post(musicPollRunnable)
        }
        updateVideoModeChrome()
        updateVideoPage()
        if (enabled) {
            applyVideoLayoutSizes()
            applyVideoWindowOrientation()
        } else {
            applyPortraitWindowOrientation(portraitMode && contentPortrait)
        }
    }

    /** 切换下屏视频控制器为竖屏/横屏布局，同时让副屏跟随主屏方向。 */
    fun setVideoPortrait(portrait: Boolean) {
        if (videoPortrait == portrait) {
            if (videoMode) {
                applyVideoLayoutSizes()
                updateVideoPage()
            }
            return
        }
        videoPortrait = portrait
        videoBinding = if (portrait) videoPortraitBinding else videoLandscapeBinding
        loadedVideoCoverUrl = null
        if (videoMode) {
            showVideoRoot(page == Page.HOME)
            applyVideoLayoutSizes()
            updateVideoPage()
            applyVideoWindowOrientation()
        }
    }

    private fun showVideoRoot(show: Boolean) {
        val landscapeVisible = show && !videoPortrait
        val portraitVisible = show && videoPortrait
        videoLandscapeBinding.root.visibility =
            if (landscapeVisible) View.VISIBLE else View.GONE
        videoPortraitBinding.root.visibility =
            if (portraitVisible) View.VISIBLE else View.GONE
        if (show) {
            (if (videoPortrait) videoPortraitBinding.root else videoLandscapeBinding.root)
                .bringToFront()
        }
    }

    private fun applyVideoWindowOrientation() {
        val w = window ?: return
        val attrs = w.attributes
        attrs.screenOrientation = if (videoPortrait) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        w.attributes = attrs
    }

    private fun updateVideoModeChrome() {
        updateDualReadingButtons()
        if (videoMode) {
            homeBinding.tvNotificationTip.visibility = View.GONE
        }
    }

    private fun updateDualReadingButtons() {
        val hideDualReading = videoMode || portraitMode || orientationLocked
        homeBinding.btnDualReading.visibility =
            if (hideDualReading) View.GONE else View.VISIBLE
        homeBinding.btnReaderLock.visibility =
            if (!videoMode && portraitMode) View.VISIBLE else View.GONE
    }

    fun setOrientationLocked(locked: Boolean) {
        orientationLocked = locked
        updateOrientationLockButton()
        updateDualReadingButtons()
        val w = window ?: return
        val attrs = w.attributes
        attrs.screenOrientation = if (locked) {
            ActivityInfo.SCREEN_ORIENTATION_LOCKED
        } else if (portraitMode && contentPortrait) {
            if (portraitReverse) {
                ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        w.attributes = attrs
    }

    private fun updateOrientationLockButton() {
        val iconRes = if (orientationLocked) {
            R.drawable.ic_lock_closed
        } else {
            R.drawable.ic_lock_open
        }
        val icon = androidx.core.content.ContextCompat.getDrawable(context, iconRes)
            ?.mutate()
        if (icon != null) {
            androidx.core.graphics.drawable.DrawableCompat.setTint(icon, Color.WHITE)
            homeBinding.btnReaderLock.setCompoundDrawablesWithIntrinsicBounds(
                icon,
                null,
                null,
                null
            )
        }
        homeBinding.btnReaderLock.text = context.getString(R.string.dual_lock)
    }

    fun isMangaHome(): Boolean = mangaMode && page == Page.HOME

    fun setMangaMode(enabled: Boolean) {
        if (mangaMode == enabled) {
            if (enabled) {
                mangaControlsVisible = mangaController?.controlsVisible == true
                updateMangaChrome()
            }
            return
        }
        mangaMode = enabled
        mangaView.visibility = if (enabled) View.VISIBLE else View.GONE
        if (enabled) {
            // 漫画模式不显示音乐卡片、音乐页指示器和通知权限提示。
            musicHandler.removeCallbacks(musicPollRunnable)
            clearMusic()
            mangaControlsVisible = false
            mangaController?.setControlsVisible(false)
            homeBinding.root.setBackgroundColor(Color.TRANSPARENT)
            homeBinding.vpReaderCards.visibility = View.GONE
            homeBinding.llReaderPageDots.visibility = View.GONE
            homeBinding.tvHomeTitle.visibility = View.INVISIBLE
            homeBinding.tvHomePageInfo.visibility = View.GONE
            homeBinding.tvNotificationTip.visibility = View.GONE
        } else {
            mangaControlsVisible = false
            homeBinding.root.setBackgroundColor(androidx.core.content.ContextCompat.getColor(context, R.color.background))
            homeBinding.vpReaderCards.visibility = View.VISIBLE
            homeBinding.llReaderPageDots.visibility = View.VISIBLE
            homeBinding.tvHomeTitle.visibility = View.VISIBLE
            updateHomePageHeader()
            updateReaderCardChrome()
            updateHomePage()
            musicHandler.removeCallbacks(musicPollRunnable)
            musicHandler.post(musicPollRunnable)
        }
        updateDualReadingButtons()
        showPageSilently(page)
    }

    private fun updateMangaChrome() {
        if (!mangaMode) return
        val home = page == Page.HOME
        val showOverlay = home && mangaControlsVisible
        mangaView.visibility = if (home) View.VISIBLE else View.GONE
        homeBinding.root.visibility = if (showOverlay) View.VISIBLE else View.GONE
        homeBinding.llHomeHeader.visibility =
            if (showOverlay) View.VISIBLE else View.GONE
        homeBinding.llHomeButtons.visibility =
            if (showOverlay) View.VISIBLE else View.GONE
        homeBinding.vpReaderCards.visibility = View.GONE
        homeBinding.llReaderPageDots.visibility = View.GONE
        homeBinding.tvHomeTitle.visibility = View.INVISIBLE
        homeBinding.tvHomePageInfo.visibility = View.GONE
        homeBinding.tvNotificationTip.visibility = View.GONE
        homeTouchLayer.visibility = View.GONE
        portraitPreviewView.visibility = View.GONE
        updateDualReadingButtons()
    }

    private fun showPage(target: Page) {
        if (page == Page.STYLE && target != Page.STYLE) {
            ReadBookConfig.save()
        }
        showPageSilently(target)
        when (target) {
            Page.HOME -> {
                updateHomePage()
                callback.onRequestReadTime()
                updateMusicState()
            }

            Page.TOC -> {
                val position = chapterAdapter.positionOfChapter(currentChapterIndex)
                if (position >= 0) {
                    chapterAdapter.setSelected(position)
                    scrollToPosition(position)
                }
            }

            Page.TTS -> upTtsState()
            Page.STYLE -> upStyleValues()
            Page.SETTINGS -> upSettingsState()
        }
    }

    fun upTtsState() {
        val running = BaseReadAloudService.isRun
        val paused = BaseReadAloudService.pause
        val playing = running && !paused
        ttsBinding.tvTtsStatus.text = context.getString(
            when {
                playing -> R.string.dual_tts_status_playing
                paused -> R.string.dual_tts_status_paused
                else -> R.string.dual_tts_status_stopped
            }
        )
        ttsBinding.btnTtsPlay.text =
            context.getString(if (playing) R.string.dual_tts_pause else R.string.audio_play)
        val rateText = ((AppConfig.ttsSpeechRate + 5) / 10f).toString()
        ttsBinding.tvTtsSpeed.text = rateText
        ttsBinding.tvTtsSpeedTop.text = "${rateText}x"
        val followSys = AppConfig.ttsFlowSys
        updatingTts = true
        ttsBinding.cbTtsFollowSys.isChecked = followSys
        updatingTts = false
        val speedEnabled = !followSys
        ttsBinding.btnTtsSpeedReduce.isEnabled = speedEnabled
        ttsBinding.btnTtsSpeedAdd.isEnabled = speedEnabled
        ttsBinding.btnTtsSpeedReduce.alpha = if (speedEnabled) 1f else 0.4f
        ttsBinding.btnTtsSpeedAdd.alpha = if (speedEnabled) 1f else 0.4f
        ttsBinding.tvTtsSpeed.alpha = if (speedEnabled) 1f else 0.4f
        val timer = BaseReadAloudService.timeMinute
        ttsBinding.tvTtsTimer.text = if (timer > 0) {
            context.getString(R.string.dual_tts_timer_format, timer)
        } else {
            context.getString(R.string.dual_tts_timer_none)
        }
        updateTtsChapter()
    }

    fun upSettingsState() {
        updatingSettings = true
        settingsBinding.swAutoPage.isChecked = callback.isAutoPageEnabled()
        val doublePage = context.getPrefBoolean(PreferKey.dualPortraitDoublePage)
        settingsBinding.swDualPortraitDoublePage.isChecked = doublePage
        settingsBinding.tvDualPortraitPageMode.setText(
            if (doublePage) R.string.dual_portrait_page_double
            else R.string.dual_portrait_page_single
        )
        settingsBinding.swVolumeKeyPage.isChecked =
            context.getPrefBoolean(PreferKey.volumeKeyPage, true)
        settingsBinding.swHideStatusBar.isChecked =
            context.getPrefBoolean(PreferKey.hideStatusBar)
        settingsBinding.swHideNavigationBar.isChecked =
            context.getPrefBoolean(PreferKey.hideNavigationBar)
        updatingSettings = false
    }

    private fun formatVideoTime(ms: Long): String {
        val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
        return String.format(Locale.US, "%02d:%02d", totalSeconds / 60, totalSeconds % 60)
    }

    private fun formatVideoSpeed(speed: Float): String = when {
        abs(speed - 0.75f) < 0.01f -> "0.75×"
        abs(speed - 1.25f) < 0.01f -> "1.25×"
        abs(speed - 1.5f) < 0.01f -> "1.5×"
        abs(speed - 2f) < 0.01f -> "2.0×"
        else -> "1.0×"
    }

    private fun formatDuration(millis: Long): String {
        if (millis <= 0) return context.getString(R.string.dual_duration_seconds, 0)
        val totalSeconds = millis / 1000
        if (totalSeconds < 60) {
            return context.getString(R.string.dual_duration_seconds, totalSeconds)
        }
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        if (hours <= 0) return context.getString(R.string.dual_duration_minutes, minutes)
        return if (minutes == 0L) {
            context.getString(R.string.dual_duration_hours, hours)
        } else {
            context.getString(R.string.dual_duration_hours_minutes, hours, minutes)
        }
    }

    fun upMusicState() {
        updateMusicState()
    }

    private fun hasNotificationAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)

    private fun updateMusicState() {
        if (mangaMode || videoMode) {
            if (homeBinding.tvNotificationTip.visibility != View.GONE) {
                homeBinding.tvNotificationTip.visibility = View.GONE
            }
            return
        }
        val granted = hasNotificationAccess()
        val tipVisibility = if (granted) View.GONE else View.VISIBLE
        if (homeBinding.tvNotificationTip.visibility != tipVisibility) {
            homeBinding.tvNotificationTip.visibility = tipVisibility
        }
        if (!granted) {
            clearMusic()
            return
        }
        val manager =
            context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val component = ComponentName(context, DualMusicNotificationListenerService::class.java)
        val sessions = try {
            manager?.getActiveSessions(component) ?: emptyList()
        } catch (e: SecurityException) {
            clearMusic()
            return
        } catch (e: RuntimeException) {
            emptyList()
        }
        val supported = sessions.filter { it.packageName in SUPPORTED_MUSIC_PACKAGES }
        val controller = supported.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: supported.firstOrNull {
            val state = it.playbackState?.state
            state == PlaybackState.STATE_PAUSED ||
                state == PlaybackState.STATE_BUFFERING ||
                state == PlaybackState.STATE_CONNECTING
        } ?: supported.firstOrNull()
        if (controller == null) {
            clearMusic()
            return
        }
        val metadata = controller.metadata
        if (metadata == null) {
            clearMusic()
            return
        }
        val state = controller.playbackState
        val playing = state?.state == PlaybackState.STATE_PLAYING
        val rawTitle = metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        val title = rawTitle?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.dual_music_unknown_title)
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM)
        val artwork: Any? = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                ?.takeIf { it.isNotBlank() }
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
                ?.takeIf { it.isNotBlank() }
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION)
            .takeIf { it > 0 } ?: 0L
        var position = state?.position ?: 0L
        if (playing && state != null && state.lastPositionUpdateTime > 0) {
            val elapsed = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
            if (elapsed > 0) {
                position += (elapsed * state.playbackSpeed).toLong()
            }
        }
        position = if (duration > 0) {
            position.coerceIn(0L, duration)
        } else {
            position.coerceAtLeast(0L)
        }
        val track = MusicTrack(controller.packageName, title, artist, album, artwork, duration)
        val old = musicTrack
        val trackChanged = old == null ||
            old.packageName != track.packageName ||
            old.title != track.title ||
            old.artist != track.artist ||
            old.album != track.album
        val oldArtwork = old?.artwork
        val artworkChanged = when {
            old == null -> true
            oldArtwork == null && artwork != null -> true
            oldArtwork != null && artwork == null -> true
            oldArtwork is String && artwork is String -> oldArtwork != artwork
            // Bitmap 由 MediaSession 每次查询可能返回新实例，内容相同但对象不同；
            // 同一首歌内不因对象变化重复加载封面，否则每 500ms 会闪烁。
            else -> false
        }
        musicController = controller
        musicTrack = track
        musicPlaying = playing
        musicPosition = position
        musicDuration = duration
        if (trackChanged || artworkChanged) {
            renderMusicCard(reloadArtwork = true)
        } else {
            updateMusicProgress()
        }
        val hadMusicPage = musicPageShown
        musicPageShown = true
        cardAdapter.setShowMusicPage(true)
        if (!hadMusicPage) updateReaderCardChrome()
        if (playing && (!lastMusicPlaying || !hadMusicPage)) {
            pendingMusicAutoSwitch = true
        }
        lastMusicPlaying = playing
        if (pendingMusicAutoSwitch && page == Page.HOME) {
            pendingMusicAutoSwitch = false
            homeBinding.vpReaderCards.post {
                if (musicPageShown && page == Page.HOME) {
                    homeBinding.vpReaderCards.setCurrentItem(1, true)
                }
            }
        }
    }

    private fun clearMusic() {
        vinylAnimator?.cancel()
        vinylAnimator = null
        musicScrimRequest++
        musicController = null
        musicTrack = null
        musicPlaying = false
        musicPosition = 0L
        musicDuration = 0L
        lastMusicPlaying = false
        pendingMusicAutoSwitch = false
        if (musicPageShown) {
            if (homeBinding.vpReaderCards.currentItem != 0) {
                homeBinding.vpReaderCards.setCurrentItem(0, false)
            }
            musicPageShown = false
            cardAdapter.setShowMusicPage(false)
            updateReaderCardChrome()
        }
    }

    private fun renderMusicCard(reloadArtwork: Boolean) {
        val binding = musicCardBinding ?: return
        val track = musicTrack ?: return
        if (reloadArtwork) {
            val artwork = track.artwork
            loadMusicArtwork(binding.ivMusicCover, artwork, false)
            loadMusicArtwork(binding.ivMusicBackground, artwork, true)
            updateMusicScrimColor(artwork)
        }
        updateMusicText()
        updateMusicProgress()
    }

    private fun updateMusicText() {
        val binding = musicCardBinding ?: return
        val track = musicTrack ?: return
        val artist = track.artist?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.dual_music_unknown_artist)
        if (binding.tvMusicTitle.text.toString() != track.title) {
            binding.tvMusicTitle.text = track.title
        }
        if (binding.tvMusicArtist.text.toString() != artist) {
            binding.tvMusicArtist.text = artist
        }
    }

    private fun updateMusicScrimColor(artwork: Any?) {
        val request = ++musicScrimRequest
        when (artwork) {
            null -> applyMusicArtwork(null)
            is Bitmap -> applyMusicArtwork(artwork)
            else -> Glide.with(context)
                .asBitmap()
                .load(artwork)
                .into(object : CustomTarget<Bitmap>() {
                    override fun onResourceReady(
                        resource: Bitmap,
                        transition: Transition<in Bitmap>?
                    ) {
                        if (request != musicScrimRequest) return
                        applyMusicArtwork(resource)
                    }

                    override fun onLoadCleared(placeholder: Drawable?) = Unit

                    override fun onLoadFailed(errorDrawable: Drawable?) {
                        if (request == musicScrimRequest) applyMusicArtwork(null)
                    }
                })
        }
    }

    private fun applyMusicArtwork(bitmap: Bitmap?) {
        musicCardBinding?.vinylRecord?.setCover(bitmap)
        applyMusicScrimColor(bitmap?.let(::dominantColorFromBitmap))
    }

    private fun applyMusicScrimColor(dominant: Int?) {
        val binding = musicCardBinding ?: return
        val base = dominant ?: 0xFFC46A22.toInt()
        val hsv = FloatArray(3)
        Color.colorToHSV(base, hsv)
        hsv[1] = (hsv[1] * 0.95f).coerceIn(0f, 1f)
        hsv[2] = (hsv[2] * 0.95f).coerceIn(0.25f, 1f)
        val tint = Color.HSVToColor(hsv)
        val r = Color.red(tint)
        val g = Color.green(tint)
        val b = Color.blue(tint)
        // 左侧暗部带一点主色，右侧主色半透明；底部再压暗保证暂停按钮和指示点可读。
        val startColor = Color.argb(0xD9, (r * 0.10f).toInt(), (g * 0.10f).toInt(), (b * 0.10f).toInt())
        val endColor = Color.argb(0x99, r, g, b)
        val horizontal = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(startColor, endColor)
        )
        val bottom = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.TRANSPARENT, Color.argb(0xB0, 0, 0, 0))
        )
        binding.vwMusicScrim.background = LayerDrawable(arrayOf<Drawable>(horizontal, bottom))
    }

    private fun dominantColorFromBitmap(bitmap: Bitmap): Int? {
        if (bitmap.isRecycled) return null
        val source = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            bitmap.config == Bitmap.Config.HARDWARE
        ) {
            try {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } catch (_: Exception) {
                null
            }
        } else {
            bitmap
        } ?: return null
        val width = source.width
        val height = source.height
        if (width <= 0 || height <= 0) return null
        val samples = 24
        val stepX = kotlin.math.max(1, width / samples)
        val stepY = kotlin.math.max(1, height / samples)
        val buckets = HashMap<Int, LongArray>()
        var y = stepY / 2
        while (y < height) {
            var x = stepX / 2
            while (x < width) {
                val pixel = source.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val maxC = kotlin.math.max(r, kotlin.math.max(g, b))
                val minC = kotlin.math.min(r, kotlin.math.min(g, b))
                val brightness = (r + g + b) / 3
                if (brightness in 16..245) {
                    val saturation = if (maxC == 0) 0f else (maxC - minC) / maxC.toFloat()
                    // 高饱和颜色权重更高，避免大片黑白背景压过主色。
                    val weight = 100 + (saturation * 300f).toInt()
                    val key = ((r shr 5) shl 10) or ((g shr 5) shl 5) or (b shr 5)
                    val bucket = buckets.getOrPut(key) { LongArray(4) }
                    bucket[0] += weight.toLong()
                    bucket[1] += r.toLong() * weight
                    bucket[2] += g.toLong() * weight
                    bucket[3] += b.toLong() * weight
                }
                x += stepX
            }
            y += stepY
        }
        val best = buckets.values.maxByOrNull { it[0] } ?: return null
        val weight = best[0].coerceAtLeast(1L)
        return Color.rgb(
            (best[1] / weight).toInt(),
            (best[2] / weight).toInt(),
            (best[3] / weight).toInt()
        )
    }

    private fun loadMusicArtwork(view: ImageView, artwork: Any?, blur: Boolean) {
        if (artwork == null) {
            view.setImageResource(R.drawable.image_cover_default)
            return
        }
        val request = Glide.with(context)
            .load(artwork)
            .placeholder(R.drawable.image_cover_default)
            .error(R.drawable.image_cover_default)
        if (blur) {
            request.transform(BlurTransformation(25), CenterCrop())
        }
        request.into(view)
    }

    private fun updateVinylRotation() {
        val view = musicCardBinding?.vinylRecord
        val animator = vinylAnimator
        if (view == null) {
            animator?.cancel()
            vinylAnimator = null
            return
        }
        if (musicPlaying) {
            if (animator != null && animator.isStarted && !animator.isPaused &&
                animator.target === view
            ) {
                return
            }
            animator?.cancel()
            val start = view.rotation
            vinylAnimator = ObjectAnimator.ofFloat(view, View.ROTATION, start, start + 360f).apply {
                duration = 14000L
                interpolator = LinearInterpolator()
                repeatCount = ValueAnimator.INFINITE
                start()
            }
        } else if (animator != null) {
            val rotation = view.rotation
            animator.cancel()
            view.rotation = rotation
            vinylAnimator = null
        }
    }

    private fun updateMusicProgress() {
        val binding = musicCardBinding ?: return
        updateMusicText()
        updateVinylRotation()
        if (musicUiPlaying != musicPlaying) {
            binding.btnMusicPlayPause.setImageResource(
                if (musicPlaying) R.drawable.ic_pause_24dp else R.drawable.ic_play_24dp
            )
            binding.btnMusicPlayPause.contentDescription = context.getString(
                if (musicPlaying) R.string.dual_tts_pause else R.string.audio_play
            )
            musicUiPlaying = musicPlaying
        }
    }

    private fun toggleMusicPlayback() {
        val controller = musicController ?: return
        val controls = controller.transportControls
        if (musicPlaying) {
            controls.pause()
        } else {
            controls.play()
        }
        musicPlaying = !musicPlaying
        updateMusicProgress()
        musicHandler.postDelayed({ if (isShowing) updateMusicState() }, 300)
        musicHandler.postDelayed({ if (isShowing) updateMusicState() }, 1000)
    }

    private fun formatMusicTime(millis: Long): String {
        val totalSeconds = (millis / 1000).coerceAtLeast(0)
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    companion object {
        private val SUPPORTED_MUSIC_PACKAGES = setOf(
            "com.tencent.qqmusic",
            "com.netease.cloudmusic"
        )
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
        musicHandler.removeCallbacks(musicPollRunnable)
        if (!mangaMode && !videoMode) {
            musicHandler.post(musicPollRunnable)
        }
    }

    override fun onStop() {
        cancelPortraitOrientationCheck()
        vinylAnimator?.cancel()
        vinylAnimator = null
        musicHandler.removeCallbacks(musicPollRunnable)
        if (page == Page.STYLE) {
            ReadBookConfig.save()
        }
        super.onStop()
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

    private fun scrollToPosition(position: Int) {
        val layoutManager = tocBinding.rvChapters.layoutManager as? LinearLayoutManager ?: return
        val first = layoutManager.findFirstVisibleItemPosition()
        val last = layoutManager.findLastVisibleItemPosition()
        if (position < first || position > last) {
            tocBinding.rvChapters.scrollToPosition(position)
        }
    }

    private fun moveChapterSelection(delta: Int) {
        val count = chapterAdapter.chapterCount()
        if (count == 0) return
        val current = chapterAdapter.selectedPositionIndex().let { if (it < 0) 0 else it }
        val next = (current + delta).coerceIn(0, count - 1)
        if (next == current) return
        chapterAdapter.setSelected(next)
        scrollToPosition(next)
    }

    private fun activateSelectedChapter() {
        if (chapterAdapter.chapterCount() == 0) return
        val position = chapterAdapter.selectedPositionIndex()
        val chapter = if (position >= 0) chapterAdapter.chapterAt(position) else null
        // 列表里找不到当前章时，不要误跳到第 0 章
        val index = chapter?.index ?: currentChapterIndex
        if (index >= 0) {
            callback.onChapterSelected(index)
            showPage(Page.HOME)
        }
    }

    fun showReadingExitPrompt(bookName: String, onAdd: () -> Unit, onLater: () -> Unit) {
        binaryPrompt.show(
            title = context.getString(R.string.dual_add_shelf_prompt_title),
            summary = context.getString(R.string.dual_add_shelf_prompt_summary, bookName),
            aLabel = context.getString(R.string.add_to_bookshelf),
            bLabel = context.getString(R.string.dual_add_shelf_later),
            onA = onAdd,
            onB = onLater,
            onCancel = {}
        )
    }

    /** 上下屏内容模式切换实际屏幕方向（横屏/竖屏）。 */
    fun setDualContentOrientation(portrait: Boolean) {
        if (contentPortrait == portrait) return
        contentPortrait = portrait
        if (!portraitMode) return
        portraitPreviewView.setScrollMode(!portrait)
        applyPortraitWindowOrientation(portrait)
        mangaController?.setPortraitMode(portrait)
        if (portrait) {
            schedulePortraitOrientationCheck()
        } else {
            cancelPortraitOrientationCheck()
            portraitReverse = false
            mangaController?.setPortraitReverse(false)
        }
        if (!mangaMode) {
            updatePortraitPreview()
        }
        updateDualReadingButtons()
    }

    /** 由宿主根据上屏当前旋转方向设置，保证下屏跟随上屏。 */
    fun setPortraitOrientation(reverse: Boolean) {
        if (portraitReverse == reverse) return
        portraitReverse = reverse
        mangaController?.setPortraitReverse(reverse)
        if (portraitMode) {
            if (contentPortrait) {
                applyPortraitWindowOrientation(true)
            }
            if (!mangaMode) {
                updatePortraitPreview()
            }
        }
    }

    fun setPortraitReadingMode(enabled: Boolean) {
        if (portraitMode == enabled) {
            if (enabled) {
                if (!mangaMode) updatePortraitPreview()
            }
            return
        }
        portraitMode = enabled
        portraitControlsVisible = false
        if (!enabled) {
            contentPortrait = false
        }
        portraitPreviewView.setScrollMode(enabled && !contentPortrait)
        applyPortraitWindowOrientation(if (enabled) contentPortrait else false)
        mangaController?.setPortraitMode(if (enabled) contentPortrait else false)
        if (!enabled) {
            mangaController?.setPortraitReverse(false)
        }
        if (enabled) {
            if (!mangaMode) {
                homeBinding.root.setBackgroundColor(Color.TRANSPARENT)
            }
            showPageSilently(page)
            if (!mangaMode) {
                portraitPreviewView.refreshStyle()
                updatePortraitPreview()
            }
            if (contentPortrait) schedulePortraitOrientationCheck()
        } else {
            cancelPortraitOrientationCheck()
            if (!mangaMode) {
                homeBinding.root.setBackgroundColor(
                    androidx.core.content.ContextCompat.getColor(context, R.color.background)
                )
            }
            // 覆盖层隐藏过封面/音乐卡片，退出内容模式后必须恢复，否则下屏只剩空白背景。
            homeBinding.vpReaderCards.visibility = View.VISIBLE
            showPage(Page.HOME)
        }
        updateDualReadingButtons()
    }

    private fun updatePortraitChrome() {
        if (!portraitMode || mangaMode) return
        val home = page == Page.HOME
        if (!home) {
            homeBinding.root.visibility = View.GONE
            portraitPreviewView.visibility = View.GONE
            return
        }
        val showOverlay = portraitControlsVisible
        portraitPreviewView.visibility = View.VISIBLE
        homeBinding.root.visibility = if (showOverlay) View.VISIBLE else View.GONE
        homeBinding.llHomeHeader.visibility =
            if (showOverlay) View.VISIBLE else View.GONE
        homeBinding.llHomeButtons.visibility =
            if (showOverlay) View.VISIBLE else View.GONE
        homeBinding.vpReaderCards.visibility = View.GONE
        homeBinding.llReaderPageDots.visibility = View.GONE
        homeBinding.tvNotificationTip.visibility = View.GONE
        homeTouchLayer.visibility = View.GONE
        if (showOverlay) {
            homeBinding.root.setBackgroundColor(Color.TRANSPARENT)
            homeBinding.root.bringToFront()
            homeBinding.tvHomeTitle.visibility = View.VISIBLE
            updateHomePageHeader()
        } else {
            homeBinding.root.setBackgroundColor(
                androidx.core.content.ContextCompat.getColor(context, R.color.background)
            )
        }
        updateDualReadingButtons()
    }

    private fun schedulePortraitOrientationCheck() {
        cancelPortraitOrientationCheck()
        val check = Runnable {
            portraitOrientationCheck = null
            if (!portraitMode || !contentPortrait) return@Runnable
            if (binding.root.width > binding.root.height) {
                callback.onDualPortraitOrientationBlocked()
            }
        }
        portraitOrientationCheck = check
        binding.root.postDelayed(check, 900L)
    }

    private fun cancelPortraitOrientationCheck() {
        portraitOrientationCheck?.let { binding.root.removeCallbacks(it) }
        portraitOrientationCheck = null
    }

    private fun applyPortraitWindowOrientation(portrait: Boolean) {
        val w = window ?: return
        val attrs = w.attributes
        attrs.screenOrientation = when {
            orientationLocked -> ActivityInfo.SCREEN_ORIENTATION_LOCKED
            portrait -> if (portraitReverse) {
                ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            else -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        w.attributes = attrs
    }

    private fun previewTextScale(): Float {
        val upperDisplay = DualScreenHelper.findDisplays(context)?.top
        val lowerPpi = DualScreenHelper.physicalPpi(presentationDisplay)
        val upperPpi = upperDisplay?.let(DualScreenHelper::physicalPpi)
        if (lowerPpi != null && upperPpi != null && upperPpi > 0f) {
            return (lowerPpi / upperPpi).coerceIn(0.5f, 2.5f)
        }
        val lower = DisplayMetrics()
        presentationDisplay.getMetrics(lower)
        val upper = context.resources.displayMetrics
        // 未知面板无法由分辨率算出英寸数，保留逻辑密度比例兜底，避免拿
        // 部分设备不准确的 xdpi 让下屏字号突然变大或变小。
        val lowerDensity = lower.scaledDensity.takeIf { it.isFinite() && it > 0f }
            ?: (lower.densityDpi / 160f)
        val upperDensity = upper.scaledDensity.takeIf { it.isFinite() && it > 0f }
            ?: (upper.densityDpi / 160f)
        return (lowerDensity / upperDensity).coerceIn(0.5f, 2.5f)
    }

    fun updatePortraitPreview() {
        if (!portraitMode || mangaMode) return
        val currentChapter = ReadBook.curTextChapter
        if (currentChapter?.dualPairLayout == true) {
            val page = currentChapter.getLowerPage(ReadBook.durPageIndex.coerceAtLeast(0))
            portraitPreviewView.setScrollMode(false)
            portraitPreviewView.setDualPage(page, previewTextScale())
            return
        }
        if (!contentPortrait) {
            val (blocks, anchorBlocks) = buildNextPagePreview()
            portraitPreviewView.setPreviewBlocks(
                blocks,
                alignBottom = false,
                anchorBlockCount = anchorBlocks
            )
            return
        }
        val previous = !portraitReverse
        val blocks = if (portraitReverse) {
            // 设备向左旋转：上屏在左、当前页在上屏，下屏在右显示下一页。
            buildNextPagePreviewBlocks()
        } else {
            // 设备向右旋转：下屏在左，左侧应显示上一页，上屏在右显示当前页。
            // 下屏比上屏矮，上一页显示不下时应显示页尾，才能和右屏当前页衔接。
            buildPreviousPagePreviewBlocks()
        }
        portraitPreviewView.setPreviewBlocks(blocks, alignBottom = previous)
    }

    fun updatePortraitScroll(progress: Float) {
        if (!portraitMode || mangaMode || contentPortrait) return
        if (ReadBook.curTextChapter?.dualPairLayout == true) return
        portraitPreviewView.setScrollProgress(progress)
    }

    private fun buildPreviousPagePreviewBlocks(): List<DualPreviewBlock> {
        val page = previousPreviewPage() ?: return emptyList()
        return buildPagePreviewBlocks(page)
    }

    private fun buildNextPagePreviewBlocks(): List<DualPreviewBlock> {
        val page = nextPreviewPage() ?: return emptyList()
        return buildPagePreviewBlocks(page)
    }

    private fun previousPreviewPage(): TextPage? {
        val chapter = ReadBook.curTextChapter
        if (chapter != null) {
            val current = ReadBook.durPageIndex.coerceAtLeast(0)
            if (current > 0) {
                return chapter.getPage(current - 1)
            }
        }
        val prev = ReadBook.prevTextChapter ?: return null
        if (prev.lastIndex < 0) return null
        return prev.getPage(prev.lastIndex)
    }

    private fun nextPreviewPage(): TextPage? {
        val chapter = ReadBook.curTextChapter
        if (chapter != null) {
            val current = ReadBook.durPageIndex.coerceAtLeast(0)
            if (current + 1 <= chapter.lastIndex) {
                chapter.getPage(current + 1)?.let { return it }
            }
        }
        val next = ReadBook.nextTextChapter ?: return null
        if (next.pageSize <= 0) return null
        return next.getPage(0)
    }

    /**
     * 返回下屏预览内容，以及其中第一页（即上屏下一页）的块数量。
     * 横屏上下屏滚动时，下屏以上屏当前页滚动比例为准，在第一页预览中连续滚动；
     * 跨页时上屏进入下一页，下屏内容会同步重建为新的下一页预览。
     */
    private fun buildNextPagePreview(): Pair<List<DualPreviewBlock>, Int> {
        val chapter = ReadBook.curTextChapter ?: return emptyList<DualPreviewBlock>() to 0
        val current = ReadBook.durPageIndex.coerceAtLeast(0)
        val blocks = ArrayList<DualPreviewBlock>()
        var anchorBlocks = 0
        var textLength = 0
        var pageCount = 0
        fun appendPage(page: TextPage) {
            val before = blocks.size
            appendPagePreviewBlocks(page, blocks)
            if (blocks.size > before) {
                textLength += page.text.length
                pageCount++
                if (anchorBlocks == 0) anchorBlocks = blocks.size
            }
        }
        for (i in (current + 1)..chapter.lastIndex) {
            if (textLength >= 6000 || pageCount >= 8 || blocks.size >= 24) break
            chapter.getPage(i)?.let(::appendPage)
        }
        if (textLength < 6000 && pageCount < 8 && blocks.size < 24) {
            ReadBook.nextTextChapter?.let { next ->
                for (i in 0 until next.pageSize) {
                    if (textLength >= 6000 || pageCount >= 8 || blocks.size >= 24) break
                    next.getPage(i)?.let(::appendPage)
                }
            }
        }
        return blocks to anchorBlocks
    }

    private fun buildPagePreviewBlocks(page: TextPage): List<DualPreviewBlock> {
        val blocks = ArrayList<DualPreviewBlock>()
        appendPagePreviewBlocks(page, blocks)
        return blocks
    }

    private fun appendPagePreviewBlocks(page: TextPage, out: MutableList<DualPreviewBlock>) {
        val text = StringBuilder()
        val inlineImages = ArrayList<String>()
        fun flushText(paragraphBreak: Boolean = false) {
            if (text.isNotEmpty()) {
                out.add(
                    DualPreviewBlock(
                        text = text.toString(),
                        paragraphBreak = paragraphBreak,
                        inlineImages = inlineImages.toList()
                    )
                )
                text.setLength(0)
                inlineImages.clear()
            }
        }
        for (line in page.lines) {
            if (line.columns.isEmpty()) {
                text.append(line.text)
                if (!line.isImage && line.isParagraphEnd) flushText(true)
                continue
            }
            for (column in line.columns) {
                when (column) {
                    is ImageColumn -> {
                        if (line.isImage) {
                            flushText()
                            out.add(
                                DualPreviewBlock(
                                    imageSrc = column.src,
                                    paragraphBreak = true
                                )
                            )
                        } else {
                            text.append(DUAL_INLINE_IMAGE_CHAR)
                            inlineImages.add(column.src)
                        }
                    }
                    is TextColumn -> text.append(column.charData)
                }
            }
            if (!line.isImage && line.isParagraphEnd) flushText(true)
        }
        flushText()
    }

    val isReadingExitPromptShowing: Boolean
        get() = binaryPrompt.isShowing

    private fun screenshotOverlay(): DualScreenshotResultOverlay {
        return screenshotResultOverlay ?: DualScreenshotResultOverlay(context, binding.root).also {
            screenshotResultOverlay = it
        }
    }

    fun isScreenshotResultShowing(): Boolean = screenshotResultOverlay?.isShowing == true

    fun showScreenshotResult(
        bitmap: Bitmap,
        uri: Uri?,
        savedToGallery: Boolean,
        onShare: () -> Unit,
        onRetake: () -> Unit
    ) {
        screenshotOverlay().show(bitmap, uri, savedToGallery, onShare, onRetake)
    }

    fun hideScreenshotResult() {
        screenshotResultOverlay?.dismiss()
    }

    fun handleKey(event: KeyEvent): Boolean {
        screenshotResultOverlay?.takeIf { it.isShowing }?.let {
            return it.handleKey(event)
        }
        if (event.action == KeyEvent.ACTION_DOWN &&
            event.repeatCount == 0 &&
            event.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT
        ) {
            host.startDualScreenshot()
            return true
        }
        if (binaryPrompt.isShowing) {
            return binaryPrompt.handleKey(event)
        }
        if (callback.isUpperConfigActive()) {
            return callback.handleUpperConfigKey(event)
        }
        val rawCode = event.keyCode
        // 确认/返回使用可绑定按键；方向键与 L1/R1 章节切换保持固定（见按键绑定页说明）。
        val code = when {
            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, rawCode) ->
                KeyEvent.KEYCODE_BUTTON_A

            DualKeyBindings.matches(context, DualKeyBindings.BACK, rawCode) ->
                KeyEvent.KEYCODE_BUTTON_B

            else -> rawCode
        }
        val down = event.action == KeyEvent.ACTION_DOWN
        if (videoMode && page == Page.HOME) {
            when (code) {
                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_PAGE_UP,
                KeyEvent.KEYCODE_BUTTON_L1 -> {
                    if (down) callback.onVideoSeekBy(-10_000L)
                    return true
                }

                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_PAGE_DOWN,
                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    if (down) callback.onVideoSeekBy(10_000L)
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_BUTTON_X,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    if (down && event.repeatCount == 0) callback.onVideoPlayPause()
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BACK -> {
                    if (down && event.repeatCount == 0) callback.onBack()
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_MENU -> {
                    if (down && event.repeatCount == 0) showPage(Page.TOC)
                    return true
                }
            }
        }
        val controller = mangaController
        if (mangaMode && page == Page.HOME && controller != null) {
            val isDirection = rawCode == KeyEvent.KEYCODE_DPAD_UP ||
                rawCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                rawCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                rawCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                rawCode == KeyEvent.KEYCODE_PAGE_UP ||
                rawCode == KeyEvent.KEYCODE_PAGE_DOWN
            if (isDirection) {
                if (down) {
                    controller.handleDirection(rawCode, event.repeatCount)
                }
                return true
            }
        }
        if (portraitMode) {
            if (DualKeyBindings.matches(context, DualKeyBindings.BACK, rawCode) ||
                rawCode == KeyEvent.KEYCODE_BACK
            ) {
                if (down && event.repeatCount == 0) callback.onExitDualPortraitReading()
                return true
            }
            if (down && event.repeatCount == 0) {
                when (code) {
                    KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_PAGE_UP -> {
                        callback.onTurnPage(false)
                        return true
                    }

                    KeyEvent.KEYCODE_DPAD_RIGHT,
                    KeyEvent.KEYCODE_PAGE_DOWN -> {
                        callback.onTurnPage(true)
                        return true
                    }

                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_BUTTON_L1 -> {
                        callback.onPrevChapter()
                        return true
                    }

                    KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_BUTTON_R1 -> {
                        callback.onNextChapter()
                        return true
                    }
                }
            }
            return false
        }
        when (page) {
            Page.HOME -> when (code) {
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

                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_BUTTON_L1 -> {
                    if (down && event.repeatCount == 0) callback.onPrevChapter()
                    return true
                }

                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    if (down && event.repeatCount == 0) callback.onNextChapter()
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    if (down && event.repeatCount == 0) showPage(Page.TOC)
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BACK -> {
                    if (down && event.repeatCount == 0) callback.onBack()
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_MENU -> {
                    if (down && event.repeatCount == 0) showPage(Page.SETTINGS)
                    return true
                }
            }

            Page.TOC -> when (code) {
                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (down) moveChapterSelection(-1)
                    return true
                }

                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (down) moveChapterSelection(1)
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    if (down && event.repeatCount == 0) activateSelectedChapter()
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BACK -> {
                    if (down && event.repeatCount == 0) showPage(Page.HOME)
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_MENU -> {
                    if (down && event.repeatCount == 0) showPage(Page.SETTINGS)
                    return true
                }

                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_PAGE_UP,
                KeyEvent.KEYCODE_PAGE_DOWN,
                KeyEvent.KEYCODE_BUTTON_L1,
                KeyEvent.KEYCODE_BUTTON_R1 -> return true
            }

            Page.TTS -> when (code) {
                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    if (down && event.repeatCount == 0) {
                        callback.onToggleReadAloud()
                        binding.root.postDelayed({ if (isShowing) upTtsState() }, 150)
                    }
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BACK -> {
                    if (down && event.repeatCount == 0) showPage(Page.HOME)
                    return true
                }

                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_PAGE_UP -> {
                    if (down && event.repeatCount == 0) callback.onPrevSentence()
                    return true
                }

                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_PAGE_DOWN -> {
                    if (down && event.repeatCount == 0) callback.onNextSentence()
                    return true
                }

                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_BUTTON_L1 -> {
                    if (down && event.repeatCount == 0) callback.onPrevChapter()
                    return true
                }

                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_BUTTON_R1 -> {
                    if (down && event.repeatCount == 0) callback.onNextChapter()
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_MENU -> {
                    if (down && event.repeatCount == 0) showPage(Page.SETTINGS)
                    return true
                }
            }

            Page.STYLE,
            Page.SETTINGS -> {
                if (page == Page.STYLE && down && event.repeatCount == 0 &&
                    DualKeyBindings.matches(context, DualKeyBindings.DETAIL, rawCode)
                ) {
                    callback.onOpenStyleMenu()
                    return true
                }
                when (code) {
                KeyEvent.KEYCODE_BUTTON_B,
                KeyEvent.KEYCODE_BACK -> {
                    if (down && event.repeatCount == 0) showPage(Page.HOME)
                    return true
                }

                KeyEvent.KEYCODE_BUTTON_START,
                KeyEvent.KEYCODE_MENU -> {
                    if (down && event.repeatCount == 0) showPage(Page.SETTINGS)
                    return true
                }

                KeyEvent.KEYCODE_DPAD_LEFT,
                KeyEvent.KEYCODE_DPAD_RIGHT,
                KeyEvent.KEYCODE_DPAD_UP,
                KeyEvent.KEYCODE_DPAD_DOWN,
                KeyEvent.KEYCODE_BUTTON_A,
                KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_NUMPAD_ENTER,
                KeyEvent.KEYCODE_BUTTON_L1,
                KeyEvent.KEYCODE_BUTTON_R1,
                KeyEvent.KEYCODE_PAGE_UP,
                KeyEvent.KEYCODE_PAGE_DOWN -> return true
                }
            }
        }
        return false
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        return handleKey(event) || super.dispatchKeyEvent(event)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (page != Page.HOME) {
            showPage(Page.HOME)
        } else {
            callback.onBack()
        }
    }
}
