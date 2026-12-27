package io.legado.app.ui.dual

import android.app.Activity
import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import android.view.Window
import androidx.core.content.FileProvider
import io.legado.app.R
import io.legado.app.constant.AppConst
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 应用内上下屏截屏：分别捕获两个应用窗口，再按上屏在上、下屏在下的顺序拼接。
 */
object DualScreenshotController {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var capturing = false

    fun capture(
        activity: Activity,
        upperWindow: Window,
        lowerWindow: Window?,
        onCaptured: (Bitmap) -> Unit,
        onError: (Throwable?) -> Unit
    ) {
        if (capturing) return
        capturing = true
        val results = arrayOfNulls<Bitmap>(2)
        var remaining = if (lowerWindow == null) 1 else 2
        var failed = false

        fun finish() {
            if (remaining > 0 || failed) return
            capturing = false
            val upper = results[0]
            val lower = results[1]
            if (upper == null && lower == null) {
                onError(null)
                return
            }
            try {
                val combined = combine(upper, lower)
                upper?.recycle()
                lower?.recycle()
                onCaptured(combined)
            } catch (e: Throwable) {
                onError(e)
            }
        }

        fun onWindowCaptured(index: Int, bitmap: Bitmap?) {
            if (failed) return
            if (bitmap == null) {
                failed = true
                capturing = false
                onError(null)
                return
            }
            results[index] = bitmap
            remaining--
            finish()
        }

        captureWindow(upperWindow) { onWindowCaptured(0, it) }
        if (lowerWindow != null) {
            captureWindow(lowerWindow) { onWindowCaptured(1, it) }
        }
    }

    private fun captureWindow(window: Window, onResult: (Bitmap?) -> Unit) {
        val decorView = window.decorView
        val width = decorView.width
        val height = decorView.height
        if (width <= 0 || height <= 0) {
            onResult(null)
            return
        }
        val bitmap = try {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        } catch (e: Throwable) {
            onResult(null)
            return
        }
        fun fallbackDraw() {
            try {
                decorView.draw(Canvas(bitmap))
                onResult(bitmap)
            } catch (e: Throwable) {
                onResult(null)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                PixelCopy.request(
                    window,
                    bitmap,
                    { result ->
                        if (result == PixelCopy.SUCCESS) onResult(bitmap) else fallbackDraw()
                    },
                    mainHandler
                )
            } catch (e: Throwable) {
                fallbackDraw()
            }
        } else {
            fallbackDraw()
        }
    }

    private fun combine(upper: Bitmap?, lower: Bitmap?): Bitmap {
        val width = maxOf(upper?.width ?: 0, lower?.width ?: 0)
        if (width <= 0) error("empty screenshot")
        val upperHeight = upper?.let { width * it.height / it.width } ?: 0
        val lowerHeight = lower?.let { width * it.height / it.width } ?: 0
        val result = Bitmap.createBitmap(width, upperHeight + lowerHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.BLACK)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        if (upper != null) {
            canvas.drawBitmap(upper, null, Rect(0, 0, width, upperHeight), paint)
        }
        if (lower != null) {
            canvas.drawBitmap(
                lower,
                null,
                Rect(0, upperHeight, width, upperHeight + lowerHeight),
                paint
            )
        }
        return result
    }

    fun saveToGallery(
        activity: Activity,
        bitmap: Bitmap,
        onSaved: (uri: Uri?, savedToGallery: Boolean) -> Unit
    ) {
        Thread {
            var uri: Uri? = null
            var savedToGallery = false
            val resolver = activity.contentResolver
            val name = "duo_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}.png"
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                uri = runCatching {
                    insertImage(activity, resolver, collection, bitmap, name, true)
                }.getOrNull()
                if (uri == null) {
                    uri = runCatching {
                        insertImage(activity, resolver, collection, bitmap, name, false)
                    }.getOrNull()
                }
                savedToGallery = uri != null
            } else {
                uri = runCatching {
                    insertImage(activity, resolver, collection, bitmap, name, false)
                }.getOrNull()
                savedToGallery = uri != null
            }
            if (uri == null) {
                try {
                    val file = File(activity.cacheDir, "screenshots/$name")
                    file.parentFile?.mkdirs()
                    FileOutputStream(file).use { output ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                    }
                    uri = FileProvider.getUriForFile(activity, AppConst.authority, file)
                } catch (_: Throwable) {
                    uri = null
                }
            }
            mainHandler.post {
                onSaved(uri, savedToGallery)
            }
        }.start()
    }

    private fun insertImage(
        activity: Activity,
        resolver: android.content.ContentResolver,
        collection: Uri,
        bitmap: Bitmap,
        name: String,
        usePending: Boolean
    ): Uri? {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            put(MediaStore.Images.Media.DATE_TAKEN, now)
            put(MediaStore.Images.Media.DATE_ADDED, now / 1000)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/Screenshots"
                )
                if (usePending) {
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
        }
        val inserted = resolver.insert(collection, values) ?: return null
        try {
            resolver.openOutputStream(inserted)?.use { output ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    error("cannot encode screenshot")
                }
            } ?: error("cannot open output stream")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && usePending) {
                val published = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                val updated = resolver.update(inserted, published, null, null)
                if (updated <= 0) error("cannot publish screenshot")
            }
            runCatching { resolver.notifyChange(inserted, null) }
            scanSavedFile(activity, resolver, inserted)
            return inserted
        } catch (e: Throwable) {
            runCatching { resolver.delete(inserted, null, null) }
            throw e
        }
    }

    private fun scanSavedFile(
        activity: Activity,
        resolver: android.content.ContentResolver,
        uri: Uri
    ) {
        try {
            resolver.query(
                uri,
                arrayOf(MediaStore.MediaColumns.DATA),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val path = cursor.getString(0)
                    if (!path.isNullOrBlank()) {
                        MediaScannerConnection.scanFile(
                            activity,
                            arrayOf(path),
                            arrayOf("image/png"),
                            null
                        )
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun share(activity: Activity, uri: Uri?) {
        if (uri == null) {
            activity.runOnUiThread {
                android.widget.Toast.makeText(activity, "截图文件不可用", android.widget.Toast.LENGTH_SHORT).show()
            }
            return
        }
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.startActivity(
                Intent.createChooser(intent, activity.getString(R.string.share))
            )
        } catch (e: Throwable) {
            activity.runOnUiThread {
                android.widget.Toast.makeText(
                    activity,
                    "无法分享截图：${e.localizedMessage ?: ""}",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
