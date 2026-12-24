package com.stickerlauncher.feature.editor

import android.content.Context
import java.util.UUID
import androidx.room.withTransaction
import com.stickerlauncher.core.database.AssetEntity
import com.stickerlauncher.core.database.StickerItemEntity
import com.stickerlauncher.core.database.StickerLauncherDatabase
import com.stickerlauncher.core.database.WorkspaceEntity
import com.stickerlauncher.core.database.WorkspacePageEntity
import com.stickerlauncher.engine.sticker.LayerProperties
import com.stickerlauncher.engine.sticker.StickerDocument
import com.stickerlauncher.engine.sticker.StickerStyle
import com.stickerlauncher.engine.sticker.Transform2D

/** Room-backed workspace and asset repository. The page snapshot is replaced atomically. */
class StickerWorkspaceRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = StickerLauncherDatabase.getInstance(appContext)
    private val workspaceDao = db.workspaceDao()
    private val assetDao = db.assetDao()

    suspend fun loadOrCreateDefault(): WorkspaceSnapshot {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = workspaceDao.getAllWorkspaces()
            if (existing.isEmpty()) {
                workspaceDao.upsertWorkspace(
                    WorkspaceEntity(DEFAULT_WORKSPACE_ID, "Personal", DEFAULT_PAGE_ID, now, now, isActive = true)
                )
                workspaceDao.upsertPage(
                    WorkspacePageEntity(DEFAULT_PAGE_ID, DEFAULT_WORKSPACE_ID, 0, "Page 1", now, now)
                )
            } else if (workspaceDao.getActiveWorkspace() == null) {
                val personal = existing.firstOrNull { it.id == DEFAULT_WORKSPACE_ID } ?: existing.first()
                val pages = workspaceDao.getPagesForWorkspace(personal.id)
                val pageId = pages.firstOrNull()?.id ?: personal.activePageId
                workspaceDao.clearActiveWorkspace()
                workspaceDao.activateWorkspace(personal.id, pageId, now)
            }
        }
        val active = workspaceDao.getActiveWorkspace() ?: error("No active Mini World")
        val pages = workspaceDao.getPagesForWorkspace(active.id)
        val activePage = pages.firstOrNull { it.id == active.activePageId } ?: pages.firstOrNull()
            ?: error("Active Mini World has no page")
        val items = workspaceDao.getItems(activePage.id).map(StickerItemEntity::toDocument)
        val paths = assetDao.getAll().associate { it.id to it.relativePath }
        return WorkspaceSnapshot(items, paths, active.id, activePage.id, active.name, active.visualStyleKey, activePage.name)
    }

    suspend fun listPages(workspaceId: String): List<WorkspacePageEntity> =
        workspaceDao.getPagesForWorkspace(workspaceId)

    suspend fun loadPage(workspaceId: String, pageId: String): WorkspaceSnapshot {
        val workspace = workspaceDao.getWorkspace(workspaceId) ?: error("Mini World not found")
        val page = workspaceDao.getPage(pageId)?.takeIf { it.workspaceId == workspaceId }
            ?: error("Page does not belong to this Mini World")
        val items = workspaceDao.getItems(pageId).map(StickerItemEntity::toDocument)
        val paths = assetDao.getAll().associate { it.id to it.relativePath }
        return WorkspaceSnapshot(items, paths, workspace.id, page.id, workspace.name, workspace.visualStyleKey, page.name)
    }

    /** Saves to the captured page identity, never whichever page happens to be active later. */
    suspend fun savePage(workspaceId: String, pageId: String, stickers: List<StickerDocument>) {
        val page = workspaceDao.getPage(pageId)?.takeIf { it.workspaceId == workspaceId }
            ?: error("Cannot save: page no longer belongs to this Mini World")
        val entities = stickers.map { it.toEntity(page.id) }
        db.withTransaction { workspaceDao.replacePageItems(page.id, entities) }
    }

    suspend fun setActivePage(workspaceId: String, pageId: String) {
        require(workspaceDao.getPage(pageId)?.workspaceId == workspaceId) { "Page does not belong to this Mini World" }
        db.withTransaction {
            workspaceDao.clearActiveWorkspace()
            workspaceDao.activateWorkspace(workspaceId, pageId, System.currentTimeMillis())
        }
    }

    suspend fun createPage(workspaceId: String, name: String = "New Page"): WorkspacePageEntity {
        val cleanName = name.trim().take(40)
        require(cleanName.isNotEmpty()) { "Page name cannot be empty" }
        return db.withTransaction {
            workspaceDao.getWorkspace(workspaceId) ?: error("Mini World not found")
            val pages = workspaceDao.getPagesForWorkspace(workspaceId)
            val now = System.currentTimeMillis()
            WorkspacePageEntity("page-${UUID.randomUUID()}", workspaceId, pages.size, cleanName, now, now)
                .also { workspaceDao.upsertPage(it) }
        }
    }

    suspend fun renamePage(workspaceId: String, pageId: String, name: String) {
        val cleanName = name.trim().take(40)
        require(cleanName.isNotEmpty()) { "Page name cannot be empty" }
        require(workspaceDao.getPage(pageId)?.workspaceId == workspaceId) { "Page does not belong to this Mini World" }
        workspaceDao.renamePage(pageId, cleanName, System.currentTimeMillis())
    }

    suspend fun movePage(workspaceId: String, pageId: String, direction: Int) {
        require(direction == -1 || direction == 1)
        db.withTransaction {
            val pages = workspaceDao.getPagesForWorkspace(workspaceId)
            val from = pages.indexOfFirst { it.id == pageId }
            if (from < 0) error("Page not found in this Mini World")
            val to = (from + direction).coerceIn(0, pages.lastIndex)
            if (from != to) {
                val reordered = pages.toMutableList().apply { add(to, removeAt(from)) }
                val now = System.currentTimeMillis()
                reordered.forEachIndexed { index, page -> workspaceDao.setPageOrder(page.id, 10_000 + index, now) }
                reordered.forEachIndexed { index, page -> workspaceDao.setPageOrder(page.id, index, now) }
            }
        }
    }

    /** Deletes a page only when another page remains; active-page replacement is atomic. */
    suspend fun deletePage(workspaceId: String, pageId: String): String? {
        return db.withTransaction {
            val workspace = workspaceDao.getWorkspace(workspaceId) ?: error("Mini World not found")
            val pages = workspaceDao.getPagesForWorkspace(workspaceId)
            require(pages.any { it.id == pageId }) { "Page does not belong to this Mini World" }
            require(pages.size > 1) { "At least one page must remain in each Mini World" }
            val deletingActivePage = workspace.activePageId == pageId
            workspaceDao.deletePage(pageId)
            val remaining = workspaceDao.getPagesForWorkspace(workspaceId)
            val now = System.currentTimeMillis()
            remaining.forEachIndexed { index, page -> workspaceDao.setPageOrder(page.id, 10_000 + index, now) }
            remaining.forEachIndexed { index, page -> workspaceDao.setPageOrder(page.id, index, now) }
            if (deletingActivePage) {
                val replacement = remaining.first()
                workspaceDao.setWorkspaceActivePage(workspaceId, replacement.id, now)
                replacement.id
            } else null
        }
    }

    suspend fun registerAsset(asset: ImportedStickerAsset) {
        assetDao.upsert(
            AssetEntity(
                id = asset.id,
                relativePath = asset.relativePath,
                mimeType = asset.mimeType,
                sizeBytes = asset.sizeBytes,
                sha256 = asset.sha256,
                createdAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    /**
     * Removes the database row first inside a transaction. The asset foreign key uses
     * RESTRICT, so a concurrent sticker reference prevents deletion before the file is touched.
     * A failed filesystem cleanup leaves only an orphan file, never a live DB row with a
     * missing file; orphan files can be safely collected by [pruneOrphanAssetFiles].
     */
    suspend fun removeUnreferencedAsset(assetId: String): Boolean {
        val removed = db.withTransaction {
            if (workspaceDao.countAssetReferences(assetId) > 0) return@withTransaction null
            val asset = assetDao.get(assetId) ?: return@withTransaction null
            assetDao.delete(assetId)
            asset
        } ?: return false
        val file = ManagedAssetPathPolicy.resolve(appContext.filesDir, removed.relativePath) ?: return true
        if (!file.exists()) return true
        if (!file.isFile) return false
        return file.delete()
    }

    /**
     * Collects registered assets no longer referenced by any sticker. This is useful after
     * a world/page cascade delete, where Room removes sticker rows but intentionally keeps
     * shared asset rows until reference counts have been checked.
     */
    suspend fun pruneUnreferencedAssets(): Int {
        var removedCount = 0
        assetDao.getAll().forEach { candidate ->
            val removed = db.withTransaction {
                if (workspaceDao.countAssetReferences(candidate.id) != 0) return@withTransaction null
                val current = assetDao.get(candidate.id) ?: return@withTransaction null
                assetDao.delete(candidate.id)
                current
            } ?: return@forEach

            val file = ManagedAssetPathPolicy.resolve(appContext.filesDir, removed.relativePath)
            if (file == null || !file.exists() || (file.isFile && file.delete())) {
                removedCount++
            }
        }
        return removedCount
    }

    /** Removes unregistered files left by interrupted imports or failed post-delete cleanup. */
    suspend fun pruneOrphanAssetFiles(): Int {
        val knownPaths = assetDao.getAll().mapNotNull { asset ->
            ManagedAssetPathPolicy.resolve(appContext.filesDir, asset.relativePath)?.canonicalPath
        }.toSet()
        val directory = java.io.File(appContext.filesDir, "sticker-assets")
        if (!directory.exists() || !directory.isDirectory) return 0
        var deleted = 0
        directory.listFiles()?.forEach { file ->
            val canonical = runCatching { file.canonicalPath }.getOrNull()
            if (file.isFile && canonical != null && canonical !in knownPaths && file.delete()) deleted++
        }
        return deleted
    }

    private fun StickerDocument.toEntity(pageId: String) = StickerItemEntity(
        id = id, pageId = pageId, assetId = assetId, title = title,
        x = transform.x, y = transform.y, width = transform.width, height = transform.height,
        rotationDegrees = transform.rotationDegrees, scaleX = transform.scaleX, scaleY = transform.scaleY,
        opacity = transform.opacity, zIndex = layer.zIndex, visible = layer.visible, locked = layer.locked,
        outlineArgb = style.outlineArgb, outlineWidth = style.outlineWidth,
        shadowEnabled = style.shadowEnabled, shadowRadius = style.shadowRadius,
        shadowOpacity = style.shadowOpacity, fallbackArgb = fallbackArgb
    )

    private fun StickerItemEntity.toDocument() = StickerDocument(
        id = id, assetId = assetId, title = title,
        transform = Transform2D(x, y, width, height, rotationDegrees, scaleX, scaleY, opacity),
        layer = LayerProperties(zIndex, visible, locked),
        style = StickerStyle(outlineArgb, outlineWidth, shadowEnabled, shadowRadius, shadowOpacity),
        fallbackArgb = fallbackArgb
    )

    companion object {
        const val DEFAULT_WORKSPACE_ID = "workspace-personal"
        const val DEFAULT_PAGE_ID = "workspace-personal-page-1"
    }
}

data class WorkspaceSnapshot(
    val stickers: List<StickerDocument>,
    val assetRelativePaths: Map<String, String>,
    val workspaceId: String,
    val pageId: String,
    val workspaceName: String,
    val visualStyleKey: String,
    val pageName: String
)
