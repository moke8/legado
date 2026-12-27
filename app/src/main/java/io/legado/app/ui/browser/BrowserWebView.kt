package io.legado.app.ui.browser

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.http.SslError
import android.util.AttributeSet
import android.view.View
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import io.legado.app.constant.AppConst
import io.legado.app.help.config.AppConfig
import io.legado.app.help.http.CookieStore
import io.legado.app.ui.association.OnLineImportActivity
import io.legado.app.ui.rss.read.VisibleWebView
import io.legado.app.utils.setDarkeningAllowed
import java.net.URLDecoder
import io.legado.app.help.http.CookieManager as AppCookieManager

/**
 * 书源验证内置浏览器和双屏 RSS 网页共用同一套 WebView 能力。
 * 与宿主页面相关的动作通过 BrowserListener 回调。
 */
class BrowserWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : VisibleWebView(context, attrs) {

    interface BrowserListener {
        fun onBrowserPageFinished(url: String?, webView: WebView) {}
        fun onBrowserTitleChanged(title: String?) {}
        fun onBrowserProgressChanged(progress: Int) {}
        fun onBrowserDownload(url: String, fileName: String) {}
        fun onBrowserLongPressImage(url: String): Boolean = false
        fun onBrowserShowCustomView(
            view: View?,
            callback: WebChromeClient.CustomViewCallback?
        ) {}

        fun onBrowserHideCustomView() {}
        fun onBrowserOtherScheme(url: Uri): Boolean = true
    }

    var browserListener: BrowserListener? = null

    @SuppressLint("SetJavaScriptEnabled")
    fun configureBrowser(
        headerMap: Map<String, String> = emptyMap(),
        cookieUrl: String? = null
    ) {
        webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                browserListener?.onBrowserProgressChanged(newProgress)
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                super.onShowCustomView(view, callback)
                browserListener?.onBrowserShowCustomView(view, callback)
            }

            override fun onHideCustomView() {
                super.onHideCustomView()
                browserListener?.onBrowserHideCustomView()
            }
        }
        webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url ?: return true
                return handleBrowserUrl(url)
            }

            @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION", "KotlinRedundantDiagnosticSuppress")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                val uri = url?.let(Uri::parse) ?: return true
                return handleBrowserUrl(uri)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                url?.let {
                    CookieStore.setCookie(it, CookieManager.getInstance().getCookie(it))
                }
                if (view != null) {
                    browserListener?.onBrowserPageFinished(url, view)
                }
                browserListener?.onBrowserTitleChanged(view?.title)
            }

            @SuppressLint("WebViewClientOnReceivedSslError")
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                handler?.proceed()
            }
        }
        settings.apply {
            setDarkeningAllowed(AppConfig.isNightTheme)
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            domStorageEnabled = true
            allowContentAccess = true
            useWideViewPort = true
            loadWithOverviewMode = true
            javaScriptEnabled = true
            builtInZoomControls = true
            displayZoomControls = false
            headerMap[AppConst.UA_NAME]?.let {
                userAgentString = it
            }
        }
        cookieUrl?.takeIf { it.isNotBlank() }?.let {
            AppCookieManager.applyToWebView(it)
        }
        setOnLongClickListener {
            val hitTestResult = hitTestResult
            if (hitTestResult.type == WebView.HitTestResult.IMAGE_TYPE ||
                hitTestResult.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE
            ) {
                val webPic = hitTestResult.extra
                if (!webPic.isNullOrBlank()) {
                    return@setOnLongClickListener browserListener?.onBrowserLongPressImage(webPic)
                        ?: false
                }
            }
            false
        }
        setDownloadListener { downloadUrl, _, contentDisposition, _, _ ->
            var fileName = URLUtil.guessFileName(downloadUrl, contentDisposition, null)
            fileName = URLDecoder.decode(fileName, "UTF-8")
            browserListener?.onBrowserDownload(downloadUrl, fileName)
        }
    }

    private fun handleBrowserUrl(url: Uri): Boolean {
        return when (url.scheme?.lowercase()) {
            "http", "https" -> false
            "legado", "yuedu" -> {
                val intent = Intent(context, OnLineImportActivity::class.java).apply {
                    data = url
                    if (context !is Activity) {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
                context.startActivity(intent)
                true
            }

            else -> browserListener?.onBrowserOtherScheme(url) ?: true
        }
    }
}
