package ir.vandad.upgrade.data.repository

import java.io.File
import java.io.InputStream

/** A file copied into app storage. */
data class StoredFile(
    val relativePath: String,
    val sizeBytes: Long,
)

/**
 * Copies picked files into the app's private storage under
 * files/attachments/<noteId>/ so the attachment survives deleting the original file.
 */
class AttachmentStore(private val filesDir: File) {

    fun fileFor(relativePath: String): File = File(filesDir, relativePath)

    fun copyFromStream(noteId: Long, displayName: String, input: InputStream): StoredFile {
        val dir = File(filesDir, "attachments/$noteId")
        dir.mkdirs()

        val baseName = sanitize(displayName)
        val dot = baseName.lastIndexOf('.')
        val stem = if (dot > 0) baseName.substring(0, dot) else baseName
        val extension = if (dot > 0) baseName.substring(dot) else ""

        var target = File(dir, baseName)
        var counter = 1
        while (target.exists()) {
            target = File(dir, "$stem-$counter$extension")
            counter++
        }

        input.use { source ->
            target.outputStream().use { output -> source.copyTo(output) }
        }
        return StoredFile(
            relativePath = "attachments/$noteId/${target.name}",
            sizeBytes = target.length(),
        )
    }

    private fun sanitize(name: String): String {
        val cleaned = name
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), "_")
            .trim()
            .trim('.')
        return cleaned.ifBlank { "file" }.take(120)
    }
}
