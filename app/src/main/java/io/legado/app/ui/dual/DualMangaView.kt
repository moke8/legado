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
    private var book: Book? = null
    private var currentUrls: List<String> = emptyList()
    private var nextUrls: List<String> = emptyList()
    private var currentBitmaps: List<Bitmap> = emptyList()
    private var nextBitmaps: List<Bitmap> = emptyList()
    private var upperWidth = 0
    private var upperHeight = 0
    private var lowerWidth = 0
    private var lowerHeight = 0
    private var zoom = 1f
    private var panX = 0f
    private var panY = 0f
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
        resetTransform()
        invalidateViews()
    }

    fun release() {
        clear()
        scope.cancel()
    }

    fun setPortraitMode(enabled: Boolean) {
        val next = if (enabled) Orientation.PORTRAIT else Orientation.LANDSCAPE
        if (orientation == next) return
        orientation = next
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
        val pageChanged = currentUrls != this.currentUrls
        this.currentUrls = currentUrls
        this.nextUrls = nextUrls
        if (pageChanged) {
            resetTransform()
            currentBitmaps = emptyList()
            nextBitmaps = emptyList()
            invalidateViews()
        }
        loadJob?.cancel()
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
            invalidateViews()
        }
    }

    private suspend fun loadBitmap(book: Book, src: String): Bitmap? {
        if (src.isBlank()) return null
        return try {
            ImageProvider.cacheImage(book, src, ReadBook.bookSource)
            ImageProvider.getImage(book, src, decodeWidth())
        } catch (e: Exception) {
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

    private fun layoutWidth(): Float {
        return maxOf(upperWidth, lowerWidth, 1).toFloat()
    }

    private fun combinedHeight(): Float {
        return (upperHeight + lowerHeight).coerceAtLeast(1).toFloat()
    }

    private fun baseContentHeight(): Float {
        if (currentBitmaps.isEmpty()) return 0f
        val width = layoutWidth()
        return currentBitmaps.sumOf { bitmap ->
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
            panX = 0f
            panY = 0f
            zoom = zoom.coerceIn(1f, 4f)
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
        return maxOf(upperHeight, lowerHeight, 1) * 0.6f
    }

    fun scrollBy(delta: Float) {
        if (!isActive || isPortraitMode()) return
        panY += delta
        clampTransform()
        invalidateViews()
    }

    fun onDrag(distanceX: Float, distanceY: Float) {
        if (!isActive) return
        if (isPortraitMode()) {
            if (zoom > 1f) {
                // 竖屏只支持缩放查看，不提供自由滚动
            }
            return
        }
        if (zoom > 1f) {
            panX += distanceX
            panY += distanceY
        } else {
            panY += distanceY
        }
        clampTransform()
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
            panX = 0f
            panY = 0f
            invalidateViews()
            return
        }
        val focusVirtualY = focusY + if (screenIndex == 1) upperHeight.toFloat() else 0f
        val contentX = (panX + focusX) / oldZoom
        val contentY = (panY + focusVirtualY) / oldZoom
        zoom = newZoom
        panX = contentX * newZoom - focusX
        panY = contentY * newZoom - focusVirtualY
        clampTransform()
        invalidateViews()
    }

    private fun turnPage(next: Boolean) {
        if (!isActive) return
        resetTransform()
        invalidateViews()
        onTurnPage?.invoke(next)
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
        if (currentBitmaps.isEmpty()) {
            if (currentUrls.isNotEmpty()) {
                drawLoading(canvas, view)
            }
            return
        }
        val width = layoutWidth()
        val screenTop = if (view.screenIndex == 1) upperHeight.toFloat() else 0f
        val rect = RectF()
        var baseTop = 0f
        canvas.save()
        canvas.clipRect(0f, 0f, view.width.toFloat(), view.height.toFloat())
        currentBitmaps.forEach { bitmap ->
            val baseHeight = bitmap.height.toDouble() * width /
                bitmap.width.coerceAtLeast(1).toDouble()
            val drawTop = baseTop * zoom - panY - screenTop
            val drawHeight = (baseHeight * zoom).toFloat()
            if (drawTop + drawHeight > 0f && drawTop < view.height.toFloat()) {
                rect.set(
                    -panX,
                    drawTop,
                    -panX + width * zoom,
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
        val bitmap = if (view.screenIndex == 0) {
            currentBitmaps.firstOrNull()
        } else {
            nextBitmaps.firstOrNull()
        }
        if (bitmap == null) {
            val waiting = if (view.screenIndex == 0) {
                currentUrls.isNotEmpty()
            } else {
                nextUrls.isNotEmpty()
            }
            if (waiting) drawLoading(canvas, view)
            return
        }
        val baseScale = min(
            view.width / bitmap.width.toFloat(),
            view.height / bitmap.height.toFloat()
        )
        val scale = baseScale * zoom
        val drawWidth = bitmap.width.toFloat() * scale
        val drawHeight = bitmap.height.toFloat() * scale
        val left = (view.width.toFloat() - drawWidth) / 2f
        val top = (view.height.toFloat() - drawHeight) / 2f
        canvas.drawBitmap(
            bitmap,
            null,
            RectF(left, top, left + drawWidth, top + drawHeight),
            null
        )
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
                controller?.onDrag(distanceX, distanceY)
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
