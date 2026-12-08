package com.devsorg.pdftoolkit.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Environment
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import com.devsorg.pdftoolkit.model.PdfCategory
import com.devsorg.pdftoolkit.model.PdfDocumentItem
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.coroutines.resume

class DevicePdfRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("pdf616_prefs", Context.MODE_PRIVATE)
    private val metaCachePrefs =
        context.getSharedPreferences("pdf616_meta_cache", Context.MODE_PRIVATE)
    private val categoryCachePrefs =
        context.getSharedPreferences("pdf616_category_cache_v2", Context.MODE_PRIVATE)
    private val manualCategoryPrefs =
        context.getSharedPreferences("pdf616_manual_categories", Context.MODE_PRIVATE)

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }
    private val scansDir: File = File(context.filesDir, "scans").apply { mkdirs() }
    private val thumbnailsDir: File = File(context.cacheDir, "thumbnails").apply { mkdirs() }

    private data class DiscoveredPdf(
        val uri: Uri,
        val fileName: String,
        val title: String,
        val sizeBytes: Long,
        val lastModified: Long,
        val sourceLabel: String,
        val isAppScan: Boolean,
        val localFilePath: String?
    )

    fun getScansDirectory(): File = scansDir

    fun hasAllDevicePdfAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    suspend fun buildDocumentItemForLocalFile(file: File): PdfDocumentItem =
        withContext(Dispatchers.IO) {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val (pageCount, thumbPath) = inspectPdf(uri, file.lastModified())
            val category = fastOrCachedCategory(
                uri = uri,
                fileName = file.name,
                sourceLabel = "My Scans",
                isAppScan = true,
                lastModified = file.lastModified()
            )
            PdfDocumentItem(
                id = uri.toString(),
                title = file.nameWithoutExtension,
                uri = uri,
                sizeBytes = file.length(),
                pageCount = pageCount,
                lastModified = file.lastModified(),
                category = category,
                sourceLabel = "My Scans",
                thumbnailPath = thumbPath,
                localFilePath = file.absolutePath
            )
        }

    fun getConnectedFolderUris(): List<Uri> {
        val raw = prefs.getStringSet(KEY_CONNECTED_FOLDERS, emptySet()).orEmpty()
        return raw.mapNotNull { runCatching { it.toUri() }.getOrNull() }
    }

    fun addConnectedFolder(uri: Uri) {
        val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
            Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, takeFlags)
        }.onFailure {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
        val updated = prefs.getStringSet(KEY_CONNECTED_FOLDERS, emptySet()).orEmpty().toMutableSet()
        updated.add(uri.toString())
        prefs.edit { putStringSet(KEY_CONNECTED_FOLDERS, updated) }
    }

    fun setManualCategory(uri: Uri, category: PdfCategory) {
        manualCategoryPrefs.edit {
            putString(sha256(uri.toString()), category.name)
        }
    }

    suspend fun loadAllPdfsFast(): List<PdfDocumentItem> = withContext(Dispatchers.IO) {
        val discovered = mutableListOf<DiscoveredPdf>()
        val seenUris = HashSet<String>()

        // 1. App's own scanned/created PDFs
        scansDir.listFiles()
            ?.filter { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
            ?.forEach { file ->
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                if (seenUris.add(uri.toString())) {
                    discovered.add(
                        DiscoveredPdf(
                            uri = uri,
                            fileName = file.name,
                            title = file.nameWithoutExtension,
                            sizeBytes = file.length(),
                            lastModified = file.lastModified(),
                            sourceLabel = "My Scans",
                            isAppScan = true,
                            localFilePath = file.absolutePath
                        )
                    )
                }
            }

        // 2. Entire device PDFs (if All Files / Storage permission is granted)
        val seenFileKeys = discovered.map { "${it.fileName}_${it.sizeBytes}" }.toMutableSet()
        if (hasAllDevicePdfAccess()) {
            val rootDir = Environment.getExternalStorageDirectory()
            if (rootDir != null && rootDir.exists() && rootDir.canRead()) {
                collectPdfsFromStorage(
                    dir = rootDir,
                    depth = 0,
                    maxDepth = 5,
                    seenUris = seenUris,
                    seenFileKeys = seenFileKeys,
                    output = discovered
                )
            }
        }

        // 3. User-connected SAF folders (optional fallback)
        for (folderUri in getConnectedFolderUris()) {
            val root = DocumentFile.fromTreeUri(context, folderUri) ?: continue
            if (!root.canRead()) continue
            val rootName = root.name ?: "Device Folder"
            collectPdfsFromTree(
                dir = root,
                sourceLabel = rootName,
                depth = 0,
                maxDepth = 3,
                seenUris = seenUris,
                seenFileKeys = seenFileKeys,
                output = discovered
            )
        }

        // Inspect uncached PDFs in parallel (cached ones return immediately in <0.1ms)
        val semaphore = Semaphore(4)
        val items = coroutineScope {
            discovered.map { entry ->
                async {
                    val (pageCount, thumbPath) = semaphore.withPermit {
                        inspectPdf(entry.uri, entry.lastModified)
                    }
                    val category = fastOrCachedCategory(
                        uri = entry.uri,
                        fileName = entry.fileName,
                        sourceLabel = entry.sourceLabel,
                        isAppScan = entry.isAppScan,
                        lastModified = entry.lastModified
                    )
                    PdfDocumentItem(
                        id = entry.uri.toString(),
                        title = entry.title,
                        uri = entry.uri,
                        sizeBytes = entry.sizeBytes,
                        pageCount = pageCount,
                        lastModified = entry.lastModified,
                        category = category,
                        sourceLabel = entry.sourceLabel,
                        thumbnailPath = thumbPath,
                        localFilePath = entry.localFilePath
                    )
                }
            }.awaitAll()
        }

        items.sortedByDescending { it.lastModified }
    }

    suspend fun refineCategoriesWithOcr(items: List<PdfDocumentItem>): List<PdfDocumentItem> =
        withContext(Dispatchers.IO) {
            val semaphore = Semaphore(2)
            var changed = false
            val updated = coroutineScope {
                items.map { item ->
                    async {
                        val manualKey = sha256(item.uri.toString())
                        if (manualCategoryPrefs.contains(manualKey)) {
                            return@async item
                        }
                        if (item.category != PdfCategory.OTHER && item.category != PdfCategory.SCANS) {
                            return@async item
                        }
                        val cacheKey = "${manualKey}_${item.lastModified}"
                        if (categoryCachePrefs.contains(cacheKey)) {
                            return@async item
                        }
                        val resolved = semaphore.withPermit {
                            resolveCategoryWithPageOneOcr(
                                uri = item.uri,
                                fileName = "${item.title}.pdf",
                                sourceLabel = item.sourceLabel,
                                isAppScan = item.localFilePath != null,
                                lastModified = item.lastModified
                            )
                        }
                        if (resolved != item.category) {
                            changed = true
                            item.copy(category = resolved)
                        } else {
                            item
                        }
                    }
                }.awaitAll()
            }
            if (changed) updated else items
        }

    private fun collectPdfsFromStorage(
        dir: File,
        depth: Int,
        maxDepth: Int,
        seenUris: MutableSet<String>,
        seenFileKeys: MutableSet<String>,
        output: MutableList<DiscoveredPdf>
    ) {
        if (depth > maxDepth) return
        val dirName = dir.name
        if (depth > 0 && dirName.startsWith(".")) return
        if (dirName.equals("Android", ignoreCase = true) && depth == 1) return

        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory) {
                collectPdfsFromStorage(child, depth + 1, maxDepth, seenUris, seenFileKeys, output)
            } else if (child.isFile && child.extension.equals("pdf", ignoreCase = true) && child.length() > 0) {
                val dedupKey = "${child.name}_${child.length()}"
                if (!seenFileKeys.add(dedupKey)) continue
                val uri = runCatching {
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        child
                    )
                }.getOrElse { Uri.fromFile(child) }
                if (seenUris.add(uri.toString())) {
                    val parentLabel = child.parentFile?.name?.takeIf { it.isNotBlank() } ?: "Device"
                    output.add(
                        DiscoveredPdf(
                            uri = uri,
                            fileName = child.name,
                            title = child.nameWithoutExtension,
                            sizeBytes = child.length(),
                            lastModified = child.lastModified(),
                            sourceLabel = parentLabel,
                            isAppScan = false,
                            localFilePath = child.absolutePath
                        )
                    )
                }
            }
        }
    }

    private fun collectPdfsFromTree(
        dir: DocumentFile,
        sourceLabel: String,
        depth: Int,
        maxDepth: Int,
        seenUris: MutableSet<String>,
        seenFileKeys: MutableSet<String>,
        output: MutableList<DiscoveredPdf>
    ) {
        if (depth > maxDepth) return
        val children = runCatching { dir.listFiles() }.getOrNull() ?: return
        for (doc in children) {
            if (doc.isDirectory) {
                val subLabel = doc.name ?: sourceLabel
                collectPdfsFromTree(doc, subLabel, depth + 1, maxDepth, seenUris, seenFileKeys, output)
            } else if (doc.isFile && isPdfDocument(doc)) {
                val uri = doc.uri
                val name = doc.name ?: "Document.pdf"
                val dedupKey = "${name}_${doc.length()}"
                if (seenFileKeys.add(dedupKey) && seenUris.add(uri.toString())) {
                    output.add(
                        DiscoveredPdf(
                            uri = uri,
                            fileName = name,
                            title = name.removeSuffix(".pdf").removeSuffix(".PDF"),
                            sizeBytes = doc.length(),
                            lastModified = doc.lastModified(),
                            sourceLabel = sourceLabel,
                            isAppScan = false,
                            localFilePath = null
                        )
                    )
                }
            }
        }
    }

    private fun isPdfDocument(doc: DocumentFile): Boolean {
        val mime = doc.type
        if (mime.equals("application/pdf", ignoreCase = true)) return true
        return doc.name?.endsWith(".pdf", ignoreCase = true) == true
    }

    private fun inspectPdf(uri: Uri, lastModified: Long): Pair<Int, String?> {
        val hash = sha256(uri.toString())
        val thumbFile = File(thumbnailsDir, "$hash.png")
        val metaKey = "${hash}_$lastModified"

        if (metaCachePrefs.contains(metaKey) && thumbFile.exists()) {
            val cachedCount = metaCachePrefs.getInt(metaKey, 0)
            return cachedCount to thumbFile.absolutePath
        }

        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount
                    if (count > 0 && !thumbFile.exists()) {
                        renderer.openPage(0).use { page ->
                            val targetWidth = 180
                            val targetHeight = (targetWidth * (page.height.toFloat() / page.width.coerceAtLeast(1)))
                                .toInt()
                                .coerceIn(120, 280)
                            val bitmap = Bitmap.createBitmap(
                                targetWidth,
                                targetHeight,
                                Bitmap.Config.ARGB_8888
                            )
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            FileOutputStream(thumbFile).use { out ->
                                bitmap.compress(Bitmap.CompressFormat.PNG, 85, out)
                            }
                            bitmap.recycle()
                        }
                    }
                    metaCachePrefs.edit { putInt(metaKey, count) }
                    count to thumbFile.takeIf { it.exists() }?.absolutePath
                }
            } ?: (0 to null)
        }.getOrDefault(0 to null)
    }

    suspend fun renamePdf(document: PdfDocumentItem, newTitle: String): Result<PdfDocumentItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val sanitized = newTitle
                    .trim()
                    .removeSuffix(".pdf")
                    .removeSuffix(".PDF")
                    .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                require(sanitized.isNotBlank()) { "Document name cannot be empty" }

                val localPath = document.localFilePath
                if (localPath != null) {
                    val currentFile = File(localPath)
                    val targetFile = PdfGenerator.uniquePdfFile(scansDir, sanitized)
                    if (!currentFile.renameTo(targetFile)) {
                        error("Unable to rename file")
                    }
                    document.thumbnailPath?.let { File(it).delete() }
                    val newUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        targetFile
                    )
                    val (pageCount, thumbPath) = inspectPdf(newUri, targetFile.lastModified())
                    val category = PdfCategorizer.categorize(
                        fileName = targetFile.name,
                        sourceLabel = "My Scans",
                        isAppScan = true
                    )
                    document.copy(
                        id = newUri.toString(),
                        title = targetFile.nameWithoutExtension,
                        uri = newUri,
                        lastModified = targetFile.lastModified(),
                        pageCount = pageCount,
                        category = category,
                        thumbnailPath = thumbPath,
                        localFilePath = targetFile.absolutePath
                    )
                } else {
                    val safDoc = DocumentFile.fromSingleUri(context, document.uri)
                        ?: error("Document not accessible")
                    val renamed = safDoc.renameTo("$sanitized.pdf")
                    if (!renamed) {
                        error("Folder is read-only or rename is not supported")
                    }
                    val newCategory = PdfCategorizer.categorize(
                        fileName = "$sanitized.pdf",
                        sourceLabel = document.sourceLabel,
                        isAppScan = false
                    )
                    document.copy(
                        title = sanitized,
                        category = newCategory
                    )
                }
            }
        }

    suspend fun deletePdf(document: PdfDocumentItem): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val localPath = document.localFilePath
                val deleted = if (localPath != null) {
                    File(localPath).delete()
                } else {
                    DocumentFile.fromSingleUri(context, document.uri)?.delete() == true
                }
                if (!deleted) {
                    error("Unable to delete document")
                }
                document.thumbnailPath?.let { File(it).delete() }
                Unit
            }
        }

    private fun fastOrCachedCategory(
        uri: Uri,
        fileName: String,
        sourceLabel: String,
        isAppScan: Boolean,
        lastModified: Long
    ): PdfCategory {
        val manualKey = sha256(uri.toString())
        manualCategoryPrefs.getString(manualKey, null)?.let { manualName ->
            runCatching { PdfCategory.valueOf(manualName) }.getOrNull()?.let { return it }
        }

        val quick = PdfCategorizer.categorize(
            fileName = fileName,
            sourceLabel = sourceLabel,
            isAppScan = isAppScan
        )
        if (quick != PdfCategory.OTHER && quick != PdfCategory.SCANS) {
            return quick
        }
        val cacheKey = "${manualKey}_$lastModified"
        val cachedName = categoryCachePrefs.getString(cacheKey, null)
        return cachedName?.let { runCatching { PdfCategory.valueOf(it) }.getOrNull() } ?: quick
    }

    private suspend fun resolveCategoryWithPageOneOcr(
        uri: Uri,
        fileName: String,
        sourceLabel: String,
        isAppScan: Boolean,
        lastModified: Long
    ): PdfCategory {
        val quickCategory = PdfCategorizer.categorize(
            fileName = fileName,
            sourceLabel = sourceLabel,
            isAppScan = isAppScan
        )
        if (quickCategory != PdfCategory.OTHER && quickCategory != PdfCategory.SCANS) {
            return quickCategory
        }

        val cacheKey = "${sha256(uri.toString())}_$lastModified"
        val cachedName = categoryCachePrefs.getString(cacheKey, null)
        if (cachedName != null) {
            val parsed = runCatching { PdfCategory.valueOf(cachedName) }.getOrNull()
            if (parsed != null) return parsed
        }

        val pageOneText = extractPageOneText(uri)
        val resolved = PdfCategorizer.categorize(
            fileName = fileName,
            sourceLabel = sourceLabel,
            isAppScan = isAppScan,
            pageOneText = pageOneText
        )
        categoryCachePrefs.edit { putString(cacheKey, resolved.name) }
        return resolved
    }

    private suspend fun extractPageOneText(uri: Uri): String? {
        val bitmap = renderPageOneForOcr(uri) ?: return null
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            suspendCancellableCoroutine { cont ->
                textRecognizer.process(image)
                    .addOnSuccessListener { result ->
                        if (cont.isActive) cont.resume(result.text)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        } finally {
            bitmap.recycle()
        }
    }

    private fun renderPageOneForOcr(uri: Uri): Bitmap? {
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@use null
                    renderer.openPage(0).use { page ->
                        val width = 640
                        val height = (width * (page.height.toFloat() / page.width.coerceAtLeast(1)))
                            .toInt()
                            .coerceIn(240, 1200)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }.getOrNull()
    }

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }.take(24)
    }

    companion object {
        private const val KEY_CONNECTED_FOLDERS = "connected_folder_uris"
    }
}
