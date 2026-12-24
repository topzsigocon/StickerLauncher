package com.stickerlauncher.feature.appdrawer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AppDrawerRoute(
    onBack: () -> Unit,
    onLaunchApp: (LauncherApp) -> Unit
) {
    val context = LocalContext.current
    val repository = remember(context) {
        LauncherAppRepository(context.applicationContext.packageManager)
    }
    val preferences = remember(context) { AppDrawerPreferences(context) }
    val settings by preferences.settings.collectAsState(initial = AppDrawerSettings())
    val scope = rememberCoroutineScope()
    var apps by remember { mutableStateOf<List<LauncherApp>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var showHidden by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(AppSortOrder.NAME_ASCENDING) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var layoutMenuExpanded by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableStateOf(0) }

    LaunchedEffect(refreshKey) {
        isLoading = true
        errorMessage = null
        runCatching { withContext(Dispatchers.IO) { repository.loadLaunchableApps() } }
            .onSuccess {
                apps = it
                preferences.removeUninstalledPackages(it.map(LauncherApp::packageName).toSet())
            }
            .onFailure { errorMessage = it.localizedMessage ?: "Unable to load apps." }
        isLoading = false
    }

    // Keep the catalog current while the drawer is visible when packages are installed/removed.
    DisposableEffect(context) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                refreshKey++
            }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    val visibleApps = remember(apps, query, settings.hiddenPackages, showHidden, sortOrder) {
        AppCatalog.visibleApps(apps, query, settings.hiddenPackages, showHidden, sortOrder)
    }
    val recentApps = remember(apps, settings.recentActivityIds) {
        val byId = apps.associateBy(LauncherApp::stableId)
        settings.recentActivityIds.mapNotNull(byId::get).take(6)
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("Back") }
                Column(Modifier.weight(1f)) {
                    Text(if (showHidden) "Hidden Apps" else "All Apps", style = MaterialTheme.typography.headlineSmall)
                    Text("Your apps, your arrangement", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { showSettings = !showSettings }) { Text(if (showSettings) "Done" else "Customize") }
                TextButton(onClick = { refreshKey++ }) { Text("Refresh") }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Search apps") }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(onClick = { showHidden = !showHidden }) {
                    Text(if (showHidden) "Show All" else "Hidden (${settings.hiddenPackages.size})")
                }
                Box {
                    OutlinedButton(onClick = { sortMenuExpanded = true }) { Text("Sort") }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Name (A–Z)") }, onClick = { sortOrder = AppSortOrder.NAME_ASCENDING; sortMenuExpanded = false })
                        DropdownMenuItem(text = { Text("Name (Z–A)") }, onClick = { sortOrder = AppSortOrder.NAME_DESCENDING; sortMenuExpanded = false })
                        DropdownMenuItem(text = { Text("Package name") }, onClick = { sortOrder = AppSortOrder.PACKAGE_NAME; sortMenuExpanded = false })
                        DropdownMenuItem(text = { Text("Recently installed") }, onClick = { sortOrder = AppSortOrder.RECENTLY_INSTALLED; sortMenuExpanded = false })
                    }
                }
                Box {
                    OutlinedButton(onClick = { layoutMenuExpanded = true }) { Text("Style") }
                    DropdownMenu(expanded = layoutMenuExpanded, onDismissRequest = { layoutMenuExpanded = false }) {
                        AppDrawerLayoutStyle.entries.forEach { style ->
                            DropdownMenuItem(text = { Text(style.displayName()) }, onClick = {
                                scope.launch { preferences.updateLayoutStyle(style) }
                                layoutMenuExpanded = false
                            })
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                Text("${visibleApps.size}", style = MaterialTheme.typography.labelMedium)
            }

            if (showSettings) {
                DrawerSettingsPanel(
                    settings = settings,
                    onGridColumns = { scope.launch { preferences.updateGridColumns(it) } },
                    onIconSize = { scope.launch { preferences.updateIconSize(it) } },
                    onShowLabels = { scope.launch { preferences.updateShowLabels(it) } }
                )
            }

            if (!showHidden && query.isBlank() && recentApps.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recently used", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(end = 8.dp)) {
                        items(recentApps, key = LauncherApp::stableId) { app ->
                            RecentAppTile(app, settings, onClick = {
                                scope.launch { preferences.recordLaunch(app.stableId) }
                                onLaunchApp(app)
                            })
                        }
                    }
                }
            }

            when {
                isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                errorMessage != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = { refreshKey++ }) { Text("Try Again") }
                }
                visibleApps.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(if (showHidden) "No hidden apps" else "No matching apps")
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(settings.gridColumns),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visibleApps, key = LauncherApp::stableId) { app ->
                        AppTile(
                            app = app,
                            settings = settings,
                            isHidden = app.packageName in settings.hiddenPackages,
                            onClick = {
                                scope.launch { preferences.recordLaunch(app.stableId) }
                                onLaunchApp(app)
                            },
                            onToggleHidden = {
                                scope.launch {
                                    preferences.setHidden(app.packageName, app.packageName !in settings.hiddenPackages)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSettingsPanel(
    settings: AppDrawerSettings,
    onGridColumns: (Int) -> Unit,
    onIconSize: (Int) -> Unit,
    onShowLabels: (Boolean) -> Unit
) {
    var gridPreview by remember(settings.gridColumns) { mutableStateOf(settings.gridColumns.toFloat()) }
    var iconPreview by remember(settings.iconSizeDp) { mutableStateOf(settings.iconSizeDp.toFloat()) }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("App Drawer Studio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text("Columns · ${gridPreview.toInt()}", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = gridPreview,
                onValueChange = { gridPreview = it },
                onValueChangeFinished = { onGridColumns(gridPreview.toInt()) },
                valueRange = 3f..7f,
                steps = 3
            )
            Text("Icon size · ${iconPreview.toInt()} dp", style = MaterialTheme.typography.labelMedium)
            Slider(
                value = iconPreview,
                onValueChange = { iconPreview = it },
                onValueChangeFinished = { onIconSize(iconPreview.toInt()) },
                valueRange = 40f..88f,
                steps = 11
            )
            TextButton(onClick = { onShowLabels(!settings.showLabels) }) {
                Text(if (settings.showLabels) "✓ App labels visible" else "App labels hidden")
            }
        }
    }
}

@Composable
private fun RecentAppTile(app: LauncherApp, settings: AppDrawerSettings, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(76.dp).clip(RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        AppIcon(app.icon, Modifier.size(settings.iconSizeDp.dp.coerceAtMost(64.dp)))
        Text(app.label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AppTile(
    app: LauncherApp,
    settings: AppDrawerSettings,
    isHidden: Boolean,
    onClick: () -> Unit,
    onToggleHidden: () -> Unit
) {
    var menuExpanded by remember(app.stableId) { mutableStateOf(false) }
    val shape = when (settings.layoutStyle) {
        AppDrawerLayoutStyle.STICKER_CARDS -> RoundedCornerShape(22.dp)
        AppDrawerLayoutStyle.CLEAN_GRID -> RoundedCornerShape(12.dp)
        AppDrawerLayoutStyle.COMPACT_COLLECTION -> RoundedCornerShape(8.dp)
    }
    val cardColor = when (settings.layoutStyle) {
        AppDrawerLayoutStyle.STICKER_CARDS -> MaterialTheme.colorScheme.surfaceVariant
        AppDrawerLayoutStyle.CLEAN_GRID -> MaterialTheme.colorScheme.surface
        AppDrawerLayoutStyle.COMPACT_COLLECTION -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    }
    Card(shape = shape, colors = CardDefaults.cardColors(containerColor = cardColor), elevation = CardDefaults.cardElevation(defaultElevation = if (settings.layoutStyle == AppDrawerLayoutStyle.STICKER_CARDS) 3.dp else 0.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(if (settings.layoutStyle == AppDrawerLayoutStyle.COMPACT_COLLECTION) 6.dp else 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.fillMaxWidth()) {
                AppIcon(app.icon, Modifier.align(Alignment.Center).size(settings.iconSizeDp.dp))
                Box(Modifier.align(Alignment.TopEnd)) {
                    TextButton(onClick = { menuExpanded = true }, contentPadding = PaddingValues(0.dp)) { Text("⋮") }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(text = { Text(if (isHidden) "Unhide app" else "Hide app") }, onClick = {
                            onToggleHidden()
                            menuExpanded = false
                        })
                    }
                }
            }
            if (settings.showLabels) {
                Text(app.label, style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun AppIcon(drawable: Drawable?, modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier,
        factory = { viewContext -> ImageView(viewContext).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Application icon"
        } },
        update = { imageView -> imageView.setImageDrawable(drawable) }
    )
}

private fun AppDrawerLayoutStyle.displayName(): String = when (this) {
    AppDrawerLayoutStyle.STICKER_CARDS -> "Sticker Cards"
    AppDrawerLayoutStyle.CLEAN_GRID -> "Clean Grid"
    AppDrawerLayoutStyle.COMPACT_COLLECTION -> "Compact Collection"
}

