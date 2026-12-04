package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.EndingType
import com.example.data.GameSaveRepository
import com.example.data.SettingsRepository
import com.example.game.state.AppScreen
import com.example.game.state.GameViewModel
import com.example.ui.AuthScreen
import com.example.ui.EndingScreen
import com.example.ui.GameplayScreen
import com.example.ui.MainMenuScreen
import com.example.ui.theme.DarkSecretTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DarkSecretTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedGameRoot(currentUserId = user.uid)
        }
    }
}

@Composable
private fun AuthenticatedGameRoot(currentUserId: String) {
    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val saveRepo = GameSaveRepository(db)
                val settingsRepo = SettingsRepository(app.applicationContext)
                GameViewModel(
                    saveRepository = saveRepo,
                    settingsRepository = settingsRepo,
                    currentUserId = currentUserId,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val sessionState by viewModel.uiState.collectAsStateWithLifecycle()
    val saveSlotsState by viewModel.saveSlotsState.collectAsStateWithLifecycle()
    val endingsState by viewModel.endingsState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    when (sessionState.activeScreen) {
        AppScreen.MAIN_MENU -> MainMenuScreen(
            saveSlotsState = saveSlotsState,
            endingsState = endingsState,
            settings = settings,
            onStartNewGame = { lvl -> viewModel.startNewGame(lvl) },
            onLoadSaveSlot = { slot -> viewModel.loadSaveSlot(slot) },
            onDeleteSaveSlot = { slotId -> viewModel.deleteSaveSlot(slotId) },
            onUpdateSettings = { transform -> viewModel.updateSettings(transform) }
        )
        AppScreen.GAMEPLAY -> GameplayScreen(
            state = sessionState,
            settings = settings,
            renderer = viewModel.renderer,
            onJoystickMove = { x, y -> viewModel.updateJoystick(x, y) },
            onCameraLook = { dx, dy -> viewModel.addCameraLook(dx, dy) },
            onToggleRun = { run -> viewModel.setRunning(run) },
            onToggleFlashlight = { viewModel.toggleFlashlight() },
            onInteract = { viewModel.interactWithTarget() },
            onToggleInventory = { open -> viewModel.toggleInventory(open) },
            onTogglePause = { open -> viewModel.togglePause(open) },
            onUseItem = { itemId -> viewModel.useInventoryItem(itemId) },
            onOpenNote = { noteId -> viewModel.openNoteFromJournal(noteId) },
            onDismissNote = { viewModel.dismissNote() },
            onKeypadDigit = { d -> viewModel.pressKeypadDigit(d) },
            onKeypadBackspace = { viewModel.backspaceKeypad() },
            onKeypadSubmit = { viewModel.submitKeypadCode() },
            onKeypadClose = { viewModel.closeKeypad() },
            onSaveSlot = { slotId, name -> viewModel.saveGameToCloud(slotId, name) },
            onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
            onRetryCaught = { viewModel.retryAfterCaught() },
            onQuitToMenu = { viewModel.returnToMainMenu() }
        )
        AppScreen.ENDING -> EndingScreen(
            endingType = sessionState.achievedEnding ?: EndingType.SOLE_SURVIVOR,
            playTimeSeconds = sessionState.playTimeSeconds,
            notesCollected = sessionState.discoveredNotes.size,
            deathsCount = sessionState.deathsCount,
            onReturnToMenu = { viewModel.returnToMainMenu() }
        )
    }
}
