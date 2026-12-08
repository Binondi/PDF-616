package com.devsorg.pdftoolkit.data

import android.graphics.Bitmap
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfInt
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc
import kotlin.math.hypot
import kotlin.math.roundToInt

internal object OpenCvDocumentEngine {

    @Volatile
    private var initialized: Boolean? = null

    fun ensureInitialized(): Boolean {
        initialized?.let { return it }
        synchronized(this) {
            initialized?.let { return it }
            val ok = runCatching { OpenCVLoader.initLocal() }.getOrDefault(false)
            initialized = ok
            return ok
        }
    }

    /**
     * Fast OpenCV C++ document quad detection directly from CameraX YUV luma plane.
     */
    fun detectQuadFromLuma(
        yBytes: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int,
        rotationDegrees: Int
    ): DocumentQuad? {
        if (!ensureInitialized() || width <= 0 || height <= 0) return null

        val rawGray = Mat(height, width, CvType.CV_8UC1)
        val rotated = Mat()
        val small = Mat()
        return try {
            if (rowStride == width && yBytes.size >= width * height) {
                rawGray.put(0, 0, yBytes, 0, width * height)
            } else {
                val rowBuf = ByteArray(width)
                for (r in 0 until height) {
                    val offset = r * rowStride
                    if (offset + width <= yBytes.size) {
                        System.arraycopy(yBytes, offset, rowBuf, 0, width)
                        rawGray.put(r, 0, rowBuf)
                    }
                }
            }

            val oriented = when (((rotationDegrees % 360) + 360) % 360) {
                90 -> {
                    Core.rotate(rawGray, rotated, Core.ROTATE_90_CLOCKWISE)
                    rotated
                }
                180 -> {
                    Core.rotate(rawGray, rotated, Core.ROTATE_180)
                    rotated
                }
                270 -> {
                    Core.rotate(rawGray, rotated, Core.ROTATE_90_COUNTERCLOCKWISE)
                    rotated
                }
                else -> rawGray
            }

            val targetMax = 420.0
            val maxSide = maxOf(oriented.cols(), oriented.rows()).toDouble()
            val scale = (targetMax / maxSide).coerceAtMost(1.0)
            if (scale < 0.99) {
                Imgproc.resize(
                    oriented,
                    small,
                    Size(
                        (oriented.cols() * scale).roundToInt().coerceAtLeast(32).toDouble(),
                        (oriented.rows() * scale).roundToInt().coerceAtLeast(32).toDouble()
                    ),
                    0.0,
                    0.0,
                    Imgproc.INTER_AREA
                )
                findBestQuad(small)
            } else {
                findBestQuad(oriented)
            }
        } finally {
            rawGray.release()
            rotated.release()
            small.release()
        }
    }

    /**
     * Post-capture document quad detection ported from OSS-DocumentScanner's DocumentDetector:
     * - Resizes & pads with a black border
     * - Applies medianBlur to suppress texture/text while preserving sharp edges
     * - Scans R, G, B channels individually with binary threshold + Canny sweep (60 down to 10)
     * - Validates convexity & corner angle maxCosine, and ranks by area + weight * (1 - maxCosine)
     */
    fun detectQuadFromBitmap(bitmap: Bitmap): DocumentQuad? {
        if (!ensureInitialized()) return null
        val rgba = Mat()
        val rgb = Mat()
        val resized = Mat()
        val padded = Mat()
        val blurred = Mat()
        val channel = Mat()
        val edged = Mat()
        val dilateKernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(3.0, 3.0))
        val closeKernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))

        return try {
            Utils.bitmapToMat(bitmap, rgba)
            Imgproc.cvtColor(rgba, rgb, Imgproc.COLOR_RGBA2RGB)

            val maxSide = maxOf(rgb.cols(), rgb.rows()).toDouble()
            val targetMax = 500.0
            val scale = (targetMax / maxSide).coerceAtMost(1.0)
            val rw = (rgb.cols() * scale).roundToInt().coerceAtLeast(32)
            val rh = (rgb.rows() * scale).roundToInt().coerceAtLeast(32)
            if (scale < 0.99) {
                Imgproc.resize(rgb, resized, Size(rw.toDouble(), rh.toDouble()), 0.0, 0.0, Imgproc.INTER_AREA)
            } else {
                rgb.copyTo(resized)
            }

            val borderSize = 10
            Core.copyMakeBorder(
                resized,
                padded,
                borderSize,
                borderSize,
                borderSize,
                borderSize,
                Core.BORDER_CONSTANT,
                Scalar(0.0, 0.0, 0.0)
            )
            Imgproc.medianBlur(padded, blurred, 9)

            val pw = blurred.cols().toDouble()
            val ph = blurred.rows().toDouble()
            val candidates = ArrayList<OssCandidate>()
            var weight = 3000000.0
            var foundOptimal = false

            // Scan B, G, R channels individually (critical for colored/patterned backgrounds)
            for (chIdx in 2 downTo 0) {
                if (foundOptimal) break
                Core.extractChannel(blurred, channel, chIdx)

                // 1. Binary threshold pass (highest weight)
                Imgproc.threshold(channel, edged, 175.0, 255.0, Imgproc.THRESH_BINARY)
                Imgproc.morphologyEx(edged, edged, Imgproc.MORPH_CLOSE, closeKernel)
                Imgproc.dilate(edged, edged, dilateKernel)
                collectOssSquares(edged, pw, ph, borderSize, weight--, candidates)
                if (hasOptimalSquare(candidates, pw, ph)) {
                    foundOptimal = true
                    break
                }

                // 2. Canny threshold sweep from 60 down to 10 (step 10)
                var t = 60
                while (t >= 10) {
                    Imgproc.Canny(channel, edged, t.toDouble(), (t * 2).toDouble())
                    Imgproc.dilate(edged, edged, dilateKernel)
                    collectOssSquares(edged, pw, ph, borderSize, weight--, candidates)
                    if (hasOptimalSquare(candidates, pw, ph)) {
                        foundOptimal = true
                        break
                    }
                    t -= 10
                }
            }

            val best = candidates.maxByOrNull { it.score } ?: return null
            val pts = best.points.map { p ->
                Point(
                    (p.x - borderSize).coerceIn(0.0, rw.toDouble()),
                    (p.y - borderSize).coerceIn(0.0, rh.toDouble())
                )
            }.toTypedArray()

            val ordered = orderAndNormalizeQuad(pts, rw.toFloat(), rh.toFloat())
            if (isValidQuadGeometry(ordered, rw, rh, minOf(rw, rh) * 0.2)) ordered else null
        } finally {
            rgba.release()
            rgb.release()
            resized.release()
            padded.release()
            blurred.release()
            channel.release()
            edged.release()
            dilateKernel.release()
            closeKernel.release()
        }
    }

    private data class OssCandidate(
        val points: Array<Point>,
        val area: Double,
        val maxCosine: Double,
        val score: Double
    )

    private fun hasOptimalSquare(
        candidates: List<OssCandidate>,
        pw: Double,
        ph: Double
    ): Boolean {
        val best = candidates.maxByOrNull { it.score } ?: return false
        return best.maxCosine < 0.25 && best.area > (pw * ph * 0.30)
    }

    private fun collectOssSquares(
        srcGray: Mat,
        scaledWidth: Double,
        scaledHeight: Double,
        borderSize: Int,
        weight: Double,
        out: MutableList<OssCandidate>
    ) {
        val contours = ArrayList<MatOfPoint>()
        val hierarchy = Mat()
        try {
            Imgproc.findContours(
                srcGray,
                contours,
                hierarchy,
                Imgproc.RETR_TREE,
                Imgproc.CHAIN_APPROX_SIMPLE
            )

            val minArea = (scaledWidth * scaledHeight) * 0.14
            val maxAllowedArea = (scaledWidth - 2 * borderSize) * (scaledHeight - 2 * borderSize) * 0.94
            val sorted = contours
                .sortedByDescending { Imgproc.contourArea(it) }
                .take(12)

            for (contour in sorted) {
                val c2f = MatOfPoint2f(*contour.toArray())
                val approx = MatOfPoint2f()
                try {
                    val arcLength = Imgproc.arcLength(c2f, true)
                    val area = Imgproc.contourArea(contour)
                    if (arcLength < 100.0 || area < minArea || area >= maxAllowedArea) continue

                    Imgproc.approxPolyDP(c2f, approx, arcLength * 0.02, true)
                    if (approx.total() == 4L) {
                        val pts = approx.toArray()
                        val poly = MatOfPoint(*pts)
                        val convex = Imgproc.isContourConvex(poly)
                        poly.release()
                        if (!convex) continue

                        var maxCosine = 0.0
                        for (j in 2 until 6) {
                            val cos = kotlin.math.abs(cornerCosine(pts[j % 4], pts[j - 2], pts[(j - 1) % 4]))
                            if (cos > maxCosine) maxCosine = cos
                        }

                        if (maxCosine < 0.45) {
                            val score = area + weight * (1.0 - maxCosine)
                            out.add(OssCandidate(pts, area, maxCosine, score))
                        }
                    }
                } finally {
                    c2f.release()
                    approx.release()
                }
            }
        } finally {
            contours.forEach { it.release() }
            hierarchy.release()
        }
    }

    private fun cornerCosine(pt1: Point, pt2: Point, pt0: Point): Double {
        val dx1 = pt1.x - pt0.x
        val dy1 = pt1.y - pt0.y
        val dx2 = pt2.x - pt0.x
        val dy2 = pt2.y - pt0.y
        return (dx1 * dx2 + dy1 * dy2) /
            kotlin.math.sqrt((dx1 * dx1 + dy1 * dy1) * (dx2 * dx2 + dy2 * dy2) + 1e-10)
    }

    private data class ScoredQuad(
        val quad: DocumentQuad,
        val score: Double
    )

    private fun findBestQuad(graySmall: Mat): DocumentQuad? {
        val candidates = ArrayList<ScoredQuad>()
        collectEdgeAndOtsuQuads(graySmall, candidates)
        return candidates.maxByOrNull { it.score }?.quad
    }

    private fun collectPaperMaskQuads(
        rgbaSmall: Mat,
        out: MutableList<ScoredQuad>
    ) {
        val rgb = Mat()
        val hsv = Mat()
        val mask = Mat()
        val kClose = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(11.0, 11.0))
        val kOpen = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(7.0, 7.0))
        try {
            Imgproc.cvtColor(rgbaSmall, rgb, Imgproc.COLOR_RGBA2RGB)
            Imgproc.cvtColor(rgb, hsv, Imgproc.COLOR_RGB2HSV)

            // Sample center 24% of frame to adapt to actual paper brightness & saturation
            val cx0 = (hsv.cols() * 0.38).toInt()
            val cx1 = (hsv.cols() * 0.62).toInt().coerceAtLeast(cx0 + 1)
            val cy0 = (hsv.rows() * 0.38).toInt()
            val cy1 = (hsv.rows() * 0.62).toInt().coerceAtLeast(cy0 + 1)
            val centerSub = hsv.submat(cy0, cy1, cx0, cx1)
            val meanHsv = Core.mean(centerSub)
            centerSub.release()

            val minV = (meanHsv.`val`[2] * 0.68).coerceIn(70.0, 155.0)
            val maxS = (meanHsv.`val`[1] + 42.0).coerceIn(55.0, 110.0)
            Core.inRange(hsv, Scalar(0.0, 0.0, minV), Scalar(180.0, maxS, 255.0), mask)
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, kClose)
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_OPEN, kOpen)

            extractScoredQuads(mask, sourceBonus = 0.25, out = out)
        } finally {
            rgb.release()
            hsv.release()
            mask.release()
            kClose.release()
            kOpen.release()
        }
    }

    /**
     * Post-capture Lab color-distance paper detector:
     * Measures the center document's (L, a, b) tone and isolates pixels within a tight Lab box,
     * which cleanly separates white/off-white paper from textured or colorful backgrounds.
     */
    private fun collectLabPaperQuads(
        rgbaSmall: Mat,
        out: MutableList<ScoredQuad>
    ) {
        val rgb = Mat()
        val smooth = Mat()
        val lab = Mat()
        val mask = Mat()
        val kClose = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(13.0, 13.0))
        val kOpen = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(7.0, 7.0))
        try {
            Imgproc.cvtColor(rgbaSmall, rgb, Imgproc.COLOR_RGBA2RGB)
            Imgproc.medianBlur(rgb, smooth, 5)
            Imgproc.cvtColor(smooth, lab, Imgproc.COLOR_RGB2Lab)

            val cx0 = (lab.cols() * 0.40).toInt()
            val cx1 = (lab.cols() * 0.60).toInt().coerceAtLeast(cx0 + 1)
            val cy0 = (lab.rows() * 0.40).toInt()
            val cy1 = (lab.rows() * 0.60).toInt().coerceAtLeast(cy0 + 1)
            val centerSub = lab.submat(cy0, cy1, cx0, cx1)
            val meanLab = Core.mean(centerSub)
            centerSub.release()

            val lCenter = meanLab.`val`[0]
            val aCenter = meanLab.`val`[1]
            val bCenter = meanLab.`val`[2]

            Core.inRange(
                lab,
                Scalar((lCenter - 70.0).coerceAtLeast(65.0), aCenter - 22.0, bCenter - 22.0),
                Scalar(255.0, aCenter + 22.0, bCenter + 22.0),
                mask
            )
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_CLOSE, kClose)
            Imgproc.morphologyEx(mask, mask, Imgproc.MORPH_OPEN, kOpen)

            extractScoredQuads(mask, sourceBonus = 0.30, out = out)
        } finally {
            rgb.release()
            smooth.release()
            lab.release()
            mask.release()
            kClose.release()
            kOpen.release()
        }
    }

    private fun collectEdgeAndOtsuQuads(
        graySmall: Mat,
        out: MutableList<ScoredQuad>
    ) {
        val w = graySmall.cols()
        val h = graySmall.rows()
        if (w < 32 || h < 32) return

        val blurred = Mat()
        val closed = Mat()
        val edges = Mat()
        val otsu = Mat()
        val morphKernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(9.0, 9.0))
        val edgeBridgeKernel = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(5.0, 5.0))

        try {
            Imgproc.GaussianBlur(graySmall, blurred, Size(5.0, 5.0), 0.0)
            Imgproc.morphologyEx(blurred, closed, Imgproc.MORPH_CLOSE, morphKernel)

            val thresholds = listOf(50.0 to 150.0, 25.0 to 85.0)
            for ((low, high) in thresholds) {
                Imgproc.Canny(closed, edges, low, high)
                Imgproc.dilate(edges, edges, edgeBridgeKernel)
                Imgproc.morphologyEx(edges, edges, Imgproc.MORPH_CLOSE, edgeBridgeKernel)
                extractScoredQuads(edges, sourceBonus = 0.1, out = out)
            }

            Imgproc.threshold(closed, otsu, 0.0, 255.0, Imgproc.THRESH_BINARY or Imgproc.THRESH_OTSU)
            extractScoredQuads(otsu, sourceBonus = 0.18, out = out)
        } finally {
            blurred.release()
            closed.release()
            edges.release()
            otsu.release()
            morphKernel.release()
            edgeBridgeKernel.release()
        }
    }

    private fun extractScoredQuads(
        binary: Mat,
        sourceBonus: Double,
        out: MutableList<ScoredQuad>
    ) {
        val pad = 8
        val padded = Mat()
        Core.copyMakeBorder(binary, padded, pad, pad, pad, pad, Core.BORDER_CONSTANT, Scalar(0.0))

        val w = binary.cols()
        val h = binary.rows()
        val frameArea = w.toDouble() * h.toDouble()
        val minEdgeLen = minOf(w, h) * 0.22
        val contours = ArrayList<MatOfPoint>()
        val hierarchy = Mat()

        try {
            Imgproc.findContours(
                padded,
                contours,
                hierarchy,
                Imgproc.RETR_LIST,
                Imgproc.CHAIN_APPROX_SIMPLE
            )

            val sorted = contours
                .sortedByDescending { Imgproc.contourArea(it) }
                .take(10)

            val epsilons = doubleArrayOf(0.02, 0.03, 0.04, 0.05, 0.06)
            for (contour in sorted) {
                val rawArea = Imgproc.contourArea(contour)
                val areaRatio = rawArea / frameArea
                if (areaRatio < 0.16 || areaRatio > 0.96) continue

                val hullIndices = MatOfInt()
                Imgproc.convexHull(contour, hullIndices)
                val contourPts = contour.toArray()
                val hullPts = hullIndices.toArray().map {
                    val p = contourPts[it]
                    Point(p.x - pad, p.y - pad)
                }.toTypedArray()
                hullIndices.release()
                if (hullPts.size < 4) continue

                val hullMat = MatOfPoint(*hullPts)
                val hull2f = MatOfPoint2f(*hullPts)
                val rect = Imgproc.minAreaRect(hull2f)
                val rectArea = (rect.size.width * rect.size.height).coerceAtLeast(1.0)
                val hullArea = Imgproc.contourArea(hullMat)
                val rectangularity = (hullArea / rectArea).coerceIn(0.0, 1.0)
                hullMat.release()

                if (rectangularity < 0.74) {
                    hull2f.release()
                    continue
                }

                val peri = Imgproc.arcLength(hull2f, true)
                val approx = MatOfPoint2f()
                try {
                    for (eps in epsilons) {
                        Imgproc.approxPolyDP(hull2f, approx, eps * peri, true)
                        if (approx.total() == 4L) {
                            val pts = approx.toArray()
                            val ordered = orderAndNormalizeQuad(pts, w.toFloat(), h.toFloat())
                            if (isValidQuadGeometry(ordered, w, h, minEdgeLen) && quadContainsCenter(ordered)) {
                                // Favor large, rectangular, centered document quads
                                val score = areaRatio * 0.55 + rectangularity * 0.35 + sourceBonus
                                out.add(ScoredQuad(ordered, score))
                                break
                            }
                        }
                    }
                } finally {
                    hull2f.release()
                    approx.release()
                }
            }
        } finally {
            padded.release()
            contours.forEach { it.release() }
            hierarchy.release()
        }
    }

    private fun quadContainsCenter(quad: DocumentQuad): Boolean {
        val minX = minOf(quad.topLeft.x, quad.bottomLeft.x)
        val maxX = maxOf(quad.topRight.x, quad.bottomRight.x)
        val minY = minOf(quad.topLeft.y, quad.topRight.y)
        val maxY = maxOf(quad.bottomLeft.y, quad.bottomRight.y)
        return 0.5f in minX..maxX && 0.5f in minY..maxY
    }

    private fun isValidQuadGeometry(
        q: DocumentQuad,
        w: Int,
        h: Int,
        minEdgeLen: Double
    ): Boolean {
        if (q.topLeft.x >= q.topRight.x || q.bottomLeft.x >= q.bottomRight.x) return false
        if (q.topLeft.y >= q.bottomLeft.y || q.topRight.y >= q.bottomRight.y) return false

        val topW = hypot((q.topRight.x - q.topLeft.x) * w, (q.topRight.y - q.topLeft.y) * h)
        val botW = hypot((q.bottomRight.x - q.bottomLeft.x) * w, (q.bottomRight.y - q.bottomLeft.y) * h)
        val leftH = hypot((q.bottomLeft.x - q.topLeft.x) * w, (q.bottomLeft.y - q.topLeft.y) * h)
        val rightH = hypot((q.bottomRight.x - q.topRight.x) * w, (q.bottomRight.y - q.topRight.y) * h)

        if (minOf(topW, botW, leftH, rightH) < minEdgeLen) return false
        val wRatio = minOf(topW, botW) / maxOf(topW, botW).coerceAtLeast(1.0f)
        val hRatio = minOf(leftH, rightH) / maxOf(leftH, rightH).coerceAtLeast(1.0f)
        return wRatio >= 0.45 && hRatio >= 0.45
    }

    private fun orderAndNormalizeQuad(
        pts: Array<Point>,
        w: Float,
        h: Float
    ): DocumentQuad {
        val byY = pts.sortedBy { it.y }
        val topTwo = byY.take(2).sortedBy { it.x }
        val botTwo = byY.drop(2).sortedBy { it.x }

        val tl = topTwo[0]
        val tr = topTwo[1]
        val bl = botTwo[0]
        val br = botTwo[1]

        fun norm(p: Point) = NormalizedPoint(
            x = (p.x.toFloat() / w).coerceIn(0f, 1f),
            y = (p.y.toFloat() / h).coerceIn(0f, 1f)
        )
        return DocumentQuad(
            topLeft = norm(tl),
            topRight = norm(tr),
            bottomRight = norm(br),
            bottomLeft = norm(bl)
        )
    }

    /**
     * OpenCV C++ perspective warp using INTER_CUBIC interpolation for crisp text.
     */
    fun perspectiveWarpQuad(source: Bitmap, quad: DocumentQuad): Bitmap? {
        if (!ensureInitialized()) return null

        val sw = source.width.toDouble()
        val sh = source.height.toDouble()
        val tl = Point(quad.topLeft.x * sw, quad.topLeft.y * sh)
        val tr = Point(quad.topRight.x * sw, quad.topRight.y * sh)
        val br = Point(quad.bottomRight.x * sw, quad.bottomRight.y * sh)
        val bl = Point(quad.bottomLeft.x * sw, quad.bottomLeft.y * sh)

        val topW = hypot(tr.x - tl.x, tr.y - tl.y)
        val botW = hypot(br.x - bl.x, br.y - bl.y)
        val leftH = hypot(bl.x - tl.x, bl.y - tl.y)
        val rightH = hypot(br.x - tr.x, br.y - tr.y)

        val maxW = source.width.coerceAtLeast(1)
        val maxH = source.height.coerceAtLeast(1)
        val minW = 16.coerceAtMost(maxW)
        val minH = 16.coerceAtMost(maxH)
        val dstW = maxOf(topW, botW).roundToInt().coerceIn(minW, maxW)
        val dstH = maxOf(leftH, rightH).roundToInt().coerceIn(minH, maxH)

        val srcMat = Mat()
        val dstMat = Mat()
        val srcPts = MatOfPoint2f(tl, tr, br, bl)
        val dstPts = MatOfPoint2f(
            Point(0.0, 0.0),
            Point(dstW.toDouble(), 0.0),
            Point(dstW.toDouble(), dstH.toDouble()),
            Point(0.0, dstH.toDouble())
        )
        val transform = Mat()

        return try {
            Utils.bitmapToMat(source, srcMat)
            val m = Imgproc.getPerspectiveTransform(srcPts, dstPts)
            m.copyTo(transform)
            m.release()

            Imgproc.warpPerspective(
                srcMat,
                dstMat,
                transform,
                Size(dstW.toDouble(), dstH.toDouble()),
                Imgproc.INTER_CUBIC
            )
            Bitmap.createBitmap(dstW, dstH, Bitmap.Config.ARGB_8888).also { out ->
                Utils.matToBitmap(dstMat, out)
            }
        } finally {
            srcMat.release()
            dstMat.release()
            srcPts.release()
            dstPts.release()
            transform.release()
        }
    }

    /**
     * OpenCV + C++ NDK Vivid Clean / Magic Color document enhancement.
     */
    fun applyVividClean(
        source: Bitmap,
        cleanLevel: Float,
        boostSaturation: Boolean
    ): Bitmap? {
        if (!ensureInitialized()) return null

        val w = source.width
        val h = source.height
        val rgba = Mat()
        val small = Mat()
        val bgSmall = Mat()
        val bgFull = Mat()
        val lab = Mat()
        val rgb = Mat()
        val bgW = (w / 16).coerceIn(16, 96)
        val bgH = (h / 16).coerceIn(16, 96)
        val kSize = ((minOf(bgW, bgH) / 5) or 1).coerceIn(3, 9).toDouble()
        val kernel = Imgproc.getStructuringElement(Imgproc.MORPH_ELLIPSE, Size(kSize, kSize))

        return try {
            Utils.bitmapToMat(source, rgba)

            // Optional subtle CLAHE local contrast boost on L channel before paper normalization
            if (boostSaturation) {
                Imgproc.cvtColor(rgba, rgb, Imgproc.COLOR_RGBA2RGB)
                Imgproc.cvtColor(rgb, lab, Imgproc.COLOR_RGB2Lab)
                val channels = ArrayList<Mat>(3)
                Core.split(lab, channels)
                val clahe = Imgproc.createCLAHE(1.6, Size(8.0, 8.0))
                clahe.apply(channels[0], channels[0])
                Core.merge(channels, lab)
                channels.forEach { it.release() }
                Imgproc.cvtColor(lab, rgb, Imgproc.COLOR_Lab2RGB)
                Imgproc.cvtColor(rgb, rgba, Imgproc.COLOR_RGB2RGBA)
            }

            // Estimate smooth paper background illumination via OpenCV downscale + close + Gaussian blur
            Imgproc.resize(rgba, small, Size(bgW.toDouble(), bgH.toDouble()), 0.0, 0.0, Imgproc.INTER_AREA)
            Imgproc.morphologyEx(small, bgSmall, Imgproc.MORPH_CLOSE, kernel)
            Imgproc.GaussianBlur(bgSmall, bgSmall, Size(5.0, 5.0), 0.0)
            Imgproc.resize(bgSmall, bgFull, Size(w.toDouble(), h.toDouble()), 0.0, 0.0, Imgproc.INTER_LINEAR)

            val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val bgBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(rgba, outBitmap)
            Utils.matToBitmap(bgFull, bgBitmap)

            val clamped = cleanLevel.coerceIn(0f, 1f)
            val blackPoint = 16f + clamped * 22f
            val whitePoint = 240f - clamped * 24f
            val whiteSnap = 245f - clamped * 18f

            if (ScannerNative.isLoaded) {
                ScannerNative.nativeCleanDocumentBitmap(
                    bitmap = outBitmap,
                    bgBitmap = bgBitmap,
                    blackPoint = blackPoint,
                    whitePoint = whitePoint,
                    whiteSnap = whiteSnap,
                    boostSaturation = boostSaturation,
                    bwOnly = false
                )
            }
            bgBitmap.recycle()
            source.recycle()
            outBitmap
        } finally {
            rgba.release()
            small.release()
            bgSmall.release()
            bgFull.release()
            lab.release()
            rgb.release()
            kernel.release()
        }
    }

    /**
     * OpenCV C++ adaptive B&W document scan filter.
     */
    fun applyBwDocument(source: Bitmap, cleanLevel: Float): Bitmap? {
        if (!ensureInitialized()) return null

        val w = source.width
        val h = source.height
        val rgba = Mat()
        val gray = Mat()
        val bg = Mat()
        val norm = Mat()
        val adaptive = Mat()
        val blended = Mat()
        val outRgba = Mat()

        return try {
            Utils.bitmapToMat(source, rgba)
            Imgproc.cvtColor(rgba, gray, Imgproc.COLOR_RGBA2GRAY)

            // Smooth illumination division in OpenCV
            val blurSize = ((minOf(w, h) / 14) or 1).coerceIn(15, 75).toDouble()
            Imgproc.GaussianBlur(gray, bg, Size(blurSize, blurSize), 0.0)
            Core.divide(gray, bg, norm, 255.0)

            val clamped = cleanLevel.coerceIn(0f, 1f)
            val blockSize = ((minOf(w, h) / 28) or 1).coerceIn(15, 51)
            val cConst = 6.0 + clamped * 12.0
            Imgproc.adaptiveThreshold(
                norm,
                adaptive,
                255.0,
                Imgproc.ADAPTIVE_THRESH_GAUSSIAN_C,
                Imgproc.THRESH_BINARY,
                blockSize,
                cConst
            )

            // Blend 75% adaptive threshold with 25% normalized grayscale for crisp anti-aliased text
            Core.addWeighted(adaptive, 0.75, norm, 0.25, 0.0, blended)
            Imgproc.cvtColor(blended, outRgba, Imgproc.COLOR_GRAY2RGBA)

            val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            Utils.matToBitmap(outRgba, outBitmap)
            source.recycle()
            outBitmap
        } finally {
            rgba.release()
            gray.release()
            bg.release()
            norm.release()
            adaptive.release()
            blended.release()
            outRgba.release()
        }
    }
}

