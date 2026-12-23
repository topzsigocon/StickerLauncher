package com.stickerlauncher.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import com.stickerlauncher.engine.theme.ThemeStyleKeyReader
import com.stickerlauncher.core.designsystem.StickerLauncherTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.stickerlauncher.core.database.StickerLauncherDatabase
import com.stickerlauncher.core.database.ThemeEntity
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

@Composable
fun ThemeLibraryScreen(database: StickerLauncherDatabase, filesDirectory: java.io.File, onBack: () -> Unit) {
    val repository = remember(database, filesDirectory) { ThemeCatalogRepository(database, filesDirectory) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var exportTarget by remember { mutableStateOf<ThemeEntity?>(null) }
    var themes by remember { mutableStateOf<List<ThemeEntity>>(emptyList()) }
    var activeId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<ThemeEntity?>(null) }
    var renameValue by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<ThemeEntity?>(null) }
    var previewTarget by remember { mutableStateOf<ThemeEntity?>(null) }
    var detailsTarget by remember { mutableStateOf<ThemeEntity?>(null) }
    var details by remember { mutableStateOf<ThemeCatalogRepository.ThemeStorageDetails?>(null) }
    var styleKeys by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    suspend fun refresh() {
        themes = repository.listInstalled()
        activeId = repository.getActive()?.id
        styleKeys = withContext(Dispatchers.IO) { themes.associate { theme ->
            val styles = File(theme.installDirectory, "styles.json")
            theme.id to (runCatching { if (styles.isFile) ThemeStyleKeyReader.read(styles.readText()) else null }.getOrNull() ?: "sticker_cards")
        } }
    }
    fun perform(action: suspend () -> Unit) {
        scope.launch {
            runCatching { action(); refresh(); error = null }
                .onFailure { error = it.message ?: "Theme operation failed" }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val stagedFile = File(context.cacheDir, "theme-import-${System.nanoTime()}.sttheme")
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input -> stagedFile.outputStream().use { output -> input.copyTo(output) } }
                        ?: throw IllegalStateException("Unable to open selected theme")
                }
                when (val result = withContext(Dispatchers.IO) { repository.installPackage(stagedFile) }) {
                    is ThemeCatalogRepository.InstallResult.Installed -> { refresh(); error = null }
                    is ThemeCatalogRepository.InstallResult.Rejected -> error = result.reason
                }
            } catch (failure: Exception) {
                error = failure.message ?: "Theme import failed"
            } finally { stagedFile.delete() }
        }
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val target = exportTarget
        exportTarget = null
        if (uri != null && target != null) scope.launch {
            val archive = File(context.cacheDir, "theme-export-${System.nanoTime()}.sttheme")
            try {
                val result = withContext(Dispatchers.IO) { repository.exportPackage(target.id, archive) }
                if (result is com.stickerlauncher.engine.theme.ThemePackageWriter.Result.Rejected) error = result.reason
                else {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri, "w")?.use { output -> archive.inputStream().use { it.copyTo(output) } }
                            ?: throw IllegalStateException("Unable to write selected destination")
                    }
                    error = null
                }
            } catch (failure: Exception) {
                error = failure.message ?: "Theme export failed"
            } finally { archive.delete() }
        }
    }
    LaunchedEffect(repository) { runCatching { refresh() }.onFailure { error = it.message } }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onBack) { Text("‹ Back") }
                Text("THEME LIBRARY", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) { Text("Import") }
            }
            Text("Your visual collections", style = MaterialTheme.typography.headlineMedium)
            Text("Installed themes stay available in your private theme library.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(14.dp))
            if (themes.isEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("No installed themes yet", style = MaterialTheme.typography.titleMedium)
                        Text("Import a .sttheme package to add a self-contained visual collection.", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { importLauncher.launch(arrayOf("*/*")) }) { Text("Import theme package") }
                    }
                }
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(themes, key = { it.id }) { theme ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(theme.name, style = MaterialTheme.typography.titleLarge)
                                    Text(if (theme.id == activeId) "Currently active" else "Installed theme", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(if (theme.isFavorite) "★" else "☆", color = MaterialTheme.colorScheme.primary)
                            }
                            Text("Schema ${theme.schemaVersion}  •  ${theme.appVersion}", style = MaterialTheme.typography.labelSmall)
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${(styleKeys[theme.id] ?: "sticker_cards").replaceFirstChar { it.uppercase() }} style", fontWeight = FontWeight.SemiBold)
                                    Text("Aa  Sticker Studio  ★  ✿", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
                                    Text("A preview of the theme palette", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { previewTarget = theme }) { Text("Preview theme") }
                                TextButton(onClick = { exportTarget = theme; exportLauncher.launch("${theme.name.replace(Regex("[^A-Za-z0-9._-]"), "_")}.sttheme") }) { Text("Export") }
                                TextButton(onClick = {
                                    detailsTarget = theme
                                    details = null
                                    scope.launch {
                                        details = runCatching { repository.getStorageDetails(theme.id) }.getOrNull()
                                    }
                                }) { Text("Details") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { perform { check(repository.activate(theme.id)) { "Unable to activate theme" } } }, enabled = theme.id != activeId) { Text("Activate") }
                                OutlinedButton(onClick = { perform { repository.setFavorite(theme.id, !theme.isFavorite) } }) { Text(if (theme.isFavorite) "Unfavorite" else "Favorite") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { renameTarget = theme; renameValue = theme.name }) { Text("Rename") }
                                TextButton(onClick = { deleteTarget = theme }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
    renameTarget?.let { target ->
        AlertDialog(onDismissRequest = { renameTarget = null }, title = { Text("Rename theme") },
            text = { OutlinedTextField(value = renameValue, onValueChange = { renameValue = it }, label = { Text("Theme name") }) },
            confirmButton = { TextButton(onClick = { perform { check(repository.rename(target.id, renameValue)) { "Enter a valid theme name" } }; renameTarget = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } })
    }
    deleteTarget?.let { target ->
        AlertDialog(onDismissRequest = { deleteTarget = null }, title = { Text("Delete ${target.name}?") },
            text = { Text("This removes the installed theme files. The active theme cannot be deleted.") },
            confirmButton = { TextButton(onClick = { perform { check(repository.deleteInactive(target.id)) { "Theme could not be deleted. It may be active." } }; deleteTarget = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } })
    }

    detailsTarget?.let { target ->
        val inventory = details
        AlertDialog(
            onDismissRequest = { detailsTarget = null; details = null },
            title = { Text("${target.name} details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Theme ID: ${target.id}", style = MaterialTheme.typography.bodySmall)
                    Text("Schema ${target.schemaVersion} · ${target.appVersion}")
                    if (inventory == null) {
                        Text("Reading theme storage…")
                    } else if (!inventory.isDirectoryHealthy) {
                        Text("Theme storage is unavailable or failed validation.", color = MaterialTheme.colorScheme.error)
                    } else {
                        Text("Storage: ${formatThemeBytes(inventory.totalBytes)}")
                        Text("Files: ${inventory.fileCount}")
                        Text("Bundled assets: ${inventory.assetFiles.size}${if (inventory.assetFiles.size == 200) "+ (display capped)" else ""}")
                        inventory.assetFiles.take(8).forEach { asset ->
                            Text(asset, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Text("Duplicate imports are rejected by theme ID. Existing installed themes are never overwritten.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { detailsTarget = null; details = null }) { Text("Close") } }
        )
    }

    previewTarget?.let { target ->
        val styleKey = styleKeys[target.id] ?: "sticker_cards"
        AlertDialog(
            onDismissRequest = { previewTarget = null },
            title = { Text("${target.name} preview") },
            text = {
                StickerLauncherTheme(styleKey = styleKey) {
                    Surface(color = MaterialTheme.colorScheme.background, shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Sticker Studio", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(14.dp)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                    Text("Your creative space", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                    Text("Scrapbook · Mini Worlds · Stickers", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Button(onClick = { previewTarget = null }) { Text("Sample action") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { perform { check(repository.activate(target.id)) { "Unable to activate theme" } }; previewTarget = null }) { Text("Use this theme") } },
            dismissButton = { TextButton(onClick = { previewTarget = null }) { Text("Close") } }
        )
    }
}


private fun formatThemeBytes(bytes: Long): String = when {
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(java.util.Locale.ROOT, "%.1f KB", bytes / 1024.0)
    else -> String.format(java.util.Locale.ROOT, "%.2f MB", bytes / (1024.0 * 1024.0))
}
