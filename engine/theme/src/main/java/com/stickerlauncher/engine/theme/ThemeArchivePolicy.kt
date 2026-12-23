package com.stickerlauncher.engine.theme

import java.io.InputStream
import java.util.zip.ZipInputStream

/** Conservative limits and path rules for untrusted .sttheme ZIP archives. */
object ThemeArchivePolicy {
    const val MAX_ENTRIES = 2_000
    const val MAX_ASSET_ENTRIES = 1_900
    const val MAX_TOTAL_UNCOMPRESSED_BYTES = 100L * 1024L * 1024L
    const val MAX_SINGLE_ENTRY_BYTES = 20L * 1024L * 1024L
    const val MAX_PATH_LENGTH = 240

    val requiredFiles = setOf(
        "manifest.json",
        "workspace.json",
        "styles.json",
        "preview.webp",
        "checksums.json"
    )

    fun isSafeEntryPath(rawPath: String): Boolean {
        if (rawPath.isBlank() || rawPath.length > MAX_PATH_LENGTH) return false
        if ('\\' in rawPath || '\u0000' in rawPath || rawPath.startsWith('/') || rawPath.startsWith("~")) return false
        if (Regex("^[A-Za-z]:").containsMatchIn(rawPath)) return false
        val path = rawPath.removeSuffix("/")
        if (path.isBlank()) return false
        val segments = path.split('/')
        if (segments.any { it.isBlank() || it == "." || it == ".." }) return false
        return true
    }

    /** Reads the full stream so CRC/decompression errors are surfaced before import is accepted. */
    fun inspect(input: InputStream): ThemeArchiveInspection {
        val names = linkedSetOf<String>()
        val missing = requiredFiles.toMutableSet()
        var entryCount = 0
        var assetCount = 0
        var totalBytes = 0L
        try {
            ZipInputStream(input).use { zip ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    val entry = zip.nextEntry ?: break
                    entryCount++
                    if (entryCount > MAX_ENTRIES) return ThemeArchiveInspection.Rejected("Archive contains too many entries")
                    val name = entry.name
                    if (!isSafeEntryPath(name)) return ThemeArchiveInspection.Rejected("Archive contains an unsafe path")
                    if (!names.add(name)) return ThemeArchiveInspection.Rejected("Archive contains duplicate paths")
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }
                    missing.remove(name)
                    if (name.startsWith("assets/")) assetCount++
                    var entryBytes = 0L
                    while (true) {
                        val read = zip.read(buffer)
                        if (read < 0) break
                        entryBytes += read
                        totalBytes += read
                        if (entryBytes > MAX_SINGLE_ENTRY_BYTES) return ThemeArchiveInspection.Rejected("An archive entry exceeds the size limit")
                        if (totalBytes > MAX_TOTAL_UNCOMPRESSED_BYTES) return ThemeArchiveInspection.Rejected("Archive exceeds the total uncompressed size limit")
                    }
                    zip.closeEntry()
                }
            }
        } catch (_: Exception) {
            return ThemeArchiveInspection.Rejected("Archive is corrupt or cannot be read")
        }
        if (missing.isNotEmpty()) return ThemeArchiveInspection.Rejected("Archive is missing required files: ${missing.sorted().joinToString()}")
        if (assetCount > MAX_ASSET_ENTRIES) return ThemeArchiveInspection.Rejected("Archive contains too many assets")
        return ThemeArchiveInspection.Accepted(entryCount, assetCount, totalBytes)
    }
}

sealed interface ThemeArchiveInspection {
    data class Accepted(val entryCount: Int, val assetCount: Int, val uncompressedBytes: Long) : ThemeArchiveInspection
    data class Rejected(val reason: String) : ThemeArchiveInspection
}
