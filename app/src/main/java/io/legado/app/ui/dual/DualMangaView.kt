package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Color
import android.graphics.RectF
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import android.view.ViewConfiguration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import io.legado.app.R
import io.legado.app.data.entities.Book
import io.legado.app.model.ImageProvider
import io.legado.app.model.ReadBook
import io.legado.app.utils.BitmapUtils
import io.legado.app.utils.SvgUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * 双屏漫画的共享状态。
 *
 * 横屏：上下两屏组成一个连续视口，同一张长图从上行延续到下行；
 * 竖屏：上下两屏各显示一张图（当前页/下一页）。
 * 两屏共用缩放、滚动和翻页状态。
 */
class DualMangaController(private val context: Context) {

    private enum class Orientation { LANDSCAPE, PORTRAIT }

    var onTurnPage: ((Boolean) -> Unit)? = null
    var onControlsChanged: ((Boolean) -> Unit)? = null

    var isActive: Boolean = false
        private set
    var controlsVisible: Boolean = false
        private set

    private var orientation = Orientation.LANDSCAPE
    private var portraitReverse = false
    private var lowerScreenEnabled = true
    private var book: Book? = null
    private var currentUrls: List<String> = emptyList()
    private var nextUrls: List<String> = emptyList()
    private var currentBitmaps: List<Bitmap> = emptyList()
    private var nextBitmaps: List<Bitmap> = emptyList()
    // 横屏滚动流：当前页 + 已经向下拼接的后续页。
    private var streamUrls: List<String> = emptyList()
    private var streamBitmaps: List<Bitmap> = emptyList()
    private var streamAppendedNext = false
    private var currentPageLoading = false
    private var upperWidth = 0
    private var upperHeight = 0
    private var lowerWidth = 0
    private var lowerHeight = 0
    private var zoom = 1f
    private var panX = 0f
    private var panY = 0f
    // 竖屏时上下/左右两块屏各显示一张图，必须各自独立滚动。
    private val portraitPanY = floatArrayOf(0f, 0f)
    private var loadJob: Job? = null
    private var requestId = 0
    private val views = ArrayList<DualMangaView>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val loadingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }

    fun registerView(view: DualMangaView) {
        if (views.none { it === view }) views.add(view)
    }

    fun unregisterView(view: DualMangaView) {
        views.remove(view)
    }

    fun setBook(book: Book) {
        this.book = book
        isActive = true
        orientation = if (isPortraitMode()) Orientation.PORTRAIT else Orientation.LANDSCAPE
    }

    fun clear() {
        requestId++
        loadJob?.cancel()
        loadJob = null
        book = null
        isActive = false
        currentUrls = emptyList()
        nextUrls = emptyList()
        currentBitmaps = emptyList()
        nextBitmaps = emptyList()
        streamUrls = emptyList()
        streamBitmaps = emptyList()
        streamAppendedNext = false
        currentPageLoading = false
        resetTransform()
        invalidateViews()
    }

    fun release() {
        clear()
        scope.cancel()
    }

    /**
     * 竖屏双屏中，向左/向右旋转会让上下屏互换左右位置。
     * 阅读顺序要求左边的物理屏幕显示当前页（上一页），右边显示下一页。
     */
    /** 横屏下屏显示控制面板时，漫画只占用上屏视口并保持连续滚动。 */
    fun setLowerScreenEnabled(enabled: Boolean) {
        if (lowerScreenEnabled == enabled) return
        lowerScreenEnabled = enabled
        resetTransform()
        clampTransform()
        invalidateViews()
    }

    fun setPortraitReverse(reverse: Boolean) {
        if (portraitReverse == reverse) return
        portraitReverse = reverse
        invalidateViews()
    }

    fun setPortraitMode(enabled: Boolean) {
        val next = if (enabled) Orientation.PORTRAIT else Orientation.LANDSCAPE
        if (orientation == next) return
        orientation = next
        if (enabled) {
            streamUrls = emptyList()
            streamBitmaps = emptyList()
        } else {
            streamUrls = currentUrls
            streamBitmaps = currentBitmaps
        }
        streamAppendedNext = false
        resetTransform()
        invalidateViews()
    }

    fun setControlsVisible(visible: Boolean) {
        if (controlsVisible == visible) return
        controlsVisible = visible
        onControlsChanged?.invoke(visible)
    }

    fun toggleControls() {
        setControlsVisible(!controlsVisible)
    }

    fun setPages(book: Book, currentUrls: List<String>, nextUrls: List<String>) {
        this.book = book
        isActive = true
        val oldNextUrls = this.nextUrls
        val pageChanged = currentUrls != this.currentUrls
        // 横屏自动滚到下一页时，新的 currentUrls 已经位于长图流末尾，
        // 这时必须保留已经拼好的内容，不能因为页面变化而丢掉上一页/上一章。
        val continuingStream = !isPortraitMode() &&
            currentUrls.isNotEmpty() &&
            streamUrls.size >= currentUrls.size &&
            streamUrls.takeLast(currentUrls.size) == currentUrls
        this.currentUrls = currentUrls
        this.nextUrls = nextUrls
        val resetStream = pageChanged && !continuingStream
        if (resetStream) {
            resetTransform()
            // 新页解码完成前保留旧画面，避免翻页/切换章节时先清空成黑屏再出现图片。
            streamUrls = currentUrls
            streamAppendedNext = false
            invalidateViews()
        } else if (continuingStream) {
            streamAppendedNext = false
        } else if (nextUrls != oldNextUrls) {
            streamAppendedNext = false
        } else if (!pageChanged && !isPortraitMode() && streamBitmaps.isEmpty()) {
            streamUrls = currentUrls
            streamBitmaps = currentBitmaps
        }
        loadJob?.cancel()
        currentPageLoading = true
        val request = ++requestId
        val currentUrlSnapshot = currentUrls
        val nextUrlSnapshot = nextUrls
        val bookSnapshot = book
        loadJob = scope.launch {
            val loadedCurrent = withContext(Dispatchers.IO) {
                val result = ArrayList<Bitmap>()
                for (url in currentUrlSnapshot) {
                    loadBitmap(bookSnapshot, url)?.let { result.add(it) }
                }
                result
            }
            if (request != requestId) return@launch
            currentBitmaps = loadedCurrent
            if (!isPortraitMode() && (resetStream || streamBitmaps.isEmpty())) {
                if (loadedCurrent.isNotEmpty() || streamBitmaps.isEmpty()) {
                    streamUrls = currentUrls
                    streamBitmaps = loadedCurrent
                }
            }
            invalidateViews()
            val loadedNext = withContext(Dispatchers.IO) {
                val result = ArrayList<Bitmap>()
                for (url in nextUrlSnapshot) {
                    loadBitmap(bookSnapshot, url)?.let { result.add(it) }
                }
                result
            }
            if (request != requestId) return@launch
            nextBitmaps = loadedNext
            currentPageLoading = false
            invalidateViews()
            // 用户可能已经滚到当前页底部，此时下一页/下一章图片才加载完成；
            // 必须在加载完成后再次检查，否则底部不会自动拼接。
            maybeAppendNextPage()
        }
    }

    private suspend fun loadBitmap(book: Book, src: String): Bitmap? {
        if (src.isBlank()) return null
        return try {
            var file = ImageProvider.cacheImage(book, src, ReadBook.bookSource)
            var bitmap = decodeMangaFile(file)
            if (bitmap == null && file.exists()) {
                // 上一次下载中断/源站返回错误页面时可能留下无法解码的缓存文件。
                // 删除后重新下载一次，避免该图片永久黑屏。
                file.delete()
                file = ImageProvider.cacheImage(book, src, ReadBook.bookSource)
                bitmap = decodeMangaFile(file)
            }
            bitmap
        } catch (e: Throwable) {
            null
        }
    }

    private fun decodeMangaFile(file: java.io.File): Bitmap? {
        if (!file.exists() || file.length() <= 0L) return null
        return try {
            // 双屏漫画流会长期持有 Bitmap。不能直接使用 ImageProvider 的 LruCache
            // Bitmap（缓存淘汰时会 recycle），否则下一次 onDraw 会抛
            // “Canvas: trying to use a recycled bitmap”。
            // 同时限制解码高度，避免超长条漫解码出数百 MB 的单张 Bitmap。
            val width = decodeWidth()
            val maxHeight = maxOf(4096, width * 2)
            BitmapUtils.decodeBitmap(file.absolutePath, width, maxHeight)
                ?: SvgUtils.createBitmap(file.absolutePath, width, maxHeight)
        } catch (e: Throwable) {
            null
        }
    }

    private fun decodeWidth(): Int {
        val screenWidth = maxOf(
            upperWidth,
            lowerWidth,
            context.resources.displayMetrics.widthPixels
        )
        return (screenWidth * 2).coerceIn(720, 2400)
    }

    fun onViewSizeChanged(screenIndex: Int, width: Int, height: Int) {
        if (screenIndex == 0) {
            upperWidth = width
            upperHeight = height
        } else {
            lowerWidth = width
            lowerHeight = height
        }
        clampTransform()
        invalidateViews()
    }

    private fun isPortraitMode() = orientation == Orientation.PORTRAIT

    /** 以主屏宽度作为虚拟画布参考宽度；副屏按自己的宽度缩放显示，避免横向被裁切。 */
    private fun layoutWidth(): Float {
        return when {
            upperWidth > 0 -> upperWidth.toFloat()
            lowerWidth > 0 -> lowerWidth.toFloat()
            else -> 1f
        }
    }

    private fun lowerScale(): Float {
        if (upperWidth <= 0 || lowerWidth <= 0) return 1f
        return lowerWidth.toFloat() / upperWidth.toFloat()
    }

    private fun combinedHeight(): Float {
        if (!lowerScreenEnabled) {
            return upperHeight.toFloat().coerceAtLeast(1f)
        }
        return (upperHeight + lowerHeight / lowerScale().coerceAtLeast(0.01f))
            .coerceAtLeast(1f)
    }

    private fun baseContentHeight(): Float {
        val bitmaps = if (isPortraitMode()) currentBitmaps
        else streamBitmaps.ifEmpty { currentBitmaps }
        if (bitmaps.isEmpty()) return 0f
        val width = layoutWidth()
        return bitmaps.sumOf { bitmap ->
            bitmap.height.toDouble() * width / bitmap.width.coerceAtLeast(1).toDouble()
        }.toFloat()
    }

    private fun maxPanX(): Float {
        return max(0f, layoutWidth() * zoom - layoutWidth())
    }

    private fun maxPanY(): Float {
        return max(0f, baseContentHeight() * zoom - combinedHeight())
    }

    private fun clampTransform() {
        if (isPortraitMode()) {
            zoom = zoom.coerceIn(1f, 4f)
            panX = 0f
            panY = 0f
            for (index in portraitPanY.indices) {
                portraitPanY[index] = portraitPanY[index].coerceIn(0f, portraitMaxPanY(index))
            }
            return
        }
        zoom = zoom.coerceIn(1f, 4f)
        panX = panX.coerceIn(0f, maxPanX())
        panY = panY.coerceIn(0f, maxPanY())
    }

    private fun resetTransform() {
        zoom = 1f
        panX = 0f
        panY = 0f
        portraitPanY[0] = 0f
        portraitPanY[1] = 0f
    }

    private fun invalidateViews() {
        views.forEach { it.invalidate() }
    }

    fun handleDirection(keyCode: Int, repeatCount: Int): Boolean {
        if (!isActive) return false
        if (isPortraitMode()) {
            val handled = keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                keyCode == KeyEvent.KEYCODE_DPAD_DOWN ||
                keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                keyCode == KeyEvent.KEYCODE_DPAD_RIGHT ||
                keyCode == KeyEvent.KEYCODE_PAGE_UP ||
                keyCode == KeyEvent.KEYCODE_PAGE_DOWN
            if (!handled) return false
            if (repeatCount == 0) {
                when (keyCode) {
                    KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_LEFT,
                    KeyEvent.KEYCODE_PAGE_UP -> turnPage(false)

                    KeyEvent.KEYCODE_DPAD_DOWN,
                    KeyEvent.KEYCODE_DPAD_RIGHT,
                    KeyEvent.KEYCODE_PAGE_DOWN -> turnPage(true)
                }
            }
            return true
        }
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                scrollBy(-scrollStep())
                true
            }

            KeyEvent.KEYCODE_DPAD_DOWN -> {
                scrollBy(scrollStep())
                true
            }

            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_PAGE_UP -> {
                if (repeatCount == 0) turnPage(false)
                true
            }

            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_PAGE_DOWN -> {
                if (repeatCount == 0) turnPage(true)
                true
            }

            else -> false
        }
    }

    private fun scrollStep(): Float {
        val upper = upperHeight.toFloat()
        val lower: Float = if (lowerScreenEnabled) lowerHeight.toFloat() else 0f
        return maxOf(upper, lower, 1f) * 0.6f
    }

    fun scrollBy(delta: Float, screenIndex: Int = 0) {
        if (!isActive) return
        if (isPortraitMode()) {
            val index = screenIndex.coerceIn(0, 1)
            val maxY = portraitMaxPanY(index)
            portraitPanY[index] = (portraitPanY[index] + delta).coerceIn(0f, maxY)
            invalidateViews()
            return
        }
        panY += delta
        clampTransform()
        maybeAppendNextPage()
        trimStreamCache()
        invalidateViews()
    }

    fun onDrag(distanceX: Float, distanceY: Float, screenIndex: Int) {
        if (!isActive) return
        if (isPortraitMode()) {
            val index = screenIndex.coerceIn(0, 1)
            val maxY = portraitMaxPanY(index)
            portraitPanY[index] = (portraitPanY[index] + distanceY).coerceIn(0f, maxY)
            invalidateViews()
            return
        }
        val scale = if (screenIndex == 1) lowerScale() else 1f
        val dx = distanceX / scale.coerceAtLeast(0.01f)
        val dy = distanceY / scale.coerceAtLeast(0.01f)
        if (zoom > 1f) {
            panX += dx
            panY += dy
        } else {
            panY += dy
        }
        clampTransform()
        maybeAppendNextPage()
        trimStreamCache()
        invalidateViews()
    }

    fun onFling(velocityX: Float, velocityY: Float) {
        if (!isActive || zoom > 1f) return
        if (abs(velocityX) <= abs(velocityY) || abs(velocityX) < 500f) return
        turnPage(velocityX < 0)
    }

    fun scaleBy(factor: Float, focusX: Float, focusY: Float, screenIndex: Int) {
        if (!isActive) return
        val oldZoom = zoom
        val newZoom = (zoom * factor).coerceIn(1f, 4f)
        if (newZoom == oldZoom) return
        if (isPortraitMode()) {
            zoom = newZoom
            clampTransform()
            invalidateViews()
            return
        }
        val scale = if (screenIndex == 1) lowerScale() else 1f
        val focusRefX = focusX / scale.coerceAtLeast(0.01f)
        val focusRefY = if (screenIndex == 1) {
            upperHeight + focusY / scale.coerceAtLeast(0.01f)
        } else {
            focusY
        }
        val contentX = (panX + focusRefX) / oldZoom
        val contentY = (panY + focusRefY) / oldZoom
        zoom = newZoom
        panX = contentX * newZoom - focusRefX
        panY = contentY * newZoom - focusRefY
        clampTransform()
        invalidateViews()
    }

    private fun turnPage(next: Boolean) {
        if (!isActive) return
        resetTransform()
        invalidateViews()
        onTurnPage?.invoke(next)
    }

    /**
     * 横屏滚到当前页底部时，把下一页/下一章首屏拼到长图流末尾；
     * 同时推进原来的阅读页，保证目录、进度和章节加载仍由阅读器维护。
     */
    private fun maybeAppendNextPage() {
        if (!isActive || isPortraitMode() || currentPageLoading ||
            streamAppendedNext || nextUrls.isEmpty() || nextBitmaps.isEmpty()
        ) {
            return
        }
        if (streamBitmaps.isEmpty() || panY < maxPanY() - 0.5f) return
        streamUrls = streamUrls + nextUrls
        streamBitmaps = streamBitmaps + nextBitmaps
        streamAppendedNext = true
        clampTransform()
        trimStreamCache()
        invalidateViews()
        onTurnPage?.invoke(true)
    }

    /**
     * 连续滚动流会跨页/跨章节累积图片；只保留视口附近的一段，
     * 防止读完半本漫画后内存耗尽导致后续页面黑屏。
     */
    private fun trimStreamCache() {
        if (isPortraitMode() || streamUrls.size != streamBitmaps.size) return
        val minKeep = maxOf(6, currentUrls.size + nextUrls.size + 2)
        if (streamBitmaps.size <= minKeep) return
        val width = layoutWidth()
        var removeCount = 0
        var removeHeight = 0f
        while (streamBitmaps.size - removeCount > minKeep) {
            val bitmap = streamBitmaps[removeCount]
            val pageHeight = (bitmap.height.toDouble() * width /
                bitmap.width.coerceAtLeast(1).toDouble() * zoom).toFloat()
            // 只有被移除的内容已经完全滚出视口上方时才丢弃。
            if (panY < removeHeight + pageHeight) break
            removeHeight += pageHeight
            removeCount++
        }
        if (removeCount <= 0) return
        streamUrls = streamUrls.drop(removeCount)
        streamBitmaps = streamBitmaps.drop(removeCount)
        panY = (panY - removeHeight).coerceAtLeast(0f)
        clampTransform()
    }

    fun draw(canvas: Canvas, view: DualMangaView) {
        canvas.drawColor(Color.BLACK)
        if (isPortraitMode()) {
            drawPortrait(canvas, view)
        } else {
            drawLandscape(canvas, view)
        }
    }

    private fun drawLandscape(canvas: Canvas, view: DualMangaView) {
        if (view.width <= 0 || view.height <= 0) return
        val width = layoutWidth()
        val screenScale = if (view.screenIndex == 1) lowerScale() else 1f
        val screenTop = if (view.screenIndex == 1) upperHeight.toFloat() else 0f
        val bitmaps = streamBitmaps.ifEmpty { currentBitmaps }
        if (bitmaps.isEmpty()) {
            if (currentUrls.isNotEmpty()) {
                drawLoading(canvas, view)
            }
            return
        }
        val rect = RectF()
        var baseTop = 0f
        canvas.save()
        canvas.clipRect(0f, 0f, view.width.toFloat(), view.height.toFloat())
        bitmaps.forEach { bitmap ->
            val baseHeight = bitmap.height.toDouble() * width /
                bitmap.width.coerceAtLeast(1).toDouble()
            val drawTop = (baseTop * zoom - panY - screenTop) * screenScale
            val drawHeight = (baseHeight * zoom * screenScale).toFloat()
            if (drawTop + drawHeight > 0f && drawTop < view.height.toFloat()) {
                rect.set(
                    -panX * screenScale,
                    drawTop,
                    (-panX + width * zoom) * screenScale,
                    drawTop + drawHeight
                )
                canvas.drawBitmap(bitmap, null, rect, null)
            }
            baseTop += baseHeight.toFloat()
        }
        canvas.restore()
    }

    private fun drawPortrait(canvas: Canvas, view: DualMangaView) {
        if (view.width <= 0 || view.height <= 0) return
        // 正常竖屏（设备向右旋转）下屏在左，左侧应放当前页；
        // 反向竖屏（设备向左旋转）上屏在左，左侧仍放当前页。
        val showsCurrent = if (portraitReverse) {
            view.screenIndex == 0
        } else {
            view.screenIndex == 1
        }
        val bitmap = if (showsCurrent) {
            currentBitmaps.firstOrNull()
        } else {
            nextBitmaps.firstOrNull()
        }
        if (bitmap == null) {
            val waiting = if (showsCurrent) {
                currentUrls.isNotEmpty()
            } else {
                nextUrls.isNotEmpty()
            }
            if (waiting) drawLoading(canvas, view)
            return
        }
        // 长图按宽度 100% 铺满；高度超出屏幕时由本屏独立纵向滚动查看。
        val baseScale = view.width / bitmap.width.toFloat()
        val scale = baseScale * zoom
        val drawWidth = bitmap.width.toFloat() * scale
        val drawHeight = bitmap.height.toFloat() * scale
        val left = (view.width.toFloat() - drawWidth) / 2f
        val top = if (drawHeight <= view.height) {
            (view.height.toFloat() - drawHeight) / 2f
        } else {
            -portraitPanY[view.screenIndex.coerceIn(0, 1)]
        }
        canvas.drawBitmap(
            bitmap,
            null,
            RectF(left, top, left + drawWidth, top + drawHeight),
            null
        )
    }

    private fun portraitMaxPanY(screenIndex: Int): Float {
        val bitmap = portraitBitmap(screenIndex) ?: return 0f
        val width = if (screenIndex == 0) upperWidth else lowerWidth
        val height = if (screenIndex == 0) upperHeight else lowerHeight
        if (width <= 0 || height <= 0) return 0f
        val drawHeight = bitmap.height.toFloat() * width / bitmap.width * zoom
        return max(0f, drawHeight - height)
    }

    private fun portraitBitmap(screenIndex: Int): Bitmap? {
        val showsCurrent = if (portraitReverse) {
            screenIndex == 0
        } else {
            screenIndex == 1
        }
        return if (showsCurrent) {
            currentBitmaps.firstOrNull()
        } else {
            nextBitmaps.firstOrNull()
        }
    }

    private fun drawLoading(canvas: Canvas, view: DualMangaView) {
        loadingPaint.textSize = 14f * context.resources.displayMetrics.scaledDensity
        val text = context.getString(R.string.dual_loading)
        val y = view.height / 2f - (loadingPaint.descent() + loadingPaint.ascent()) / 2f
        canvas.drawText(text, view.width / 2f, y, loadingPaint)
    }
}

/**
 * 双屏漫画的单个屏幕视图。上下两个实例共享同一个 [DualMangaController]。
 */
class DualMangaView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var screenIndex: Int = 0
    var controller: DualMangaController? = null
        set(value) {
            if (field === value) return
            field?.unregisterView(this)
            field = value
            value?.registerView(this)
            invalidate()
        }

    private var scaling = false
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private var tapDownX = 0f
    private var tapDownY = 0f
    private var tapMoved = false
    private var tapMultiTouch = false
    private val scaleDetector = ScaleGestureDetector(
        context,
        object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
                scaling = true
                return true
            }

            override fun onScale(detector: ScaleGestureDetector): Boolean {
                controller?.scaleBy(
                    detector.scaleFactor,
                    detector.focusX,
                    detector.focusY,
                    screenIndex
                )
                return true
            }

            override fun onScaleEnd(detector: ScaleGestureDetector) {
                scaling = false
            }
        }
    )

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent,
                distanceX: Float,
                distanceY: Float
            ): Boolean {
                if (scaling || scaleDetector.isInProgress) return false
                controller?.onDrag(distanceX, distanceY, screenIndex)
                return true
            }

            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (scaling || scaleDetector.isInProgress) return false
                controller?.onFling(velocityX, velocityY)
                return true
            }
        }
    )

    init {
        isFocusable = false
        isClickable = true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        controller?.registerView(this)
    }

    override fun onDetachedFromWindow() {
        controller?.unregisterView(this)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        controller?.onViewSizeChanged(screenIndex, w, h)
    }

    override fun onDraw(canvas: Canvas) {
        controller?.draw(canvas, this)
    }

    override fun performClick(): Boolean {
        super.performClick()
        controller?.toggleControls()
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                tapDownX = event.x
                tapDownY = event.y
                tapMoved = false
                tapMultiTouch = false
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                tapMultiTouch = true
                tapMoved = true
            }

            MotionEvent.ACTION_MOVE -> {
                if (abs(event.x - tapDownX) > touchSlop ||
                    abs(event.y - tapDownY) > touchSlop
                ) {
                    tapMoved = true
                }
            }

            MotionEvent.ACTION_UP -> {
                if (!tapMoved && !tapMultiTouch && !scaling &&
                    !scaleDetector.isInProgress
                ) {
                    performClick()
                }
            }

            MotionEvent.ACTION_CANCEL -> tapMoved = true
        }
        scaleDetector.onTouchEvent(event)
        gestureDetector.onTouchEvent(event)
        return true
    }
}
