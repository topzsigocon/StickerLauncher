package com.stickerlauncher.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WorkspaceEntity::class, WorkspacePageEntity::class, StickerItemEntity::class, AssetEntity::class, ThemeEntity::class],
    version = 3,
    exportSchema = true
)
abstract class StickerLauncherDatabase : RoomDatabase() {
    abstract fun workspaceDao(): WorkspaceDao
    abstract fun assetDao(): AssetDao

    companion object {
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workspaces ADD COLUMN visualStyleKey TEXT NOT NULL DEFAULT 'sticker_cards'")
                db.execSQL("ALTER TABLE workspaces ADD COLUMN coverEmoji TEXT NOT NULL DEFAULT '✨'")
                db.execSQL("ALTER TABLE workspaces ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workspaces ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE workspaces ADD COLUMN isActive INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE workspaces SET isActive = 0")
                db.execSQL("UPDATE workspaces SET isActive = 1 WHERE id = 'workspace-personal'")
            }
        }

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS installed_themes (
                        id TEXT NOT NULL PRIMARY KEY,
                        name TEXT NOT NULL,
                        installDirectory TEXT NOT NULL,
                        schemaVersion INTEGER NOT NULL,
                        appVersion TEXT NOT NULL,
                        createdAtEpochMs INTEGER NOT NULL,
                        installedAtEpochMs INTEGER NOT NULL,
                        sortOrder INTEGER NOT NULL DEFAULT 0,
                        isActive INTEGER NOT NULL DEFAULT 0,
                        isFavorite INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_installed_themes_sortOrder ON installed_themes(sortOrder)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_installed_themes_isActive ON installed_themes(isActive)")
            }
        }

        @Volatile private var INSTANCE: StickerLauncherDatabase? = null

        fun getInstance(context: Context): StickerLauncherDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StickerLauncherDatabase::class.java,
                    "sticker_launcher.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { INSTANCE = it }
            }
    }
}
