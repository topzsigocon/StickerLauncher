package com.stickerlauncher.feature.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import android.graphics.BitmapFactory
import kotlin.math.hypot
import androidx.compose.ui.unit.dp
import com.stickerlauncher.engine.sticker.*
import com.stickerlauncher.core.database.WorkspacePageEntity
import com.stickerlauncher.feature.worlds.WorldThemeIntegrationPolicy
import com.stickerlauncher.core.designsystem.StickerUiTokens

@Composable
fun StickerEditorRoute(
    onBack: () -> Unit = {},
    openImagePicker: Boolean = false,
    onImagePickerOpened: () -> Unit = {}
) {
    val context = LocalContext.current
    val assetStore = remember { StickerAssetStore(context) }
    val workspaceRepository = remember { StickerWorkspaceRepository(context) }
    val bitmapCache = remember { StickerBitmapCache() }
    val scope = rememberCoroutineScope()
    var workspaceLoaded by remember { mutableStateOf(false) }
    var workspaceName by remember { mutableStateOf("Personal") }
    var pageName by remember { mutableStateOf("Page 1") }
    var canvasStyleKey by remember { mutableStateOf("scrapbook") }
    var activeWorkspaceId by remember { mutableStateOf("") }
    var activePageId by remember { mutableStateOf("") }
    var pages by remember { mutableStateOf<List<WorkspacePageEntity>>(emptyList()) }
    var pageMenuExpanded by remember { mutableStateOf(false) }
    var managePagesExpanded by remember { mutableStateOf(false) }
    var renamePageId by remember { mutableStateOf<String?>(null) }
    var renamePageText by remember { mutableStateOf("") }
    var pendingDeletePage by remember { mutableStateOf<WorkspacePageEntity?>(null) }
    var stickers by remember { mutableStateOf<List<StickerDocument>>(emptyList()) }
    var selectedId by remember { mutableStateOf("") }
    var zoom by remember { mutableFloatStateOf(1f) }
    var status by remember { mutableStateOf("Select and drag a sticker to arrange your canvas.") }

    var historyRevision by remember { mutableIntStateOf(0) }
    val selected = stickers.firstOrNull { it.id == selectedId }
    var history by remember { mutableStateOf(StickerHistory<List<StickerDocument>>(emptyList())) }
    val pageHistories = remember { mutableMapOf<String, StickerHistory<List<StickerDocument>>>() }

    fun commitHistory(value: List<StickerDocument>) {
        history.commit(value)
        historyRevision++
    }

    suspend fun applySnapshot(snapshot: WorkspaceSnapshot) {
        workspaceName = snapshot.workspaceName
        pageName = snapshot.pageName
        canvasStyleKey = WorldThemeIntegrationPolicy.worldCanvasStyle(snapshot.visualStyleKey)
        activeWorkspaceId = snapshot.workspaceId
        activePageId = snapshot.pageId
        stickers = snapshot.stickers
        selectedId = snapshot.stickers.lastOrNull()?.id.orEmpty()
        snapshot.assetRelativePaths.forEach { (assetId, relativePath) ->
            val file = ManagedAssetPathPolicy.resolve(context.filesDir, relativePath)
            if (file?.isFile == true) {
                val bitmap = withContext(Dispatchers.IO) { decodeStickerBitmap(file.absolutePath) }
                if (bitmap != null) bitmapCache.put(assetId, bitmap)
            }
        }
        history = pageHistories[snapshot.pageId] ?: StickerHistory(snapshot.stickers).also {
            pageHistories[snapshot.pageId] = it
        }
    }

    LaunchedEffect(Unit) {
        runCatching {
            val snapshot = workspaceRepository.loadOrCreateDefault()
            applySnapshot(snapshot)
            pages = workspaceRepository.listPages(snapshot.workspaceId)
        }.onSuccess {
            status = "Workspace restored."
            workspaceLoaded = true
        }.onFailure { status = it.message ?: "Workspace could not be restored." }
    }

    LaunchedEffect(stickers, workspaceLoaded, activeWorkspaceId, activePageId) {
        if (workspaceLoaded && activeWorkspaceId.isNotBlank() && activePageId.isNotBlank()) {
            val capturedWorldId = activeWorkspaceId
            val capturedPageId = activePageId
            val capturedStickers = stickers
            delay(400)
            runCatching { workspaceRepository.savePage(capturedWorldId, capturedPageId, capturedStickers) }
                .onSuccess { status = "All changes saved." }
                .onFailure { status = it.message ?: "Save failed. Your last saved version is preserved." }
        }
    }

    suspend fun switchToPage(targetPage: WorkspacePageEntity) {
        if (targetPage.id == activePageId) return
        val oldWorldId = activeWorkspaceId
        val oldPageId = activePageId
        workspaceRepository.savePage(oldWorldId, oldPageId, stickers)
        pageHistories[oldPageId] = history
        workspaceRepository.setActivePage(oldWorldId, targetPage.id)
        val snapshot = workspaceRepository.loadPage(oldWorldId, targetPage.id)
        applySnapshot(snapshot)
        status = "Switched to ${targetPage.name}."
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val asset = withContext(Dispatchers.IO) { assetStore.import(uri) }
                try {
                    workspaceRepository.registerAsset(asset)
                } catch (registrationError: Throwable) {
                    withContext(Dispatchers.IO) { assetStore.discard(asset) }
                    throw registrationError
                }
                val bitmap = withContext(Dispatchers.IO) { decodeStickerBitmap(asset.internalPath) }
                if (bitmap != null) {
                    bitmapCache.put(asset.id, bitmap)
                }
                val next = stickers + StickerDocument(
                    id = asset.id, assetId = asset.id, title = "Imported Sticker",
                    transform = Transform2D(90f, 130f, 120f, 120f),
                    layer = LayerProperties((stickers.maxOfOrNull { it.layer.zIndex } ?: 0L) + 1L)
                )
                stickers = next
                selectedId = asset.id
                commitHistory(next)
                status = "Image imported. Saving workspace…"
            }.onFailure { status = it.message ?: "Image import failed." }
        }
    }

    // Home's "Add Sticker": wait for the page to load so the image lands on it.
    LaunchedEffect(openImagePicker, workspaceLoaded) {
        if (openImagePicker && workspaceLoaded) {
            onImagePickerOpened()
            imagePicker.launch("image/*")
        }
    }

    val palette = remember(canvasStyleKey) { CanvasPalette.fromStyleKey(canvasStyleKey) }
    Column(Modifier.fillMaxSize().background(palette.page).padding(StickerUiTokens.PagePadding), verticalArrangement = Arrangement.spacedBy(StickerUiTokens.CardSpacing)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onBack) { Text("Back") }
            Column(Modifier.weight(1f)) {
                Text("Sticker Studio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("$workspaceName · $pageName", style = MaterialTheme.typography.labelMedium, color = palette.label)
            }
            TextButton(onClick = { stickers = history.undo(); historyRevision++; selectedId = stickers.lastOrNull()?.id ?: "" }, enabled = remember(history, historyRevision) { history.canUndo }) { Text("Undo") }
            TextButton(onClick = { stickers = history.redo(); historyRevision++; selectedId = stickers.lastOrNull()?.id ?: "" }, enabled = remember(history, historyRevision) { history.canRedo }) { Text("Redo") }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(onClick = { scope.launch { pages.getOrNull((pages.indexOfFirst { it.id == activePageId } - 1).coerceAtLeast(0))?.let { runCatching { switchToPage(it) }.onFailure { error -> status = error.message ?: "Page switch failed." } } } }, enabled = pages.indexOfFirst { it.id == activePageId } > 0) { Text("‹ Previous") }
            Box {
                OutlinedButton(onClick = { pageMenuExpanded = true }, enabled = pages.isNotEmpty()) { Text("${pageName}  ▾") }
                DropdownMenu(expanded = pageMenuExpanded, onDismissRequest = { pageMenuExpanded = false }) {
                    pages.forEach { page ->
                        DropdownMenuItem(text = { Text(page.name) }, onClick = {
                            pageMenuExpanded = false
                            scope.launch { runCatching { switchToPage(page) }.onFailure { error -> status = error.message ?: "Page switch failed." } }
                        }, leadingIcon = { if (page.id == activePageId) Text("✓") })
                    }
                }
            }
            TextButton(onClick = { scope.launch { pages.getOrNull((pages.indexOfFirst { it.id == activePageId } + 1).coerceAtMost(pages.lastIndex))?.let { runCatching { switchToPage(it) }.onFailure { error -> status = error.message ?: "Page switch failed." } } } }, enabled = pages.indexOfFirst { it.id == activePageId } in 0 until pages.lastIndex) { Text("Next ›") }
            Spacer(Modifier.weight(1f))
            Text("${pages.indexOfFirst { it.id == activePageId } + 1}/${pages.size}", style = MaterialTheme.typography.labelSmall)
            TextButton(onClick = { managePagesExpanded = true }) { Text("Manage") }
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.weight(1f).fillMaxWidth().background(palette.stage, RoundedCornerShape(StickerUiTokens.LargeCardCorner)).padding(StickerUiTokens.CardSpacing)) {
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(stickers, zoom) {
                        detectTapGestures { tap ->
                            val point = Point2D(tap.x / zoom, tap.y / zoom)
                            selectedId = stickers.topmostAt(point)?.id ?: ""
                        }
                    }
                    // One detector for one and two fingers, with a single Undo step per gesture.
                    .pointerInput(selectedId, zoom) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val target = stickers.firstOrNull { it.id == selectedId } ?: return@awaitEachGesture
                            if (target.layer.locked) return@awaitEachGesture
                            val origin = target.transform
                            val p = Point2D(down.position.x / zoom, down.position.y / zoom)
                            val handle = when {
                                hypot(p.x - (origin.x + origin.width), p.y - (origin.y + origin.height)) < 28f -> "resize"
                                hypot(p.x - (origin.x + origin.width / 2f), p.y - (origin.y - 26f)) < 30f -> "rotate"
                                else -> "move"
                            }
                            var travelled = Offset.Zero
                            var twoFingers = false
                            var started = false
                            do {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } >= 2) twoFingers = true
                                var pan = event.calculatePan()
                                val zoomChange = event.calculateZoom()
                                val rotationChange = event.calculateRotation()
                                if (!started) {
                                    travelled += pan
                                    started = twoFingers || travelled.getDistance() > viewConfiguration.touchSlop
                                    pan = travelled
                                }
                                if (started) {
                                    val dx = pan.x / zoom
                                    val dy = pan.y / zoom
                                    stickers = stickers.map { item ->
                                        if (item.id != target.id) item else {
                                            val t = item.transform
                                            item.copy(transform = when {
                                                twoFingers -> t.copy(
                                                    x = t.x + dx,
                                                    y = t.y + dy,
                                                    width = (t.width * zoomChange).coerceIn(48f, 420f),
                                                    height = (t.height * zoomChange).coerceIn(48f, 420f),
                                                    rotationDegrees = t.rotationDegrees + rotationChange
                                                )
                                                handle == "resize" -> t.copy(
                                                    width = (t.width + dx).coerceIn(48f, 420f),
                                                    height = (t.height + dy).coerceIn(48f, 420f)
                                                )
                                                handle == "rotate" -> t.copy(rotationDegrees = t.rotationDegrees + dx * 0.8f)
                                                else -> t.copy(x = t.x + dx, y = t.y + dy)
                                            })
                                        }
                                    }
                                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                                }
                            } while (event.changes.any { it.pressed })
                            if (started) commitHistory(stickers)
                        }
                    }
            ) {
                drawContext.transform.scale(zoom, zoom, Offset.Zero)
                stickers.filter { it.layer.visible }.sortedBy { it.layer.zIndex }.forEach { sticker ->
                    val t = sticker.transform
                    val center = Offset(t.x + t.width / 2f, t.y + t.height / 2f)
                    rotate(t.rotationDegrees, center) {
                        drawContext.transform.scale(t.scaleX, t.scaleY, center)
                        if (sticker.style.shadowEnabled) {
                            drawRoundRect(
                                color = palette.shadow.copy(alpha = sticker.style.shadowOpacity * t.opacity),
                                topLeft = Offset(t.x + 5f, t.y + 7f),
                                size = androidx.compose.ui.geometry.Size(t.width, t.height),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(palette.stickerCornerRadius)
                            )
                        }
                        val imported = sticker.assetId?.let(bitmapCache::get)?.asImageBitmap()
                        if (imported != null) {
                            drawImage(
                                image = imported,
                                dstOffset = IntOffset(t.x.toInt(), t.y.toInt()),
                                dstSize = IntSize(t.width.toInt(), t.height.toInt()),
                                alpha = t.opacity
                            )
                        } else drawRoundRect(
                            color = Color(sticker.fallbackArgb.toInt()).copy(alpha = t.opacity),
                            topLeft = Offset(t.x, t.y),
                            size = androidx.compose.ui.geometry.Size(t.width, t.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(24f)
                        )
                        drawRoundRect(
                            color = palette.stickerOutline.copy(alpha = t.opacity),
                            topLeft = Offset(t.x, t.y),
                            size = androidx.compose.ui.geometry.Size(t.width, t.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(palette.stickerCornerRadius),
                            style = Stroke(width = sticker.style.outlineWidth)
                        )
                        if (sticker.id == selectedId) {
                            drawRoundRect(
                                color = palette.accent,
                                topLeft = Offset(t.x - 5f, t.y - 5f),
                                size = androidx.compose.ui.geometry.Size(t.width + 10f, t.height + 10f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(27f),
                                style = Stroke(width = palette.selectionStroke)
                            )
                            drawCircle(Color.White, radius = 7f, center = Offset(t.x + t.width, t.y + t.height))
                            drawCircle(palette.accent, radius = 5f, center = Offset(t.x + t.width, t.y + t.height))
                            drawCircle(Color.White, radius = 13f, center = Offset(center.x, t.y - 26f))
                            drawCircle(palette.accent, radius = 7f, center = Offset(center.x, t.y - 26f))
                        }
                    }
                }
            }
            Text("Sticker canvas · ${stickers.size} layers", Modifier.align(Alignment.TopStart).padding(8.dp), color = palette.label, style = MaterialTheme.typography.labelMedium)
            Text(canvasStyleKey.replaceFirstChar { it.uppercase() }, Modifier.align(Alignment.TopEnd).padding(8.dp), color = palette.accent, style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(StickerUiTokens.ControlCorner),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Text(
                status,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { imagePicker.launch("image/*") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = if (canvasStyleKey == "arcade") Color(0xFF17152B) else Color.White)) { Text("+ Add Sticker") }
            OutlinedButton(onClick = {
                val source = selected ?: return@OutlinedButton
                val duplicate = source.copy(id = "${source.id}-${stickers.size}", title = "${source.title} Copy",
                    transform = source.transform.copy(x = source.transform.x + 24f, y = source.transform.y + 24f),
                    layer = source.layer.copy(zIndex = (stickers.maxOfOrNull { it.layer.zIndex } ?: 0L) + 1L))
                stickers = stickers + duplicate; selectedId = duplicate.id; commitHistory(stickers)
            }, enabled = selected != null) { Text("Duplicate") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Zoom", style = MaterialTheme.typography.labelMedium)
            Slider(value = zoom, onValueChange = { zoom = it }, valueRange = 0.5f..1.8f, modifier = Modifier.weight(1f))
            Text("${(zoom * 100).toInt()}%")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Layers", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = {
                val target = selected ?: return@TextButton
                stickers = stickers.map { if (it.id == target.id) it.copy(layer = it.layer.copy(zIndex = (stickers.maxOfOrNull { item -> item.layer.zIndex } ?: 0L) + 1L)) else it }
                commitHistory(stickers)
            }, enabled = selected != null) { Text("Bring Forward") }
        }
        stickers.sortedByDescending { it.layer.zIndex }.forEach { sticker ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp).background(if (sticker.id == selectedId) palette.stage else MaterialTheme.colorScheme.surface, RoundedCornerShape(StickerUiTokens.ControlCorner)).padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(sticker.title, Modifier.weight(1f))
                TextButton(onClick = { selectedId = sticker.id }) { Text(if (sticker.id == selectedId) "Selected" else "Select") }
                TextButton(onClick = {
                    stickers = stickers.map { if (it.id == sticker.id) it.copy(layer = it.layer.copy(visible = !it.layer.visible)) else it }
                    commitHistory(stickers)
                }) { Text(if (sticker.layer.visible) "Hide" else "Show") }
                TextButton(onClick = {
                    stickers = stickers.map { if (it.id == sticker.id) it.copy(layer = it.layer.copy(locked = !it.layer.locked)) else it }
                    commitHistory(stickers)
                }) { Text(if (sticker.layer.locked) "Unlock" else "Lock") }
            }
        }
    }

    if (managePagesExpanded) {
        AlertDialog(
            onDismissRequest = { managePagesExpanded = false; renamePageId = null },
            title = { Text("Manage pages") },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Pages belong to $workspaceName. Each page keeps its own stickers and edit history.", style = MaterialTheme.typography.bodySmall)
                    pages.forEachIndexed { index, page ->
                        Column(Modifier.fillMaxWidth().background(if (page.id == activePageId) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(StickerUiTokens.ControlCorner)).padding(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(page.name, fontWeight = if (page.id == activePageId) FontWeight.Bold else FontWeight.Normal)
                                    if (page.id == activePageId) Text("Current page", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                TextButton(onClick = {
                                    renamePageId = page.id
                                    renamePageText = page.name
                                }) { Text("Rename") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                TextButton(enabled = index > 0, onClick = {
                                    scope.launch {
                                        runCatching { workspaceRepository.movePage(activeWorkspaceId, page.id, -1) }
                                            .onSuccess { pages = workspaceRepository.listPages(activeWorkspaceId); status = "Page order updated." }
                                            .onFailure { status = it.message ?: "Could not move page." }
                                    }
                                }) { Text("Move up") }
                                TextButton(enabled = index < pages.lastIndex, onClick = {
                                    scope.launch {
                                        runCatching { workspaceRepository.movePage(activeWorkspaceId, page.id, 1) }
                                            .onSuccess { pages = workspaceRepository.listPages(activeWorkspaceId); status = "Page order updated." }
                                            .onFailure { status = it.message ?: "Could not move page." }
                                    }
                                }) { Text("Move down") }
                                TextButton(enabled = pages.size > 1, onClick = { pendingDeletePage = page }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                    if (renamePageId != null) {
                        OutlinedTextField(
                            value = renamePageText,
                            onValueChange = { renamePageText = it.take(40) },
                            label = { Text("New page name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { renamePageId = null }) { Text("Cancel") }
                            TextButton(onClick = {
                                val id = renamePageId ?: return@TextButton
                                scope.launch {
                                    runCatching { workspaceRepository.renamePage(activeWorkspaceId, id, renamePageText) }
                                        .onSuccess {
                                            pages = workspaceRepository.listPages(activeWorkspaceId)
                                            if (id == activePageId) pageName = renamePageText.trim().take(40)
                                            renamePageId = null
                                            status = "Page renamed."
                                        }
                                        .onFailure { status = it.message ?: "Could not rename page." }
                                }
                            }, enabled = renamePageText.isNotBlank()) { Text("Save name") }
                        }
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            runCatching {
                                workspaceRepository.savePage(activeWorkspaceId, activePageId, stickers)
                                val created = workspaceRepository.createPage(activeWorkspaceId, "Page ${pages.size + 1}")
                                pages = workspaceRepository.listPages(activeWorkspaceId)
                                switchToPage(created)
                            }.onSuccess { status = "New page created." }
                                .onFailure { status = it.message ?: "Could not create page." }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("+ Create page") }
                }
            },
            confirmButton = { TextButton(onClick = { managePagesExpanded = false; renamePageId = null }) { Text("Done") } }
        )
    }

    pendingDeletePage?.let { pageToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeletePage = null },
            title = { Text("Delete ${pageToDelete.name}?") },
            text = { Text("This permanently deletes the page and its sticker layout. Other pages in this Mini World will remain unchanged.") },
            dismissButton = { TextButton(onClick = { pendingDeletePage = null }) { Text("Cancel") } },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        runCatching {
                            if (pageToDelete.id == activePageId) {
                                workspaceRepository.savePage(activeWorkspaceId, activePageId, stickers)
                            }
                            val replacementId = workspaceRepository.deletePage(activeWorkspaceId, pageToDelete.id)
                            pages = workspaceRepository.listPages(activeWorkspaceId)
                            if (pageToDelete.id == activePageId && replacementId != null) {
                                applySnapshot(workspaceRepository.loadPage(activeWorkspaceId, replacementId))
                            }
                        }.onSuccess { status = "Page deleted." }
                            .onFailure { status = it.message ?: "Could not delete page." }
                        pendingDeletePage = null
                    }
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        )
    }
}

private fun decodeStickerBitmap(path: String): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 2048 || bounds.outHeight / sample > 2048) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
    })
}
