package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameSettings
import com.example.game.state.GameSessionUiState
import com.example.game.world.GameCatalog
import com.example.game.world.LoreNoteEntry
import com.example.game.world.MansionLevelBuilder
import com.example.ui.theme.AshGray
import com.example.ui.theme.BloodPulse
import com.example.ui.theme.CandleAmber
import com.example.ui.theme.CryptBorder
import com.example.ui.theme.CryptStone
import com.example.ui.theme.CryptStoneElevated
import com.example.ui.theme.DriedCrimson
import com.example.ui.theme.EmeraldPhosphor
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentBone
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.TarnishedBrass

@Composable
fun NoteReaderDialog(
    note: LoreNoteEntry,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CryptStone,
        title = {
            Column {
                Text(note.dateLabel, style = MaterialTheme.typography.labelSmall, color = CandleAmber)
                Spacer(modifier = Modifier.height(4.dp))
                Text(note.title, style = MaterialTheme.typography.headlineMedium, color = ParchmentBone)
                Text("— ${note.author}", style = MaterialTheme.typography.bodyMedium, color = AshGray)
            }
        },
        text = {
            Surface(
                color = ObsidianVoid.copy(alpha = 0.6f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.dp, CryptBorder, RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = note.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentBone,
                    modifier = Modifier.padding(16.dp).verticalScroll(rememberScrollState())
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = TarnishedBrass, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("close_note_button")
            ) {
                Text("STORE IN JOURNAL")
            }
        }
    )
}

@Composable
fun KeypadPuzzleDialog(
    input: String,
    error: String?,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CryptStone,
        title = {
            Text(
                text = "Brass Combination Lock",
                style = MaterialTheme.typography.headlineMedium,
                color = ParchmentBone
            )
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Enter the 4-digit year Blackwood Manor was built.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshGray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = ObsidianVoid,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, TarnishedBrass, RoundedCornerShape(8.dp))
                ) {
                    Text(
                        text = input.padEnd(4, '_').chunked(1).joinToString("  "),
                        style = MaterialTheme.typography.displayMedium,
                        color = CandleAmber,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 14.dp)
                    )
                }
                if (error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(error, color = BloodPulse, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(modifier = Modifier.height(14.dp))
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        row.forEach { digit ->
                            OutlinedButton(
                                onClick = { onDigit(digit) },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(64.dp, 48.dp)
                            ) {
                                Text(digit, color = ParchmentBone, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackspace, modifier = Modifier.size(64.dp, 48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", tint = AshGray)
                    }
                    OutlinedButton(
                        onClick = { onDigit("0") },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(64.dp, 48.dp)
                    ) {
                        Text("0", color = ParchmentBone, style = MaterialTheme.typography.titleLarge)
                    }
                    Button(
                        onClick = onSubmit,
                        colors = ButtonDefaults.buttonColors(containerColor = TarnishedBrass, contentColor = ObsidianVoid),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(64.dp, 48.dp)
                    ) {
                        Text("OK", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = AshGray) }
        }
    )
}

@Composable
fun InventoryJournalModal(
    state: GameSessionUiState,
    onUseItem: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CryptStone,
        title = { Text("Investigator Satchel", style = MaterialTheme.typography.headlineMedium, color = ParchmentBone) },
        text = {
            Column {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = CryptStoneElevated,
                    contentColor = CandleAmber
                ) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Items (${state.inventoryItems.size})") })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Notes (${state.discoveredNotes.size})") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Radar") })
                }
                Spacer(modifier = Modifier.height(12.dp))
                when (selectedTab) {
                    0 -> {
                        if (state.inventoryItems.isEmpty()) {
                            Text("Your satchel is empty. Search tables, alcoves, and pedestals.", color = AshGray)
                        } else {
                            LazyColumn(modifier = Modifier.height(250.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.inventoryItems) { itemId ->
                                    val entry = GameCatalog.items[itemId]
                                    Surface(
                                        color = CryptStoneElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth().border(1.dp, CryptBorder, RoundedCornerShape(8.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Icon(
                                                imageVector = if (entry?.usable == true) Icons.Default.BatteryChargingFull else Icons.Default.Key,
                                                contentDescription = null,
                                                tint = if (entry?.usable == true) EmeraldPhosphor else CandleAmber
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(entry?.name ?: itemId, style = MaterialTheme.typography.titleMedium, color = ParchmentBone)
                                                Text(entry?.description ?: "", style = MaterialTheme.typography.bodyMedium, color = AshGray)
                                            }
                                            if (entry?.usable == true) {
                                                Button(
                                                    onClick = { onUseItem(itemId) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPhosphor, contentColor = ObsidianVoid),
                                                    modifier = Modifier.padding(start = 8.dp)
                                                ) {
                                                    Text("USE", style = MaterialTheme.typography.labelLarge)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        if (state.discoveredNotes.isEmpty()) {
                            Text("No secret documents discovered yet.", color = AshGray)
                        } else {
                            LazyColumn(modifier = Modifier.height(250.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(state.discoveredNotes) { noteId ->
                                    val note = GameCatalog.notes[noteId]
                                    Surface(
                                        color = CryptStoneElevated,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, CryptBorder, RoundedCornerShape(8.dp))
                                            .clickable { onOpenNote(noteId) }
                                    ) {
                                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Description, null, tint = CandleAmber)
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Text(note?.title ?: noteId, style = MaterialTheme.typography.titleMedium, color = ParchmentBone)
                                                Text("Lvl ${note?.levelIndex ?: 1} • ${note?.author ?: ""}", style = MaterialTheme.typography.labelSmall, color = AshGray)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        FloorRadarMap(state = state)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("RESUME", color = TarnishedBrass) }
        }
    )
}

@Composable
private fun FloorRadarMap(state: GameSessionUiState) {
    val level = remember(state.levelIndex) { MansionLevelBuilder.buildLevel(state.levelIndex) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(state.levelTitle, style = MaterialTheme.typography.labelLarge, color = CandleAmber)
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .size(220.dp)
                .background(ObsidianVoid, RoundedCornerShape(10.dp))
                .border(1.dp, CryptBorder, RoundedCornerShape(10.dp))
        ) {
            val scale = size.width / 30f
            val cx = size.width / 2f
            val cy = size.height / 2f

            // Draw walls
            level.walls.forEach { w ->
                val left = cx + w.minX * scale
                val top = cy + w.minZ * scale
                val width = (w.maxX - w.minX) * scale
                val height = (w.maxZ - w.minZ) * scale
                drawRect(
                    color = Color(0xFF47405A),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(width, height)
                )
            }
            // Draw doors
            level.doors.forEach { d ->
                val unlocked = d.id in state.unlockedDoors
                drawCircle(
                    color = if (unlocked) EmeraldPhosphor else BloodPulse,
                    radius = 5f,
                    center = Offset(cx + d.x * scale, cy + d.z * scale)
                )
            }
            // Draw player arrow
            val px = cx + state.playerX * scale
            val pz = cy + state.playerZ * scale
            rotate(degrees = state.playerYaw, pivot = Offset(px, pz)) {
                val p = Path().apply {
                    moveTo(px, pz - 9f)
                    lineTo(px + 6f, pz + 7f)
                    lineTo(px - 6f, pz + 7f)
                    close()
                }
                drawPath(p, color = CandleAmber)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text("Amber: You  •  Red: Locked  •  Green: Open", style = MaterialTheme.typography.labelSmall, color = AshGray)
    }
}

@Composable
fun PauseCloudSaveModal(
    state: GameSessionUiState,
    settings: GameSettings,
    onSaveSlot: (String, String) -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onResume: () -> Unit,
    onQuitToMenu: () -> Unit
) {
    var showSettings by remember { mutableStateOf(false) }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { showSettings = false }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onResume,
        containerColor = CryptStone,
        title = { Text("Investigation Paused", style = MaterialTheme.typography.headlineMedium, color = ParchmentBone) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(state.levelTitle, style = MaterialTheme.typography.titleMedium, color = CandleAmber)
                Text("Save progress to Cloud Firestore:", style = MaterialTheme.typography.bodyMedium, color = AshGray)

                val slots = listOf(
                    "slot_1" to "Slot 1 — ${state.levelTitle.substringAfter(": ")}",
                    "slot_2" to "Slot 2 — ${state.levelTitle.substringAfter(": ")}",
                    "slot_3" to "Slot 3 — ${state.levelTitle.substringAfter(": ")}"
                )
                slots.forEach { (slotId, label) ->
                    OutlinedButton(
                        onClick = { onSaveSlot(slotId, label) },
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().testTag("save_${slotId}_button")
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = TarnishedBrass, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.CloudUpload, null, tint = TarnishedBrass, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save to ${slotId.replace("_", " ").uppercase()}", color = ParchmentBone)
                    }
                }

                if (state.saveStatusMessage != null) {
                    Text(state.saveStatusMessage, style = MaterialTheme.typography.bodyMedium, color = EmeraldPhosphor)
                }

                OutlinedButton(
                    onClick = { showSettings = true },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Settings, null, tint = AshGray, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Settings", color = ParchmentBone)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onResume,
                colors = ButtonDefaults.buttonColors(containerColor = TarnishedBrass, contentColor = ObsidianVoid),
                modifier = Modifier.testTag("resume_game_button")
            ) {
                Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("RESUME")
            }
        },
        dismissButton = {
            TextButton(onClick = onQuitToMenu) {
                Text("MAIN MENU", color = BloodPulse)
            }
        }
    )
}

@Composable
fun CaughtGameOverOverlay(
    onRetry: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid.copy(alpha = 0.94f)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_shadow_entity),
            contentDescription = "The Shadow Creature",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.45f
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DriedCrimson.copy(alpha = 0.32f))
        )
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "CONSUMED BY THE SHADOW",
                style = MaterialTheme.typography.displayMedium,
                color = BloodPulse,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Your light failed and the mansion claimed another soul. Your items and unlocked doors remain intact.",
                style = MaterialTheme.typography.bodyLarge,
                color = ParchmentBone,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = BloodPulse, contentColor = ParchmentBone),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("retry_checkpoint_button")
            ) {
                Text("AWAKEN AT CHECKPOINT", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onMainMenu,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("RETURN TO MENU", color = ParchmentBone)
            }
        }
    }
}
