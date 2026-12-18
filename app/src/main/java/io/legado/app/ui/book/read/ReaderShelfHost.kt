package io.legado.app.ui.book.read

import android.content.Context
import android.view.KeyEvent
import androidx.lifecycle.LifecycleOwner
import io.legado.app.ui.dual.DualShelfHost

/**
 * 阅读时，上屏原生二级/三级页面使用的宿主适配器。
 * 大部分书架/管理回调在阅读中无意义，保持默认空实现。
 */
class ReaderShelfHost(private val activity: ReadBookActivity) : DualShelfHost, LifecycleOwner by activity {

    override val hostContext: Context
        get() = activity

    override fun handleUpperSecondaryKey(event: KeyEvent): Boolean =
        activity.handleDualConfigKey(event)

    override fun isUpperSecondaryActive(): Boolean = activity.isDualConfigActive()

    override fun onUpperSecondaryClosed() = activity.closeDualConfig()

    override fun onUpperGroupActionFinished() = activity.closeDualConfig()

}
