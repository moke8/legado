package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.LeadingMarginSpan
import android.text.style.ReplacementSpan
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.animation.LinearInterpolator
import android.widget.Scroller
import io.legado.app.help.book.BookHelp
import io.legado.app.help.config.ReadBookConfig
import io.legado.app.model.ReadBook
import io.legado.app.ui.book.read.page.entities.TextPage
import io.legado.app.ui.book.read.page.provider.ChapterProvider
import io.legado.app.utils.BitmapUtils
import kotlin.math.abs

const val DUAL_INLINE_IMAGE_CHAR = '\uFFFC'

/** 下屏预览里的一个内容块：一段正文，或一张图片。 */
data class DualPreviewBlock(
    val text: String = "",
    val imageSrc: String = "",
    val paragraphBreak: Boolean = false,
    val inlineImages: List<String> = emptyList()
) {
    val isImage: Boolean get() = imageSrc.isNotEmpty()
}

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

    private data class LaidOutBlock(
        val layout: StaticLayout? = null,
        val textPaint: TextPaint? = null,
        val bitmap: Bitmap? = null,
        val imageLeft: Int = 0,
        val imageWidth: Int = 0,
        val height: Int = 0,
        val gapAfter: Int = 0,
        val hasInlineImages: Boolean = false
    )

    private var previewBlocks: List<DualPreviewBlock> = emptyList()
    private var laidOutBlocks: List<LaidOutBlock> = emptyList()
    private var dualPage: TextPage? = null
    private var dualPageTextScale = 1f
    private var contentHeight = 0
    private val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var paddingLeftPx = 0
    private var paddingTopPx = 0
    private var paddingRightPx = 0
    private var paddingBottomPx = 0
    private var textScale = 1f
    private var alignBottom = false
    private var scrollMode = false
    private var scrollProgress = 0f
    /** 竖屏双屏单页图片超出屏幕时的页内偏移，和横屏同步滚动分开保存。 */
    private var localOffsetY: Float? = null
    private var anchorBlockCount = 0
    private var anchorHeight = 0
    private val scroller = Scroller(context, LinearInterpolator())
    private var lastFlingY = 0
    private val flingRunnable = object : Runnable {
        override fun run() {
            if (!scrollMode || !scroller.computeScrollOffset()) return
            val currentY = scroller.currY
            val dy = currentY - lastFlingY
            lastFlingY = currentY
            if (dy != 0) {
                onScrollProgress?.invoke((-dy).toFloat() / anchorHeight.coerceAtLeast(1))
            }
            if (!scroller.isFinished) postOnAnimation(this)
        }
    }
    var onTurnPage: ((Boolean) -> Unit)? = null
    var onToggleControls: (() -> Unit)? = null
    var onScrollProgress: ((Float) -> Unit)? = null

    private val gestureDetector = GestureDetector(
        context,
        object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean {
                scroller.forceFinished(true)
                removeCallbacks(flingRunnable)
                lastFlingY = 0
                return true
            }

            override fun onScroll(
                e1: MotionEvent?,
                e2: MotionEvent,
                distanceX: Float,
                distanceY: Float
            ): Boolean {
                if (scrollMode) {
                    if (distanceY != 0f) {
                        onScrollProgress?.invoke(distanceY / anchorHeight.coerceAtLeast(1))
                    }
                    return true
                }
                if (abs(distanceY) > abs(distanceX) && contentHeight > availableHeight()) {
                    val minOffset = (availableHeight() - contentHeight).toFloat().coerceAtMost(0f)
                    val baseOffset = if (alignBottom) minOffset else 0f
                    val current = localOffsetY ?: baseOffset
                    localOffsetY = (current - distanceY).coerceIn(minOffset, 0f)
                    invalidate()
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
                if (scrollMode) {
                    if (abs(velocityY) > abs(velocityX) && abs(velocityY) > 300f) {
                        scroller.forceFinished(true)
                        lastFlingY = 0
                        scroller.fling(
                            0, 0, 0, velocityY.toInt(),
                            0, 0, Int.MIN_VALUE, Int.MAX_VALUE
                        )
                        postOnAnimation(flingRunnable)
                        return true
                    }
                    return false
                }
                if (abs(velocityX) > abs(velocityY) && abs(velocityX) > 300f) {
                    onTurnPage?.invoke(velocityX < 0)
                    return true
                }
                return false
            }

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                // 单击显示/隐藏控制覆盖层；横屏下屏纵向滚动，竖屏下屏横向翻页。
                onToggleControls?.invoke()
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
        if (width > 0 && height > 0) refreshStyle() else rebuild()
    }

    fun setPreviewBlocks(
        blocks: List<DualPreviewBlock>,
        alignBottom: Boolean = false,
        anchorBlockCount: Int = 0
    ) {
        dualPage = null
        if (previewBlocks == blocks && this.alignBottom == alignBottom &&
            this.anchorBlockCount == anchorBlockCount
        ) {
            return
        }
        if (previewBlocks != blocks || this.alignBottom != alignBottom) {
            // 切换页面时先清掉上一页的滚动比例，避免新内容沿用旧偏移闪一下。
            scrollProgress = 0f
            localOffsetY = null
        }
        previewBlocks = blocks
        this.alignBottom = alignBottom
        this.anchorBlockCount = anchorBlockCount
        rebuild()
    }

    /**
     * 双页模式下直接显示双页排版生成的下屏完整页面，不再按预览重新断行。
     */
    fun setDualPage(page: TextPage?, scale: Float = textScale) {
        dualPage = page
        dualPageTextScale = scale.coerceIn(0.5f, 2.5f)
        localOffsetY = null
        if (page == null) {
            previewBlocks = emptyList()
            laidOutBlocks = emptyList()
            contentHeight = 0
            anchorHeight = 0
        } else {
            previewBlocks = emptyList()
            laidOutBlocks = emptyList()
            contentHeight = 0
            anchorHeight = 0
        }
        invalidate()
    }

    fun setScrollMode(enabled: Boolean) {
        if (scrollMode == enabled) return
        scrollMode = enabled
        if (!enabled) {
            scrollProgress = 0f
            localOffsetY = null
            scroller.forceFinished(true)
            removeCallbacks(flingRunnable)
        }
        invalidate()
    }

    fun setScrollProgress(progress: Float) {
        if (!scrollMode) return
        val value = progress.coerceIn(0f, 1f)
        if (scrollProgress == value) return
        scrollProgress = value
        invalidate()
    }

    private fun availableHeight(): Int {
        return (height - paddingTopPx - paddingBottomPx).coerceAtLeast(0)
    }

    fun refreshStyle() {
        val config = ReadBookConfig.durConfig
        // 上屏正文的边距是 dp 按上屏密度换算出的 px；下屏要和上屏保持同样的
        // 物理间距，就需要跟着文字一起按两屏 PPI 比例缩放。
        val density = resources.displayMetrics.density * textScale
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
        val availableHeight = height - paddingTopPx - paddingBottomPx
        if (availableWidth <= 0 || availableHeight <= 0 || previewBlocks.isEmpty()) {
            laidOutBlocks = emptyList()
            contentHeight = 0
            anchorHeight = 0
            invalidate()
            return
        }
        val sourcePaint = ChapterProvider.contentPaint
        val textPaint = TextPaint(sourcePaint).apply {
            color = ReadBookConfig.durConfig.curTextColor()
            textSize = sourcePaint.textSize * textScale
        }
        val lineSpacingMultiplier = ChapterProvider.lineSpacingExtra
        val lineSpacingLeading =
            textPaint.fontMetrics.leading.coerceAtLeast(0f) * lineSpacingMultiplier
        val paragraphGap = (
            ChapterProvider.contentPaintTextHeight * textScale *
                ReadBookConfig.paragraphSpacing / 10f
            ).toInt().coerceAtLeast(0)
        val laidOut = ArrayList<LaidOutBlock>(previewBlocks.size)
        var totalHeight = 0
        for (block in previewBlocks) {
            if (block.isImage) {
                val book = ReadBook.book ?: continue
                val file = BookHelp.getImage(book, block.imageSrc)
                val bitmap = if (file.exists()) {
                    runCatching {
                        BitmapUtils.decodeBitmap(
                            file.absolutePath,
                            availableWidth
                        )
                    }.getOrNull()
                } else {
                    null
                }
                if (bitmap == null) {
                    laidOut.add(
                        LaidOutBlock(
                            height = 0,
                            gapAfter = if (block.paragraphBreak) paragraphGap else 0
                        )
                    )
                    continue
                }
                val bitmapWidth = bitmap.width.coerceAtLeast(1)
                val bitmapHeight = bitmap.height.coerceAtLeast(1)
                var drawWidth = availableWidth
                var drawHeight = (bitmapHeight * drawWidth / bitmapWidth.toFloat())
                    .toInt()
                    .coerceAtLeast(1)
                laidOut.add(
                    LaidOutBlock(
                        bitmap = bitmap,
                        imageLeft = ((availableWidth - drawWidth) / 2).coerceAtLeast(0),
                        imageWidth = drawWidth,
                        height = drawHeight,
                        gapAfter = if (block.paragraphBreak) paragraphGap else 0
                    )
                )
                totalHeight += drawHeight + if (block.paragraphBreak) paragraphGap else 0
            } else {
                if (block.text.isEmpty()) continue
                val (spanned, hasInlineImages) = buildPreviewText(block, textPaint)
                val layout = StaticLayout.Builder.obtain(
                    spanned, 0, spanned.length, textPaint, availableWidth
                )
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setIncludePad(false)
                    // 上屏行距是 textHeight * lineSpacingExtra；StaticLayout 的基础行高
                    // 不含 leading，这里用缩放倍数并补上 leading 来匹配。
                    .setLineSpacing(lineSpacingLeading, lineSpacingMultiplier)
                    .build()
                val lineHeight = layout.height
                laidOut.add(
                    LaidOutBlock(
                        layout = layout,
                        textPaint = textPaint,
                        height = lineHeight,
                        gapAfter = if (block.paragraphBreak) paragraphGap else 0,
                        hasInlineImages = hasInlineImages
                    )
                )
                totalHeight += lineHeight + if (block.paragraphBreak) paragraphGap else 0
            }
        }
        laidOutBlocks = laidOut
        contentHeight = totalHeight
        anchorHeight = when {
            anchorBlockCount <= 0 -> totalHeight
            anchorBlockCount >= laidOut.size -> totalHeight
            else -> laidOut.take(anchorBlockCount).sumOf { it.height + it.gapAfter }
        }.coerceAtLeast(1)
        invalidate()
    }

    private fun buildPreviewText(
        block: DualPreviewBlock,
        textPaint: TextPaint
    ): Pair<Spanned, Boolean> {
        val hasInlineImages = block.inlineImages.isNotEmpty()
        val builder = SpannableStringBuilder()
        if (!hasInlineImages) {
            builder.append(block.text)
        } else {
            var start = 0
            var imageIndex = 0
            val imageWidth = kotlin.math.ceil(
                StaticLayout.getDesiredWidth(ChapterProvider.srcReplaceChar, textPaint)
            ).toInt().coerceAtLeast(1)
            while (imageIndex < block.inlineImages.size) {
                val index = block.text.indexOf(DUAL_INLINE_IMAGE_CHAR, start)
                if (index < 0) break
                builder.append(block.text, start, index)
                val imageStart = builder.length
                val src = block.inlineImages[imageIndex++]
                val bitmap = loadInlineBitmap(src, imageWidth)
                if (bitmap != null) {
                    builder.append(DUAL_INLINE_IMAGE_CHAR)
                    builder.setSpan(
                        DualInlineImageSpan(bitmap, imageWidth),
                        imageStart,
                        builder.length,
                        Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                } else {
                    builder.append(' ')
                }
                start = index + 1
            }
            builder.append(block.text, start, block.text.length)
        }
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
                    val newline = builder.indexOf("\n", start)
                    if (newline < 0) break
                    start = newline + 1
                }
            }
        }
        return builder to hasInlineImages
    }

    private fun loadInlineBitmap(src: String, width: Int): Bitmap? {
        val book = ReadBook.book ?: return null
        val file = BookHelp.getImage(book, src)
        if (!file.exists()) return null
        return runCatching {
            BitmapUtils.decodeBitmap(file.absolutePath, width)
        }.getOrNull()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val dual = dualPage
        if (dual != null) {
            drawDualPage(canvas, dual)
            return
        }
        if (laidOutBlocks.isEmpty()) return
        canvas.save()
        canvas.clipRect(
            paddingLeftPx,
            paddingTopPx,
            width - paddingRightPx,
            height - paddingBottomPx
        )
        val availableHeight = (height - paddingTopPx - paddingBottomPx).coerceAtLeast(0)
        val offsetY = if (scrollMode) {
            -scrollProgress * anchorHeight
        } else {
            val minOffset = (availableHeight - contentHeight).toFloat().coerceAtMost(0f)
            val imageOnly = previewBlocks.isNotEmpty() && previewBlocks.all { it.isImage }
            val baseOffset = when {
                imageOnly && contentHeight < availableHeight ->
                    (availableHeight - contentHeight) / 2f
                alignBottom -> minOffset
                else -> 0f
            }
            (localOffsetY ?: baseOffset).coerceIn(minOffset, 0f)
        }
        canvas.translate(paddingLeftPx.toFloat(), paddingTopPx + offsetY)
        val availableWidth = (width - paddingLeftPx - paddingRightPx).coerceAtLeast(0)
        var y = 0f
        for (block in laidOutBlocks) {
            val textLayout = block.layout
            val textPaint = block.textPaint
            if (textLayout != null && textPaint != null) {
                textPaint.color = ReadBookConfig.durConfig.curTextColor()
                canvas.save()
                canvas.translate(0f, y)
                if (block.hasInlineImages) {
                    textLayout.draw(canvas)
                } else {
                    val baseLetterSpacing = textPaint.letterSpacing
                    val text = textLayout.text
                    for (lineIndex in 0 until textLayout.lineCount) {
                        val start = textLayout.getLineStart(lineIndex)
                        val end = textLayout.getLineEnd(lineIndex)
                        val rawLine = text.subSequence(start, end).toString()
                        val lineText = rawLine.trimEnd('\n')
                        if (lineText.isEmpty()) continue
                        val lineLeft = textLayout.getLineLeft(lineIndex)
                        val baseline = textLayout.getLineBaseline(lineIndex).toFloat()
                        val isParagraphEnd = rawLine.endsWith('\n') ||
                            end >= text.length ||
                            (end < text.length && text[end] == '\n')
                        var letterSpacing = baseLetterSpacing
                        if (ReadBookConfig.textFullJustify && !isParagraphEnd &&
                            lineText.length > 1
                        ) {
                            val extraTotal =
                                (availableWidth - textLayout.getLineRight(lineIndex))
                                    .coerceAtLeast(0f)
                            if (extraTotal > 0f) {
                                val extraPerGap = extraTotal / (lineText.length - 1)
                                letterSpacing =
                                    baseLetterSpacing + extraPerGap / textPaint.textSize
                            }
                        }
                        textPaint.letterSpacing = letterSpacing
                        canvas.drawText(lineText, lineLeft, baseline, textPaint)
                        textPaint.letterSpacing = baseLetterSpacing
                    }
                    textPaint.letterSpacing = baseLetterSpacing
                }
                canvas.restore()
            } else if (block.bitmap != null) {
                val dst = RectF(
                    block.imageLeft.toFloat(),
                    y,
                    (block.imageLeft + block.imageWidth).toFloat(),
                    y + block.height
                )
                canvas.drawBitmap(block.bitmap, null, dst, imagePaint)
            }
            y += block.height + block.gapAfter
        }
        canvas.restore()
    }

    private fun drawDualPage(canvas: Canvas, page: TextPage) {
        if (page.lines.isEmpty()) return
        val scale = dualPageTextScale
        val contentPaint = TextPaint(ChapterProvider.contentPaint).apply {
            textSize *= scale
        }
        val titlePaint = TextPaint(ChapterProvider.titlePaint).apply {
            textSize *= scale
        }
        val textColor = ReadBookConfig.durConfig.curTextColor()
        for (line in page.lines) {
            if (line.isImage || line.text.isEmpty()) continue
            val sourcePencil = if (line.isTitle) titlePaint else contentPaint
            val paint = Paint(sourcePencil)
            paint.color = textColor
            val letterSpacing = paint.letterSpacing * paint.textSize
            if (line.extraLetterSpacing != 0f) {
                paint.letterSpacing += line.extraLetterSpacing
            }
            if (line.wordSpacing != 0f) {
                paint.wordSpacing = line.wordSpacing
            }
            val offsetX = if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM
            ) {
                letterSpacing * 0.5f
            } else {
                line.extraLetterSpacingOffsetX
            }
            canvas.drawText(
                line.text,
                line.indentSize,
                line.text.length,
                line.startX + offsetX,
                line.lineBase,
                paint
            )
        }
    }

    private class DualInlineImageSpan(
        private val bitmap: Bitmap,
        private val width: Int
    ) : ReplacementSpan() {
        override fun getSize(
            paint: Paint,
            text: CharSequence,
            start: Int,
            end: Int,
            fm: Paint.FontMetricsInt?
        ): Int = width

        override fun draw(
            canvas: Canvas,
            text: CharSequence,
            start: Int,
            end: Int,
            x: Float,
            top: Int,
            y: Int,
            bottom: Int,
            paint: Paint
        ) {
            val height = width * bitmap.height /
                bitmap.width.coerceAtLeast(1).toFloat()
            val fm = paint.fontMetrics
            val centerY = y + (fm.ascent + fm.descent) / 2f
            canvas.drawBitmap(
                bitmap,
                null,
                RectF(x, centerY - height / 2f, x + width, centerY + height / 2f),
                null
            )
        }
    }
}
