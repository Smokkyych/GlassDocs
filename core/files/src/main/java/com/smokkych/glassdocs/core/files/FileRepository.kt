package com.smokkych.glassdocs.core.files

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

class FileRepository(private val context: Context) {

    private val db = GlassDocsDatabase(context)

    private val _recents = MutableStateFlow<List<DocumentItem>>(emptyList())
    val recents: StateFlow<List<DocumentItem>> = _recents.asStateFlow()

    private val _scannedFiles = MutableStateFlow<List<DocumentItem>>(emptyList())
    val scannedFiles: StateFlow<List<DocumentItem>> = _scannedFiles.asStateFlow()

    private val _pinnedFolders = MutableStateFlow<List<PinnedFolder>>(emptyList())
    val pinnedFolders: StateFlow<List<PinnedFolder>> = _pinnedFolders.asStateFlow()

    private val _favoriteFolders = MutableStateFlow<List<FavoriteFolder>>(emptyList())
    val favoriteFolders: StateFlow<List<FavoriteFolder>> = _favoriteFolders.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    suspend fun refreshAll() = withContext(Dispatchers.IO) {
        _recents.value = db.getRecents()
        _pinnedFolders.value = db.getPinnedFolders()
        _favoriteFolders.value = db.getFavoriteFolders()
        if (hasAllFilesAccess()) {
            scanDeviceDocuments()
        }
    }

    fun hasAllFilesAccess(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            context.checkSelfPermission(android.Manifest.permission.READ_EXTERNAL_STORAGE) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        }

    suspend fun scanDeviceDocuments() = withContext(Dispatchers.IO) {
        if (!hasAllFilesAccess()) {
            _scannedFiles.value = emptyList()
            return@withContext
        }
        _isScanning.value = true
        try {
            val found = linkedMapOf<String, DocumentItem>()
            val recentsById = db.getRecents().associateBy { it.id }

            // Fast pass 1: MediaStore.Files
            val uri = MediaStore.Files.getContentUri("external")
            val projection = arrayOf(
                MediaStore.Files.FileColumns.DATA,
                MediaStore.Files.FileColumns.DISPLAY_NAME,
                MediaStore.Files.FileColumns.SIZE,
                MediaStore.Files.FileColumns.DATE_MODIFIED,
                MediaStore.Files.FileColumns.MIME_TYPE
            )
            suspendRunCatching {
                context.contentResolver.query(
                    uri,
                    projection,
                    "${MediaStore.Files.FileColumns.SIZE} > 0",
                    null,
                    "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val dataIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                    val nameIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                    val modIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_MODIFIED)
                    val mimeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)

                    while (cursor.moveToNext()) {
                        val path = if (dataIdx >= 0) cursor.getString(dataIdx) else null
                        if (path.isNullOrBlank() || shouldSkipPath(path)) continue
                        val pathLeaf = path.substringAfterLast('/')
                        val rawCursorName = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)?.takeIf { it.isNotBlank() }
                        val cursorExt = rawCursorName?.substringAfterLast('.', "")?.lowercase().orEmpty()
                        val pathExt = pathLeaf.substringAfterLast('.', "").lowercase()
                        val name = when {
                            rawCursorName != null && cursorExt in DocumentFormat.allSupportedExtensions -> rawCursorName
                            pathExt in DocumentFormat.allSupportedExtensions -> pathLeaf
                            else -> continue
                        }

                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                        val format = DocumentFormat.fromFileName(name, mime)
                        if (format == DocumentFormat.UNKNOWN) continue

                        val source = DocumentSource.LocalFile(path)
                        val id = hashSource(source.rawId)
                        val savedMeta = recentsById[id]
                        found[path] = DocumentItem(
                            id = id,
                            source = source,
                            displayName = name,
                            format = format,
                            sizeBytes = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L,
                            lastModifiedMs = (if (modIdx >= 0) cursor.getLong(modIdx) else 0L) * 1000L,
                            lastOpenedMs = savedMeta?.lastOpenedMs ?: 0L,
                            lastPage = savedMeta?.lastPage ?: 0,
                            totalPages = savedMeta?.totalPages ?: 0,
                            isFavorite = savedMeta?.isFavorite == true,
                            favoriteFolderId = savedMeta?.favoriteFolderId,
                            originLabel = File(path).parentFile?.name.orEmpty()
                        )
                    }
                }
            }

            // Fast pass 2: direct walk of common user folders (catches files MediaStore hasn't indexed yet)
            val root = Environment.getExternalStorageDirectory()
            val priorityDirs = listOf(
                File(root, "Download"),
                File(root, "Documents"),
                File(root, "Telegram"),
                File(root, "Android/media/org.telegram.messenger")
            )
            for (dir in priorityDirs) {
                if (dir.exists() && dir.isDirectory) {
                    walkDirectory(dir, maxDepth = 4, found = found, recentsById = recentsById)
                }
            }

            _scannedFiles.value = found.values.sortedByDescending { it.lastModifiedMs }
        } finally {
            _isScanning.value = false
        }
    }

    private fun walkDirectory(
        dir: File,
        maxDepth: Int,
        found: MutableMap<String, DocumentItem>,
        recentsById: Map<String, DocumentItem>
    ) {
        if (maxDepth < 0) return
        val children = dir.listFiles() ?: return
        for (child in children) {
            val name = child.name
            if (name.startsWith(".")) continue
            if (child.isDirectory) {
                if (!shouldSkipPath(child.absolutePath)) {
                    walkDirectory(child, maxDepth - 1, found, recentsById)
                }
            } else if (child.isFile && child.length() > 0) {
                if (found.containsKey(child.absolutePath)) continue
                val ext = name.substringAfterLast('.', "").lowercase()
                if (ext !in DocumentFormat.allSupportedExtensions) continue
                val format = DocumentFormat.fromFileName(name)
                if (format == DocumentFormat.UNKNOWN) continue
                val source = DocumentSource.LocalFile(child.absolutePath)
                val id = hashSource(source.rawId)
                val savedMeta = recentsById[id]
                found[child.absolutePath] = DocumentItem(
                    id = id,
                    source = source,
                    displayName = name,
                    format = format,
                    sizeBytes = child.length(),
                    lastModifiedMs = child.lastModified(),
                    lastOpenedMs = savedMeta?.lastOpenedMs ?: 0L,
                    lastPage = savedMeta?.lastPage ?: 0,
                    totalPages = savedMeta?.totalPages ?: 0,
                    isFavorite = savedMeta?.isFavorite == true,
                    favoriteFolderId = savedMeta?.favoriteFolderId,
                    originLabel = dir.name
                )
            }
        }
    }

    private fun shouldSkipPath(path: String): Boolean {
        return path.contains("/Android/data/") ||
            path.contains("/Android/obb/") ||
            path.contains("/.")
    }

    fun persistUriPermission(uri: Uri) {
        val rwFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        val rwOk = runCatching {
            context.contentResolver.takePersistableUriPermission(uri, rwFlags)
        }.isSuccess
        if (!rwOk) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    suspend fun resolveDocumentFromUri(uri: Uri, persistPermission: Boolean = true): DocumentItem =
        withContext(Dispatchers.IO) {
            require(FileSafetyUtils.isSafeIncomingUri(context, uri)) {
                CoreLocale.text("Заблокирован небезопасный URI документа", "Blocked unsafe document URI")
            }
            if (persistPermission && uri.scheme.equals("content", ignoreCase = true)) {
                persistUriPermission(uri)
            }
            var rawName = uri.lastPathSegment?.substringAfterLast('/') ?: "document"
            var size = 0L
            val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()

            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { rawName = it }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                    }
                }
            }

            val displayName = FileSafetyUtils.sanitizeFileName(rawName)
            val format = DocumentFormat.fromFileName(displayName, mime)
            val source = if (uri.scheme.equals("file", ignoreCase = true) && !uri.path.isNullOrBlank()) {
                DocumentSource.LocalFile(uri.path!!)
            } else {
                DocumentSource.ContentUri(uri.toString())
            }
            val id = hashSource(source.rawId)
            val savedMeta = runCatching { db.getDocumentById(id) }.getOrNull()
            DocumentItem(
                id = id,
                source = source,
                displayName = displayName,
                format = format,
                sizeBytes = size,
                lastModifiedMs = System.currentTimeMillis(),
                lastOpenedMs = System.currentTimeMillis(),
                lastPage = savedMeta?.lastPage ?: 0,
                totalPages = savedMeta?.totalPages ?: 0,
                isFavorite = savedMeta?.isFavorite == true,
                favoriteFolderId = savedMeta?.favoriteFolderId
            )
        }

    suspend fun recordOpened(item: DocumentItem) = withContext(Dispatchers.IO) {
        // Avoid polluting recent_documents with temporary files inside cacheDir (converted / toolkit previews)
        val src = item.source
        if (src is DocumentSource.LocalFile && isInsideCacheDir(src.asFile())) {
            return@withContext
        }
        db.upsertRecent(item.copy(lastOpenedMs = System.currentTimeMillis()))
        _recents.value = db.getRecents()
    }

    private fun isInsideCacheDir(file: File): Boolean {
        val cacheCanonical = runCatching { context.cacheDir.canonicalPath }.getOrNull() ?: return false
        val fileCanonical = runCatching { file.canonicalPath }.getOrNull() ?: return false
        return fileCanonical == cacheCanonical || fileCanonical.startsWith("$cacheCanonical${File.separator}")
    }

    suspend fun removeRecent(id: String) = withContext(Dispatchers.IO) {
        val existing = runCatching { db.getDocumentById(id) }.getOrNull()
        db.removeRecent(id)
        val safeHash = FileSafetyUtils.sanitizeFileName(id, "doc")
        runCatching { FileSafetyUtils.safeChildFile(File(context.filesDir, "drafts"), safeHash, "doc").deleteRecursively() }
        if (existing?.source is DocumentSource.ContentUri) {
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    existing.source.asUri(),
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        _recents.value = db.getRecents()
    }

    suspend fun updateProgress(id: String, page: Int, totalPages: Int) = withContext(Dispatchers.IO) {
        db.updateReadingProgress(id, page, totalPages)
        _recents.value = db.getRecents()
    }

    suspend fun toggleFavorite(item: DocumentItem) = withContext(Dispatchers.IO) {
        val src = item.source
        if (src is DocumentSource.LocalFile && isInsideCacheDir(src.asFile())) {
            return@withContext
        }
        val next = !item.isFavorite
        db.setFavorite(item, next)
        _recents.value = db.getRecents()
        _scannedFiles.value = _scannedFiles.value.map {
            if (it.id == item.id) it.copy(isFavorite = next, favoriteFolderId = if (next) it.favoriteFolderId else null) else it
        }
    }

    suspend fun createFavoriteFolder(rawName: String): FavoriteFolder? = withContext(Dispatchers.IO) {
        val name = rawName.trim()
        if (name.isEmpty()) return@withContext null
        val now = System.currentTimeMillis()
        val id = hashSource("fav_folder_${now}_$name")
        val folder = db.createFavoriteFolder(id, name, now)
        _favoriteFolders.value = db.getFavoriteFolders()
        folder
    }

    suspend fun renameFavoriteFolder(id: String, rawName: String) = withContext(Dispatchers.IO) {
        val name = rawName.trim()
        if (name.isEmpty()) return@withContext
        db.renameFavoriteFolder(id, name)
        _favoriteFolders.value = db.getFavoriteFolders()
    }

    suspend fun deleteFavoriteFolder(id: String) = withContext(Dispatchers.IO) {
        db.deleteFavoriteFolder(id)
        _favoriteFolders.value = db.getFavoriteFolders()
        _recents.value = db.getRecents()
        _scannedFiles.value = _scannedFiles.value.map {
            if (it.favoriteFolderId == id) it.copy(favoriteFolderId = null) else it
        }
    }

    suspend fun moveFavoriteToFolder(item: DocumentItem, folderId: String?) = withContext(Dispatchers.IO) {
        val src = item.source
        if (src is DocumentSource.LocalFile && isInsideCacheDir(src.asFile())) {
            return@withContext
        }
        db.setFavoriteFolder(item, folderId)
        _recents.value = db.getRecents()
        _scannedFiles.value = _scannedFiles.value.map {
            if (it.id == item.id) it.copy(isFavorite = true, favoriteFolderId = folderId) else it
        }
    }

    suspend fun pinSafFolder(treeUri: Uri): Boolean = withContext(Dispatchers.IO) {
        val rwOk = runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }.isSuccess
        val permGranted = rwOk || runCatching {
            context.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }.isSuccess
        if (!permGranted) return@withContext false

        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext false
        val displayName = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Folder" }
        db.upsertPinnedFolder(
            PinnedFolder(
                treeUri = treeUri.toString(),
                displayName = displayName,
                addedAtMs = System.currentTimeMillis()
            )
        )
        _pinnedFolders.value = db.getPinnedFolders()
        true
    }

    suspend fun unpinSafFolder(treeUri: String) = withContext(Dispatchers.IO) {
        db.removePinnedFolder(treeUri)
        runCatching {
            context.contentResolver.releasePersistableUriPermission(
                treeUri.toUri(),
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }
        _pinnedFolders.value = db.getPinnedFolders()
    }

    suspend fun listSafFolderDocuments(treeUriString: String): List<DocumentItem> = withContext(Dispatchers.IO) {
        val treeUri = runCatching { treeUriString.toUri() }.getOrNull() ?: return@withContext emptyList()
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext emptyList()
        val childrenUri = runCatching { DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId) }.getOrNull()
            ?: return@withContext emptyList()
        val recentsById = db.getRecents().associateBy { it.id }
        val result = mutableListOf<DocumentItem>()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        suspendRunCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val childId = c.getString(0) ?: continue
                    val rawName = c.getString(1) ?: continue
                    val name = FileSafetyUtils.sanitizeFileName(rawName)
                    val mime = c.getString(2) ?: ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) continue
                    val format = DocumentFormat.fromFileName(name, mime)
                    if (format == DocumentFormat.UNKNOWN) continue
                    val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                    val source = DocumentSource.ContentUri(fileUri.toString())
                    val id = hashSource(source.rawId)
                    val savedMeta = recentsById[id]
                    val folderDisplayName = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "" }
                    result.add(
                        DocumentItem(
                            id = id,
                            source = source,
                            displayName = name,
                            format = format,
                            sizeBytes = c.getLong(3),
                            lastModifiedMs = c.getLong(4),
                            lastOpenedMs = savedMeta?.lastOpenedMs ?: 0L,
                            lastPage = savedMeta?.lastPage ?: 0,
                            totalPages = savedMeta?.totalPages ?: 0,
                            isFavorite = savedMeta?.isFavorite == true,
                            favoriteFolderId = savedMeta?.favoriteFolderId,
                            originLabel = folderDisplayName
                        )
                    )
                }
            }
        }
        result.sortedByDescending { it.lastModifiedMs }
    }

    internal fun database(): GlassDocsDatabase = db

    companion object {
        fun queryDisplayName(context: Context, uri: Uri): String? {
            runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val raw = c.getString(0)
                        if (!raw.isNullOrBlank()) return FileSafetyUtils.sanitizeFileName(raw)
                    }
                }
            }
            return uri.lastPathSegment?.substringAfterLast('/')?.let { FileSafetyUtils.sanitizeFileName(it) }
        }

        fun hashSource(raw: String): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
            return digest.take(12).joinToString("") { "%02x".format(it) }
        }
    }
}
