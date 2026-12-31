package ir.mizkar.hooshmand

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object OcrEngine {
    private const val MAX_IMAGE_EDGE = 2400

    fun recognize(context: Context, uri: android.net.Uri): String {
        val tessRoot = File(context.filesDir, "tesseract")
        val tessData = File(tessRoot, "tessdata")
        if (!tessData.exists() && !tessData.mkdirs()) error("ساخت پوشه داده‌های OCR ممکن نشد.")
        ensureLanguageFile(tessData, "fas")
        ensureLanguageFile(tessData, "eng")

        val bitmap = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input)
        } ?: error("خواندن تصویر انتخاب‌شده ممکن نشد.")
        val scaled = scaleForOcr(bitmap)
        if (scaled !== bitmap) bitmap.recycle()

        val api = TessBaseAPI()
        try {
            if (!api.init(tessRoot.absolutePath, "fas+eng")) error("راه‌اندازی موتور OCR ناموفق بود.")
            api.setImage(scaled)
            return api.getUTF8Text()?.trim().orEmpty().ifBlank { "متنی در تصویر تشخیص داده نشد." }
        } finally {
            api.recycle()
            scaled.recycle()
        }
    }

    fun recognizePdf(context: Context, uri: android.net.Uri): String {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: error("باز کردن فایل PDF ممکن نشد.")
        descriptor.use { parcel ->
            android.graphics.pdf.PdfRenderer(parcel).use { renderer ->
                if (renderer.pageCount == 0) error("PDF صفحه‌ای ندارد.")
                val results = StringBuilder()
                for (index in 0 until renderer.pageCount) {
                    renderer.openPage(index).use { page ->
                        val scale = minOf(1f, 1800f / maxOf(page.width, page.height).toFloat())
                        val bitmap = Bitmap.createBitmap(
                            (page.width * scale).toInt().coerceAtLeast(1),
                            (page.height * scale).toInt().coerceAtLeast(1),
                            Bitmap.Config.ARGB_8888
                        )
                        try {
                            page.render(bitmap, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            results.append("\n--- صفحه ").append(index + 1).append(" ---\n")
                            results.append(recognizeBitmap(context, bitmap))
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
                return results.toString().trim()
            }
        }
    }

    private fun recognizeBitmap(context: Context, source: Bitmap): String {
        val tessRoot = File(context.filesDir, "tesseract")
        val tessData = File(tessRoot, "tessdata")
        if (!tessData.exists() && !tessData.mkdirs()) error("ساخت پوشه داده‌های OCR ممکن نشد.")
        ensureLanguageFile(tessData, "fas")
        ensureLanguageFile(tessData, "eng")
        val scaled = scaleForOcr(source)
        val api = TessBaseAPI()
        try {
            if (!api.init(tessRoot.absolutePath, "fas+eng")) error("راه‌اندازی موتور OCR ناموفق بود.")
            api.setImage(scaled)
            return api.getUTF8Text()?.trim().orEmpty().ifBlank { "متنی در این صفحه تشخیص داده نشد." }
        } finally {
            api.recycle()
            if (scaled !== source) scaled.recycle()
        }
    }

    private fun scaleForOcr(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= MAX_IMAGE_EDGE) return bitmap
        val ratio = MAX_IMAGE_EDGE.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun ensureLanguageFile(directory: File, language: String) {
        val target = File(directory, "$language.traineddata")
        if (target.exists() && target.length() > 100_000L) return
        val connection = URL("https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/$language.traineddata").openConnection() as HttpURLConnection
        connection.connectTimeout = 20000
        connection.readTimeout = 60000
        connection.instanceFollowRedirects = true
        try {
            connection.connect()
            if (connection.responseCode != HttpURLConnection.HTTP_OK) error("دریافت مدل زبان $language ناموفق بود.")
            val temporary = File(directory, "$language.traineddata.part")
            connection.inputStream.use { input ->
                FileOutputStream(temporary).use { output -> input.copyTo(output) }
            }
            if (temporary.length() < 100_000L) {
                temporary.delete()
                error("فایل مدل زبان $language ناقص است.")
            }
            if (!temporary.renameTo(target)) {
                temporary.copyTo(target, overwrite = true)
                temporary.delete()
            }
        } finally {
            connection.disconnect()
        }
    }
}