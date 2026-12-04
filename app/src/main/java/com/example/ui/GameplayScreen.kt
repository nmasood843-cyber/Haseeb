package com.example.ui

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.GameSettings
import com.example.game.engine.HorrorGLRenderer
import com.example.game.state.GameSessionUiState
import com.example.ui.theme.AshGray
import com.example.ui.theme.BloodPulse
import com.example.ui.theme.CandleAmber
import com.example.ui.theme.CryptBorder
import com.example.ui.theme.CryptStone
import com.example.ui.theme.EmeraldPhosphor
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentBone
import com.example.ui.theme.SpectralCyan
import com.example.ui.theme.TarnishedBrass
import kotlin.math.sqrt

@Composable
fun GameplayScreen(
    state: GameSessionUiState,
    settings: GameSettings,
    renderer: HorrorGLRenderer,
    onJoystickMove: (Float, Float) -> Unit,
    onCameraLook: (Float, Float) -> Unit,
    onToggleRun: (Boolean) -> Unit,
    onToggleFlashlight: () -> Unit,
    onInteract: () -> Unit,
    onToggleInventory: (Boolean) -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onUseItem: (String) -> Unit,
    onOpenNote: (String) -> Unit,
    onDismissNote: () -> Unit,
    onKeypadDigit: (String) -> Unit,
    onKeypadBackspace: () -> Unit,
    onKeypadSubmit: () -> Unit,
    onKeypadClose: () -> Unit,
    onSaveSlot: (String, String) -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onRetryCaught: () -> Unit,
    onQuitToMenu: () -> Unit
) {
    val context = LocalContext.current

    BackHandler {
        when {
            state.activeNote != null -> onDismissNote()
            state.showKeypadModal -> onKeypadClose()
            state.showInventoryModal -> onToggleInventory(false)
            else -> onTogglePause(!state.showPauseModal)
        }
    }

    val glSurfaceView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(3)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(glSurfaceView) {
        glSurfaceView.onResume()
        onDispose {
            glSurfaceView.onPause()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(ObsidianVoid)) {
        // 3D OpenGL ES 3.0 Surface
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier.fillMaxSize()
        )

        // Full-screen Camera Swipe Look Layer (under HUD buttons/joystick)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onCameraLook(dragAmount.x, dragAmount.y)
                    }
                }
        )

        // Atmospheric Horror Vignette + Threat / Jumpscare Pulse
        val threatAlpha = (state.threatLevel * 0.45f + state.jumpscareFlash * 0.65f).coerceIn(0f, 0.85f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            if (threatAlpha > 0.15f) BloodPulse.copy(alpha = threatAlpha * 0.45f) else ObsidianVoid.copy(alpha = 0.25f),
                            ObsidianVoid.copy(alpha = 0.72f)
                        ),
                        radius = 1150f
                    )
                )
        )

        // Precision Center Crosshair
        Box(
            modifier = Modifier
                .size(if (state.promptId != null) 10.dp else 5.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(if (state.promptId != null) CandleAmber else ParchmentBone.copy(alpha = 0.55f))
        )

        // Context Interactable Prompt Pill
        if (state.promptLabel != null) {
            Surface(
                color = CryptStone.copy(alpha = 0.88f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 68.dp)
                    .border(1.dp, TarnishedBrass, RoundedCornerShape(20.dp))
                    .clickable { onInteract() }
            ) {
                Text(
                    text = state.promptLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = CandleAmber,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        // HUD Overlay with Safe Areas
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(14.dp)
        ) {
            // Top HUD Row: Objective & Meters
            Row(
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    color = CryptStone.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .widthIn(max = 260.dp)
                        .border(1.dp, CryptBorder, RoundedCornerShape(10.dp))
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = state.levelTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = CandleAmber
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = state.missionObjective,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ParchmentBone
                        )
                        if (state.threatLevel > 0.15f) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (state.threatLevel > 0.6f) "DANGER: SHADOW APPROACHING" else "PRESENCE NEARBY",
                                style = MaterialTheme.typography.labelSmall,
                                color = BloodPulse
                            )
                        }
                    }
                }

                // Battery, Sanity & Pause Cluster
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = CryptStone.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.border(1.dp, CryptBorder, RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp).width(112.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.BatteryChargingFull, null, tint = EmeraldPhosphor, modifier = Modifier.size(14.dp))
                                Text("${state.flashlightBattery.toInt()}%", style = MaterialTheme.typography.labelSmall, color = ParchmentBone)
                            }
                            LinearProgressIndicator(
                                progress = { (state.flashlightBattery / 100f).coerceIn(0f, 1f) },
                                color = if (state.flashlightBattery < 25f) BloodPulse else EmeraldPhosphor,
                                trackColor = ObsidianVoid,
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("SANITY", style = MaterialTheme.typography.labelSmall, color = SpectralCyan)
                                Text("${state.sanity.toInt()}%", style = MaterialTheme.typography.labelSmall, color = ParchmentBone)
                            }
                            LinearProgressIndicator(
                                progress = { (state.sanity / 100f).coerceIn(0f, 1f) },
                                color = if (state.sanity < 35f) BloodPulse else SpectralCyan,
                                trackColor = ObsidianVoid,
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
                            )
                        }
                    }

                    Surface(
                        color = CryptStone.copy(alpha = 0.84f),
                        shape = CircleShape,
                        modifier = Modifier.border(1.dp, CryptBorder, CircleShape)
                    ) {
                        IconButton(
                            onClick = { onTogglePause(true) },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("pause_button")
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = "Pause Game", tint = ParchmentBone)
                        }
                    }
                }
            }

            // Atmospheric Story Banner Toast
            if (state.bannerMessage != null) {
                Surface(
                    color = ObsidianVoid.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 98.dp)
                        .widthIn(max = 380.dp)
                        .border(1.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = state.bannerMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ParchmentBone,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }

            // Bottom-Left: Virtual Movement Joystick
            VirtualJoystick(
                onMove = onJoystickMove,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 8.dp, start = 4.dp)
                    .testTag("movement_joystick")
            )

            // Bottom-Right: Action Buttons (Run, Flashlight, Interact, Inventory)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 8.dp, end = 4.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HudCircleButton(
                        icon = Icons.Default.Backpack,
                        label = "BAG (${state.inventoryItems.size + state.discoveredNotes.size})",
                        active = state.showInventoryModal,
                        accentColor = SpectralCyan,
                        testTag = "inventory_button",
                        onClick = { onToggleInventory(true) }
                    )
                    HudCircleButton(
                        icon = if (state.flashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                        label = "LIGHT",
                        active = state.flashlightOn,
                        accentColor = CandleAmber,
                        testTag = "flashlight_button",
                        onClick = onToggleFlashlight
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HudCircleButton(
                        icon = Icons.AutoMirrored.Filled.DirectionsRun,
                        label = if (state.isRunning) "RUN ON" else "RUN",
                        active = state.isRunning,
                        accentColor = BloodPulse,
                        testTag = "run_button",
                        onClick = { onToggleRun(!state.isRunning) }
                    )
                    HudCircleButton(
                        icon = Icons.Default.TouchApp,
                        label = "USE",
                        active = state.promptId != null,
                        accentColor = TarnishedBrass,
                        testTag = "interact_button",
                        sizeDp = 68,
                        onClick = onInteract
                    )
                }
            }
        }
    }

    // Active Modals
    if (state.activeNote != null) {
        NoteReaderDialog(note = state.activeNote, onDismiss = onDismissNote)
    }
    if (state.showKeypadModal) {
        KeypadPuzzleDialog(
            input = state.keypadInput,
            error = state.keypadError,
            onDigit = onKeypadDigit,
            onBackspace = onKeypadBackspace,
            onSubmit = onKeypadSubmit,
            onDismiss = onKeypadClose
        )
    }
    if (state.showInventoryModal) {
        InventoryJournalModal(
            state = state,
            onUseItem = onUseItem,
            onOpenNote = onOpenNote,
            onDismiss = { onToggleInventory(false) }
        )
    }
    if (state.showPauseModal) {
        PauseCloudSaveModal(
            state = state,
            settings = settings,
            onSaveSlot = onSaveSlot,
            onUpdateSettings = onUpdateSettings,
            onResume = { onTogglePause(false) },
            onQuitToMenu = onQuitToMenu
        )
    }
    if (state.isCaughtGameOver) {
        CaughtGameOverOverlay(
            onRetry = onRetryCaught,
            onMainMenu = onQuitToMenu
        )
    }
}

@Composable
private fun VirtualJoystick(
    onMove: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 110f

    Box(
        modifier = modifier
            .size(136.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val next = knobOffset + dragAmount
                    val len = sqrt(next.x * next.x + next.y * next.y)
                    val clamped = if (len > maxRadiusPx) {
                        Offset(next.x / len * maxRadiusPx, next.y / len * maxRadiusPx)
                    } else next
                    knobOffset = clamped
                    // Screen Y down is negative forward; invert Y so pushing up moves forward
                    onMove(clamped.x / maxRadiusPx, -clamped.y / maxRadiusPx)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = CryptStone.copy(alpha = 0.52f),
                radius = size.minDimension * 0.46f,
                center = center
            )
            drawCircle(
                color = TarnishedBrass.copy(alpha = 0.45f),
                radius = size.minDimension * 0.46f,
                center = center,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f)
            )
            drawCircle(
                color = CandleAmber.copy(alpha = 0.88f),
                radius = 30f,
                center = center + knobOffset
            )
        }
    }
}

@Composable
private fun HudCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    accentColor: Color,
    testTag: String,
    sizeDp: Int = 58,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            color = if (active) accentColor.copy(alpha = 0.28f) else CryptStone.copy(alpha = 0.80f),
            shape = CircleShape,
            modifier = Modifier
                .size(sizeDp.dp)
                .border(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) accentColor else CryptBorder,
                    shape = CircleShape
                )
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) accentColor else ParchmentBone,
                    modifier = Modifier.size((sizeDp * 0.45f).dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) accentColor else AshGray
        )
    }
}
