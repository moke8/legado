package io.legado.app.utils

import android.content.Context
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import io.legado.app.ui.dual.DualKeyBindings

/**
 * 全局输入框的输入法行为：禁止系统全屏提取输入、点击唤起输入法、
 * 判断输入法可见状态以及处理输入框外部点击失焦。
 */
object ImeInputHelper {

    private val NO_EXTRACT_FLAGS =
        EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
    @Volatile
    private var requestedVisible = false

    fun withNoExtractUi(imeOptions: Int): Int = imeOptions or NO_EXTRACT_FLAGS

    fun applyNoExtractUi(editorInfo: EditorInfo) {
        editorInfo.imeOptions = withNoExtractUi(editorInfo.imeOptions)
    }

    fun showSoftInput(view: View) {
        if (!view.isEnabled || !view.isFocusable) return
        view.requestFocus()
        val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE)
            as? InputMethodManager ?: return
        requestedVisible = true
        imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
        view.post {
            if (view.isAttachedToWindow && view.hasFocus()) {
                imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT)
            }
        }
    }

    fun hideSoftInput(view: View?) {
        requestedVisible = false
        if (view == null) return
        val imm = view.context.getSystemService(Context.INPUT_METHOD_SERVICE)
            as? InputMethodManager ?: return
        imm.hideSoftInputFromWindow(view.windowToken, 0)
    }

    fun isImeVisible(view: View?): Boolean {
        if (view == null) return false
        val insets = ViewCompat.getRootWindowInsets(view)
        if (insets != null &&
            (insets.isVisible(WindowInsetsCompat.Type.ime()) ||
                insets.getInsets(WindowInsetsCompat.Type.ime()).bottom > 0)
        ) {
            return true
        }
        return requestedVisible && view.findFocus() is EditText
    }

    fun clearFocusIfTouchOutside(focused: View?, event: MotionEvent?) {
        if (focused !is EditText || event == null) return
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return
        if (!focused.isShown) {
            focused.clearFocus()
            hideSoftInput(focused)
            return
        }
        val rect = Rect()
        if (!focused.getGlobalVisibleRect(rect)) {
            focused.clearFocus()
            hideSoftInput(focused)
            return
        }
        if (!rect.contains(event.rawX.toInt(), event.rawY.toInt())) {
            focused.clearFocus()
            hideSoftInput(focused)
        }
    }

    fun isBackKey(context: Context, keyCode: Int): Boolean =
        DualKeyBindings.matches(context, DualKeyBindings.BACK, keyCode)
}
