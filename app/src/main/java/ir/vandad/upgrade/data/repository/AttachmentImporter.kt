package ir.vandad.upgrade.data.repository

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import ir.vandad.upgrade.data.model.AttachmentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Copies a picked image/file into app storage and stores its attachment record. */
class AttachmentImporter(
    private val context: Context,
    private val store: AttachmentStore,
    private val attachmentRepository: AttachmentRepository,
) {
    suspend fun import(noteId: Long, uri: Uri, type: AttachmentType): Long {
        val resolver = context.contentResolver
        val name = queryDisplayName(resolver, uri)
            ?: uri.lastPathSegment?.substringAfterLast('/')
            ?: if (type == AttachmentType.IMAGE) "image.jpg" else "file"
        val mimeType = resolver.getType(uri)
        val stored = withContext(Dispatchers.IO) {
            val input = resolver.openInputStream(uri)
                ?: error("Cannot open the picked file")
            store.copyFromStream(noteId, name, input)
        }
        return attachmentRepository.addAttachment(
            filePath = stored.relativePath,
            type = type,
            name = name,
            sizeBytes = stored.sizeBytes,
            mimeType = mimeType,
            dailyNoteId = noteId,
        )
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String? = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else {
                null
            }
        }
    }.getOrNull()
}
