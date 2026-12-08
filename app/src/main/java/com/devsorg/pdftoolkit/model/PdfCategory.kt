package com.devsorg.pdftoolkit.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

enum class PdfCategory(
    val label: String,
    val icon: ImageVector
) {
    ALL("All", Icons.Rounded.Folder),
    SCANS("My Scans", Icons.Rounded.DocumentScanner),
    BILLS("Bills & Receipts", Icons.AutoMirrored.Rounded.ReceiptLong),
    TICKETS("Tickets & Travel", Icons.Rounded.ConfirmationNumber),
    IDS("IDs & Official", Icons.Rounded.Badge),
    STUDY("Study & Notes", Icons.Rounded.School),
    WORK("Work", Icons.Rounded.Work),
    OTHER("Other", Icons.Rounded.Description)
}

