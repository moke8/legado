package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Canvas
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.LeadingMarginSpan
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.ui.book.read.page.provider.ChapterProvider
import kotlin.math.abs

/**
 * 竖屏双屏阅读时下屏的下一页预览。
 *
 * 不复用一个 ReadView：ReadView 会把屏尺寸写进全局的 ChapterProvider，
 * 从而破坏上屏主阅读区的分页。这里只借用同一套字体/颜色/边距配置，
 * 按本屏尺寸重新排版剩余正文。
 */
class DualPortraitPreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var previewText: String = ""
    private var layout: StaticLayout? = null
    private var paint: TextPaint? = null
    private var paddingLeftPx = 0
    private var paddingTopPx = 0
    private var paddingRightPx = 0
    private var paddingBottomPx = 0
    private var textScale = 1f
    private var alignBottom = false
    var onTurnPage: ((Boolean) -> Unit)? = null

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true

            override fun onFling(
                e1: MotionEvent?,
                e2: MotionEvent,
                velocityX: Float,
                velocityY: Float
            ): Boolean {
                if (abs(velocityX) > abs(velocityY) && abs(velocityX) > 300f) {
                    onTurnPage?.invoke(velocityX < 0)
                    return true
                }
                return false
            }

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (width <= 0) return false
                when {
                    e.x < width / 3f -> onTurnPage?.invoke(false)
                    e.x > width * 2f / 3f -> onTurnPage?.invoke(true)
                    else -> return true
                }
                return true
            }
        }
    )

    init {
        isClickable = true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        gestureDetector.onTouchEvent(event)
        return true
    }

    /**
     * 下屏和上屏的实际 PPI 可能不同。字体大小按 PPI 比例修正后，
     * 两块屏幕上的字看起来才是同一物理大小。
     */
    fun setTextScale(scale: Float) {
        val newScale = scale.coerceIn(0.5f, 2.5f)
        if (textScale == newScale) return
        textScale = newScale
        rebuild()
    }

    fun setPreviewText(text: String, alignBottom: Boolean = false) {
        if (previewText == text && this.alignBottom == alignBottom) return
        previewText = text
        this.alignBottom = alignBottom
        rebuild()
    }

    fun refreshStyle() {
        val config = ReadBookConfig.durConfig
        val density = resources.displayMetrics.density
        paddingLeftPx = (ReadBookConfig.paddingLeft * density).toInt()
        paddingTopPx = (ReadBookConfig.paddingTop * density).toInt()
        paddingRightPx = (ReadBookConfig.paddingRight * density).toInt()
        paddingBottomPx = (ReadBookConfig.paddingBottom * density).toInt()
        val bg = config.curBgDrawable(width, height)
        bg.alpha = (ReadBookConfig.bgAlpha.coerceIn(0, 100) * 255 / 100)
        background = bg
        rebuild()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        refreshStyle()
    }

    private fun rebuild() {
        val availableWidth = width - paddingLeftPx - paddingRightPx
        if (availableWidth <= 0 || previewText.isEmpty()) {
            layout = null
            invalidate()
            return
        }
        val sourcePaint = ChapterProvider.contentPaint
        val textPaint = TextPaint(sourcePaint).apply {
            color = ReadBookConfig.durConfig.curTextColor()
            textSize = sourcePaint.textSize * textScale
        }
        val spanned = buildIndentedText(previewText, textPaint)
        val extraLineSpacing = ChapterProvider.contentPaintTextHeight * textScale *
            ChapterProvider.lineSpacingExtra
        layout = StaticLayout.Builder.obtain(
            spanned, 0, spanned.length, textPaint, availableWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setLineSpacing(extraLineSpacing, 1f)
            .build()
        paint = textPaint
        invalidate()
    }

    private fun buildIndentedText(text: String, textPaint: TextPaint): Spanned {
        val builder = SpannableStringBuilder(text)
        val indent = ReadBookConfig.paragraphIndent
        if (indent.isNotEmpty()) {
            val indentWidth = kotlin.math.ceil(
                StaticLayout.getDesiredWidth(indent, textPaint)
            ).toInt()
            if (indentWidth > 0) {
                var start = 0
                while (start < builder.length) {
                    builder.setSpan(
                        LeadingMarginSpan.Standard(0, indentWidth),
                        start,
                        start + 1,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                    val newline = text.indexOf('\n', start)
                    if (newline < 0) break
                    start = newline + 1
                }
            }
        }
        return builder
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val textLayout = layout ?: return
        paint?.let { textPaint ->
            textPaint.color = ReadBookConfig.durConfig.curTextColor()
        }
        canvas.save()
        canvas.clipRect(
            paddingLeftPx,
            paddingTopPx,
            width - paddingRightPx,
            height - paddingBottomPx
        )
        val availableHeight = (height - paddingTopPx - paddingBottomPx).coerceAtLeast(0)
        val offsetY = if (alignBottom && textLayout.height > availableHeight) {
            (availableHeight - textLayout.height).toFloat()
        } else {
            0f
        }
        canvas.translate(paddingLeftPx.toFloat(), paddingTopPx + offsetY)
        textLayout.draw(canvas)
        canvas.restore()
    }
}
