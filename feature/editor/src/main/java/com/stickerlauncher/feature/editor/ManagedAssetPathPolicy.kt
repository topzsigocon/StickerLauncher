package com.stickerlauncher.feature.editor

import java.io.File

/** Rejects absolute paths and traversal outside the app-managed asset directory. */
object ManagedAssetPathPolicy {
    fun resolve(filesDir: File, relativePath: String): File? = runCatching {
        val root = File(filesDir, "sticker-assets").canonicalFile
        val candidate = File(filesDir, relativePath).canonicalFile
        candidate.takeIf { it.path.startsWith(root.path + File.separator) }
    }.getOrNull()
}
