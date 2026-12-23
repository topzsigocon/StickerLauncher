package com.stickerlauncher.engine.theme

/** Stable contract for portable Sticker Launcher themes. */
data class ThemeManifest(
    val format: String,
    val schemaVersion: Int,
    val themeId: String,
    val name: String,
    val appVersion: String,
    val createdAtEpochMillis: Long,
    val assetCount: Int
)

sealed interface ThemeManifestValidation {
    data object Valid : ThemeManifestValidation
    data class Invalid(val reason: String) : ThemeManifestValidation
}

object ThemeManifestValidator {
    const val FORMAT = "sticker-launcher-theme"
    const val CURRENT_SCHEMA_VERSION = 1
    private val safeId = Regex("^[a-zA-Z0-9][a-zA-Z0-9._-]{0,79}$")

    fun validate(manifest: ThemeManifest): ThemeManifestValidation {
        if (manifest.format != FORMAT) return ThemeManifestValidation.Invalid("Unsupported theme format")
        if (manifest.schemaVersion != CURRENT_SCHEMA_VERSION) return ThemeManifestValidation.Invalid("Unsupported theme schema version")
        if (!safeId.matches(manifest.themeId)) return ThemeManifestValidation.Invalid("Invalid theme ID")
        if (manifest.name.isBlank() || manifest.name.length > 80) return ThemeManifestValidation.Invalid("Theme name must contain 1–80 characters")
        if (manifest.appVersion.isBlank() || manifest.appVersion.length > 40) return ThemeManifestValidation.Invalid("Invalid app version")
        if (manifest.createdAtEpochMillis < 0L) return ThemeManifestValidation.Invalid("Invalid creation timestamp")
        if (manifest.assetCount < 0 || manifest.assetCount > ThemeArchivePolicy.MAX_ASSET_ENTRIES) return ThemeManifestValidation.Invalid("Invalid asset count")
        return ThemeManifestValidation.Valid
    }
}
