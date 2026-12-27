package io.legado.app.lib.theme.view

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.appcompat.widget.AppCompatEditText
import io.legado.app.lib.theme.accentColor
import io.legado.app.utils.applyTint
import io.legado.app.utils.ImeInputHelper

class ThemeEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatEditText(context, attrs) {

    private val hasExplicitBackground = attrs?.getAttributeValue(
        "http://schemas.android.com/apk/res/android",
        "background"
    ) != null

    init {
        if (!isInEditMode) {
            if (!hasExplicitBackground) {
                applyTint(context.accentColor)
            }
            imeOptions = ImeInputHelper.withNoExtractUi(imeOptions)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            isLocalePreferredLineHeightForMinimumUsed = false
        }
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val connection = super.onCreateInputConnection(outAttrs)
        ImeInputHelper.applyNoExtractUi(outAttrs)
        return connection
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val handled = super.onTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            ImeInputHelper.showSoftInput(this)
        }
        return handled
    }
}
