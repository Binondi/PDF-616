package com.devsorg.pdftoolkit.ui.scanner

import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.devsorg.pdftoolkit.R
import com.devsorg.pdftoolkit.data.DocumentQuad
import com.devsorg.pdftoolkit.data.NormalizedPoint
import com.devsorg.pdftoolkit.data.PdfGenerator
import com.devsorg.pdftoolkit.data.ScanFilter
import com.devsorg.pdftoolkit.data.ScanFilterAdjustments
import com.devsorg.pdftoolkit.data.ScanImageProcessor
import com.devsorg.pdftoolkit.data.ScanPageDraft
import com.devsorg.pdftoolkit.ui.theme.PDF616Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ScanPreviewScreen(
    pages: List<ScanPageDraft>,
    isSaving: Boolean,
    savingMessage: String,
    onBack: () -> Unit,
    onAddMorePages: () -> Unit,
    onUpdatePageFilter: (pageIndex: Int, filter: ScanFilter) -> Unit,
    onUpdatePageAdjustments: (pageIndex: Int, adjustments: ScanFilterAdjustments) -> Unit,
    onResetPageAdjustments: (pageIndex: Int) -> Unit,
    onUpdatePageQuad: (pageIndex: Int, quad: DocumentQuad) -> Unit,
    onApplyFilterToAll: (ScanFilter, ScanFilterAdjustments) -> Unit,
    onRotatePage: (pageIndex: Int) -> Unit,
    onDeletePage: (pageIndex: Int) -> Unit,
    onSaveAsPdf: (fileName: String) -> Unit,
    onSaveAsImages: (fileName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val currentPageIndex = pagerState.currentPage.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
    val currentPage = pages.getOrNull(currentPageIndex)
    var showSaveSheet by remember { mutableStateOf(false) }
    var isCropMode by remember { mutableStateOf(false) }
    var showTunePanel by remember { mutableStateOf(false) }
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    val previewCache = remember { LruCache<String, ImageBitmap>(18) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !isSaving) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Discard"
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (isCropMode) "Adjust Borders" else "Preview & Enhance",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (pages.isNotEmpty()) {
                            Text(
                                text = "Page ${currentPageIndex + 1} of ${pages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    if (isCropMode) {
                        TextButton(onClick = { isCropMode = false }) {
                            Text("Preview Clean")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Center Preview Area (Single screen for both 4-Corner Crop & Clean Filter!)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (pages.isNotEmpty()) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = !isCropMode && !isCurrentPageZoomed,
                        modifier = Modifier.fillMaxSize(),
                        pageSpacing = 12.dp
                    ) { index ->
                        val page = pages[index]
                        // In Crop mode, show full uncropped image with live filter so user sees edges clearly
                        val renderDraft = if (isCropMode) {
                            page.copy(quad = DocumentQuad())
                        } else {
                            page
                        }
                        val cacheKey = "${renderDraft.id}_${renderDraft.filter}_${renderDraft.adjustments}_${renderDraft.rotationDegrees}_${renderDraft.quad}"
                        var renderedBitmap by remember(renderDraft.id) {
                            mutableStateOf(previewCache.get(cacheKey))
                        }

                        LaunchedEffect(cacheKey) {
                            val cached = previewCache.get(cacheKey)
                            if (cached != null) {
                                renderedBitmap = cached
                            } else {
                                val bmp = ScanImageProcessor.renderPreviewBitmap(context, renderDraft, 2000)
                                val img = bmp?.asImageBitmap()
                                if (img != null) {
                                    previewCache.put(cacheKey, img)
                                    renderedBitmap = img
                                }
                            }
                        }

                        var zoomScale by remember(index, isCropMode) { mutableStateOf(1f) }
                        var panOffset by remember(index, isCropMode) { mutableStateOf(Offset.Zero) }
                        var containerSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }

                        LaunchedEffect(zoomScale, index, currentPageIndex) {
                            if (index == currentPageIndex) {
                                isCurrentPageZoomed = zoomScale > 1.02f
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { containerSize = it }
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (!isCropMode) {
                                        Modifier
                                            .pointerInput(index) {
                                                detectTapGestures(
                                                    onDoubleTap = {
                                                        if (zoomScale > 1.02f) {
                                                            zoomScale = 1f
                                                            panOffset = Offset.Zero
                                                        } else {
                                                            zoomScale = 2.5f
                                                        }
                                                    }
                                                )
                                            }
                                            .pointerInput(index) {
                                                awaitEachGesture {
                                                    awaitFirstDown(requireUnconsumed = false)
                                                    do {
                                                        val event = awaitPointerEvent()
                                                        val pointerCount = event.changes.count { it.pressed }
                                                        if (pointerCount > 1 || zoomScale > 1.02f) {
                                                            val zoomChange = event.calculateZoom()
                                                            val panChange = event.calculatePan()
                                                            val nextScale = (zoomScale * zoomChange).coerceIn(1f, 4f)
                                                            val maxPanX = (containerSize.width * (nextScale - 1f)) / 2f
                                                            val maxPanY = (containerSize.height * (nextScale - 1f)) / 2f
                                                            zoomScale = nextScale
                                                            panOffset = if (nextScale <= 1.02f) {
                                                                Offset.Zero
                                                            } else {
                                                                Offset(
                                                                    x = (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                                                    y = (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                                                )
                                                            }
                                                            if (pointerCount > 1 || zoomScale > 1.02f) {
                                                                event.changes.forEach {
                                                                    if (it.positionChanged()) it.consume()
                                                                }
                                                            }
                                                        }
                                                    } while (event.changes.any { it.pressed })
                                                }
                                            }
                                    } else {
                                        Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            val bmp = renderedBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = "Scanned page ${index + 1}",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = zoomScale
                                            scaleY = zoomScale
                                            translationX = panOffset.x
                                            translationY = panOffset.y
                                        }
                                        .clip(RoundedCornerShape(14.dp))
                                )

                                if (zoomScale > 1.05f && !isCropMode) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(999.dp),
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 8.dp)
                                    ) {
                                        Text(
                                            text = "${((zoomScale * 10).roundToInt() / 10f)}x • Double-tap to reset",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (isCropMode && index == currentPageIndex) {
                                    QuadCropOverlay(
                                        quad = page.quad,
                                        imageWidth = bmp.width,
                                        imageHeight = bmp.height,
                                        primaryColor = MaterialTheme.colorScheme.primary,
                                        onQuadChange = { updated ->
                                            onUpdatePageQuad(index, updated)
                                        }
                                    )
                                }
                            } else {
                                LoadingIndicator()
                            }
                        }
                    }
                }
            }

            // Bottom Unified Controls: Always-Visible Filters + One-Handed Action Row
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 10.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isCropMode) {
                        Text(
                            text = "Drag corners or edge handles to adjust borders",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Filters",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentPage != null) {
                                TextButton(
                                    onClick = { showTunePanel = !showTunePanel },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(if (showTunePanel) "Hide Sliders" else "Customize")
                                }
                            }
                            if (pages.size > 1 && currentPage != null) {
                                TextButton(
                                    onClick = {
                                        onApplyFilterToAll(currentPage.filter, currentPage.adjustments)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DoneAll,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("Apply to all")
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showTunePanel && currentPage != null) {
                        if (currentPage != null) {
                            FilterAdjustmentPanel(
                                filter = currentPage.filter,
                                adjustments = currentPage.adjustments,
                                enabled = !isSaving,
                                onAdjustmentsChanged = { updated ->
                                    onUpdatePageAdjustments(currentPageIndex, updated)
                                },
                                onReset = {
                                    onResetPageAdjustments(currentPageIndex)
                                }
                            )
                        }
                    }

                    if (currentPage != null) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(ScanFilter.entries) { filter ->
                                val selected = currentPage.filter == filter
                                val thumbAdjustments = if (selected) {
                                    currentPage.adjustments
                                } else {
                                    ScanFilterAdjustments.defaultsFor(filter)
                                }
                                val thumbDraft = currentPage.copy(
                                    filter = filter,
                                    adjustments = thumbAdjustments,
                                    quad = DocumentQuad()
                                )
                                val thumbKey = "thumb_${thumbDraft.id}_${filter}_${thumbAdjustments}_${thumbDraft.rotationDegrees}"
                                var thumbBitmap by remember(thumbKey) {
                                    mutableStateOf(previewCache.get(thumbKey))
                                }

                                LaunchedEffect(thumbKey) {
                                    if (previewCache.get(thumbKey) == null) {
                                        val bmp = withContext(Dispatchers.IO) {
                                            ScanImageProcessor.renderPreviewBitmap(context, thumbDraft, 160)
                                        }
                                        val img = bmp?.asImageBitmap()
                                        if (img != null) {
                                            previewCache.put(thumbKey, img)
                                            thumbBitmap = img
                                        }
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !isSaving) {
                                            onUpdatePageFilter(currentPageIndex, filter)
                                            isCropMode = false
                                        }
                                        .padding(2.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant
                                            }
                                        ),
                                        modifier = Modifier.size(width = 58.dp, height = 74.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            val tb = thumbBitmap
                                            if (tb != null) {
                                                Image(
                                                    bitmap = tb,
                                                    contentDescription = filter.label,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                                )
                                            }
                                            if (selected) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.primary,
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(4.dp)
                                                        .size(18.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.padding(2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Text(
                                        text = filter.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Bottom One-Handed Action Row: Add | Crop | Rotate | Delete | Save
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onAddMorePages,
                            enabled = !isSaving
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = "Add pages"
                            )
                        }
                        FilledTonalIconToggleButton(
                            checked = isCropMode,
                            onCheckedChange = { isCropMode = it },
                            enabled = !isSaving && currentPage != null
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Crop,
                                contentDescription = "Adjust edges"
                            )
                        }
                        IconButton(
                            onClick = { onRotatePage(currentPageIndex) },
                            enabled = !isSaving && currentPage != null
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                                contentDescription = "Rotate page"
                            )
                        }
                        IconButton(
                            onClick = { onDeletePage(currentPageIndex) },
                            enabled = !isSaving && pages.size > 1
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove page"
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = {
                                isCropMode = false
                                showSaveSheet = true
                            },
                            enabled = !isSaving && pages.isNotEmpty(),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveSheet && currentPage != null) {
        val previewKey = "${currentPage.id}_${currentPage.filter}_${currentPage.rotationDegrees}_${currentPage.quad}"
        SaveDocumentBottomSheet(
            firstPage = pages.first(),
            cachedPreview = previewCache.get(previewKey),
            pageCount = pages.size,
            isSaving = isSaving,
            savingMessage = savingMessage,
            onDismiss = { if (!isSaving) showSaveSheet = false },
            onSaveAsPdf = onSaveAsPdf,
            onSaveAsImages = onSaveAsImages
        )
    }
}

/**
 * Pixel-accurate 4-corner + 4-edge-midpoint quadrilateral crop overlay
 * aligned to the fitted image bounds inside the preview container.
 */
@Composable
private fun QuadCropOverlay(
    quad: DocumentQuad,
    imageWidth: Int,
    imageHeight: Int,
    primaryColor: Color,
    onQuadChange: (DocumentQuad) -> Unit
) {
    // 0=TL, 1=TR, 2=BR, 3=BL, 4=TopEdge, 5=RightEdge, 6=BottomEdge, 7=LeftEdge
    var activeHandle by remember { mutableStateOf<Int?>(null) }
    var draftQuad by remember { mutableStateOf(quad) }
    LaunchedEffect(quad) {
        if (activeHandle == null) {
            draftQuad = quad
        }
    }
    val currentOnQuadChange by rememberUpdatedState(onQuadChange)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(imageWidth, imageHeight) {
                fun fittedBounds(): Triple<Float, Float, Pair<Float, Float>> {
                    val cw = size.width.toFloat().coerceAtLeast(1f)
                    val ch = size.height.toFloat().coerceAtLeast(1f)
                    val scale = minOf(cw / imageWidth.coerceAtLeast(1), ch / imageHeight.coerceAtLeast(1))
                    val drawnW = imageWidth * scale
                    val drawnH = imageHeight * scale
                    val ox = (cw - drawnW) / 2f
                    val oy = (ch - drawnH) / 2f
                    return Triple(ox, oy, drawnW to drawnH)
                }

                fun distToSegment(p: Offset, a: Offset, b: Offset): Float {
                    val ab = b - a
                    val lenSq = ab.x * ab.x + ab.y * ab.y
                    if (lenSq <= 1e-4f) return (p - a).getDistance()
                    val t = (((p.x - a.x) * ab.x + (p.y - a.y) * ab.y) / lenSq).coerceIn(0f, 1f)
                    val proj = Offset(a.x + t * ab.x, a.y + t * ab.y)
                    return (p - proj).getDistance()
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val qInit = draftQuad
                    val (ox, oy, dims) = fittedBounds()
                    val (dw, dh) = dims
                    fun toScreen(p: NormalizedPoint) = Offset(ox + p.x * dw, oy + p.y * dh)
                    val tl = toScreen(qInit.topLeft)
                    val tr = toScreen(qInit.topRight)
                    val br = toScreen(qInit.bottomRight)
                    val bl = toScreen(qInit.bottomLeft)

                    val cornerRadiusPx = 56.dp.toPx()
                    val edgeRadiusPx = 44.dp.toPx()

                    val corners = listOf(tl, tr, br, bl)
                    val bestCorner = corners.indices.minByOrNull { (corners[it] - down.position).getDistance() }
                    val pickedHandle = if (bestCorner != null &&
                        (corners[bestCorner] - down.position).getDistance() <= cornerRadiusPx
                    ) {
                        bestCorner
                    } else {
                        val edgeDists = listOf(
                            4 to distToSegment(down.position, tl, tr),
                            5 to distToSegment(down.position, tr, br),
                            6 to distToSegment(down.position, bl, br),
                            7 to distToSegment(down.position, tl, bl)
                        )
                        val bestEdge = edgeDists.minByOrNull { it.second }
                        if (bestEdge != null && bestEdge.second <= edgeRadiusPx) bestEdge.first else null
                    }

                    if (pickedHandle == null) return@awaitEachGesture

                    down.consume()
                    activeHandle = pickedHandle
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val delta = change.positionChange()
                            if (delta != Offset.Zero) {
                                change.consume()
                                val q = draftQuad
                                val dx = delta.x / dw.coerceAtLeast(1f)
                                val dy = delta.y / dh.coerceAtLeast(1f)

                                fun movePt(p: NormalizedPoint) = NormalizedPoint(
                                    x = (p.x + dx).coerceIn(0f, 1f),
                                    y = (p.y + dy).coerceIn(0f, 1f)
                                )

                                draftQuad = when (pickedHandle) {
                                    0 -> q.copy(topLeft = movePt(q.topLeft))
                                    1 -> q.copy(topRight = movePt(q.topRight))
                                    2 -> q.copy(bottomRight = movePt(q.bottomRight))
                                    3 -> q.copy(bottomLeft = movePt(q.bottomLeft))
                                    4 -> q.copy(
                                        topLeft = q.topLeft.copy(y = (q.topLeft.y + dy).coerceIn(0f, 0.9f)),
                                        topRight = q.topRight.copy(y = (q.topRight.y + dy).coerceIn(0f, 0.9f))
                                    )
                                    5 -> q.copy(
                                        topRight = q.topRight.copy(x = (q.topRight.x + dx).coerceIn(0.1f, 1f)),
                                        bottomRight = q.bottomRight.copy(x = (q.bottomRight.x + dx).coerceIn(0.1f, 1f))
                                    )
                                    6 -> q.copy(
                                        bottomLeft = q.bottomLeft.copy(y = (q.bottomLeft.y + dy).coerceIn(0.1f, 1f)),
                                        bottomRight = q.bottomRight.copy(y = (q.bottomRight.y + dy).coerceIn(0.1f, 1f))
                                    )
                                    7 -> q.copy(
                                        topLeft = q.topLeft.copy(x = (q.topLeft.x + dx).coerceIn(0f, 0.9f)),
                                        bottomLeft = q.bottomLeft.copy(x = (q.bottomLeft.x + dx).coerceIn(0f, 0.9f))
                                    )
                                    else -> q
                                }
                            }
                        }
                    } finally {
                        activeHandle = null
                        currentOnQuadChange(draftQuad)
                    }
                }
            }
    ) {
        val cw = size.width
        val ch = size.height
        val scale = minOf(cw / imageWidth.coerceAtLeast(1), ch / imageHeight.coerceAtLeast(1))
        val dw = imageWidth * scale
        val dh = imageHeight * scale
        val ox = (cw - dw) / 2f
        val oy = (ch - dh) / 2f

        fun toScreen(p: NormalizedPoint) = Offset(ox + p.x * dw, oy + p.y * dh)
        val tl = toScreen(draftQuad.topLeft)
        val tr = toScreen(draftQuad.topRight)
        val br = toScreen(draftQuad.bottomRight)
        val bl = toScreen(draftQuad.bottomLeft)

        val path = Path().apply {
            moveTo(tl.x, tl.y)
            lineTo(tr.x, tr.y)
            lineTo(br.x, br.y)
            lineTo(bl.x, bl.y)
            close()
        }

        drawPath(path = path, color = primaryColor, style = Stroke(width = 3.dp.toPx()))

        // Corner circles
        val cornerRadius = 11.dp.toPx()
        listOf(tl, tr, br, bl).forEach { pt ->
            drawCircle(color = primaryColor.copy(alpha = 0.35f), radius = cornerRadius * 1.4f, center = pt)
            drawCircle(color = primaryColor, radius = cornerRadius, center = pt)
            drawCircle(color = Color.White, radius = cornerRadius * 0.45f, center = pt)
        }

        // Edge midpoint pill handles (like Screenshot 2)
        val topMid = (tl + tr) / 2f
        val botMid = (bl + br) / 2f
        val leftMid = (tl + bl) / 2f
        val rightMid = (tr + br) / 2f

        val hW = 24.dp.toPx()
        val hH = 7.dp.toPx()
        listOf(topMid, botMid).forEach { pt ->
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pt.x - hW / 2f, pt.y - hH / 2f),
                size = Size(hW, hH),
                cornerRadius = CornerRadius(hH / 2f, hH / 2f)
            )
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(pt.x - hW / 2f, pt.y - hH / 2f),
                size = Size(hW, hH),
                cornerRadius = CornerRadius(hH / 2f, hH / 2f),
                style = Stroke(width = 2.dp.toPx())
            )
        }
        listOf(leftMid, rightMid).forEach { pt ->
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(pt.x - hH / 2f, pt.y - hW / 2f),
                size = Size(hH, hW),
                cornerRadius = CornerRadius(hH / 2f, hH / 2f)
            )
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(pt.x - hH / 2f, pt.y - hW / 2f),
                size = Size(hH, hW),
                cornerRadius = CornerRadius(hH / 2f, hH / 2f),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SaveDocumentBottomSheet(
    firstPage: ScanPageDraft,
    cachedPreview: ImageBitmap?,
    pageCount: Int,
    isSaving: Boolean,
    savingMessage: String,
    onDismiss: () -> Unit,
    onSaveAsPdf: (String) -> Unit,
    onSaveAsImages: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fileName by remember { mutableStateOf(PdfGenerator.generateDefaultFileName("Scan")) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Save Document",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 84.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (cachedPreview != null) {
                        Image(
                            bitmap = cachedPreview,
                            contentDescription = "Document preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_pdf),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = fileName.ifBlank { "Untitled" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$pageCount ${if (pageCount == 1) "page" else "pages"} • ${firstPage.filter.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("Document name") },
                singleLine = true,
                enabled = !isSaving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (isSaving) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LoadingIndicator()
                    Text(
                        text = savingMessage.ifBlank { "Creating document..." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSaveAsImages(fileName) },
                        enabled = fileName.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Save as Image")
                    }
                    Button(
                        onClick = { onSaveAsPdf(fileName) },
                        enabled = fileName.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pdf),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Save as PDF")
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterAdjustmentPanel(
    filter: ScanFilter,
    adjustments: ScanFilterAdjustments,
    enabled: Boolean,
    onAdjustmentsChanged: (ScanFilterAdjustments) -> Unit,
    onReset: () -> Unit
) {
    var localAdj by remember(filter) { mutableStateOf(adjustments) }
    val latestAdjRef = remember(filter) { object { var value = adjustments } }
    val currentOnChanged by rememberUpdatedState(onAdjustmentsChanged)

    LaunchedEffect(adjustments) {
        localAdj = adjustments
        latestAdjRef.value = adjustments
    }

    LaunchedEffect(localAdj) {
        if (localAdj != adjustments) {
            delay(80)
            currentOnChanged(localAdj)
        }
    }

    DisposableEffect(filter) {
        onDispose {
            if (latestAdjRef.value != adjustments) {
                currentOnChanged(latestAdjRef.value)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${filter.label} • Saved",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = enabled, onClick = onReset)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            AdjustmentSliderRow(
                label = "Brightness",
                valueText = "${(localAdj.brightness * 100f).roundToInt().let { if (it > 0) "+$it" else "$it" }}%",
                value = localAdj.brightness,
                valueRange = -0.35f..0.35f,
                enabled = enabled,
                onValueChange = {
                    val next = localAdj.copy(brightness = it)
                    localAdj = next
                    latestAdjRef.value = next
                },
                onValueChangeFinished = { currentOnChanged(latestAdjRef.value) }
            )

            AdjustmentSliderRow(
                label = "Contrast",
                valueText = "${(localAdj.contrast * 100f).roundToInt()}%",
                value = localAdj.contrast,
                valueRange = 0.65f..1.65f,
                enabled = enabled,
                onValueChange = {
                    val next = localAdj.copy(contrast = it)
                    localAdj = next
                    latestAdjRef.value = next
                },
                onValueChangeFinished = { currentOnChanged(latestAdjRef.value) }
            )

            AdjustmentSliderRow(
                label = "Sharpness",
                valueText = "${(localAdj.sharpness * 100f).roundToInt()}%",
                value = localAdj.sharpness,
                valueRange = 0f..1.2f,
                enabled = enabled,
                onValueChange = {
                    val next = localAdj.copy(sharpness = it)
                    localAdj = next
                    latestAdjRef.value = next
                },
                onValueChangeFinished = { currentOnChanged(latestAdjRef.value) }
            )

            if (filter == ScanFilter.ENHANCE || filter == ScanFilter.MAGIC_COLOR || filter == ScanFilter.BW) {
                AdjustmentSliderRow(
                    label = "Paper Clean",
                    valueText = "${(localAdj.cleanLevel * 100f).roundToInt()}%",
                    value = localAdj.cleanLevel,
                    valueRange = 0f..1f,
                    enabled = enabled,
                    onValueChange = {
                        val next = localAdj.copy(cleanLevel = it)
                        localAdj = next
                        latestAdjRef.value = next
                    },
                    onValueChangeFinished = { currentOnChanged(latestAdjRef.value) }
                )
            }
        }
    }
}

@Composable
private fun AdjustmentSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(68.dp)
        )
        CompactSeekBar(
            value = value,
            valueRange = valueRange,
            enabled = enabled,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valueText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Composable
private fun CompactSeekBar(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    Canvas(
        modifier = modifier
            .height(24.dp)
            .pointerInput(valueRange, enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { pos ->
                    val f = (pos.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    currentOnValueChange(valueRange.start + f * span)
                    currentOnFinished()
                }
            }
            .pointerInput(valueRange, enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragEnd = { currentOnFinished() },
                    onDragCancel = { currentOnFinished() }
                ) { change, _ ->
                    change.consume()
                    val f = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    currentOnValueChange(valueRange.start + f * span)
                }
            }
    ) {
        val cy = size.height / 2f
        val thumbR = 6.dp.toPx()
        val startX = thumbR
        val endX = (size.width - thumbR).coerceAtLeast(startX + 1f)
        val thumbX = startX + (endX - startX) * fraction
        val trackH = 3.dp.toPx()

        drawLine(
            color = trackColor,
            start = Offset(startX, cy),
            end = Offset(endX, cy),
            strokeWidth = trackH,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawLine(
            color = if (enabled) activeColor else trackColor,
            start = Offset(startX, cy),
            end = Offset(thumbX, cy),
            strokeWidth = trackH,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawCircle(
            color = if (enabled) activeColor else trackColor,
            radius = thumbR,
            center = Offset(thumbX, cy)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ScanPreviewScreenPreview() {
    PDF616Theme {
        ScanPreviewScreen(
            pages = listOf(
                ScanPageDraft(
                    id = "1",
                    imageUri = "content://preview/1".toUri(),
                    filter = ScanFilter.ENHANCE
                )
            ),
            isSaving = false,
            savingMessage = "",
            onBack = {},
            onAddMorePages = {},
            onUpdatePageFilter = { _, _ -> },
            onUpdatePageAdjustments = { _, _ -> },
            onResetPageAdjustments = {},
            onUpdatePageQuad = { _, _ -> },
            onApplyFilterToAll = { _, _ -> },
            onRotatePage = {},
            onDeletePage = {},
            onSaveAsPdf = {},
            onSaveAsImages = {}
        )
    }
}
