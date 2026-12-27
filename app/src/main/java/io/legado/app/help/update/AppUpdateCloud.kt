package io.legado.app.help.update

import androidx.annotation.Keep
import io.legado.app.constant.AppConst
import io.legado.app.exception.NoStackTraceException
import io.legado.app.help.coroutine.Coroutine
import io.legado.app.help.http.newCallResponse
import io.legado.app.help.http.okHttpClient
import io.legado.app.help.http.text
import io.legado.app.utils.GSON
import io.legado.app.utils.fromJsonObject
import kotlinx.coroutines.CoroutineScope
import java.net.URLEncoder

@Keep
object AppUpdateCloud : AppUpdate.AppUpdateInterface {

    private const val UPDATE_URL = "https://legado-duo.pages.dev/api/update"

    override fun check(
        scope: CoroutineScope
    ): Coroutine<AppUpdate.UpdateInfo> {
        return Coroutine.async(scope) {
            val currentVersion = AppConst.appInfo.versionName
            val requestUrl = "$UPDATE_URL?currentVersion=${
                URLEncoder.encode(currentVersion, "UTF-8")
            }"
            val res = okHttpClient.newCallResponse {
                url(requestUrl)
            }
            if (!res.isSuccessful) {
                throw NoStackTraceException("获取新版本出错(${res.code})")
            }
            val body = res.body.text()
            if (body.isBlank()) {
                throw NoStackTraceException("获取新版本出错")
            }
            val release = GSON.fromJsonObject<CloudUpdateResponse>(body)
                .getOrElse {
                    throw NoStackTraceException("获取新版本出错 " + it.localizedMessage)
                }
            val versionName = release.versionName?.takeIf { it.isNotBlank() }
                ?: throw NoStackTraceException("获取新版本出错")
            val hasUpdate = release.hasUpdate
                ?: (compareVersion(versionName, currentVersion) > 0)
            if (!hasUpdate) {
                throw NoStackTraceException("已是最新版本")
            }
            val downloadUrl = release.downloadUrl?.takeIf { it.isNotBlank() }
                ?: throw NoStackTraceException("获取新版本下载地址失败")
            val fileName = release.fileName?.takeIf { it.isNotBlank() }
                ?: "legado_app_$versionName.apk"
            AppUpdate.UpdateInfo(
                tagName = release.tagName?.takeIf { it.isNotBlank() } ?: "v$versionName",
                updateLog = release.updateLog.orEmpty(),
                downloadUrl = downloadUrl,
                fileName = fileName,
                versionName = versionName,
                size = release.size,
                sha256 = release.sha256?.takeIf { it.isNotBlank() },
                publishedAt = release.publishedAt,
                releaseUrl = release.releaseUrl
            )
        }.timeout(15000)
    }

    private fun compareVersion(left: String, right: String): Int {
        val a = left.split('.').map { it.toIntOrNull() ?: 0 }
        val b = right.split('.').map { it.toIntOrNull() ?: 0 }
        val size = maxOf(a.size, b.size)
        for (i in 0 until size) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }
}

@Keep
data class CloudUpdateResponse(
    val versionName: String? = null,
    val tagName: String? = null,
    val publishedAt: String? = null,
    val updateLog: String? = null,
    val downloadUrl: String? = null,
    val fileName: String? = null,
    val size: Long? = null,
    val sha256: String? = null,
    val releaseUrl: String? = null,
    val currentVersion: String? = null,
    val hasUpdate: Boolean? = null
)
