package com.example.game.world

data class ItemCatalogEntry(
    val id: String,
    val name: String,
    val description: String,
    val usable: Boolean = false,
    val iconType: String = "KEY"
)

data class LoreNoteEntry(
    val id: String,
    val title: String,
    val author: String,
    val dateLabel: String,
    val body: String,
    val levelIndex: Int
)

object GameCatalog {
    val items: Map<String, ItemCatalogEntry> = listOf(
        ItemCatalogEntry(
            id = "brass_key",
            name = "Tarnished Brass Key",
            description = "An ornate Victorian key engraved with the Blackwood crest. Fits the Study oak door.",
            iconType = "KEY"
        ),
        ItemCatalogEntry(
            id = "battery_cell",
            name = "Heavy-Duty Battery",
            description = "A spare lithium cell. Use from inventory to restore +45% flashlight charge.",
            usable = true,
            iconType = "BATTERY"
        ),
        ItemCatalogEntry(
            id = "battery_cell_2",
            name = "Alkaline Power Cell",
            description = "Corroded yet functional battery left on a hallway table. Restores +45% flashlight charge.",
            usable = true,
            iconType = "BATTERY"
        ),
        ItemCatalogEntry(
            id = "battery_cell_3",
            name = "Catacomb Lantern Cell",
            description = "Moisture-sealed battery pack found in the underground crypt. Restores +45% flashlight charge.",
            usable = true,
            iconType = "BATTERY"
        ),
        ItemCatalogEntry(
            id = "battery_cell_4",
            name = "Lab High-Cap Cell",
            description = "Experimental power cell from Dr. Vance's workbench. Restores +55% flashlight charge.",
            usable = true,
            iconType = "BATTERY"
        ),
        ItemCatalogEntry(
            id = "silver_emblem",
            name = "Silver Crescent Emblem",
            description = "A heavy silver medallion shaped like a waning moon. Unlocks the hidden stairwell to the cellar.",
            iconType = "EMBLEM"
        ),
        ItemCatalogEntry(
            id = "cellar_key",
            name = "Rusted Iron Crypt Key",
            description = "Cold iron key stained with damp earth. Opens the sealed Bone Alcove.",
            iconType = "KEY"
        ),
        ItemCatalogEntry(
            id = "blood_vial",
            name = "Crimson Containment Vial",
            description = "Warm luminescence pulses inside sealed quartz glass. Required for the binding ritual.",
            iconType = "VIAL"
        ),
        ItemCatalogEntry(
            id = "containment_keycard",
            name = "Obsidian Lab Keycard",
            description = "Dr. Vance's magnetic clearance card for the Inner Sanctum bulkhead.",
            iconType = "KEYCARD"
        ),
        ItemCatalogEntry(
            id = "ritual_tome",
            name = "Codex of the Veil",
            description = "Leather-bound manuscript detailing how to seal—or expose—what lurks beneath Blackwood Manor.",
            iconType = "TOME"
        ),
        ItemCatalogEntry(
            id = "master_ledger",
            name = "Blackwood Master Ledger",
            description = "Signed receipts, missing resident names, and Dr. Vance's confessions. Undeniable proof.",
            iconType = "LEDGER"
        )
    ).associateBy { it.id }

    val notes: Map<String, LoreNoteEntry> = listOf(
        LoreNoteEntry(
            id = "note_foyer",
            title = "Midnight Arrival",
            author = "Your Torn Note",
            dateLabel = "12:04 AM",
            body = "The storm knocked my car off the ridge road. When I woke up on the cold floorboards of this foyer, the front iron doors had bolted themselves from the outside. Someone—or something—is walking upstairs.",
            levelIndex = 1
        ),
        LoreNoteEntry(
            id = "note_ledger",
            title = "Arthur's Study Ledger",
            author = "Arthur Blackwood, Caretaker",
            dateLabel = "Oct 14, 1998",
            body = "Dr. Blackwood changed the brass lock on the East Wing Hallway Gate again. Says the whispers from the second floor won't stop unless we keep the gate locked with the year the manor was built: 1-8-9-4.",
            levelIndex = 1
        ),
        LoreNoteEntry(
            id = "note_evelyn",
            title = "Lady Evelyn's Diary",
            author = "Evelyn Blackwood",
            dateLabel = "Nov 02, 1998",
            body = "Julian spends every night beneath the cellar now. The portrait gallery walls whisper when the candles burn low. To open his private study alcove, I hid the three sigil switches in order: FIRST THE MOON, SECOND THE EYE, THIRD THE KEY.",
            levelIndex = 2
        ),
        LoreNoteEntry(
            id = "note_disappearances",
            title = "Unposted Police Notice",
            author = "Inspector Hale",
            dateLabel = "Nov 19, 1998",
            body = "Seven guests and two housemaids vanished inside Blackwood Manor within three weeks. No bodies were recovered. Witnesses outside the gate reported a tall, faceless shadow watching from the second-floor gallery.",
            levelIndex = 2
        ),
        LoreNoteEntry(
            id = "note_excavation",
            title = "Sub-Basement Excavation Log",
            author = "Foreman Miller",
            dateLabel = "Aug 07, 1998",
            body = "We broke through the old wine cellar brick and found catacombs older than the town itself. Whatever is down here hates direct flashlight beams—shine it too long and it hunts toward the glare. Turn both iron drainage valves to unseal the bulkhead.",
            levelIndex = 3
        ),
        LoreNoteEntry(
            id = "note_wardens_log",
            title = "Crypt Keeper's Warning",
            author = "Unknown",
            dateLabel = "Undated",
            body = "The Shadow does not merely kill. It remembers every footstep, every panicked sprint. Walk softly in the dark, and if you hear your own heartbeat hammer in your ears, kill your light and hide behind stone pillars.",
            levelIndex = 3
        ),
        LoreNoteEntry(
            id = "note_dr_vance_1",
            title = "Experiment 09 — Threshold",
            author = "Dr. Alistair Vance",
            dateLabel = "Dec 01, 1998",
            body = "The tear beneath Blackwood Manor feeds on human memory. By linking three containment generators in this lab, Julian stabilized a vessel—until his own consciousness merged with the Shadow. It guards the Inner Sanctum below.",
            levelIndex = 4
        ),
        LoreNoteEntry(
            id = "note_dr_vance_2",
            title = "Final Contingency",
            author = "Dr. Alistair Vance",
            dateLabel = "Dec 09, 1998",
            body = "If anyone reaches the Sanctum alive, three paths remain: Seal the Entity forever at the Crimson Altar using the Tome and Blood Vial; seize the Master Ledger to expose our crimes to the world; or break the courtyard chain and flee.",
            levelIndex = 4
        ),
        LoreNoteEntry(
            id = "note_sanctum_truth",
            title = "Julian's Confession",
            author = "Dr. Julian Blackwood",
            dateLabel = "Dec 12, 1998",
            body = "Forgive me, Evelyn. I sought to bring our daughter back across the veil, and instead I invited midnight inside these walls. I am no longer the master of this house—I am the Shadow stalking its halls.",
            levelIndex = 5
        )
    ).associateBy { it.id }

    fun missionSummary(level: Int): String = when (level) {
        1 -> "Search the Parlor & Study for the Hallway Gate code (1894)."
        2 -> "Align the 3 Gallery Sigils (Moon → Eye → Key) and descend to the cellar."
        3 -> "Open both North & South Crypt Valves to unseal the Lab Bulkhead."
        4 -> "Power all 3 Lab Generators and unlock the Inner Sanctum lift."
        5 -> "Confront the Dark Secret at the Altar and choose your ending."
        else -> "Survive the night."
    }

    fun levelTitle(level: Int): String = when (level) {
        1 -> "Level 1: The Abandoned Mansion"
        2 -> "Level 2: The Whispering Hallway"
        3 -> "Level 3: The Underground Secret"
        4 -> "Level 4: The Mysterious Laboratory"
        5 -> "Level 5: The Final Truth"
        else -> "The Dark Secret"
    }
}
