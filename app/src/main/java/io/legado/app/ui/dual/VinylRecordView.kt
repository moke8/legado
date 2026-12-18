package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * 黑胶唱片：纹路 + 中心专辑封面 + 中心孔。
 * 封面直接绘制在唱片中心标签内，不依赖额外 ImageView，方便保持正圆裁剪。
 */
class VinylRecordView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var cover: Bitmap? = null

    private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun setCover(bitmap: Bitmap?) {
        if (cover === bitmap) return
        cover = bitmap
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val cx = w / 2f
        val cy = h / 2f
        val r = min(w, h) / 2f

        // 唱片投影
        discPaint.color = 0x33000000
        canvas.drawCircle(cx, cy + r * 0.035f, r * 0.97f, discPaint)

        // 唱片本体
        discPaint.color = Color.rgb(13, 10, 9)
        canvas.drawCircle(cx, cy, r * 0.95f, discPaint)
        linePaint.color = Color.rgb(80, 55, 35)
        linePaint.strokeWidth = r * 0.022f
        canvas.drawCircle(cx, cy, r * 0.94f, linePaint)

        // 纹路
        groovePaint.color = Color.argb(45, 190, 160, 125)
        groovePaint.strokeWidth = r * 0.010f
        val outer = r * 0.91f
        val inner = r * 0.50f
        var radius = outer
        var index = 0
        while (radius > inner) {
            groovePaint.color = Color.argb(38 + (index % 4) * 10, 190, 160, 125)
            canvas.drawCircle(cx, cy, radius, groovePaint)
            radius -= r * 0.035f
            index++
        }

        // 唱片高光
        linePaint.color = Color.argb(78, 255, 220, 170)
        linePaint.strokeWidth = r * 0.018f
        val arcRect = RectF(cx - r * 0.85f, cy - r * 0.85f, cx + r * 0.85f, cy + r * 0.85f)
        canvas.drawArc(arcRect, 205f, 80f, false, linePaint)
        linePaint.color = Color.argb(38, 255, 220, 170)
        canvas.drawArc(arcRect, 20f, 48f, false, linePaint)

        // 中心封面标签
        val labelR = r * 0.45f
        val currentCover = cover
        if (currentCover != null && currentCover.width > 0 && currentCover.height > 0) {
            val src = centerCropRect(currentCover)
            val dst = RectF(cx - labelR, cy - labelR, cx + labelR, cy + labelR)
            val save = canvas.save()
            val clip = Path().apply {
                addCircle(cx, cy, labelR, Path.Direction.CW)
            }
            canvas.clipPath(clip)
            canvas.drawBitmap(currentCover, src, dst, bitmapPaint)
            canvas.restoreToCount(save)
        } else {
            discPaint.color = Color.rgb(20, 15, 13)
            canvas.drawCircle(cx, cy, labelR, discPaint)
        }
        linePaint.color = Color.rgb(213, 172, 112)
        linePaint.strokeWidth = r * 0.022f
        canvas.drawCircle(cx, cy, labelR, linePaint)
        linePaint.color = Color.argb(160, 105, 81, 58)
        linePaint.strokeWidth = r * 0.008f
        canvas.drawCircle(cx, cy, labelR * 0.88f, linePaint)

        // 唱片中心孔
        discPaint.color = Color.rgb(235, 205, 160)
        canvas.drawCircle(cx, cy, r * 0.040f, discPaint)
        discPaint.color = Color.rgb(20, 15, 13)
        canvas.drawCircle(cx, cy, r * 0.022f, discPaint)
    }

    private fun centerCropRect(bitmap: Bitmap): Rect {
        val w = bitmap.width
        val h = bitmap.height
        return if (w > h) {
            val left = (w - h) / 2
            Rect(left, 0, left + h, h)
        } else {
            val top = (h - w) / 2
            Rect(0, top, w, top + w)
        }
    }
}
