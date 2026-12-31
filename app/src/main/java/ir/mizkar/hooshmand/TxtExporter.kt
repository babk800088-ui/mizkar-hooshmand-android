package ir.mizkar.hooshmand

import android.content.ContentResolver
import android.net.Uri

object TxtExporter {
    fun write(resolver: ContentResolver, destination: Uri, text: String) {
        val output = resolver.openOutputStream(destination) ?: error("امکان ساخت فایل متنی وجود ندارد.")
        output.use { stream ->
            stream.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            stream.write(text.toByteArray(Charsets.UTF_8))
            stream.flush()
        }
    }
}