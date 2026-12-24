package com.stickerlauncher.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun HomeRoute(onOpenAppDrawer: () -> Unit = {}, onOpenEditor: () -> Unit = {}, onOpenWorlds: () -> Unit = {}, onOpenThemes: () -> Unit = {}, onAddSticker: () -> Unit = {}, onOpenWidgets: () -> Unit = {}) {
    var mode by rememberSaveable { mutableStateOf(WorkspaceMode.LOCK) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Sticker Launcher", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Your home, your canvas", style = MaterialTheme.typography.bodyMedium, color = Color(0xFF62697A))
                }
                Text("✦", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8EEFF))
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("9:41", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold)
                    Text("Monday  ·  26°  ·  Your workspace", color = Color(0xFF424B62))
                    Spacer(Modifier.height(18.dp))
                    Text("Dream Big", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Arrange your favorite things like stickers.", style = MaterialTheme.typography.bodyMedium)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StickerTile("Video", "▶", Modifier.weight(1f))
                StickerTile("Photos", "✿", Modifier.weight(1f))
                StickerTile("Browser", "◉", Modifier.weight(1f))
                StickerTile("Music", "♫", Modifier.weight(1f))
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Workspace Mode", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = { mode = WorkspaceMode.EDIT },
                            enabled = mode != WorkspaceMode.EDIT
                        ) { Text("Edit Mode") }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { mode = WorkspaceMode.LOCK },
                            enabled = mode != WorkspaceMode.LOCK
                        ) { Text("Lock Mode") }
                    }
                    Text(
                        if (mode == WorkspaceMode.EDIT) "Editing enabled · Workspace changes allowed"
                        else "Layout protected · App launching remains available",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF596174)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickAction("Add Sticker", onAddSticker, Modifier.weight(1f))
                QuickAction("Widgets", onOpenWidgets, Modifier.weight(1f))
                androidx.compose.material3.OutlinedButton(onClick = onOpenThemes, modifier = Modifier.weight(1f)) { Text("Themes") }
            }
            OutlinedButton(onClick = onOpenWorlds, modifier = Modifier.fillMaxWidth()) {
                Text("Explore Mini Worlds")
            }
            OutlinedButton(onClick = onOpenEditor, modifier = Modifier.fillMaxWidth()) {
                Text("Open Sticker Studio")
            }
            OutlinedButton(onClick = onOpenAppDrawer, modifier = Modifier.fillMaxWidth()) {
                Text("Open App Drawer")
            }
            Spacer(Modifier.weight(1f))
            Text("Folders     •     Settings", modifier = Modifier.align(Alignment.CenterHorizontally), color = Color(0xFF62697A))
        }
    }
}

@Composable
private fun StickerTile(label: String, glyph: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier.size(64.dp).shadow(5.dp, RoundedCornerShape(22.dp)).background(Color.White, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(glyph, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        }
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun QuickAction(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(onClick = onClick, modifier = modifier = modifier, shape = RoundedCornerShape(16.dp), color = Color.White, shadowElevation = 1.dp) {
        Box(Modifier.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium)
        }
    }
}
