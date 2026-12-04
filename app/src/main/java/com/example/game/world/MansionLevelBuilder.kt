package com.example.game.world

/**
 * Handcrafted 3D architectural layouts for all 5 levels of "The Dark Secret".
 * All rooms, corridors, doorways, props, lights, and patrol routes use consistent
 * world coordinates (in meters) with zero overlapping doorway blockers.
 */
object MansionLevelBuilder {

    fun buildLevel(levelIndex: Int): LevelMap = when (levelIndex) {
        1 -> buildLevel1AbandonedMansion()
        2 -> buildLevel2WhisperingHallway()
        3 -> buildLevel3UndergroundSecret()
        4 -> buildLevel4MysteriousLaboratory()
        5 -> buildLevel5FinalTruth()
        else -> buildLevel1AbandonedMansion()
    }

    // -------------------------------------------------------------------------
    // LEVEL 1: THE ABANDONED MANSION (Foyer, Parlor, Study, Dining Hall)
    // Bounds: X in [-12, 12], Z in [-12, 12]
    // -------------------------------------------------------------------------
    private fun buildLevel1AbandonedMansion(): LevelMap {
        val walls = mutableListOf<WallBox>()
        // Outer perimeter
        walls += WallBox(-12f, 12f, -12f, -11.5f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL) // North
        walls += WallBox(-12f, 12f, 11.5f, 12f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL)   // South
        walls += WallBox(-12f, -11.5f, -12f, 12f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL) // West
        walls += WallBox(11.5f, 12f, -12f, 12f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL)   // East

        // West Parlor divider at X = -4 (doorway gap Z in [-1.2, 1.2])
        walls += WallBox(-4.2f, -3.8f, -11.5f, -1.2f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(-4.2f, -3.8f, 1.2f, 11.5f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL)

        // East Study divider at X = 4 (doorway gap Z in [-1.2, 1.2])
        walls += WallBox(3.8f, 4.2f, -11.5f, -1.2f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(3.8f, 4.2f, 1.2f, 11.5f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL)

        // North Stairwell / Hallway Gate divider at Z = -5 between X in [-3.8, 3.8] (doorway X in [-1.2, 1.2])
        walls += WallBox(-3.8f, -1.2f, -5.2f, -4.8f, 3.8f, 0f, MaterialKind.MASONRY_WALL)
        walls += WallBox(1.2f, 3.8f, -5.2f, -4.8f, 3.8f, 0f, MaterialKind.MASONRY_WALL)

        // Parlor sub-wall dividing West Dining Room (Z = 1.5, doorway X in [-9.5, -7.0])
        walls += WallBox(-11.5f, -9.5f, 1.3f, 1.7f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(-7.0f, -4.2f, 1.3f, 1.7f, 3.8f, 0f, MaterialKind.WOOD_PANEL_WALL)

        val floors = listOf(
            FloorQuad(-12f, 12f, -12f, 12f, 0f, MaterialKind.WOOD_FLOOR, isCeiling = false),
            FloorQuad(-12f, 12f, -12f, 12f, 3.8f, MaterialKind.WOOD_PANEL_WALL, isCeiling = true)
        )

        val props = listOf(
            // Foyer pillars
            PropBox(-2.6f, -2.0f, 3.5f, 4.1f, 0f, 3.8f, MaterialKind.MASONRY_WALL),
            PropBox(2.0f, 2.6f, 3.5f, 4.1f, 0f, 3.8f, MaterialKind.MASONRY_WALL),
            // Parlor table (North-West)
            PropBox(-9.5f, -7.2f, -6.5f, -4.5f, 0f, 0.9f, MaterialKind.WOOD_PANEL_WALL),
            // Dining long table (South-West)
            PropBox(-9.5f, -6.5f, 5.2f, 8.6f, 0f, 0.9f, MaterialKind.WOOD_PANEL_WALL),
            // Study desk & bookshelves (East)
            PropBox(7.2f, 9.6f, -6.0f, -4.2f, 0f, 0.95f, MaterialKind.WOOD_PANEL_WALL),
            PropBox(10.6f, 11.4f, -10.5f, -3.0f, 0f, 3.0f, MaterialKind.WOOD_PANEL_WALL),
            PropBox(10.6f, 11.4f, 3.0f, 10.5f, 0f, 3.0f, MaterialKind.WOOD_PANEL_WALL)
        )

        val doors = listOf(
            DoorDef(
                id = "door_parlor",
                x = -4.0f, z = 0f, width = 2.4f, axisAlongZ = true,
                label = "Parlor Door"
            ),
            DoorDef(
                id = "door_study",
                x = 4.0f, z = 0f, width = 2.4f, axisAlongZ = true,
                requiredItemId = "brass_key",
                label = "Locked Study Door"
            ),
            DoorDef(
                id = "door_level1_exit",
                x = 0f, z = -5.0f, width = 2.4f, axisAlongZ = false,
                requiredKeypadCode = "1894",
                nextLevelIndex = 2,
                label = "Grand Staircase Gate",
                material = MaterialKind.METAL_WALL
            )
        )

        val interactables = listOf(
            InteractableDef(
                id = "pick_note_foyer",
                kind = InteractableKind.LORE_NOTE,
                x = -1.8f, y = 0.25f, z = 6.5f,
                label = "Read Torn Note",
                payloadId = "note_foyer",
                colorRgb = Triple(0.95f, 0.88f, 0.70f)
            ),
            InteractableDef(
                id = "pick_brass_key",
                kind = InteractableKind.ITEM_PICKUP,
                x = -8.3f, y = 1.15f, z = -5.5f,
                label = "Take Tarnished Brass Key",
                payloadId = "brass_key",
                colorRgb = Triple(0.95f, 0.72f, 0.25f)
            ),
            InteractableDef(
                id = "pick_battery_1",
                kind = InteractableKind.ITEM_PICKUP,
                x = -8.0f, y = 1.15f, z = 6.8f,
                label = "Take Battery Cell",
                payloadId = "battery_cell",
                colorRgb = Triple(0.35f, 0.85f, 0.55f)
            ),
            InteractableDef(
                id = "pick_note_ledger",
                kind = InteractableKind.LORE_NOTE,
                x = 8.4f, y = 1.15f, z = -5.1f,
                label = "Read Arthur's Study Ledger",
                payloadId = "note_ledger",
                colorRgb = Triple(0.95f, 0.88f, 0.70f)
            )
        )

        val lights = listOf(
            PointLightDef(0f, 3.1f, 7.5f, 1.0f, 0.68f, 0.30f, 1.35f),
            PointLightDef(-8.3f, 2.8f, -5.5f, 1.0f, 0.62f, 0.28f, 1.1f),
            PointLightDef(-8.0f, 2.8f, 6.8f, 0.9f, 0.52f, 0.25f, 0.9f),
            PointLightDef(8.4f, 2.8f, -5.1f, 0.95f, 0.65f, 0.30f, 1.15f),
            PointLightDef(0f, 3.0f, -8.5f, 0.45f, 0.65f, 0.85f, 0.85f)
        )

        val triggers = listOf(
            TriggerZoneDef(
                id = "trig_l1_whisper",
                x = -6.0f, z = 0f, radius = 2.5f,
                eventType = TriggerEventType.WHISPER,
                message = "A cold whisper brushes past your ear: 'Don't go upstairs...'"
            ),
            TriggerZoneDef(
                id = "trig_l1_shadow_glimpse",
                x = 7.5f, z = -3.0f, radius = 2.8f,
                eventType = TriggerEventType.STALKER_APPEAR,
                message = "Floorboards groan overhead. A dark silhouette darts past the doorway!"
            )
        )

        return LevelMap(
            levelIndex = 1,
            title = "The Abandoned Mansion",
            subtitle = "Midnight — Ground Floor Foyer",
            fogColor = Triple(0.03f, 0.03f, 0.05f),
            fogDensity = 0.085f,
            ambientLight = Triple(0.06f, 0.06f, 0.09f),
            spawnX = 0f,
            spawnZ = 8.5f,
            spawnYaw = 0f,
            isStoneFootsteps = false,
            stalkerEnabled = false,
            stalkerSpeed = 0f,
            stalkerWaypoints = emptyList(),
            floors = floors,
            walls = walls,
            props = props,
            doors = doors,
            interactables = interactables,
            lights = lights,
            triggers = triggers
        )
    }

    // -------------------------------------------------------------------------
    // LEVEL 2: THE WHISPERING HALLWAY (Upper Floor Gallery & Master Suite)
    // Bounds: X in [-14, 14], Z in [-10, 10]
    // -------------------------------------------------------------------------
    private fun buildLevel2WhisperingHallway(): LevelMap {
        val walls = mutableListOf<WallBox>()
        // Outer perimeter
        walls += WallBox(-14f, 14f, -10f, -9.5f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(-14f, 14f, 9.5f, 10f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(-14f, -13.5f, -10f, 10f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(13.5f, 14f, -10f, 10f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)

        // Central long hallway Z in [-2.2, 2.2]
        // North wall at Z = -2.2 with 3 doorways: West Gallery X in [-10,-7.8], Center Archive X in [-1.1,1.1], East Bedroom X in [7.8,10]
        walls += WallBox(-13.5f, -10.0f, -2.4f, -2.0f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(-7.8f, -1.1f, -2.4f, -2.0f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(1.1f, 7.8f, -2.4f, -2.0f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(10.0f, 13.5f, -2.4f, -2.0f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)

        // Dividers between North rooms at X = -4.5 and X = 4.5
        walls += WallBox(-4.7f, -4.3f, -9.5f, -2.4f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(4.3f, 4.7f, -9.5f, -2.4f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)

        // South wall at Z = 2.2 with 2 doorways: South-West Master Suite X in [-10, -7.8], South-East Stairwell X in [7.8, 10]
        walls += WallBox(-13.5f, -10.0f, 2.0f, 2.4f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(-7.8f, 7.8f, 2.0f, 2.4f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)
        walls += WallBox(10.0f, 13.5f, 2.0f, 2.4f, 3.6f, 0f, MaterialKind.WOOD_PANEL_WALL)

        // South divider at X = 2.5 separating Master Suite & Cellar Stairwell
        walls += WallBox(2.3f, 2.7f, 2.4f, 9.5f, 3.6f, 0f, MaterialKind.MASONRY_WALL)

        val floors = listOf(
            FloorQuad(-14f, 14f, -10f, 10f, 0f, MaterialKind.WOOD_FLOOR, isCeiling = false),
            FloorQuad(-14f, 14f, -10f, 10f, 3.6f, MaterialKind.WOOD_PANEL_WALL, isCeiling = true)
        )

        val props = listOf(
            // Portrait gallery pedestals (North-West room)
            PropBox(-11.5f, -10.3f, -8.5f, -7.5f, 0f, 1.3f, MaterialKind.MASONRY_WALL),
            // Master suite bed & dresser
            PropBox(-12.5f, -9.8f, 5.8f, 8.8f, 0f, 0.85f, MaterialKind.WOOD_PANEL_WALL),
            PropBox(-4.0f, -2.4f, 7.5f, 8.8f, 0f, 1.1f, MaterialKind.WOOD_PANEL_WALL),
            // Center Archive table
            PropBox(-1.4f, 1.4f, -6.8f, -5.2f, 0f, 0.9f, MaterialKind.WOOD_PANEL_WALL),
            // Corridor pillars
            PropBox(-5.0f, -4.4f, -1.8f, -1.2f, 0f, 3.6f, MaterialKind.WOOD_PANEL_WALL),
            PropBox(4.4f, 5.0f, 1.2f, 1.8f, 0f, 3.6f, MaterialKind.WOOD_PANEL_WALL)
        )

        val doors = listOf(
            DoorDef(
                id = "door_l2_gallery",
                x = -8.9f, z = -2.2f, width = 2.2f, axisAlongZ = false,
                label = "Portrait Gallery Door"
            ),
            DoorDef(
                id = "door_l2_archive",
                x = 0f, z = -2.2f, width = 2.2f, axisAlongZ = false,
                label = "Evelyn's Alcove"
            ),
            DoorDef(
                id = "door_l2_master",
                x = -8.9f, z = 2.2f, width = 2.2f, axisAlongZ = false,
                requiredPuzzleId = "l2_sigil_sequence",
                label = "Sealed Master Suite"
            ),
            DoorDef(
                id = "door_level2_exit",
                x = 8.9f, z = 2.2f, width = 2.2f, axisAlongZ = false,
                requiredItemId = "silver_emblem",
                nextLevelIndex = 3,
                label = "Cellar Descent Door",
                material = MaterialKind.MASONRY_WALL
            )
        )

        val interactables = listOf(
            InteractableDef(
                id = "pick_note_evelyn",
                kind = InteractableKind.LORE_NOTE,
                x = 0f, y = 1.15f, z = -6.0f,
                label = "Read Lady Evelyn's Diary",
                payloadId = "note_evelyn",
                colorRgb = Triple(0.95f, 0.88f, 0.70f)
            ),
            InteractableDef(
                id = "pick_note_disappearances",
                kind = InteractableKind.LORE_NOTE,
                x = 9.0f, y = 0.25f, z = -6.5f,
                label = "Read Police Notice",
                payloadId = "note_disappearances",
                colorRgb = Triple(0.95f, 0.88f, 0.70f)
            ),
            InteractableDef(
                id = "sigil_moon",
                kind = InteractableKind.SYMBOL_SWITCH,
                x = -12.6f, y = 1.4f, z = -6.0f,
                label = "Activate Crescent Moon Sigil",
                payloadId = "MOON",
                colorRgb = Triple(0.45f, 0.78f, 0.95f)
            ),
            InteractableDef(
                id = "sigil_eye",
                kind = InteractableKind.SYMBOL_SWITCH,
                x = 0f, y = 1.4f, z = -9.0f,
                label = "Activate Watching Eye Sigil",
                payloadId = "EYE",
                colorRgb = Triple(0.45f, 0.78f, 0.95f)
            ),
            InteractableDef(
                id = "sigil_key",
                kind = InteractableKind.SYMBOL_SWITCH,
                x = 12.6f, y = 1.4f, z = -6.0f,
                label = "Activate Skeleton Key Sigil",
                payloadId = "KEY",
                colorRgb = Triple(0.45f, 0.78f, 0.95f)
            ),
            InteractableDef(
                id = "pick_silver_emblem",
                kind = InteractableKind.ITEM_PICKUP,
                x = -3.2f, y = 1.35f, z = 8.1f,
                label = "Take Silver Crescent Emblem",
                payloadId = "silver_emblem",
                colorRgb = Triple(0.75f, 0.88f, 0.98f)
            ),
            InteractableDef(
                id = "pick_battery_2",
                kind = InteractableKind.ITEM_PICKUP,
                x = -11.0f, y = 1.1f, z = 7.3f,
                label = "Take Alkaline Power Cell",
                payloadId = "battery_cell_2",
                colorRgb = Triple(0.35f, 0.85f, 0.55f)
            )
        )

        val lights = listOf(
            PointLightDef(-11f, 2.9f, 0f, 0.95f, 0.55f, 0.25f, 1.0f),
            PointLightDef(0f, 2.9f, 0f, 0.65f, 0.75f, 0.95f, 0.9f),
            PointLightDef(10f, 2.9f, 0f, 0.95f, 0.45f, 0.25f, 0.9f),
            PointLightDef(-8.9f, 2.9f, -6.0f, 0.45f, 0.72f, 0.90f, 1.0f),
            PointLightDef(-5.0f, 2.9f, 6.5f, 0.95f, 0.62f, 0.30f, 1.0f)
        )

        val triggers = listOf(
            TriggerZoneDef(
                id = "trig_l2_whisper_1",
                x = -2.0f, z = 0f, radius = 2.5f,
                eventType = TriggerEventType.WHISPER,
                message = "Soft weeping echoes from both ends of the hallway..."
            ),
            TriggerZoneDef(
                id = "trig_l2_jumpscare",
                x = 6.0f, z = 0f, radius = 2.2f,
                eventType = TriggerEventType.JUMPSCARE,
                message = "A shadow lunges across the candlelight—something is hunting on this floor!"
            )
        )

        return LevelMap(
            levelIndex = 2,
            title = "The Whispering Hallway",
            subtitle = "Second Floor — Portrait Gallery & Master Wing",
            fogColor = Triple(0.025f, 0.03f, 0.055f),
            fogDensity = 0.095f,
            ambientLight = Triple(0.05f, 0.055f, 0.085f),
            spawnX = -12.0f,
            spawnZ = 0f,
            spawnYaw = 90f,
            isStoneFootsteps = false,
            stalkerEnabled = true,
            stalkerSpeed = 2.15f,
            stalkerWaypoints = listOf(
                Pair(11.0f, 0f),
                Pair(9.0f, -6.5f),
                Pair(0f, 0f),
                Pair(-8.9f, -5.5f),
                Pair(3.0f, 0f)
            ),
            floors = floors,
            walls = walls,
            props = props,
            doors = doors,
            interactables = interactables,
            lights = lights,
            triggers = triggers
        )
    }

    // -------------------------------------------------------------------------
    // LEVEL 3: THE UNDERGROUND SECRET (Catacombs & Wine Cellar)
    // Bounds: X in [-13, 13], Z in [-13, 13]
    // -------------------------------------------------------------------------
    private fun buildLevel3UndergroundSecret(): LevelMap {
        val walls = mutableListOf<WallBox>()
        // Outer stone perimeter
        walls += WallBox(-13f, 13f, -13f, -12.4f, 3.4f, 0f, MaterialKind.MASONRY_WALL)
        walls += WallBox(-13f, 13f, 12.4f, 13f, 3.4f, 0f, MaterialKind.MASONRY_WALL)
        walls += WallBox(-13f, -12.4f, -13f, 13f, 3.4f, 0f, MaterialKind.MASONRY_WALL)
        walls += WallBox(12.4f, 13f, -13f, 13f, 3.4f, 0f, MaterialKind.MASONRY_WALL)

        // Catacomb grid blocks creating looping tunnels so player can outmaneuver the Shadow!
        // North-West stone block
        walls += WallBox(-8.5f, -3.5f, -8.5f, -3.5f, 3.4f, 0f, MaterialKind.MASONRY_WALL)
        // North-East stone block
        walls += WallBox(3.5f, 8.5f, -8.5f, -3.5f, 3.4f, 0f, MaterialKind.MASONRY_WALL)
        // South-West stone block
        walls += WallBox(-8.5f, -3.5f, 3.5f, 8.5f, 3.4f, 0f, MaterialKind.MASONRY_WALL)
        // South-East stone block
        walls += WallBox(3.5f, 8.5f, 3.5f, 8.5f, 3.4f, 0f, MaterialKind.MASONRY_WALL)

        // Bone Alcove enclosure on West side (X in [-12.4, -9.5], Z in [-2.5, 2.5], door at X = -9.5)
        walls += WallBox(-12.4f, -9.3f, -2.8f, -2.4f, 3.4f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(-12.4f, -9.3f, 2.4f, 2.8f, 3.4f, 0f, MaterialKind.METAL_WALL)

        // East Bulkhead Chamber (X in [9.5, 12.4], Z in [-2.5, 2.5], door at X = 9.5)
        walls += WallBox(9.3f, 12.4f, -2.8f, -2.4f, 3.4f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(9.3f, 12.4f, 2.4f, 2.8f, 3.4f, 0f, MaterialKind.METAL_WALL)

        val floors = listOf(
            FloorQuad(-13f, 13f, -13f, 13f, 0f, MaterialKind.STONE_FLOOR, isCeiling = false),
            FloorQuad(-13f, 13f, -13f, 13f, 3.4f, MaterialKind.MASONRY_WALL, isCeiling = true)
        )

        val props = listOf(
            // Central Crypt sarcophagus
            PropBox(-1.4f, 1.4f, -0.9f, 0.9f, 0f, 1.0f, MaterialKind.MASONRY_WALL),
            // Wine barrels / crates
            PropBox(-2.2f, -1.2f, 10.6f, 11.8f, 0f, 1.2f, MaterialKind.WOOD_PANEL_WALL),
            PropBox(1.2f, 2.2f, -11.8f, -10.6f, 0f, 1.2f, MaterialKind.WOOD_PANEL_WALL)
        )

        val doors = listOf(
            DoorDef(
                id = "door_l3_alcove",
                x = -9.5f, z = 0f, width = 4.8f, axisAlongZ = true,
                requiredItemId = "cellar_key",
                label = "Iron Bone Alcove Gate",
                material = MaterialKind.METAL_WALL
            ),
            DoorDef(
                id = "door_level3_exit",
                x = 9.5f, z = 0f, width = 4.8f, axisAlongZ = true,
                requiredPuzzleId = "l3_crypt_valves",
                nextLevelIndex = 4,
                label = "Sub-Lab Steel Bulkhead",
                material = MaterialKind.METAL_WALL
            )
        )

        val interactables = listOf(
            InteractableDef(
                id = "pick_note_excavation",
                kind = InteractableKind.LORE_NOTE,
                x = -1.7f, y = 1.15f, z = 11.2f,
                label = "Read Excavation Log",
                payloadId = "note_excavation",
                colorRgb = Triple(0.95f, 0.88f, 0.70f)
            ),
            InteractableDef(
                id = "pick_note_wardens",
                kind = InteractableKind.LORE_NOTE,
                x = 0f, y = 1.25f, z = 0f,
                label = "Read Crypt Keeper's Warning",
                payloadId = "note_wardens_log",
                colorRgb = Triple(0.95f, 0.88f, 0.70f)
            ),
            InteractableDef(
                id = "pick_cellar_key",
                kind = InteractableKind.ITEM_PICKUP,
                x = 1.7f, y = 1.35f, z = -11.2f,
                label = "Take Rusted Crypt Key",
                payloadId = "cellar_key",
                colorRgb = Triple(0.95f, 0.65f, 0.25f)
            ),
            InteractableDef(
                id = "pick_blood_vial",
                kind = InteractableKind.ITEM_PICKUP,
                x = -11.2f, y = 1.0f, z = 0f,
                label = "Take Crimson Containment Vial",
                payloadId = "blood_vial",
                colorRgb = Triple(0.95f, 0.20f, 0.25f)
            ),
            InteractableDef(
                id = "pick_battery_3",
                kind = InteractableKind.ITEM_PICKUP,
                x = -11.0f, y = 0.35f, z = -11.0f,
                label = "Take Catacomb Lantern Cell",
                payloadId = "battery_cell_3",
                colorRgb = Triple(0.35f, 0.85f, 0.55f)
            ),
            InteractableDef(
                id = "valve_north",
                kind = InteractableKind.CRYPT_VALVE,
                x = 11.0f, y = 1.3f, z = -11.0f,
                label = "Turn North Drainage Valve",
                payloadId = "NORTH_VALVE",
                colorRgb = Triple(0.90f, 0.45f, 0.25f)
            ),
            InteractableDef(
                id = "valve_south",
                x = 11.0f, y = 1.3f, z = 11.0f,
                kind = InteractableKind.CRYPT_VALVE,
                label = "Turn South Drainage Valve",
                payloadId = "SOUTH_VALVE",
                colorRgb = Triple(0.90f, 0.45f, 0.25f)
            )
        )

        val lights = listOf(
            PointLightDef(0f, 2.8f, 10.5f, 0.9f, 0.48f, 0.22f, 1.0f),
            PointLightDef(0f, 2.8f, 0f, 0.85f, 0.22f, 0.22f, 1.1f),
            PointLightDef(-11.0f, 2.6f, 0f, 0.95f, 0.20f, 0.25f, 1.15f),
            PointLightDef(11.0f, 2.6f, -11.0f, 0.35f, 0.72f, 0.85f, 0.95f),
            PointLightDef(11.0f, 2.6f, 11.0f, 0.35f, 0.72f, 0.85f, 0.95f)
        )

        val triggers = listOf(
            TriggerZoneDef(
                id = "trig_l3_whisper",
                x = 0f, z = 0f, radius = 3.0f,
                eventType = TriggerEventType.WHISPER,
                message = "Dripping water echoes like chanting: 'Turn the iron valves...'"
            ),
            TriggerZoneDef(
                id = "trig_l3_jumpscare",
                x = 6.0f, z = -10.5f, radius = 2.6f,
                eventType = TriggerEventType.JUMPSCARE,
                message = "Chains rattle violently right behind you!"
            )
        )

        return LevelMap(
            levelIndex = 3,
            title = "The Underground Secret",
            subtitle = "Sub-Cellar — Flooded Catacombs",
            fogColor = Triple(0.02f, 0.03f, 0.035f),
            fogDensity = 0.11f,
            ambientLight = Triple(0.045f, 0.055f, 0.06f),
            spawnX = 0f,
            spawnZ = 10.5f,
            spawnYaw = 0f,
            isStoneFootsteps = true,
            stalkerEnabled = true,
            stalkerSpeed = 2.45f,
            stalkerWaypoints = listOf(
                Pair(0f, -10.5f),
                Pair(-10.5f, -10.5f),
                Pair(-10.5f, 10.5f),
                Pair(10.5f, 10.5f),
                Pair(10.5f, -10.5f),
                Pair(0f, 0f)
            ),
            floors = floors,
            walls = walls,
            props = props,
            doors = doors,
            interactables = interactables,
            lights = lights,
            triggers = triggers
        )
    }

    // -------------------------------------------------------------------------
    // LEVEL 4: THE MYSTERIOUS LABORATORY (Sub-Basement Occult & Alchemical Lab)
    // Bounds: X in [-14, 14], Z in [-11, 11]
    // -------------------------------------------------------------------------
    private fun buildLevel4MysteriousLaboratory(): LevelMap {
        val walls = mutableListOf<WallBox>()
        // Outer perimeter
        walls += WallBox(-14f, 14f, -11f, -10.5f, 3.8f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(-14f, 14f, 10.5f, 11f, 3.8f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(-14f, -13.5f, -11f, 11f, 3.8f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(13.5f, 14f, -11f, 11f, 3.8f, 0f, MaterialKind.METAL_WALL)

        // Central Specimen Lab chamber (X in [-6, 6], Z in [-5, 5]) with 4 doorways
        // West wall X = -6 (doorway Z in [-1.3, 1.3])
        walls += WallBox(-6.2f, -5.8f, -5.0f, -1.3f, 3.8f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(-6.2f, -5.8f, 1.3f, 5.0f, 3.8f, 0f, MaterialKind.METAL_WALL)
        // East wall X = 6 (doorway Z in [-1.3, 1.3])
        walls += WallBox(5.8f, 6.2f, -5.0f, -1.3f, 3.8f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(5.8f, 6.2f, 1.3f, 5.0f, 3.8f, 0f, MaterialKind.METAL_WALL)
        // North wall Z = -5 (doorway X in [-1.3, 1.3])
        walls += WallBox(-5.8f, -1.3f, -5.2f, -4.8f, 3.8f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(1.3f, 5.8f, -5.2f, -4.8f, 3.8f, 0f, MaterialKind.METAL_WALL)
        // South wall Z = 5 (doorway X in [-1.3, 1.3])
        walls += WallBox(-5.8f, -1.3f, 4.8f, 5.2f, 3.8f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(1.3f, 5.8f, 4.8f, 5.2f, 3.8f, 0f, MaterialKind.METAL_WALL)

        // East Exit Lift enclosure (X in [9.5, 13.5], Z in [-2.5, 2.5], door at X = 9.5)
        walls += WallBox(9.3f, 13.5f, -2.7f, -2.3f, 3.8f, 0f, MaterialKind.METAL_WALL)
        walls += WallBox(9.3f, 13.5f, 2.3f, 2.7f, 3.8f, 0f, MaterialKind.METAL_WALL)

        val floors = listOf(
            FloorQuad(-14f, 14f, -11f, 11f, 0f, MaterialKind.LAB_TILE, isCeiling = false),
            FloorQuad(-14f, 14f, -11f, 11f, 3.8f, MaterialKind.METAL_WALL, isCeiling = true)
        )

        val props = listOf(
            // Glowing specimen containment vats inside Central Lab
            PropBox(-3.6f, -2.4f, -3.2f, -2.0f, 0f, 2.8f, MaterialKind.GLOW_CYAN),
            PropBox(2.4f, 3.6f, -3.2f, -2.0f, 0f, 2.8f, MaterialKind.GLOW_CYAN),
            PropBox(-3.6f, -2.4f, 2.0f, 3.2f, 0f, 2.8f, MaterialKind.GLOW_CYAN),
            PropBox(2.4f, 3.6f, 2.0f, 3.2f, 0f, 2.8f, MaterialKind.GLOW_CYAN),
            // Dr. Vance surgical / research table
            PropBox(-1.2f, 1.2f, -0.7f, 0.7f, 0f, 0.95f, MaterialKind.METAL_WALL)
        )

        val doors = listOf(
            DoorDef(
                id = "door_l4_west",
                x = -6.0f, z = 0f, width = 2.6f, axisAlongZ = true,
                label = "Containment Airlock"
            ),
            DoorDef(
                id = "door_l4_north",
                x = 0f, z = -5.0f, width = 2.6f, axisAlongZ = false,
                label = "North Bio-Bay Door"
            ),
            DoorDef(
                id = "door_l4_south",
                x = 0f, z = 5.0f, width = 2.6f, axisAlongZ = false,
                label = "South Generator Door"
            ),
            DoorDef(
                id = "door_l4_east",
                x = 6.0f, z = 0f, width = 2.6f, axisAlongZ = true,
                requiredItemId = "containment_keycard",
                label = "Keycard Security Door",
                material = MaterialKind.METAL_WALL
            ),
            DoorDef(
                id = "door_level4_exit",
                x = 9.5f, z = 0f, width = 4.6f, axisAlongZ = true,
                requiredPuzzleId = "l4_power_grid",
                nextLevelIndex = 5,
                label = "Inner Sanctum Lift",
                material = MaterialKind.GLOW_CYAN
            )
        )

        val interactables = listOf(
            InteractableDef(
                id = "pick_note_vance_1",
                kind = InteractableKind.LORE_NOTE,
                x = 0f, y = 1.15f, z = 0f,
                label = "Read Experiment 09 Log",
                payloadId = "note_dr_vance_1",
                colorRgb = Triple(0.95f, 0.88f, 0.70f)
            ),
            InteractableDef(
                id = "pick_note_vance_2",
                kind = InteractableKind.LORE_NOTE,
                x = 8.0f, y = 0.25f, z = -8.5f,
                label = "Read Vance's Contingency",
                payloadId = "note_dr_vance_2",
                colorRgb = Triple(0.95f, 0.88f, 0.70f)
            ),
            InteractableDef(
                id = "pick_keycard",
                kind = InteractableKind.ITEM_PICKUP,
                x = 0f, y = 1.25f, z = -1.6f,
                label = "Take Obsidian Lab Keycard",
                payloadId = "containment_keycard",
                colorRgb = Triple(0.30f, 0.85f, 0.95f)
            ),
            InteractableDef(
                id = "pick_ritual_tome",
                kind = InteractableKind.ITEM_PICKUP,
                x = 8.0f, y = 0.55f, z = 8.5f,
                label = "Take Codex of the Veil",
                payloadId = "ritual_tome",
                colorRgb = Triple(0.85f, 0.45f, 0.95f)
            ),
            InteractableDef(
                id = "pick_battery_4",
                kind = InteractableKind.ITEM_PICKUP,
                x = -11.5f, y = 0.4f, z = -8.5f,
                label = "Take Lab High-Cap Cell",
                payloadId = "battery_cell_4",
                colorRgb = Triple(0.35f, 0.85f, 0.55f)
            ),
            InteractableDef(
                id = "gen_alpha",
                kind = InteractableKind.LAB_GENERATOR,
                x = -11.5f, y = 1.3f, z = 8.5f,
                label = "Engage Generator Alpha",
                payloadId = "GEN_ALPHA",
                colorRgb = Triple(0.25f, 0.92f, 0.98f)
            ),
            InteractableDef(
                id = "gen_beta",
                kind = InteractableKind.LAB_GENERATOR,
                x = 0f, y = 1.3f, z = -8.8f,
                label = "Engage Generator Beta",
                payloadId = "GEN_BETA",
                colorRgb = Triple(0.25f, 0.92f, 0.98f)
            ),
            InteractableDef(
                id = "gen_gamma",
                kind = InteractableKind.LAB_GENERATOR,
                x = 0f, y = 1.3f, z = 8.8f,
                label = "Engage Generator Gamma",
                payloadId = "GEN_GAMMA",
                colorRgb = Triple(0.25f, 0.92f, 0.98f)
            )
        )

        val lights = listOf(
            PointLightDef(-3.0f, 2.7f, -2.6f, 0.25f, 0.85f, 0.95f, 1.3f, flicker = false),
            PointLightDef(3.0f, 2.7f, 2.6f, 0.25f, 0.85f, 0.95f, 1.3f, flicker = false),
            PointLightDef(-11.5f, 2.8f, 8.5f, 0.95f, 0.30f, 0.25f, 1.0f),
            PointLightDef(0f, 2.8f, -8.8f, 0.30f, 0.90f, 0.65f, 1.0f),
            PointLightDef(11.5f, 2.8f, 0f, 0.30f, 0.85f, 1.0f, 1.2f)
        )

        val triggers = listOf(
            TriggerZoneDef(
                id = "trig_l4_jumpscare",
                x = 0f, z = -3.0f, radius = 2.0f,
                eventType = TriggerEventType.JUMPSCARE,
                message = "Specimen glass fractures! Alarms wail in the distance!"
            ),
            TriggerZoneDef(
                id = "trig_l4_whisper",
                x = 7.5f, z = 5.0f, radius = 2.5f,
                eventType = TriggerEventType.WHISPER,
                message = "Static from an old intercom: 'Julian, don't open the bottom vault...'"
            )
        )

        return LevelMap(
            levelIndex = 4,
            title = "The Mysterious Laboratory",
            subtitle = "Sub-Basement — Containment Sector",
            fogColor = Triple(0.015f, 0.035f, 0.045f),
            fogDensity = 0.085f,
            ambientLight = Triple(0.055f, 0.075f, 0.09f),
            spawnX = -11.5f,
            spawnZ = 0f,
            spawnYaw = 90f,
            isStoneFootsteps = true,
            stalkerEnabled = true,
            stalkerSpeed = 2.75f,
            stalkerWaypoints = listOf(
                Pair(-9.5f, -8.0f),
                Pair(9.0f, -8.0f),
                Pair(9.0f, 8.0f),
                Pair(-9.5f, 8.0f),
                Pair(0f, -2.0f)
            ),
            floors = floors,
            walls = walls,
            props = props,
            doors = doors,
            interactables = interactables,
            lights = lights,
            triggers = triggers
        )
    }

    // -------------------------------------------------------------------------
    // LEVEL 5: THE FINAL TRUTH (Inner Sanctum & Multiple Ending Chamber)
    // Bounds: X in [-12, 12], Z in [-14, 12]
    // -------------------------------------------------------------------------
    private fun buildLevel5FinalTruth(): LevelMap {
        val walls = mutableListOf<WallBox>()
        walls += WallBox(-12f, 12f, -14f, -13.4f, 4.8f, 0f, MaterialKind.MASONRY_WALL)
        walls += WallBox(-12f, 12f, 11.4f, 12f, 4.8f, 0f, MaterialKind.MASONRY_WALL)
        walls += WallBox(-12f, -11.4f, -14f, 12f, 4.8f, 0f, MaterialKind.MASONRY_WALL)
        walls += WallBox(11.4f, 12f, -14f, 12f, 4.8f, 0f, MaterialKind.MASONRY_WALL)

        // Sanctum obsidian colonnade pillars
        val pillarCoords = listOf(
            Pair(-5.5f, -5.5f), Pair(5.5f, -5.5f),
            Pair(-5.5f, 2.5f), Pair(5.5f, 2.5f),
            Pair(-8.0f, -1.5f), Pair(8.0f, -1.5f)
        )
        for ((px, pz) in pillarCoords) {
            walls += WallBox(px - 0.65f, px + 0.65f, pz - 0.65f, pz + 0.65f, 4.8f, 0f, MaterialKind.MASONRY_WALL)
        }

        val floors = listOf(
            FloorQuad(-12f, 12f, -14f, 12f, 0f, MaterialKind.STONE_FLOOR, isCeiling = false),
            FloorQuad(-12f, 12f, -14f, 12f, 4.8f, MaterialKind.MASONRY_WALL, isCeiling = true)
        )

        val props = listOf(
            // Central Crimson Binding Altar
            PropBox(-1.6f, 1.6f, -2.6f, -0.4f, 0f, 1.15f, MaterialKind.BLOOD_ALTAR),
            // West Archive Pedestal (Master Ledger / Expose Truth)
            PropBox(-9.5f, -7.8f, -10.5f, -8.8f, 0f, 1.1f, MaterialKind.GLOW_AMBER),
            // North Escape Gate Arch
            PropBox(-2.8f, -1.6f, -13.4f, -12.0f, 0f, 3.6f, MaterialKind.METAL_WALL),
            PropBox(1.6f, 2.8f, -13.4f, -12.0f, 0f, 3.6f, MaterialKind.METAL_WALL)
        )

        val interactables = listOf(
            InteractableDef(
                id = "pick_note_sanctum",
                kind = InteractableKind.LORE_NOTE,
                x = 0f, y = 0.25f, z = 5.5f,
                label = "Read Julian's Confession",
                payloadId = "note_sanctum_truth",
                colorRgb = Triple(0.95f, 0.88f, 0.70f)
            ),
            InteractableDef(
                id = "pick_master_ledger",
                kind = InteractableKind.ITEM_PICKUP,
                x = -8.65f, y = 1.35f, z = -9.65f,
                label = "Take Blackwood Master Ledger",
                payloadId = "master_ledger",
                colorRgb = Triple(0.98f, 0.82f, 0.35f)
            ),
            InteractableDef(
                id = "altar_seal",
                kind = InteractableKind.ALTAR_SEAL,
                x = 0f, y = 1.45f, z = -1.5f,
                label = "Perform Ritual Seal (Ending I)",
                payloadId = "SEAL_ENTITY",
                colorRgb = Triple(0.95f, 0.22f, 0.32f)
            ),
            InteractableDef(
                id = "altar_expose",
                kind = InteractableKind.ALTAR_EXPOSE,
                x = -7.0f, y = 1.35f, z = -9.65f,
                label = "Escape via Archive Vault (Ending II)",
                payloadId = "EXPOSE_TRUTH",
                colorRgb = Triple(0.35f, 0.88f, 0.96f)
            ),
            InteractableDef(
                id = "escape_gate_alone",
                kind = InteractableKind.ESCAPE_GATE,
                x = 0f, y = 1.45f, z = -11.5f,
                label = "Shatter Courtyard Lock & Flee (Ending III)",
                payloadId = "ESCAPE_ALONE",
                colorRgb = Triple(0.95f, 0.72f, 0.30f)
            )
        )

        val lights = listOf(
            PointLightDef(0f, 3.2f, -1.5f, 0.98f, 0.22f, 0.26f, 1.5f),
            PointLightDef(-8.6f, 2.8f, -9.6f, 0.35f, 0.85f, 0.95f, 1.25f),
            PointLightDef(0f, 3.2f, -11.5f, 0.95f, 0.70f, 0.30f, 1.25f),
            PointLightDef(0f, 3.0f, 7.5f, 0.75f, 0.50f, 0.25f, 1.0f)
        )

        val triggers = listOf(
            TriggerZoneDef(
                id = "trig_l5_truth",
                x = 0f, z = 4.0f, radius = 3.0f,
                eventType = TriggerEventType.WHISPER,
                message = "Dr. Blackwood's voice resonates through the stone: 'Finish what I began—or flee!'"
            )
        )

        return LevelMap(
            levelIndex = 5,
            title = "The Final Truth",
            subtitle = "The Inner Sanctum — Midnight Climax",
            fogColor = Triple(0.04f, 0.015f, 0.025f),
            fogDensity = 0.075f,
            ambientLight = Triple(0.07f, 0.045f, 0.06f),
            spawnX = 0f,
            spawnZ = 9.0f,
            spawnYaw = 0f,
            isStoneFootsteps = true,
            stalkerEnabled = true,
            stalkerSpeed = 2.65f,
            stalkerWaypoints = listOf(
                Pair(-7.5f, -7.5f),
                Pair(7.5f, -7.5f),
                Pair(7.5f, 4.5f),
                Pair(-7.5f, 4.5f)
            ),
            floors = floors,
            walls = walls,
            props = props,
            doors = emptyList(),
            interactables = interactables,
            lights = lights,
            triggers = triggers
        )
    }
}
