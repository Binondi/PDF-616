package com.devsorg.pdftoolkit.data

import android.content.Context
import androidx.compose.runtime.Immutable
import com.devsorg.pdftoolkit.model.PdfDocumentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest

@Immutable
data class DuplicateGroup(
    val hash: String,
    val sizeBytes: Long,
    val documents: List<PdfDocumentItem>
) {
    val keepDocument: PdfDocumentItem
        get() = documents.first()

    val extraCopies: List<PdfDocumentItem>
        get() = documents.drop(1)

    val reclaimableBytes: Long
        get() = sizeBytes * extraCopies.size
}

object DuplicatePdfDetector {

    /**
     * Finds exact duplicate PDFs in two fast stages:
     * 1. Group by exact file size (skips unique sizes without reading bytes).
     * 2. Stream SHA-256 content hash for size-matched candidates.
     */
    suspend fun findDuplicates(
        context: Context,
        documents: List<PdfDocumentItem>
    ): List<DuplicateGroup> = withContext(Dispatchers.IO) {
        val sizeGroups = documents
            .filter { it.sizeBytes > 0L }
            .groupBy { it.sizeBytes }
            .values
            .filter { it.size >= 2 }

        if (sizeGroups.isEmpty()) return@withContext emptyList()

        val duplicateGroups = mutableListOf<DuplicateGroup>()

        for (candidates in sizeGroups) {
            val byHash = mutableMapOf<String, MutableList<PdfDocumentItem>>()
            for (doc in candidates) {
                val hash = computeSha256(context, doc) ?: continue
                byHash.getOrPut(hash) { mutableListOf() }.add(doc)
            }

            for ((hash, docs) in byHash) {
                if (docs.size >= 2) {
                    val ordered = docs.sortedWith(
                        compareByDescending<PdfDocumentItem> { it.localFilePath != null }
                            .thenBy { it.title.contains(Regex("\\(\\d+\\)$")) }
                            .thenBy { it.lastModified }
                    )
                    duplicateGroups.add(
                        DuplicateGroup(
                            hash = hash,
                            sizeBytes = ordered.first().sizeBytes,
                            documents = ordered
                        )
                    )
                }
            }
        }

        duplicateGroups.sortedByDescending { it.reclaimableBytes }
    }

    private fun computeSha256(context: Context, doc: PdfDocumentItem): String? {
        return runCatching {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(16 * 1024)
            context.contentResolver.openInputStream(doc.uri)?.use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            } ?: return null
            digest.digest().joinToString("") { "%02x".format(it) }
        }.getOrNull()
    }
}

