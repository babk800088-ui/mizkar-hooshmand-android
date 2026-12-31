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