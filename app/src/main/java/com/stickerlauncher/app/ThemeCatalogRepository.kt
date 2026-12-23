package com.stickerlauncher.app

import androidx.room.withTransaction
import com.stickerlauncher.core.database.StickerLauncherDatabase
import com.stickerlauncher.core.database.ThemeEntity
import com.stickerlauncher.engine.theme.ThemeInstallationEngine
import com.stickerlauncher.engine.theme.ThemePackageImporter
import com.stickerlauncher.engine.theme.ThemePackageWriter
import com.stickerlauncher.engine.theme.ThemeManifest
import java.io.File

/** Coordinates verified package staging, filesystem installation and the persistent Room catalog. */
class ThemeCatalogRepository(
    private val database: StickerLauncherDatabase,
    private val appFilesDirectory: File,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val themesDirectory get() = File(appFilesDirectory, "themes")
    private val stagingDirectory get() = File(appFilesDirectory, "theme-staging")

    sealed interface InstallResult {
        data class Installed(val theme: ThemeEntity) : InstallResult
        data class Rejected(val reason: String) : InstallResult
    }

    data class ThemeStorageDetails(
        val totalBytes: Long,
        val fileCount: Int,
        val assetFiles: List<String>,
        val isDirectoryHealthy: Boolean
    )

    suspend fun installPackage(packageFile: File): InstallResult {
        if (!stagingDirectory.exists() && !stagingDirectory.mkdirs()) return InstallResult.Rejected("Cannot create staging directory")
        val staged = File(stagingDirectory, "import-${now()}-${packageFile.nameWithoutExtension.hashCode()}")
        val stageResult = ThemePackageImporter.stage(packageFile, staged)
        if (stageResult !is ThemePackageImporter.Result.Staged) return InstallResult.Rejected((stageResult as ThemePackageImporter.Result.Rejected).reason)
        val manifest = parseManifest(stageResult.manifestBytes.toString(Charsets.UTF_8))
            ?: run { staged.deleteRecursively(); return InstallResult.Rejected("Invalid theme manifest") }
        val dao = database.workspaceDao()
        try {
            if (dao.getTheme(manifest.id) != null) return InstallResult.Rejected("Theme is already registered")
            val installed = ThemeInstallationEngine.install(staged, themesDirectory)
            if (installed !is ThemeInstallationEngine.Result.Installed) return InstallResult.Rejected((installed as ThemeInstallationEngine.Result.Rejected).reason)
            val entity = ThemeEntity(
                id = manifest.id, name = manifest.name, installDirectory = installed.directory.absolutePath,
                schemaVersion = manifest.schemaVersion, appVersion = manifest.appVersion,
                createdAtEpochMs = manifest.createdAt, installedAtEpochMs = now(),
                sortOrder = dao.getInstalledThemes().size
            )
            try {
                database.withTransaction { dao.insertTheme(entity) }
            } catch (failure: Exception) {
                installed.directory.deleteRecursively()
                return InstallResult.Rejected("Theme catalog registration failed; installation rolled back")
            }
            return InstallResult.Installed(entity)
        } finally {
            staged.deleteRecursively()
        }
    }

    suspend fun exportPackage(themeId: String, destination: File): ThemePackageWriter.Result {
        val theme = database.workspaceDao().getTheme(themeId)
            ?: return ThemePackageWriter.Result.Rejected("Theme is not installed")
        val root = themesDirectory.canonicalFile
        val directory = File(theme.installDirectory).canonicalFile
        if (!directory.toPath().startsWith(root.toPath()) || directory == root || !directory.isDirectory) {
            return ThemePackageWriter.Result.Rejected("Theme storage failed validation")
        }
        fun required(name: String): ByteArray? = File(directory, name).takeIf { it.isFile }?.readBytes()
        val workspace = required("workspace.json") ?: return ThemePackageWriter.Result.Rejected("Theme workspace data is missing")
        val styles = required("styles.json") ?: return ThemePackageWriter.Result.Rejected("Theme styles are missing")
        val preview = required("preview.webp") ?: return ThemePackageWriter.Result.Rejected("Theme preview is missing")
        val assetsRoot = File(directory, "assets")
        val assets = linkedMapOf<String, ByteArray>()
        if (assetsRoot.exists()) {
            val canonicalAssets = assetsRoot.canonicalFile
            assetsRoot.walkTopDown().filter { it.isFile }.forEach { file ->
                if (java.nio.file.Files.isSymbolicLink(file.toPath())) return@forEach
                val canonical = file.canonicalFile
                if (!canonical.toPath().startsWith(canonicalAssets.toPath())) return@forEach
                val relative = canonicalAssets.toPath().relativize(canonical.toPath()).toString().replace(File.separatorChar, '/')
                if (assets.size >= com.stickerlauncher.engine.theme.ThemeArchivePolicy.MAX_ASSET_ENTRIES) {
                    return ThemePackageWriter.Result.Rejected("Theme contains too many assets")
                }
                assets[relative] = canonical.readBytes()
            }
        }
        val manifest = ThemeManifest(
            format = com.stickerlauncher.engine.theme.ThemeManifestValidator.FORMAT,
            schemaVersion = theme.schemaVersion,
            themeId = theme.id,
            name = theme.name,
            appVersion = theme.appVersion,
            createdAtEpochMillis = theme.createdAtEpochMs,
            assetCount = assets.size
        )
        return ThemePackageWriter.write(ThemePackageWriter.Payload(manifest, workspace, styles, preview, assets), destination)
    }

    /**
     * Reconciles Room and the theme filesystem after process death or an interrupted operation.
     * Call once during application startup, before exposing Theme Library state.
     * This method only touches entries directly owned by the private themes/staging directories.
     */
    suspend fun reconcileFilesystemState(): RecoveryReport {
        val dao = database.workspaceDao()
        if (!themesDirectory.exists() && !themesDirectory.mkdirs()) {
            return RecoveryReport(0, 0, 0, 1)
        }
        if (!stagingDirectory.exists()) stagingDirectory.mkdirs()

        var restored = 0
        var removed = 0
        var catalogRepairs = 0
        var failures = 0
        val root = themesDirectory.canonicalFile

        fun managedChild(file: File): Boolean =
            file.parentFile?.canonicalFile == root && file.canonicalFile.parentFile == root

        // Resolve interrupted delete/replace operations before inspecting normal directories.
        root.listFiles()?.filter { it.name.startsWith(".") }?.forEach { hidden ->
            if (!managedChild(hidden)) { failures++; return@forEach }
            val match = Regex("^\\.([a-zA-Z0-9][a-zA-Z0-9._-]{0,79})\\.(delete|backup|incoming)-(?:-?[0-9]+)$").matchEntire(hidden.name)
            if (match == null) {
                // Unknown hidden entries are left untouched for manual diagnosis.
                return@forEach
            }
            val themeId = match.groupValues[1]
            val operation = match.groupValues[2]
            val destination = File(root, themeId)
            val catalogEntry = dao.getTheme(themeId)
            try {
                when (operation) {
                    "delete" -> {
                        if (catalogEntry != null && !destination.exists()) {
                            java.nio.file.Files.move(hidden.toPath(), destination.toPath())
                            restored++
                        } else if (catalogEntry == null) {
                            if (hidden.deleteRecursively()) removed++ else failures++
                        }
                    }
                    "backup" -> {
                        if (catalogEntry != null && !destination.exists()) {
                            java.nio.file.Files.move(hidden.toPath(), destination.toPath())
                            restored++
                        } else if (destination.exists() || catalogEntry == null) {
                            if (hidden.deleteRecursively()) removed++ else failures++
                        }
                    }
                    "incoming" -> {
                        if (hidden.deleteRecursively()) removed++ else failures++
                    }
                }
            } catch (_: Exception) {
                failures++
            }
        }

        // A catalog row with missing files is stale; remove it transactionally.
        dao.getInstalledThemes().forEach { theme ->
            val directory = File(theme.installDirectory).canonicalFile
            val validLocation = directory.parentFile == root && directory.name == theme.id
            if (!validLocation || !directory.isDirectory) {
                try {
                    database.withTransaction { dao.deleteThemeForRecovery(theme.id) }
                    catalogRepairs++
                } catch (_: Exception) { failures++ }
            }
        }

        // Remove only valid, direct-child installations that have no Room catalog row.
        val registeredIds = dao.getInstalledThemes().mapTo(mutableSetOf()) { it.id }
        root.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") }?.forEach { directory ->
            if (!managedChild(directory) || directory.name in registeredIds) return@forEach
            val manifest = File(directory, "manifest.json")
            val declaresSameId = manifest.isFile && manifest.length() <= 16 * 1024 &&
                parseManifest(runCatching { manifest.readText(Charsets.UTF_8) }.getOrNull().orEmpty())?.id == directory.name
            if (declaresSameId) {
                if (directory.deleteRecursively()) removed++ else failures++
            }
        }

        // Staging directories are transient. Startup is the safe point to remove leftovers.
        stagingDirectory.listFiles()?.forEach { staged ->
            if (staged.isDirectory && staged.deleteRecursively()) removed++
            else if (staged.exists() && !staged.delete()) failures++
        }
        return RecoveryReport(restored, removed, catalogRepairs, failures)
    }

    data class RecoveryReport(
        val restoredDirectories: Int,
        val removedOrphans: Int,
        val repairedCatalogRows: Int,
        val failures: Int
    )

    suspend fun listInstalled(): List<ThemeEntity> = database.workspaceDao().getInstalledThemes()

    /** Returns a bounded, canonical-path inventory without following symbolic links. */
    suspend fun getStorageDetails(themeId: String): ThemeStorageDetails? {
        val theme = database.workspaceDao().getTheme(themeId) ?: return null
        val root = themesDirectory.canonicalFile
        val directory = File(theme.installDirectory).canonicalFile
        if (!directory.toPath().startsWith(root.toPath()) || directory == root || !directory.isDirectory) {
            return ThemeStorageDetails(0L, 0, emptyList(), false)
        }
        var total = 0L
        var count = 0
        val assets = mutableListOf<String>()
        val stack = ArrayDeque<File>()
        stack.add(directory)
        while (stack.isNotEmpty() && count <= 10_000) {
            val current = stack.removeLast()
            val children = current.listFiles() ?: return ThemeStorageDetails(total, count, assets, false)
            for (child in children) {
                if (java.nio.file.Files.isSymbolicLink(child.toPath())) continue
                val canonical = runCatching { child.canonicalFile }.getOrNull() ?: continue
                if (!canonical.toPath().startsWith(directory.toPath())) continue
                if (child.isDirectory) stack.add(child)
                else if (child.isFile) {
                    count++
                    total = (total + child.length()).coerceAtLeast(total)
                    val relative = directory.toPath().relativize(child.toPath()).toString().replace(File.separatorChar, '/')
                    if (relative.startsWith("assets/")) assets.add(relative)
                }
                if (count > 10_000) return ThemeStorageDetails(total, count, assets.take(200), false)
            }
        }
        return ThemeStorageDetails(total, count, assets.sorted().take(200), true)
    }

    suspend fun getActive(): ThemeEntity? = database.workspaceDao().getActiveTheme()

    suspend fun activate(themeId: String): Boolean = database.withTransaction {
        database.workspaceDao().activateTheme(themeId)
    }

    suspend fun rename(themeId: String, newName: String): Boolean {
        val name = newName.trim()
        if (name.isEmpty() || name.length > 80) return false
        val dao = database.workspaceDao()
        if (dao.getTheme(themeId) == null) return false
        dao.renameTheme(themeId, name)
        return true
    }

    suspend fun setFavorite(themeId: String, favorite: Boolean): Boolean {
        val dao = database.workspaceDao()
        if (dao.getTheme(themeId) == null) return false
        dao.setThemeFavorite(themeId, favorite)
        return true
    }

    /** Quarantines files first, removes only inactive catalog entries, then deletes quarantine. */
    suspend fun deleteInactive(themeId: String): Boolean {
        val dao = database.workspaceDao()
        val theme = dao.getTheme(themeId) ?: return false
        if (theme.isActive) return false
        val directory = File(theme.installDirectory).canonicalFile
        val root = themesDirectory.canonicalFile
        if (!directory.toPath().startsWith(root.toPath()) || directory == root) return false
        if (!directory.exists()) return database.withTransaction { dao.deleteInactiveTheme(themeId) == 1 }
        val quarantine = File(root, ".${themeId}.delete-${now()}")
        if (quarantine.exists()) return false
        try {
            java.nio.file.Files.move(directory.toPath(), quarantine.toPath())
            val removed = database.withTransaction { dao.deleteInactiveTheme(themeId) == 1 }
            if (!removed) {
                java.nio.file.Files.move(quarantine.toPath(), directory.toPath())
                return false
            }
            quarantine.deleteRecursively()
            return true
        } catch (_: Exception) {
            if (quarantine.exists() && !directory.exists()) runCatching { java.nio.file.Files.move(quarantine.toPath(), directory.toPath()) }
            return false
        }
    }

    private data class ParsedManifest(val id: String, val name: String, val schemaVersion: Int, val appVersion: String, val createdAt: Long)
    private fun parseManifest(json: String): ParsedManifest? {
        fun string(key: String) = Regex("\\\"$key\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"\\\\])*)\\\"").find(json)?.groupValues?.get(1)
            ?.replace("\\\\\"", "\\\"")?.replace("\\\\\\\\", "\\\\")
        fun number(key: String) = Regex("\\\"$key\\\"\\s*:\\s*(-?[0-9]+)").find(json)?.groupValues?.get(1)?.toLongOrNull()
        return ParsedManifest(string("themeId") ?: return null, string("name") ?: return null,
            number("schemaVersion")?.toInt() ?: return null, string("appVersion") ?: return null,
            number("createdAtEpochMillis") ?: return null)
    }
}

