package com.devsorg.pdftoolkit.ui.home

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMerge
import androidx.compose.material.icons.automirrored.rounded.DriveFileMove
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewStream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Precision
import com.devsorg.pdftoolkit.R
import com.devsorg.pdftoolkit.data.PdfGenerator
import com.devsorg.pdftoolkit.model.PdfCategory
import com.devsorg.pdftoolkit.model.PdfDocumentItem
import com.devsorg.pdftoolkit.ui.components.ExpressiveActionRow
import com.devsorg.pdftoolkit.ui.components.ExpressiveGroupedContainer
import com.devsorg.pdftoolkit.ui.components.expressiveItemShape
import com.devsorg.pdftoolkit.ui.theme.PDF616Theme
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    snackbarHostState: SnackbarHostState,
    onSelectLibrarySection: (LibrarySection) -> Unit,
    onSelectCategory: (PdfCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onViewStyleChange: (ViewStyle) -> Unit,
    onCategoryLayoutChange: (CategoryLayout) -> Unit,
    onSortFieldChange: (SortField) -> Unit,
    onSortAscendingChange: (Boolean) -> Unit,
    onGrantAllFilesAccessClick: () -> Unit,
    onConnectFolderClick: () -> Unit,
    onToolsClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onScanClick: () -> Unit,
    onImportImagesClick: () -> Unit,
    onOpenDocument: (PdfDocumentItem) -> Unit,
    onShareDocument: (PdfDocumentItem) -> Unit,
    onShareDocuments: (List<PdfDocumentItem>) -> Unit,
    onChangeCategory: (PdfDocumentItem, PdfCategory) -> Unit,
    onChangeDocumentsCategory: (List<PdfDocumentItem>, PdfCategory) -> Unit,
    onDeleteDocument: (PdfDocumentItem) -> Unit,
    onDeleteDocuments: (List<PdfDocumentItem>) -> Unit,
    onMergeDocuments: (List<PdfDocumentItem>, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchExpanded by remember { mutableStateOf(false) }
    var showViewSortSheet by remember { mutableStateOf(false) }
    var showImportMenu by remember { mutableStateOf(false) }
    var actionTargetDoc by remember { mutableStateOf<PdfDocumentItem?>(null) }
    var categoryPickerDocs by remember { mutableStateOf<List<PdfDocumentItem>>(emptyList()) }
    var deleteConfirmDocs by remember { mutableStateOf<List<PdfDocumentItem>>(emptyList()) }
    var mergeConfirmDocs by remember { mutableStateOf<List<PdfDocumentItem>>(emptyList()) }

    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    var isScanBarVisible by remember { mutableStateOf(true) }

    LaunchedEffect(uiState.viewStyle, listState, gridState) {
        var prevIndex = 0
        var prevOffset = 0
        snapshotFlow {
            if (uiState.viewStyle == ViewStyle.GRID) {
                gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
            } else {
                listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
            }
        }.collect { (idx, off) ->
            if (idx == 0 && off <= 8) {
                isScanBarVisible = true
            } else if (idx > prevIndex || (idx == prevIndex && off > prevOffset + 12)) {
                isScanBarVisible = false
                showImportMenu = false
            } else if (idx < prevIndex || (idx == prevIndex && off < prevOffset - 12)) {
                isScanBarVisible = true
            }
            prevIndex = idx
            prevOffset = off
        }
    }

    val selectedIds = remember { mutableStateListOf<String>() }
    val isSelectionMode = selectedIds.isNotEmpty()
    val selectedDocs = remember(uiState.allDocuments, selectedIds.toList()) {
        val idSet = selectedIds.toSet()
        uiState.allDocuments.filter { it.id in idSet }
    }

    BackHandler(enabled = isSelectionMode) {
        selectedIds.clear()
    }

    fun toggleSelection(docId: String) {
        if (docId in selectedIds) {
            selectedIds.remove(docId)
        } else {
            selectedIds.add(docId)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (!isSelectionMode) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    LibrarySection.entries.forEach { section ->
                        val selected = uiState.librarySection == section
                        val icon = if (section == LibrarySection.MY_SCANS) {
                            Icons.Rounded.DocumentScanner
                        } else {
                            Icons.Rounded.Folder
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectLibrarySection(section) },
                            icon = { Icon(imageVector = icon, contentDescription = null) },
                            label = { Text(section.label) }
                        )
                    }
                }
            }
        },
        topBar = {
            if (isSelectionMode) {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = { selectedIds.clear() }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear selection"
                            )
                        }
                    },
                    title = {
                        Text(
                            text = "${selectedIds.size} selected",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    actions = {
                        IconButton(onClick = {
                            val visibleIds = uiState.filteredDocuments.map { it.id }
                            if (selectedIds.size == visibleIds.size && visibleIds.isNotEmpty()) {
                                selectedIds.clear()
                            } else {
                                selectedIds.clear()
                                selectedIds.addAll(visibleIds)
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.SelectAll,
                                contentDescription = "Select all"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            } else {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {

                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${uiState.allDocuments.size} PDFs organized",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            searchExpanded = !searchExpanded
                            if (!searchExpanded) onSearchQueryChange("")
                        }) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search PDFs"
                            )
                        }
                        IconButton(onClick = { showViewSortSheet = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Library layout & sort"
                            )
                        }
                        IconButton(onClick = onSettingsClick) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = searchExpanded && !isSelectionMode) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        placeholder = { Text("Search by name, folder, or category") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = CircleShape
                    )
                }

                CategorySection(
                    layout = uiState.categoryLayout,
                    selectedCategory = uiState.selectedCategory,
                    categoryCounts = uiState.categoryCounts,
                    onSelectCategory = onSelectCategory
                )

                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LoadingIndicator()
                            Text(
                                text = "Organizing your PDFs...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (uiState.viewStyle == ViewStyle.GRID) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 8.dp,
                            bottom = 112.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.librarySection == LibrarySection.ALL_PDFS &&
                            !uiState.hasAllDevicePdfAccess &&
                            uiState.connectedFoldersCount == 0 &&
                            !isSelectionMode
                        ) {
                            item(
                                key = "connect_folders_banner",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = { "banner" }
                            ) {
                                ConnectFoldersCard(
                                    onGrantAllFilesAccessClick = onGrantAllFilesAccessClick,
                                    onConnectFolderClick = onConnectFolderClick,
                                    onImportImagesClick = onImportImagesClick,
                                    onToolsClick = onToolsClick
                                )
                            }
                        }

                        if (uiState.filteredDocuments.isEmpty()) {
                            item(
                                key = "empty_state",
                                span = { GridItemSpan(maxLineSpan) },
                                contentType = { "empty" }
                            ) {
                                EmptyDocumentsState(
                                    selectedCategory = uiState.selectedCategory,
                                    hasQuery = uiState.searchQuery.isNotBlank(),
                                    onScanClick = onScanClick,
                                    onConnectFolderClick = onConnectFolderClick,
                                    onImportImagesClick = onImportImagesClick
                                )
                            }
                        } else {
                            items(
                                items = uiState.filteredDocuments,
                                key = { it.id },
                                contentType = { "pdf_grid" }
                            ) { document ->
                                val isSelected = document.id in selectedIds
                                PdfGridTile(
                                    document = document,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (isSelectionMode) {
                                            toggleSelection(document.id)
                                        } else {
                                            onOpenDocument(document)
                                        }
                                    },
                                    onLongClick = { toggleSelection(document.id) },
                                    onMoreClick = { actionTargetDoc = document }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = 112.dp
                        )
                    ) {
                        if (uiState.librarySection == LibrarySection.ALL_PDFS &&
                            !uiState.hasAllDevicePdfAccess &&
                            uiState.connectedFoldersCount == 0 &&
                            !isSelectionMode
                        ) {
                            item(key = "connect_folders_banner", contentType = "banner") {
                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                                    ConnectFoldersCard(
                                        onGrantAllFilesAccessClick = onGrantAllFilesAccessClick,
                                        onConnectFolderClick = onConnectFolderClick,
                                        onImportImagesClick = onImportImagesClick,
                                        onToolsClick = onToolsClick
                                    )
                                }
                            }
                        }

                        if (uiState.filteredDocuments.isEmpty()) {
                            item(key = "empty_state", contentType = "empty") {
                                EmptyDocumentsState(
                                    selectedCategory = uiState.selectedCategory,
                                    hasQuery = uiState.searchQuery.isNotBlank(),
                                    onScanClick = onScanClick,
                                    onConnectFolderClick = onConnectFolderClick,
                                    onImportImagesClick = onImportImagesClick
                                )
                            }
                        } else {
                            items(
                                items = uiState.filteredDocuments,
                                key = { it.id },
                                contentType = { "pdf_row" }
                            ) { document ->
                                val isSelected = document.id in selectedIds
                                PdfDocumentRow(
                                    document = document,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = isSelected,
                                    onClick = {
                                        if (isSelectionMode) {
                                            toggleSelection(document.id)
                                        } else {
                                            onOpenDocument(document)
                                        }
                                    },
                                    onLongClick = { toggleSelection(document.id) },
                                    onMoreClick = { actionTargetDoc = document }
                                )
                            }
                        }
                    }
                }
            }

            if (isSelectionMode) {
                HorizontalFloatingToolbar(
                    expanded = true,
                    floatingActionButton = {
                        FloatingToolbarDefaults.VibrantFloatingActionButton(
                            onClick = {
                                if (selectedDocs.isNotEmpty()) {
                                    onShareDocuments(selectedDocs)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Share selected"
                            )
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 16.dp),
                    content = {
                        if (selectedDocs.size >= 2) {
                            IconButton(onClick = { mergeConfirmDocs = selectedDocs }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.CallMerge,
                                    contentDescription = "Merge selected"
                                )
                            }
                        }
                        IconButton(onClick = { categoryPickerDocs = selectedDocs }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.DriveFileMove,
                                contentDescription = "Move selected to category"
                            )
                        }
                        IconButton(onClick = { deleteConfirmDocs = selectedDocs }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete selected"
                            )
                        }
                    }
                )
            } else {
                AnimatedVisibility(
                    visible = isScanBarVisible,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 16.dp)
                ) {
                    val fabColors = FloatingToolbarDefaults.vibrantFloatingToolbarColors()
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalFloatingToolbar(
                            expanded = true,
                            content = {
                                IconButton(onClick = {
                                    showImportMenu = false
                                    onToolsClick()
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = "PDF Tools"
                                    )
                                }
                                IconButton(onClick = onImportImagesClick) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = "Import photos"
                                    )
                                }
                            }
                        )
                        FloatingActionButton(
                            onClick = {
                                showImportMenu = false
                                onScanClick()
                            },
                            shape = RoundedCornerShape(22.dp),
                            containerColor = fabColors.fabContainerColor,
                            contentColor = fabColors.fabContentColor,
                            modifier = Modifier.size(74.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DocumentScanner,
                                contentDescription = "Scan document",
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Library Layout & Sort Sheet
    if (showViewSortSheet) {
        ModalBottomSheet(
            onDismissRequest = { showViewSortSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Text(
                    text = "Library Layout",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Documents",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ViewStyle.entries.forEach { style ->
                            val selected = uiState.viewStyle == style
                            val tileIcon = if (style == ViewStyle.GRID) {
                                Icons.Rounded.GridView
                            } else {
                                Icons.AutoMirrored.Rounded.ViewList
                            }
                            Surface(
                                onClick = { onViewStyleChange(style) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = tileIcon,
                                        contentDescription = null,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = style.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Categories",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CategoryLayout.entries.forEach { layout ->
                            val selected = uiState.categoryLayout == layout
                            val tileIcon = if (layout == CategoryLayout.HORIZONTAL) {
                                Icons.Rounded.ViewStream
                            } else {
                                Icons.Rounded.ViewAgenda
                            }
                            Surface(
                                onClick = { onCategoryLayoutChange(layout) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = tileIcon,
                                        contentDescription = null,
                                        tint = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                    Text(
                                        text = layout.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Order by",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilterChip(
                            selected = uiState.sortAscending,
                            onClick = { onSortAscendingChange(!uiState.sortAscending) },
                            shape = CircleShape,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(if (uiState.sortAscending) "Ascending" else "Descending")
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SortField.entries.forEach { field ->
                            FilterChip(
                                selected = uiState.sortField == field,
                                onClick = { onSortFieldChange(field) },
                                shape = CircleShape,
                                label = { Text(field.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Single PDF Options Sheet (including Delete)
    val targetDoc = actionTargetDoc
    if (targetDoc != null) {
        ModalBottomSheet(
            onDismissRequest = { actionTargetDoc = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = targetDoc.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                ExpressiveGroupedContainer {
                    ExpressiveActionRow(
                        title = "Open PDF",
                        painter = painterResource(R.drawable.ic_pdf),
                        shape = expressiveItemShape(0, 4),
                        onClick = {
                            actionTargetDoc = null
                            onOpenDocument(targetDoc)
                        }
                    )
                    ExpressiveActionRow(
                        title = "Share",
                        icon = Icons.Rounded.Share,
                        shape = expressiveItemShape(1, 4),
                        onClick = {
                            actionTargetDoc = null
                            onShareDocument(targetDoc)
                        }
                    )
                    ExpressiveActionRow(
                        title = "Move to Category",
                        icon = Icons.AutoMirrored.Rounded.DriveFileMove,
                        shape = expressiveItemShape(2, 4),
                        onClick = {
                            actionTargetDoc = null
                            categoryPickerDocs = listOf(targetDoc)
                        }
                    )
                    ExpressiveActionRow(
                        title = "Delete",
                        icon = Icons.Rounded.DeleteOutline,
                        shape = expressiveItemShape(3, 4),
                        onClick = {
                            actionTargetDoc = null
                            deleteConfirmDocs = listOf(targetDoc)
                        }
                    )
                }
            }
        }
    }

    // Move to Category Dialog (single or batch)
    if (categoryPickerDocs.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { categoryPickerDocs = emptyList() },
            title = { Text("Move to Category") },
            text = {
                val transparentItemColors = ListItemDefaults.colors(
                    containerColor = Color.Transparent
                )
                Column {
                    PdfCategory.entries
                        .filter { it != PdfCategory.ALL }
                        .forEach { category ->
                            ListItem(
                                headlineContent = { Text(category.label) },
                                leadingContent = {
                                    Icon(imageVector = category.icon, contentDescription = null)
                                },
                                colors = transparentItemColors,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val docsToMove = categoryPickerDocs
                                        categoryPickerDocs = emptyList()
                                        if (docsToMove.size == 1) {
                                            onChangeCategory(docsToMove.first(), category)
                                        } else {
                                            onChangeDocumentsCategory(docsToMove, category)
                                            selectedIds.clear()
                                        }
                                    }
                            )
                        }
                }
            },
            confirmButton = {
                TextButton(onClick = { categoryPickerDocs = emptyList() }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Confirmation Dialog (single or batch)
    if (deleteConfirmDocs.isNotEmpty()) {
        val count = deleteConfirmDocs.size
        AlertDialog(
            onDismissRequest = { deleteConfirmDocs = emptyList() },
            title = {
                Text(if (count == 1) "Delete PDF?" else "Delete $count PDFs?")
            },
            text = {
                val message = if (count == 1) {
                    "This will permanently remove \"${deleteConfirmDocs.first().title}.pdf\"."
                } else {
                    "This will permanently remove $count selected PDF files."
                }
                Text(message)
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toDelete = deleteConfirmDocs
                        deleteConfirmDocs = emptyList()
                        if (toDelete.size == 1) {
                            onDeleteDocument(toDelete.first())
                            selectedIds.remove(toDelete.first().id)
                        } else {
                            onDeleteDocuments(toDelete)
                            selectedIds.clear()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmDocs = emptyList() }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Quick Merge Dialog from Multi-Selection
    if (mergeConfirmDocs.size >= 2) {
        var outputName by remember { mutableStateOf(PdfGenerator.generateDefaultFileName("Merged")) }
        AlertDialog(
            onDismissRequest = { if (!uiState.isSavingPdf) mergeConfirmDocs = emptyList() },
            title = { Text("Merge ${mergeConfirmDocs.size} PDFs") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = outputName,
                        onValueChange = { outputName = it },
                        label = { Text("Output name") },
                        suffix = { Text(".pdf") },
                        singleLine = true,
                        enabled = !uiState.isSavingPdf,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (uiState.isSavingPdf) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LoadingIndicator()
                            Text("Merging PDFs...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toMerge = mergeConfirmDocs
                        onMergeDocuments(toMerge, outputName)
                        mergeConfirmDocs = emptyList()
                        selectedIds.clear()
                    },
                    enabled = !uiState.isSavingPdf && outputName.isNotBlank()
                ) {
                    Text("Merge")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { mergeConfirmDocs = emptyList() },
                    enabled = !uiState.isSavingPdf
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategorySection(
    layout: CategoryLayout,
    selectedCategory: PdfCategory,
    categoryCounts: Map<PdfCategory, Int>,
    onSelectCategory: (PdfCategory) -> Unit
) {
    if (layout == CategoryLayout.HORIZONTAL) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(PdfCategory.entries) { category ->
                CategoryChipItem(
                    category = category,
                    count = categoryCounts[category] ?: 0,
                    selected = selectedCategory == category,
                    onClick = { onSelectCategory(category) }
                )
            }
        }
    } else {
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PdfCategory.entries.forEach { category ->
                CategoryChipItem(
                    category = category,
                    count = categoryCounts[category] ?: 0,
                    selected = selectedCategory == category,
                    onClick = { onSelectCategory(category) }
                )
            }
        }
    }
}

@Composable
private fun CategoryChipItem(
    category: PdfCategory,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        leadingIcon = {
            Icon(
                imageVector = category.icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        label = {
            val labelText = if (count > 0) "${category.label} · $count" else category.label
            Text(labelText)
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectFoldersCard(
    onGrantAllFilesAccessClick: () -> Unit,
    onConnectFolderClick: () -> Unit,
    onImportImagesClick: () -> Unit,
    onToolsClick: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        ),
        shape = RoundedCornerShape(26.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Text(
                    text = "Organize All Device PDFs",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Allow storage access to automatically find and categorize every PDF across your entire device—100% offline.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Box {
                SplitButtonLayout(
                    leadingButton = {
                        SplitButtonDefaults.LeadingButton(onClick = onGrantAllFilesAccessClick) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize)
                            )
                            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                            Text("Allow All PDFs")
                        }
                    },
                    trailingButton = {
                        val rotation by animateFloatAsState(
                            targetValue = if (menuExpanded) 180f else 0f,
                            label = "split_arrow"
                        )
                        SplitButtonDefaults.TrailingButton(
                            checked = menuExpanded,
                            onCheckedChange = { menuExpanded = it }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "More import options",
                                modifier = Modifier
                                    .size(SplitButtonDefaults.TrailingIconSize)
                                    .graphicsLayer { rotationZ = rotation }
                            )
                        }
                    }
                )

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Import Images to PDF") },
                        leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onImportImagesClick()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Open PDF Toolkit") },
                        leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onToolsClick()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PdfDocumentRow(
    document: PdfDocumentItem,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val context = LocalContext.current
    val formattedSize = remember(document.sizeBytes) {
        Formatter.formatShortFileSize(context, document.sizeBytes)
    }
    val thumbnailPath = document.thumbnailPath
    val rowBg = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    } else {
        Color.Transparent
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 50.dp, height = 66.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                if (thumbnailPath != null) {
                    val imageRequest = remember(thumbnailPath) {
                        ImageRequest.Builder(context)
                            .data(File(thumbnailPath))
                            .size(160)
                            .precision(Precision.INEXACT)
                            .allowHardware(true)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = document.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.ic_pdf),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${document.category.label} · ${document.sourceLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val pagesLabel = if (document.pageCount > 0) {
                    val unit = if (document.pageCount == 1) "page" else "pages"
                    "${document.pageCount} $unit · $formattedSize"
                } else {
                    formattedSize
                }
                Text(
                    text = pagesLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!isSelectionMode) {
                IconButton(onClick = onMoreClick) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Document options"
                    )
                }
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(start = 80.dp, end = 16.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PdfGridTile(
    document: PdfDocumentItem,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val context = LocalContext.current
    val formattedSize = remember(document.sizeBytes) {
        Formatter.formatShortFileSize(context, document.sizeBytes)
    }
    val thumbnailPath = document.thumbnailPath
    val tileBg = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(tileBg)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            if (thumbnailPath != null) {
                val imageRequest = remember(thumbnailPath) {
                    ImageRequest.Builder(context)
                        .data(File(thumbnailPath))
                        .size(280)
                        .precision(Precision.INEXACT)
                        .allowHardware(true)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = imageRequest,
                    contentDescription = document.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_pdf),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${document.category.label} · $formattedSize",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isSelectionMode) {
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Document options",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmptyDocumentsState(
    selectedCategory: PdfCategory,
    hasQuery: Boolean,
    onScanClick: () -> Unit,
    onConnectFolderClick: () -> Unit,
    onImportImagesClick: () -> Unit
) {
    var splitExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 44.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = selectedCategory.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Text(
            text = when {
                hasQuery -> "No matching PDFs found"
                selectedCategory == PdfCategory.ALL -> "Ready to organize"
                else -> "Nothing in ${selectedCategory.label} yet"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Scan a document with your camera or import gallery photos to get started.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))

        Box {
            SplitButtonLayout(
                leadingButton = {
                    SplitButtonDefaults.LeadingButton(onClick = onScanClick) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize)
                        )
                        Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                        Text("Scan Document")
                    }
                },
                trailingButton = {
                    val rotation by animateFloatAsState(
                        targetValue = if (splitExpanded) 180f else 0f,
                        label = "empty_split_arrow"
                    )
                    SplitButtonDefaults.TrailingButton(
                        checked = splitExpanded,
                        onCheckedChange = { splitExpanded = it }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "More actions",
                            modifier = Modifier
                                .size(SplitButtonDefaults.TrailingIconSize)
                                .graphicsLayer { rotationZ = rotation }
                        )
                    }
                }
            )

            DropdownMenu(
                expanded = splitExpanded,
                onDismissRequest = { splitExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("Import from Gallery") },
                    leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, contentDescription = null) },
                    onClick = {
                        splitExpanded = false
                        onImportImagesClick()
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    PDF616Theme {
        HomeScreen(
            uiState = HomeUiState(
                isLoading = false,
                hasAllDevicePdfAccess = true
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onSelectLibrarySection = {},
            onSelectCategory = {},
            onSearchQueryChange = {},
            onViewStyleChange = {},
            onCategoryLayoutChange = {},
            onSortFieldChange = {},
            onSortAscendingChange = {},
            onGrantAllFilesAccessClick = {},
            onConnectFolderClick = {},
            onToolsClick = {},
            onSettingsClick = {},
            onScanClick = {},
            onImportImagesClick = {},
            onOpenDocument = {},
            onShareDocument = {},
            onShareDocuments = {},
            onChangeCategory = { _, _ -> },
            onChangeDocumentsCategory = { _, _ -> },
            onDeleteDocument = {},
            onDeleteDocuments = {},
            onMergeDocuments = { _, _ -> }
        )
    }
}
