package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import io.legado.app.databinding.ViewDualScreenshotResultBinding

/**
 * 上下屏截屏结果弹窗。
 * 放在下屏 Presentation 的根布局中，不依赖系统截图。
 */
class DualScreenshotResultOverlay(
    private val context: Context,
    private val root: ViewGroup
) {
    private val binding = ViewDualScreenshotResultBinding.inflate(
        LayoutInflater.from(context), root, false
    )
    private var onShare: (() -> Unit)? = null
    private var onRetake: (() -> Unit)? = null
    private var selected = 0
    private var screenshotBitmap: Bitmap? = null
    private var imageFocused = false
    private var previewShowing = false

    private val actions: List<View>
        get() = listOf(
            binding.btnScreenshotShare,
            binding.btnScreenshotRetake,
            binding.btnScreenshotClose
        )

    init {
        root.addView(binding.root)
        binding.root.visibility = View.GONE
        binding.root.setOnClickListener { }
        binding.btnScreenshotShare.setOnClickListener { clickAction(0) }
        binding.btnScreenshotRetake.setOnClickListener { clickAction(1) }
        binding.btnScreenshotClose.setOnClickListener { clickAction(2) }
        binding.flScreenshotThumb.setOnClickListener {
            imageFocused = true
            updateFocus()
            openPreview()
        }
        binding.flScreenshotPreview.setOnClickListener { closePreview() }
    }

    val isShowing: Boolean
        get() = binding.root.visibility == View.VISIBLE

    fun show(
        bitmap: Bitmap,
        uri: Uri?,
        savedToGallery: Boolean,
        onShare: () -> Unit,
        onRetake: () -> Unit
    ) {
        this.onShare = onShare
        this.onRetake = onRetake
        screenshotBitmap = bitmap
        imageFocused = false
        previewShowing = false
        binding.flScreenshotPreview.visibility = View.GONE
        binding.ivScreenshotFull.setImageDrawable(null)
        binding.llScreenshotResultCard.visibility = View.VISIBLE
        binding.ivScreenshotThumb.setImageBitmap(bitmap)
        binding.tvScreenshotTitle.text = "截图已保存"
        binding.tvScreenshotSummary.text =
            if (savedToGallery) "上屏与下屏已拼接为一张图，自动保存到相册"
            else "上屏与下屏已拼接为一张图"
        val location = if (savedToGallery) "相册 · Screenshots" else "应用缓存"
        binding.tvScreenshotMeta.text =
            "PNG · ${bitmap.width} × ${bitmap.height} · $location"
        binding.root.visibility = View.VISIBLE
        binding.root.bringToFront()
        selectAction(0)
        updateFocus()
    }

    fun dismiss() {
        if (!isShowing) return
        previewShowing = false
        imageFocused = false
        binding.flScreenshotPreview.visibility = View.GONE
        binding.ivScreenshotFull.setImageDrawable(null)
        binding.llScreenshotResultCard.visibility = View.VISIBLE
        binding.root.visibility = View.GONE
        binding.ivScreenshotThumb.setImageDrawable(null)
        screenshotBitmap = null
        onShare = null
        onRetake = null
    }

    fun handleKey(event: KeyEvent): Boolean {
        if (!isShowing) return false
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val code = event.keyCode
        if (previewShowing) {
            if (event.repeatCount == 0 &&
                DualKeyBindings.matches(context, DualKeyBindings.BACK, code)
            ) {
                closePreview()
            }
            return true
        }
        when {
            code == KeyEvent.KEYCODE_DPAD_UP -> {
                if (!imageFocused && event.repeatCount == 0) {
                    imageFocused = true
                    updateFocus()
                }
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (imageFocused && event.repeatCount == 0) {
                    imageFocused = false
                    updateFocus()
                }
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_LEFT -> {
                if (!imageFocused && event.repeatCount == 0) selectAction(selected - 1)
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (!imageFocused && event.repeatCount == 0) selectAction(selected + 1)
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) -> {
                if (event.repeatCount == 0) {
                    if (imageFocused) openPreview() else clickAction(selected)
                }
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.BACK, code) -> {
                if (event.repeatCount == 0) dismiss()
                return true
            }

            else -> return true
        }
    }

    private fun openPreview() {
        if (!isShowing) return
        val bitmap = screenshotBitmap ?: return
        binding.ivScreenshotFull.setImageBitmap(bitmap)
        binding.llScreenshotResultCard.visibility = View.INVISIBLE
        binding.flScreenshotPreview.visibility = View.VISIBLE
        binding.flScreenshotPreview.bringToFront()
        previewShowing = true
    }

    private fun closePreview() {
        if (!previewShowing) return
        previewShowing = false
        binding.flScreenshotPreview.visibility = View.GONE
        binding.ivScreenshotFull.setImageDrawable(null)
        binding.llScreenshotResultCard.visibility = View.VISIBLE
    }

    private fun selectAction(index: Int) {
        imageFocused = false
        selected = (index + actions.size) % actions.size
        updateFocus()
    }

    private fun updateFocus() {
        binding.vScreenshotThumbFocus.visibility =
            if (imageFocused && !previewShowing) View.VISIBLE else View.INVISIBLE
        actions.forEachIndexed { i, action ->
            action.isSelected = !imageFocused && i == selected
        }
    }

    private fun clickAction(index: Int) {
        selectAction(index)
        when (selected) {
            0 -> onShare?.invoke()
            1 -> {
                val callback = onRetake
                dismiss()
                callback?.invoke()
            }
            2 -> dismiss()
        }
    }
}
