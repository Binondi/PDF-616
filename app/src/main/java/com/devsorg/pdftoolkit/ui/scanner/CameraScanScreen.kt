package com.devsorg.pdftoolkit.ui.scanner

import android.content.Context
import android.net.Uri
import android.view.MotionEvent
import android.view.ViewGroup
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview as CameraPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.abs

private object ScannerModePrefs {
    private const val PREFS_NAME = "pdf616_scanner_prefs"
    private const val KEY_AUTO_CAPTURE = "auto_capture_enabled"

    fun isAutoCapture(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_AUTO_CAPTURE, false) // Manual is default!

    fun setAutoCapture(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit {
            putBoolean(KEY_AUTO_CAPTURE, enabled)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CameraScanScreen(
    onClose: () -> Unit,
    onGalleryClick: () -> Unit,
    onFinishCapture: (List<Uri>) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isAutoCapture by remember { mutableStateOf(ScannerModePrefs.isAutoCapture(context)) }
    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var isCapturing by remember { mutableStateOf(false) }
    var autoStatusText by remember { mutableStateOf("Align document in frame") }
    val capturedUris = remember { mutableStateListOf<Uri>() }

    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    fun triggerCapture() {
        if (isCapturing) return
        isCapturing = true
        val scanDir = File(context.cacheDir, "cam_captures").apply { mkdirs() }
        val photoFile = File(scanDir, "cap_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()
        imageCapture.flashMode = flashMode

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    capturedUris.add(Uri.fromFile(photoFile))
                    isCapturing = false
                    autoStatusText = "Captured! Ready for next page"
                }

                override fun onError(exception: ImageCaptureException) {
                    isCapturing = false
                    autoStatusText = "Capture failed, try again"
                }
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            cameraExecutor.shutdown()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Live 3:4 CameraX Preview + Clean Corner Guide Overlay
        val guideColor = MaterialTheme.colorScheme.primary
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .align(Alignment.Center)
        ) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = PreviewView.ScaleType.FIT_CENTER
                    }

                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = CameraPreview.Builder().build().also {
                            it.surfaceProvider = previewView.surfaceProvider
                        }

                        val analyzer = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()

                        var steadyFrames = 0
                        var prevMean = -1
                        var lastCaptureAt = 0L
                        val mainExecutor = ContextCompat.getMainExecutor(ctx)

                        analyzer.setAnalyzer(cameraExecutor) { imageProxy: ImageProxy ->
                            if (isAutoCapture && !isCapturing) {
                                val now = System.currentTimeMillis()
                                if (now - lastCaptureAt > 2500L) {
                                    val mean = sampleLumaMean(imageProxy)
                                    if (prevMean >= 0 && abs(mean - prevMean) <= 4) {
                                        steadyFrames++
                                        if (steadyFrames >= 6) {
                                            steadyFrames = 0
                                            lastCaptureAt = now
                                            mainExecutor.execute {
                                                autoStatusText = "Capturing..."
                                                triggerCapture()
                                            }
                                        } else {
                                            mainExecutor.execute {
                                                autoStatusText = "Hold steady..."
                                            }
                                        }
                                    } else {
                                        steadyFrames = 0
                                        mainExecutor.execute {
                                            autoStatusText = "Align document in frame"
                                        }
                                    }
                                    prevMean = mean
                                }
                            }
                            imageProxy.close()
                        }

                        runCatching {
                            cameraProvider.unbindAll()
                            val camera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture,
                                analyzer
                            )
                            previewView.setOnTouchListener { view, event ->
                                if (event.action == MotionEvent.ACTION_UP) {
                                    val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                                    val action = FocusMeteringAction.Builder(point).build()
                                    camera.cameraControl.startFocusAndMetering(action)
                                    view.performClick()
                                }
                                true
                            }
                        }
                    }, ContextCompat.getMainExecutor(ctx))

                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = 24.dp.toPx()
                val cornerLen = 30.dp.toPx()
                val left = pad
                val right = size.width - pad
                val top = pad
                val bottom = size.height - pad
                val strokeWidth = 3.dp.toPx()
                val bracketColor = guideColor.copy(alpha = 0.72f)

                drawLine(bracketColor, Offset(left, top), Offset(left + cornerLen, top), strokeWidth)
                drawLine(bracketColor, Offset(left, top), Offset(left, top + cornerLen), strokeWidth)
                drawLine(bracketColor, Offset(right, top), Offset(right - cornerLen, top), strokeWidth)
                drawLine(bracketColor, Offset(right, top), Offset(right, top + cornerLen), strokeWidth)
                drawLine(bracketColor, Offset(left, bottom), Offset(left + cornerLen, bottom), strokeWidth)
                drawLine(bracketColor, Offset(left, bottom), Offset(left, bottom - cornerLen), strokeWidth)
                drawLine(bracketColor, Offset(right, bottom), Offset(right - cornerLen, bottom), strokeWidth)
                drawLine(bracketColor, Offset(right, bottom), Offset(right, bottom - cornerLen), strokeWidth)
            }
        }

        // Top Bar (App-Themed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onClose,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close scanner")
            }

            if (isCapturing || isAutoCapture) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                    shape = CircleShape
                ) {
                    Text(
                        text = if (isCapturing) "Capturing..." else autoStatusText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }

            FilledTonalIconButton(
                onClick = {
                    flashMode = when (flashMode) {
                        ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                        ImageCapture.FLASH_MODE_ON -> ImageCapture.FLASH_MODE_OFF
                        else -> ImageCapture.FLASH_MODE_AUTO
                    }
                },
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                val flashIcon = when (flashMode) {
                    ImageCapture.FLASH_MODE_ON -> Icons.Rounded.FlashOn
                    ImageCapture.FLASH_MODE_OFF -> Icons.Rounded.FlashOff
                    else -> Icons.Rounded.FlashAuto
                }
                Icon(flashIcon, contentDescription = "Flash mode")
            }
        }

        // Bottom Controls (100% App-Themed + Persisted Manual/Auto Toggle)
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Manual (Default) / Auto Capture Selector (Persisted)
                ButtonGroup(
                    overflowIndicator = { menuState ->
                        ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                    }
                ) {
                    customItem(
                        buttonGroupContent = {
                            ToggleButton(
                                checked = !isAutoCapture,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        isAutoCapture = false
                                        ScannerModePrefs.setAutoCapture(context, false)
                                    }
                                },
                                shapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Manual")
                            }
                        },
                        menuContent = {}
                    )
                    customItem(
                        buttonGroupContent = {
                            ToggleButton(
                                checked = isAutoCapture,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        isAutoCapture = true
                                        ScannerModePrefs.setAutoCapture(context, true)
                                    }
                                },
                                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoMode,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Auto")
                            }
                        },
                        menuContent = {}
                    )
                }

                // Gallery | Shutter | Next (Page Count)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(
                        onClick = onGalleryClick,
                        modifier = Modifier.size(50.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Import from gallery"
                        )
                    }

                    // App-Themed Shutter Button
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .border(
                                BorderStroke(4.dp, MaterialTheme.colorScheme.primary),
                                CircleShape
                            )
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isCapturing) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                            .clickable(enabled = !isCapturing) { triggerCapture() }
                    )

                    if (capturedUris.isNotEmpty()) {
                        Button(
                            onClick = { onFinishCapture(capturedUris.toList()) },
                            enabled = !isCapturing,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            shape = CircleShape
                        ) {
                            Text(
                                text = "Next (${capturedUris.size})",
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Proceed to preview",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(50.dp))
                    }
                }
            }
        }

        if (isCapturing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LoadingIndicator()
                    Text(
                        text = "Capturing document...",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private fun sampleLumaMean(image: ImageProxy): Int {
    val plane = image.planes.firstOrNull() ?: return 0
    val buffer = plane.buffer
    val step = 128
    var sum = 0L
    var count = 0
    var i = 0
    val limit = buffer.remaining()
    while (i < limit) {
        sum += (buffer.get(i).toInt() and 0xFF)
        count++
        i += step
    }
    return if (count > 0) (sum / count).toInt() else 0
}

