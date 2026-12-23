package com.stickerlauncher.feature.editor

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ManagedAssetPathPolicyTest {
    @Test fun acceptsPathInsideManagedDirectory() {
        val root = createTempDir(prefix = "sticker-test-")
        try {
            val file = File(root, "sticker-assets/cat.webp")
            file.parentFile?.mkdirs()
            assertEquals(file.canonicalPath, ManagedAssetPathPolicy.resolve(root, "sticker-assets/cat.webp")?.path)
        } finally { root.deleteRecursively() }
    }

    @Test fun rejectsTraversalOutsideManagedDirectory() {
        val root = createTempDir(prefix = "sticker-test-")
        try {
            assertNull(ManagedAssetPathPolicy.resolve(root, "sticker-assets/../../private/secret.webp"))
        } finally { root.deleteRecursively() }
    }

    @Test fun rejectsDirectoryInsteadOfAssetFile() {
        val root = createTempDir(prefix = "sticker-test-")
        try {
            assertEquals(null, ManagedAssetPathPolicy.resolve(root, "sticker-assets"))
        } finally { root.deleteRecursively() }
    }

    @Test fun rejectsAbsolutePathOutsideManagedDirectory() {
        val root = createTempDir(prefix = "sticker-test-")
        try {
            assertNull(ManagedAssetPathPolicy.resolve(root, File(root.parentFile, "other.webp").absolutePath))
        } finally { root.deleteRecursively() }
    }
}
