package com.stickerlauncher.feature.worlds

import androidx.room.withTransaction
import com.stickerlauncher.core.database.StickerLauncherDatabase
import com.stickerlauncher.core.database.WorkspaceEntity
import com.stickerlauncher.core.database.WorkspacePageEntity
import java.util.UUID

/** Transactional world/page operations. Existing workspace IDs and sticker rows remain intact. */
class MiniWorldRepository(private val db: StickerLauncherDatabase) {
    private val dao = db.workspaceDao()

    fun observeWorlds() = dao.observeWorkspaces()

    suspend fun ensureStarterWorlds() {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = dao.getAllWorkspaces()
            val starters = listOf(
                Starter("workspace-personal", "Personal", MiniWorldStyle.SCRAPBOOK, true),
                Starter("workspace-work", "Work", MiniWorldStyle.MINIMAL, false),
                Starter("workspace-games", "Games", MiniWorldStyle.ARCADE, false),
                Starter("workspace-favorites", "Favorites", MiniWorldStyle.CELEBRATION, true)
            )
            starters.forEachIndexed { index, starter ->
                if (existing.none { it.id == starter.id }) {
                    val pageId = "${starter.id}-page-1"
                    dao.upsertWorkspace(WorkspaceEntity(
                        starter.id, starter.name, pageId, now, now,
                        starter.style.key, starter.style.defaultCover, index,
                        starter.favorite, starter.id == "workspace-personal" && existing.isEmpty()
                    ))
                    dao.upsertPage(WorkspacePageEntity(pageId, starter.id, 0, "Page 1", now, now))
                }
            }
            // Repair legacy/incomplete starter records without replacing existing user content.
            dao.getAllWorkspaces().forEach { world ->
                if (dao.getPagesForWorkspace(world.id).isEmpty()) {
                    val pageId = "${world.id}-page-1"
                    dao.upsertPage(WorkspacePageEntity(pageId, world.id, 0, "Page 1", now, now))
                    dao.setWorkspaceActivePage(world.id, pageId, now)
                }
            }
            // Enforce exactly one active world and ensure its active page belongs to it.
            val activeWorlds = dao.getActiveWorkspaces()
            val active = activeWorlds.firstOrNull()
            val activePages = active?.let { dao.getPagesForWorkspace(it.id) }.orEmpty()
            val activePageIsValid = active != null && activePages.any { it.id == active.activePageId }
            if (activeWorlds.size != 1 || !activePageIsValid) {
                val preferred = active?.takeIf { activePageIsValid }
                    ?: dao.getWorkspace("workspace-personal")
                    ?: dao.getAllWorkspaces().first()
                val pageId = preferred.activePageId.takeIf { id ->
                    dao.getPagesForWorkspace(preferred.id).any { it.id == id }
                } ?: dao.getPagesForWorkspace(preferred.id).first().id
                dao.clearActiveWorkspace()
                dao.activateWorkspace(preferred.id, pageId, now)
            }
        }
    }

    suspend fun createWorld(name: String, style: MiniWorldStyle = MiniWorldStyle.STICKER_CARDS): String {
        val clean = name.trim().take(40)
        require(clean.isNotEmpty()) { "World name cannot be empty" }
        val id = "world-${UUID.randomUUID()}"
        val pageId = "$id-page-1"
        val now = System.currentTimeMillis()
        db.withTransaction {
            dao.upsertWorkspace(WorkspaceEntity(id, clean, pageId, now, now, style.key, style.defaultCover,
                dao.getAllWorkspaces().size, false, false))
            dao.upsertPage(WorkspacePageEntity(pageId, id, 0, "Page 1", now, now))
        }
        return id
    }

    suspend fun switchWorld(worldId: String) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            val world = dao.getWorkspace(worldId) ?: error("Mini World not found")
            val pages = dao.getPagesForWorkspace(worldId)
            val activeIndex = WorldThemeIntegrationPolicy.activePageIndex(
                world.activePageId, pages.map { it.id }
            )
            val pageId = pages.getOrNull(activeIndex)?.id ?: error("Mini World has no page")
            dao.clearActiveWorkspace()
            dao.activateWorkspace(worldId, pageId, now)
        }
    }

    suspend fun renameWorld(worldId: String, name: String) {
        val clean = name.trim().take(40)
        require(clean.isNotEmpty())
        dao.renameWorkspace(worldId, clean, System.currentTimeMillis())
    }

    suspend fun setAppearance(worldId: String, style: MiniWorldStyle, cover: String = style.defaultCover) {
        dao.updateWorkspaceAppearance(worldId, style.key, cover, System.currentTimeMillis())
    }

    suspend fun setFavorite(worldId: String, favorite: Boolean) {
        dao.setWorkspaceFavorite(worldId, favorite, System.currentTimeMillis())
    }

    suspend fun duplicateWorld(sourceId: String, newName: String): String {
        val clean = newName.trim().take(40)
        require(clean.isNotEmpty()) { "World name cannot be empty" }
        val copyId = "world-${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        db.withTransaction {
            val source = dao.getWorkspace(sourceId) ?: error("Mini World not found")
            val pages = dao.getPagesForWorkspace(sourceId)
            val sourcePages = pages.ifEmpty {
                listOf(WorkspacePageEntity("legacy-empty", sourceId, 0, "Page 1", now, now))
            }
            val newPages = sourcePages.mapIndexed { index, page ->
                WorkspacePageEntity("$copyId-page-${index + 1}", copyId, index, page.name, now, now)
            }
            val activeIndex = WorldThemeIntegrationPolicy.activePageIndex(
                source.activePageId, pages.map { it.id }
            ).coerceAtLeast(0)
            dao.upsertWorkspace(WorkspaceEntity(
                copyId, clean, newPages[activeIndex].id, now, now,
                WorldThemeIntegrationPolicy.duplicatedWorldCanvasStyle(source.visualStyleKey),
                source.coverEmoji, dao.getAllWorkspaces().size, false, false
            ))
            newPages.forEachIndexed { index, newPage ->
                dao.upsertPage(newPage)
                pages.getOrNull(index)?.let { originalPage ->
                    val copiedItems = dao.getItems(originalPage.id).map { item ->
                        item.copy(id = "sticker-${UUID.randomUUID()}", pageId = newPage.id)
                    }
                    if (copiedItems.isNotEmpty()) dao.upsertItems(copiedItems)
                }
            }
        }
        return copyId
    }

    suspend fun deleteWorld(worldId: String) {
        db.withTransaction {
            val worlds = dao.getAllWorkspaces()
            require(worlds.size > 1) { "At least one Mini World must remain" }
            val target = dao.getWorkspace(worldId) ?: error("Mini World not found")
            dao.deleteWorkspace(worldId) // Foreign-key cascade removes pages and their stickers.
            if (target.isActive) {
                val replacement = dao.getAllWorkspaces().firstOrNull()
                    ?: error("At least one Mini World must remain")
                val page = dao.getPagesForWorkspace(replacement.id).firstOrNull()
                    ?: error("Replacement world has no page")
                dao.clearActiveWorkspace()
                dao.activateWorkspace(replacement.id, page.id, System.currentTimeMillis())
            }
        }
    }

    suspend fun createPage(worldId: String, name: String = "New Page"): String {
        val clean = name.trim().ifEmpty { "New Page" }.take(40)
        val id = "page-${UUID.randomUUID()}"
        val now = System.currentTimeMillis()
        db.withTransaction {
            require(dao.getWorkspace(worldId) != null) { "Mini World not found" }
            val pages = dao.getPagesForWorkspace(worldId)
            dao.upsertPage(WorkspacePageEntity(id, worldId, pages.size, clean, now, now))
        }
        return id
    }

    suspend fun switchPage(worldId: String, pageId: String) {
        db.withTransaction {
            require(dao.getWorkspace(worldId) != null) { "Mini World not found" }
            require(dao.getPage(pageId)?.workspaceId == worldId) { "Page does not belong to this world" }
            dao.clearActiveWorkspace()
            dao.activateWorkspace(worldId, pageId, System.currentTimeMillis())
        }
    }

    suspend fun renamePage(pageId: String, name: String) {
        val clean = name.trim().take(40)
        require(clean.isNotEmpty())
        dao.renamePage(pageId, clean, System.currentTimeMillis())
    }

    suspend fun deletePage(worldId: String, pageId: String) {
        db.withTransaction {
            val world = dao.getWorkspace(worldId) ?: error("Mini World not found")
            val pages = dao.getPagesForWorkspace(worldId)
            require(pages.size > 1) { "At least one page must remain in each world" }
            require(pages.any { it.id == pageId }) { "Page not found in this Mini World" }
            dao.deletePage(pageId)
            val remaining = dao.getPagesForWorkspace(worldId)
            // Move indices out of the unique range before compacting to 0..n-1.
            remaining.forEachIndexed { index, page -> dao.setPageOrder(page.id, 10_000 + index, System.currentTimeMillis()) }
            remaining.forEachIndexed { index, page -> dao.setPageOrder(page.id, index, System.currentTimeMillis()) }
            if (world.activePageId == pageId) {
                if (world.isActive) {
                    dao.clearActiveWorkspace()
                    dao.activateWorkspace(worldId, remaining.first().id, System.currentTimeMillis())
                } else {
                    dao.setWorkspaceActivePage(worldId, remaining.first().id, System.currentTimeMillis())
                }
            }
        }
    }

    suspend fun moveWorld(worldId: String, direction: Int) {
        require(direction == -1 || direction == 1)
        db.withTransaction {
            val worlds = dao.getAllWorkspaces()
            val from = worlds.indexOfFirst { it.id == worldId }
            if (from < 0) error("Mini World not found")
            val to = (from + direction).coerceIn(0, worlds.lastIndex)
            if (from != to) {
                val reordered = worlds.toMutableList().apply { add(to, removeAt(from)) }
                reordered.forEachIndexed { index, world -> dao.setWorkspaceOrder(world.id, index, System.currentTimeMillis()) }
            }
        }
    }

    suspend fun movePage(worldId: String, pageId: String, direction: Int) {
        require(direction == -1 || direction == 1)
        db.withTransaction {
            val pages = dao.getPagesForWorkspace(worldId)
            val from = pages.indexOfFirst { it.id == pageId }
            if (from < 0) error("Page not found in this Mini World")
            val to = (from + direction).coerceIn(0, pages.lastIndex)
            if (from != to) {
                val reordered = pages.toMutableList().apply { add(to, removeAt(from)) }
                reordered.forEachIndexed { index, page -> dao.setPageOrder(page.id, 10_000 + index, System.currentTimeMillis()) }
                reordered.forEachIndexed { index, page -> dao.setPageOrder(page.id, index, System.currentTimeMillis()) }
            }
        }
    }

    private data class Starter(val id: String, val name: String, val style: MiniWorldStyle, val favorite: Boolean)
}
