package com.stickerlauncher.engine.theme

import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Creates a self-contained .sttheme archive without depending on Android or UI classes. */
object ThemePackageWriter {
    data class Payload(
        val manifest: ThemeManifest,
        val workspaceJson: ByteArray,
        val stylesJson: ByteArray,
        val previewWebp: ByteArray,
        val assets: Map<String, ByteArray>
    )

    sealed interface Result {
        data class Written(val file: File, val entryCount: Int, val bytes: Long, val sha256: String) : Result
        data class Rejected(val reason: String) : Result
    }

    fun write(payload: Payload, destination: File): Result {
        val validation = ThemeManifestValidator.validate(payload.manifest)
        if (validation is ThemeManifestValidation.Invalid) return Result.Rejected(validation.reason)
        if (payload.workspaceJson.isEmpty() || payload.stylesJson.isEmpty() || payload.previewWebp.isEmpty()) {
            return Result.Rejected("Required theme content is empty")
        }
        if (payload.assets.size != payload.manifest.assetCount) return Result.Rejected("Manifest asset count does not match payload")

        val entries = linkedMapOf<String, ByteArray>()
        entries["workspace.json"] = payload.workspaceJson
        entries["styles.json"] = payload.stylesJson
        entries["preview.webp"] = payload.previewWebp
        for ((rawPath, bytes) in payload.assets.toSortedMap()) {
            val path = if (rawPath.startsWith("assets/")) rawPath else "assets/$rawPath"
            if (!ThemeArchivePolicy.isSafeEntryPath(path) || !path.startsWith("assets/")) {
                return Result.Rejected("Asset contains an unsafe path")
            }
            if (path in entries || bytes.isEmpty()) return Result.Rejected("Asset path is duplicated or content is empty")
            entries[path] = bytes
        }
        if (entries.size + 2 > ThemeArchivePolicy.MAX_ENTRIES) return Result.Rejected("Package contains too many entries")
        var total = 0L
        for ((path, bytes) in entries) {
            if (bytes.size.toLong() > ThemeArchivePolicy.MAX_SINGLE_ENTRY_BYTES) return Result.Rejected("Entry exceeds size limit: $path")
            total += bytes.size
            if (total > ThemeArchivePolicy.MAX_TOTAL_UNCOMPRESSED_BYTES) return Result.Rejected("Package exceeds total size limit")
        }

        val manifestBytes = manifestJson(payload.manifest).toByteArray(Charsets.UTF_8)
        entries["manifest.json"] = manifestBytes
        val checksumJson = checksumJson(entries)
        val finalEntries = entries + ("checksums.json" to checksumJson.toByteArray(Charsets.UTF_8))
        val parent = destination.absoluteFile.parentFile ?: return Result.Rejected("Destination has no parent directory")
        if (!parent.exists() && !parent.mkdirs()) return Result.Rejected("Cannot create destination directory")
        val temp = File(parent, ".${destination.name}.${System.nanoTime()}.tmp")
        try {
            ZipOutputStream(FileOutputStream(temp)).use { zip ->
                for ((name, bytes) in finalEntries.toSortedMap()) {
                    zip.putNextEntry(ZipEntry(name))
                    zip.write(bytes)
                    zip.closeEntry()
                }
            }
            val inspection = temp.inputStream().use(ThemeArchivePolicy::inspect)
            if (inspection !is ThemeArchiveInspection.Accepted) return Result.Rejected("Generated package failed archive validation")
            try {
                java.nio.file.Files.move(temp.toPath(), destination.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE, java.nio.file.StandardCopyOption.REPLACE_EXISTING)
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                java.nio.file.Files.move(temp.toPath(), destination.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING)
            }
            val digest = sha256(destination.readBytes())
            return Result.Written(destination, finalEntries.size, destination.length(), digest)
        } catch (_: Exception) {
            return Result.Rejected("Theme package could not be written")
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    private fun manifestJson(m: ThemeManifest) = """{"format":"${escape(m.format)}","schemaVersion":${m.schemaVersion},"themeId":"${escape(m.themeId)}","name":"${escape(m.name)}","appVersion":"${escape(m.appVersion)}","createdAtEpochMillis":${m.createdAtEpochMillis},"assetCount":${m.assetCount}}"""

    private fun checksumJson(entries: Map<String, ByteArray>): String = entries.toSortedMap().entries.joinToString(prefix = "{\"algorithm\":\"SHA-256\",\"files\":{", postfix = "}}", separator = ",") {
        "\"${escape(it.key)}\":\"${sha256(it.value)}\""
    }

    private fun escape(value: String): String = buildString {
        value.forEach { c -> when (c) {
            '\\' -> append("\\\\")
            '"' -> append("\\\"")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            '\t' -> append("\\t")
            else -> if (c.code < 0x20) append("\\u%04x".format(c.code)) else append(c)
        } }
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
