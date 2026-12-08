package com.devsorg.pdftoolkit.ui.tools

import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.devsorg.pdftoolkit.data.PdfGenerator
import com.devsorg.pdftoolkit.model.PdfDocumentItem

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MergePdfsDialog(
    documents: List<PdfDocumentItem>,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirmMerge: (List<PdfDocumentItem>, String) -> Unit
) {
    val selectedIds = remember { mutableStateListOf<String>() }
    var outputName by remember { mutableStateOf(PdfGenerator.generateDefaultFileName("Merged")) }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text("Merge PDFs") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Select 2 or more PDFs (${selectedIds.size} selected)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 240.dp)
                ) {
                    items(documents, key = { it.id }) { doc ->
                        val checked = selectedIds.contains(doc.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isProcessing) {
                                    if (checked) selectedIds.remove(doc.id) else selectedIds.add(doc.id)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    if (isChecked) selectedIds.add(doc.id) else selectedIds.remove(doc.id)
                                },
                                enabled = !isProcessing
                            )
                            Text(
                                text = doc.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = outputName,
                    onValueChange = { outputName = it },
                    label = { Text("Output name") },
                    suffix = { Text(".pdf") },
                    singleLine = true,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isProcessing) ProcessingIndicatorRow("Merging PDFs...")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ordered = selectedIds.mapNotNull { id -> documents.find { it.id == id } }
                    onConfirmMerge(ordered, outputName)
                },
                enabled = !isProcessing && selectedIds.size >= 2 && outputName.isNotBlank()
            ) {
                Text("Merge")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isProcessing) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SplitPdfDialog(
    documents: List<PdfDocumentItem>,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirmSplit: (PdfDocumentItem, String, String) -> Unit
) {
    var selectedDoc by remember { mutableStateOf(documents.firstOrNull()) }
    var pageRange by remember { mutableStateOf("1") }
    var outputName by remember { mutableStateOf(PdfGenerator.generateDefaultFileName("Split")) }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text("Split / Extract Pages") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp)
                ) {
                    items(documents, key = { it.id }) { doc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isProcessing) { selectedDoc = doc }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedDoc?.id == doc.id,
                                onClick = { selectedDoc = doc },
                                enabled = !isProcessing
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${doc.pageCount} pages",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = pageRange,
                    onValueChange = { pageRange = it },
                    label = { Text("Pages (e.g. 1-3, 5)") },
                    singleLine = true,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = outputName,
                    onValueChange = { outputName = it },
                    label = { Text("Output name") },
                    suffix = { Text(".pdf") },
                    singleLine = true,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isProcessing) ProcessingIndicatorRow("Extracting pages...")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedDoc?.let { onConfirmSplit(it, pageRange, outputName) }
                },
                enabled = !isProcessing && selectedDoc != null && pageRange.isNotBlank() && outputName.isNotBlank()
            ) {
                Text("Extract")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isProcessing) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CompressPdfDialog(
    documents: List<PdfDocumentItem>,
    isProcessing: Boolean,
    onDismiss: () -> Unit,
    onConfirmCompress: (PdfDocumentItem, String) -> Unit
) {
    val context = LocalContext.current
    var selectedDoc by remember { mutableStateOf(documents.firstOrNull()) }
    var outputName by remember {
        mutableStateOf(
            documents.firstOrNull()?.let { "${it.title}_Compressed" }
                ?: PdfGenerator.generateDefaultFileName("Compressed")
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text("Compress PDF") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                ) {
                    items(documents, key = { it.id }) { doc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isProcessing) {
                                    selectedDoc = doc
                                    outputName = "${doc.title}_Compressed"
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedDoc?.id == doc.id,
                                onClick = {
                                    selectedDoc = doc
                                    outputName = "${doc.title}_Compressed"
                                },
                                enabled = !isProcessing
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = doc.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = Formatter.formatShortFileSize(context, doc.sizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = outputName,
                    onValueChange = { outputName = it },
                    label = { Text("Output name") },
                    suffix = { Text(".pdf") },
                    singleLine = true,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isProcessing) ProcessingIndicatorRow("Compressing PDF...")
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    selectedDoc?.let { onConfirmCompress(it, outputName) }
                },
                enabled = !isProcessing && selectedDoc != null && outputName.isNotBlank()
            ) {
                Text("Compress")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isProcessing) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IdCardPdfDialog(
    frontUri: Uri?,
    backUri: Uri?,
    isProcessing: Boolean,
    onPickFront: () -> Unit,
    onPickBack: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmCreate: (String) -> Unit
) {
    var outputName by remember { mutableStateOf(PdfGenerator.generateDefaultFileName("ID_Card")) }

    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        title = { Text("ID Card (2-Sided)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Select front and back photos to combine onto one A4 page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onPickFront,
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (frontUri == null) "Select Front Side" else "Front Side Selected ✓")
                }
                OutlinedButton(
                    onClick = onPickBack,
                    enabled = !isProcessing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (backUri == null) "Select Back Side" else "Back Side Selected ✓")
                }
                OutlinedTextField(
                    value = outputName,
                    onValueChange = { outputName = it },
                    label = { Text("Document name") },
                    suffix = { Text(".pdf") },
                    singleLine = true,
                    enabled = !isProcessing,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (isProcessing) ProcessingIndicatorRow("Creating ID Card PDF...")
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmCreate(outputName) },
                enabled = !isProcessing && frontUri != null && backUri != null && outputName.isNotBlank()
            ) {
                Text("Create PDF")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isProcessing) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProcessingIndicatorRow(message: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LoadingIndicator()
        Text(text = message, style = MaterialTheme.typography.bodyMedium)
    }
}

