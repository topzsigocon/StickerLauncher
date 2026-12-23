package com.stickerlauncher.engine.theme

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/** Installs a previously verified staging directory without exposing partial themes. */
object ThemeInstallationEngine {
    enum class ExistingPolicy { REJECT, REPLACE }

    sealed interface Result {
        data class Installed(val themeId: String, val directory: File, val replaced: Boolean) : Result
        data class Rejected(val reason: String) : Result
    }

    fun install(stagedDirectory: File, themesDirectory: File, policy: ExistingPolicy = ExistingPolicy.REJECT): Result {
        if (!stagedDirectory.isDirectory) return Result.Rejected("Staged theme directory does not exist")
        val manifestFile = File(stagedDirectory, "manifest.json")
        if (!manifestFile.isFile || manifestFile.length() > 16 * 1024) return Result.Rejected("Missing or oversized theme manifest")
        val manifest = parseManifest(manifestFile.readText(Charsets.UTF_8))
            ?: return Result.Rejected("Invalid theme manifest")
        val validation = ThemeManifestValidator.validate(manifest)
        if (validation is ThemeManifestValidation.Invalid) return Result.Rejected(validation.reason)
        val files = stagedDirectory.walkTopDown().filter { it.isFile }.toList()
        if (files.size > ThemeArchivePolicy.MAX_ENTRIES) return Result.Rejected("Theme contains too many files")
        val assetFiles = files.count { it.relativeTo(stagedDirectory).invariantSeparatorsPath.startsWith("assets/") }
        if (assetFiles != manifest.assetCount) return Result.Rejected("Theme asset count does not match manifest")
        val destinationRoot = themesDirectory.canonicalFile
        if (!destinationRoot.exists() && !destinationRoot.mkdirs()) return Result.Rejected("Cannot create themes directory")
        val destination = File(destinationRoot, manifest.themeId)
        if (!destination.canonicalFile.toPath().startsWith(destinationRoot.toPath())) return Result.Rejected("Unsafe theme destination")
        val exists = destination.exists()
        if (exists && policy == ExistingPolicy.REJECT) return Result.Rejected("Theme ID is already installed")

        val incoming = File(destinationRoot, ".${manifest.themeId}.incoming-${System.nanoTime()}")
        val backup = File(destinationRoot, ".${manifest.themeId}.backup-${System.nanoTime()}")
        try {
            copyTree(stagedDirectory, incoming)
            if (exists) move(destination, backup)
            try {
                move(incoming, destination)
            } catch (failure: Exception) {
                if (backup.exists() && !destination.exists()) move(backup, destination)
                throw failure
            }
            if (backup.exists()) backup.deleteRecursively()
            return Result.Installed(manifest.themeId, destination, exists)
        } catch (_: Exception) {
            incoming.deleteRecursively()
            if (backup.exists() && !destination.exists()) runCatching { move(backup, destination) }
            return Result.Rejected("Theme installation failed; previous installation was preserved")
        } finally {
            if (incoming.exists()) incoming.deleteRecursively()
        }
    }

    private fun copyTree(source: File, destination: File) {
        if (!destination.mkdirs()) throw IllegalStateException("Cannot create installation staging")
        for (file in source.walkTopDown().filter { it.isFile }) {
            val relative = file.relativeTo(source).invariantSeparatorsPath
            if (!ThemeArchivePolicy.isSafeEntryPath(relative)) throw IllegalArgumentException("Unsafe staged path")
            val target = File(destination, relative)
            if (!target.canonicalFile.toPath().startsWith(destination.canonicalFile.toPath())) throw IllegalArgumentException("Unsafe destination path")
            target.parentFile?.mkdirs()
            Files.copy(file.toPath(), target.toPath())
        }
    }

    private fun move(from: File, to: File) {
        try { Files.move(from.toPath(), to.toPath(), StandardCopyOption.ATOMIC_MOVE) }
        catch (_: java.nio.file.AtomicMoveNotSupportedException) { Files.move(from.toPath(), to.toPath()) }
    }

    private fun parseManifest(json: String): ThemeManifest? {
        fun string(key: String): String? = Regex("\\\"${key}\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"\\\\])*)\\\"").find(json)?.groupValues?.get(1)
            ?.replace("\\\\\"", "\"")?.replace("\\\\\\\\", "\\\\")
        fun number(key: String): Long? = Regex("\\\"${key}\\\"\\s*:\\s*(-?[0-9]+)").find(json)?.groupValues?.get(1)?.toLongOrNull()
        val format = string("format") ?: return null
        val id = string("themeId") ?: return null
        val name = string("name") ?: return null
        val version = string("appVersion") ?: return null
        val schema = number("schemaVersion")?.toInt() ?: return null
        val created = number("createdAtEpochMillis") ?: return null
        val count = number("assetCount")?.toInt() ?: return null
        return ThemeManifest(format, schema, id, name, version, created, count)
    }
}
