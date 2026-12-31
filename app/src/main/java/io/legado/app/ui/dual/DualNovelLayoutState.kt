package io.legado.app.ui.dual

import android.content.Context
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.utils.dpToPx
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 竖屏双屏“小说双页模式”的排版参数。
 *
 * 双页模式不使用下屏预览重排，而是让上屏页和下屏页交替分页：
 * 上屏按自己的内容区排版，下屏按自己的内容区排版，正文连续向后排。
 * 因此布局线程需要知道下屏的物理页容和 PPI 倍数。
 */
object DualNovelLayoutState {

    data class Snapshot(
        /** 当前上屏是否是双页对中先读的那一页（设备向左旋转时上屏在左）。 */
        val mainIsFirst: Boolean,
        val lowerVisibleWidth: Int,
        val lowerVisibleHeight: Int,
        val lowerPaddingLeft: Int,
        val lowerPaddingTop: Int,
        val lowerPaddingRight: Int,
        val lowerPaddingBottom: Int,
        val lowerViewWidth: Int,
        val lowerViewHeight: Int,
        val textScale: Float
    )

    @Volatile
    private var enabled = false

    @Volatile
    private var mainIsFirst = true

    @Volatile
    private var lowerPortraitWidth = 0

    @Volatile
    private var lowerPortraitHeight = 0

    @Volatile
    private var textScale = 1f

    /** 横屏双屏小说的下屏预览需要和上屏连续滚动时，页面高度至少撑满一屏。 */
    @Volatile
    private var landscapeFullPage = false

    /** 竖屏双屏图文排版：图片按屏幕适配，避免上屏原图尺寸较小而下屏预览铺满屏幕。 */
    @Volatile
    private var portraitImageFit = false

    /**
     * 更新双页模式状态。返回 true 表示页面分页条件发生变化，需要重新排版当前章节。
     */
    fun update(
        context: Context,
        enabled: Boolean,
        mainIsFirst: Boolean,
        landscapeFullPage: Boolean = false,
        portraitImageFit: Boolean = false
    ): Boolean {
        val oldEnabled = this.enabled
        val oldMainIsFirst = this.mainIsFirst
        val oldWidth = lowerPortraitWidth
        val oldHeight = lowerPortraitHeight
        val oldScale = textScale
        val oldLandscapeFullPage = this.landscapeFullPage
        val oldPortraitImageFit = this.portraitImageFit
        if (!enabled) {
            this.enabled = false
            this.landscapeFullPage = landscapeFullPage
            this.portraitImageFit = portraitImageFit
            return oldEnabled ||
                oldLandscapeFullPage != landscapeFullPage ||
                oldPortraitImageFit != portraitImageFit
        }
        val displays = DualScreenHelper.findDisplays(context)
        if (displays == null) {
            this.enabled = false
            this.landscapeFullPage = false
            this.portraitImageFit = false
            return oldEnabled || oldLandscapeFullPage || oldPortraitImageFit
        }
        val lower = displays.bottom
        val mode = lower.mode
        val width = min(mode.physicalWidth, mode.physicalHeight)
        val height = max(mode.physicalWidth, mode.physicalHeight)
        if (width <= 0 || height <= 0) {
            this.enabled = false
            this.landscapeFullPage = false
            this.portraitImageFit = false
            return oldEnabled || oldLandscapeFullPage || oldPortraitImageFit
        }
        val lowerPpi = DualScreenHelper.physicalPpi(lower)
        val upperPpi = DualScreenHelper.physicalPpi(displays.top)
        val scale = if (lowerPpi != null && upperPpi != null && upperPpi > 0f) {
            (lowerPpi / upperPpi).coerceIn(0.5f, 2.5f)
        } else {
            val lowerMetrics = DualScreenHelper.displayMetrics(context, lower)
            val lowerDensity = lowerMetrics.scaledDensity
                .takeIf { it.isFinite() && it > 0f }
                ?: (lowerMetrics.densityDpi / 160f)
            val upperDensity = context.resources.displayMetrics.scaledDensity
                .takeIf { it.isFinite() && it > 0f }
                ?: (context.resources.displayMetrics.densityDpi / 160f)
            (lowerDensity / upperDensity).coerceIn(0.5f, 2.5f)
        }
        this.enabled = true
        this.landscapeFullPage = false
        this.portraitImageFit = portraitImageFit
        this.mainIsFirst = mainIsFirst
        this.lowerPortraitWidth = width
        this.lowerPortraitHeight = height
        this.textScale = scale
        return !oldEnabled ||
            oldMainIsFirst != mainIsFirst ||
            oldWidth != width ||
            oldHeight != height ||
            abs(oldScale - scale) > 0.001f ||
            oldLandscapeFullPage ||
            oldPortraitImageFit != portraitImageFit
    }

    fun isLandscapeFullPage(): Boolean = landscapeFullPage

    fun isPortraitImageFit(): Boolean = portraitImageFit

    fun snapshot(): Snapshot? {
        if (!enabled) return null
        val width = lowerPortraitWidth
        val height = lowerPortraitHeight
        val scale = textScale
        if (width <= 0 || height <= 0) return null
        val upperPaddingLeft = ReadBookConfig.paddingLeft.dpToPx()
        val upperPaddingTop = ReadBookConfig.paddingTop.dpToPx()
        val upperPaddingRight = ReadBookConfig.paddingRight.dpToPx()
        val upperPaddingBottom = ReadBookConfig.paddingBottom.dpToPx()
        val paddingLeft = (upperPaddingLeft * scale).roundToInt()
        val paddingTop = (upperPaddingTop * scale).roundToInt()
        val paddingRight = (upperPaddingRight * scale).roundToInt()
        val paddingBottom = (upperPaddingBottom * scale).roundToInt()
        val visibleWidth = width - paddingLeft - paddingRight
        val visibleHeight = height - paddingTop - paddingBottom
        if (visibleWidth <= 0 || visibleHeight <= 0) return null
        return Snapshot(
            mainIsFirst = mainIsFirst,
            lowerVisibleWidth = visibleWidth,
            lowerVisibleHeight = visibleHeight,
            lowerPaddingLeft = paddingLeft,
            lowerPaddingTop = paddingTop,
            lowerPaddingRight = paddingRight,
            lowerPaddingBottom = paddingBottom,
            lowerViewWidth = width,
            lowerViewHeight = height,
            textScale = scale
        )
    }
}
