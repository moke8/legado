package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Color
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import io.legado.app.R
import io.legado.app.databinding.ViewDualBinaryPromptBinding

/**
 * 双屏共用的两键确认提示。
 * 左右键在 A/B 两个按钮之间切换聚焦，A 键执行当前聚焦的按钮（等同于触摸它），
 * B 键取消当前操作并隐藏弹窗，不执行 B 按钮对应的选项。
 */
class DualBinaryPrompt(
    private val context: Context,
    private val host: ViewGroup
) {
    private val binding = ViewDualBinaryPromptBinding.inflate(
        LayoutInflater.from(context), host, false
    )
    private var onA: (() -> Unit)? = null
    private var onB: (() -> Unit)? = null
    private var onCancel: (() -> Unit)? = null
    private var focusOnA = true

    val isShowing: Boolean
        get() = binding.binaryOverlay.visibility == View.VISIBLE

    init {
        host.addView(binding.binaryOverlay)
        val metrics = context.resources.displayMetrics
        binding.binaryCard.layoutParams = binding.binaryCard.layoutParams.apply {
            width = minOf((metrics.widthPixels * 0.52f).toInt(), (390 * metrics.density).toInt())
        }
        binding.btnBinaryA.setOnClickListener { confirmA() }
        binding.btnBinaryB.setOnClickListener { confirmB() }
    }

    fun show(
        title: String,
        summary: String,
        aLabel: String,
        bLabel: String,
        onA: () -> Unit,
        onB: () -> Unit,
        onCancel: (() -> Unit)? = null,
        focusOnB: Boolean = false
    ) {
        binding.tvBinaryTitle.text = title
        binding.tvBinarySummary.text = summary
        binding.tvBinarySummary.visibility =
            if (summary.isBlank()) View.GONE else View.VISIBLE
        binding.btnBinaryA.text = aLabel
        binding.btnBinaryB.text = bLabel
        this.onA = onA
        this.onB = onB
        this.onCancel = onCancel
        focusOnA = !focusOnB
        updateButtonFocus()
        binding.binaryOverlay.visibility = View.VISIBLE
        binding.binaryOverlay.bringToFront()
    }

    fun hide() {
        binding.binaryOverlay.visibility = View.GONE
        onA = null
        onB = null
        onCancel = null
    }

    fun handleKey(event: KeyEvent): Boolean {
        if (!isShowing) return false
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val rawCode = event.keyCode
        when (rawCode) {
            KeyEvent.KEYCODE_DPAD_LEFT -> {
                focusOnA = true
                updateButtonFocus()
                return true
            }

            KeyEvent.KEYCODE_DPAD_RIGHT -> {
                focusOnA = false
                updateButtonFocus()
                return true
            }
        }
        val code = when {
            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, rawCode) ->
                KeyEvent.KEYCODE_BUTTON_A

            DualKeyBindings.matches(context, DualKeyBindings.BACK, rawCode) ->
                KeyEvent.KEYCODE_BUTTON_B

            else -> rawCode
        }
        when (code) {
            KeyEvent.KEYCODE_BUTTON_A,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (event.repeatCount == 0) confirmFocused()
            }

            KeyEvent.KEYCODE_BUTTON_B,
            KeyEvent.KEYCODE_BACK -> {
                if (event.repeatCount == 0) cancel()
            }
        }
        return true
    }

    private fun confirmFocused() {
        if (focusOnA) confirmA() else confirmB()
    }

    private fun updateButtonFocus() {
        val context = binding.root.context
        val primaryText = context.getColor(R.color.primaryText)
        binding.btnBinaryA.apply {
            setBackgroundResource(
                if (focusOnA) R.drawable.bg_dual_primary_button
                else R.drawable.bg_dual_button
            )
            setTextColor(if (focusOnA) Color.WHITE else primaryText)
            isSelected = focusOnA
        }
        binding.btnBinaryB.apply {
            setBackgroundResource(
                if (!focusOnA) R.drawable.bg_dual_primary_button
                else R.drawable.bg_dual_button
            )
            setTextColor(if (!focusOnA) Color.WHITE else primaryText)
            isSelected = !focusOnA
        }
    }

    private fun confirmA() {
        if (!isShowing) return
        val callback = onA
        hide()
        callback?.invoke()
    }

    private fun confirmB() {
        if (!isShowing) return
        val callback = onB
        hide()
        callback?.invoke()
    }

    /** 硬件 B / 返回键：取消弹窗，不执行 B 选项。 */
    private fun cancel() {
        if (!isShowing) return
        val callback = onCancel
        hide()
        callback?.invoke()
    }
}
