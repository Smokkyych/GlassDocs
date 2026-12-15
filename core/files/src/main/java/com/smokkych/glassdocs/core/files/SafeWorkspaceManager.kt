package com.smokkych.glassdocs.core.files

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages isolated working copies in cacheDir, crash-safe drafts in filesDir/drafts,
 * and atomic save / Save As fallback for read-only SAF URIs (e.g., Telegram attachments).
 */
class SafeWorkspaceManager(
    private val context: Context,
    private val fileRepository: FileRepository
) {
    private val workspaceRoot = File(context.cacheDir, "workspace")
    private val draftsRoot = File(context.filesDir, "drafts")
    private val workspaceLocks = ConcurrentHashMap<String, Mutex>()

    private suspend fun <T> withDocLock(docHash: String, block: suspend () -> T): T {
        val mutex = workspaceLocks.computeIfAbsent(docHash) { Mutex() }
        return mutex.withLock { block() }
    }

    private fun resolveWorkingExtension(item: DocumentItem): String {
        val fallbackExt = item.format.extension.ifBlank { "bin" }
        val lastDot = item.displayName.lastIndexOf('.')
        if (lastDot in 1 until item.displayName.lastIndex) {
            val candidate = item.displayName.substring(lastDot + 1).lowercase()
            val isKnownOrShort = candidate in DocumentFormat.allSupportedExtensions ||
                (item.format == DocumentFormat.UNKNOWN && candidate.length <= 6 && candidate.all { it.isLetterOrDigit() })
            if (isKnownOrShort) {
                return FileSafetyUtils.sanitizeExtension(candidate, fallbackExt)
            }
        }
        return FileSafetyUtils.sanitizeExtension(fallbackExt, "bin")
    }

    suspend fun openWorkspace(item: DocumentItem): OpenedWorkspace = withContext(Dispatchers.IO) {
        val docHash = FileSafetyUtils.sanitizeFileName(item.id, "doc")
        withDocLock(docHash) {
            val ext = resolveWorkingExtension(item)
            val docDir = FileSafetyUtils.safeChildFile(workspaceRoot, docHash, "doc").apply { mkdirs() }
            runCatching { docDir.setLastModified(System.currentTimeMillis()) }
            val workingFile = FileSafetyUtils.safeChildFile(docDir, "working.$ext", "working.bin")

            copySourceToFile(item.source, workingFile)
            // Refresh directory mtime so pruneStaleCaches never treats an active reopened workspace as >24h stale
            runCatching { docDir.setLastModified(System.currentTimeMillis()) }

            val existingDraft = fileRepository.database().getDraft(docHash)?.takeIf {
                File(it.draftPath).exists()
            }

            OpenedWorkspace(
                docHash = docHash,
                source = item.source,
                displayName = FileSafetyUtils.sanitizeFileName(item.displayName),
                format = item.format,
                workingFile = workingFile,
                existingDraft = existingDraft
            )
        }
    }

    /**
     * Opens an isolated temporary working copy for one-off Converter / PDF Toolkit tasks
     * so background conversions never collide with or overwrite an active ViewerScreen workspace.
     */
    suspend fun openEphemeralWorkspace(item: DocumentItem): OpenedWorkspace = withContext(Dispatchers.IO) {
        val tempHash = "tmp_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val ext = resolveWorkingExtension(item)
        val docDir = FileSafetyUtils.safeChildFile(workspaceRoot, tempHash, "tmp_doc").apply { mkdirs() }
        val workingFile = FileSafetyUtils.safeChildFile(docDir, "working.$ext", "working.bin")
        copySourceToFile(item.source, workingFile)
        runCatching { docDir.setLastModified(System.currentTimeMillis()) }

        OpenedWorkspace(
            docHash = tempHash,
            source = item.source,
            displayName = FileSafetyUtils.sanitizeFileName(item.displayName),
            format = item.format,
            workingFile = workingFile,
            existingDraft = null
        )
    }

    private fun copySourceToFile(source: DocumentSource, targetFile: File) {
        when (source) {
            is DocumentSource.LocalFile -> {
                val orig = source.asFile()
                require(orig.exists() && orig.canRead()) { "Cannot read file: ${orig.name}" }
                orig.copyTo(targetFile, overwrite = true)
            }
            is DocumentSource.ContentUri -> {
                val uri = source.asUri()
                require(FileSafetyUtils.isSafeIncomingUri(context, uri)) {
                    "Blocked unsafe URI"
                }
                val input = context.contentResolver.openInputStream(uri)
                    ?: error("Cannot open URI stream")
                input.use { inp ->
                    FileOutputStream(targetFile).use { out -> inp.copyTo(out) }
                }
            }
        }
    }

    suspend fun restoreDraftIntoWorkspace(workspace: OpenedWorkspace): Boolean = withContext(Dispatchers.IO) {
        withDocLock(workspace.docHash) {
            val draft = workspace.existingDraft ?: return@withDocLock false
            val draftFile = File(draft.draftPath)
            if (!draftFile.exists()) return@withDocLock false
            draftFile.copyTo(workspace.workingFile, overwrite = true)
            runCatching { workspace.workingFile.parentFile?.setLastModified(System.currentTimeMillis()) }
            true
        }
    }

    suspend fun backupDraft(workspace: OpenedWorkspace) = withContext(Dispatchers.IO) {
        withDocLock(workspace.docHash) {
            if (!workspace.workingFile.exists()) return@withDocLock
            val dir = FileSafetyUtils.safeChildFile(draftsRoot, workspace.docHash, "doc").apply { mkdirs() }
            val ext = FileSafetyUtils.sanitizeExtension(workspace.workingFile.extension, "bin")
            val target = File(dir, "draft.$ext")
            val tmp = File(dir, "draft.$ext.tmp")

            try {
                workspace.workingFile.copyTo(tmp, overwrite = true)
                if (tmp.length() > 0 || workspace.workingFile.length() == 0L) {
                    val moved = tmp.renameTo(target)
                    if (!moved) {
                        tmp.copyTo(target, overwrite = true)
                        tmp.delete()
                    }
                    fileRepository.database().upsertDraft(
                        DraftRecord(
                            docHash = workspace.docHash,
                            originalSource = workspace.source.rawId,
                            displayName = workspace.displayName,
                            draftPath = target.absolutePath,
                            updatedAtMs = System.currentTimeMillis()
                        )
                    )
                }
            } finally {
                if (tmp.exists()) tmp.delete()
            }
        }
    }

    suspend fun clearDraft(docHash: String) = withContext(Dispatchers.IO) {
        val safeHash = FileSafetyUtils.sanitizeFileName(docHash, "doc")
        withDocLock(safeHash) {
            fileRepository.database().deleteDraft(safeHash)
            runCatching { FileSafetyUtils.safeChildFile(draftsRoot, safeHash, "doc").deleteRecursively() }
        }
    }

    suspend fun cleanWorkspace(docHash: String) = withContext(Dispatchers.IO) {
        val safeHash = FileSafetyUtils.sanitizeFileName(docHash, "doc")
        withDocLock(safeHash) {
            runCatching { FileSafetyUtils.safeChildFile(workspaceRoot, safeHash, "doc").deleteRecursively() }
        }
        if (safeHash.startsWith("tmp_")) {
            workspaceLocks.remove(safeHash)
        }
    }

    /**
     * Removes stale temporary directories from cacheDir older than [maxAgeMs].
     */
    suspend fun pruneStaleCaches(
        maxAgeMs: Long = 24L * 60L * 60L * 1000L,
        activeDocHash: String? = null
    ) = withContext(Dispatchers.IO) {
        val cutoff = System.currentTimeMillis() - maxAgeMs
        val dirs = listOf(
            workspaceRoot,
            File(context.cacheDir, "converted"),
            File(context.cacheDir, "pdf_images_export"),
            File(context.cacheDir, "pdf_split_pages"),
            File(context.cacheDir, "exports"),
            File(context.cacheDir, "print")
        )
        for (dir in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            val children = dir.listFiles() ?: continue
            for (child in children) {
                if (dir == workspaceRoot) {
                    if (activeDocHash != null && child.name == activeDocHash) continue
                    val existingLock = workspaceLocks[child.name]
                    if (existingLock != null && existingLock.isLocked) continue
                    withDocLock(child.name) {
                        if (child.exists() && child.lastModified() < cutoff) {
                            runCatching { child.deleteRecursively() }
                        }
                    }
                    if (!child.exists() && child.name.startsWith("tmp_")) {
                        workspaceLocks.remove(child.name)
                    }
                } else if (child.lastModified() < cutoff) {
                    runCatching { child.deleteRecursively() }
                }
            }
        }
    }

    suspend fun saveToOriginal(workspace: OpenedWorkspace): SaveResult = withContext(Dispatchers.IO) {
        if (!workspace.workingFile.exists() || !workspace.workingFile.canRead()) {
            return@withContext SaveResult.Error("Working file missing")
        }

        return@withContext when (val src = workspace.source) {
            is DocumentSource.LocalFile -> {
                val target = src.asFile()
                if (!FileSafetyUtils.isSafeLocalPath(context.applicationInfo.dataDir, target.path)) {
                    return@withContext SaveResult.ReadOnlyNeedsSaveAs
                }
                if (target.exists() && !target.canWrite()) {
                    return@withContext SaveResult.ReadOnlyNeedsSaveAs
                }
                val tmp = File(target.parentFile, ".${target.name}.glassdocs.tmp")
                try {
                    workspace.workingFile.copyTo(tmp, overwrite = true)
                    if (!tmp.renameTo(target)) {
                        workspace.workingFile.copyTo(target, overwrite = true)
                        tmp.delete()
                    }
                    clearDraft(workspace.docHash)
                    SaveResult.Saved
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: SecurityException) {
                    SaveResult.ReadOnlyNeedsSaveAs
                } catch (e: FileNotFoundException) {
                    SaveResult.ReadOnlyNeedsSaveAs
                } catch (e: IOException) {
                    val msg = e.message.orEmpty()
                    if (msg.contains("EACCES", ignoreCase = true) ||
                        msg.contains("Permission denied", ignoreCase = true) ||
                        msg.contains("Read-only", ignoreCase = true) ||
                        msg.contains("Operation not permitted", ignoreCase = true)
                    ) {
                        SaveResult.ReadOnlyNeedsSaveAs
                    } else {
                        SaveResult.Error(e.message ?: "Save failed", e)
                    }
                } catch (e: Exception) {
                    SaveResult.Error(e.message ?: "Save failed", e)
                } finally {
                    if (tmp.exists()) runCatching { tmp.delete() }
                }
            }
            is DocumentSource.ContentUri -> {
                val uri = src.asUri()
                if (!FileSafetyUtils.isSafeIncomingUri(context, uri) || !isUriWritable(uri)) {
                    return@withContext SaveResult.ReadOnlyNeedsSaveAs
                }
                try {
                    // Open workingFile BEFORE opening "wt" so an unreadable workingFile never truncates target to 0 bytes
                    FileInputStream(workspace.workingFile).use { inp ->
                        val pfd = try {
                            context.contentResolver.openFileDescriptor(uri, "wt")
                        } catch (_: SecurityException) {
                            return@withContext SaveResult.ReadOnlyNeedsSaveAs
                        } catch (_: IllegalArgumentException) {
                            return@withContext SaveResult.ReadOnlyNeedsSaveAs
                        } catch (_: UnsupportedOperationException) {
                            return@withContext SaveResult.ReadOnlyNeedsSaveAs
                        } catch (_: FileNotFoundException) {
                            return@withContext SaveResult.ReadOnlyNeedsSaveAs
                        } ?: return@withContext SaveResult.ReadOnlyNeedsSaveAs

                        pfd.use { descriptor ->
                            FileOutputStream(descriptor.fileDescriptor).use { out ->
                                inp.copyTo(out)
                                out.flush()
                            }
                        }
                    }
                    clearDraft(workspace.docHash)
                    SaveResult.Saved
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: SecurityException) {
                    SaveResult.ReadOnlyNeedsSaveAs
                } catch (e: Exception) {
                    SaveResult.Error(e.message ?: "URI save failed", e)
                }
            }
        }
    }

    suspend fun saveAs(workspace: OpenedWorkspace, targetUri: Uri): SaveResult = withContext(Dispatchers.IO) {
        if (!workspace.workingFile.exists() || !workspace.workingFile.canRead()) {
            return@withContext SaveResult.Error("Working file missing")
        }
        try {
            FileInputStream(workspace.workingFile).use { inp ->
                val out = FileSafetyUtils.openWriteStream(context.contentResolver, targetUri)
                    ?: return@withContext SaveResult.Error("Cannot open output stream for destination")
                out.use { outputStream ->
                    inp.copyTo(outputStream)
                    outputStream.flush()
                }
            }
            clearDraft(workspace.docHash)
            SaveResult.Saved
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            SaveResult.Error(e.message ?: "Save As failed", e)
        }
    }

    private fun isUriWritable(uri: Uri): Boolean {
        if (!uri.scheme.equals("content", ignoreCase = true)) return false
        return try {
            if (DocumentsContract.isDocumentUri(context, uri)) {
                context.contentResolver.query(
                    uri,
                    arrayOf(DocumentsContract.Document.COLUMN_FLAGS),
                    null,
                    null,
                    null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        val flags = c.getInt(0)
                        return (flags and DocumentsContract.Document.FLAG_SUPPORTS_WRITE) != 0
                    }
                }
                return false
            }
            // Non-document content URIs (e.g. FileProvider from Telegram/Files) are treated as read-only
            // unless we explicitly hold a persisted write grant for that exact URI.
            context.contentResolver.persistedUriPermissions.any {
                it.uri == uri && it.isWritePermission
            }
        } catch (_: Exception) {
            false
        }
    }
}
