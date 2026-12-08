package com.devsorg.pdftoolkit.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfGenerator {

    private const val MAX_PAGE_WIDTH = 1240
    private const val MAX_PAGE_HEIGHT = 1754

    fun generateDefaultFileName(prefix: String = "Scan"): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "${prefix}_$timestamp"
    }

    fun uniquePdfFile(directory: File, rawName: String): File {
        directory.mkdirs()
        val sanitized = rawName
            .trim()
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { generateDefaultFileName() }

        var candidate = File(directory, "$sanitized.pdf")
        var index = 1
        while (candidate.exists()) {
            candidate = File(directory, "$sanitized ($index).pdf")
            index++
        }
        return candidate
    }

    suspend fun saveScannedPdf(
        context: Context,
        sourcePdfUri: Uri,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(sourcePdfUri)?.use { input ->
            FileOutputStream(outputFile).use { output ->
                input.copyTo(output)
            }
        } ?: error("Unable to read scanned PDF")
        outputFile
    }

    suspend fun createPdfFromImages(
        context: Context,
        imageUris: List<Uri>,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        require(imageUris.isNotEmpty()) { "At least one image is required" }

        val pdfDocument = PdfDocument()
        try {
            imageUris.forEachIndexed { index, uri ->
                val bitmap = decodeScaledBitmap(context, uri)
                    ?: error("Unable to decode image at index $index")
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(
                        bitmap.width,
                        bitmap.height,
                        index + 1
                    ).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas: Canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    canvas.drawBitmap(bitmap, 0f, 0f, null)
                    pdfDocument.finishPage(page)
                } finally {
                    bitmap.recycle()
                }
            }

            FileOutputStream(outputFile).use { out ->
                pdfDocument.writeTo(out)
            }
        } finally {
            pdfDocument.close()
        }
        outputFile
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val srcWidth = info.size.width.coerceAtLeast(1)
                val srcHeight = info.size.height.coerceAtLeast(1)
                val scale = minOf(
                    MAX_PAGE_WIDTH.toFloat() / srcWidth,
                    MAX_PAGE_HEIGHT.toFloat() / srcHeight,
                    1f
                )
                if (scale < 1f) {
                    decoder.setTargetSize(
                        (srcWidth * scale).toInt().coerceAtLeast(1),
                        (srcHeight * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOptions)
            }
            var sampleSize = 1
            while (
                boundsOptions.outWidth / sampleSize > MAX_PAGE_WIDTH ||
                boundsOptions.outHeight / sampleSize > MAX_PAGE_HEIGHT
            ) {
                sampleSize *= 2
            }
            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOptions)
            }
        }
    }
}

