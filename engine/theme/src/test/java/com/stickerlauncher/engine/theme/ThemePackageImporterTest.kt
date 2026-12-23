package com.stickerlauncher.engine.theme

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry

class ThemePackageImporterTest {
    @Test fun stagesWriterOutputAndVerifiesChecksums() {
        val root = Files.createTempDirectory("theme-import-test").toFile()
        try {
            val packageFile = File(root, "sample.sttheme")
            val manifest = ThemeManifest(ThemeManifestValidator.FORMAT, 1, "sample", "Sample", "0.10", 1L, 1)
            val written = ThemePackageWriter.write(
                ThemePackageWriter.Payload(manifest, "{}".toByteArray(), "{}".toByteArray(), byteArrayOf(1, 2), mapOf("icons/star.bin" to byteArrayOf(3, 4))),
                packageFile
            )
            assertTrue(written is ThemePackageWriter.Result.Written)
            val staged = ThemePackageImporter.stage(packageFile, File(root, "staged"))
            assertTrue(staged is ThemePackageImporter.Result.Staged)
            assertTrue(File(root, "staged/assets/icons/star.bin").isFile)
        } finally { root.deleteRecursively() }
    }

    @Test fun rejectsTamperedPackage() {
        val root = Files.createTempDirectory("theme-tamper-test").toFile()
        try {
            val original = File(root, "original.sttheme")
            val tampered = File(root, "tampered.sttheme")
            val manifest = ThemeManifest(ThemeManifestValidator.FORMAT, 1, "sample", "Sample", "0.10", 1L, 0)
            ThemePackageWriter.write(ThemePackageWriter.Payload(manifest, "{}".toByteArray(), "{}".toByteArray(), byteArrayOf(1), emptyMap()), original)
            ZipFile(original).use { zip ->
                ZipOutputStream(tampered.outputStream()).use { out ->
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val entry = entries.nextElement()
                        out.putNextEntry(ZipEntry(entry.name))
                        val bytes = zip.getInputStream(entry).use { it.readBytes() }
                        out.write(if (entry.name == "workspace.json") "{\"tampered\":true}".toByteArray() else bytes)
                        out.closeEntry()
                    }
                }
            }
            val staged = ThemePackageImporter.stage(tampered, File(root, "staged"))
            assertTrue(staged is ThemePackageImporter.Result.Rejected)
        } finally { root.deleteRecursively() }
    }
}
