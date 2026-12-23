package com.stickerlauncher.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Persistent catalog entry for an installed, self-contained theme package. */
@Entity(tableName = "installed_themes", indices = [Index(value = ["sortOrder"]), Index(value = ["isActive"])])
data class ThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val installDirectory: String,
    val schemaVersion: Int,
    val appVersion: String,
    val createdAtEpochMs: Long,
    val installedAtEpochMs: Long,
    val sortOrder: Int = 0,
    val isActive: Boolean = false,
    val isFavorite: Boolean = false
)
