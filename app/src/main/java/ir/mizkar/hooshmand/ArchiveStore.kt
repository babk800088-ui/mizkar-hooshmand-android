package ir.mizkar.hooshmand

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ArchivedDocument(val uri: Uri, val name: String)

object ArchiveStore {
    private const val PREFS = "document_archive"
    private const val KEY_URIS = "saved_pdf_uris"
    private const val KEY_MIGRATED = "room_migration_complete"

    private fun archiveDir(context: Context): File =
        File(context.filesDir, "document_archive").apply { mkdirs() }

    private fun safeName(value: String): String {
        var name = value.substringAfterLast('/')
        listOf("/", "\\\\", ":", "*", "?", "\\\"", "<", ">", "|").forEach { name = name.replace(it, "_") }
        return name.trim().ifBlank { "سند.pdf" }
    }

    private suspend fun queryName(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else null
            }
        }.getOrNull()
    }

    private suspend fun makeLocalCopy(context: Context, source: Uri, suggestedName: String? = null): Pair<Uri, String> =
        withContext(Dispatchers.IO) {
            val displayName = safeName(suggestedName ?: queryName(context, source) ?: "سند.pdf")
            val base = displayName.substringBeforeLast('.', displayName)
            val ext = displayName.substringAfterLast('.', "pdf").let { if (it == displayName) "pdf" else it }
            val target = File(archiveDir(context), "${base}_${System.currentTimeMillis()}.$ext")
            context.contentResolver.openInputStream(source)?.use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output) }
            } ?: error("خواندن فایل انتخاب‌شده ممکن نیست.")
            val localUri = FileProvider.getUriForFile(context, "${context.packageName}.files", target)
            localUri to displayName
        }

    private suspend fun migrateLegacy(context: Context, dao: ArchivedDocumentDao) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_MIGRATED, false)) return
        val legacyUris = prefs.getStringSet(KEY_URIS, emptySet()).orEmpty().toList()
        legacyUris.forEach { raw ->
            runCatching {
                val source = Uri.parse(raw)
                val (localUri, name) = makeLocalCopy(context, source)
                dao.upsert(ArchivedDocumentEntity(localUri.toString(), name, System.currentTimeMillis()))
            }
        }
        prefs.edit().putBoolean(KEY_MIGRATED, true).apply()
    }

    suspend fun add(context: Context, uri: Uri) {
        val dao = ArchiveDatabase.get(context).documents()
        migrateLegacy(context, dao)
        val (localUri, name) = makeLocalCopy(context, uri)
        dao.upsert(ArchivedDocumentEntity(localUri.toString(), name, System.currentTimeMillis()))
    }

    suspend fun list(context: Context): List<ArchivedDocument> {
        val dao = ArchiveDatabase.get(context).documents()
        migrateLegacy(context, dao)
        return dao.getAll().map { ArchivedDocument(Uri.parse(it.uri), it.name) }
    }

    suspend fun remove(context: Context, uri: Uri) {
        val dao = ArchiveDatabase.get(context).documents()
        migrateLegacy(context, dao)
        dao.delete(uri.toString())
        if (uri.authority == "${context.packageName}.files") {
            runCatching {
                val fileName = uri.lastPathSegment ?: return@runCatching
                val file = File(archiveDir(context), fileName)
                if (file.canonicalPath.startsWith(archiveDir(context).canonicalPath)) file.delete()
            }
        }
    }
}