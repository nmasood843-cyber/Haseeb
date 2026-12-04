package com.example.game.state

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EndingType
import com.example.data.GameSaveRepository
import com.example.data.GameSettings
import com.example.data.MoralChoice
import com.example.data.SaveSlot
import com.example.data.SettingsRepository
import com.example.data.UnlockedEnding
import com.example.game.audio.HorrorAudioEngine
import com.example.game.engine.EngineFrameSnapshot
import com.example.game.engine.HorrorGLRenderer
import com.example.game.world.GameCatalog
import com.example.game.world.InteractableKind
import com.example.game.world.LevelMap
import com.example.game.world.LoreNoteEntry
import com.example.game.world.MansionLevelBuilder
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.sqrt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppScreen {
    MAIN_MENU,
    GAMEPLAY,
    ENDING
}

data class GameSessionUiState(
    val activeScreen: AppScreen = AppScreen.MAIN_MENU,
    val levelIndex: Int = 1,
    val levelTitle: String = GameCatalog.levelTitle(1),
    val missionObjective: String = GameCatalog.missionSummary(1),
    val playerX: Float = 0f,
    val playerZ: Float = 8.5f,
    val playerYaw: Float = 0f,
    val flashlightOn: Boolean = true,
    val flashlightBattery: Float = 100f,
    val sanity: Float = 100f,
    val threatLevel: Float = 0f,
    val isRunning: Boolean = false,
    val inventoryItems: List<String> = emptyList(),
    val discoveredNotes: List<String> = emptyList(),
    val solvedPuzzles: List<String> = emptyList(),
    val unlockedDoors: List<String> = emptyList(),
    val sigilProgress: List<String> = emptyList(),
    val activeValves: Set<String> = emptySet(),
    val activeGenerators: Set<String> = emptySet(),
    val promptLabel: String? = null,
    val promptId: String? = null,
    val promptIsDoor: Boolean = false,
    val bannerMessage: String? = null,
    val activeNote: LoreNoteEntry? = null,
    val showInventoryModal: Boolean = false,
    val showPauseModal: Boolean = false,
    val showKeypadModal: Boolean = false,
    val keypadInput: String = "",
    val keypadError: String? = null,
    val jumpscareFlash: Float = 0f,
    val isCaughtGameOver: Boolean = false,
    val achievedEnding: EndingType? = null,
    val playTimeSeconds: Long = 0L,
    val deathsCount: Long = 0L,
    val saveStatusMessage: String? = null,
    val isSaving: Boolean = false
)

class GameViewModel(
    private val saveRepository: GameSaveRepository,
    private val settingsRepository: SettingsRepository,
    private val currentUserId: String,
    appContext: Context
) : ViewModel() {

    private val audioEngine = HorrorAudioEngine(appContext)
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val mgr = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        mgr?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    val saveSlotsState: StateFlow<UiState<List<SaveSlot>>> = saveRepository.observeSaveSlots(currentUserId)
        .map<List<SaveSlot>, UiState<List<SaveSlot>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("GameVM", "Error observing save slots", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load cloud saves"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val endingsState: StateFlow<UiState<List<UnlockedEnding>>> = saveRepository.observeEndings(currentUserId)
        .map<List<UnlockedEnding>, UiState<List<UnlockedEnding>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w("GameVM", "Error observing endings", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load endings"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val settings: StateFlow<GameSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    private val _uiState = MutableStateFlow(GameSessionUiState())
    val uiState: StateFlow<GameSessionUiState> = _uiState.asStateFlow()

    private var currentLevelMap: LevelMap = MansionLevelBuilder.buildLevel(1)
    private val collectedInteractables: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    private val activatedObjects: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
    private val triggeredZones: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    private var stepTimer = 0f
    private var playTimeAccum = 0f
    private var bannerClearTimer = 0f
    private var lastHurtCooldown = 0f
    private var currentPitch = 0f

    val renderer: HorrorGLRenderer = HorrorGLRenderer { snapshot ->
        handleEngineFrame(snapshot)
    }

    init {
        viewModelScope.launch {
            settings.collect { s ->
                audioEngine.masterVolume = s.masterVolume
                audioEngine.musicVolume = s.musicVolume
                audioEngine.sfxVolume = s.sfxVolume
                renderer.brightnessSetting = s.brightness
                renderer.lookSensitivity = s.lookSensitivity
                renderer.invertY = s.invertY
            }
        }
    }

    fun startNewGame(startLevel: Int = 1) {
        val levelIdx = startLevel.coerceIn(1, 5)
        val map = MansionLevelBuilder.buildLevel(levelIdx)
        currentLevelMap = map
        collectedInteractables.clear()
        activatedObjects.clear()
        triggeredZones.clear()

        // Grant prerequisite items if launching directly into a later chapter
        val startingItems = when (levelIdx) {
            1 -> emptyList()
            2 -> listOf("brass_key", "battery_cell")
            3 -> listOf("brass_key", "silver_emblem", "battery_cell_2")
            4 -> listOf("brass_key", "silver_emblem", "cellar_key", "blood_vial")
            5 -> listOf("brass_key", "silver_emblem", "cellar_key", "blood_vial", "containment_keycard", "ritual_tome")
            else -> emptyList()
        }

        _uiState.value = GameSessionUiState(
            activeScreen = AppScreen.GAMEPLAY,
            levelIndex = levelIdx,
            levelTitle = GameCatalog.levelTitle(levelIdx),
            missionObjective = GameCatalog.missionSummary(levelIdx),
            playerX = map.spawnX,
            playerZ = map.spawnZ,
            playerYaw = map.spawnYaw,
            flashlightOn = true,
            flashlightBattery = 100f,
            sanity = 100f,
            inventoryItems = startingItems,
            bannerMessage = "${map.title} — ${map.subtitle}"
        )
        bannerClearTimer = 4.5f
        syncRendererState()
        renderer.loadLevel(map, map.spawnX, map.spawnZ, map.spawnYaw, 0f)
        renderer.isPaused = false
        audioEngine.startAmbientMusic()
    }

    fun loadSaveSlot(slot: SaveSlot) {
        val levelIdx = slot.levelIndex.toInt().coerceIn(1, 5)
        val map = MansionLevelBuilder.buildLevel(levelIdx)
        currentLevelMap = map
        collectedInteractables.clear()
        activatedObjects.clear()
        triggeredZones.clear()

        // Mark already picked-up items/notes as collected on this map
        map.interactables.forEach { item ->
            if (item.kind == InteractableKind.ITEM_PICKUP && item.payloadId in slot.inventoryItems) {
                collectedInteractables.add(item.id)
            }
            if (item.kind == InteractableKind.LORE_NOTE && item.payloadId in slot.discoveredNotes) {
                collectedInteractables.add(item.id)
            }
        }

        _uiState.value = GameSessionUiState(
            activeScreen = AppScreen.GAMEPLAY,
            levelIndex = levelIdx,
            levelTitle = GameCatalog.levelTitle(levelIdx),
            missionObjective = GameCatalog.missionSummary(levelIdx),
            playerX = slot.playerX.toFloat(),
            playerZ = slot.playerZ.toFloat(),
            playerYaw = slot.playerYaw.toFloat(),
            flashlightOn = true,
            flashlightBattery = slot.flashlightBattery.toFloat(),
            sanity = slot.sanity.toFloat(),
            inventoryItems = slot.inventoryItems,
            discoveredNotes = slot.discoveredNotes,
            solvedPuzzles = slot.solvedPuzzles,
            unlockedDoors = slot.unlockedDoors,
            playTimeSeconds = slot.playTimeSeconds,
            deathsCount = slot.deathsCount,
            bannerMessage = "Loaded: ${slot.slotName}"
        )
        bannerClearTimer = 3.5f
        syncRendererState()
        renderer.loadLevel(
            map,
            slot.playerX.toFloat(),
            slot.playerZ.toFloat(),
            slot.playerYaw.toFloat(),
            slot.playerPitch.toFloat()
        )
        renderer.isPaused = false
        audioEngine.startAmbientMusic()
    }

    fun saveGameToCloud(slotId: String, slotName: String) {
        val s = _uiState.value
        if (s.isSaving) return
        _uiState.update { it.copy(isSaving = true, saveStatusMessage = null) }
        val payload = SaveSlot(
            id = slotId,
            userId = currentUserId,
            slotName = slotName,
            levelIndex = s.levelIndex.toLong(),
            missionTitle = s.levelTitle,
            playerX = s.playerX.toDouble(),
            playerY = 1.7,
            playerZ = s.playerZ.toDouble(),
            playerYaw = s.playerYaw.toDouble(),
            playerPitch = currentPitch.toDouble(),
            flashlightBattery = s.flashlightBattery.toDouble(),
            sanity = s.sanity.toDouble(),
            inventoryItems = s.inventoryItems,
            discoveredNotes = s.discoveredNotes,
            solvedPuzzles = s.solvedPuzzles,
            unlockedDoors = s.unlockedDoors,
            moralChoice = MoralChoice.UNDECIDED.name,
            playTimeSeconds = s.playTimeSeconds,
            deathsCount = s.deathsCount
        )
        viewModelScope.launch {
            val result = saveRepository.saveToSlot(currentUserId, slotId, payload)
            _uiState.update { state ->
                state.copy(
                    isSaving = false,
                    saveStatusMessage = if (result.isSuccess) {
                        "Progress saved to cloud ($slotName)."
                    } else {
                        result.exceptionOrNull()?.localizedMessage ?: "Cloud save failed."
                    }
                )
            }
        }
    }

    fun deleteSaveSlot(slotId: String) {
        viewModelScope.launch {
            saveRepository.deleteSaveSlot(currentUserId, slotId)
        }
    }

    fun toggleFlashlight() {
        audioEngine.playFlashlightClick()
        _uiState.update { s ->
            val next = if (s.flashlightBattery <= 0.5f) false else !s.flashlightOn
            renderer.flashlightOn = next
            s.copy(flashlightOn = next)
        }
    }

    fun setRunning(running: Boolean) {
        renderer.isRunning = running
        _uiState.update { it.copy(isRunning = running) }
    }

    fun updateJoystick(x: Float, y: Float) {
        renderer.moveJoyX = x.coerceIn(-1f, 1f)
        renderer.moveJoyY = y.coerceIn(-1f, 1f)
    }

    fun addCameraLook(dx: Float, dy: Float) {
        renderer.addLookDelta(dx, dy)
    }

    fun toggleInventory(open: Boolean) {
        renderer.isPaused = open || _uiState.value.showPauseModal || _uiState.value.activeNote != null || _uiState.value.showKeypadModal
        _uiState.update { it.copy(showInventoryModal = open) }
    }

    fun togglePause(open: Boolean) {
        renderer.isPaused = open || _uiState.value.showInventoryModal || _uiState.value.activeNote != null || _uiState.value.showKeypadModal
        _uiState.update { it.copy(showPauseModal = open, saveStatusMessage = null) }
    }

    fun dismissNote() {
        _uiState.update { s ->
            val next = s.copy(activeNote = null)
            renderer.isPaused = next.showPauseModal || next.showInventoryModal || next.showKeypadModal
            next
        }
    }

    fun openNoteFromJournal(noteId: String) {
        val note = GameCatalog.notes[noteId] ?: return
        audioEngine.playPaperRustle()
        _uiState.update { it.copy(activeNote = note, showInventoryModal = false) }
        renderer.isPaused = true
    }

    fun useInventoryItem(itemId: String) {
        val entry = GameCatalog.items[itemId] ?: return
        if (!entry.usable) return
        if (itemId.startsWith("battery_cell")) {
            val charge = if (itemId == "battery_cell_4") 55f else 45f
            _uiState.update { s ->
                val updatedInv = s.inventoryItems.toMutableList().apply { remove(itemId) }
                val newBat = (s.flashlightBattery + charge).coerceAtMost(100f)
                renderer.flashlightBattery = newBat
                s.copy(
                    inventoryItems = updatedInv,
                    flashlightBattery = newBat,
                    bannerMessage = "Inserted ${entry.name}. Battery at ${newBat.toInt()}%."
                )
            }
            bannerClearTimer = 3.0f
            audioEngine.playMechanism()
        }
    }

    fun interactWithTarget() {
        val s = _uiState.value
        val id = s.promptId ?: return
        if (s.promptIsDoor) {
            handleDoorInteraction(id)
        } else {
            handleInteractableObject(id)
        }
    }

    fun pressKeypadDigit(digit: String) {
        _uiState.update { s ->
            if (s.keypadInput.length >= 4) s else s.copy(keypadInput = s.keypadInput + digit, keypadError = null)
        }
        audioEngine.playFlashlightClick()
    }

    fun backspaceKeypad() {
        _uiState.update { s ->
            s.copy(keypadInput = s.keypadInput.dropLast(1), keypadError = null)
        }
    }

    fun submitKeypadCode() {
        val s = _uiState.value
        val door = currentLevelMap.doors.firstOrNull { it.requiredKeypadCode != null } ?: return
        if (s.keypadInput == door.requiredKeypadCode) {
            audioEngine.playDoorCreak()
            _uiState.update {
                it.copy(
                    showKeypadModal = false,
                    keypadInput = "",
                    keypadError = null,
                    unlockedDoors = (it.unlockedDoors + door.id).distinct(),
                    bannerMessage = "Lock disengaged! Step through to ascend."
                )
            }
            bannerClearTimer = 3.5f
            syncRendererState()
            renderer.isPaused = false
            door.nextLevelIndex?.let { nextLvl ->
                advanceToLevel(nextLvl)
            }
        } else {
            audioEngine.playDoorLocked()
            _uiState.update { it.copy(keypadInput = "", keypadError = "Invalid code. Check the Study Ledger.") }
        }
    }

    fun closeKeypad() {
        _uiState.update { it.copy(showKeypadModal = false, keypadInput = "", keypadError = null) }
        renderer.isPaused = false
    }

    fun retryAfterCaught() {
        val map = currentLevelMap
        _uiState.update {
            it.copy(
                isCaughtGameOver = false,
                sanity = 85f,
                flashlightBattery = maxOf(it.flashlightBattery, 55f),
                playerX = map.spawnX,
                playerZ = map.spawnZ,
                bannerMessage = "You wake gasping back at the entrance..."
            )
        }
        bannerClearTimer = 3.5f
        renderer.flashlightBattery = _uiState.value.flashlightBattery
        renderer.loadLevel(map, map.spawnX, map.spawnZ, map.spawnYaw, 0f)
        renderer.isPaused = false
    }

    fun returnToMainMenu() {
        renderer.isPaused = true
        audioEngine.stopAmbientMusic()
        _uiState.update { it.copy(activeScreen = AppScreen.MAIN_MENU, showPauseModal = false, showInventoryModal = false) }
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        viewModelScope.launch { settingsRepository.updateSettings(transform) }
    }

    private fun handleDoorInteraction(doorId: String) {
        val door = currentLevelMap.doors.firstOrNull { it.id == doorId } ?: return
        val s = _uiState.value

        if (door.id in s.unlockedDoors) {
            if (door.nextLevelIndex != null) {
                advanceToLevel(door.nextLevelIndex)
            }
            return
        }

        if (door.requiredKeypadCode != null) {
            _uiState.update { it.copy(showKeypadModal = true, keypadInput = "", keypadError = null) }
            renderer.isPaused = true
            return
        }

        if (door.requiredItemId != null && door.requiredItemId !in s.inventoryItems) {
            audioEngine.playDoorLocked()
            val keyName = GameCatalog.items[door.requiredItemId]?.name ?: "a key"
            showBanner("Locked. Requires $keyName.")
            return
        }

        if (door.requiredPuzzleId != null && door.requiredPuzzleId !in s.solvedPuzzles) {
            audioEngine.playDoorLocked()
            val hint = when (door.requiredPuzzleId) {
                "l2_sigil_sequence" -> "Sealed by 3 sigils. Activate Moon → Eye → Key."
                "l3_crypt_valves" -> "Hydraulic seal active. Turn both North & South valves."
                "l4_power_grid" -> "No power. Engage all 3 lab generators first."
                else -> "Sealed by an ancient mechanism."
            }
            showBanner(hint)
            return
        }

        // Unlock & swing open!
        audioEngine.playDoorCreak()
        _uiState.update {
            it.copy(
                unlockedDoors = (it.unlockedDoors + door.id).distinct(),
                bannerMessage = "Unlocked ${door.label}."
            )
        }
        bannerClearTimer = 3.0f
        syncRendererState()

        if (door.nextLevelIndex != null) {
            advanceToLevel(door.nextLevelIndex)
        }
    }

    private fun handleInteractableObject(objId: String) {
        val obj = currentLevelMap.interactables.firstOrNull { it.id == objId } ?: return
        when (obj.kind) {
            InteractableKind.ITEM_PICKUP -> {
                collectedInteractables.add(obj.id)
                audioEngine.playPickup()
                val itemEntry = GameCatalog.items[obj.payloadId]
                _uiState.update { s ->
                    s.copy(
                        inventoryItems = (s.inventoryItems + obj.payloadId).distinct(),
                        bannerMessage = "Collected: ${itemEntry?.name ?: obj.label}"
                    )
                }
                bannerClearTimer = 3.5f
                syncRendererState()
            }
            InteractableKind.LORE_NOTE -> {
                collectedInteractables.add(obj.id)
                audioEngine.playPaperRustle()
                val note = GameCatalog.notes[obj.payloadId]
                _uiState.update { s ->
                    s.copy(
                        discoveredNotes = (s.discoveredNotes + obj.payloadId).distinct(),
                        activeNote = note
                    )
                }
                renderer.isPaused = true
                syncRendererState()
            }
            InteractableKind.SYMBOL_SWITCH -> {
                if ("l2_sigil_sequence" in _uiState.value.solvedPuzzles) return
                val expected = listOf("MOON", "EYE", "KEY")
                val nextSeq = _uiState.value.sigilProgress + obj.payloadId
                if (expected.take(nextSeq.size) == nextSeq) {
                    audioEngine.playMechanism()
                    activatedObjects.add(obj.id)
                    if (nextSeq.size == expected.size) {
                        _uiState.update {
                            it.copy(
                                sigilProgress = nextSeq,
                                solvedPuzzles = (it.solvedPuzzles + "l2_sigil_sequence").distinct(),
                                bannerMessage = "The Master Suite lock clicks open across the hall!"
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                sigilProgress = nextSeq,
                                bannerMessage = "Sigil ${nextSeq.size}/3 aligned (${obj.payloadId})."
                            )
                        }
                    }
                } else {
                    audioEngine.playWhisper()
                    activatedObjects.removeAll { it.startsWith("sigil_") }
                    _uiState.update {
                        it.copy(
                            sigilProgress = emptyList(),
                            bannerMessage = "Wrong sigil order! Sequence reset (Moon → Eye → Key)."
                        )
                    }
                }
                bannerClearTimer = 3.5f
                syncRendererState()
            }
            InteractableKind.CRYPT_VALVE -> {
                if (obj.payloadId in _uiState.value.activeValves) return
                audioEngine.playMechanism()
                activatedObjects.add(obj.id)
                _uiState.update { s ->
                    val nextValves = s.activeValves + obj.payloadId
                    val solved = nextValves.size >= 2
                    s.copy(
                        activeValves = nextValves,
                        solvedPuzzles = if (solved) (s.solvedPuzzles + "l3_crypt_valves").distinct() else s.solvedPuzzles,
                        bannerMessage = if (solved) {
                            "Water drains away! Sub-Lab Steel Bulkhead is unsealed!"
                        } else {
                            "Valve turned (1/2). Find the opposite tunnel valve."
                        }
                    )
                }
                bannerClearTimer = 3.5f
                syncRendererState()
            }
            InteractableKind.LAB_GENERATOR -> {
                if (obj.payloadId in _uiState.value.activeGenerators) return
                audioEngine.playMechanism()
                activatedObjects.add(obj.id)
                _uiState.update { s ->
                    val nextGens = s.activeGenerators + obj.payloadId
                    val solved = nextGens.size >= 3
                    s.copy(
                        activeGenerators = nextGens,
                        solvedPuzzles = if (solved) (s.solvedPuzzles + "l4_power_grid").distinct() else s.solvedPuzzles,
                        bannerMessage = if (solved) {
                            "Containment power restored! Inner Sanctum Lift is active!"
                        } else {
                            "Generator engaged (${nextGens.size}/3)."
                        }
                    )
                }
                bannerClearTimer = 3.5f
                syncRendererState()
            }
            InteractableKind.ALTAR_SEAL -> {
                val inv = _uiState.value.inventoryItems
                if ("ritual_tome" in inv && "blood_vial" in inv) {
                    completeGameWithEnding(EndingType.RITUAL_SEALER)
                } else {
                    audioEngine.playDoorLocked()
                    showBanner("Requires Codex of the Veil and Crimson Containment Vial.")
                }
            }
            InteractableKind.ALTAR_EXPOSE -> {
                val inv = _uiState.value.inventoryItems
                if ("master_ledger" in inv) {
                    completeGameWithEnding(EndingType.TRUTH_SEEKER)
                } else {
                    audioEngine.playDoorLocked()
                    showBanner("Take the Blackwood Master Ledger from the pedestal first!")
                }
            }
            InteractableKind.ESCAPE_GATE -> {
                completeGameWithEnding(EndingType.SOLE_SURVIVOR)
            }
        }
    }

    private fun advanceToLevel(nextLevel: Int) {
        val map = MansionLevelBuilder.buildLevel(nextLevel)
        currentLevelMap = map
        collectedInteractables.clear()
        activatedObjects.clear()
        triggeredZones.clear()

        _uiState.update { s ->
            s.copy(
                levelIndex = nextLevel,
                levelTitle = GameCatalog.levelTitle(nextLevel),
                missionObjective = GameCatalog.missionSummary(nextLevel),
                playerX = map.spawnX,
                playerZ = map.spawnZ,
                playerYaw = map.spawnYaw,
                sigilProgress = emptyList(),
                activeValves = emptySet(),
                activeGenerators = emptySet(),
                bannerMessage = "${map.title} — ${map.subtitle}"
            )
        }
        bannerClearTimer = 4.5f
        syncRendererState()
        renderer.loadLevel(map, map.spawnX, map.spawnZ, map.spawnYaw, 0f)
        // Autosave upon entering a new level
        saveGameToCloud("autosave", "Autosave — ${map.title}")
    }

    private fun completeGameWithEnding(endingType: EndingType) {
        audioEngine.playPickup()
        audioEngine.stopAmbientMusic()
        renderer.isPaused = true
        val s = _uiState.value
        _uiState.update {
            it.copy(
                activeScreen = AppScreen.ENDING,
                achievedEnding = endingType
            )
        }
        viewModelScope.launch {
            saveRepository.recordEnding(
                userId = currentUserId,
                endingType = endingType,
                completionSeconds = s.playTimeSeconds,
                notesCollected = s.discoveredNotes.size
            )
        }
    }

    private fun handleEngineFrame(snap: EngineFrameSnapshot) {
        val s = _uiState.value
        if (s.activeScreen != AppScreen.GAMEPLAY || renderer.isPaused || s.isCaughtGameOver) return

        currentPitch = snap.playerPitch
        val dt = snap.dtSeconds

        // Play time tracking
        playTimeAccum += dt
        val addSec = playTimeAccum.toLong()
        if (addSec >= 1L) playTimeAccum -= addSec

        // Battery drain
        var newBattery = s.flashlightBattery
        var flashOn = s.flashlightOn
        if (flashOn) {
            newBattery = (newBattery - dt * 1.35f).coerceAtLeast(0f)
            if (newBattery <= 0.1f) {
                flashOn = false
                audioEngine.playFlashlightClick()
            }
        }
        renderer.flashlightBattery = newBattery
        renderer.flashlightOn = flashOn

        // Footsteps audio cadence
        if (snap.isMoving) {
            stepTimer += dt
            val interval = if (snap.isSprinting) 0.34f else 0.56f
            if (stepTimer >= interval) {
                stepTimer = 0f
                audioEngine.playFootstep(currentLevelMap.isStoneFootsteps, snap.isSprinting)
            }
        } else {
            stepTimer = 0.28f
        }

        // Stalker threat & sanity drain
        val threat = if (currentLevelMap.stalkerEnabled) {
            (1f - (snap.stalkerDistance / 11.5f)).coerceIn(0f, 1f)
        } else 0f
        audioEngine.threatLevel = threat

        if (lastHurtCooldown > 0f) lastHurtCooldown -= dt
        var newSanity = s.sanity
        var caught = false
        var flashAlpha = (s.jumpscareFlash - dt * 2.2f).coerceAtLeast(0f)

        if (currentLevelMap.stalkerEnabled && snap.stalkerDistance < 1.25f && lastHurtCooldown <= 0f) {
            lastHurtCooldown = 2.5f
            audioEngine.playJumpscare()
            renderer.triggerShake(1.0f)
            vibratePulse(380L)
            flashAlpha = 1.0f
            newSanity = (newSanity - 45f).coerceAtLeast(0f)
            if (newSanity <= 1f) {
                caught = true
                renderer.isPaused = true
            }
        } else if (threat > 0.45f) {
            newSanity = (newSanity - dt * 3.5f * threat).coerceAtLeast(5f)
        } else if (flashOn) {
            newSanity = (newSanity + dt * 1.2f).coerceAtMost(100f)
        }

        // Trigger zones (Whispers & Jumpscares)
        var newBanner = s.bannerMessage
        if (bannerClearTimer > 0f) {
            bannerClearTimer -= dt
            if (bannerClearTimer <= 0f) newBanner = null
        }

        for (trig in currentLevelMap.triggers) {
            if (trig.id in triggeredZones) continue
            val dx = snap.playerX - trig.x
            val dz = snap.playerZ - trig.z
            if (sqrt(dx * dx + dz * dz) < trig.radius) {
                triggeredZones.add(trig.id)
                newBanner = trig.message
                bannerClearTimer = 4.5f
                when (trig.eventType) {
                    com.example.game.world.TriggerEventType.WHISPER -> audioEngine.playWhisper()
                    com.example.game.world.TriggerEventType.JUMPSCARE -> {
                        audioEngine.playJumpscare()
                        renderer.triggerShake(0.95f)
                        vibratePulse(280L)
                        flashAlpha = 0.85f
                    }
                    com.example.game.world.TriggerEventType.STALKER_APPEAR -> {
                        audioEngine.playDoorCreak()
                        renderer.triggerShake(0.45f)
                        vibratePulse(140L)
                    }
                }
            }
        }

        val promptId = snap.nearestPromptId ?: snap.nearestDoorId
        val promptLabel = snap.nearestPromptLabel ?: snap.nearestDoorLabel
        val promptIsDoor = snap.nearestPromptId == null && snap.nearestDoorId != null

        _uiState.update { state ->
            state.copy(
                playerX = snap.playerX,
                playerZ = snap.playerZ,
                playerYaw = snap.playerYaw,
                flashlightOn = flashOn,
                flashlightBattery = newBattery,
                sanity = newSanity,
                threatLevel = threat,
                promptId = promptId,
                promptLabel = promptLabel,
                promptIsDoor = promptIsDoor,
                bannerMessage = newBanner,
                jumpscareFlash = flashAlpha,
                isCaughtGameOver = caught,
                deathsCount = if (caught) state.deathsCount + 1 else state.deathsCount,
                playTimeSeconds = state.playTimeSeconds + addSec
            )
        }
    }

    private fun showBanner(msg: String) {
        bannerClearTimer = 3.5f
        _uiState.update { it.copy(bannerMessage = msg) }
    }

    private fun syncRendererState() {
        val s = _uiState.value
        renderer.unlockedDoorsSet = s.unlockedDoors.toSet()
        renderer.collectedInteractablesSet = collectedInteractables.toSet()
        renderer.activatedObjectsSet = activatedObjects.toSet()
    }

    private fun vibratePulse(ms: Long) {
        if (!settings.value.hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(ms)
            }
        } catch (_: Exception) {}
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
