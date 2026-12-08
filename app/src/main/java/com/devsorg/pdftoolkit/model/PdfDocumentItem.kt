package com.devsorg.pdftoolkit.model

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class PdfDocumentItem(
    val id: String,
    val title: String,
    val uri: Uri,
    val sizeBytes: Long,
    val pageCount: Int,
    val lastModified: Long,
    val category: PdfCategory,
    val sourceLabel: String,
    val thumbnailPath: String? = null,
    val localFilePath: String? = null
)

