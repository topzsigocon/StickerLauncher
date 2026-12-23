package com.stickerlauncher.engine.theme

import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class ThemeInstallationEngineTest {
    @Test fun installsVerifiedThemeIntoItsOwnDirectory() {
        val root = Files.createTempDirectory("theme-install-test").toFile()
        val staged = java.io.File(root, "staged").apply { mkdirs() }
        java.io.File(staged, "manifest.json").writeText("""{"format":"${ThemeManifestValidator.FORMAT}","schemaVersion":1,"themeId":"pastel-01","name":"Pastel","appVersion":"0.10","createdAtEpochMillis":1,"assetCount":1}""")
        java.io.File(staged, "assets").mkdirs()
        java.io.File(staged, "assets/icon.webp").writeBytes(byteArrayOf(1, 2, 3))
        val result = ThemeInstallationEngine.install(staged, java.io.File(root, "themes"))
        assertTrue(result is ThemeInstallationEngine.Result.Installed)
        assertTrue(java.io.File(root, "themes/pastel-01/assets/icon.webp").isFile)
        root.deleteRecursively()
    }

    @Test fun rejectsDuplicateThemeIdByDefault() {
        val root = Files.createTempDirectory("theme-duplicate-test").toFile()
        val staged = java.io.File(root, "staged").apply { mkdirs() }
        java.io.File(staged, "manifest.json").writeText("""{"format":"${ThemeManifestValidator.FORMAT}","schemaVersion":1,"themeId":"same","name":"Same","appVersion":"0.10","createdAtEpochMillis":1,"assetCount":0}""")
        val themes = java.io.File(root, "themes").apply { mkdirs() }
        java.io.File(themes, "same").mkdirs()
        val result = ThemeInstallationEngine.install(staged, themes)
        assertTrue(result is ThemeInstallationEngine.Result.Rejected)
        root.deleteRecursively()
    }
}
