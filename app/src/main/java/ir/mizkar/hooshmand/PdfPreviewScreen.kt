package ir.mizkar.hooshmand

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfPreviewScreen(uri: Uri, onBack: () -> Unit) {
    val context = LocalContext.current
    var pageCount by remember(uri) { mutableStateOf(0) }
    var pageIndex by remember(uri) { mutableStateOf(0) }
    var bitmap by remember(uri, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(uri, pageIndex) { mutableStateOf(true) }
    var errorMessage by remember(uri) { mutableStateOf<String?>(null) }
    var fileName by remember(uri) { mutableStateOf("PDF") }
    var fileSize by remember(uri) { mutableStateOf<Long?>(null) }

    LaunchedEffect(uri) {
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIndex >= 0) fileName = cursor.getString(nameIndex) ?: "PDF"
                        if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) fileSize = cursor.getLong(sizeIndex)
                    }
                }
                val descriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: error("فایل قابل دسترسی نیست.")
                descriptor.use { fd -> PdfRenderer(fd).use { renderer -> pageCount = renderer.pageCount } }
            }.onFailure { errorMessage = it.localizedMessage ?: "خواندن فایل ناموفق بود." }
        }
    }

    LaunchedEffect(uri, pageIndex) {
        loading = true
        bitmap = null
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val descriptor = context.contentResolver.openFileDescriptor(uri, "r") ?: error("فایل قابل دسترسی نیست.")
                descriptor.use { fd ->
                    PdfRenderer(fd).use { renderer ->
                        require(pageIndex in 0 until renderer.pageCount) { "شماره صفحه معتبر نیست." }
                        renderer.openPage(pageIndex).use { page ->
                            val targetWidth = 1400
                            val targetHeight = (targetWidth.toFloat() * page.height / page.width).toInt().coerceAtLeast(1)
                            Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888).also { output ->
                                page.render(output, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            }
                        }
                    }
                }
            }
        }
        result.onSuccess { bitmap = it }.onFailure { errorMessage = it.localizedMessage ?: "نمایش صفحه ناموفق بود." }
        loading = false
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("پیش‌نمایش PDF", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            OutlinedButton(onClick = onBack) { Text("بازگشت") }
        }
        Text(fileName, style = MaterialTheme.typography.titleMedium)
        Text("تعداد صفحات: ${if (pageCount > 0) pageCount else "—"}  |  حجم: ${fileSize?.let { formatPdfSize(it) } ?: "نامشخص"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (pageCount > 0) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                OutlinedButton(onClick = { pageIndex = (pageIndex - 1).coerceAtLeast(0) }, enabled = pageIndex > 0 && !loading) { Text("صفحه قبل") }
                Text("صفحه ${pageIndex + 1} از $pageCount", fontWeight = FontWeight.SemiBold)
                OutlinedButton(onClick = { pageIndex = (pageIndex + 1).coerceAtMost(pageCount - 1) }, enabled = pageIndex < pageCount - 1 && !loading) { Text("صفحه بعد") }
            }
        }
        Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.TopCenter) {
            when {
                loading -> CircularProgressIndicator(Modifier.padding(32.dp))
                errorMessage != null -> Text(errorMessage ?: "خطا", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(20.dp))
                bitmap != null -> Image(bitmap!!.asImageBitmap(), contentDescription = "صفحه ${pageIndex + 1}", modifier = Modifier.fillMaxWidth(), contentScale = ContentScale.FillWidth)
                else -> Text("صفحه‌ای برای نمایش وجود ندارد.")
            }
        }
    }
}

private fun formatPdfSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes بایت"
    bytes < 1024 * 1024 -> "${bytes / 1024} کیلوبایت"
    else -> String.format("%.1f مگابایت", bytes / (1024.0 * 1024.0))
}