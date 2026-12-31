package ir.mizkar.hooshmand

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import java.io.IOException

object PdfManager {
    /** Rebuild a PDF using the requested zero-based page order. Pages may be omitted or reordered. */
    @Throws(IOException::class)
    fun rewritePages(resolver: ContentResolver, source: Uri, destination: Uri, pageOrder: List<Int>) {
        require(pageOrder.isNotEmpty()) { "حداقل یک صفحه باید باقی بماند." }
        val output = PdfDocument()
        try {
            val descriptor = resolver.openFileDescriptor(source, "r")
                ?: throw IOException("فایل PDF قابل خواندن نیست.")
            descriptor.use { fd ->
                PdfRenderer(fd).use { renderer ->
                    if (pageOrder.any { it !in 0 until renderer.pageCount }) {
                        throw IOException("فهرست صفحات معتبر نیست.")
                    }
                    pageOrder.forEachIndexed { outIndex, sourceIndex ->
                        renderer.openPage(sourceIndex).use { page ->
                            val scale = minOf(1f, 1600f / maxOf(page.width, page.height).toFloat())
                            val width = (page.width * scale).toInt().coerceAtLeast(1)
                            val height = (page.height * scale).toInt().coerceAtLeast(1)
                            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
                            try {
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                val info = PdfDocument.PageInfo.Builder(width, height, outIndex + 1).create()
                                val outputPage = output.startPage(info)
                                outputPage.canvas.drawBitmap(bitmap, 0f, 0f, null)
                                output.finishPage(outputPage)
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                }
            }
            resolver.openOutputStream(destination, "w")?.use { output.writeTo(it) }
                ?: throw IOException("ذخیره فایل خروجی ممکن نشد.")
        } finally {
            output.close()
        }
    }
    /** Merge PDFs in the supplied order, rendering one page at a time to limit memory use. */
    @Throws(IOException::class)
    fun merge(resolver: ContentResolver, sources: List<Uri>, destination: Uri) {
        require(sources.isNotEmpty()) { "هیچ فایل PDF انتخاب نشده است." }
        val output = PdfDocument()
        var outputPage = 0
        try {
            sources.forEach { uri ->
                val descriptor = resolver.openFileDescriptor(uri, "r")
                    ?: throw IOException("یکی از فایل‌های PDF قابل خواندن نیست.")
                descriptor.use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        for (index in 0 until renderer.pageCount) {
                            renderer.openPage(index).use { page ->
                                val scale = minOf(1f, 1600f / maxOf(page.width, page.height).toFloat())
                                val width = (page.width * scale).toInt().coerceAtLeast(1)
                                val height = (page.height * scale).toInt().coerceAtLeast(1)
                                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
                                try {
                                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                    val info = PdfDocument.PageInfo.Builder(width, height, ++outputPage).create()
                                    val target = output.startPage(info)
                                    target.canvas.drawBitmap(bitmap, 0f, 0f, null)
                                    output.finishPage(target)
                                } finally {
                                    bitmap.recycle()
                                }
                            }
                        }
                    }
                }
            }
            if (outputPage == 0) throw IOException("فایل‌های انتخاب‌شده صفحه‌ای ندارند.")
            resolver.openOutputStream(destination, "w")?.use { output.writeTo(it) }
                ?: throw IOException("ذخیره فایل خروجی ممکن نشد.")
        } finally {
            output.close()
        }
    }
}
