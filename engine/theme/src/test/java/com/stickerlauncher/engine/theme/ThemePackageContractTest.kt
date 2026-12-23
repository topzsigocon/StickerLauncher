package com.stickerlauncher.engine.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ThemePackageContractTest {
    @Test fun acceptsCurrentManifest() {
        val manifest = ThemeManifest(ThemeManifestValidator.FORMAT, 1, "my-theme", "My Theme", "0.10", 1L, 2)
        assertEquals(ThemeManifestValidation.Valid, ThemeManifestValidator.validate(manifest))
    }

    @Test fun rejectsUnsupportedSchemaAndUnsafeIds() {
        val base = ThemeManifest(ThemeManifestValidator.FORMAT, 1, "../escape", "Theme", "0.10", 1L, 0)
        assertTrue(ThemeManifestValidator.validate(base) is ThemeManifestValidation.Invalid)
        assertTrue(ThemeManifestValidator.validate(base.copy(themeId = "valid", schemaVersion = 99)) is ThemeManifestValidation.Invalid)
    }

    @Test fun rejectsTraversalAndAbsoluteArchivePaths() {
        assertFalse(ThemeArchivePolicy.isSafeEntryPath("../outside.txt"))
        assertFalse(ThemeArchivePolicy.isSafeEntryPath("assets/../../outside.png"))
        assertFalse(ThemeArchivePolicy.isSafeEntryPath("/manifest.json"))
        assertFalse(ThemeArchivePolicy.isSafeEntryPath("C:/temp/file"))
        assertTrue(ThemeArchivePolicy.isSafeEntryPath("assets/stickers/image.webp"))
    }
    @Test fun writerCreatesValidatedSelfContainedPackage() {
        val directory = Files.createTempDirectory("sttheme-test").toFile()
        val output = File(directory, "sample.sttheme")
        try {
            val manifest = ThemeManifest(ThemeManifestValidator.FORMAT, 1, "sample", "Sample Theme", "0.10", 1L, 1)
            val result = ThemePackageWriter.write(
                ThemePackageWriter.Payload(manifest, "{}".toByteArray(), "{}".toByteArray(), byteArrayOf(1, 2, 3), mapOf("stickers/star.webp" to byteArrayOf(4, 5))),
                output
            )
            assertTrue(result is ThemePackageWriter.Result.Written)
            val inspection = output.inputStream().use(ThemeArchivePolicy::inspect)
            assertTrue(inspection is ThemeArchiveInspection.Accepted)
        } finally { directory.deleteRecursively() }
    }

    @Test fun writerRejectsManifestAssetCountMismatch() {
        val directory = Files.createTempDirectory("sttheme-test").toFile()
        try {
            val manifest = ThemeManifest(ThemeManifestValidator.FORMAT, 1, "sample", "Sample Theme", "0.10", 1L, 2)
            val result = ThemePackageWriter.write(
                ThemePackageWriter.Payload(manifest, "{}".toByteArray(), "{}".toByteArray(), byteArrayOf(1), emptyMap()),
                File(directory, "bad.sttheme")
            )
            assertTrue(result is ThemePackageWriter.Result.Rejected)
        } finally { directory.deleteRecursively() }
    }

}
