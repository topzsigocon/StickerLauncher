package com.stickerlauncher.app

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp
import com.stickerlauncher.core.designsystem.StickerUiTokens

private const val HOST_ID = 1024
private const val REQUEST_BIND = 2001
private const val REQUEST_CONFIGURE = 2002

/** Owns the AppWidgetHost. The system stores the allocated widget IDs for this host. */
class WidgetController(private val activity: Activity) {
    val host = AppWidgetHost(activity.applicationContext, HOST_ID)
    val manager: AppWidgetManager = AppWidgetManager.getInstance(activity)
    var widgetIds by mutableStateOf(emptyList<Int>())
        private set
    var message by mutableStateOf("")
        private set
    var pendingId = AppWidgetManager.INVALID_APPWIDGET_ID

    fun refresh() {
        widgetIds = host.appWidgetIds.filter { it != pendingId && manager.getAppWidgetInfo(it) != null }
    }

    fun add(info: AppWidgetProviderInfo) {
        message = ""
        runCatching {
            pendingId = host.allocateAppWidgetId()
            if (manager.bindAppWidgetIdIfAllowed(pendingId, info.profile, info.provider, null)) {
                configure()
            } else {
                val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingId)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
                activity.startActivityForResult(intent, REQUEST_BIND)
            }
        }.onFailure { cancel("Widget could not be added.") }
    }

    fun onResult(requestCode: Int, resultCode: Int) {
        if (requestCode != REQUEST_BIND && requestCode != REQUEST_CONFIGURE) return
        when {
            resultCode != Activity.RESULT_OK -> cancel("Widget was not added.")
            requestCode == REQUEST_BIND -> configure()
            else -> finish()
        }
    }

    fun remove(id: Int) {
        host.deleteAppWidgetId(id)
        refresh()
    }

    private fun configure() {
        val info = manager.getAppWidgetInfo(pendingId) ?: return cancel("Widget is unavailable.")
        val optional = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
        if (info.configure == null || optional) return finish()
        runCatching {
            host.startAppWidgetConfigureActivityForResult(activity, pendingId, 0, REQUEST_CONFIGURE, null)
        }.onFailure { cancel("Widget setup could not be opened.") }
    }

    private fun finish() {
        pendingId = AppWidgetManager.INVALID_APPWIDGET_ID
        refresh()
    }

    private fun cancel(reason: String) {
        if (pendingId != AppWidgetManager.INVALID_APPWIDGET_ID) host.deleteAppWidgetId(pendingId)
        message = reason
        finish()
    }
}

@Composable
fun WidgetsScreen(controller: WidgetController, onBack: () -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    LaunchedEffect(controller) { controller.refresh() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(StickerUiTokens.PagePadding),
            verticalArrangement = Arrangement.spacedBy(StickerUiTokens.SectionSpacing)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("Back") }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
                    Text("Widgets", style = MaterialTheme.typography.headlineSmall)
                    Text("Bring useful information to your canvas", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = { choosing = true }, shape = RoundedCornerShape(StickerUiTokens.ControlCorner)) { Text("Add") }
            }
            if (controller.message.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = RoundedCornerShape(StickerUiTokens.ControlCorner)
                ) {
                    Text(controller.message, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
            if (controller.widgetIds.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(StickerUiTokens.CardCorner),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("▦", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                        Text("Your widget space is ready", style = MaterialTheme.typography.titleMedium)
                        Text("Add a widget to see useful information alongside your stickers.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { choosing = true }, shape = RoundedCornerShape(StickerUiTokens.ControlCorner)) { Text("Choose a widget") }
                    }
                }
            }
            controller.widgetIds.forEach { id ->
                key(id) {
                    val info = controller.manager.getAppWidgetInfo(id)
                    if (info != null) {
                        val height = with(density) { info.minHeight.toDp() }.coerceIn(96.dp, 360.dp)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(StickerUiTokens.CardCorner),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AndroidView(
                                    factory = { context -> controller.host.createView(context, id, info) },
                                    modifier = Modifier.fillMaxWidth().height(height)
                                )
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    TextButton(onClick = { controller.remove(id) }) { Text("Remove widget") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (choosing) {
        val context = androidx.compose.ui.platform.LocalContext.current
        val providers = remember {
            controller.manager.installedProviders
                .map { it to it.loadLabel(context.packageManager) }
                .sortedBy { it.second.lowercase() }
        }
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text("Choose a widget") },
            text = {
                if (providers.isEmpty()) {
                    Text("No compatible widgets are currently available.")
                } else {
                    LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(providers) { (info, label) ->
                            Surface(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    choosing = false
                                    controller.add(info)
                                },
                                shape = RoundedCornerShape(StickerUiTokens.ControlCorner),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(label, Modifier.padding(horizontal = 14.dp, vertical = 14.dp), color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = false }) { Text("Cancel") } }
        )
    }
}
