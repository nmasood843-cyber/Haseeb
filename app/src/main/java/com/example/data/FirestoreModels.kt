package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class MoralChoice {
    UNDECIDED,
    SEAL_ENTITY,
    ESCAPE_ALONE,
    EXPOSE_TRUTH;

    companion object {
        fun fromString(raw: String?): MoralChoice =
            entries.firstOrNull { it.name == raw } ?: UNDECIDED
    }
}

enum class EndingType(
    val title: String,
    val subtitle: String,
    val epilogue: String
) {
    RITUAL_SEALER(
        title = "THE BOUND SEAL",
        subtitle = "Ending I — Sacrifice of the Gatekeeper",
        epilogue = "You spoke the final incantation from Dr. Vance's tome and poured the blood vial across the obsidian altar. Violet chains tore through the dark and dragged the Shadow back into the abyss. The mansion's front gates swung open at dawn, yet you know the seal will only hold as long as the mansion stands."
    ),
    TRUTH_SEEKER(
        title = "THE DARK SECRET EXPOSED",
        subtitle = "Ending II — The Truth Brought to Light",
        epilogue = "Armed with Dr. Blackwood's hidden ledgers and the residents' testimonies, you unlocked the archive vault and escaped into the freezing midnight air. By sunrise, investigators descended on Blackwood Manor. The missing residents were finally given peace—and the truth could never be buried again."
    ),
    SOLE_SURVIVOR(
        title = "ASHES AT MIDNIGHT",
        subtitle = "Ending III — Sole Survivor",
        epilogue = "Choosing survival above all else, you shattered the courtyard padlock and sprinted past the iron gates as the Shadow shrieked behind you. You survived the night, yet whenever the lights flicker at midnight, you still hear distant footsteps echoing behind your shoulder."
    );

    companion object {
        fun fromString(raw: String?): EndingType =
            entries.firstOrNull { it.name == raw } ?: SOLE_SURVIVOR
    }
}

@Keep
@IgnoreExtraProperties
data class SaveSlot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val slotName: String = "Autosave",
    val levelIndex: Long = 1L,
    val missionTitle: String = "The Abandoned Mansion",
    val playerX: Double = 0.0,
    val playerY: Double = 1.7,
    val playerZ: Double = 0.0,
    val playerYaw: Double = 0.0,
    val playerPitch: Double = 0.0,
    val flashlightBattery: Double = 100.0,
    val sanity: Double = 100.0,
    val inventoryItems: List<String> = emptyList(),
    val discoveredNotes: List<String> = emptyList(),
    val solvedPuzzles: List<String> = emptyList(),
    val unlockedDoors: List<String> = emptyList(),
    val moralChoice: String = MoralChoice.UNDECIDED.name,
    val playTimeSeconds: Long = 0L,
    val deathsCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "slotName" to slotName.trim().ifEmpty { "Save Slot" }.take(60),
        "levelIndex" to levelIndex.coerceIn(1L, 5L),
        "missionTitle" to missionTitle.trim().ifEmpty { "The Abandoned Mansion" }.take(80),
        "playerX" to playerX,
        "playerY" to playerY,
        "playerZ" to playerZ,
        "playerYaw" to playerYaw,
        "playerPitch" to playerPitch,
        "flashlightBattery" to flashlightBattery.coerceIn(0.0, 100.0),
        "sanity" to sanity.coerceIn(0.0, 100.0),
        "inventoryItems" to inventoryItems.take(24),
        "discoveredNotes" to discoveredNotes.take(24),
        "solvedPuzzles" to solvedPuzzles.take(16),
        "unlockedDoors" to unlockedDoors.take(24),
        "moralChoice" to MoralChoice.fromString(moralChoice).name,
        "playTimeSeconds" to playTimeSeconds.coerceAtLeast(0L),
        "deathsCount" to deathsCount.coerceAtLeast(0L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "slotName" to slotName.trim().ifEmpty { "Save Slot" }.take(60),
        "levelIndex" to levelIndex.coerceIn(1L, 5L),
        "missionTitle" to missionTitle.trim().ifEmpty { "The Abandoned Mansion" }.take(80),
        "playerX" to playerX,
        "playerY" to playerY,
        "playerZ" to playerZ,
        "playerYaw" to playerYaw,
        "playerPitch" to playerPitch,
        "flashlightBattery" to flashlightBattery.coerceIn(0.0, 100.0),
        "sanity" to sanity.coerceIn(0.0, 100.0),
        "inventoryItems" to inventoryItems.take(24),
        "discoveredNotes" to discoveredNotes.take(24),
        "solvedPuzzles" to solvedPuzzles.take(16),
        "unlockedDoors" to unlockedDoors.take(24),
        "moralChoice" to MoralChoice.fromString(moralChoice).name,
        "playTimeSeconds" to playTimeSeconds.coerceAtLeast(0L),
        "deathsCount" to deathsCount.coerceAtLeast(0L),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class UnlockedEnding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val endingType: String = EndingType.SOLE_SURVIVOR.name,
    val completionSeconds: Long = 0L,
    val notesCollected: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "endingType" to EndingType.fromString(endingType).name,
        "completionSeconds" to completionSeconds.coerceAtLeast(0L),
        "notesCollected" to notesCollected.coerceIn(0L, 24L),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "endingType" to EndingType.fromString(endingType).name,
        "completionSeconds" to completionSeconds.coerceAtLeast(0L),
        "notesCollected" to notesCollected.coerceIn(0L, 24L),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
