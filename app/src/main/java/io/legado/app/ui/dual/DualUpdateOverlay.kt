package io.legado.app.ui.dual

import android.content.Context
import android.graphics.Typeface
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.format.Formatter
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import io.legado.app.R
import io.legado.app.constant.AppConst
import io.legado.app.databinding.ViewDualUpdateDialogBinding
import io.legado.app.help.update.AppUpdate
import io.legado.app.help.update.AppUpdateDownloader
import io.legado.app.utils.toastOnUi

/**
 * 双屏下屏的版本更新弹窗。
 * 下载、SHA-256 校验和安装由 AppUpdateDownloader 负责。
 */
class DualUpdateOverlay(
    private val context: Context,
    private val root: ViewGroup
) : AppUpdateDownloader.Listener {

    private enum class State {
        AVAILABLE, DOWNLOADING, DONE, FAILED, LATEST
    }

    private val binding = ViewDualUpdateDialogBinding.inflate(
        LayoutInflater.from(context), root, false
    )
    private var state = State.AVAILABLE
    private var info: AppUpdate.UpdateInfo? = null
    private var selected = 1
    private var onDismiss: (() -> Unit)? = null

    init {
        root.addView(binding.root)
        binding.root.visibility = View.GONE
        binding.root.setOnClickListener { }
        binding.btnUpdateClose.setOnClickListener {
            if (state == State.DOWNLOADING) runBackground() else dismiss()
        }
        binding.btnUpdateSecondary.setOnClickListener {
            selected = 0
            updateActions()
            clickAction(0)
        }
        binding.btnUpdatePrimary.setOnClickListener {
            selected = 1
            updateActions()
            clickAction(1)
        }
    }

    val isShowing: Boolean
        get() = binding.root.visibility == View.VISIBLE

    fun show(info: AppUpdate.UpdateInfo, onDismiss: () -> Unit) {
        this.info = info
        this.onDismiss = onDismiss
        AppUpdateDownloader.setListener(this)
        bindHeader(info)
        fitCardWidth()
        binding.root.visibility = View.VISIBLE
        binding.root.bringToFront()
        when {
            AppUpdateDownloader.isActiveFor(info) -> {
                showDownloading(0L, info.size ?: -1L, 0)
            }

            AppUpdateDownloader.isReadyFor(info) -> {
                showDone(info)
            }

            else -> {
                showAvailable()
            }
        }
    }

    fun showLatest(versionName: String, onDismiss: () -> Unit) {
        this.info = null
        this.onDismiss = onDismiss
        AppUpdateDownloader.setListener(null)
        binding.tvUpdateTitle.setText(R.string.dual_update_title_latest)
        binding.tvUpdateBadge.setText(R.string.dual_update_badge_latest)
        binding.tvUpdateVersion.text = "v$versionName"
        binding.tvUpdateCurrent.text = context.getString(
            R.string.dual_update_current,
            AppConst.appInfo.versionName
        )
        binding.tvUpdatePublished.visibility = View.GONE
        binding.tvUpdateSize.visibility = View.GONE
        binding.tvUpdateSource.visibility = View.GONE
        binding.tvUpdateLatestVersion.text = "v$versionName"
        fitCardWidth()
        binding.root.visibility = View.VISIBLE
        binding.root.bringToFront()
        setState(State.LATEST)
    }

    fun handleKey(event: KeyEvent): Boolean {
        if (!isShowing) return false
        if (event.action != KeyEvent.ACTION_DOWN) return true
        val code = event.keyCode
        when {
            code == KeyEvent.KEYCODE_DPAD_LEFT ||
                code == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (event.repeatCount == 0 && binding.btnUpdateSecondary.visibility == View.VISIBLE) {
                    selected = if (selected == 1) 0 else 1
                    updateActions()
                }
                return true
            }

            code == KeyEvent.KEYCODE_DPAD_UP ||
                code == KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (state == State.AVAILABLE) {
                    val delta = (if (code == KeyEvent.KEYCODE_DPAD_DOWN) 1 else -1) * dp(64)
                    binding.svUpdateLog.smoothScrollBy(0, delta)
                }
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.CONFIRM, code) -> {
                if (event.repeatCount == 0) clickAction(selected)
                return true
            }

            DualKeyBindings.matches(context, DualKeyBindings.BACK, code) -> {
                if (event.repeatCount == 0) {
                    if (state == State.DOWNLOADING) runBackground() else dismiss()
                }
                return true
            }

            else -> return true
        }
    }

    fun dismiss() {
        if (!isShowing) return
        binding.root.visibility = View.GONE
        val callback = onDismiss
        onDismiss = null
        callback?.invoke()
        if (!AppUpdateDownloader.isActive) {
            AppUpdateDownloader.setListener(null)
        }
    }

    private fun bindHeader(info: AppUpdate.UpdateInfo) {
        binding.tvUpdatePublished.visibility = View.VISIBLE
        binding.tvUpdateSize.visibility = View.VISIBLE
        binding.tvUpdateSource.visibility = View.VISIBLE
        binding.tvUpdateVersion.text = "v${info.versionName.ifBlank {
            info.tagName.removePrefix("v")
        }}"
        binding.tvUpdateCurrent.text = context.getString(
            R.string.dual_update_current,
            AppConst.appInfo.versionName
        )
        binding.tvUpdatePublished.text = context.getString(
            R.string.dual_update_meta_published,
            info.publishedAt?.take(10) ?: context.getString(R.string.not_available)
        )
        binding.tvUpdateSize.text = context.getString(
            R.string.dual_update_meta_size,
            info.size?.takeIf { it > 0 }?.let {
                Formatter.formatShortFileSize(context, it)
            } ?: context.getString(R.string.not_available)
        )
        binding.tvUpdateDoneFile.text = info.fileName
        binding.tvUpdateDoneHash.visibility =
            if (info.sha256.isNullOrBlank()) View.GONE else View.VISIBLE
        setUpdateLog(info.updateLog)
    }

    private fun showAvailable() {
        setState(State.AVAILABLE)
    }

    private fun showDownloading(downloaded: Long, total: Long, percent: Int) {
        if (state != State.DOWNLOADING) {
            setState(State.DOWNLOADING)
        }
        binding.tvUpdateProgressPct.text = "$percent%"
        binding.pbUpdateProgress.progress = percent
        val infoSize = info?.size ?: -1L
        val size = total.takeIf { it > 0 } ?: infoSize
        binding.tvUpdateProgressSize.text = if (size > 0) {
            context.getString(
                R.string.dual_update_progress_size,
                Formatter.formatShortFileSize(context, downloaded),
                Formatter.formatShortFileSize(context, size)
            )
        } else {
            context.getString(
                R.string.dual_update_progress_unknown,
                Formatter.formatShortFileSize(context, downloaded)
            )
        }
    }

    private fun showDone(info: AppUpdate.UpdateInfo) {
        binding.tvUpdateDoneFile.text = info.fileName
        binding.tvUpdateDoneHash.visibility =
            if (info.sha256.isNullOrBlank()) View.GONE else View.VISIBLE
        setState(State.DONE)
    }

    private fun showFailed(message: String) {
        binding.tvUpdateFailedMessage.text = message
        setState(State.FAILED)
    }

    private fun setState(next: State) {
        state = next
        binding.llUpdateAvailable.visibility =
            if (next == State.AVAILABLE) View.VISIBLE else View.GONE
        binding.llUpdateDownloading.visibility =
            if (next == State.DOWNLOADING) View.VISIBLE else View.GONE
        binding.llUpdateDone.visibility =
            if (next == State.DONE) View.VISIBLE else View.GONE
        binding.llUpdateFailed.visibility =
            if (next == State.FAILED) View.VISIBLE else View.GONE
        binding.llUpdateLatest.visibility =
            if (next == State.LATEST) View.VISIBLE else View.GONE
        when (next) {
            State.AVAILABLE -> {
                binding.tvUpdateTitle.setText(R.string.dual_update_title_available)
                binding.tvUpdateBadge.setText(R.string.dual_update_badge_available)
                binding.btnUpdateSecondary.visibility = View.VISIBLE
                binding.btnUpdateSecondary.setText(R.string.dual_update_action_later)
                binding.btnUpdatePrimary.setText(R.string.dual_update_action_download)
                binding.tvUpdateNote.setText(R.string.dual_update_note_available)
                binding.tvUpdateKeys.setText(R.string.dual_update_keys_later)
                selected = 1
            }

            State.DOWNLOADING -> {
                binding.tvUpdateTitle.setText(R.string.dual_update_title_downloading)
                binding.tvUpdateBadge.setText(R.string.dual_update_badge_downloading)
                binding.btnUpdateSecondary.visibility = View.VISIBLE
                binding.btnUpdateSecondary.setText(R.string.dual_update_action_cancel)
                binding.btnUpdatePrimary.setText(R.string.dual_update_action_background)
                binding.tvUpdateNote.setText(R.string.dual_update_note_downloading)
                binding.tvUpdateKeys.setText(R.string.dual_update_keys_downloading)
                selected = 1
            }

            State.DONE -> {
                binding.tvUpdateTitle.setText(R.string.dual_update_title_done)
                binding.tvUpdateBadge.setText(R.string.dual_update_badge_done)
                binding.btnUpdateSecondary.visibility = View.VISIBLE
                binding.btnUpdateSecondary.setText(R.string.dual_update_action_install_later)
                binding.btnUpdatePrimary.setText(R.string.dual_update_action_install)
                binding.tvUpdateNote.setText(R.string.dual_update_note_done)
                binding.tvUpdateKeys.setText(R.string.dual_update_keys_done)
                selected = 1
            }

            State.FAILED -> {
                binding.tvUpdateTitle.setText(R.string.dual_update_title_failed)
                binding.tvUpdateBadge.setText(R.string.dual_update_badge_failed)
                binding.btnUpdateSecondary.visibility = View.VISIBLE
                binding.btnUpdateSecondary.setText(R.string.dual_update_action_close)
                binding.btnUpdatePrimary.setText(R.string.dual_update_action_retry)
                binding.tvUpdateNote.setText(R.string.dual_update_note_failed)
                binding.tvUpdateKeys.setText(R.string.dual_update_keys_failed)
                selected = 1
            }

            State.LATEST -> {
                binding.tvUpdateTitle.setText(R.string.dual_update_title_latest)
                binding.tvUpdateBadge.setText(R.string.dual_update_badge_latest)
                binding.btnUpdateSecondary.visibility = View.GONE
                binding.btnUpdatePrimary.setText(R.string.dual_update_action_close)
                binding.tvUpdateNote.setText(R.string.dual_update_note_latest)
                binding.tvUpdateKeys.setText(R.string.dual_update_keys_confirm)
                selected = 1
            }
        }
        updateActions()
    }

    private fun updateActions() {
        val secondaryVisible = binding.btnUpdateSecondary.visibility == View.VISIBLE
        binding.btnUpdateSecondary.isSelected = secondaryVisible && selected == 0
        binding.btnUpdatePrimary.isSelected = !secondaryVisible || selected == 1
        val lp = binding.btnUpdatePrimary.layoutParams as LinearLayout.LayoutParams
        lp.weight = if (secondaryVisible) 0.65f else 1f
        lp.marginStart = if (secondaryVisible) dp(9) else 0
        binding.btnUpdatePrimary.layoutParams = lp
    }

    private fun clickAction(index: Int) {
        selected = index
        updateActions()
        when (state) {
            State.AVAILABLE -> {
                if (index == 0) dismiss() else startDownload()
            }

            State.DOWNLOADING -> {
                if (index == 0) AppUpdateDownloader.cancel() else runBackground()
            }

            State.DONE -> {
                if (index == 0) dismiss() else install()
            }

            State.FAILED -> {
                if (index == 0) dismiss() else startDownload()
            }

            State.LATEST -> dismiss()
        }
    }

    private fun startDownload() {
        val updateInfo = info ?: return
        showDownloading(0L, updateInfo.size ?: -1L, 0)
        AppUpdateDownloader.start(updateInfo, this)
    }

    private fun runBackground() {
        dismiss()
        context.toastOnUi(R.string.dual_update_note_downloading)
    }

    private fun install() {
        if (!AppUpdateDownloader.install()) {
            context.toastOnUi(R.string.dual_update_failed_sub)
        }
    }

    override fun onUpdateProgress(downloaded: Long, total: Long, percent: Int) {
        if (state != State.DOWNLOADING) return
        showDownloading(downloaded, total, percent)
    }

    override fun onUpdateReady() {
        if (!isShowing) {
            AppUpdateDownloader.install()
            AppUpdateDownloader.setListener(null)
            return
        }
        info?.let(::showDone) ?: setState(State.DONE)
    }

    override fun onUpdateError(message: String) {
        if (!isShowing) {
            context.toastOnUi(
                context.getString(R.string.dual_update_download_failed, message)
            )
            AppUpdateDownloader.setListener(null)
            return
        }
        showFailed(message)
    }

    override fun onUpdateCancelled() {
        if (isShowing && state == State.DOWNLOADING) {
            showAvailable()
        }
    }

    private fun setUpdateLog(raw: String) {
        val text = raw.ifBlank { context.getString(R.string.dual_update_log_empty) }
        val builder = SpannableStringBuilder()
        text.trim().lines().forEachIndexed { index, line ->
            val content = line.trim()
            if (content.isEmpty()) {
                if (builder.isNotEmpty()) builder.append('\n')
                return@forEachIndexed
            }
            val start = builder.length
            builder.append(content).append('\n')
            if (!content.startsWith("•")) {
                builder.setSpan(
                    StyleSpan(Typeface.BOLD),
                    start,
                    start + content.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                builder.setSpan(
                    ForegroundColorSpan(0xFF252838.toInt()),
                    start,
                    start + content.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
                if (index == 0) {
                    builder.setSpan(
                        RelativeSizeSpan(1.08f),
                        start,
                        start + content.length,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            } else {
                builder.setSpan(
                    ForegroundColorSpan(0xFFC04F87.toInt()),
                    start,
                    start + 1,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        }
        binding.tvUpdateLog.text = builder
    }

    private fun fitCardWidth() {
        val rootWidth = root.width.takeIf { it > 0 }
            ?: context.resources.displayMetrics.widthPixels
        val width = minOf(dp(620), (rootWidth - dp(32)).coerceAtLeast(dp(280)))
        val lp = binding.llUpdateCard.layoutParams
        lp.width = width
        binding.llUpdateCard.layoutParams = lp
    }

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()
}
