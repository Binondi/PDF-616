package com.devsorg.pdftoolkit

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.devsorg.pdftoolkit.model.PdfCategory
import com.devsorg.pdftoolkit.model.PdfDocumentItem
import com.devsorg.pdftoolkit.ui.home.HomeScreen
import com.devsorg.pdftoolkit.ui.home.HomeViewModel
import com.devsorg.pdftoolkit.ui.scanner.CameraScanScreen
import com.devsorg.pdftoolkit.ui.scanner.ScanPreviewScreen
import com.devsorg.pdftoolkit.ui.settings.SettingsScreen
import com.devsorg.pdftoolkit.ui.theme.PDF616Theme
import com.devsorg.pdftoolkit.ui.theme.ThemePreferences
import com.devsorg.pdftoolkit.ui.theme.resolveDarkTheme
import com.devsorg.pdftoolkit.ui.tools.CompressPdfDialog
import com.devsorg.pdftoolkit.ui.tools.DuplicateCleanerSheet
import com.devsorg.pdftoolkit.ui.tools.IdCardPdfDialog
import com.devsorg.pdftoolkit.ui.tools.MergePdfsDialog
import com.devsorg.pdftoolkit.ui.tools.PdfToolAction
import com.devsorg.pdftoolkit.ui.tools.SplitPdfDialog
import com.devsorg.pdftoolkit.ui.tools.ToolsBottomSheet
import com.devsorg.pdftoolkit.ui.viewer.PdfViewerScreen
import kotlinx.coroutines.launch

private enum class ActiveScreen {
    HOME,
    CAMERA_SCAN,
    SCAN_PREVIEW,
    PDF_VIEWER,
    SETTINGS
}

class MainActivity : ComponentActivity() {

    private var pendingIncomingIntent by mutableStateOf<Intent?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingIncomingIntent = intent
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingIncomingIntent = intent
        enableEdgeToEdge()
        setContent {
            val themePreferences = remember { ThemePreferences(this) }
            var themeSettings by remember { mutableStateOf(themePreferences.load()) }
            var showSettingsScreen by remember { mutableStateOf(false) }
            val isDarkTheme = resolveDarkTheme(themeSettings.themeMode)

            LaunchedEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT
                    ) { isDarkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        AndroidColor.TRANSPARENT,
                        AndroidColor.TRANSPARENT
                    ) { isDarkTheme }
                )
            }

            PDF616Theme(
                themeMode = themeSettings.themeMode,
                themePalette = themeSettings.themePalette,
                dynamicColor = themeSettings.dynamicColor
            ) {
                val context = LocalContext.current
                val homeViewModel: HomeViewModel = viewModel()
                val uiState by homeViewModel.uiState.collectAsState()
                val snackbarHostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                var showCameraScanner by remember { mutableStateOf(false) }
                var viewingDocument by remember { mutableStateOf<PdfDocumentItem?>(null) }
                var showToolsSheet by remember { mutableStateOf(false) }
                var activeToolAction by remember { mutableStateOf<PdfToolAction?>(null) }
                var idFrontUri by remember { mutableStateOf<Uri?>(null) }
                var idBackUri by remember { mutableStateOf<Uri?>(null) }
                var pickingIdFront by remember { mutableStateOf(true) }

                BackHandler(
                    enabled = uiState.scanPreviewPages.isNotEmpty() ||
                        showCameraScanner ||
                        viewingDocument != null ||
                        showSettingsScreen
                ) {
                    when {
                        uiState.scanPreviewPages.isNotEmpty() -> homeViewModel.discardScanPreview()
                        showCameraScanner -> showCameraScanner = false
                        viewingDocument != null -> viewingDocument = null
                        showSettingsScreen -> showSettingsScreen = false
                    }
                }

                LaunchedEffect(pendingIncomingIntent) {
                    val incoming = pendingIncomingIntent ?: return@LaunchedEffect
                    pendingIncomingIntent = null
                    val action = incoming.action
                    val type = incoming.type.orEmpty()
                    when (action) {
                        Intent.ACTION_VIEW -> {
                            val pdfUri = incoming.data
                            if (pdfUri != null) {
                                viewingDocument = PdfDocumentItem(
                                    id = pdfUri.toString(),
                                    title = pdfUri.lastPathSegment?.removeSuffix(".pdf") ?: "Shared PDF",
                                    uri = pdfUri,
                                    sizeBytes = 0L,
                                    pageCount = 0,
                                    lastModified = System.currentTimeMillis(),
                                    category = PdfCategory.OTHER,
                                    sourceLabel = "Shared"
                                )
                            }
                        }

                        Intent.ACTION_SEND -> {
                            val streamUri = IntentCompat.getParcelableExtra(
                                incoming,
                                Intent.EXTRA_STREAM,
                                Uri::class.java
                            )
                            if (streamUri != null) {
                                if (type == "application/pdf") {
                                    viewingDocument = PdfDocumentItem(
                                        id = streamUri.toString(),
                                        title = streamUri.lastPathSegment?.removeSuffix(".pdf") ?: "Shared PDF",
                                        uri = streamUri,
                                        sizeBytes = 0L,
                                        pageCount = 0,
                                        lastModified = System.currentTimeMillis(),
                                        category = PdfCategory.OTHER,
                                        sourceLabel = "Shared"
                                    )
                                } else if (type.startsWith("image/")) {
                                    homeViewModel.startGalleryPreview(listOf(streamUri))
                                }
                            }
                        }

                        Intent.ACTION_SEND_MULTIPLE -> {
                            if (type.startsWith("image/")) {
                                val uris = IntentCompat.getParcelableArrayListExtra(
                                    incoming,
                                    Intent.EXTRA_STREAM,
                                    Uri::class.java
                                ).orEmpty()
                                if (uris.isNotEmpty()) {
                                    homeViewModel.startGalleryPreview(uris)
                                }
                            }
                        }
                    }
                }

                val cameraPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        showCameraScanner = true
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("Camera permission is needed to scan documents")
                        }
                    }
                }

                val allFilesSettingsLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    homeViewModel.refreshDocuments()
                }

                val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        homeViewModel.refreshDocuments()
                    } else {
                        scope.launch {
                            snackbarHostState.showSnackbar("Storage permission is needed to find all device PDFs")
                        }
                    }
                }

                val requestAllDevicePdfAccess: () -> Unit = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            "package:${context.packageName}".toUri()
                        )
                        allFilesSettingsLauncher.launch(intent)
                    } else {
                        legacyStoragePermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
                    }
                }

                val openCameraScanner: () -> Unit = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        showCameraScanner = true
                    } else {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }

                val singleImagePickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        if (pickingIdFront) idFrontUri = uri else idBackUri = uri
                    }
                }

                val galleryPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30)
                ) { uris ->
                    if (uris.isNotEmpty()) {
                        showCameraScanner = false
                        homeViewModel.startGalleryPreview(uris)
                    }
                }

                val folderPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    if (uri != null) {
                        homeViewModel.onFolderConnected(uri)
                        scope.launch {
                            snackbarHostState.showSnackbar("Folder connected & PDFs organized")
                        }
                    }
                }

                val sharePdf: (PdfDocumentItem) -> Unit = { doc ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, doc.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(
                        Intent.createChooser(shareIntent, "Share ${doc.title}")
                    )
                }

                val shareMultiplePdfs: (List<PdfDocumentItem>) -> Unit = { docs ->
                    if (docs.size == 1) {
                        sharePdf(docs.first())
                    } else if (docs.size > 1) {
                        val uris = ArrayList(docs.map { it.uri })
                        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                            type = "application/pdf"
                            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(
                            Intent.createChooser(shareIntent, "Share ${docs.size} PDFs")
                        )
                    }
                }

                val activeScreen = when {
                    uiState.scanPreviewPages.isNotEmpty() -> ActiveScreen.SCAN_PREVIEW
                    showCameraScanner -> ActiveScreen.CAMERA_SCAN
                    viewingDocument != null -> ActiveScreen.PDF_VIEWER
                    showSettingsScreen -> ActiveScreen.SETTINGS
                    else -> ActiveScreen.HOME
                }

                val bgColorArgb = MaterialTheme.colorScheme.background.toArgb()
                LaunchedEffect(bgColorArgb) {
                    window.setBackgroundDrawable(ColorDrawable(bgColorArgb))
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    AnimatedContent(
                        targetState = activeScreen,
                        transitionSpec = {
                            if (targetState != ActiveScreen.HOME) {
                                (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                                    (slideOutHorizontally { -it / 6 } + fadeOut())
                            } else {
                                (slideInHorizontally { -it / 6 } + fadeIn()) togetherWith
                                    (slideOutHorizontally { it / 4 } + fadeOut())
                            }
                        },
                        label = "screen_transition"
                    ) { screen ->
                        when (screen) {
                            ActiveScreen.CAMERA_SCAN -> {
                                CameraScanScreen(
                                    onClose = { showCameraScanner = false },
                                    onGalleryClick = {
                                        galleryPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onFinishCapture = { uris ->
                                        showCameraScanner = false
                                        homeViewModel.startCameraPreview(uris)
                                    }
                                )
                            }

                            ActiveScreen.SCAN_PREVIEW -> {
                                ScanPreviewScreen(
                                    pages = uiState.scanPreviewPages,
                                    isSaving = uiState.isSavingPdf,
                                    savingMessage = uiState.savingMessage,
                                    onBack = homeViewModel::discardScanPreview,
                                    onAddMorePages = {
                                        galleryPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onUpdatePageFilter = homeViewModel::updatePageFilter,
                                    onUpdatePageAdjustments = homeViewModel::updatePageAdjustments,
                                    onResetPageAdjustments = homeViewModel::resetPageAdjustments,
                                    onUpdatePageQuad = homeViewModel::updatePageQuad,
                                    onApplyFilterToAll = homeViewModel::applyFilterToAll,
                                    onRotatePage = homeViewModel::rotatePage,
                                    onDeletePage = homeViewModel::deletePreviewPage,
                                    onSaveAsPdf = { fileName ->
                                        homeViewModel.savePreviewAsPdf(fileName) { result ->
                                            scope.launch {
                                                result.onSuccess { savedName ->
                                                    snackbarHostState.showSnackbar("Saved $savedName")
                                                }.onFailure { err ->
                                                    snackbarHostState.showSnackbar(
                                                        err.localizedMessage ?: "Failed to save PDF"
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onSaveAsImages = { fileName ->
                                        homeViewModel.savePreviewAsImages(fileName) { result ->
                                            scope.launch {
                                                result.onSuccess { msg ->
                                                    snackbarHostState.showSnackbar(msg)
                                                }.onFailure { err ->
                                                    snackbarHostState.showSnackbar(
                                                        err.localizedMessage ?: "Failed to save image(s)"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                            }

                            ActiveScreen.PDF_VIEWER -> {
                                val activeDoc = viewingDocument
                                if (activeDoc != null) {
                                    PdfViewerScreen(
                                        document = activeDoc,
                                        onBack = { viewingDocument = null },
                                        onShare = sharePdf,
                                        onRename = { newName ->
                                            homeViewModel.renameDocument(activeDoc, newName) { result ->
                                                scope.launch {
                                                    result.onSuccess { updated ->
                                                        viewingDocument = updated
                                                        snackbarHostState.showSnackbar("Renamed to ${updated.title}.pdf")
                                                    }.onFailure { error ->
                                                        snackbarHostState.showSnackbar(
                                                            error.localizedMessage ?: "Unable to rename PDF"
                                                        )
                                                    }
                                                }
                                            }
                                        },
                                        onDelete = {
                                            homeViewModel.deleteDocument(activeDoc) { result ->
                                                scope.launch {
                                                    result.onSuccess {
                                                        viewingDocument = null
                                                        snackbarHostState.showSnackbar("Deleted ${activeDoc.title}.pdf")
                                                    }.onFailure { error ->
                                                        snackbarHostState.showSnackbar(
                                                            error.localizedMessage ?: "Unable to delete PDF"
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    )
                                }
                            }

                            ActiveScreen.SETTINGS -> {
                                SettingsScreen(
                                    themeSettings = themeSettings,
                                    onUpdateThemeSettings = { updated ->
                                        themeSettings = updated
                                        themePreferences.save(updated)
                                    },
                                    onBack = { showSettingsScreen = false }
                                )
                            }

                            ActiveScreen.HOME -> {
                                HomeScreen(
                                    uiState = uiState,
                                    snackbarHostState = snackbarHostState,
                                    onSelectLibrarySection = homeViewModel::selectLibrarySection,
                                    onSelectCategory = homeViewModel::selectCategory,
                                    onSearchQueryChange = homeViewModel::updateSearchQuery,
                                    onViewStyleChange = homeViewModel::setViewStyle,
                                    onCategoryLayoutChange = homeViewModel::setCategoryLayout,
                                    onSortFieldChange = homeViewModel::setSortField,
                                    onSortAscendingChange = homeViewModel::setSortAscending,
                                    onGrantAllFilesAccessClick = requestAllDevicePdfAccess,
                                    onConnectFolderClick = { folderPickerLauncher.launch(null) },
                                    onToolsClick = { showToolsSheet = true },
                                    onSettingsClick = { showSettingsScreen = true },
                                    onScanClick = openCameraScanner,
                                    onImportImagesClick = {
                                        galleryPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onOpenDocument = { doc -> viewingDocument = doc },
                                    onShareDocument = sharePdf,
                                    onShareDocuments = shareMultiplePdfs,
                                    onChangeCategory = { doc, newCat ->
                                        homeViewModel.changeDocumentCategory(doc, newCat)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Moved to ${newCat.label}")
                                        }
                                    },
                                    onChangeDocumentsCategory = { docs, newCat ->
                                        homeViewModel.changeDocumentsCategory(docs, newCat)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                "Moved ${docs.size} PDFs to ${newCat.label}"
                                            )
                                        }
                                    },
                                    onDeleteDocument = { doc ->
                                        homeViewModel.deleteDocument(doc) { result ->
                                            scope.launch {
                                                result.onSuccess {
                                                    snackbarHostState.showSnackbar("Deleted ${doc.title}.pdf")
                                                }.onFailure { err ->
                                                    snackbarHostState.showSnackbar(
                                                        err.localizedMessage ?: "Unable to delete PDF"
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onDeleteDocuments = { docs ->
                                        homeViewModel.deleteDocuments(docs) { deleted, failed ->
                                            scope.launch {
                                                val msg = if (failed == 0) {
                                                    "Deleted $deleted PDF(s)"
                                                } else {
                                                    "Deleted $deleted PDF(s), $failed failed"
                                                }
                                                snackbarHostState.showSnackbar(msg)
                                            }
                                        }
                                    },
                                    onMergeDocuments = { docs, name ->
                                        homeViewModel.mergeDocuments(docs, name) { result ->
                                            scope.launch {
                                                result.onSuccess { msg ->
                                                    snackbarHostState.showSnackbar(msg)
                                                }.onFailure { err ->
                                                    snackbarHostState.showSnackbar(
                                                        err.localizedMessage ?: "Merge failed"
                                                    )
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    if (uiState.isPreparingScan) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.45f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LoadingIndicator()
                                Text(
                                    text = "Detecting document edges...",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                if (showToolsSheet) {
                    ToolsBottomSheet(
                        onDismiss = { showToolsSheet = false },
                        onSelectTool = { tool ->
                            showToolsSheet = false
                            if (tool != PdfToolAction.ID_CARD && uiState.allDocuments.isEmpty()) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Add or connect PDFs first")
                                }
                            } else {
                                if (tool == PdfToolAction.ID_CARD) {
                                    idFrontUri = null
                                    idBackUri = null
                                } else if (tool == PdfToolAction.FIND_DUPLICATES) {
                                    homeViewModel.scanForDuplicates()
                                }
                                activeToolAction = tool
                            }
                        }
                    )
                }

                when (activeToolAction) {
                    PdfToolAction.MERGE -> {
                        MergePdfsDialog(
                            documents = uiState.allDocuments,
                            isProcessing = uiState.isSavingPdf,
                            onDismiss = { activeToolAction = null },
                            onConfirmMerge = { selected, name ->
                                homeViewModel.mergeDocuments(selected, name) { result ->
                                    scope.launch {
                                        result.onSuccess { msg ->
                                            activeToolAction = null
                                            snackbarHostState.showSnackbar(msg)
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar(
                                                err.localizedMessage ?: "Merge failed"
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }

                    PdfToolAction.SPLIT -> {
                        SplitPdfDialog(
                            documents = uiState.allDocuments,
                            isProcessing = uiState.isSavingPdf,
                            onDismiss = { activeToolAction = null },
                            onConfirmSplit = { doc, pages, name ->
                                homeViewModel.splitDocument(doc, pages, name) { result ->
                                    scope.launch {
                                        result.onSuccess { msg ->
                                            activeToolAction = null
                                            snackbarHostState.showSnackbar(msg)
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar(
                                                err.localizedMessage ?: "Split failed"
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }

                    PdfToolAction.COMPRESS -> {
                        CompressPdfDialog(
                            documents = uiState.allDocuments,
                            isProcessing = uiState.isSavingPdf,
                            onDismiss = { activeToolAction = null },
                            onConfirmCompress = { doc, name ->
                                homeViewModel.compressDocument(doc, name) { result ->
                                    scope.launch {
                                        result.onSuccess { msg ->
                                            activeToolAction = null
                                            snackbarHostState.showSnackbar(msg)
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar(
                                                err.localizedMessage ?: "Compression failed"
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }

                    PdfToolAction.ID_CARD -> {
                        IdCardPdfDialog(
                            frontUri = idFrontUri,
                            backUri = idBackUri,
                            isProcessing = uiState.isSavingPdf,
                            onPickFront = {
                                pickingIdFront = true
                                singleImagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onPickBack = {
                                pickingIdFront = false
                                singleImagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onDismiss = { activeToolAction = null },
                            onConfirmCreate = { name ->
                                val front = idFrontUri ?: return@IdCardPdfDialog
                                val back = idBackUri ?: return@IdCardPdfDialog
                                homeViewModel.createIdCardPdf(front, back, name) { result ->
                                    scope.launch {
                                        result.onSuccess { msg ->
                                            activeToolAction = null
                                            snackbarHostState.showSnackbar(msg)
                                        }.onFailure { err ->
                                            snackbarHostState.showSnackbar(
                                                err.localizedMessage ?: "ID Card creation failed"
                                            )
                                        }
                                    }
                                }
                            }
                        )
                    }

                    PdfToolAction.FIND_DUPLICATES -> {
                        DuplicateCleanerSheet(
                            groups = uiState.duplicateGroups,
                            isScanning = uiState.isScanningDuplicates,
                            onDismiss = { activeToolAction = null },
                            onDeleteSelected = { docsToDelete ->
                                homeViewModel.deleteDocuments(docsToDelete) { deleted, failed ->
                                    scope.launch {
                                        activeToolAction = null
                                        val msg = if (failed == 0) {
                                            "Removed $deleted duplicate PDF(s)"
                                        } else {
                                            "Removed $deleted duplicate(s), $failed failed"
                                        }
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                }
                            }
                        )
                    }

                    null -> Unit
                }
            }
        }
    }
}
