package io.legado.app.help.update

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.FileProvider
import io.legado.app.R
import io.legado.app.constant.AppConst
import io.legado.app.utils.openFileUri
import io.legado.app.utils.toastOnUi
import splitties.init.appCtx
import java.io.File
import java.security.MessageDigest
import java.util.Locale

/**
 * App 更新包的下载、校验和安装。
 * 下载由系统 DownloadManager 负责，弹窗关闭后仍可继续。
 */
object AppUpdateDownloader {

    interface Listener {
        fun onUpdateProgress(downloaded: Long, total: Long, percent: Int) {}
        fun onUpdateReady() {}
        fun onUpdateError(message: String) {}
        fun onUpdateCancelled() {}
    }

    private const val UPDATE_DIR = "updates"
    private const val INSTALL_MIME = "application/vnd.android.package-archive"

    private val context: Context get() = appCtx
    private val downloadManager: DownloadManager
        get() = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    private var downloadId = -1L
    private var active = false
    private var verifying = false
    private var ready = false
    private var currentInfo: AppUpdate.UpdateInfo? = null
    private var targetFile: File? = null
    private var listener: Listener? = null

    private val pollRunnable = object : Runnable {
        override fun run() {
            if (!active) return
            poll()
            if (active) {
                mainHandler.postDelayed(this, 500L)
            }
        }
    }

    val isActive: Boolean
        get() = active || verifying

    fun setListener(listener: Listener?) {
        this.listener = listener
    }

    fun isActiveFor(info: AppUpdate.UpdateInfo): Boolean {
        return (active || verifying) && currentInfo?.downloadUrl == info.downloadUrl
    }

    fun isReadyFor(info: AppUpdate.UpdateInfo): Boolean {
        return ready && currentInfo?.downloadUrl == info.downloadUrl &&
            targetFile?.exists() == true
    }

    fun start(info: AppUpdate.UpdateInfo, listener: Listener) {
        this.listener = listener
        if (isActiveFor(info)) {
            currentInfo?.let { notifyProgress(it) }
            return
        }
        if (isReadyFor(info)) {
            listener.onUpdateReady()
            return
        }
        stopCurrent(clearInfo = true)
        val fileName = File(info.fileName.ifBlank {
            "legado_app_${info.versionName.ifBlank { info.tagName.removePrefix("v") }}.apk"
        }).name
        val externalDir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: run {
                listener.onUpdateError("无法创建更新缓存目录")
                return
            }
        val dir = File(externalDir, UPDATE_DIR)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        val file = File(dir, fileName)
        if (file.exists()) {
            file.delete()
        }
        val request = DownloadManager.Request(Uri.parse(info.downloadUrl)).apply {
            setTitle(fileName)
            setDescription(context.getString(R.string.dual_update_progress_title))
            setMimeType(INSTALL_MIME)
            setNotificationVisibility(
                DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
            )
            setDestinationInExternalFilesDir(
                context,
                Environment.DIRECTORY_DOWNLOADS,
                "$UPDATE_DIR/$fileName"
            )
            setAllowedOverMetered(true)
            setAllowedOverRoaming(false)
        }
        val enqueued = runCatching {
            downloadManager.enqueue(request)
        }.getOrElse {
            listener.onUpdateError(it.localizedMessage ?: "下载任务创建失败")
            return
        }
        downloadId = enqueued
        currentInfo = info
        targetFile = file
        active = true
        verifying = false
        ready = false
        listener.onUpdateProgress(0L, info.size ?: -1L, 0)
        mainHandler.removeCallbacks(pollRunnable)
        mainHandler.post(pollRunnable)
    }

    fun cancel() {
        stopCurrent(clearInfo = true)
        listener?.onUpdateCancelled()
    }

    fun install(): Boolean {
        if (currentInfo == null) return false
        val file = targetFile ?: return false
        if (!ready || !file.exists()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            runCatching {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            context.toastOnUi(R.string.dual_update_install_permission)
            return true
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(context, AppConst.authority, file)
            context.openFileUri(uri, INSTALL_MIME)
            true
        }.getOrElse {
            context.toastOnUi("无法打开安装界面：${it.localizedMessage ?: ""}")
            false
        }
    }

    private fun poll() {
        val id = downloadId
        if (id == -1L) {
            stopCurrent(clearInfo = true)
            return
        }
        var status = -1
        var downloaded = 0L
        var total = 0L
        var reason = 0
        val query = DownloadManager.Query().setFilterById(id)
        val queryOk = runCatching {
            downloadManager.query(query)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    status = cursor.getInt(
                        cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS)
                    )
                    downloaded = cursor.getLong(
                        cursor.getColumnIndexOrThrow(
                            DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR
                        )
                    )
                    total = cursor.getLong(
                        cursor.getColumnIndexOrThrow(
                            DownloadManager.COLUMN_TOTAL_SIZE_BYTES
                        )
                    )
                    reason = cursor.getInt(
                        cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON)
                    )
                }
            }
        }.isSuccess
        if (!queryOk) {
            active = false
            mainHandler.removeCallbacks(pollRunnable)
            listener?.onUpdateError("读取下载进度失败")
            return
        }
        when (status) {
            DownloadManager.STATUS_PENDING,
            DownloadManager.STATUS_RUNNING,
            DownloadManager.STATUS_PAUSED -> {
                val size = total.takeIf { it > 0 } ?: currentInfo?.size ?: -1L
                val percent = if (size > 0) {
                    ((downloaded * 100L) / size).toInt().coerceIn(0, 100)
                } else {
                    0
                }
                listener?.onUpdateProgress(downloaded, size, percent)
            }

            DownloadManager.STATUS_SUCCESSFUL -> {
                active = false
                verifying = true
                mainHandler.removeCallbacks(pollRunnable)
                val size = total.takeIf { it > 0 } ?: currentInfo?.size ?: -1L
                listener?.onUpdateProgress(downloaded, size, 100)
                verifyDownload()
            }

            DownloadManager.STATUS_FAILED -> {
                active = false
                mainHandler.removeCallbacks(pollRunnable)
                runCatching { downloadManager.remove(id) }
                downloadId = -1L
                listener?.onUpdateError("下载失败（$reason）")
            }
        }
    }

    private fun verifyDownload() {
        val info = currentInfo
        val file = targetFile
        if (info == null || file == null) {
            listener?.onUpdateError("下载文件不存在")
            return
        }
        Thread {
            val error = runCatching {
                require(file.exists() && file.length() > 0L) { "下载文件不完整" }
                val expected = info.sha256?.trim()?.lowercase(Locale.US)
                if (!expected.isNullOrEmpty()) {
                    val actual = sha256(file)
                    require(actual == expected) { "安装包校验失败，请重试" }
                }
            }.exceptionOrNull()
            mainHandler.post {
                if (currentInfo !== info) return@post
                verifying = false
                if (error == null) {
                    ready = true
                    val currentListener = listener
                    if (currentListener != null) {
                        currentListener.onUpdateReady()
                    } else {
                        install()
                    }
                } else {
                    runCatching { file.delete() }
                    ready = false
                    listener?.onUpdateError(error.message ?: "安装包校验失败")
                }
            }
        }.start()
    }

    private fun notifyProgress(info: AppUpdate.UpdateInfo) {
        listener?.onUpdateProgress(0L, info.size ?: -1L, 0)
    }

    private fun stopCurrent(clearInfo: Boolean) {
        active = false
        verifying = false
        ready = false
        mainHandler.removeCallbacks(pollRunnable)
        if (downloadId != -1L) {
            runCatching { downloadManager.remove(downloadId) }
        }
        downloadId = -1L
        if (clearInfo) {
            currentInfo = null
            targetFile = null
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
