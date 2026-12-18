package io.legado.app.ui.dual

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider

/**
 * 书籍封面选中描边与图片使用同一个圆角，避免图片直角露在描边外。
 */
object DualCoverClip {
    fun apply(container: View, selected: Boolean, radiusDp: Float = 14f) {
        if (selected) {
            val radius = radiusDp * container.resources.displayMetrics.density
            container.clipToOutline = true
            container.outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setRoundRect(0, 0, view.width, view.height, radius)
                }
            }
            container.invalidateOutline()
        } else {
            container.clipToOutline = false
            container.outlineProvider = ViewOutlineProvider.BACKGROUND
        }
    }
}
