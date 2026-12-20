package io.legado.app.ui.welcome

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.view.postDelayed
import io.legado.app.base.BaseActivity
import io.legado.app.constant.PreferKey
import io.legado.app.constant.Theme
import io.legado.app.data.appDb
import io.legado.app.databinding.ActivityWelcomeBinding
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.ThemeConfig
import io.legado.app.ui.book.read.ReadBookActivity
import io.legado.app.ui.dual.DualScreenHelper
import io.legado.app.ui.main.MainActivity
import io.legado.app.utils.BitmapUtils
import io.legado.app.utils.fullScreen
import io.legado.app.utils.getPrefBoolean
import io.legado.app.utils.getPrefString
import io.legado.app.utils.setLightStatusBar
import io.legado.app.utils.setNavigationBarColorAuto
import io.legado.app.utils.startActivity
import io.legado.app.utils.viewbindingdelegate.viewBinding
import io.legado.app.utils.windowSize

open class WelcomeActivity : BaseActivity<ActivityWelcomeBinding>() {

    override val binding by viewBinding(ActivityWelcomeBinding::inflate)

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        // 避免从桌面启动程序后，会重新实例化入口类的activity
        if (intent.flags and Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT != 0) {
            finish()
        } else {
            fitSplashBrand()
            playSplashEnter()
            binding.root.postDelayed(600) { startMainActivity() }
        }
    }

    override fun setupSystemBar() {
        fullScreen()
        window.statusBarColor = Color.parseColor("#0C0A19")
        setLightStatusBar(false)
        setNavigationBarColorAuto(Color.parseColor("#100D20"))
    }

    override fun upBackgroundImage() {
        if (!getPrefBoolean(PreferKey.customWelcome)) {
            return
        }
        val isDark = ThemeConfig.getTheme() == Theme.Dark
        val path = if (isDark) {
            getPrefString(PreferKey.welcomeImageDark)
        } else {
            getPrefString(PreferKey.welcomeImage)
        }
        if (path.isNullOrEmpty()) {
            return
        }
        val size = windowManager.windowSize
        val bitmap = kotlin.runCatching {
            BitmapUtils.decodeBitmap(path, size.widthPixels, size.heightPixels)
        }.getOrNull() ?: return
        binding.ivSplashBg.setImageBitmap(bitmap)
        binding.vSplashScrim.isVisible = true

        val showText = if (isDark) AppConfig.welcomeShowTextDark else AppConfig.welcomeShowText
        val showIcon = if (isDark) AppConfig.welcomeShowIconDark else AppConfig.welcomeShowIcon
        binding.tvTagline.isVisible = showText
        binding.tvSignature.isVisible = showText
        binding.ivBrand.isVisible = showIcon
    }

    /**
     * 让启动主视觉和文案跟随屏幕尺寸等比缩放，避免在不同密度的设备上
     * 出现角色一小块、文案一大行的比例失衡。
     */
    private fun fitSplashBrand() {
        val size = windowManager.windowSize
        val isLandscape = size.widthPixels > size.heightPixels
        val widthFraction = if (isLandscape) 0.4115f else 0.82f
        val heightFraction = if (isLandscape) 0.72f else 0.40f
        val drawable = binding.ivBrand.drawable
        val aspect = drawable?.takeIf { it.intrinsicHeight > 0 }?.let {
            it.intrinsicWidth.toFloat() / it.intrinsicHeight
        } ?: DEFAULT_BRAND_ASPECT
        val width = minOf(
            size.widthPixels * widthFraction,
            size.heightPixels * heightFraction * aspect
        )
        binding.ivBrand.layoutParams = binding.ivBrand.layoutParams.apply {
            this.width = width.toInt()
            this.height = (width / aspect).toInt()
        }
        binding.tvTagline.setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            width * TAGLINE_SIZE_RATIO
        )
        binding.tvSignature.setTextSize(
            TypedValue.COMPLEX_UNIT_PX,
            width * SIGNATURE_SIZE_RATIO
        )
        (binding.tvTagline.layoutParams as? ViewGroup.MarginLayoutParams)?.let {
            it.topMargin = (width * TAGLINE_TOP_MARGIN_RATIO).toInt()
            binding.tvTagline.layoutParams = it
        }
        (binding.tvSignature.layoutParams as? ViewGroup.MarginLayoutParams)?.let {
            it.topMargin = (width * SIGNATURE_TOP_MARGIN_RATIO).toInt()
            binding.tvSignature.layoutParams = it
        }
    }

    private fun playSplashEnter() {
        binding.splashContent.apply {
            alpha = 0f
            translationY = 12f * resources.displayMetrics.density
            animate().alpha(1f).translationY(0f).setDuration(260).start()
        }
    }

    private fun startMainActivity() {
        if (DualScreenHelper.findDisplays(this) != null &&
            DualScreenHelper.startDualHome(this)
        ) {
            // 双屏掌机：上屏详情 + 下屏书架（由 DualHomeActivity 负责）
            // “打开上次阅读”也交给 DualHome，在隐私协议确认后才执行
            finish()
            return
        }
        val mainIntent = Intent(this, MainActivity::class.java)
        if (DualScreenHelper.isKnownDualDevice() ||
            DualScreenHelper.hasAdditionalDisplay(this)
        ) {
            mainIntent.putExtra(DualScreenHelper.EXTRA_WAIT_FOR_DUAL, true)
        }
        startActivity(mainIntent)
        if (getPrefBoolean(PreferKey.defaultToRead) && appDb.bookDao.lastReadBook != null) {
            startActivity<ReadBookActivity>()
        }
        finish()
    }

    companion object {
        // splash_brand.webp 的原始比例；图片加载异常时兜底。
        private const val DEFAULT_BRAND_ASPECT = 1600f / 1583f

        // 以概念稿中 790px 宽的角色主视觉为比例基准。
        private const val TAGLINE_SIZE_RATIO = 58f / 790f
        private const val SIGNATURE_SIZE_RATIO = 25f / 790f
        private const val TAGLINE_TOP_MARGIN_RATIO = 7f / 790f
        private const val SIGNATURE_TOP_MARGIN_RATIO = 18f / 790f
    }
}

class Launcher1 : WelcomeActivity()
class Launcher2 : WelcomeActivity()
class Launcher3 : WelcomeActivity()
class Launcher4 : WelcomeActivity()
class Launcher5 : WelcomeActivity()
class Launcher6 : WelcomeActivity()
