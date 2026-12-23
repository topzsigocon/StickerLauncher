package com.stickerlauncher.engine.theme

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/** Validates and stages an untrusted .sttheme archive without installing it into app state. */
object ThemePackageImporter {
    sealed interface Result {
        data class Staged(val directory: File, val files: Set<String>, val manifestBytes: ByteArray) : Result
        data class Rejected(val reason: String) : Result
    }

    /** Extracts only after archive inspection, verifies every listed digest, then atomically publishes staging. */
    fun stage(source: File, stagingDirectory: File): Result {
        if (!source.isFile) return Result.Rejected("Theme package does not exist")
        val inspection = FileInputStream(source).use(ThemeArchivePolicy::inspect)
        if (inspection !is ThemeArchiveInspection.Accepted) {
            return Result.Rejected((inspection as ThemeArchiveInspection.Rejected).reason)
        }
        val parent = stagingDirectory.absoluteFile.parentFile ?: return Result.Rejected("Staging directory has no parent")
        if (!parent.exists() && !parent.mkdirs()) return Result.Rejected("Cannot create staging parent")
        val temp = File(parent, ".${stagingDirectory.name}.${System.nanoTime()}.tmp")
        try {
            if (!temp.mkdirs()) return Result.Rejected("Cannot create temporary staging directory")
            val extracted = linkedMapOf<String, ByteArray>()
            ZipInputStream(FileInputStream(source)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (!entry.isDirectory) {
                        if (!ThemeArchivePolicy.isSafeEntryPath(entry.name)) return Result.Rejected("Unsafe archive path")
                        val bytes = zip.readBytes()
                        extracted[entry.name] = bytes
                    }
                    zip.closeEntry()
                }
            }
            val checksumBytes = extracted["checksums.json"] ?: return Result.Rejected("Missing checksum document")
            val checksums = parseChecksums(checksumBytes.toString(Charsets.UTF_8))
                ?: return Result.Rejected("Invalid checksum document")
            val actualFiles = extracted.keys - "checksums.json"
            if (checksums.keys != actualFiles) return Result.Rejected("Checksum file list does not match package contents")
            for ((path, expected) in checksums) {
                val actual = sha256(extracted[path] ?: return Result.Rejected("Missing package file"))
                if (!actual.equals(expected, ignoreCase = true)) return Result.Rejected("Checksum mismatch: $path")
            }
            for ((path, bytes) in extracted) {
                val output = File(temp, path)
                val canonicalRoot = temp.canonicalFile.toPath()
                val canonicalOutput = output.canonicalFile.toPath()
                if (!canonicalOutput.startsWith(canonicalRoot)) return Result.Rejected("Unsafe extraction destination")
                output.parentFile?.mkdirs()
                FileOutputStream(output).use { it.write(bytes) }
            }
            val manifest = extracted["manifest.json"] ?: return Result.Rejected("Missing manifest")
            val manifestText = manifest.toString(Charsets.UTF_8)
            if (!manifestText.contains("\"format\":\"${ThemeManifestValidator.FORMAT}\"")) {
                return Result.Rejected("Unsupported theme manifest")
            }
            if (stagingDirectory.exists()) return Result.Rejected("Staging destination already exists")
            try {
                java.nio.file.Files.move(temp.toPath(), stagingDirectory.toPath(), java.nio.file.StandardCopyOption.ATOMIC_MOVE)
            } catch (_: java.nio.file.AtomicMoveNotSupportedException) {
                java.nio.file.Files.move(temp.toPath(), stagingDirectory.toPath())
            }
            return Result.Staged(stagingDirectory, extracted.keys, manifest)
        } catch (_: Exception) {
            return Result.Rejected("Theme package could not be staged")
        } finally {
            if (temp.exists()) temp.deleteRecursively()
        }
    }

    /** Parses the deterministic JSON emitted by ThemePackageWriter; rejects unknown or malformed syntax. */
    private fun parseChecksums(json: String): Map<String, String>? {
        val prefix = "{\"algorithm\":\"SHA-256\",\"files\":{"
        if (!json.startsWith(prefix) || !json.endsWith("}}")) return null
        val body = json.substring(prefix.length, json.length - 2)
        if (body.isEmpty()) return emptyMap()
        val result = linkedMapOf<String, String>()
        val pair = Regex("\"((?:\\\\.|[^\"\\\\])*)\":\"([a-fA-F0-9]{64})\"")
        var consumed = 0
        for (match in pair.findAll(body)) {
            if (match.range.first != consumed && !(consumed == 0 && match.range.first == 0)) {
                if (body.substring(consumed, match.range.first) != ",") return null
            }
            val key = unescape(match.groupValues[1]) ?: return null
            if (!ThemeArchivePolicy.isSafeEntryPath(key) || key == "checksums.json" || result.put(key, match.groupValues[2]) != null) return null
            consumed = match.range.last + 1
        }
        if (consumed != body.length) return null
        return result
    }

    private fun unescape(value: String): String? {
        if (Regex("\\\\(?![\\\\\"nrt])").containsMatchIn(value)) return null
        return value.replace("\\\\", "\\").replace("\\\"", "\"").replace("\\n", "\n").replace("\\r", "\r").replace("\\t", "\t")
    }

    private fun sha256(bytes: ByteArray): String = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
