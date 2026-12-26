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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.stickerlauncher.core.designsystem.StickerUiTokens

@Composable
fun HomeRoute(
    onOpenAppDrawer: () -> Unit = {},
    onOpenEditor: () -> Unit = {},
    onOpenWorlds: () -> Unit = {},
    onOpenThemes: () -> Unit = {},
    onAddSticker: () -> Unit = {},
    onOpenWidgets: () -> Unit = {}
) {
    var mode by rememberSaveable { mutableStateOf(WorkspaceMode.LOCK) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(StickerUiTokens.PagePadding),
            verticalArrangement = Arrangement.spacedBy(StickerUiTokens.SectionSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Sticker Launcher", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Your home, your canvas", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("✦", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(StickerUiTokens.LargeCardCorner),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("9:41", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Monday  ·  26°  ·  Your workspace", color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Spacer(Modifier.height(12.dp))
                    Text("Dream Big", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Arrange your favorite things like stickers.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(StickerUiTokens.CardSpacing), modifier = Modifier.fillMaxWidth()) {
                StickerTile("Video", "▶", Modifier.weight(1f))
                StickerTile("Photos", "✿", Modifier.weight(1f))
                StickerTile("Browser", "◉", Modifier.weight(1f))
                StickerTile("Music", "♫", Modifier.weight(1f))
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(StickerUiTokens.CardCorner),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Workspace Mode", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = { mode = WorkspaceMode.EDIT },
                            enabled = mode != WorkspaceMode.EDIT,
                            shape = RoundedCornerShape(StickerUiTokens.ControlCorner)
                        ) { Text("Edit Mode") }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { mode = WorkspaceMode.LOCK },
                            enabled = mode != WorkspaceMode.LOCK,
                            shape = RoundedCornerShape(StickerUiTokens.ControlCorner)
                        ) { Text("Lock Mode") }
                    }
                    Text(
                        if (mode == WorkspaceMode.EDIT) "Editing enabled · Workspace changes allowed"
                        else "Layout protected · App launching remains available",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuickAction("Add Sticker", onAddSticker, Modifier.weight(1f))
                QuickAction("Widgets", onOpenWidgets, Modifier.weight(1f))
                QuickAction("Themes", onOpenThemes, Modifier.weight(1f))
            }
            OutlinedButton(onClick = onOpenWorlds, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(StickerUiTokens.ControlCorner)) {
                Text("Explore Mini Worlds")
            }
            OutlinedButton(onClick = onOpenEditor, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(StickerUiTokens.ControlCorner)) {
                Text("Open Sticker Studio")
            }
            OutlinedButton(onClick = onOpenAppDrawer, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(StickerUiTokens.ControlCorner)) {
                Text("Open App Drawer")
            }
            Text("Folders     •     Settings", modifier = Modifier.align(Alignment.CenterHorizontally), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun StickerTile(label: String, glyph: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            modifier = Modifier
                .size(StickerUiTokens.StickerTileSize)
                .shadow(5.dp, RoundedCornerShape(StickerUiTokens.StickerCorner))
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(StickerUiTokens.StickerCorner)),
            contentAlignment = Alignment.Center
        ) {
            Text(glyph, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun QuickAction(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(StickerUiTokens.ControlCorner),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Box(Modifier.padding(vertical = 14.dp, horizontal = 4.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
