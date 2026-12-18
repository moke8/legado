package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * 黑胶唱片：唱片纹路 + 中心标签（歌名/歌手/详情）。
 * 标签文字用 Canvas 直接绘制，避免再为黑胶页面增加多个 TextView。
 */
class VinylRecordView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var labelTitle = ""
    private var labelArtist = ""
    private var labelDetail = ""

    private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 240, 216)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val artistPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 232, 202)
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val detailPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(226, 197, 156)
        textAlign = Paint.Align.CENTER
    }

    fun setLabel(title: String, artist: String, detail: String) {
        if (labelTitle == title && labelArtist == artist && labelDetail == detail) return
        labelTitle = title
        labelArtist = artist
        labelDetail = detail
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
        val inner = r * 0.52f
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

        // 中心标签
        val labelR = r * 0.45f
        discPaint.color = Color.rgb(20, 15, 13)
        canvas.drawCircle(cx, cy, labelR, discPaint)
        linePaint.color = Color.rgb(213, 172, 112)
        linePaint.strokeWidth = r * 0.022f
        canvas.drawCircle(cx, cy, labelR, linePaint)
        linePaint.color = Color.argb(160, 105, 81, 58)
        linePaint.strokeWidth = r * 0.008f
        canvas.drawCircle(cx, cy, labelR * 0.88f, linePaint)

        // 标签文字
        val maxTextWidth = labelR * 1.55f
        titlePaint.textSize = r * 0.155f
        artistPaint.textSize = r * 0.085f
        detailPaint.textSize = r * 0.052f
        val title = TextUtils.ellipsize(labelTitle, titlePaint, maxTextWidth, TextUtils.TruncateAt.END).toString()
        val artist = TextUtils.ellipsize(labelArtist, artistPaint, maxTextWidth, TextUtils.TruncateAt.END).toString()
        val detail = TextUtils.ellipsize(labelDetail, detailPaint, maxTextWidth, TextUtils.TruncateAt.END).toString()
        canvas.drawText(title, cx, cy - r * 0.105f, titlePaint)
        canvas.drawText(artist, cx, cy + r * 0.045f, artistPaint)
        canvas.drawText(detail, cx, cy + r * 0.155f, detailPaint)

        // 唱片中心孔
        discPaint.color = Color.rgb(235, 205, 160)
        canvas.drawCircle(cx, cy + r * 0.27f, r * 0.042f, discPaint)
        discPaint.color = Color.rgb(20, 15, 13)
        canvas.drawCircle(cx, cy + r * 0.27f, r * 0.024f, discPaint)
    }
}
