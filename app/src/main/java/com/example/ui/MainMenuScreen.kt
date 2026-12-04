package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.EndingType
import com.example.data.GameSettings
import com.example.data.SaveSlot
import com.example.data.UnlockedEnding
import com.example.game.state.UiState
import com.example.game.world.GameCatalog
import com.example.ui.theme.AshGray
import com.example.ui.theme.BloodPulse
import com.example.ui.theme.CandleAmber
import com.example.ui.theme.CryptBorder
import com.example.ui.theme.CryptStone
import com.example.ui.theme.CryptStoneElevated
import com.example.ui.theme.EmeraldPhosphor
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentBone
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.TarnishedBrass
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.text.SimpleDateFormat
import java.util.Locale

private enum class MenuModal {
    NONE, LOAD_SAVES, CHAPTERS, ENDINGS, SETTINGS
}

@Composable
fun MainMenuScreen(
    saveSlotsState: UiState<List<SaveSlot>>,
    endingsState: UiState<List<UnlockedEnding>>,
    settings: GameSettings,
    onStartNewGame: (Int) -> Unit,
    onLoadSaveSlot: (SaveSlot) -> Unit,
    onDeleteSaveSlot: (String) -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val userEmail = Firebase.auth.currentUser?.email ?: "Investigator"
    var activeModal by remember { mutableStateOf(MenuModal.NONE) }

    val latestAutosave = (saveSlotsState as? UiState.Success)?.data?.firstOrNull()

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        Image(
            painter = painterResource(id = R.drawable.img_mansion_backdrop),
            contentDescription = "Abandoned gothic mansion at midnight",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianVoid.copy(alpha = 0.72f),
                            ObsidianVoid.copy(alpha = 0.50f),
                            ObsidianVoid.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Account Bar
            Row(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "INVESTIGATOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = TarnishedBrass
                    )
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentBone,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { performSignOut(credentialManager, scope) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign Out",
                        tint = AshGray
                    )
                }
            }

            // Title Header
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "CHAPTER I – V",
                    style = MaterialTheme.typography.labelLarge,
                    color = CandleAmber
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "THE DARK SECRET",
                    style = MaterialTheme.typography.displayLarge,
                    color = ParchmentBone
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Every locked door hides a vanished soul.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshGray
                )
            }

            // Menu Action Stack
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (latestAutosave != null) {
                    Button(
                        onClick = { onLoadSaveSlot(latestAutosave) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TarnishedBrass,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("continue_game_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("CONTINUE", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${latestAutosave.slotName} • Lvl ${latestAutosave.levelIndex}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }

                Button(
                    onClick = { onStartNewGame(1) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (latestAutosave == null) TarnishedBrass else CryptStoneElevated,
                        contentColor = if (latestAutosave == null) ObsidianVoid else ParchmentBone
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("new_game_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("NEW INVESTIGATION", style = MaterialTheme.typography.titleMedium)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { activeModal = MenuModal.LOAD_SAVES },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("load_saves_button")
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = CandleAmber, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SAVES", color = ParchmentBone)
                    }
                    OutlinedButton(
                        onClick = { activeModal = MenuModal.CHAPTERS },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("chapters_button")
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, tint = SpectralCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("CHAPTERS", color = ParchmentBone)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { activeModal = MenuModal.ENDINGS },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("endings_button")
                    ) {
                        Icon(Icons.Default.AutoStories, contentDescription = null, tint = BloodPulse, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ENDINGS", color = ParchmentBone)
                    }
                    OutlinedButton(
                        onClick = { activeModal = MenuModal.SETTINGS },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = AshGray, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SETTINGS", color = ParchmentBone)
                    }
                }
            }
        }
    }

    when (activeModal) {
        MenuModal.LOAD_SAVES -> CloudSavesDialog(
            saveSlotsState = saveSlotsState,
            onLoad = { slot ->
                activeModal = MenuModal.NONE
                onLoadSaveSlot(slot)
            },
            onDelete = onDeleteSaveSlot,
            onDismiss = { activeModal = MenuModal.NONE }
        )
        MenuModal.CHAPTERS -> ChaptersDialog(
            onSelectLevel = { lvl ->
                activeModal = MenuModal.NONE
                onStartNewGame(lvl)
            },
            onDismiss = { activeModal = MenuModal.NONE }
        )
        MenuModal.ENDINGS -> EndingsArchiveDialog(
            endingsState = endingsState,
            onDismiss = { activeModal = MenuModal.NONE }
        )
        MenuModal.SETTINGS -> SettingsDialog(
            settings = settings,
            onUpdateSettings = onUpdateSettings,
            onDismiss = { activeModal = MenuModal.NONE }
        )
        MenuModal.NONE -> Unit
    }
}

@Composable
private fun CloudSavesDialog(
    saveSlotsState: UiState<List<SaveSlot>>,
    onLoad: (SaveSlot) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CryptStone,
        title = { Text("Cloud Save Slots", style = MaterialTheme.typography.headlineMedium, color = ParchmentBone) },
        text = {
            when (saveSlotsState) {
                is UiState.Loading -> Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                    CircularProgressIndicator(color = TarnishedBrass)
                }
                is UiState.Error -> Text(saveSlotsState.message, color = BloodPulse)
                is UiState.Success -> {
                    if (saveSlotsState.data.isEmpty()) {
                        Text(
                            "No cloud saves yet. Start a New Investigation and save anytime from the pause menu.",
                            color = AshGray,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.height(290.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(saveSlotsState.data, key = { it.id }) { slot ->
                                val timeText = slot.updatedAt?.toDate()?.let { formatter.format(it) } ?: "Syncing..."
                                Surface(
                                    color = CryptStoneElevated,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, CryptBorder, RoundedCornerShape(10.dp))
                                        .clickable { onLoad(slot) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(slot.slotName, style = MaterialTheme.typography.titleMedium, color = CandleAmber)
                                            Text(slot.missionTitle, style = MaterialTheme.typography.bodyMedium, color = ParchmentBone)
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text(timeText, style = MaterialTheme.typography.labelSmall, color = AshGray)
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.BatteryChargingFull, null, tint = EmeraldPhosphor, modifier = Modifier.size(13.dp))
                                                    Text("${slot.flashlightBattery.toInt()}%", style = MaterialTheme.typography.labelSmall, color = EmeraldPhosphor)
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDelete(slot.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete Save", tint = BloodPulse)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CLOSE", color = TarnishedBrass) }
        }
    )
}

@Composable
private fun ChaptersDialog(
    onSelectLevel: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CryptStone,
        title = { Text("Select Mission Chapter", style = MaterialTheme.typography.headlineMedium, color = ParchmentBone) },
        text = {
            LazyColumn(
                modifier = Modifier.height(320.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items((1..5).toList()) { lvl ->
                    Surface(
                        color = CryptStoneElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CryptBorder, RoundedCornerShape(10.dp))
                            .clickable { onSelectLevel(lvl) }
                            .testTag("chapter_${lvl}_card")
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(GameCatalog.levelTitle(lvl), style = MaterialTheme.typography.titleMedium, color = CandleAmber)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(GameCatalog.missionSummary(lvl), style = MaterialTheme.typography.bodyMedium, color = AshGray)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = TarnishedBrass) }
        }
    )
}

@Composable
private fun EndingsArchiveDialog(
    endingsState: UiState<List<UnlockedEnding>>,
    onDismiss: () -> Unit
) {
    val unlockedSet = (endingsState as? UiState.Success)?.data?.map { it.endingType }?.toSet() ?: emptySet()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CryptStone,
        title = { Text("Endings Archive", style = MaterialTheme.typography.headlineMedium, color = ParchmentBone) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                EndingType.entries.forEach { ending ->
                    val unlocked = ending.name in unlockedSet
                    Surface(
                        color = CryptStoneElevated,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (unlocked) TarnishedBrass else CryptBorder, RoundedCornerShape(10.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Default.Verified else Icons.Default.Lock,
                                contentDescription = null,
                                tint = if (unlocked) CandleAmber else AshGray
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (unlocked) ending.title else "Undiscovered Fate",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (unlocked) ParchmentBone else AshGray
                                )
                                Text(
                                    text = if (unlocked) ending.subtitle else "Reach the Inner Sanctum and make your choice.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = AshGray
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CLOSE", color = TarnishedBrass) }
        }
    )
}

@Composable
fun SettingsDialog(
    settings: GameSettings,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CryptStone,
        title = { Text("Game Settings", style = MaterialTheme.typography.headlineMedium, color = ParchmentBone) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SettingSlider("Look Sensitivity", settings.lookSensitivity, 0.4f..2.2f) { v ->
                    onUpdateSettings { it.copy(lookSensitivity = v) }
                }
                SettingSlider("Master Volume", settings.masterVolume, 0f..1f) { v ->
                    onUpdateSettings { it.copy(masterVolume = v) }
                }
                SettingSlider("Ambient Music", settings.musicVolume, 0f..1f) { v ->
                    onUpdateSettings { it.copy(musicVolume = v) }
                }
                SettingSlider("Sound Effects", settings.sfxVolume, 0f..1f) { v ->
                    onUpdateSettings { it.copy(sfxVolume = v) }
                }
                SettingSlider("Gamma / Brightness", settings.brightness, 0.2f..1.0f) { v ->
                    onUpdateSettings { it.copy(brightness = v) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Invert Vertical Look", color = ParchmentBone, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = settings.invertY, onCheckedChange = { c -> onUpdateSettings { it.copy(invertY = c) } })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Horror Haptic Pulses", color = ParchmentBone, style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = settings.hapticsEnabled, onCheckedChange = { c -> onUpdateSettings { it.copy(hapticsEnabled = c) } })
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("DONE", color = TarnishedBrass) }
        }
    )
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = ParchmentBone)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TarnishedBrass)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = CandleAmber,
                activeTrackColor = TarnishedBrass,
                inactiveTrackColor = CryptBorder
            )
        )
    }
}
