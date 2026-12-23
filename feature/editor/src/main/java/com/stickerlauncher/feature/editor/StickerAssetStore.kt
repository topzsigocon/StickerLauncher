package com.stickerlauncher.feature.editor

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/** Copies user-selected content into app-private storage; original Gallery files are not referenced. */
class StickerAssetStore(context: Context) {
    private val resolver = context.applicationContext.contentResolver
    private val filesDir = context.applicationContext.filesDir
    private val assetDirectory = File(filesDir, "sticker-assets").apply { mkdirs() }

    fun import(uri: Uri): ImportedStickerAsset {
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        require(mime.startsWith("image/")) { "Please select an image file." }
        val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "img"
        val id = UUID.randomUUID().toString()
        val destination = File(assetDirectory, "$id.$extension")
        val digest = MessageDigest.getInstance("SHA-256")
        var bytesCopied = 0L
        try {
            resolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Unable to open selected image." }
                destination.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        bytesCopied += count
                        require(bytesCopied <= MAX_IMPORT_BYTES) {
                            "Image is too large. Maximum import size is 25 MB."
                        }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                }
            }
            require(destination.length() > 0L) { "Selected image is empty." }
            return ImportedStickerAsset(
                id = id,
                internalPath = destination.absolutePath,
                relativePath = "sticker-assets/${destination.name}",
                mimeType = mime,
                sizeBytes = destination.length(),
                sha256 = digest.digest().joinToString("") { "%02x".format(it) }
            )
        } catch (error: Throwable) {
            destination.delete()
            throw error
        }
    }

    /** Removes a newly imported file if its database registration fails. */
    fun discard(asset: ImportedStickerAsset): Boolean {
        val managed = ManagedAssetPathPolicy.resolve(filesDir, asset.relativePath) ?: return false
        return !managed.exists() || (managed.isFile && managed.delete())
    }

    private companion object {
        const val MAX_IMPORT_BYTES = 25L * 1024L * 1024L
    }
}

data class ImportedStickerAsset(
    val id: String,
    val internalPath: String,
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val sha256: String
)

