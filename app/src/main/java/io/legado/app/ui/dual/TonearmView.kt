package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.sqrt

/**
 * 黑胶唱臂装饰：顶部转轴 + 斜向唱臂 + 唱头。
 * 只负责绘制，不参与点击和布局尺寸计算。
 */
class TonearmView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val px = w * 0.78f
        val py = h * 0.14f
        val ex = w * 0.42f
        val ey = h * 0.62f
        val pivotR = min(w * 0.085f, h * 0.085f)
        val armWidth = min(w * 0.055f, h * 0.055f)

        // 唱臂投影
        linePaint.strokeWidth = armWidth * 1.8f
        linePaint.color = 0x55000000
        canvas.drawLine(px + armWidth * 0.6f, py + armWidth * 0.6f,
            ex + armWidth * 0.6f, ey + armWidth * 0.6f, linePaint)

        // 深色描边 + 金属高光
        linePaint.strokeWidth = armWidth
        linePaint.color = Color.rgb(78, 64, 50)
        canvas.drawLine(px, py, ex, ey, linePaint)
        linePaint.strokeWidth = armWidth * 0.46f
        linePaint.color = Color.rgb(224, 207, 181)
        canvas.drawLine(px, py, ex, ey, linePaint)

        // 转轴
        paint.color = Color.rgb(30, 22, 17)
        canvas.drawCircle(px, py, pivotR, paint)
        linePaint.strokeWidth = armWidth * 0.45f
        linePaint.color = Color.rgb(198, 168, 124)
        canvas.drawCircle(px, py, pivotR, linePaint)
        paint.color = Color.rgb(201, 174, 136)
        canvas.drawCircle(px, py, pivotR * 0.46f, paint)

        // 唱头
        val angle = Math.toDegrees(atan2((ey - py).toDouble(), (ex - px).toDouble())).toFloat()
        val headLength = min(w * 0.34f, sqrt((ex - px) * (ex - px) + (ey - py) * (ey - py)) * 0.26f)
        val headWidth = headLength * 0.56f
        canvas.save()
        canvas.translate(ex, ey)
        canvas.rotate(angle)
        paint.color = Color.rgb(25, 19, 15)
        canvas.drawRoundRect(RectF(-headWidth * 0.15f, -headWidth * 0.36f, headLength, headWidth * 0.36f),
            headWidth * 0.20f, headWidth * 0.20f, paint)
        linePaint.strokeWidth = armWidth * 0.28f
        linePaint.color = Color.rgb(209, 180, 140)
        canvas.drawRoundRect(RectF(-headWidth * 0.15f, -headWidth * 0.36f, headLength, headWidth * 0.36f),
            headWidth * 0.20f, headWidth * 0.20f, linePaint)
        paint.color = Color.rgb(210, 183, 145)
        canvas.drawRoundRect(RectF(headLength * 0.42f, -headWidth * 0.22f, headLength * 0.80f, headWidth * 0.22f),
            headWidth * 0.10f, headWidth * 0.10f, paint)
        canvas.restore()
    }
}
