package io.legado.app.ui.dual

import android.app.Activity
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.Display

/**
 * 双屏掌机的显示辅助。
 *
 * 目前支持：
 * - Retroid Pocket Duo（下屏通常为 presentation 分类的 displayId=2）
 * - AYN Thor（下屏约为 1240×1080，逻辑 displayId 可能变化）
 * - AYANEO Pocket DS（上屏 7 英寸 1080p，下屏 5 英寸 1024×768）
 * - ANBERNIC RG DS（双 4 英寸 640×480）
 * - ANBERNIC RG DDS（上屏 4.7 英寸 1200×720，下屏 4 英寸 960×720）
 * - 其他双屏 Android 掌机的通用兜底探测
 *
 * 主 Activity 留在上屏，下屏用 [android.app.Presentation] 显示书架或阅读面板。
 * 只有双屏硬件还不够，必须上屏和下屏当前都可用才进入双屏 UI。
 */
object DualScreenHelper {

    const val EXTRA_WAIT_FOR_DUAL = "waitForDualScreen"
    private const val THOR_SCREEN_MODE_KEY = "dual_screen_display_mode"
    private const val THOR_TOP_ONLY = 1
    private const val THOR_BOTTOM_ONLY = 2

    enum class DeviceKind {
        RP_DUO,
        THOR,
        AYANEO_POCKET_DS,
        ANBERNIC_RG_DS,
        ANBERNIC_RG_DDS,
        OTHER
    }

    data class Displays(val top: Display, val bottom: Display)

    fun deviceKind(): DeviceKind {
        val model = Build.MODEL?.trim().orEmpty()
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        if (model.startsWith("Retroid Pocket Duo", ignoreCase = true) ||
            Build.DEVICE.equals("sun", ignoreCase = true) ||
            Build.BOARD.equals("sun", ignoreCase = true)
        ) {
            return DeviceKind.RP_DUO
        }
        if (model.startsWith("AYN Thor", ignoreCase = true) ||
            (manufacturer.contains("AYN", ignoreCase = true) &&
                model.contains("Thor", ignoreCase = true))
        ) {
            return DeviceKind.THOR
        }
        if (manufacturer.contains("AYANEO", ignoreCase = true) &&
            model.contains("Pocket DS", ignoreCase = true)
        ) {
            return DeviceKind.AYANEO_POCKET_DS
        }
        if (manufacturer.contains("ANBERNIC", ignoreCase = true)) {
            val key = model.replace(" ", "").replace("-", "").replace("_", "")
                .uppercase()
            if (key == "RGDS") return DeviceKind.ANBERNIC_RG_DS
            if (key == "RGDDS") return DeviceKind.ANBERNIC_RG_DDS
        }
        return DeviceKind.OTHER
    }

    fun isKnownDualDevice(): Boolean = deviceKind() != DeviceKind.OTHER

    /**
     * 是否具备双屏能力（仅按设备型号判断，用于不依赖 DisplayManager 的兼容判断）。
     */
    fun isSupportedDevice(): Boolean = isKnownDualDevice()

    /**
     * 当前是否真正处于可用的双屏状态：上、下屏都存在且未被系统关闭。
     */
    fun isSupportedDevice(context: Context): Boolean = findDisplays(context) != null

    fun findDisplays(context: Context): Displays? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager ?: return null
        val kind = deviceKind()
        val all = dm.displays.toList()
        val usable = all.filter(::isUsable)
        if (usable.size < 2) return null
        val top = usable.firstOrNull { it.displayId == Display.DEFAULT_DISPLAY }
            ?: usable.maxByOrNull { area(it) }
            ?: return null
        if (kind == DeviceKind.THOR) {
            if (thorScreenMode(context) == THOR_TOP_ONLY ||
                thorScreenMode(context) == THOR_BOTTOM_ONLY
            ) {
                return null
            }
            val bottom = usable.firstOrNull {
                it.displayId != top.displayId && isThorBottom(it)
            } ?: findPresentationDisplay(dm, usable, top)
                ?: usable.firstOrNull { it.displayId != top.displayId && area(it) <= area(top) }
            return bottom?.let { Displays(top, it) }
        }
        if (kind == DeviceKind.RP_DUO) {
            val presentation = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            val bottom = presentation.firstOrNull {
                it.isValid && it.displayId == 2 && it.displayId != top.displayId &&
                    (it.flags and Display.FLAG_PRIVATE) == 0 && isUsable(it)
            } ?: findPresentationDisplay(dm, usable, top)
                ?: usable.firstOrNull { it.displayId != top.displayId }
            return bottom?.let { Displays(top, it) }
        }
        // 通用兜底：双屏掌机的下屏通常是比主屏小的 presentation 显示；
        // 这样可以兼容未来新机型，同时尽量避免普通手机连接更大的外接屏时误判。
        val bottom = findPresentationDisplay(dm, usable, top)
            ?: usable.firstOrNull {
                it.displayId != top.displayId && area(it) <= area(top)
            }
        return bottom?.let { Displays(top, it) }
    }

    private fun findPresentationDisplay(
        dm: DisplayManager,
        usable: List<Display>,
        top: Display
    ): Display? {
        val presentation = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
        return presentation.firstOrNull {
            it.displayId != top.displayId &&
                usable.any { valid -> valid.displayId == it.displayId } &&
                area(it) <= area(top)
        }
    }

    fun hasAdditionalDisplay(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            ?: return false
        return dm.displays.any {
            it.displayId != Display.DEFAULT_DISPLAY &&
                it.isValid &&
                (it.flags and Display.FLAG_PRIVATE) == 0
        }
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

    private fun isUsable(display: Display): Boolean {
        if (!display.isValid) return false
        if ((display.flags and Display.FLAG_PRIVATE) != 0) return false
        return display.state != Display.STATE_OFF
    }

    private fun isThorBottom(display: Display): Boolean {
        val mode = display.mode
        val max = maxOf(mode.physicalWidth, mode.physicalHeight)
        val min = minOf(mode.physicalWidth, mode.physicalHeight)
        return max == 1240 && min == 1080
    }

    fun thorScreenMode(context: Context): Int {
        if (deviceKind() != DeviceKind.THOR) return 0
        return runCatching {
            Settings.System.getInt(context.contentResolver, THOR_SCREEN_MODE_KEY, 0)
        }.getOrDefault(0)
    }

    private fun area(display: Display): Long {
        val mode = display.mode
        return mode.physicalWidth.toLong() * mode.physicalHeight
    }

    /**
     * 已知双屏掌机的面板 PPI。
     *
     * 面板 PPI 由「对角线像素数 ÷ 对角线英寸数」得到，不能用系统可调整的
     * densityDpi/scaledDensity 代替；xdpi/ydpi 在部分掌机上也不可靠。
     * 这里按机型 + 分辨率内置实测/官方参数，未知设备返回 null，由调用方
     * 保留原来的逻辑密度比例兜底。
     */
    fun physicalPpi(display: Display): Float? {
        val mode = display.mode
        val longSide = maxOf(mode.physicalWidth, mode.physicalHeight)
        val shortSide = minOf(mode.physicalWidth, mode.physicalHeight)
        return when (deviceKind()) {
            DeviceKind.RP_DUO -> when {
                longSide == 1920 && shortSide == 1080 -> 401f
                longSide == 1280 && shortSide == 960 -> 356f
                else -> null
            }
            DeviceKind.THOR -> when {
                longSide == 1920 && shortSide == 1080 -> 367.15f
                longSide == 1240 && shortSide == 1080 -> 419.49f
                else -> null
            }
            DeviceKind.AYANEO_POCKET_DS -> when {
                longSide == 1920 && shortSide == 1080 -> 315f
                longSide == 1024 && shortSide == 768 -> 254f
                else -> null
            }
            DeviceKind.ANBERNIC_RG_DS -> when {
                longSide == 640 && shortSide == 480 -> 200f
                else -> null
            }
            DeviceKind.ANBERNIC_RG_DDS -> when {
                // 两块屏都是约 300 PPI，大小倍率相同。
                longSide == 1200 && shortSide == 720 -> 300f
                longSide == 960 && shortSide == 720 -> 300f
                else -> null
            }
            else -> null
        }
    }

    /**
     * 用目标 Display 自己的 DisplayContext 取尺寸/密度，避免在 Activity 位于下屏时
     * 误把 Activity 所在屏的 metrics 当成上屏的 metrics。
     */
    fun displayMetrics(context: Context, display: Display): DisplayMetrics {
        return context.createDisplayContext(display).resources.displayMetrics
    }

    fun displaySize(context: Context, display: Display): Pair<Int, Int> {
        val metrics = displayMetrics(context, display)
        return metrics.widthPixels to metrics.heightPixels
    }

    /**
     * 监听显示增删、方向/状态变化，以及 Thor 的双屏模式开关。
     * 回调均在主线程；调用方可以自行防抖。
     */
    class Monitor(
        context: Context,
        private val onChanged: () -> Unit
    ) : DisplayManager.DisplayListener {
        private val appContext = context.applicationContext
        private val handler = Handler(Looper.getMainLooper())
        private val displayManager =
            appContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        private var started = false
        private var modeObserver: ContentObserver? = null

        fun start() {
            if (started) return
            started = true
            displayManager?.registerDisplayListener(this, handler)
            if (deviceKind() == DeviceKind.THOR) {
                val observer = object : ContentObserver(handler) {
                    override fun onChange(selfChange: Boolean) {
                        onChanged()
                    }
                }
                modeObserver = observer
                runCatching {
                    appContext.contentResolver.registerContentObserver(
                        Settings.System.getUriFor(THOR_SCREEN_MODE_KEY),
                        false,
                        observer
                    )
                }
            }
        }

        fun stop() {
            if (!started) return
            started = false
            displayManager?.unregisterDisplayListener(this)
            modeObserver?.let { observer ->
                runCatching {
                    appContext.contentResolver.unregisterContentObserver(observer)
                }
            }
            modeObserver = null
        }

        override fun onDisplayAdded(displayId: Int) {
            onChanged()
        }

        override fun onDisplayRemoved(displayId: Int) {
            onChanged()
        }

        override fun onDisplayChanged(displayId: Int) {
            onChanged()
        }
    }

    /**
     * 在双屏设备上把新的主界面（上屏）启动到上屏。单屏设备什么都不做。
     */
    fun startDualHome(context: Context): Boolean {
        val displays = findDisplays(context) ?: return false
        return try {
            val intent = Intent(context, DualHomeActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val options = ActivityOptions.makeBasic().apply {
                setLaunchDisplayId(displays.top.displayId)
            }
            context.startActivity(intent, options.toBundle())
            true
        } catch (e: Exception) {
            false
        }
    }
}
