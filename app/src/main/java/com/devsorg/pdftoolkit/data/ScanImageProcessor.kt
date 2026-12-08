package com.devsorg.pdftoolkit.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

enum class ScanFilter(val label: String) {
    ORIGINAL("Original"),
    ENHANCE("Enhance"),
    MAGIC_COLOR("Magic Color"),
    BW("B&W"),
    GRAYSCALE("Grayscale");

    fun toAndroidColorMatrix(): ColorMatrix {
        return when (this) {
            ORIGINAL -> ColorMatrix()
            ENHANCE -> {
                // Boost contrast and lift shadows slightly for crisp documents
                val contrast = 1.32f
                val translate = (-0.5f * contrast + 0.5f) * 255f + 12f
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            MAGIC_COLOR -> {
                val sat = ColorMatrix().apply { setSaturation(1.35f) }
                val contrast = 1.38f
                val translate = (-0.5f * contrast + 0.5f) * 255f + 14f
                val con = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                sat.postConcat(con)
                sat
            }
            BW -> {
                val gray = ColorMatrix().apply { setSaturation(0f) }
                val contrast = 2.6f
                val translate = (-0.5f * contrast + 0.5f) * 255f + 22f
                val threshold = ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, translate,
                        0f, contrast, 0f, 0f, translate,
                        0f, 0f, contrast, 0f, translate,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
                gray.postConcat(threshold)
                gray
            }
            GRAYSCALE -> ColorMatrix().apply { setSaturation(0f) }
        }
    }
}

@Immutable
data class ScanPageDraft(
    val id: String,
    val imageUri: Uri,
    val filter: ScanFilter = ScanFilter.ENHANCE,
    val rotationDegrees: Int = 0
)

object ScanImageProcessor {

    private const val MAX_PREVIEW_DIM = 1600
    private const val MAX_PDF_WIDTH = 1240
    private const val MAX_PDF_HEIGHT = 1754

    suspend fun prepareGalleryImagesWithAutoEdge(
        context: Context,
        uris: List<Uri>
    ): List<ScanPageDraft> = withContext(Dispatchers.IO) {
        val workDir = File(context.cacheDir, "scan_pages").apply { mkdirs() }
        uris.mapIndexed { index, uri ->
            val preparedUri = autoDetectAndCropDocument(context, uri, workDir, index)
            ScanPageDraft(
                id = "${System.nanoTime()}_$index",
                imageUri = preparedUri,
                filter = ScanFilter.ENHANCE
            )
        }
    }

    suspend fun prepareCameraPages(
        uris: List<Uri>
    ): List<ScanPageDraft> = withContext(Dispatchers.IO) {
        uris.mapIndexed { index, uri ->
            ScanPageDraft(
                id = "${System.nanoTime()}_cam_$index",
                imageUri = uri,
                filter = ScanFilter.ENHANCE
            )
        }
    }

    private fun autoDetectAndCropDocument(
        context: Context,
        sourceUri: Uri,
        outputDir: File,
        index: Int
    ): Uri {
        val bitmap = decodeScaledBitmap(context, sourceUri, MAX_PREVIEW_DIM, MAX_PREVIEW_DIM)
            ?: return sourceUri
        val cropped = try {
            val bounds = detectDocumentBounds(bitmap)
            if (bounds != null &&
                bounds.width() >= bitmap.width * 0.4f &&
                bounds.height() >= bitmap.height * 0.4f &&
                (bounds.width() < bitmap.width * 0.96f || bounds.height() < bitmap.height * 0.96f)
            ) {
                Bitmap.createBitmap(
                    bitmap,
                    bounds.left,
                    bounds.top,
                    bounds.width(),
                    bounds.height()
                )
            } else {
                bitmap
            }
        } catch (_: Throwable) {
            bitmap
        }

        return try {
            val outFile = File(outputDir, "edge_${System.currentTimeMillis()}_$index.jpg")
            FileOutputStream(outFile).use { out ->
                cropped.compress(Bitmap.CompressFormat.JPEG, 92, out)
            }
            Uri.fromFile(outFile)
        } finally {
            if (cropped !== bitmap) cropped.recycle()
            bitmap.recycle()
        }
    }

    /**
     * Fast edge-energy bounding box detector that trims uniform outer backgrounds
     * around a document page without over-cropping.
     */
    private fun detectDocumentBounds(bitmap: Bitmap): Rect? {
        val targetW = 160
        val scale = targetW.toFloat() / bitmap.width.coerceAtLeast(1)
        val targetH = (bitmap.height * scale).toInt().coerceAtLeast(40)
        val small = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        try {
            val pixels = IntArray(targetW * targetH)
            small.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)

            fun lum(px: Int): Int {
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                return (r * 299 + g * 587 + b * 114) / 1000
            }

            // Sample outer border median luminance
            var borderSum = 0L
            var borderCount = 0
            for (x in 0 until targetW) {
                borderSum += lum(pixels[x])
                borderSum += lum(pixels[(targetH - 1) * targetW + x])
                borderCount += 2
            }
            for (y in 0 until targetH) {
                borderSum += lum(pixels[y * targetW])
                borderSum += lum(pixels[y * targetW + (targetW - 1)])
                borderCount += 2
            }
            val borderMean = (borderSum / borderCount.coerceAtLeast(1)).toInt()

            var minX = targetW
            var maxX = 0
            var minY = targetH
            var maxY = 0
            var activePixels = 0

            for (y in 1 until targetH - 1) {
                val rowOffset = y * targetW
                for (x in 1 until targetW - 1) {
                    val center = lum(pixels[rowOffset + x])
                    val gx = abs(center - lum(pixels[rowOffset + x - 1]))
                    val gy = abs(center - lum(pixels[rowOffset - targetW + x]))
                    val diffFromBorder = abs(center - borderMean)
                    if (gx + gy > 26 || diffFromBorder > 28) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                        activePixels++
                    }
                }
            }

            if (activePixels < 50 || maxX <= minX || maxY <= minY) return null

            val pad = 4
            val left = ((minX - pad).coerceAtLeast(0) / scale).toInt().coerceIn(0, bitmap.width - 1)
            val top = ((minY - pad).coerceAtLeast(0) / scale).toInt().coerceIn(0, bitmap.height - 1)
            val right = ((maxX + pad).coerceAtMost(targetW) / scale).toInt().coerceIn(left + 1, bitmap.width)
            val bottom = ((maxY + pad).coerceAtMost(targetH) / scale).toInt().coerceIn(top + 1, bitmap.height)
            return Rect(left, top, right, bottom)
        } finally {
            small.recycle()
        }
    }

    suspend fun createPdfFromPages(
        context: Context,
        pages: List<ScanPageDraft>,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "At least one page is required" }

        val pdfDocument = PdfDocument()
        try {
            pages.forEachIndexed { index, draft ->
                val rendered = renderFilteredBitmap(
                    context = context,
                    draft = draft,
                    maxWidth = MAX_PDF_WIDTH,
                    maxHeight = MAX_PDF_HEIGHT
                ) ?: error("Unable to read page ${index + 1}")
                try {
                    val pageInfo = PdfDocument.PageInfo.Builder(
                        rendered.width,
                        rendered.height,
                        index + 1
                    ).create()
                    val page = pdfDocument.startPage(pageInfo)
                    page.canvas.drawColor(Color.WHITE)
                    page.canvas.drawBitmap(rendered, 0f, 0f, null)
                    pdfDocument.finishPage(page)
                } finally {
                    rendered.recycle()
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

    suspend fun savePagesAsImages(
        context: Context,
        pages: List<ScanPageDraft>,
        baseName: String
    ): Int = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "At least one page is required" }
        val cleanBase = baseName
            .trim()
            .removeSuffix(".pdf")
            .removeSuffix(".PDF")
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
            .ifBlank { PdfGenerator.generateDefaultFileName("Scan") }

        var savedCount = 0
        pages.forEachIndexed { index, draft ->
            val rendered = renderFilteredBitmap(
                context = context,
                draft = draft,
                maxWidth = MAX_PREVIEW_DIM,
                maxHeight = MAX_PREVIEW_DIM
            ) ?: return@forEachIndexed
            try {
                val fileName = if (pages.size == 1) {
                    "$cleanBase.jpg"
                } else {
                    "${cleanBase}_page_${index + 1}.jpg"
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values = ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/PDF-616"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                    val uri = context.contentResolver.insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        values
                    ) ?: return@forEachIndexed
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        rendered.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                } else {
                    @Suppress("DEPRECATION")
                    val picturesDir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                        "PDF-616"
                    ).apply { mkdirs() }
                    val outFile = File(picturesDir, fileName)
                    FileOutputStream(outFile).use { out ->
                        rendered.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                }
                savedCount++
            } finally {
                rendered.recycle()
            }
        }
        savedCount
    }

    private fun renderFilteredBitmap(
        context: Context,
        draft: ScanPageDraft,
        maxWidth: Int,
        maxHeight: Int
    ): Bitmap? {
        val raw = decodeScaledBitmap(context, draft.imageUri, maxWidth, maxHeight) ?: return null
        val rotated = if (draft.rotationDegrees % 360 != 0) {
            val matrix = Matrix().apply { postRotate(draft.rotationDegrees.toFloat()) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        if (draft.filter == ScanFilter.ORIGINAL) {
            return rotated
        }

        val filtered = Bitmap.createBitmap(rotated.width, rotated.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(filtered)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(draft.filter.toAndroidColorMatrix())
        }
        canvas.drawBitmap(rotated, 0f, 0f, paint)
        rotated.recycle()
        return filtered
    }

    private fun decodeScaledBitmap(
        context: Context,
        uri: Uri,
        maxW: Int,
        maxH: Int
    ): Bitmap? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width.coerceAtLeast(1)
                val h = info.size.height.coerceAtLeast(1)
                val scale = minOf(maxW.toFloat() / w, maxH.toFloat() / h, 1f)
                if (scale < 1f) {
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        } else {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            var sample = 1
            while (opts.outWidth / sample > maxW || opts.outHeight / sample > maxH) {
                sample *= 2
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(
                    it,
                    null,
                    BitmapFactory.Options().apply { inSampleSize = sample }
                )
            }
        }
    }
}

