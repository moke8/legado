package io.legado.app.ui.dual

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display

/**
 * 双屏掌机（Retroid Pocket Duo）的显示辅助。
 *
 * RP Duo 上 Android 的默认屏（DEFAULT_DISPLAY，displayId=0）是上屏，
 * 下屏是 displayId=2（presentation 分类）。主 Activity 留在上屏，
 * 下屏用 [android.app.Presentation] 显示书架或阅读时的章节面板。
 *
 * 只对 RP Duo 系列启用，避免手机接 HDMI / DeX / 投屏时被强制进双屏首页。
 * 参考：duo-manga 的 DualScreen.kt、DuoLauncher 的 MainActivity。
 */
object DualScreenHelper {

    data class Displays(val top: Display, val bottom: Display)

    /**
     * RP Duo 的 Build.MODEL 是 "Retroid Pocket Duo"（Lite 是 "Retroid Pocket Duo Lite"），
     * 设备代号是 "sun"。两者任一匹配即可。
     */
    fun isSupportedDevice(): Boolean {
        val model = Build.MODEL?.trim().orEmpty()
        if (model.startsWith("Retroid Pocket Duo", ignoreCase = true)) return true
        return Build.DEVICE.equals("sun", ignoreCase = true) ||
            Build.BOARD.equals("sun", ignoreCase = true)
    }

    /**
     * 找到上屏和下屏。找不到第二块屏时返回 null，此时按普通单屏模式运行。
     */
    fun findDisplays(context: Context): Displays? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        if (!isSupportedDevice()) return null
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return null
        val valid = dm.displays.filter {
            it.isValid && (it.flags and Display.FLAG_PRIVATE) == 0
        }
        if (valid.size < 2) return null
        // RP Duo 默认屏是上屏（displayId=0）
        val top = valid.firstOrNull { it.displayId == Display.DEFAULT_DISPLAY }
            ?: valid.maxByOrNull { area(it) }
            ?: return null
        val presentation = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
        // RP Duo 下屏是 2；优先用它，避免接了外接屏时选错
        val bottom = presentation.firstOrNull {
            it.isValid && it.displayId == 2 && (it.flags and Display.FLAG_PRIVATE) == 0
        } ?: presentation.firstOrNull {
            it.isValid && it.displayId != top.displayId && (it.flags and Display.FLAG_PRIVATE) == 0
        } ?: valid.firstOrNull { it.displayId != top.displayId }
            ?: return null
        return Displays(top, bottom)
    }

    fun bottomDisplay(context: Context): Display? = findDisplays(context)?.bottom

    /**
     * 主程序所在的屏之外的那一块屏。阅读页可能在上屏，也可能在别处；
     * 用它来决定阅读时章节面板显示在哪块屏。
     */
    fun otherDisplay(activity: Activity): Display? {
        val displays = findDisplays(activity) ?: return null
        val mine = currentDisplay(activity) ?: return displays.bottom
        return if (mine.displayId == displays.bottom.displayId) displays.top else displays.bottom
    }

    @Suppress("DEPRECATION")
    private fun currentDisplay(activity: Activity): Display? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            activity.windowManager.defaultDisplay
        }
    }

    private fun area(display: Display): Long {
        val mode = display.mode
        return mode.physicalWidth.toLong() * mode.physicalHeight
    }

    /**
     * 在双屏设备上把新的主界面（上屏）启动到上屏。单屏设备什么都不做。
     */
    fun startDualHome(context: Context) {
        val displays = findDisplays(context) ?: return
        val intent = Intent(context, DualHomeActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val options = ActivityOptions.makeBasic().apply {
            setLaunchDisplayId(displays.top.displayId)
        }
        context.startActivity(intent, options.toBundle())
    }
}
