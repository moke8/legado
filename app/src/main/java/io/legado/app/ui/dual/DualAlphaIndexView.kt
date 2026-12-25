package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.icu.text.Transliterator
import android.os.Build
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import java.text.Normalizer
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min

/**
 * 发现页、订阅页共用的紧凑字母索引。
 * 只绘制 A-Z + #，不加边框和底色；当前字母使用主色。
 */
class DualAlphaIndexView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    companion object {
        val LETTERS: List<String> = ('A'..'Z').map { it.toString() } + "#"
    }

    var onLetterSelected: ((String) -> Unit)? = null

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
        textSize = 9f * resources.displayMetrics.scaledDensity
    }
    private var activeLetter: String? = null
    private var pressedLetter: String? = null

    init {
        isClickable = true
        isFocusable = false
        setBackgroundColor(android.graphics.Color.TRANSPARENT)
    }

    fun setActiveLetter(letter: String?) {
        val value = letter?.takeIf { it in LETTERS }
        if (activeLetter == value) return
        activeLetter = value
        invalidate()
    }

    fun activeLetter(): String? = activeLetter

    private fun itemWidth(): Float {
        val maxWidth = 18f * density
        return if (width > 0) min(maxWidth, width / LETTERS.size.toFloat()) else maxWidth
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val widthPerLetter = itemWidth()
        val startX = (width - widthPerLetter * LETTERS.size) / 2f
        val metrics = paint.fontMetrics
        val baseline = height / 2f - (metrics.ascent + metrics.descent) / 2f
        val inactiveColor = 0xFF9AA0B2.toInt()
        LETTERS.forEachIndexed { index, letter ->
            paint.color = if (letter == activeLetter) DualTheme.ACCENT else inactiveColor
            canvas.drawText(
                letter,
                startX + widthPerLetter * (index + 0.5f),
                baseline,
                paint
            )
        }
    }

    private fun letterForX(x: Float): String {
        val widthPerLetter = itemWidth().coerceAtLeast(1f)
        val startX = (width - widthPerLetter * LETTERS.size) / 2f
        val index = ((x - startX) / widthPerLetter).toInt()
            .coerceIn(0, LETTERS.lastIndex)
        return LETTERS[index]
    }

    private fun selectFromX(x: Float, force: Boolean) {
        val letter = letterForX(x)
        if (force || letter != pressedLetter) {
            pressedLetter = letter
            onLetterSelected?.invoke(letter)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                isPressed = true
                pressedLetter = null
                selectFromX(event.x, force = true)
                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (isPressed) {
                    selectFromX(event.x, force = false)
                    invalidate()
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (isPressed) {
                    performClick()
                }
                isPressed = false
                pressedLetter = null
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                isPressed = false
                pressedLetter = null
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

/** 字母索引共用的首字母与定位逻辑。 */
object DualAlphaIndex {
    val LETTERS: List<String> = DualAlphaIndexView.LETTERS
    private val initialCache = ConcurrentHashMap<String, String>()

    fun initial(name: String): String {
        val text = name.trim()
        if (text.isEmpty()) return "#"
        initialCache[text]?.let { return it }
        val first = text[0]
        val result = when {
            first in 'A'..'Z' -> first.toString()
            first in 'a'..'z' -> first.uppercaseChar().toString()
            first in '0'..'9' -> "#"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                val latin = runCatching {
                    Transliterator.getInstance("Han-Latin").transliterate(text.take(4))
                }.getOrNull().orEmpty()
                val plain = Normalizer.normalize(latin, Normalizer.Form.NFD)
                    .replace(Regex("\\p{M}+"), "")
                plain.firstOrNull { it in 'A'..'Z' || it in 'a'..'z' }
                    ?.uppercaseChar()
                    ?.toString()
                    ?: "#"
            }
            else -> "#"
        }
        initialCache[text] = result
        return result
    }

    fun order(letter: String): Int {
        if (letter == "#") return 26
        val c = letter.firstOrNull() ?: return 26
        return (c.uppercaseChar() - 'A').coerceIn(0, 25)
    }

    fun resolve(letter: String, available: Set<String>): String? {
        if (available.isEmpty()) return null
        val start = LETTERS.indexOf(letter)
        if (start < 0) return null
        for (i in start until LETTERS.size) {
            val candidate = LETTERS[i]
            if (candidate in available) return candidate
        }
        for (i in start - 1 downTo 0) {
            val candidate = LETTERS[i]
            if (candidate in available) return candidate
        }
        return null
    }

    fun <T> sortForIndex(
        items: List<T>,
        isPinned: (T) -> Boolean,
        orderOf: (T) -> Int,
        nameOf: (T) -> String
    ): List<T> {
        if (items.size <= 20) return items
        val pinned = items.filter(isPinned).sortedBy(orderOf)
        val rest = items.filterNot(isPinned).sortedBy { order(initial(nameOf(it))) }
        return pinned + rest
    }
}
