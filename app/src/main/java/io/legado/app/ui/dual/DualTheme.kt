package io.legado.app.ui.dual

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.appcompat.widget.SwitchCompat
import io.legado.app.lib.theme.view.ThemeRadioNoButton
import io.legado.app.ui.book.read.config.ChineseConverter
import io.legado.app.ui.book.read.config.TextFontWeightConverter
import io.legado.app.ui.widget.checkbox.SmoothCheckBox

/**
 * 双屏下屏始终使用浅色页面，不能跟随夜间主题的浅色 accent，
 * 否则选中文字、步进条、开关等在白色背景上不可见。
 */
object DualTheme {
    val ACCENT: Int = 0xFF5B5BDC.toInt()
    val ACCENT_SOFT: Int = 0x665B5BDC

    /**
     * 双屏界面暂未适配系统深色模式，先固定使用浅色资源；
     * 后续再做双屏主题适配时移除这里的覆盖。
     */
    fun lightContext(context: Context): Context {
        val configuration = Configuration(context.resources.configuration)
        configuration.uiMode =
            (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                Configuration.UI_MODE_NIGHT_NO
        return context.createConfigurationContext(configuration)
    }

    fun tintControls(view: View) {
        when (view) {
            is ThemeRadioNoButton -> view.setAccentColor(ACCENT)
            is TextFontWeightConverter -> view.setEnabledColor(ACCENT)
            is ChineseConverter -> view.setEnabledColor(ACCENT)
            is SeekBar -> tintSeekBar(view)
            is SwitchCompat -> tintSwitch(view)
            is SmoothCheckBox -> view.setDualColors(ACCENT)
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                tintControls(view.getChildAt(i))
            }
        }
    }

    fun tintSeekBar(seekBar: SeekBar) {
        seekBar.progressTintList = ColorStateList.valueOf(ACCENT)
        seekBar.thumbTintList = ColorStateList.valueOf(ACCENT)
        seekBar.progressBackgroundTintList = ColorStateList.valueOf(0x33000000)
    }

    fun tintSwitch(switch: SwitchCompat) {
        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf()
        )
        switch.thumbTintList = ColorStateList(
            states,
            intArrayOf(ACCENT, 0xFFB8BDCB.toInt())
        )
        switch.trackTintList = ColorStateList(
            states,
            intArrayOf(ACCENT_SOFT, 0x33000000)
        )
    }
}
