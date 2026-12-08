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
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class ScanFilter(val label: String) {
    ORIGINAL("Original"),
    ENHANCE("Vivid Clean"),
    MAGIC_COLOR("Magic Color"),
    BW("B&W"),
    GRAYSCALE("Grayscale")
}

@Immutable
data class NormalizedPoint(
    val x: Float,
    val y: Float
)

@Immutable
data class DocumentQuad(
    val topLeft: NormalizedPoint = NormalizedPoint(0f, 0f),
    val topRight: NormalizedPoint = NormalizedPoint(1f, 0f),
    val bottomRight: NormalizedPoint = NormalizedPoint(1f, 1f),
    val bottomLeft: NormalizedPoint = NormalizedPoint(0f, 1f)
) {
    val isFullImage: Boolean
        get() = topLeft.x <= 0.01f && topLeft.y <= 0.01f &&
            topRight.x >= 0.99f && topRight.y <= 0.01f &&
            bottomRight.x >= 0.99f && bottomRight.y >= 0.99f &&
            bottomLeft.x <= 0.01f && bottomLeft.y >= 0.99f
}

@Immutable
data class ScanFilterAdjustments(
    val brightness: Float = 0f,
    val contrast: Float = 1.0f,
    val sharpness: Float = 0.58f,
    val cleanLevel: Float = 0.5f
) {
    companion object {
        fun defaultsFor(filter: ScanFilter): ScanFilterAdjustments = when (filter) {
            ScanFilter.ORIGINAL -> ScanFilterAdjustments(
                brightness = 0f,
                contrast = 1.0f,
                sharpness = 0f,
                cleanLevel = 0.5f
            )
            ScanFilter.ENHANCE -> ScanFilterAdjustments(
                brightness = -0.30f,
                contrast = 1.46f,
                sharpness = 1.10f,
                cleanLevel = 0.0f
            )
            ScanFilter.MAGIC_COLOR -> ScanFilterAdjustments(
                brightness = 0f,
                contrast = 1.05f,
                sharpness = 0.58f,
                cleanLevel = 0.5f
            )
            ScanFilter.BW -> ScanFilterAdjustments(
                brightness = 0f,
                contrast = 1.0f,
                sharpness = 0.42f,
                cleanLevel = 0.5f
            )
            ScanFilter.GRAYSCALE -> ScanFilterAdjustments(
                brightness = 0f,
                contrast = 1.0f,
                sharpness = 0.2f,
                cleanLevel = 0.5f
            )
        }
    }
}

@Immutable
data class ScanPageDraft(
    val id: String,
    val imageUri: Uri,
    val filter: ScanFilter = ScanFilter.ENHANCE,
    val adjustments: ScanFilterAdjustments = ScanFilterAdjustments.defaultsFor(ScanFilter.ENHANCE),
    val rotationDegrees: Int = 0,
    val quad: DocumentQuad = DocumentQuad()
)

object ScanImageProcessor {

    private const val MAX_PREVIEW_DIM = 2400
    private const val MAX_PDF_WIDTH = 1654
    private const val MAX_PDF_HEIGHT = 2339

    suspend fun preparePagesWithAutoEdge(
        context: Context,
        uris: List<Uri>,
        prefix: String = "scan",
        defaultFilter: ScanFilter = ScanFilter.ENHANCE,
        defaultAdjustments: ScanFilterAdjustments = ScanFilterAdjustments.defaultsFor(defaultFilter)
    ): List<ScanPageDraft> = withContext(Dispatchers.IO) {
        val workDir = File(context.cacheDir, "scan_pages").apply { mkdirs() }
        uris.mapIndexed { index, uri ->
            val (preparedUri, detectedQuad) = prepareHighResPage(context, uri, workDir, "${prefix}_$index")
            ScanPageDraft(
                id = "${System.nanoTime()}_${prefix}_$index",
                imageUri = preparedUri,
                filter = defaultFilter,
                adjustments = defaultAdjustments,
                quad = detectedQuad
            )
        }
    }

    private fun prepareHighResPage(
        context: Context,
        sourceUri: Uri,
        outputDir: File,
        tag: String
    ): Pair<Uri, DocumentQuad> {
        val bitmap = decodeScaledBitmap(context, sourceUri, MAX_PREVIEW_DIM, MAX_PREVIEW_DIM)
            ?: return sourceUri to DocumentQuad()
        return try {
            val detected = OpenCvDocumentEngine.detectQuadFromBitmap(bitmap) ?: DocumentQuad()
            val outFile = File(outputDir, "${tag}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            Uri.fromFile(outFile) to detected
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Detects the 4 corners of a document sheet by:
     * 1. Sampling the center paper color & luminance.
     * 2. Running a connected-component BFS flood from the center over pixels matching the paper tone
     *    (ignoring patterned backgrounds like bedsheets/tables outside the sheet).
     * 3. Extracting the 4 extreme quadrilateral corners (TL, TR, BR, BL) from the paper mask.
     */
    private fun detectDocumentQuad(bitmap: Bitmap): DocumentQuad? {
        val w = 160
        val scale = w.toFloat() / bitmap.width.coerceAtLeast(1)
        val h = (bitmap.height * scale).toInt().coerceAtLeast(60)
        val small = Bitmap.createScaledBitmap(bitmap, w, h, true)
        try {
            val pixels = IntArray(w * h)
            small.getPixels(pixels, 0, w, 0, 0, w, h)

            // Sample center 24% region to estimate paper color
            var sumR = 0L
            var sumG = 0L
            var sumB = 0L
            var count = 0
            val cx0 = (w * 0.38f).toInt()
            val cx1 = (w * 0.62f).toInt()
            val cy0 = (h * 0.38f).toInt()
            val cy1 = (h * 0.62f).toInt()
            for (y in cy0 until cy1) {
                for (x in cx0 until cx1) {
                    val px = pixels[y * w + x]
                    val r = (px shr 16) and 0xFF
                    val g = (px shr 8) and 0xFF
                    val b = px and 0xFF
                    // Ignore dark text ink pixels when estimating paper color
                    if (r + g + b > 240) {
                        sumR += r
                        sumG += g
                        sumB += b
                        count++
                    }
                }
            }
            if (count < 20) return null
            val refR = (sumR / count).toInt()
            val refG = (sumG / count).toInt()
            val refB = (sumB / count).toInt()

            // Build paper mask: close in color to paper OR dark text surrounded by paper
            val isPaper = BooleanArray(w * h)
            for (i in pixels.indices) {
                val px = pixels[i]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val dist = abs(r - refR) + abs(g - refG) + abs(b - refB)
                val maxCh = maxOf(r, g, b)
                val minCh = minOf(r, g, b)
                val sat = maxCh - minCh
                // Paper pixels are close to ref color and relatively low saturation
                isPaper[i] = dist < 135 && sat < 65
            }

            // Dilate slightly (1px) so text lines inside the page don't block flood-fill
            val filled = BooleanArray(w * h)
            for (y in 1 until h - 1) {
                for (x in 1 until w - 1) {
                    val idx = y * w + x
                    filled[idx] = isPaper[idx] || isPaper[idx - 1] || isPaper[idx + 1] ||
                        isPaper[idx - w] || isPaper[idx + w]
                }
            }

            // BFS flood-fill from center
            val visited = BooleanArray(w * h)
            val queue = IntArray(w * h)
            var head = 0
            var tail = 0
            val startIdx = (h / 2) * w + (w / 2)
            if (!filled[startIdx]) return null
            visited[startIdx] = true
            queue[tail++] = startIdx

            var minSum = Int.MAX_VALUE
            var maxSum = Int.MIN_VALUE
            var minDiff = Int.MAX_VALUE
            var maxDiff = Int.MIN_VALUE
            var tlX = 0; var tlY = 0
            var trX = w - 1; var trY = 0
            var blX = 0; var blY = h - 1
            var brX = w - 1; var brY = h - 1
            var regionPixels = 0

            while (head < tail) {
                val curr = queue[head++]
                val x = curr % w
                val y = curr / w
                regionPixels++

                val sum = x + y
                val diff = x - y
                if (sum < minSum) { minSum = sum; tlX = x; tlY = y }
                if (sum > maxSum) { maxSum = sum; brX = x; brY = y }
                if (diff > maxDiff) { maxDiff = diff; trX = x; trY = y }
                if (diff < minDiff) { minDiff = diff; blX = x; blY = y }

                val neighbors = intArrayOf(curr - 1, curr + 1, curr - w, curr + w)
                for (n in neighbors) {
                    if (n in 0 until (w * h)) {
                        val nx = n % w
                        if (abs(nx - x) <= 1 && filled[n] && !visited[n]) {
                            visited[n] = true
                            queue[tail++] = n
                        }
                    }
                }
            }

            if (regionPixels < (w * h * 0.15f)) return null

            return DocumentQuad(
                topLeft = NormalizedPoint((tlX.toFloat() / w).coerceIn(0f, 0.9f), (tlY.toFloat() / h).coerceIn(0f, 0.9f)),
                topRight = NormalizedPoint((trX.toFloat() / w).coerceIn(0.1f, 1f), (trY.toFloat() / h).coerceIn(0f, 0.9f)),
                bottomRight = NormalizedPoint((brX.toFloat() / w).coerceIn(0.1f, 1f), (brY.toFloat() / h).coerceIn(0.1f, 1f)),
                bottomLeft = NormalizedPoint((blX.toFloat() / w).coerceIn(0f, 0.9f), (blY.toFloat() / h).coerceIn(0.1f, 1f))
            )
        } finally {
            small.recycle()
        }
    }

    suspend fun renderPreviewBitmap(
        context: Context,
        draft: ScanPageDraft,
        maxDim: Int = 1000
    ): Bitmap? = withContext(Dispatchers.IO) {
        renderFilteredBitmap(context, draft, maxDim, maxDim)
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

        // 1. 4-Corner Perspective Warp (Matrix.setPolyToPoly)
        val warped = if (!draft.quad.isFullImage) {
            perspectiveWarpQuad(raw, draft.quad).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        // 2. Rotation
        val rotated = if (draft.rotationDegrees % 360 != 0) {
            val matrix = Matrix().apply { postRotate(draft.rotationDegrees.toFloat()) }
            Bitmap.createBitmap(warped, 0, 0, warped.width, warped.height, matrix, true).also {
                if (it !== warped) warped.recycle()
            }
        } else {
            warped
        }

        // 3. Document Enhancement Filter
        val filtered = when (draft.filter) {
            ScanFilter.ORIGINAL -> rotated
            ScanFilter.ENHANCE -> applyDocumentEnhance(
                source = rotated,
                boostSaturation = false,
                bwOnly = false,
                cleanLevel = draft.adjustments.cleanLevel
            )
            ScanFilter.MAGIC_COLOR -> applyDocumentEnhance(
                source = rotated,
                boostSaturation = true,
                bwOnly = false,
                cleanLevel = draft.adjustments.cleanLevel
            )
            ScanFilter.BW -> applyDocumentEnhance(
                source = rotated,
                boostSaturation = false,
                bwOnly = true,
                cleanLevel = draft.adjustments.cleanLevel
            )
            ScanFilter.GRAYSCALE -> applyGrayscale(rotated)
        }

        // 4. User Brightness & Contrast Adjustments
        val toned = applyBrightnessContrast(
            source = filtered,
            brightness = draft.adjustments.brightness,
            contrast = draft.adjustments.contrast
        )

        // 5. User Sharpness Adjustment
        return if (draft.adjustments.sharpness > 0.02f) {
            applySharpen(toned, strength = draft.adjustments.sharpness)
        } else {
            toned
        }
    }

    private fun perspectiveWarpQuad(source: Bitmap, quad: DocumentQuad): Bitmap {
        OpenCvDocumentEngine.perspectiveWarpQuad(source, quad)?.let { return it }

        val sw = source.width.toFloat()
        val sh = source.height.toFloat()

        val tlX = quad.topLeft.x * sw
        val tlY = quad.topLeft.y * sh
        val trX = quad.topRight.x * sw
        val trY = quad.topRight.y * sh
        val brX = quad.bottomRight.x * sw
        val brY = quad.bottomRight.y * sh
        val blX = quad.bottomLeft.x * sw
        val blY = quad.bottomLeft.y * sh

        val topW = hypot((trX - tlX).toDouble(), (trY - tlY).toDouble())
        val botW = hypot((brX - blX).toDouble(), (brY - blY).toDouble())
        val leftH = hypot((blX - tlX).toDouble(), (blY - tlY).toDouble())
        val rightH = hypot((brX - trX).toDouble(), (brY - trY).toDouble())

        val maxW = source.width.coerceAtLeast(1)
        val maxH = source.height.coerceAtLeast(1)
        val minW = 16.coerceAtMost(maxW)
        val minH = 16.coerceAtMost(maxH)
        val dstW = maxOf(topW, botW).roundToInt().coerceIn(minW, maxW)
        val dstH = maxOf(leftH, rightH).roundToInt().coerceIn(minH, maxH)

        val srcPts = floatArrayOf(tlX, tlY, trX, trY, brX, brY, blX, blY)
        val dstPts = floatArrayOf(
            0f, 0f,
            dstW.toFloat(), 0f,
            dstW.toFloat(), dstH.toFloat(),
            0f, dstH.toFloat()
        )

        val matrix = Matrix()
        val ok = matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)
        if (!ok) return source

        val output = Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        canvas.drawColor(Color.WHITE)
        canvas.drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return output
    }

    /**
     * Adobe-Scan-style illumination normalization:
     * Removes shadows/lighting casts and snaps light paper to crisp #FFFFFF white
     * while keeping text and logos sharp.
     */
    private fun applyDocumentEnhance(
        source: Bitmap,
        boostSaturation: Boolean,
        bwOnly: Boolean,
        cleanLevel: Float
    ): Bitmap {
        if (bwOnly) {
            OpenCvDocumentEngine.applyBwDocument(source, cleanLevel)?.let { return it }
        } else {
            OpenCvDocumentEngine.applyVividClean(
                source = source,
                cleanLevel = cleanLevel,
                boostSaturation = boostSaturation
            )?.let { return it }
        }

        val w = source.width
        val h = source.height

        val bgW = (w / 18).coerceIn(16, 80)
        val bgH = (h / 18).coerceIn(16, 80)
        val smallBg = Bitmap.createScaledBitmap(source, bgW, bgH, true)
        val blurredSmall = boxBlur(smallBg, radius = 2)
        smallBg.recycle()
        val bgFull = Bitmap.createScaledBitmap(blurredSmall, w, h, true)
        blurredSmall.recycle()

        val srcPixels = IntArray(w * h)
        val bgPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)
        bgFull.getPixels(bgPixels, 0, w, 0, 0, w, h)
        bgFull.recycle()
        source.recycle()

        val clampedClean = cleanLevel.coerceIn(0f, 1f)
        val outPixels = IntArray(w * h)
        val blackPoint = if (bwOnly) 75f + clampedClean * 50f else 10f + clampedClean * 24f
        val whitePoint = if (bwOnly) 195f - clampedClean * 45f else 225f - clampedClean * 40f
        val whiteSnap = 238f - clampedClean * 24f
        val span = (whitePoint - blackPoint).coerceAtLeast(1f)

        for (i in srcPixels.indices) {
            val sp = srcPixels[i]
            val bp = bgPixels[i]

            val sr = (sp shr 16) and 0xFF
            val sg = (sp shr 8) and 0xFF
            val sb = sp and 0xFF

            val br = ((bp shr 16) and 0xFF).coerceAtLeast(36)
            val bg = ((bp shr 8) and 0xFF).coerceAtLeast(36)
            val bb = (bp and 0xFF).coerceAtLeast(36)

            var nr = (sr * 255f / br).coerceIn(0f, 255f)
            var ng = (sg * 255f / bg).coerceIn(0f, 255f)
            var nb = (sb * 255f / bb).coerceIn(0f, 255f)

            nr = ((nr - blackPoint) / span * 255f).coerceIn(0f, 255f)
            ng = ((ng - blackPoint) / span * 255f).coerceIn(0f, 255f)
            nb = ((nb - blackPoint) / span * 255f).coerceIn(0f, 255f)

            if (bwOnly) {
                val lum = (nr * 0.299f + ng * 0.587f + nb * 0.114f).toInt().coerceIn(0, 255)
                outPixels[i] = (0xFF shl 24) or (lum shl 16) or (lum shl 8) or lum
            } else {
                // Snap near-white paper pixels to pure #FFFFFF while preserving anti-aliased ink edges
                if (nr > whiteSnap && ng > whiteSnap && nb > whiteSnap) {
                    outPixels[i] = Color.WHITE
                } else {
                    if (boostSaturation) {
                        val gray = nr * 0.299f + ng * 0.587f + nb * 0.114f
                        val sat = 1.4f
                        nr = (gray + (nr - gray) * sat).coerceIn(0f, 255f)
                        ng = (gray + (ng - gray) * sat).coerceIn(0f, 255f)
                        nb = (gray + (nb - gray) * sat).coerceIn(0f, 255f)
                    }
                    val ir = nr.toInt()
                    val ig = ng.toInt()
                    val ib = nb.toInt()
                    outPixels[i] = (0xFF shl 24) or (ir shl 16) or (ig shl 8) or ib
                }
            }
        }

        val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBitmap.setPixels(outPixels, 0, w, 0, 0, w, h)
        return outBitmap
    }

    private fun applyBrightnessContrast(
        source: Bitmap,
        brightness: Float,
        contrast: Float
    ): Bitmap {
        if (abs(brightness) <= 0.005f && abs(contrast - 1f) <= 0.005f) {
            return source
        }
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val translate = brightness * 255f + (1f - contrast) * 127.5f
        val cm = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(cm) }
        canvas.drawBitmap(source, 0f, 0f, paint)
        source.recycle()
        return out
    }

    /**
     * Fast 3x3 unsharp mask pass to make scanned text and line art crisp and high-resolution.
     */
    private fun applySharpen(source: Bitmap, strength: Float): Bitmap {
        val w = source.width
        val h = source.height
        if (w < 3 || h < 3) return source
        if (ScannerNative.isLoaded) {
            val mutable = if (source.isMutable) source else source.copy(Bitmap.Config.ARGB_8888, true).also {
                source.recycle()
            }
            ScannerNative.nativeSharpenBitmap(mutable, strength)
            return mutable
        }

        val src = IntArray(w * h)
        source.getPixels(src, 0, w, 0, 0, w, h)
        source.recycle()
        val dst = src.copyOf()

        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val idx = row + x
                val c = src[idx]
                val up = src[idx - w]
                val down = src[idx + w]
                val left = src[idx - 1]
                val right = src[idx + 1]

                val cr = (c shr 16) and 0xFF
                val cg = (c shr 8) and 0xFF
                val cb = c and 0xFF

                val avgR = (((up shr 16) and 0xFF) + ((down shr 16) and 0xFF) +
                    ((left shr 16) and 0xFF) + ((right shr 16) and 0xFF)) * 0.25f
                val avgG = (((up shr 8) and 0xFF) + ((down shr 8) and 0xFF) +
                    ((left shr 8) and 0xFF) + ((right shr 8) and 0xFF)) * 0.25f
                val avgB = ((up and 0xFF) + (down and 0xFF) + (left and 0xFF) + (right and 0xFF)) * 0.25f

                val sr = (cr + (cr - avgR) * strength).toInt().coerceIn(0, 255)
                val sg = (cg + (cg - avgG) * strength).toInt().coerceIn(0, 255)
                val sb = (cb + (cb - avgB) * strength).toInt().coerceIn(0, 255)

                dst[idx] = (0xFF shl 24) or (sr shl 16) or (sg shl 8) or sb
            }
        }

        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(dst, 0, w, 0, 0, w, h)
        }
    }

    private fun boxBlur(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        val out = IntArray(w * h)

        for (y in 0 until h) {
            for (x in 0 until w) {
                var rSum = 0
                var gSum = 0
                var bSum = 0
                var count = 0
                for (dy in -radius..radius) {
                    val ny = (y + dy).coerceIn(0, h - 1)
                    for (dx in -radius..radius) {
                        val nx = (x + dx).coerceIn(0, w - 1)
                        val px = pixels[ny * w + nx]
                        rSum += (px shr 16) and 0xFF
                        gSum += (px shr 8) and 0xFF
                        bSum += px and 0xFF
                        count++
                    }
                }
                out[y * w + x] = (0xFF shl 24) or
                    ((rSum / count) shl 16) or
                    ((gSum / count) shl 8) or
                    (bSum / count)
            }
        }
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(out, 0, w, 0, 0, w, h)
        }
    }

    private fun applyGrayscale(source: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        source.recycle()
        return out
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
