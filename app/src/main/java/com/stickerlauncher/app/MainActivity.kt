package com.stickerlauncher.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.stickerlauncher.core.designsystem.StickerLauncherTheme
import com.stickerlauncher.feature.appdrawer.AppDrawerRoute
import com.stickerlauncher.feature.appdrawer.toLaunchIntent
import com.stickerlauncher.feature.home.HomeRoute
import com.stickerlauncher.feature.editor.StickerEditorRoute
import com.stickerlauncher.feature.editor.StickerWorkspaceRepository
import com.stickerlauncher.core.database.StickerLauncherDatabase
import com.stickerlauncher.engine.theme.ThemeStyleKeyReader
import com.stickerlauncher.feature.worlds.WorldThemeIntegrationPolicy
import java.io.File

class MainActivity : ComponentActivity() {
    private lateinit var widgets: WidgetController

    override fun onStart() {
        super.onStart()
        runCatching { widgets.host.startListening() }
    }

    override fun onStop() {
        runCatching { widgets.host.stopListening() }
        super.onStop()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt("pendingWidgetId", widgets.pendingId)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("AppWidgetHost configuration still reports through this callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        widgets.onResult(requestCode, resultCode)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        widgets = WidgetController(this)
        savedInstanceState?.let { widgets.pendingId = it.getInt("pendingWidgetId", widgets.pendingId) }
        setContent {
            var activeStyleKey by remember { mutableStateOf("sticker_cards") }
            var showAppDrawer by rememberSaveable { mutableStateOf(false) }
            var showStickerEditor by rememberSaveable { mutableStateOf(false) }
            var showWorlds by rememberSaveable { mutableStateOf(false) }
            var showThemes by rememberSaveable { mutableStateOf(false) }
            var showWidgets by rememberSaveable { mutableStateOf(false) }
            var addStickerRequested by rememberSaveable { mutableStateOf(false) }
            var startupReconciled by remember { mutableStateOf(false) }
            val database = remember { StickerLauncherDatabase.getInstance(applicationContext) }
            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    runCatching {
                        ThemeCatalogRepository(database, applicationContext.filesDir).reconcileFilesystemState()
                        val workspaceRepository = StickerWorkspaceRepository(applicationContext)
                        workspaceRepository.pruneUnreferencedAssets()
                        workspaceRepository.pruneOrphanAssetFiles()
                    }
                }
                startupReconciled = true
            }
            LaunchedEffect(showThemes, startupReconciled) {
                if (startupReconciled && !showThemes) {
                    activeStyleKey = withContext(Dispatchers.IO) {
                        runCatching {
                            val active = ThemeCatalogRepository(database, applicationContext.filesDir).getActive()
                            val stylesFile = active?.let { File(it.installDirectory, "styles.json") }
                            WorldThemeIntegrationPolicy.applicationChromeStyle(
                                stylesFile?.takeIf(File::isFile)?.readText()?.let(ThemeStyleKeyReader::read)
                            )
                        }.getOrDefault("sticker_cards")
                    }
                }
            }
            StickerLauncherTheme(styleKey = activeStyleKey) {
                if (showWidgets) {
                    WidgetsScreen(controller = widgets, onBack = { showWidgets = false })
                } else if (showThemes) {
                    ThemeLibraryScreen(database = database, filesDirectory = applicationContext.filesDir, onBack = { showThemes = false })
                } else if (showWorlds) {
                    MiniWorldsScreen(database = database, onBack = { showWorlds = false })
                } else if (showStickerEditor) {
                    StickerEditorRoute(
                        onBack = { showStickerEditor = false; addStickerRequested = false },
                        openImagePicker = addStickerRequested,
                        onImagePickerOpened = { addStickerRequested = false }
                    )
                } else if (showAppDrawer) {
                    AppDrawerRoute(
                        onBack = { showAppDrawer = false },
                        onLaunchApp = { app ->
                            runCatching { startActivity(app.toLaunchIntent()) }
                        }
                    )
                } else {
                    HomeRoute(
                        onOpenAppDrawer = { showAppDrawer = true },
                        onOpenEditor = { showStickerEditor = true },
                        onOpenWorlds = { showWorlds = true },
                        onOpenThemes = { showThemes = true },
                        onAddSticker = { addStickerRequested = true; showStickerEditor = true },
                        onOpenWidgets = { showWidgets = true }
                    )
                }
            }
        }
    }
}
