package io.legado.app.ui.dual

import android.text.format.DateUtils
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import io.legado.app.BuildConfig
import io.legado.app.R
import io.legado.app.constant.AppConst.appInfo
import io.legado.app.databinding.DialogEditTextBinding
import io.legado.app.help.AppWebDav
import io.legado.app.help.config.AppConfig
import io.legado.app.help.config.LocalConfig
import io.legado.app.lib.dialogs.alert
import io.legado.app.ui.about.CrashLogsDialog
import io.legado.app.ui.main.MainViewModel
import io.legado.app.ui.widget.dialog.TextDialog
import io.legado.app.utils.showDialogFragment
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * 双屏主页绕过了原来的 MainActivity，所以把 MainActivity.onPostCreate 里的
 * 全局启动流程（隐私协议、版本提示、本地密码、崩溃提示、备份检查）搬到这里。
 * 尤其是隐私协议：必须在下屏书架加载封面/访问网络之前完成。
 *
 * 内容与 MainActivity 中的私有方法保持一致（单屏路径仍使用 MainActivity 自己的版本）。
 */
object DualHomeStartup {

    suspend fun privacyPolicy(activity: AppCompatActivity): Boolean =
        suspendCancellableCoroutine sc@{ block ->
            if (LocalConfig.privacyPolicyOk) {
                block.resume(true)
                return@sc
            }
            val privacyPolicy = String(activity.assets.open("privacyPolicy.md").readBytes())
            activity.alert(activity.getString(R.string.privacy_policy), privacyPolicy) {
                positiveButton(R.string.agree) {
                    LocalConfig.privacyPolicyOk = true
                    block.resume(true)
                }
                negativeButton(R.string.refuse) {
                    activity.finish()
                    block.resume(false)
                }
            }
        }

    /**
     * 版本更新日志 / 首次使用帮助。
     */
    suspend fun upVersion(activity: AppCompatActivity) {
        suspendCancellableCoroutine<Unit> sc@{ block ->
            if (LocalConfig.versionCode == appInfo.versionCode) {
                block.resume(Unit)
                return@sc
            }
            LocalConfig.versionCode = appInfo.versionCode
            if (LocalConfig.isFirstOpenApp) {
                val help = String(activity.assets.open("web/help/md/appHelp.md").readBytes())
                val dialog =
                    TextDialog(activity.getString(R.string.help), help, TextDialog.Mode.MD)
                dialog.setOnDismissListener { block.resume(Unit) }
                activity.showDialogFragment(dialog)
            } else if (!BuildConfig.DEBUG) {
                val log = String(activity.assets.open("updateLog.md").readBytes())
                val dialog =
                    TextDialog(activity.getString(R.string.update_log), log, TextDialog.Mode.MD)
                dialog.setOnDismissListener { block.resume(Unit) }
                activity.showDialogFragment(dialog)
            } else {
                block.resume(Unit)
            }
        }
    }

    /**
     * 设置本地密码。
     */
    suspend fun setLocalPassword(activity: AppCompatActivity) {
        suspendCancellableCoroutine<Unit> sc@{ block ->
            if (LocalConfig.password != null) {
                block.resume(Unit)
                return@sc
            }
            activity.alert(R.string.set_local_password, R.string.set_local_password_summary) {
                val editTextBinding = DialogEditTextBinding.inflate(activity.layoutInflater).apply {
                    editView.hint = "password"
                }
                customView { editTextBinding.root }
                onDismiss { block.resume(Unit) }
                okButton {
                    LocalConfig.password = editTextBinding.editView.text.toString()
                }
                cancelButton {
                    LocalConfig.password = ""
                }
            }
        }
    }

    fun notifyAppCrash(activity: AppCompatActivity) {
        if (!LocalConfig.appCrash || BuildConfig.DEBUG) {
            return
        }
        LocalConfig.appCrash = false
        activity.alert(
            activity.getString(R.string.draw),
            "检测到阅读发生了崩溃，是否打开崩溃日志以便报告问题？"
        ) {
            yesButton {
                activity.showDialogFragment<CrashLogsDialog>()
            }
            noButton()
        }
    }

    /**
     * 自动检查 WebDAV 备份。
     */
    fun backupSync(activity: AppCompatActivity, viewModel: MainViewModel) {
        if (!AppConfig.autoCheckNewBackup) {
            return
        }
        activity.lifecycleScope.launch {
            val lastBackupFile =
                withContext(IO) { AppWebDav.lastBackUp().getOrNull() } ?: return@launch
            if (lastBackupFile.lastModify - LocalConfig.lastBackup > DateUtils.MINUTE_IN_MILLIS) {
                LocalConfig.lastBackup = lastBackupFile.lastModify
                activity.alert(R.string.restore, R.string.webdav_after_local_restore_confirm) {
                    cancelButton()
                    okButton {
                        viewModel.restoreWebDav(lastBackupFile.displayName)
                    }
                }
            }
        }
    }
}
