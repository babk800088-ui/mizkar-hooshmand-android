package ir.mizkar.hooshmand

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.io.IOException
import kotlin.math.min

object PdfExporter {
    /**
     * Creates a multi-page A4 PDF from image content URIs.
     * Images are downsampled before decoding to keep memory use reasonable on mid-range phones.
     */
    @Throws(IOException::class)
    fun createPdf(
        resolver: ContentResolver,
        imageUris: List<Uri>,
        output: Uri
    ) {
        require(imageUris.isNotEmpty()) { "No images selected" }

        val document = PdfDocument()
        try {
            imageUris.forEachIndexed { index, uri ->
                val bitmap = decodeSampledBitmap(resolver, uri)
                    ?: throw IOException("Could not read image: $uri")

                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, index + 1).create()
                    val page = document.startPage(pageInfo)
                    val target = fitInside(
                        sourceWidth = bitmap.width.toFloat(),
                        sourceHeight = bitmap.height.toFloat(),
                        pageWidth = 595f,
                        pageHeight = 842f,
                        margin = 24f
                    )
                    page.canvas.drawBitmap(bitmap, null, target, null)
                    document.finishPage(page)
                } finally {
                    bitmap.recycle()
                }
            }

            resolver.openOutputStream(output, "w")?.use { stream ->
                document.writeTo(stream)
            } ?: throw IOException("Cannot open destination")
        } finally {
            document.close()
        }
    }

    private fun decodeSampledBitmap(resolver: ContentResolver, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, 1800, 2400)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    }

    private fun calculateSampleSize(width: Int, height: Int, maxWidth: Int, maxHeight: Int): Int {
        var sample = 1
        while (width / (sample * 2) >= maxWidth || height / (sample * 2) >= maxHeight) {
            sample *= 2
        }
        return sample
    }

    private fun fitInside(
        sourceWidth: Float,
        sourceHeight: Float,
        pageWidth: Float,
        pageHeight: Float,
        margin: Float
    ): RectF {
        val scale = min(
            (pageWidth - margin * 2) / sourceWidth,
            (pageHeight - margin * 2) / sourceHeight
        )
        val width = sourceWidth * scale
        val height = sourceHeight * scale
        val left = (pageWidth - width) / 2f
        val top = (pageHeight - height) / 2f
        return RectF(left, top, left + width, top + height)
    }
}
