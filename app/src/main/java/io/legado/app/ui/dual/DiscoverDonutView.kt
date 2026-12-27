package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

/**
 * 发现总览的内容类型环形图。
 * 只负责绘制比例圆环；中心总数和图例由布局提供。
 */
class DiscoverDonutView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    data class Slice(val percent: Float, val color: Int)

    private val slices = mutableListOf<Slice>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.BUTT
    }
    private val oval = RectF()
    private val density = resources.displayMetrics.density
    private val strokeWidth = 11f * density

    fun setSlices(items: List<Slice>) {
        slices.clear()
        slices.addAll(items)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return
        val radius = (minOf(width, height) - strokeWidth) / 2f - density
        if (radius <= 0f) return
        val cx = width / 2f
        val cy = height / 2f
        oval.set(cx - radius, cy - radius, cx + radius, cy + radius)
        paint.strokeWidth = strokeWidth
        paint.color = 0x1FFFFFFF
        canvas.drawArc(oval, -90f, 360f, false, paint)
        var start = -90f
        slices.forEach { slice ->
            val sweep = slice.percent.coerceIn(0f, 100f) / 100f * 360f
            if (sweep > 0.2f) {
                paint.color = slice.color
                canvas.drawArc(oval, start, sweep, false, paint)
                start += sweep
            }
        }
    }
}
