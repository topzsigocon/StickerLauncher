package com.stickerlauncher.app

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.stickerlauncher.core.database.StickerLauncherDatabase
import com.stickerlauncher.core.database.WorkspaceEntity
import com.stickerlauncher.core.database.WorkspacePageEntity
import com.stickerlauncher.feature.worlds.MiniWorldRepository
import com.stickerlauncher.feature.worlds.MiniWorldStyle
import kotlinx.coroutines.launch

private data class WorldPalette(
    val card: Color,
    val ink: Color,
    val accent: Color,
    val accentSoft: Color,
    val canvas: Color,
    val secondaryInk: Color
)

private fun paletteFor(style: MiniWorldStyle): WorldPalette = when (style) {
    MiniWorldStyle.SCRAPBOOK -> WorldPalette(
        Color(0xFFFFEAF2), Color(0xFF713B55), Color(0xFFE879A8), Color(0xFFFFD2E3),
        Color(0xFFFFF7FA), Color(0xFF96647A)
    )
    MiniWorldStyle.MINIMAL -> WorldPalette(
        Color(0xFFEAF1F8), Color(0xFF26384B), Color(0xFF647F9B), Color(0xFFD6E2EF),
        Color(0xFFF7FAFD), Color(0xFF637487)
    )
    MiniWorldStyle.ARCADE -> WorldPalette(
        Color(0xFF29234A), Color(0xFFF4EDFF), Color(0xFF38D6C5), Color(0xFF514477),
        Color(0xFF17152B), Color(0xFFC5B9E5)
    )
    MiniWorldStyle.CELEBRATION -> WorldPalette(
        Color(0xFFFFF3CF), Color(0xFF76541B), Color(0xFFE5A928), Color(0xFFFFE3A0),
        Color(0xFFFFFAE9), Color(0xFF987A43)
    )
    MiniWorldStyle.STICKER_CARDS -> WorldPalette(
        Color(0xFFE8F5EE), Color(0xFF285744), Color(0xFF32966A), Color(0xFFCDEBDD),
        Color(0xFFF5FBF7), Color(0xFF648574)
    )
}

@Composable
fun MiniWorldsScreen(database: StickerLauncherDatabase, onBack: () -> Unit) {
    val repository = remember(database) { MiniWorldRepository(database) }
    val dao = remember(database) { database.workspaceDao() }
    val scope = rememberCoroutineScope()
    var worlds by remember { mutableStateOf<List<WorkspaceEntity>>(emptyList()) }
    var pageCounts by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var activeId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newStyle by remember { mutableStateOf(MiniWorldStyle.STICKER_CARDS) }
    var managedWorld by remember { mutableStateOf<WorkspaceEntity?>(null) }
    var showPagesFor by remember { mutableStateOf<WorkspaceEntity?>(null) }

    suspend fun refresh() {
        worlds = dao.getAllWorkspaces()
        pageCounts = worlds.associate { it.id to dao.getPagesForWorkspace(it.id).size }
        activeId = dao.getActiveWorkspace()?.id
        managedWorld = managedWorld?.let { selected -> worlds.firstOrNull { it.id == selected.id } }
        showPagesFor = showPagesFor?.let { selected -> worlds.firstOrNull { it.id == selected.id } }
    }

    fun launchAction(action: suspend () -> Unit) {
        scope.launch {
            runCatching { action(); refresh(); error = null }
                .onFailure { error = it.message ?: "Action failed" }
        }
    }

    LaunchedEffect(database) {
        loading = true
        runCatching { repository.ensureStarterWorlds(); refresh() }
            .onFailure { error = it.message ?: "Unable to load Mini Worlds" }
        loading = false
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onBack, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)) {
                    Text("‹  Back")
                }
                Spacer(Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)) {
                    Text(
                        "YOUR SPACES", modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Mini Worlds", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text(
                "A space for every side of your day.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            val activeWorld = worlds.firstOrNull { it.id == activeId }
            if (activeWorld != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("●", color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(9.dp))
                        Text("Currently in", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(activeWorld.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        Text("${pageCounts[activeWorld.id] ?: 0} pages", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Button(
                onClick = { newName = ""; newStyle = MiniWorldStyle.STICKER_CARDS; showCreate = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("＋  Create a Mini World", fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(14.dp))

            when {
                loading -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                worlds.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("Your spaces will appear here.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 292.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(worlds, key = { it.id }) { world ->
                        MiniWorldCard(
                            world = world,
                            active = world.id == activeId,
                            pageCount = pageCounts[world.id] ?: 0,
                            onSwitch = { launchAction { repository.switchWorld(world.id) } },
                            onFavorite = { launchAction { repository.setFavorite(world.id, !world.isFavorite) } },
                            onManage = { managedWorld = world },
                            onPages = { showPagesFor = world }
                        )
                    }
                }
            }
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 6.dp))
            }
        }
    }

    if (showCreate) AlertDialog(
        onDismissRequest = { showCreate = false },
        title = { Text("Create Mini World") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = newName, onValueChange = { newName = it.take(40) },
                    label = { Text("World name") }, singleLine = true
                )
                Text("Choose a visual style", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniWorldStyle.entries.forEach { style ->
                        FilterChip(
                            selected = newStyle == style,
                            onClick = { newStyle = style },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(style.displayName()) },
                            leadingIcon = { Text(style.defaultCover) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                launchAction { repository.createWorld(newName, newStyle); showCreate = false }
            }, enabled = newName.isNotBlank()) { Text("Create") }
        },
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
                            TextButton(onClick = { launchAction { repository.switchPage(world.id, page.id); showPagesFor = null } }, modifier = Modifier.weight(1f)) {
                                Text(if (world.activePageId == page.id) "✓ ${page.name}" else page.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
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

@Composable
private fun MiniWorldCard(
    world: WorkspaceEntity,
    active: Boolean,
    pageCount: Int,
    onSwitch: () -> Unit,
    onFavorite: () -> Unit,
    onManage: () -> Unit,
    onPages: () -> Unit
) {
    val style = MiniWorldStyle.fromKey(world.visualStyleKey)
    val palette = paletteFor(style)
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = palette.card),
        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) palette.accent else palette.accentSoft),
        elevation = CardDefaults.cardElevation(defaultElevation = if (active) 5.dp else 2.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Box(
                Modifier.fillMaxWidth().height(118.dp)
                    .background(palette.canvas, RoundedCornerShape(19.dp))
                    .padding(12.dp)
            ) {
                Row(Modifier.align(Alignment.TopStart), verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(50), color = palette.accentSoft) {
                        Text(style.displayName().uppercase(), modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            color = palette.ink, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
                Text(world.coverEmoji, modifier = Modifier.align(Alignment.Center).rotate(-7f), style = MaterialTheme.typography.displayMedium)
                Row(Modifier.align(Alignment.BottomEnd), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("✦", "●", "♥").forEachIndexed { index, mark ->
                        Surface(
                            shape = RoundedCornerShape(if (index == 1) 8.dp else 12.dp),
                            color = palette.accentSoft,
                            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f))
                        ) {
                            Text(mark, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), color = palette.ink,
                                style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(world.name, style = MaterialTheme.typography.titleLarge, color = palette.ink,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("$pageCount ${if (pageCount == 1) "page" else "pages"}  ·  ${style.displayName()}",
                        style = MaterialTheme.typography.bodySmall, color = palette.secondaryInk)
                }
                if (world.isFavorite) {
                    Text("★", color = palette.accent, style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { contentDescription = "Favorite world" })
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onSwitch,
                enabled = !active,
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = if (style == MiniWorldStyle.ARCADE) Color(0xFF17152B) else Color.White,
                    disabledContainerColor = palette.accentSoft,
                    disabledContentColor = palette.ink
                )
            ) { Text(if (active) "✓  Current World" else "Switch to this World", fontWeight = FontWeight.SemiBold) }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onFavorite, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text(if (world.isFavorite) "★  Favorited" else "☆  Favorite", color = palette.ink)
                }
                Row {
                    TextButton(onClick = onPages, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Pages", color = palette.ink) }
                    TextButton(onClick = onManage, contentPadding = PaddingValues(horizontal = 8.dp)) { Text("Manage", color = palette.ink) }
                }
            }
        }
    }
}

private fun MiniWorldStyle.displayName(): String = when (this) {
    MiniWorldStyle.SCRAPBOOK -> "Scrapbook"
    MiniWorldStyle.MINIMAL -> "Minimal"
    MiniWorldStyle.ARCADE -> "Arcade"
    MiniWorldStyle.CELEBRATION -> "Celebration"
    MiniWorldStyle.STICKER_CARDS -> "Sticker Cards"
}
