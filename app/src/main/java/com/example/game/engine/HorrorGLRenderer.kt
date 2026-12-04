package com.example.game.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.world.DoorDef
import com.example.game.world.LevelMap
import com.example.game.world.MaterialKind
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class EngineFrameSnapshot(
    val playerX: Float,
    val playerZ: Float,
    val playerYaw: Float,
    val playerPitch: Float,
    val stalkerX: Float,
    val stalkerZ: Float,
    val stalkerDistance: Float,
    val nearestPromptId: String?,
    val nearestPromptLabel: String?,
    val nearestDoorId: String?,
    val nearestDoorLabel: String?,
    val dtSeconds: Float,
    val isMoving: Boolean,
    val isSprinting: Boolean
)

class HorrorGLRenderer(
    private val onFrameTick: (EngineFrameSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private var program = 0
    private var textures: Map<MaterialKind, Int> = emptyMap()
    private var stalkerTex = 0

    // Cached static meshes grouped by MaterialKind for current level
    private var staticLevelMeshes: Map<MaterialKind, MeshData> = emptyMap()
    private var unitDoorMesh: MeshData? = null
    private var relicMesh: MeshData? = null
    private var dustMesh: MeshData? = null
    private var stalkerTorsoMesh: MeshData? = null
    private var stalkerHeadMesh: MeshData? = null
    private var stalkerEyeMesh: MeshData? = null
    private var stalkerLimbMesh: MeshData? = null

    @Volatile private var pendingLevel: LevelMap? = null
    @Volatile private var currentLevel: LevelMap? = null

    // Mutable simulation state accessed on GL thread
    private var playerX = 0f
    private var playerZ = 8f
    private var playerYaw = 0f
    private var playerPitch = 0f
    private var headBobPhase = 0f
    private var stepAccumulator = 0f

    // Stalker AI state
    private var stalkerX = 0f
    private var stalkerZ = -10f
    private var stalkerYaw = 0f
    private var stalkerWaypointIdx = 0
    private var stalkerAnimPhase = 0f
    private var stalkerChaseAlertTimer = 0f

    // Door open progress (0f..1f)
    private val doorOpenAnim = mutableMapOf<String, Float>()
    @Volatile var unlockedDoorsSet: Set<String> = emptySet()
    @Volatile var collectedInteractablesSet: Set<String> = emptySet()
    @Volatile var activatedObjectsSet: Set<String> = emptySet()

    // Thread-safe input state from Compose HUD
    @Volatile var moveJoyX = 0f
    @Volatile var moveJoyY = 0f
    @Volatile var isRunning = false
    @Volatile var flashlightOn = true
    @Volatile var flashlightBattery = 100f
    @Volatile var brightnessSetting = 0.55f
    @Volatile var lookSensitivity = 1.0f
    @Volatile var invertY = false
    @Volatile var isPaused = false
    @Volatile var cameraShakeIntensity = 0f

    private var pendingYawDelta = 0f
    private var pendingPitchDelta = 0f
    private val inputLock = Any()

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val viewProjMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)

    private var lastFrameNanos = 0L
    private var totalTimeSec = 0f
    private var aspectRatio = 16f / 9f

    // Uniform locations
    private var uModelLoc = 0
    private var uViewProjLoc = 0
    private var uTextureLoc = 0
    private var uCameraPosLoc = 0
    private var uCameraDirLoc = 0
    private var uFlashlightLoc = 0
    private var uBrightnessLoc = 0
    private var uAmbientLoc = 0
    private var uFogColorLoc = 0
    private var uFogDensityLoc = 0
    private var uEmissiveLoc = 0
    private var uTintLoc = 0
    private var uLightCountLoc = 0
    private val uLightPosLocs = IntArray(6)
    private val uLightColorLocs = IntArray(6)
    private val uLightIntensityLocs = IntArray(6)

    fun loadLevel(
        level: LevelMap,
        spawnX: Float = level.spawnX,
        spawnZ: Float = level.spawnZ,
        yaw: Float = level.spawnYaw,
        pitch: Float = 0f
    ) {
        synchronized(inputLock) {
            playerX = spawnX
            playerZ = spawnZ
            playerYaw = yaw
            playerPitch = pitch
            pendingYawDelta = 0f
            pendingPitchDelta = 0f
            headBobPhase = 0f
            stepAccumulator = 0f
            doorOpenAnim.clear()
            if (level.stalkerWaypoints.isNotEmpty()) {
                val wp = level.stalkerWaypoints.first()
                stalkerX = wp.first
                stalkerZ = wp.second
                stalkerWaypointIdx = 0
            } else {
                stalkerX = 999f
                stalkerZ = 999f
            }
            pendingLevel = level
        }
    }

    fun addLookDelta(dxPixels: Float, dyPixels: Float) {
        synchronized(inputLock) {
            val sens = 0.16f * lookSensitivity
            pendingYawDelta += dxPixels * sens
            val ySign = if (invertY) -1f else 1f
            pendingPitchDelta -= dyPixels * sens * ySign
        }
    }

    fun triggerShake(intensity: Float) {
        cameraShakeIntensity = maxOf(cameraShakeIntensity, intensity)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        program = HorrorShaders.compileProgram()
        textures = ProceduralTextureAtlas.createTextures()
        stalkerTex = ProceduralTextureAtlas.createStalkerTexture()

        uModelLoc = GLES30.glGetUniformLocation(program, "uModel")
        uViewProjLoc = GLES30.glGetUniformLocation(program, "uViewProj")
        uTextureLoc = GLES30.glGetUniformLocation(program, "uTexture")
        uCameraPosLoc = GLES30.glGetUniformLocation(program, "uCameraPos")
        uCameraDirLoc = GLES30.glGetUniformLocation(program, "uCameraDir")
        uFlashlightLoc = GLES30.glGetUniformLocation(program, "uFlashlightPower")
        uBrightnessLoc = GLES30.glGetUniformLocation(program, "uBrightness")
        uAmbientLoc = GLES30.glGetUniformLocation(program, "uAmbientColor")
        uFogColorLoc = GLES30.glGetUniformLocation(program, "uFogColor")
        uFogDensityLoc = GLES30.glGetUniformLocation(program, "uFogDensity")
        uEmissiveLoc = GLES30.glGetUniformLocation(program, "uEmissive")
        uTintLoc = GLES30.glGetUniformLocation(program, "uTint")
        uLightCountLoc = GLES30.glGetUniformLocation(program, "uLightCount")
        for (i in 0 until 6) {
            uLightPosLocs[i] = GLES30.glGetUniformLocation(program, "uLightPos[$i]")
            uLightColorLocs[i] = GLES30.glGetUniformLocation(program, "uLightColor[$i]")
            uLightIntensityLocs[i] = GLES30.glGetUniformLocation(program, "uLightIntensity[$i]")
        }

        buildSharedMeshes()
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        aspectRatio = if (height > 0) width.toFloat() / height.toFloat() else 16f / 9f
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val rawDt = ((now - lastFrameNanos) / 1_000_000_000.0).toFloat()
        lastFrameNanos = now
        val dt = rawDt.coerceIn(0.001f, 0.05f)

        val toLoad = pendingLevel
        if (toLoad != null) {
            rebuildLevelGeometry(toLoad)
            currentLevel = toLoad
            pendingLevel = null
        }

        val level = currentLevel ?: return

        if (!isPaused) {
            totalTimeSec += dt
            updateCameraAndPhysics(level, dt)
            updateStalker(level, dt)
            updateDoors(level, dt)
        }

        renderScene(level)

        // Compute nearest interactable and nearest door in player's forward cone
        val snap = computeInteractionSnapshot(level, dt)
        onFrameTick(snap)
    }

    private fun buildSharedMeshes() {
        unitDoorMesh = MeshBuilder().apply {
            addBox(-0.5f, 0.5f, 0f, 1f, -0.09f, 0.09f, 0.9f)
        }.build()

        relicMesh = MeshBuilder().apply {
            addOctahedron(0.18f, 0.24f)
        }.build()

        dustMesh = MeshBuilder().apply {
            addBox(-0.02f, 0.02f, -0.02f, 0.02f, -0.02f, 0.02f, 1f)
        }.build()

        // 3D Shadow Creature articulated parts
        stalkerTorsoMesh = MeshBuilder().apply {
            addBox(-0.26f, 0.26f, 0.95f, 1.92f, -0.15f, 0.15f, 1f)
            // Tattered cloak strips
            addBox(-0.32f, 0.32f, 0.25f, 1.05f, -0.20f, 0.18f, 1f)
        }.build()
        stalkerHeadMesh = MeshBuilder().apply {
            addBox(-0.17f, 0.17f, 0f, 0.38f, -0.17f, 0.17f, 1f)
        }.build()
        stalkerEyeMesh = MeshBuilder().apply {
            addBox(-0.10f, -0.04f, 0.18f, 0.24f, 0.16f, 0.19f, 1f)
            addBox(0.04f, 0.10f, 0.18f, 0.24f, 0.16f, 0.19f, 1f)
        }.build()
        stalkerLimbMesh = MeshBuilder().apply {
            addBox(-0.07f, 0.07f, -0.92f, 0f, -0.07f, 0.07f, 1f)
        }.build()
    }

    private fun rebuildLevelGeometry(level: LevelMap) {
        staticLevelMeshes.values.forEach { it.release() }
        val builders = mutableMapOf<MaterialKind, MeshBuilder>()
        fun builderFor(kind: MaterialKind) = builders.getOrPut(kind) { MeshBuilder() }

        for (f in level.floors) {
            builderFor(f.material).addHorizontalPlane(
                f.minX, f.maxX, f.minZ, f.maxZ, f.y, normalUp = !f.isCeiling, uvScale = 0.45f
            )
        }
        for (w in level.walls) {
            builderFor(w.material).addBox(w.minX, w.maxX, w.baseY, w.baseY + w.height, w.minZ, w.maxZ, 0.45f)
        }
        for (p in level.props) {
            builderFor(p.material).addBox(p.minX, p.maxX, p.baseY, p.baseY + p.height, p.minZ, p.maxZ, 0.6f)
        }

        staticLevelMeshes = builders.mapValues { it.value.build() }
    }

    private fun updateCameraAndPhysics(level: LevelMap, dt: Float) {
        synchronized(inputLock) {
            playerYaw = (playerYaw + pendingYawDelta) % 360f
            playerPitch = (playerPitch + pendingPitchDelta).coerceIn(-68f, 68f)
            pendingYawDelta = 0f
            pendingPitchDelta = 0f
        }

        val yawRad = Math.toRadians(playerYaw.toDouble())
        val forwardX = sin(yawRad).toFloat()
        val forwardZ = -cos(yawRad).toFloat()
        val rightX = cos(yawRad).toFloat()
        val rightZ = sin(yawRad).toFloat()

        // Joystick Y: positive up = forward, Joystick X: positive right = strafe right
        val moveInputLen = sqrt(moveJoyX * moveJoyX + moveJoyY * moveJoyY)
        if (moveInputLen > 0.08f) {
            val baseSpeed = if (isRunning) 5.1f else 2.85f
            val vx = (forwardX * moveJoyY + rightX * moveJoyX) * baseSpeed
            val vz = (forwardZ * moveJoyY + rightZ * moveJoyX) * baseSpeed

            val nextX = playerX + vx * dt
            val nextZ = playerZ + vz * dt

            // Axis-separated circle collision for silky-smooth wall sliding
            if (!collides(level, nextX, playerZ, 0.38f)) {
                playerX = nextX
            }
            if (!collides(level, playerX, nextZ, 0.38f)) {
                playerZ = nextZ
            }

            val bobFreq = if (isRunning) 12.5f else 7.2f
            headBobPhase += dt * bobFreq * moveInputLen.coerceAtMost(1f)
            stepAccumulator += dt * (if (isRunning) 2.6f else 1.55f)
        } else {
            headBobPhase += dt * 1.4f
        }

        if (cameraShakeIntensity > 0f) {
            cameraShakeIntensity = (cameraShakeIntensity - dt * 1.8f).coerceAtLeast(0f)
        }
    }

    private fun collides(level: LevelMap, cx: Float, cz: Float, radius: Float): Boolean {
        for (w in level.walls) {
            if (circleIntersectsRect(cx, cz, radius, w.minX, w.maxX, w.minZ, w.maxZ)) return true
        }
        for (p in level.props) {
            if (p.solid && circleIntersectsRect(cx, cz, radius, p.minX, p.maxX, p.minZ, p.maxZ)) return true
        }
        for (d in level.doors) {
            val anim = doorOpenAnim[d.id] ?: 0f
            if (anim < 0.7f) {
                val halfW = d.width * 0.5f
                val halfT = 0.14f
                val minX = if (d.axisAlongZ) d.x - halfT else d.x - halfW
                val maxX = if (d.axisAlongZ) d.x + halfT else d.x + halfW
                val minZ = if (d.axisAlongZ) d.z - halfW else d.z - halfT
                val maxZ = if (d.axisAlongZ) d.z + halfW else d.z + halfT
                if (circleIntersectsRect(cx, cz, radius, minX, maxX, minZ, maxZ)) return true
            }
        }
        return false
    }

    private fun circleIntersectsRect(
        cx: Float, cz: Float, r: Float,
        minX: Float, maxX: Float, minZ: Float, maxZ: Float
    ): Boolean {
        val closestX = cx.coerceIn(minX, maxX)
        val closestZ = cz.coerceIn(minZ, maxZ)
        val dx = cx - closestX
        val dz = cz - closestZ
        return dx * dx + dz * dz < r * r
    }

    private fun updateStalker(level: LevelMap, dt: Float) {
        if (!level.stalkerEnabled || level.stalkerWaypoints.isEmpty()) return

        val dxToPlayer = playerX - stalkerX
        val dzToPlayer = playerZ - stalkerZ
        val distToPlayer = sqrt(dxToPlayer * dxToPlayer + dzToPlayer * dzToPlayer)

        // Detection radius increases when flashlight is on or player is sprinting
        val detectRange = when {
            isRunning && flashlightOn && flashlightBattery > 0f -> 11.5f
            flashlightOn && flashlightBattery > 0f -> 8.5f
            isRunning -> 8.0f
            else -> 4.8f
        }

        val chasing = distToPlayer < detectRange
        if (chasing) {
            stalkerChaseAlertTimer = 3.0f
        } else if (stalkerChaseAlertTimer > 0f) {
            stalkerChaseAlertTimer -= dt
        }

        val targetX: Float
        val targetZ: Float
        if (chasing || stalkerChaseAlertTimer > 0f) {
            targetX = playerX
            targetZ = playerZ
        } else {
            val wp = level.stalkerWaypoints[stalkerWaypointIdx % level.stalkerWaypoints.size]
            targetX = wp.first
            targetZ = wp.second
            val dWp = sqrt((targetX - stalkerX) * (targetX - stalkerX) + (targetZ - stalkerZ) * (targetZ - stalkerZ))
            if (dWp < 0.7f) {
                stalkerWaypointIdx = (stalkerWaypointIdx + 1) % level.stalkerWaypoints.size
            }
        }

        val tx = targetX - stalkerX
        val tz = targetZ - stalkerZ
        val len = sqrt(tx * tx + tz * tz)
        if (len > 0.05f) {
            val speed = if (chasing) level.stalkerSpeed * 1.18f else level.stalkerSpeed * 0.72f
            val vx = (tx / len) * speed
            val vz = (tz / len) * speed
            val nx = stalkerX + vx * dt
            val nz = stalkerZ + vz * dt
            if (!collides(level, nx, stalkerZ, 0.35f)) stalkerX = nx
            if (!collides(level, stalkerX, nz, 0.35f)) stalkerZ = nz
            stalkerYaw = Math.toDegrees(kotlin.math.atan2(tx.toDouble(), -tz.toDouble())).toFloat()
            stalkerAnimPhase += dt * (if (chasing) 7.5f else 4.2f)
        }
    }

    private fun updateDoors(level: LevelMap, dt: Float) {
        val unlocked = unlockedDoorsSet
        for (d in level.doors) {
            val target = if (d.id in unlocked) 1f else 0f
            val current = doorOpenAnim[d.id] ?: 0f
            if (current != target) {
                val step = dt * 2.2f
                doorOpenAnim[d.id] = if (current < target) minOf(1f, current + step) else maxOf(0f, current - step)
            }
        }
    }

    private fun renderScene(level: LevelMap) {
        GLES30.glClearColor(level.fogColor.first, level.fogColor.second, level.fogColor.third, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(program)

        val yawRad = Math.toRadians(playerYaw.toDouble())
        val pitchRad = Math.toRadians(playerPitch.toDouble())
        val dirX = (sin(yawRad) * cos(pitchRad)).toFloat()
        val dirY = sin(pitchRad).toFloat()
        val dirZ = (-cos(yawRad) * cos(pitchRad)).toFloat()

        val moveLen = sqrt(moveJoyX * moveJoyX + moveJoyY * moveJoyY).coerceAtMost(1f)
        val bobAmp = if (moveLen > 0.08f) (if (isRunning) 0.065f else 0.038f) else 0.008f
        val shakeX = if (cameraShakeIntensity > 0f) sin(totalTimeSec * 48f) * cameraShakeIntensity * 0.08f else 0f
        val shakeY = if (cameraShakeIntensity > 0f) cos(totalTimeSec * 53f) * cameraShakeIntensity * 0.08f else 0f

        val eyeX = playerX + shakeX
        val eyeY = 1.66f + sin(headBobPhase) * bobAmp + shakeY
        val eyeZ = playerZ

        val fov = if (isRunning && moveLen > 0.2f) 69f else 64f
        Matrix.perspectiveM(projMatrix, 0, fov, aspectRatio, 0.1f, 55f)
        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX, eyeY, eyeZ,
            eyeX + dirX, eyeY + dirY, eyeZ + dirZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(viewProjMatrix, 0, projMatrix, 0, viewMatrix, 0)
        GLES30.glUniformMatrix4fv(uViewProjLoc, 1, false, viewProjMatrix, 0)

        GLES30.glUniform3f(uCameraPosLoc, eyeX, eyeY, eyeZ)
        GLES30.glUniform3f(uCameraDirLoc, dirX, dirY, dirZ)

        // Flashlight power with subtle creepy flicker at low battery or stalker proximity
        val stalkerDist = sqrt((stalkerX - playerX) * (stalkerX - playerX) + (stalkerZ - playerZ) * (stalkerZ - playerZ))
        var flashPower = if (flashlightOn && flashlightBattery > 0.5f) {
            val batteryFactor = (0.45f + 0.55f * (flashlightBattery / 100f)).coerceIn(0.35f, 1.0f)
            if (flashlightBattery < 22f || (level.stalkerEnabled && stalkerDist < 5.5f)) {
                val flicker = if (sin(totalTimeSec * 31.0) * sin(totalTimeSec * 19.0) > 0.48) 0.28f else 1.0f
                batteryFactor * flicker
            } else {
                batteryFactor
            }
        } else 0f

        GLES30.glUniform1f(uFlashlightLoc, flashPower)
        GLES30.glUniform1f(uBrightnessLoc, brightnessSetting)
        GLES30.glUniform3f(uAmbientLoc, level.ambientLight.first, level.ambientLight.second, level.ambientLight.third)
        GLES30.glUniform3f(uFogColorLoc, level.fogColor.first, level.fogColor.second, level.fogColor.third)
        GLES30.glUniform1f(uFogDensityLoc, level.fogDensity)

        // Bind up to 6 flickering point lights
        val lightCount = level.lights.size.coerceAtMost(6)
        GLES30.glUniform1i(uLightCountLoc, lightCount)
        for (i in 0 until lightCount) {
            val l = level.lights[i]
            val flick = if (l.flicker) {
                0.86f + 0.14f * sin(totalTimeSec * (5.5f + i * 1.7f) + i * 2.1f)
            } else 1f
            GLES30.glUniform3f(uLightPosLocs[i], l.x, l.y, l.z)
            GLES30.glUniform3f(uLightColorLocs[i], l.r, l.g, l.b)
            GLES30.glUniform1f(uLightIntensityLocs[i], l.intensity * flick)
        }

        // Draw static architecture grouped by material
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glUniform1i(uTextureLoc, 0)
        Matrix.setIdentityM(modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)

        for ((kind, mesh) in staticLevelMeshes) {
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures[kind] ?: 0)
            val emissive = when (kind) {
                MaterialKind.GLOW_CYAN -> Triple(0.08f, 0.36f, 0.44f)
                MaterialKind.GLOW_AMBER -> Triple(0.32f, 0.20f, 0.05f)
                MaterialKind.GLOW_CRIMSON -> Triple(0.36f, 0.05f, 0.08f)
                else -> Triple(0f, 0f, 0f)
            }
            GLES30.glUniform3f(uEmissiveLoc, emissive.first, emissive.second, emissive.third)
            GLES30.glUniform3f(uTintLoc, 1f, 1f, 1f)
            mesh.draw()
        }

        // Draw animated Doors
        drawDoors(level)

        // Draw floating Interactables / Keys / Notes / Switches
        drawInteractables(level)

        // Draw 3D Shadow Creature
        if (level.stalkerEnabled) {
            drawStalker()
        }

        // Draw floating atmospheric dust motes
        drawDustMotes()
    }

    private fun drawDoors(level: LevelMap) {
        val doorMesh = unitDoorMesh ?: return
        GLES30.glUniform3f(uEmissiveLoc, 0f, 0f, 0f)
        for (d in level.doors) {
            val openFrac = doorOpenAnim[d.id] ?: 0f
            val baseYaw = if (d.axisAlongZ) 90f else 0f
            val swingAngle = openFrac * 88f

            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures[d.material] ?: 0)
            if (d.nextLevelIndex != null) {
                GLES30.glUniform3f(uTintLoc, 1.0f, 0.90f, 0.78f)
            } else {
                GLES30.glUniform3f(uTintLoc, 0.92f, 0.88f, 0.85f)
            }

            // Pivot around hinge at one side of the doorway
            Matrix.setIdentityM(modelMatrix, 0)
            val halfW = d.width * 0.5f
            val hingeX = if (d.axisAlongZ) d.x else d.x - halfW
            val hingeZ = if (d.axisAlongZ) d.z - halfW else d.z
            Matrix.translateM(modelMatrix, 0, hingeX, 0f, hingeZ)
            Matrix.rotateM(modelMatrix, 0, baseYaw + swingAngle, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, halfW, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, d.width, d.height, 1f)
            GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
            doorMesh.draw()
        }
    }

    private fun drawInteractables(level: LevelMap) {
        val mesh = relicMesh ?: return
        val collected = collectedInteractablesSet
        val activated = activatedObjectsSet
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures[MaterialKind.GLOW_AMBER] ?: 0)
        for (item in level.interactables) {
            if (item.id in collected) continue
            val isActivated = item.id in activated
            val bob = sin(totalTimeSec * 2.6f + item.x) * 0.06f
            val rot = (totalTimeSec * 55f) % 360f

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, item.x, item.y + bob, item.z)
            Matrix.rotateM(modelMatrix, 0, rot, 0f, 1f, 0f)
            GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)

            val (r, g, b) = if (isActivated) Triple(0.25f, 0.95f, 0.45f) else item.colorRgb
            GLES30.glUniform3f(uTintLoc, r, g, b)
            GLES30.glUniform3f(uEmissiveLoc, r * 0.42f, g * 0.42f, b * 0.42f)
            mesh.draw()
        }
    }

    private fun drawStalker() {
        val torso = stalkerTorsoMesh ?: return
        val head = stalkerHeadMesh ?: return
        val eye = stalkerEyeMesh ?: return
        val limb = stalkerLimbMesh ?: return

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, stalkerTex)
        GLES30.glUniform3f(uTintLoc, 0.28f, 0.25f, 0.34f)
        GLES30.glUniform3f(uEmissiveLoc, 0.02f, 0.01f, 0.03f)

        val hover = sin(stalkerAnimPhase * 2f) * 0.05f
        // Torso
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, stalkerX, hover, stalkerZ)
        Matrix.rotateM(modelMatrix, 0, stalkerYaw, 0f, 1f, 0f)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        torso.draw()

        // Head
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, stalkerX, 1.92f + hover, stalkerZ)
        Matrix.rotateM(modelMatrix, 0, stalkerYaw, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, sin(stalkerAnimPhase * 0.7f) * 8f, 0f, 0f, 1f)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        head.draw()

        // Glowing crimson eyes
        GLES30.glUniform3f(uTintLoc, 1f, 0.18f, 0.22f)
        GLES30.glUniform3f(uEmissiveLoc, 1.2f, 0.16f, 0.22f)
        eye.draw()

        // Swinging Arms
        GLES30.glUniform3f(uTintLoc, 0.22f, 0.20f, 0.28f)
        GLES30.glUniform3f(uEmissiveLoc, 0.01f, 0.01f, 0.02f)
        val armSwing = sin(stalkerAnimPhase) * 32f
        for (side in listOf(-1f, 1f)) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, stalkerX, 1.85f + hover, stalkerZ)
            Matrix.rotateM(modelMatrix, 0, stalkerYaw, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, side * 0.34f, 0f, 0f)
            Matrix.rotateM(modelMatrix, 0, side * armSwing, 1f, 0f, 0f)
            GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
            limb.draw()
        }
    }

    private fun drawDustMotes() {
        val mesh = dustMesh ?: return
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures[MaterialKind.GLOW_AMBER] ?: 0)
        GLES30.glUniform3f(uTintLoc, 0.75f, 0.78f, 0.85f)
        GLES30.glUniform3f(uEmissiveLoc, 0.22f, 0.24f, 0.30f)
        for (i in 0 until 18) {
            val angle = i * 1.37f + totalTimeSec * 0.12f
            val dist = 1.6f + (i % 5) * 1.4f
            val px = playerX + cos(angle) * dist
            val pz = playerZ + sin(angle) * dist
            val py = 0.6f + ((i * 0.37f + totalTimeSec * 0.18f) % 2.4f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, px, py, pz)
            GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
            mesh.draw()
        }
    }

    private fun computeInteractionSnapshot(level: LevelMap, dt: Float): EngineFrameSnapshot {
        val collected = collectedInteractablesSet
        var bestInteractId: String? = null
        var bestInteractLabel: String? = null
        var bestInteractDist = 2.65f

        for (item in level.interactables) {
            if (item.id in collected) continue
            val dx = item.x - playerX
            val dz = item.z - playerZ
            val dist = sqrt(dx * dx + dz * dz)
            if (dist < bestInteractDist) {
                bestInteractDist = dist
                bestInteractId = item.id
                bestInteractLabel = item.label
            }
        }

        var bestDoorId: String? = null
        var bestDoorLabel: String? = null
        var bestDoorDist = 2.65f
        for (d in level.doors) {
            val dx = d.x - playerX
            val dz = d.z - playerZ
            val dist = sqrt(dx * dx + dz * dz)
            if (dist < bestDoorDist) {
                bestDoorDist = dist
                bestDoorId = d.id
                bestDoorLabel = d.label
            }
        }

        val stalkerDist = if (level.stalkerEnabled) {
            sqrt((stalkerX - playerX) * (stalkerX - playerX) + (stalkerZ - playerZ) * (stalkerZ - playerZ))
        } else 999f

        val moveLen = sqrt(moveJoyX * moveJoyX + moveJoyY * moveJoyY)
        return EngineFrameSnapshot(
            playerX = playerX,
            playerZ = playerZ,
            playerYaw = playerYaw,
            playerPitch = playerPitch,
            stalkerX = stalkerX,
            stalkerZ = stalkerZ,
            stalkerDistance = stalkerDist,
            nearestPromptId = bestInteractId,
            nearestPromptLabel = bestInteractLabel,
            nearestDoorId = bestDoorId,
            nearestDoorLabel = bestDoorLabel,
            dtSeconds = dt,
            isMoving = moveLen > 0.1f,
            isSprinting = moveLen > 0.1f && isRunning
        )
    }
}
