package com.stickerlauncher.core.database

import androidx.room.Dao
import androidx.room.Upsert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkspaceDao {
    @Upsert
    suspend fun upsertWorkspace(workspace: WorkspaceEntity)

    @Upsert
    suspend fun upsertPage(page: WorkspacePageEntity)

    @Upsert
    suspend fun upsertItems(items: List<StickerItemEntity>)

    @Query("SELECT * FROM workspaces WHERE id = :id LIMIT 1")
    suspend fun getWorkspace(id: String): WorkspaceEntity?

    @Query("SELECT * FROM workspaces ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    suspend fun getAllWorkspaces(): List<WorkspaceEntity>

    @Query("SELECT * FROM workspaces ORDER BY sortOrder ASC, createdAtEpochMs ASC")
    fun observeWorkspaces(): Flow<List<WorkspaceEntity>>

    @Query("SELECT * FROM workspaces WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveWorkspace(): WorkspaceEntity?

    @Query("SELECT * FROM workspaces WHERE isActive = 1 ORDER BY sortOrder ASC")
    suspend fun getActiveWorkspaces(): List<WorkspaceEntity>

    @Query("UPDATE workspaces SET isActive = 0")
    suspend fun clearActiveWorkspace()

    @Query("UPDATE workspaces SET isActive = 1, activePageId = :pageId, updatedAtEpochMs = :now WHERE id = :workspaceId")
    suspend fun activateWorkspace(workspaceId: String, pageId: String, now: Long)

    @Query("UPDATE workspaces SET activePageId = :pageId, updatedAtEpochMs = :now WHERE id = :workspaceId")
    suspend fun setWorkspaceActivePage(workspaceId: String, pageId: String, now: Long)

    @Query("UPDATE workspaces SET name = :name, updatedAtEpochMs = :now WHERE id = :id")
    suspend fun renameWorkspace(id: String, name: String, now: Long)

    @Query("UPDATE workspaces SET visualStyleKey = :styleKey, coverEmoji = :coverEmoji, updatedAtEpochMs = :now WHERE id = :id")
    suspend fun updateWorkspaceAppearance(id: String, styleKey: String, coverEmoji: String, now: Long)

    @Query("UPDATE workspaces SET isFavorite = :favorite, updatedAtEpochMs = :now WHERE id = :id")
    suspend fun setWorkspaceFavorite(id: String, favorite: Boolean, now: Long)

    @Query("UPDATE workspaces SET sortOrder = :order, updatedAtEpochMs = :now WHERE id = :id")
    suspend fun setWorkspaceOrder(id: String, order: Int, now: Long)

    @Query("DELETE FROM workspaces WHERE id = :id")
    suspend fun deleteWorkspace(id: String)

    @Query("SELECT * FROM workspace_pages WHERE workspaceId = :workspaceId ORDER BY pageIndex ASC")
    suspend fun getPagesForWorkspace(workspaceId: String): List<WorkspacePageEntity>

    @Query("SELECT * FROM workspace_pages WHERE workspaceId = :workspaceId ORDER BY pageIndex ASC")
    fun observePagesForWorkspace(workspaceId: String): Flow<List<WorkspacePageEntity>>

    @Query("DELETE FROM workspace_pages WHERE id = :pageId")
    suspend fun deletePage(pageId: String)

    @Query("UPDATE workspace_pages SET name = :name, updatedAtEpochMs = :now WHERE id = :pageId")
    suspend fun renamePage(pageId: String, name: String, now: Long)

    @Query("UPDATE workspace_pages SET pageIndex = :newIndex, updatedAtEpochMs = :now WHERE id = :pageId")
    suspend fun setPageOrder(pageId: String, newIndex: Int, now: Long)

    @Query("SELECT * FROM workspace_pages WHERE id = :id LIMIT 1")
    suspend fun getPage(id: String): WorkspacePageEntity?

    @Query("SELECT * FROM sticker_items WHERE pageId = :pageId ORDER BY zIndex ASC")
    suspend fun getItems(pageId: String): List<StickerItemEntity>

    @Query("SELECT * FROM sticker_items WHERE pageId = :pageId ORDER BY zIndex ASC")
    fun observeItems(pageId: String): Flow<List<StickerItemEntity>>

    @Query("DELETE FROM sticker_items WHERE pageId = :pageId")
    suspend fun deleteItemsForPage(pageId: String)

    suspend fun replacePageItems(pageId: String, items: List<StickerItemEntity>) {
        deleteItemsForPage(pageId)
        if (items.isNotEmpty()) upsertItems(items)
    }

    @Query("SELECT COUNT(*) FROM sticker_items WHERE assetId = :assetId")
    suspend fun countAssetReferences(assetId: String): Int

    @androidx.room.Insert(onConflict = androidx.room.OnConflictStrategy.ABORT)
    suspend fun insertTheme(theme: ThemeEntity)

    @androidx.room.Update
    suspend fun updateTheme(theme: ThemeEntity)

    @Query("SELECT * FROM installed_themes ORDER BY sortOrder ASC, installedAtEpochMs DESC")
    suspend fun getInstalledThemes(): List<ThemeEntity>

    @Query("SELECT * FROM installed_themes WHERE id = :id LIMIT 1")
    suspend fun getTheme(id: String): ThemeEntity?

    @Query("SELECT * FROM installed_themes WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveTheme(): ThemeEntity?

    @Query("UPDATE installed_themes SET isActive = 0")
    suspend fun clearActiveTheme()

    @Query("UPDATE installed_themes SET isActive = 1 WHERE id = :id")
    suspend fun setActiveTheme(id: String)

    @androidx.room.Transaction
    suspend fun activateTheme(id: String): Boolean {
        if (getTheme(id) == null) return false
        clearActiveTheme()
        setActiveTheme(id)
        return true
    }

    @Query("UPDATE installed_themes SET name = :name WHERE id = :id")
    suspend fun renameTheme(id: String, name: String)

    @Query("UPDATE installed_themes SET isFavorite = :favorite WHERE id = :id")
    suspend fun setThemeFavorite(id: String, favorite: Boolean)

    @Query("DELETE FROM installed_themes WHERE id = :id AND isActive = 0")
    suspend fun deleteInactiveTheme(id: String): Int

    /** Startup recovery only: remove a catalog row whose managed directory is missing/invalid. */
    @Query("DELETE FROM installed_themes WHERE id = :id")
    suspend fun deleteThemeForRecovery(id: String): Int
}

@Dao
interface AssetDao {
    @Upsert
    suspend fun upsert(asset: AssetEntity)

    @Upsert
    suspend fun upsertAll(assets: List<AssetEntity>)

    @Query("SELECT * FROM assets WHERE id = :id LIMIT 1")
    suspend fun get(id: String): AssetEntity?

    @Query("SELECT * FROM assets")
    suspend fun getAll(): List<AssetEntity>

    @Query("DELETE FROM assets WHERE id = :id")
    suspend fun delete(id: String)
}
