package com.dogear.app.util

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Zero-dependency Storage Access Framework (SAF) helper for writing a single rolling
 * `dogear-auto-backup.json` file to any user-selected folder that survives app uninstall.
 */
object LocalAutoBackupHelper {
    const val AUTO_BACKUP_FILE_NAME = "dogear-auto-backup.json"

    fun formatFolderDisplayName(treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        if (!docId.isNullOrBlank()) {
            val cleaned = when {
                docId.startsWith("primary:") -> docId.removePrefix("primary:")
                docId.contains(':') -> docId.substringAfter(':')
                else -> docId
            }.trim('/')
            if (cleaned.isNotEmpty()) return cleaned
        }
        return treeUri.lastPathSegment?.substringAfterLast(':')?.ifBlank { null } ?: "Selected folder"
    }

    fun hasPersistedWritePermission(context: Context, treeUri: Uri): Boolean {
        return context.contentResolver.persistedUriPermissions.any {
            it.uri == treeUri && it.isWritePermission
        }
    }

    suspend fun writeBackupToTreeUri(
        context: Context,
        treeUri: Uri,
        jsonText: String,
        fileName: String = AUTO_BACKUP_FILE_NAME
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            if (!hasPersistedWritePermission(context, treeUri)) {
                throw SecurityException("Folder write permission was revoked. Please choose the backup folder again.")
            }

            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, treeDocId)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)

            var existingDocUri: Uri? = null
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) else null
                    if (!docId.isNullOrBlank() && (name == fileName || name == "$fileName.json")) {
                        existingDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        break
                    }
                }
            }

            val targetUri = existingDocUri
                ?: DocumentsContract.createDocument(resolver, parentDocUri, "application/json", fileName)
                ?: error("Could not create backup file in selected folder")

            val bytes = jsonText.toByteArray(Charsets.UTF_8)
            val stream = runCatching { resolver.openOutputStream(targetUri, "wt") }.getOrNull()
                ?: resolver.openOutputStream(targetUri, "w")
                ?: error("Could not open backup file for writing")

            stream.use { out ->
                out.write(bytes)
                out.flush()
            }
            targetUri
        }
    }
}
