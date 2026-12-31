package ir.mizkar.hooshmand

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns

data class ArchivedDocument(val uri: Uri, val name: String)

object ArchiveStore {
    private const val PREFS = "document_archive"
    private const val KEY_URIS = "saved_pdf_uris"

    fun add(context: Context, uri: Uri) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY_URIS, emptySet()).orEmpty().toMutableSet()
        saved.add(uri.toString())
        prefs.edit().putStringSet(KEY_URIS, saved).apply()
    }

    fun list(context: Context): List<ArchivedDocument> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_URIS, emptySet()).orEmpty().mapNotNull { raw ->
            runCatching {
                val uri = Uri.parse(raw)
                var name: String? = null
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) name = cursor.getString(index)
                    }
                }
                ArchivedDocument(uri, name ?: "سند PDF")
            }.getOrNull()
        }.sortedBy { it.name.lowercase() }
    }

    fun remove(context: Context, uri: Uri) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY_URIS, emptySet()).orEmpty().toMutableSet()
        saved.remove(uri.toString())
        prefs.edit().putStringSet(KEY_URIS, saved).apply()
    }
}