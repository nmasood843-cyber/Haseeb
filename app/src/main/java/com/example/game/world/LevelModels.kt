package com.example.game.world

enum class MaterialKind {
    WOOD_FLOOR,
    STONE_FLOOR,
    MASONRY_WALL,
    WOOD_PANEL_WALL,
    METAL_WALL,
    LAB_TILE,
    BLOOD_ALTAR,
    GLOW_CYAN,
    GLOW_AMBER,
    GLOW_CRIMSON
}

data class WallBox(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val height: Float = 3.6f,
    val baseY: Float = 0f,
    val material: MaterialKind = MaterialKind.WOOD_PANEL_WALL
)

data class FloorQuad(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val y: Float = 0f,
    val material: MaterialKind = MaterialKind.WOOD_FLOOR,
    val isCeiling: Boolean = false
)

data class PropBox(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val baseY: Float = 0f,
    val height: Float = 1.0f,
    val material: MaterialKind = MaterialKind.WOOD_PANEL_WALL,
    val solid: Boolean = true
)

data class DoorDef(
    val id: String,
    val x: Float,
    val z: Float,
    val width: Float = 1.8f,
    val height: Float = 2.8f,
    val axisAlongZ: Boolean = false,
    val requiredItemId: String? = null,
    val requiredPuzzleId: String? = null,
    val requiredKeypadCode: String? = null,
    val nextLevelIndex: Int? = null,
    val label: String = "Oak Door",
    val material: MaterialKind = MaterialKind.WOOD_PANEL_WALL
)

enum class InteractableKind {
    ITEM_PICKUP,
    LORE_NOTE,
    SYMBOL_SWITCH,
    CRYPT_VALVE,
    LAB_GENERATOR,
    ALTAR_SEAL,
    ALTAR_EXPOSE,
    ESCAPE_GATE
}

data class InteractableDef(
    val id: String,
    val kind: InteractableKind,
    val x: Float,
    val y: Float,
    val z: Float,
    val label: String,
    val payloadId: String = "",
    val colorRgb: Triple<Float, Float, Float> = Triple(0.95f, 0.72f, 0.30f)
)

data class PointLightDef(
    val x: Float,
    val y: Float,
    val z: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val intensity: Float = 1.0f,
    val flicker: Boolean = true
)

data class TriggerZoneDef(
    val id: String,
    val x: Float,
    val z: Float,
    val radius: Float,
    val eventType: TriggerEventType,
    val message: String
)

enum class TriggerEventType {
    WHISPER,
    JUMPSCARE,
    STALKER_APPEAR
}

data class LevelMap(
    val levelIndex: Int,
    val title: String,
    val subtitle: String,
    val fogColor: Triple<Float, Float, Float>,
    val fogDensity: Float,
    val ambientLight: Triple<Float, Float, Float>,
    val spawnX: Float,
    val spawnZ: Float,
    val spawnYaw: Float,
    val isStoneFootsteps: Boolean,
    val stalkerEnabled: Boolean,
    val stalkerSpeed: Float,
    val stalkerWaypoints: List<Pair<Float, Float>>,
    val floors: List<FloorQuad>,
    val walls: List<WallBox>,
    val props: List<PropBox>,
    val doors: List<DoorDef>,
    val interactables: List<InteractableDef>,
    val lights: List<PointLightDef>,
    val triggers: List<TriggerZoneDef>
)
