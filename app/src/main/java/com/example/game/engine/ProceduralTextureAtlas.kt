package com.example.game.engine

import android.opengl.GLES30
import com.example.game.world.MaterialKind
import java.nio.ByteBuffer
import kotlin.math.abs
import kotlin.math.sin

object ProceduralTextureAtlas {
    private const val TEX_SIZE = 256

    fun createTextures(): Map<MaterialKind, Int> {
        val result = mutableMapOf<MaterialKind, Int>()
        MaterialKind.entries.forEach { kind ->
            result[kind] = generateTextureFor(kind)
        }
        return result
    }

    fun createStalkerTexture(): Int {
        val pixels = ByteArray(TEX_SIZE * TEX_SIZE * 4)
        for (y in 0 until TEX_SIZE) {
            for (x in 0 until TEX_SIZE) {
                val n = fbm(x * 0.08f, y * 0.08f)
                val vein = abs(sin((x * 0.05f + n * 4f).toDouble())).toFloat()
                val shade = (10 + n * 22 + vein * 14).toInt().coerceIn(4, 48)
                val idx = (y * TEX_SIZE + x) * 4
                pixels[idx] = shade.toByte()
                pixels[idx + 1] = (shade + 2).coerceAtMost(55).toByte()
                pixels[idx + 2] = (shade + 8).coerceAtMost(65).toByte()
                pixels[idx + 3] = 255.toByte()
            }
        }
        return uploadRgbaTexture(pixels, TEX_SIZE, TEX_SIZE)
    }

    private fun generateTextureFor(kind: MaterialKind): Int {
        val pixels = ByteArray(TEX_SIZE * TEX_SIZE * 4)
        for (y in 0 until TEX_SIZE) {
            for (x in 0 until TEX_SIZE) {
                val idx = (y * TEX_SIZE + x) * 4
                var r = 40
                var g = 40
                var b = 40
                val n = fbm(x * 0.05f, y * 0.05f)
                val fine = hashNoise(x, y)

                when (kind) {
                    MaterialKind.WOOD_FLOOR -> {
                        val plankY = y % 32
                        val plankIdx = y / 32
                        val stagger = (plankIdx * 73) % 128
                        val plankX = (x + stagger) % 128
                        val seam = plankY < 2 || plankX < 2
                        val grain = sin((y * 0.45f + n * 6.0f).toDouble()).toFloat() * 0.5f + 0.5f
                        val base = if (seam) 0.25f else (0.58f + grain * 0.28f + fine * 0.1f)
                        r = (78 * base).toInt()
                        g = (50 * base).toInt()
                        b = (32 * base).toInt()
                    }
                    MaterialKind.WOOD_PANEL_WALL -> {
                        val panelX = x % 64
                        val panelY = y % 128
                        val trim = panelX < 4 || panelX > 59 || panelY < 5 || panelY > 122
                        val innerBevel = (panelX in 12..52) && (panelY in 16..112)
                        val grain = sin((x * 0.35f + n * 4.5f).toDouble()).toFloat() * 0.5f + 0.5f
                        val factor = when {
                            trim -> 0.42f
                            innerBevel -> 0.88f + grain * 0.18f
                            else -> 0.65f + grain * 0.15f
                        }
                        r = (84 * factor + fine * 10).toInt()
                        g = (56 * factor + fine * 8).toInt()
                        b = (38 * factor + fine * 6).toInt()
                    }
                    MaterialKind.STONE_FLOOR -> {
                        val cellX = x % 64
                        val cellY = y % 64
                        val mortar = cellX < 3 || cellY < 3
                        val damp = if (n > 0.55f) 0.78f else 1.0f
                        val base = (if (mortar) 0.32f else (0.65f + n * 0.35f + fine * 0.1f)) * damp
                        r = (66 * base).toInt()
                        g = (70 * base).toInt()
                        b = (74 * base).toInt()
                    }
                    MaterialKind.MASONRY_WALL -> {
                        val row = y / 32
                        val offset = if (row % 2 == 0) 0 else 32
                        val bx = (x + offset) % 64
                        val by = y % 32
                        val mortar = bx < 3 || by < 3
                        val moss = if (n > 0.68f && !mortar) 14 else 0
                        val base = if (mortar) 0.34f else (0.58f + n * 0.38f + fine * 0.12f)
                        r = (78 * base).toInt()
                        g = (76 * base + moss).toInt()
                        b = (82 * base).toInt()
                    }
                    MaterialKind.METAL_WALL -> {
                        val px = x % 64
                        val py = y % 64
                        val seam = px < 2 || py < 2
                        val rivet = ((px == 8 || px == 56) && (py == 8 || py == 56))
                        val rust = if (n > 0.62f) 24 else 0
                        val base = when {
                            seam -> 0.35f
                            rivet -> 1.15f
                            else -> 0.65f + n * 0.22f + fine * 0.12f
                        }
                        r = (76 * base + rust).toInt()
                        g = (82 * base + rust * 0.4f).toInt()
                        b = (92 * base).toInt()
                    }
                    MaterialKind.LAB_TILE -> {
                        val tx = x % 32
                        val ty = y % 32
                        val grid = tx < 2 || ty < 2
                        val base = if (grid) 0.40f else (0.85f + n * 0.15f + fine * 0.06f)
                        r = (82 * base).toInt()
                        g = (104 * base).toInt()
                        b = (112 * base).toInt()
                    }
                    MaterialKind.BLOOD_ALTAR -> {
                        val rune = ((x - 128) * (x - 128) + (y - 128) * (y - 128)) in 2800..3400
                        val base = 0.45f + n * 0.35f
                        r = if (rune) 210 else (82 * base).toInt()
                        g = if (rune) 42 else (24 * base).toInt()
                        b = if (rune) 48 else (28 * base).toInt()
                    }
                    MaterialKind.GLOW_CYAN -> {
                        val pulse = sin((y * 0.18f + n * 3f).toDouble()).toFloat() * 0.25f + 0.75f
                        r = (48 * pulse).toInt()
                        g = (195 * pulse).toInt()
                        b = (225 * pulse).toInt()
                    }
                    MaterialKind.GLOW_AMBER -> {
                        val pulse = 0.75f + n * 0.25f
                        r = (235 * pulse).toInt()
                        g = (165 * pulse).toInt()
                        b = (55 * pulse).toInt()
                    }
                    MaterialKind.GLOW_CRIMSON -> {
                        val pulse = 0.75f + n * 0.25f
                        r = (220 * pulse).toInt()
                        g = (42 * pulse).toInt()
                        b = (55 * pulse).toInt()
                    }
                }

                pixels[idx] = r.coerceIn(0, 255).toByte()
                pixels[idx + 1] = g.coerceIn(0, 255).toByte()
                pixels[idx + 2] = b.coerceIn(0, 255).toByte()
                pixels[idx + 3] = 255.toByte()
            }
        }
        return uploadRgbaTexture(pixels, TEX_SIZE, TEX_SIZE)
    }

    private fun uploadRgbaTexture(pixels: ByteArray, width: Int, height: Int): Int {
        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        val texId = texIds[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)

        val buf = ByteBuffer.allocateDirect(pixels.size).apply {
            put(pixels)
            position(0)
        }
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D,
            0,
            GLES30.GL_RGBA,
            width,
            height,
            0,
            GLES30.GL_RGBA,
            GLES30.GL_UNSIGNED_BYTE,
            buf
        )
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        return texId
    }

    private fun hashNoise(x: Int, y: Int): Float {
        var n = x * 374761393 + y * 668265263
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0x7fffffff) / 2147483647.0f
    }

    private fun smoothNoise(x: Float, y: Float): Float {
        val ix = kotlin.math.floor(x.toDouble()).toInt()
        val iy = kotlin.math.floor(y.toDouble()).toInt()
        val fx = x - ix
        val fy = y - iy
        val ux = fx * fx * (3f - 2f * fx)
        val uy = fy * fy * (3f - 2f * fy)
        val a = hashNoise(ix, iy)
        val b = hashNoise(ix + 1, iy)
        val c = hashNoise(ix, iy + 1)
        val d = hashNoise(ix + 1, iy + 1)
        return (a + (b - a) * ux) + ((c - a) + (a - b - c + d) * ux) * uy
    }

    private fun fbm(x: Float, y: Float): Float {
        var sum = 0f
        var amp = 0.5f
        var freq = 1f
        for (i in 0 until 3) {
            sum += amp * smoothNoise(x * freq, y * freq)
            freq *= 2.02f
            amp *= 0.5f
        }
        return sum
    }
}
