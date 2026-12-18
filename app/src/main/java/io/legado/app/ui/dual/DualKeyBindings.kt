package io.legado.app.ui.dual

import android.content.Context
import android.view.KeyEvent
import io.legado.app.R
import io.legado.app.utils.getPrefInt
import io.legado.app.utils.putPrefInt

/**
 * 双屏主页/下屏的按键绑定。
 * 默认值：A 确认、B 返回、X 更多、Y 多选、LB/RB 切换标签、Start 管理菜单。
 */
object DualKeyBindings {

    const val CONFIRM = "confirm"
    const val BACK = "back"
    const val DETAIL = "detail"
    const val MULTI = "multi"
    const val TAB_PREV = "tab_prev"
    const val TAB_NEXT = "tab_next"
    const val MANAGE = "manage"

    data class ActionDef(
        val id: String,
        val titleRes: Int,
        val defaultKey: Int,
        val aliases: Set<Int> = emptySet()
    )

    val actions: List<ActionDef> = listOf(
        ActionDef(CONFIRM, R.string.dual_key_confirm, KeyEvent.KEYCODE_BUTTON_A),
        ActionDef(BACK, R.string.dual_key_back, KeyEvent.KEYCODE_BUTTON_B),
        ActionDef(DETAIL, R.string.dual_key_detail, KeyEvent.KEYCODE_BUTTON_X),
        ActionDef(MULTI, R.string.dual_key_multi, KeyEvent.KEYCODE_BUTTON_Y),
        ActionDef(
            TAB_PREV,
            R.string.dual_key_tab_prev,
            KeyEvent.KEYCODE_BUTTON_L1,
            setOf(KeyEvent.KEYCODE_BUTTON_L2)
        ),
        ActionDef(
            TAB_NEXT,
            R.string.dual_key_tab_next,
            KeyEvent.KEYCODE_BUTTON_R1,
            setOf(KeyEvent.KEYCODE_BUTTON_R2)
        ),
        ActionDef(MANAGE, R.string.dual_key_manage, KeyEvent.KEYCODE_BUTTON_START)
    )

    fun getKey(context: Context, action: String): Int {
        val def = actions.firstOrNull { it.id == action } ?: return KeyEvent.KEYCODE_UNKNOWN
        return context.getPrefInt("dual_key_$action", def.defaultKey)
    }

    fun setKey(context: Context, action: String, keyCode: Int) {
        context.putPrefInt("dual_key_$action", keyCode)
    }

    fun matches(context: Context, action: String, keyCode: Int): Boolean {
        val def = actions.firstOrNull { it.id == action } ?: return false
        val bound = getKey(context, action)
        if (keyCode == bound) return true
        if (bound == def.defaultKey && keyCode in def.aliases) return true
        return when (action) {
            CONFIRM -> keyCode == KeyEvent.KEYCODE_ENTER ||
                keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER

            BACK -> keyCode == KeyEvent.KEYCODE_BACK
            MANAGE -> keyCode == KeyEvent.KEYCODE_MENU
            else -> false
        }
    }

    fun label(keyCode: Int): String {
        return when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> "A"
            KeyEvent.KEYCODE_BUTTON_B -> "B"
            KeyEvent.KEYCODE_BUTTON_X -> "X"
            KeyEvent.KEYCODE_BUTTON_Y -> "Y"
            KeyEvent.KEYCODE_BUTTON_L1 -> "LB"
            KeyEvent.KEYCODE_BUTTON_R1 -> "RB"
            KeyEvent.KEYCODE_BUTTON_L2 -> "LT"
            KeyEvent.KEYCODE_BUTTON_R2 -> "RT"
            KeyEvent.KEYCODE_BUTTON_START -> "Start"
            KeyEvent.KEYCODE_BUTTON_SELECT -> "Select"
            KeyEvent.KEYCODE_DPAD_UP -> "↑"
            KeyEvent.KEYCODE_DPAD_DOWN -> "↓"
            KeyEvent.KEYCODE_DPAD_LEFT -> "←"
            KeyEvent.KEYCODE_DPAD_RIGHT -> "→"
            KeyEvent.KEYCODE_DPAD_CENTER -> "OK"
            KeyEvent.KEYCODE_ENTER -> "Enter"
            KeyEvent.KEYCODE_MENU -> "Menu"
            KeyEvent.KEYCODE_BACK -> "Back"
            KeyEvent.KEYCODE_VOLUME_UP -> "Vol+"
            KeyEvent.KEYCODE_VOLUME_DOWN -> "Vol-"
            else -> KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_")
        }
    }
}
