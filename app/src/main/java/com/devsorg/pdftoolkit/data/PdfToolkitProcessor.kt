package com.devsorg.pdftoolkit.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object PdfToolkitProcessor {

    private const val RENDER_WIDTH = 1240
    private const val COMPRESSED_WIDTH = 960
    private const val A4_WIDTH = 1240
    private const val A4_HEIGHT = 1754

    fun parsePageSelection(input: String, maxPages: Int): List<Int> {
        if (maxPages <= 0) return emptyList()
        val result = linkedSetOf<Int>()
        val parts = input.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        for (part in parts) {
            if (part.contains("-")) {
                val bounds = part.split("-").map { it.trim().toIntOrNull() }
                if (bounds.size == 2 && bounds[0] != null && bounds[1] != null) {
                    val start = bounds[0]!!.coerceIn(1, maxPages)
                    val end = bounds[1]!!.coerceIn(1, maxPages)
                    val range = if (start <= end) start..end else end..start
                    for (page in range) {
                        result.add(page - 1)
                    }
                }
            } else {
                val single = part.toIntOrNull()
                if (single != null && single in 1..maxPages) {
                    result.add(single - 1)
                }
            }
        }
        return result.toList()
    }

    suspend fun mergePdfs(
        context: Context,
        sourceUris: List<Uri>,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        require(sourceUris.size >= 2) { "Select at least 2 PDFs to merge" }

        val outPdf = PdfDocument()
        var pageNumber = 1
        try {
            for (uri in sourceUris) {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val bitmap = renderPageBitmap(page, RENDER_WIDTH)
                                try {
                                    val info = PdfDocument.PageInfo.Builder(
                                        bitmap.width,
                                        bitmap.height,
                                        pageNumber++
                                    ).create()
                                    val outPage = outPdf.startPage(info)
                                    outPage.canvas.drawColor(Color.WHITE)
                                    outPage.canvas.drawBitmap(bitmap, 0f, 0f, null)
                                    outPdf.finishPage(outPage)
                                } finally {
                                    bitmap.recycle()
                                }
                            }
                        }
                    }
                }
            }
            require(pageNumber > 1) { "No pages found to merge" }
            FileOutputStream(outputFile).use { outPdf.writeTo(it) }
        } finally {
            outPdf.close()
        }
        outputFile
    }

    suspend fun extractPages(
        context: Context,
        sourceUri: Uri,
        pageIndicesZeroBased: List<Int>,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        require(pageIndicesZeroBased.isNotEmpty()) { "Select at least one valid page" }

        val outPdf = PdfDocument()
        try {
            context.contentResolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    var pageNum = 1
                    for (index in pageIndicesZeroBased) {
                        if (index !in 0 until renderer.pageCount) continue
                        renderer.openPage(index).use { page ->
                            val bitmap = renderPageBitmap(page, RENDER_WIDTH)
                            try {
                                val info = PdfDocument.PageInfo.Builder(
                                    bitmap.width,
                                    bitmap.height,
                                    pageNum++
                                ).create()
                                val outPage = outPdf.startPage(info)
                                outPage.canvas.drawColor(Color.WHITE)
                                outPage.canvas.drawBitmap(bitmap, 0f, 0f, null)
                                outPdf.finishPage(outPage)
                            } finally {
                                bitmap.recycle()
                            }
                        }
                    }
                    require(pageNum > 1) { "No valid pages selected" }
                }
            } ?: error("Unable to open PDF")

            FileOutputStream(outputFile).use { outPdf.writeTo(it) }
        } finally {
            outPdf.close()
        }
        outputFile
    }

    suspend fun compressPdf(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        jpegQuality: Int = 60
    ): File = withContext(Dispatchers.IO) {
        val outPdf = PdfDocument()
        try {
            context.contentResolver.openFileDescriptor(sourceUri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    require(renderer.pageCount > 0) { "PDF has no pages" }
                    for (i in 0 until renderer.pageCount) {
                        renderer.openPage(i).use { page ->
                            val rawBitmap = renderPageBitmap(page, COMPRESSED_WIDTH)
                            val compressedBitmap = recompressAsJpeg(rawBitmap, jpegQuality)
                            rawBitmap.recycle()
                            try {
                                val info = PdfDocument.PageInfo.Builder(
                                    compressedBitmap.width,
                                    compressedBitmap.height,
                                    i + 1
                                ).create()
                                val outPage = outPdf.startPage(info)
                                outPage.canvas.drawColor(Color.WHITE)
                                outPage.canvas.drawBitmap(compressedBitmap, 0f, 0f, null)
                                outPdf.finishPage(outPage)
                            } finally {
                                compressedBitmap.recycle()
                            }
                        }
                    }
                }
            } ?: error("Unable to open PDF")

            FileOutputStream(outputFile).use { outPdf.writeTo(it) }
        } finally {
            outPdf.close()
        }
        outputFile
    }

    suspend fun createIdCardPdf(
        context: Context,
        frontImageUri: Uri,
        backImageUri: Uri,
        outputFile: File
    ): File = withContext(Dispatchers.IO) {
        val frontBitmap = decodeImage(context, frontImageUri, 1000, 750)
            ?: error("Unable to read front ID image")
        val backBitmap = decodeImage(context, backImageUri, 1000, 750)
            ?: run {
                frontBitmap.recycle()
                error("Unable to read back ID image")
            }

        val outPdf = PdfDocument()
        try {
            val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH, A4_HEIGHT, 1).create()
            val page = outPdf.startPage(pageInfo)
            val canvas: Canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            val horizontalMargin = 100f
            val verticalPadding = 80f
            val halfHeight = A4_HEIGHT / 2f

            val topBounds = RectF(
                horizontalMargin,
                verticalPadding,
                A4_WIDTH - horizontalMargin,
                halfHeight - verticalPadding / 2f
            )
            val bottomBounds = RectF(
                horizontalMargin,
                halfHeight + verticalPadding / 2f,
                A4_WIDTH - horizontalMargin,
                A4_HEIGHT - verticalPadding
            )

            drawBitmapCenteredInBounds(canvas, frontBitmap, topBounds)
            drawBitmapCenteredInBounds(canvas, backBitmap, bottomBounds)

            val dividerPaint = Paint().apply {
                color = Color.LTGRAY
                strokeWidth = 2f
            }
            canvas.drawLine(
                horizontalMargin,
                halfHeight,
                A4_WIDTH - horizontalMargin,
                halfHeight,
                dividerPaint
            )

            outPdf.finishPage(page)
            FileOutputStream(outputFile).use { outPdf.writeTo(it) }
        } finally {
            frontBitmap.recycle()
            backBitmap.recycle()
            outPdf.close()
        }
        outputFile
    }

    private fun renderPageBitmap(page: PdfRenderer.Page, targetWidth: Int): Bitmap {
        val ratio = page.width.toFloat() / page.height.coerceAtLeast(1)
        val width = targetWidth
        val height = (width / ratio).toInt().coerceIn(200, 2600)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.WHITE)
        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        return bitmap
    }

    private fun recompressAsJpeg(source: Bitmap, quality: Int): Bitmap {
        val stream = ByteArrayOutputStream()
        source.compress(Bitmap.CompressFormat.JPEG, quality, stream)
        val bytes = stream.toByteArray()
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: source
    }

    private fun drawBitmapCenteredInBounds(canvas: Canvas, bitmap: Bitmap, bounds: RectF) {
        val scale = minOf(
            bounds.width() / bitmap.width.coerceAtLeast(1),
            bounds.height() / bitmap.height.coerceAtLeast(1)
        )
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val left = bounds.left + (bounds.width() - drawWidth) / 2f
        val top = bounds.top + (bounds.height() - drawHeight) / 2f
        val dest = RectF(left, top, left + drawWidth, top + drawHeight)
        canvas.drawBitmap(bitmap, null, dest, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun decodeImage(context: Context, uri: Uri, maxW: Int, maxH: Int): Bitmap? {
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
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            }
        }
    }
}

