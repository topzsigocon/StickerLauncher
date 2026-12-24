package com.stickerlauncher.engine.theme

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ThemeArchivePolicyTest {
    @Test fun acceptsSafeNestedAssetPaths() {
        assertTrue(ThemeArchivePolicy.isSafeEntryPath("assets/stickers/flower.webp"))
        assertTrue(ThemeArchivePolicy.isSafeEntryPath("preview.webp"))
    }

    @Test fun rejectsTraversalAndPlatformSpecificPaths() {
        listOf("../escape", "assets/../../escape", "/absolute", "C:/drive/file", "assets\\icon.webp", "assets/./icon.webp", "assets//icon.webp", "~/.hidden").forEach {
            assertFalse("Expected unsafe path: $it", ThemeArchivePolicy.isSafeEntryPath(it))
        }
    }

    @Test fun rejectsBlankAndOverlongPaths() {
        assertFalse(ThemeArchivePolicy.isSafeEntryPath(""))
        assertFalse(ThemeArchivePolicy.isSafeEntryPath("   "))
        assertFalse(ThemeArchivePolicy.isSafeEntryPath("a".repeat(ThemeArchivePolicy.MAX_PATH_LENGTH + 1)))
    }

    @Test fun rejectsArchiveWithMissingRequiredFiles() {
        val result = inspectArchive("notes.txt" to "hello".toByteArray())
        assertTrue(result is ThemeArchiveInspection.Rejected)
    }

    @Test fun rejectsDuplicateArchiveEntryNames() {
        // ZipOutputStream refuses duplicate names, so write two names and patch the second one.
        val bytes = archiveBytes("dup-a.txt" to byteArrayOf(1), "dup-b.txt" to byteArrayOf(2))
        val patched = String(bytes, Charsets.ISO_8859_1).replace("dup-b.txt", "dup-a.txt")
            .toByteArray(Charsets.ISO_8859_1)
        val result = ThemeArchivePolicy.inspect(ByteArrayInputStream(patched))
        assertTrue(result is ThemeArchiveInspection.Rejected)
    }

    @Test fun rejectsUnsafeArchiveEntryBeforeExtraction() {
        val result = inspectArchive("../outside.txt" to byteArrayOf(1))
        assertTrue(result is ThemeArchiveInspection.Rejected)
    }

    private fun inspectArchive(vararg entries: Pair<String, ByteArray>): ThemeArchiveInspection =
        ThemeArchivePolicy.inspect(ByteArrayInputStream(archiveBytes(*entries)))

    private fun archiveBytes(vararg entries: Pair<String, ByteArray>): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            entries.forEach { (name, content) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(content)
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }
}
