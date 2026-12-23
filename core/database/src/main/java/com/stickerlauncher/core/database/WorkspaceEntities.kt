package com.stickerlauncher.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "workspaces")
data class WorkspaceEntity(
    @PrimaryKey val id: String,
    val name: String,
    val activePageId: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long,
    @ColumnInfo(defaultValue = "'sticker_cards'") val visualStyleKey: String = "sticker_cards",
    @ColumnInfo(defaultValue = "'✨'") val coverEmoji: String = "✨",
    @ColumnInfo(defaultValue = "0") val sortOrder: Int = 0,
    @ColumnInfo(defaultValue = "0") val isFavorite: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isActive: Boolean = false
)

@Entity(
    tableName = "workspace_pages",
    foreignKeys = [ForeignKey(
        entity = WorkspaceEntity::class,
        parentColumns = ["id"], childColumns = ["workspaceId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("workspaceId"), Index(value = ["workspaceId", "pageIndex"], unique = true)]
)
data class WorkspacePageEntity(
    @PrimaryKey val id: String,
    val workspaceId: String,
    val pageIndex: Int,
    val name: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "sticker_items",
    foreignKeys = [
        ForeignKey(
            entity = WorkspacePageEntity::class,
            parentColumns = ["id"], childColumns = ["pageId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"], childColumns = ["assetId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("pageId"), Index("assetId")]
)
data class StickerItemEntity(
    @PrimaryKey val id: String,
    val pageId: String,
    val assetId: String?,
    val title: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val rotationDegrees: Float,
    val scaleX: Float,
    val scaleY: Float,
    val opacity: Float,
    val zIndex: Long,
    val visible: Boolean,
    val locked: Boolean,
    val outlineArgb: Long,
    val outlineWidth: Float,
    val shadowEnabled: Boolean,
    val shadowRadius: Float,
    val shadowOpacity: Float,
    val fallbackArgb: Long
)

@Entity(tableName = "assets", indices = [Index(value = ["sha256"]), Index(value = ["relativePath"], unique = true)])
data class AssetEntity(
    @PrimaryKey val id: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String,
    val createdAtEpochMs: Long
)
