package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * 置顶书源/订阅源卡片背景。
 *
 * 金色书签条贴着最左侧，但绘制在圆角卡片的裁剪路径内，
 * 不会再从圆角边框外面伸出来。
 */
class DualPinnedCardDrawable(
    context: Context,
    private val selected: Boolean
) : Drawable() {

    private val density = context.resources.displayMetrics.density
    private val radius = 16f * density
    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val boundsF = RectF()
    private val clipPath = Path()
    private val stripeF = RectF()
    private val borderF = RectF()

    override fun draw(canvas: Canvas) {
        val b = bounds
        if (b.isEmpty) return
        boundsF.set(b)
        clipPath.reset()
        clipPath.addRoundRect(boundsF, radius, radius, Path.Direction.CW)

        val fillColors = if (selected) {
            intArrayOf(
                Color.parseColor("#FFF4D9"),
                Color.parseColor("#FFFDF6"),
                Color.WHITE
            )
        } else {
            intArrayOf(
                Color.parseColor("#FFF7E4"),
                Color.parseColor("#FFFCF4"),
                Color.WHITE
            )
        }
        basePaint.shader = LinearGradient(
            b.left.toFloat(), 0f, b.right.toFloat(), 0f,
            fillColors, floatArrayOf(0f, 0.42f, 1f), Shader.TileMode.CLAMP
        )

        val stripeColors = if (selected) {
            intArrayOf(Color.parseColor("#F7BD4D"), Color.parseColor("#DF9421"))
        } else {
            intArrayOf(Color.parseColor("#F9C968"), Color.parseColor("#E7A331"))
        }
        val stripeTop = b.top + 6f * density
        val stripeBottom = b.bottom - 6f * density
        stripePaint.shader = LinearGradient(
            0f, stripeTop, 0f, stripeBottom,
            stripeColors, null, Shader.TileMode.CLAMP
        )
        stripeF.set(
            b.left.toFloat(),
            stripeTop,
            b.left + 4f * density,
            stripeBottom
        )

        val save = canvas.save()
        canvas.clipPath(clipPath)
        canvas.drawRect(boundsF, basePaint)
        // 贴着最左侧绘制；圆角外侧由卡片裁剪路径裁掉，不会悬空也不会越界。
        canvas.drawRoundRect(stripeF, 4f * density, 4f * density, stripePaint)
        canvas.restoreToCount(save)

        val strokeWidth = (if (selected) 2f else 1f) * density
        borderF.set(
            b.left + strokeWidth / 2f,
            b.top + strokeWidth / 2f,
            b.right - strokeWidth / 2f,
            b.bottom - strokeWidth / 2f
        )
        borderPaint.strokeWidth = strokeWidth
        borderPaint.color = if (selected) {
            DualTheme.ACCENT
        } else {
            Color.parseColor("#EED8A5")
        }
        canvas.drawRoundRect(borderF, radius - strokeWidth / 2f, radius - strokeWidth / 2f, borderPaint)
    }

    override fun getOutline(outline: Outline) {
        outline.setRoundRect(bounds, radius)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
