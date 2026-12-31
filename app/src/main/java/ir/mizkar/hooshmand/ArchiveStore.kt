package ir.mizkar.hooshmand

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ArchivedDocument(val uri: Uri, val name: String)

object ArchiveStore {
    private const val PREFS = "document_archive"
    private const val KEY_URIS = "saved_pdf_uris"
    private const val KEY_MIGRATED = "room_migration_complete"

    private suspend fun migrateLegacy(context: Context, dao: ArchivedDocumentDao) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_MIGRATED, false)) return
        val legacyUris = prefs.getStringSet(KEY_URIS, emptySet()).orEmpty().toList()
        legacyUris.forEach { raw ->
            runCatching {
                val uri = Uri.parse(raw)
                val name = queryName(context, uri) ?: "سند PDF"
                dao.upsert(ArchivedDocumentEntity(raw, name, System.currentTimeMillis()))
            }
        }
        prefs.edit().putBoolean(KEY_MIGRATED, true).apply()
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

    suspend fun add(context: Context, uri: Uri) {
        // Keep the document-provider grant across app restarts whenever the provider supports it.
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val dao = ArchiveDatabase.get(context).documents()
        migrateLegacy(context, dao)
        val name = queryName(context, uri) ?: "سند PDF"
        dao.upsert(ArchivedDocumentEntity(uri.toString(), name, System.currentTimeMillis()))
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
    }
}