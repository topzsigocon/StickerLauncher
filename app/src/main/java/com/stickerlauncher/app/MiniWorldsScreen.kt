package com.stickerlauncher.app

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.stickerlauncher.core.database.StickerLauncherDatabase
import com.stickerlauncher.core.database.WorkspaceEntity
import com.stickerlauncher.core.database.WorkspacePageEntity
import com.stickerlauncher.feature.worlds.MiniWorldRepository
import com.stickerlauncher.feature.worlds.MiniWorldStyle
import kotlinx.coroutines.launch

@Composable
fun MiniWorldsScreen(database: StickerLauncherDatabase, onBack: () -> Unit) {
    val repository = remember(database) { MiniWorldRepository(database) }
    val dao = remember(database) { database.workspaceDao() }
    val scope = rememberCoroutineScope()
    var worlds by remember { mutableStateOf<List<WorkspaceEntity>>(emptyList()) }
    var activeId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var managedWorld by remember { mutableStateOf<WorkspaceEntity?>(null) }
    var showPagesFor by remember { mutableStateOf<WorkspaceEntity?>(null) }

    suspend fun refresh() {
        worlds = dao.getAllWorkspaces()
        activeId = dao.getActiveWorkspace()?.id
        managedWorld = managedWorld?.let { selected -> worlds.firstOrNull { it.id == selected.id } }
        showPagesFor = showPagesFor?.let { selected -> worlds.firstOrNull { it.id == selected.id } }
    }
    fun launchAction(action: suspend () -> Unit) {
        scope.launch { runCatching { action(); refresh(); error = null }.onFailure { error = it.message ?: "Action failed" } }
    }
    LaunchedEffect(database) {
        runCatching { repository.ensureStarterWorlds(); refresh() }
            .onFailure { error = it.message ?: "Unable to load Mini Worlds" }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onBack) { Text("‹ Back") }
                Spacer(Modifier.weight(1f))
                Text("MINI WORLDS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            Text("Your spaces, your style", style = MaterialTheme.typography.headlineMedium)
            Text("Keep every part of your life in its own creative space.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(18.dp))
            Button(onClick = { newName = ""; showCreate = true }, modifier = Modifier.fillMaxWidth()) {
                Text("＋  Create a Mini World")
            }
            Spacer(Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(worlds, key = { it.id }) { world ->
                    val style = MiniWorldStyle.fromKey(world.visualStyleKey)
                    val tint = when (style) {
                        MiniWorldStyle.SCRAPBOOK -> Color(0xFFFFE5F1)
                        MiniWorldStyle.MINIMAL -> Color(0xFFE3F0FF)
                        MiniWorldStyle.ARCADE -> Color(0xFFE8E2FF)
                        MiniWorldStyle.CELEBRATION -> Color(0xFFFFF1C9)
                        MiniWorldStyle.STICKER_CARDS -> Color(0xFFE5F5EC)
                    }
                    Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = tint)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(world.coverEmoji, style = MaterialTheme.typography.headlineLarge)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(world.name, style = MaterialTheme.typography.titleLarge)
                                    Text(if (world.id == activeId) "Currently active" else style.name.lowercase().replace('_', ' '), style = MaterialTheme.typography.bodySmall)
                                }
                                if (world.isFavorite) Text("★", color = Color(0xFFB77900))
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { launchAction { repository.switchWorld(world.id) } }, enabled = world.id != activeId, modifier = Modifier.weight(1f)) {
                                    Text(if (world.id == activeId) "Active" else "Switch")
                                }
                                OutlinedButton(onClick = { launchAction { repository.setFavorite(world.id, !world.isFavorite) } }) {
                                    Text(if (world.isFavorite) "★" else "☆")
                                }
                                OutlinedButton(onClick = { managedWorld = world }) { Text("Manage") }
                                OutlinedButton(onClick = { showPagesFor = world }) { Text("Pages") }
                            }
                        }
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp)) }
        }
    }

    if (showCreate) AlertDialog(
        onDismissRequest = { showCreate = false }, title = { Text("Create Mini World") },
        text = { OutlinedTextField(value = newName, onValueChange = { newName = it.take(40) }, label = { Text("World name") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { launchAction { repository.createWorld(newName); showCreate = false } }, enabled = newName.isNotBlank()) { Text("Create") } },
        dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
    )

    managedWorld?.let { world ->
        var rename by remember(world.id) { mutableStateOf(world.name) }
        AlertDialog(
            onDismissRequest = { managedWorld = null },
            title = { Text("Manage ${world.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rename, onValueChange = { rename = it.take(40) }, label = { Text("World name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { launchAction { repository.moveWorld(world.id, -1) } }) { Text("Move up") }
                        OutlinedButton(onClick = { launchAction { repository.moveWorld(world.id, 1) } }) { Text("Move down") }
                    }
                    OutlinedButton(onClick = { launchAction { repository.duplicateWorld(world.id, "${world.name} Copy"); managedWorld = null } }, modifier = Modifier.fillMaxWidth()) { Text("Duplicate world") }
                    OutlinedButton(onClick = { launchAction { repository.deleteWorld(world.id); managedWorld = null } }, modifier = Modifier.fillMaxWidth(), enabled = worlds.size > 1) { Text("Delete world") }
                }
            },
            confirmButton = { TextButton(onClick = { launchAction { repository.renameWorld(world.id, rename); managedWorld = null } }, enabled = rename.isNotBlank()) { Text("Save name") } },
            dismissButton = { TextButton(onClick = { managedWorld = null }) { Text("Close") } }
        )
    }

    showPagesFor?.let { world ->
        var pages by remember(world.id) { mutableStateOf<List<WorkspacePageEntity>>(emptyList()) }
        var pageName by remember(world.id) { mutableStateOf("") }
        var editingPageId by remember(world.id) { mutableStateOf<String?>(null) }
        LaunchedEffect(world.id) { pages = dao.getPagesForWorkspace(world.id) }
        AlertDialog(
            onDismissRequest = { showPagesFor = null },
            title = { Text("${world.name} pages") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pageName, onValueChange = { pageName = it.take(40) }, label = { Text(if (editingPageId == null) "New page name" else "Rename page") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            launchAction {
                                if (editingPageId == null) repository.createPage(world.id, pageName)
                                else repository.renamePage(editingPageId!!, pageName)
                                pageName = ""; editingPageId = null; pages = dao.getPagesForWorkspace(world.id)
                            }
                        }, enabled = pageName.isNotBlank()) { Text(if (editingPageId == null) "Add page" else "Save") }
                        if (editingPageId != null) TextButton(onClick = { editingPageId = null; pageName = "" }) { Text("Cancel") }
                    }
                    pages.forEach { page ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { launchAction { repository.switchPage(world.id, page.id); showPagesFor = null } }, modifier = Modifier.weight(1f)) { Text(if (world.activePageId == page.id) "✓ ${page.name}" else page.name) }
                            TextButton(onClick = { editingPageId = page.id; pageName = page.name }) { Text("Rename") }
                            TextButton(onClick = { launchAction { repository.movePage(world.id, page.id, -1); pages = dao.getPagesForWorkspace(world.id) } }) { Text("↑") }
                            TextButton(onClick = { launchAction { repository.movePage(world.id, page.id, 1); pages = dao.getPagesForWorkspace(world.id) } }) { Text("↓") }
                            TextButton(onClick = { launchAction { repository.deletePage(world.id, page.id); pages = dao.getPagesForWorkspace(world.id) } }, enabled = pages.size > 1) { Text("×") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showPagesFor = null }) { Text("Done") } }
        )
    }
}
