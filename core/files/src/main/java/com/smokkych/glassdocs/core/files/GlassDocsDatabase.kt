package com.smokkych.glassdocs.core.files

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal class GlassDocsDatabase(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE recent_documents (
                id TEXT PRIMARY KEY,
                source_raw TEXT NOT NULL,
                display_name TEXT NOT NULL,
                format_name TEXT NOT NULL,
                size_bytes INTEGER NOT NULL DEFAULT 0,
                last_modified_ms INTEGER NOT NULL DEFAULT 0,
                last_opened_ms INTEGER NOT NULL DEFAULT 0,
                last_page INTEGER NOT NULL DEFAULT 0,
                total_pages INTEGER NOT NULL DEFAULT 0,
                is_favorite INTEGER NOT NULL DEFAULT 0,
                favorite_folder_id TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE pinned_folders (
                tree_uri TEXT PRIMARY KEY,
                display_name TEXT NOT NULL,
                added_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE favorite_folders (
                id TEXT PRIMARY KEY,
                name TEXT NOT NULL,
                created_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE document_drafts (
                doc_hash TEXT PRIMARY KEY,
                original_source TEXT NOT NULL,
                display_name TEXT NOT NULL,
                draft_path TEXT NOT NULL,
                updated_at_ms INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching {
                db.execSQL("ALTER TABLE recent_documents ADD COLUMN favorite_folder_id TEXT")
            }
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS favorite_folders (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    created_at_ms INTEGER NOT NULL
                )
                """.trimIndent()
            )
        }
    }

    private inline fun <T> SQLiteDatabase.inTransaction(block: () -> T): T {
        beginTransaction()
        try {
            val result = block()
            setTransactionSuccessful()
            return result
        } finally {
            endTransaction()
        }
    }

    fun upsertRecent(item: DocumentItem) {
        val db = writableDatabase
        db.inTransaction {
            val (existingFav, existingFolderId) = queryFavoriteMeta(db, item.id)
            val cv = ContentValues().apply {
                put("id", item.id)
                put("source_raw", item.source.rawId)
                put("display_name", item.displayName)
                put("format_name", item.format.name)
                put("size_bytes", item.sizeBytes)
                put("last_modified_ms", item.lastModifiedMs)
                put("last_opened_ms", if (item.lastOpenedMs > 0) item.lastOpenedMs else System.currentTimeMillis())
                put("last_page", item.lastPage)
                put("total_pages", item.totalPages)
                put("is_favorite", if (item.isFavorite || existingFav) 1 else 0)
                val resolvedFolder = item.favoriteFolderId ?: existingFolderId
                if (resolvedFolder != null) put("favorite_folder_id", resolvedFolder) else putNull("favorite_folder_id")
            }
            db.insertWithOnConflict("recent_documents", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }
    }

    fun updateReadingProgress(id: String, page: Int, totalPages: Int) {
        val cv = ContentValues().apply {
            put("last_page", page)
            if (totalPages > 0) put("total_pages", totalPages)
            put("last_opened_ms", System.currentTimeMillis())
        }
        writableDatabase.update("recent_documents", cv, "id = ?", arrayOf(id))
    }

    fun setFavorite(item: DocumentItem, favorite: Boolean) {
        val db = writableDatabase
        db.inTransaction {
            val cv = ContentValues().apply {
                put("is_favorite", if (favorite) 1 else 0)
                if (!favorite) putNull("favorite_folder_id")
            }
            val updated = db.update("recent_documents", cv, "id = ?", arrayOf(item.id))
            if (updated == 0) {
                upsertRecent(item.copy(isFavorite = favorite, favoriteFolderId = if (favorite) item.favoriteFolderId else null))
            }
        }
    }

    fun setFavoriteFolder(item: DocumentItem, folderId: String?) {
        val db = writableDatabase
        db.inTransaction {
            val cv = ContentValues().apply {
                put("is_favorite", 1)
                if (folderId != null) put("favorite_folder_id", folderId) else putNull("favorite_folder_id")
            }
            val updated = db.update("recent_documents", cv, "id = ?", arrayOf(item.id))
            if (updated == 0) {
                upsertRecent(item.copy(isFavorite = true, favoriteFolderId = folderId))
            }
        }
    }

    fun createFavoriteFolder(id: String, name: String, createdAtMs: Long): FavoriteFolder {
        val cv = ContentValues().apply {
            put("id", id)
            put("name", name)
            put("created_at_ms", createdAtMs)
        }
        writableDatabase.insertWithOnConflict("favorite_folders", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        return FavoriteFolder(id = id, name = name, createdAtMs = createdAtMs)
    }

    fun renameFavoriteFolder(id: String, newName: String) {
        val cv = ContentValues().apply { put("name", newName) }
        writableDatabase.update("favorite_folders", cv, "id = ?", arrayOf(id))
    }

    fun deleteFavoriteFolder(id: String) {
        val db = writableDatabase
        db.inTransaction {
            val cv = ContentValues().apply { putNull("favorite_folder_id") }
            db.update("recent_documents", cv, "favorite_folder_id = ?", arrayOf(id))
            db.delete("favorite_folders", "id = ?", arrayOf(id))
        }
    }

    fun getFavoriteFolders(): List<FavoriteFolder> {
        val list = mutableListOf<FavoriteFolder>()
        readableDatabase.rawQuery(
            "SELECT id, name, created_at_ms FROM favorite_folders ORDER BY created_at_ms ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    FavoriteFolder(
                        id = c.getString(0),
                        name = c.getString(1),
                        createdAtMs = c.getLong(2)
                    )
                )
            }
        }
        return list
    }

    fun removeRecent(id: String) {
        val db = writableDatabase
        db.inTransaction {
            db.delete("recent_documents", "id = ?", arrayOf(id))
            db.delete("document_drafts", "doc_hash = ?", arrayOf(id))
        }
    }

    fun getDocumentById(id: String): DocumentItem? {
        readableDatabase.rawQuery(
            "SELECT * FROM recent_documents WHERE id = ? LIMIT 1",
            arrayOf(id)
        ).use { c ->
            return if (c.moveToFirst()) readDocumentRow(c) else null
        }
    }

    fun getRecents(): List<DocumentItem> {
        val list = mutableListOf<DocumentItem>()
        // Always include ALL favorites regardless of age alongside the 200 most recent documents
        readableDatabase.rawQuery(
            """
            SELECT * FROM recent_documents
            WHERE is_favorite = 1
               OR id IN (SELECT id FROM recent_documents ORDER BY last_opened_ms DESC LIMIT 200)
            ORDER BY last_opened_ms DESC
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(readDocumentRow(c))
            }
        }
        return list
    }

    private fun readDocumentRow(c: android.database.Cursor): DocumentItem {
        val raw = c.getString(c.getColumnIndexOrThrow("source_raw"))
        val source = DocumentSource.parse(raw)
        val formatName = c.getString(c.getColumnIndexOrThrow("format_name"))
        val format = runCatching { DocumentFormat.valueOf(formatName) }.getOrDefault(DocumentFormat.UNKNOWN)
        val folderCol = c.getColumnIndex("favorite_folder_id")
        val folderId = if (folderCol >= 0 && !c.isNull(folderCol)) c.getString(folderCol) else null
        val originLabel = if (source is DocumentSource.LocalFile) {
            java.io.File(source.path).parentFile?.name.orEmpty()
        } else {
            ""
        }
        return DocumentItem(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            source = source,
            displayName = c.getString(c.getColumnIndexOrThrow("display_name")),
            format = format,
            sizeBytes = c.getLong(c.getColumnIndexOrThrow("size_bytes")),
            lastModifiedMs = c.getLong(c.getColumnIndexOrThrow("last_modified_ms")),
            lastOpenedMs = c.getLong(c.getColumnIndexOrThrow("last_opened_ms")),
            lastPage = c.getInt(c.getColumnIndexOrThrow("last_page")),
            totalPages = c.getInt(c.getColumnIndexOrThrow("total_pages")),
            isFavorite = c.getInt(c.getColumnIndexOrThrow("is_favorite")) == 1,
            favoriteFolderId = folderId,
            originLabel = originLabel
        )
    }

    fun upsertPinnedFolder(folder: PinnedFolder) {
        val cv = ContentValues().apply {
            put("tree_uri", folder.treeUri)
            put("display_name", folder.displayName)
            put("added_at_ms", folder.addedAtMs)
        }
        writableDatabase.insertWithOnConflict("pinned_folders", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun removePinnedFolder(treeUri: String) {
        writableDatabase.delete("pinned_folders", "tree_uri = ?", arrayOf(treeUri))
    }

    fun getPinnedFolders(): List<PinnedFolder> {
        val list = mutableListOf<PinnedFolder>()
        readableDatabase.rawQuery(
            "SELECT * FROM pinned_folders ORDER BY added_at_ms DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    PinnedFolder(
                        treeUri = c.getString(c.getColumnIndexOrThrow("tree_uri")),
                        displayName = c.getString(c.getColumnIndexOrThrow("display_name")),
                        addedAtMs = c.getLong(c.getColumnIndexOrThrow("added_at_ms"))
                    )
                )
            }
        }
        return list
    }

    fun upsertDraft(draft: DraftRecord) {
        val cv = ContentValues().apply {
            put("doc_hash", draft.docHash)
            put("original_source", draft.originalSource)
            put("display_name", draft.displayName)
            put("draft_path", draft.draftPath)
            put("updated_at_ms", draft.updatedAtMs)
        }
        writableDatabase.insertWithOnConflict("document_drafts", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getDraft(docHash: String): DraftRecord? {
        readableDatabase.rawQuery(
            "SELECT * FROM document_drafts WHERE doc_hash = ?",
            arrayOf(docHash)
        ).use { c ->
            if (c.moveToFirst()) {
                return DraftRecord(
                    docHash = c.getString(c.getColumnIndexOrThrow("doc_hash")),
                    originalSource = c.getString(c.getColumnIndexOrThrow("original_source")),
                    displayName = c.getString(c.getColumnIndexOrThrow("display_name")),
                    draftPath = c.getString(c.getColumnIndexOrThrow("draft_path")),
                    updatedAtMs = c.getLong(c.getColumnIndexOrThrow("updated_at_ms"))
                )
            }
        }
        return null
    }

    fun deleteDraft(docHash: String) {
        writableDatabase.delete("document_drafts", "doc_hash = ?", arrayOf(docHash))
    }

    private fun queryFavoriteMeta(db: SQLiteDatabase, id: String): Pair<Boolean, String?> {
        db.rawQuery("SELECT is_favorite, favorite_folder_id FROM recent_documents WHERE id = ?", arrayOf(id)).use { c ->
            if (!c.moveToFirst()) return false to null
            val fav = c.getInt(0) == 1
            val folder = if (!c.isNull(1)) c.getString(1) else null
            return fav to folder
        }
    }

    companion object {
        private const val DB_NAME = "glassdocs.db"
        private const val DB_VERSION = 2
    }
}
