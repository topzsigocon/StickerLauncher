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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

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

    Surface(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("Back") }
                Text("Widgets", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Button(onClick = { choosing = true }) { Text("Add") }
            }
            if (controller.message.isNotEmpty()) Text(controller.message)
            if (controller.widgetIds.isEmpty()) Text("No widgets yet. Tap Add to choose one.")
            controller.widgetIds.forEach { id ->
                key(id) {
                    val info = controller.manager.getAppWidgetInfo(id)
                    if (info != null) {
                        val height = with(density) { info.minHeight.toDp() }.coerceIn(96.dp, 360.dp)
                        AndroidView(
                            factory = { context -> controller.host.createView(context, id, info) },
                            modifier = Modifier.fillMaxWidth().height(height)
                        )
                        TextButton(onClick = { controller.remove(id) }) { Text("Remove") }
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
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(providers) { (info, label) ->
                        Text(label, Modifier.fillMaxWidth().clickable {
                            choosing = false
                            controller.add(info)
                        }.padding(vertical = 14.dp))
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = false }) { Text("Cancel") } }
        )
    }
}
