package com.devsorg.pdftoolkit.ui.home

import android.app.Application
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.devsorg.pdftoolkit.data.DevicePdfRepository
import com.devsorg.pdftoolkit.data.DuplicateGroup
import com.devsorg.pdftoolkit.data.DuplicatePdfDetector
import com.devsorg.pdftoolkit.data.PdfGenerator
import com.devsorg.pdftoolkit.data.PdfToolkitProcessor
import com.devsorg.pdftoolkit.data.ScanFilter
import com.devsorg.pdftoolkit.data.ScanImageProcessor
import com.devsorg.pdftoolkit.data.ScanPageDraft
import com.devsorg.pdftoolkit.model.PdfCategory
import com.devsorg.pdftoolkit.model.PdfDocumentItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class ViewStyle(val label: String) {
    GRID("Card Grid"),
    LIST("Compact List")
}

enum class CategoryLayout(val label: String) {
    HORIZONTAL("Scrollable Strip"),
    VERTICAL("Wrapped Tags")
}

enum class SortField(val label: String) {
    NAME("A–Z"),
    DATE("Recent"),
    SIZE("Size")
}

@Immutable
data class HomeUiState(
    val isLoading: Boolean = true,
    val allDocuments: List<PdfDocumentItem> = emptyList(),
    val filteredDocuments: List<PdfDocumentItem> = emptyList(),
    val selectedCategory: PdfCategory = PdfCategory.ALL,
    val searchQuery: String = "",
    val connectedFoldersCount: Int = 0,
    val categoryCounts: Map<PdfCategory, Int> = emptyMap(),
    val viewStyle: ViewStyle = ViewStyle.LIST,
    val categoryLayout: CategoryLayout = CategoryLayout.HORIZONTAL,
    val sortField: SortField = SortField.DATE,
    val sortAscending: Boolean = false,
    val scanPreviewPages: List<ScanPageDraft> = emptyList(),
    val isPreparingScan: Boolean = false,
    val isSavingPdf: Boolean = false,
    val savingMessage: String = "",
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val isScanningDuplicates: Boolean = false
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DevicePdfRepository(application.applicationContext)

    private val isLoading = MutableStateFlow(true)
    private val documents = MutableStateFlow<List<PdfDocumentItem>>(emptyList())
    private val selectedCategory = MutableStateFlow(PdfCategory.ALL)
    private val searchQuery = MutableStateFlow("")
    private val connectedFoldersCount = MutableStateFlow(repository.getConnectedFolderUris().size)
    private val viewStyle = MutableStateFlow(ViewStyle.LIST)
    private val categoryLayout = MutableStateFlow(CategoryLayout.HORIZONTAL)
    private val sortField = MutableStateFlow(SortField.DATE)
    private val sortAscending = MutableStateFlow(false)
    private val scanPreviewPages = MutableStateFlow<List<ScanPageDraft>>(emptyList())
    private val isPreparingScan = MutableStateFlow(false)
    private val isSavingPdf = MutableStateFlow(false)
    private val savingMessage = MutableStateFlow("")
    private val duplicateGroups = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    private val isScanningDuplicates = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        isLoading,
        documents,
        selectedCategory,
        searchQuery,
        connectedFoldersCount,
        viewStyle,
        categoryLayout,
        sortField,
        sortAscending,
        scanPreviewPages,
        isPreparingScan,
        isSavingPdf,
        savingMessage,
        duplicateGroups,
        isScanningDuplicates
    ) { values ->
        val loading = values[0] as Boolean
        @Suppress("UNCHECKED_CAST")
        val docs = values[1] as List<PdfDocumentItem>
        val category = values[2] as PdfCategory
        val query = values[3] as String
        val folderCount = values[4] as Int
        val currentViewStyle = values[5] as ViewStyle
        val currentCatLayout = values[6] as CategoryLayout
        val currentSortField = values[7] as SortField
        val ascending = values[8] as Boolean
        @Suppress("UNCHECKED_CAST")
        val previewPages = values[9] as List<ScanPageDraft>
        val preparing = values[10] as Boolean
        val saving = values[11] as Boolean
        val saveMsg = values[12] as String
        @Suppress("UNCHECKED_CAST")
        val dupGroups = values[13] as List<DuplicateGroup>
        val scanningDups = values[14] as Boolean

        val counts = buildMap {
            put(PdfCategory.ALL, docs.size)
            PdfCategory.entries
                .filter { it != PdfCategory.ALL }
                .forEach { cat ->
                    put(cat, docs.count { it.category == cat })
                }
        }

        val trimmedQuery = query.trim()
        val matching = docs.filter { doc ->
            val matchesCategory = category == PdfCategory.ALL || doc.category == category
            val matchesQuery = trimmedQuery.isEmpty() ||
                doc.title.contains(trimmedQuery, ignoreCase = true) ||
                doc.sourceLabel.contains(trimmedQuery, ignoreCase = true) ||
                doc.category.label.contains(trimmedQuery, ignoreCase = true)
            matchesCategory && matchesQuery
        }

        val sorted = when (currentSortField) {
            SortField.NAME -> if (ascending) {
                matching.sortedBy { it.title.lowercase() }
            } else {
                matching.sortedByDescending { it.title.lowercase() }
            }
            SortField.DATE -> if (ascending) {
                matching.sortedBy { it.lastModified }
            } else {
                matching.sortedByDescending { it.lastModified }
            }
            SortField.SIZE -> if (ascending) {
                matching.sortedBy { it.sizeBytes }
            } else {
                matching.sortedByDescending { it.sizeBytes }
            }
        }

        HomeUiState(
            isLoading = loading,
            allDocuments = docs,
            filteredDocuments = sorted,
            selectedCategory = category,
            searchQuery = query,
            connectedFoldersCount = folderCount,
            categoryCounts = counts,
            viewStyle = currentViewStyle,
            categoryLayout = currentCatLayout,
            sortField = currentSortField,
            sortAscending = ascending,
            scanPreviewPages = previewPages,
            isPreparingScan = preparing,
            isSavingPdf = saving,
            savingMessage = saveMsg,
            duplicateGroups = dupGroups,
            isScanningDuplicates = scanningDups
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    init {
        refreshDocuments()
    }

    fun refreshDocuments() {
        viewModelScope.launch {
            if (documents.value.isEmpty()) {
                isLoading.value = true
            }
            connectedFoldersCount.value = repository.getConnectedFolderUris().size
            val fastDocs = repository.loadAllPdfsFast()
            documents.value = fastDocs
            isLoading.value = false

            val refinedDocs = repository.refineCategoriesWithOcr(fastDocs)
            if (refinedDocs !== fastDocs) {
                documents.value = refinedDocs
            }
        }
    }

    fun changeDocumentCategory(document: PdfDocumentItem, newCategory: PdfCategory) {
        repository.setManualCategory(document.uri, newCategory)
        documents.value = documents.value.map { item ->
            if (item.id == document.id) item.copy(category = newCategory) else item
        }
    }

    fun changeDocumentsCategory(targetDocs: List<PdfDocumentItem>, newCategory: PdfCategory) {
        val targetIds = targetDocs.map { it.id }.toSet()
        targetDocs.forEach { repository.setManualCategory(it.uri, newCategory) }
        documents.value = documents.value.map { item ->
            if (item.id in targetIds) item.copy(category = newCategory) else item
        }
    }

    fun selectCategory(category: PdfCategory) {
        selectedCategory.value = category
    }

    fun setViewStyle(style: ViewStyle) {
        viewStyle.value = style
    }

    fun setCategoryLayout(layout: CategoryLayout) {
        categoryLayout.value = layout
    }

    fun setSortField(field: SortField) {
        sortField.value = field
    }

    fun setSortAscending(ascending: Boolean) {
        sortAscending.value = ascending
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun onFolderConnected(uri: Uri) {
        repository.addConnectedFolder(uri)
        refreshDocuments()
    }

    fun startCameraPreview(imageUris: List<Uri>) {
        if (imageUris.isEmpty()) return
        viewModelScope.launch {
            isPreparingScan.value = true
            val pages = ScanImageProcessor.prepareCameraPages(imageUris)
            scanPreviewPages.value = if (scanPreviewPages.value.isEmpty()) {
                pages
            } else {
                scanPreviewPages.value + pages
            }
            isPreparingScan.value = false
        }
    }

    fun startGalleryPreview(imageUris: List<Uri>) {
        if (imageUris.isEmpty()) return
        viewModelScope.launch {
            isPreparingScan.value = true
            val context = getApplication<Application>().applicationContext
            val pages = ScanImageProcessor.prepareGalleryImagesWithAutoEdge(context, imageUris)
            scanPreviewPages.value = if (scanPreviewPages.value.isEmpty()) {
                pages
            } else {
                scanPreviewPages.value + pages
            }
            isPreparingScan.value = false
        }
    }

    fun updatePageFilter(pageIndex: Int, filter: ScanFilter) {
        scanPreviewPages.value = scanPreviewPages.value.mapIndexed { index, page ->
            if (index == pageIndex) page.copy(filter = filter) else page
        }
    }

    fun applyFilterToAll(filter: ScanFilter) {
        scanPreviewPages.value = scanPreviewPages.value.map { it.copy(filter = filter) }
    }

    fun rotatePage(pageIndex: Int) {
        scanPreviewPages.value = scanPreviewPages.value.mapIndexed { index, page ->
            if (index == pageIndex) {
                page.copy(rotationDegrees = (page.rotationDegrees + 90) % 360)
            } else {
                page
            }
        }
    }

    fun deletePreviewPage(pageIndex: Int) {
        if (scanPreviewPages.value.size <= 1) return
        scanPreviewPages.value = scanPreviewPages.value.filterIndexed { index, _ -> index != pageIndex }
    }

    fun discardScanPreview() {
        if (!isSavingPdf.value) {
            scanPreviewPages.value = emptyList()
        }
    }

    fun savePreviewAsPdf(
        desiredName: String,
        onComplete: (Result<String>) -> Unit
    ) {
        val pages = scanPreviewPages.value
        if (pages.isEmpty()) return
        viewModelScope.launch {
            isSavingPdf.value = true
            savingMessage.value = "Applying filters & creating PDF..."
            val context = getApplication<Application>().applicationContext
            val result = runCatching {
                val outputFile = PdfGenerator.uniquePdfFile(
                    directory = repository.getScansDirectory(),
                    rawName = desiredName
                )
                ScanImageProcessor.createPdfFromPages(context, pages, outputFile)
                val newItem = repository.buildDocumentItemForLocalFile(outputFile)
                prependDocumentImmediately(newItem)
                outputFile.name
            }
            isSavingPdf.value = false
            savingMessage.value = ""
            if (result.isSuccess) {
                scanPreviewPages.value = emptyList()
            }
            onComplete(result)
        }
    }

    fun savePreviewAsImages(
        desiredName: String,
        onComplete: (Result<String>) -> Unit
    ) {
        val pages = scanPreviewPages.value
        if (pages.isEmpty()) return
        viewModelScope.launch {
            isSavingPdf.value = true
            savingMessage.value = "Saving filtered image(s) to Gallery..."
            val context = getApplication<Application>().applicationContext
            val result = runCatching {
                val count = ScanImageProcessor.savePagesAsImages(context, pages, desiredName)
                "Saved $count ${if (count == 1) "image" else "images"} to Pictures/PDF-616"
            }
            isSavingPdf.value = false
            savingMessage.value = ""
            if (result.isSuccess) {
                scanPreviewPages.value = emptyList()
            }
            onComplete(result)
        }
    }

    fun renameDocument(
        document: PdfDocumentItem,
        newTitle: String,
        onComplete: (Result<PdfDocumentItem>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.renamePdf(document, newTitle)
            result.onSuccess { updated ->
                documents.value = documents.value.map { item ->
                    if (item.id == document.id) updated else item
                }
            }
            onComplete(result)
        }
    }

    fun deleteDocument(
        document: PdfDocumentItem,
        onComplete: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.deletePdf(document)
            if (result.isSuccess) {
                documents.value = documents.value.filterNot { it.id == document.id }
            }
            onComplete(result)
        }
    }

    fun deleteDocuments(
        targetDocs: List<PdfDocumentItem>,
        onComplete: (Int, Int) -> Unit
    ) {
        viewModelScope.launch {
            var deletedCount = 0
            val deletedIds = mutableSetOf<String>()
            for (doc in targetDocs) {
                if (repository.deletePdf(doc).isSuccess) {
                    deletedCount++
                    deletedIds.add(doc.id)
                }
            }
            if (deletedIds.isNotEmpty()) {
                documents.value = documents.value.filterNot { it.id in deletedIds }
            }
            onComplete(deletedCount, targetDocs.size - deletedCount)
        }
    }

    fun scanForDuplicates() {
        viewModelScope.launch {
            isScanningDuplicates.value = true
            val context = getApplication<Application>().applicationContext
            duplicateGroups.value = DuplicatePdfDetector.findDuplicates(context, documents.value)
            isScanningDuplicates.value = false
        }
    }

    fun mergeDocuments(
        selectedDocs: List<PdfDocumentItem>,
        outputName: String,
        onComplete: (Result<String>) -> Unit
    ) {
        runToolkitJob(onComplete) { context ->
            val outFile = PdfGenerator.uniquePdfFile(repository.getScansDirectory(), outputName)
            PdfToolkitProcessor.mergePdfs(context, selectedDocs.map { it.uri }, outFile)
            prependFileImmediately(outFile)
            "Merged into ${outFile.name}"
        }
    }

    fun splitDocument(
        document: PdfDocumentItem,
        pageRangeInput: String,
        outputName: String,
        onComplete: (Result<String>) -> Unit
    ) {
        runToolkitJob(onComplete) { context ->
            val maxPages = document.pageCount.coerceAtLeast(1)
            val indices = PdfToolkitProcessor.parsePageSelection(pageRangeInput, maxPages)
            require(indices.isNotEmpty()) { "Enter valid pages between 1 and $maxPages" }
            val outFile = PdfGenerator.uniquePdfFile(repository.getScansDirectory(), outputName)
            PdfToolkitProcessor.extractPages(context, document.uri, indices, outFile)
            prependFileImmediately(outFile)
            "Extracted ${indices.size} pages to ${outFile.name}"
        }
    }

    fun compressDocument(
        document: PdfDocumentItem,
        outputName: String,
        onComplete: (Result<String>) -> Unit
    ) {
        runToolkitJob(onComplete) { context ->
            val outFile = PdfGenerator.uniquePdfFile(repository.getScansDirectory(), outputName)
            PdfToolkitProcessor.compressPdf(context, document.uri, outFile)
            prependFileImmediately(outFile)
            val before = Formatter.formatShortFileSize(context, document.sizeBytes)
            val after = Formatter.formatShortFileSize(context, outFile.length())
            "Saved ${outFile.name} ($before → $after)"
        }
    }

    fun createIdCardPdf(
        frontUri: Uri,
        backUri: Uri,
        outputName: String,
        onComplete: (Result<String>) -> Unit
    ) {
        runToolkitJob(onComplete) { context ->
            val outFile = PdfGenerator.uniquePdfFile(repository.getScansDirectory(), outputName)
            PdfToolkitProcessor.createIdCardPdf(context, frontUri, backUri, outFile)
            prependFileImmediately(outFile)
            "Saved ID card ${outFile.name}"
        }
    }

    private suspend fun prependFileImmediately(file: File) {
        val newItem = repository.buildDocumentItemForLocalFile(file)
        prependDocumentImmediately(newItem)
    }

    private fun prependDocumentImmediately(newItem: PdfDocumentItem) {
        documents.value = listOf(newItem) + documents.value.filterNot { it.id == newItem.id }
        viewModelScope.launch {
            val refined = repository.refineCategoriesWithOcr(listOf(newItem))
            val updatedItem = refined.firstOrNull() ?: return@launch
            if (updatedItem.category != newItem.category) {
                documents.value = documents.value.map { item ->
                    if (item.id == updatedItem.id) updatedItem else item
                }
            }
        }
    }

    private fun runToolkitJob(
        onComplete: (Result<String>) -> Unit,
        block: suspend (android.content.Context) -> String
    ) {
        viewModelScope.launch {
            isSavingPdf.value = true
            val context = getApplication<Application>().applicationContext
            val result = runCatching { block(context) }
            isSavingPdf.value = false
            onComplete(result)
        }
    }
}
