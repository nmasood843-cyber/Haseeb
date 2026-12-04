package com.example.game.engine

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

class MeshData(
    val vaoId: Int,
    val vboId: Int,
    val vertexCount: Int
) {
    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, vertexCount)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

class MeshBuilder {
    private val floats = ArrayList<Float>(4096)

    fun addBox(
        minX: Float, maxX: Float,
        minY: Float, maxY: Float,
        minZ: Float, maxZ: Float,
        uvScale: Float = 0.5f
    ) {
        val dx = (maxX - minX) * uvScale
        val dy = (maxY - minY) * uvScale
        val dz = (maxZ - minZ) * uvScale

        // Front (+Z)
        addQuad(
            minX, minY, maxZ, 0f, 0f, 1f, 0f, dy,
            maxX, minY, maxZ, 0f, 0f, 1f, dx, dy,
            maxX, maxY, maxZ, 0f, 0f, 1f, dx, 0f,
            minX, maxY, maxZ, 0f, 0f, 1f, 0f, 0f
        )
        // Back (-Z)
        addQuad(
            maxX, minY, minZ, 0f, 0f, -1f, 0f, dy,
            minX, minY, minZ, 0f, 0f, -1f, dx, dy,
            minX, maxY, minZ, 0f, 0f, -1f, dx, 0f,
            maxX, maxY, minZ, 0f, 0f, -1f, 0f, 0f
        )
        // Left (-X)
        addQuad(
            minX, minY, minZ, -1f, 0f, 0f, 0f, dy,
            minX, minY, maxZ, -1f, 0f, 0f, dz, dy,
            minX, maxY, maxZ, -1f, 0f, 0f, dz, 0f,
            minX, maxY, minZ, -1f, 0f, 0f, 0f, 0f
        )
        // Right (+X)
        addQuad(
            maxX, minY, maxZ, 1f, 0f, 0f, 0f, dy,
            maxX, minY, minZ, 1f, 0f, 0f, dz, dy,
            maxX, maxY, minZ, 1f, 0f, 0f, dz, 0f,
            maxX, maxY, maxZ, 1f, 0f, 0f, 0f, 0f
        )
        // Top (+Y)
        addQuad(
            minX, maxY, maxZ, 0f, 1f, 0f, 0f, dz,
            maxX, maxY, maxZ, 0f, 1f, 0f, dx, dz,
            maxX, maxY, minZ, 0f, 1f, 0f, dx, 0f,
            minX, maxY, minZ, 0f, 1f, 0f, 0f, 0f
        )
        // Bottom (-Y)
        addQuad(
            minX, minY, minZ, 0f, -1f, 0f, 0f, dz,
            maxX, minY, minZ, 0f, -1f, 0f, dx, dz,
            maxX, minY, maxZ, 0f, -1f, 0f, dx, 0f,
            minX, minY, maxZ, 0f, -1f, 0f, 0f, 0f
        )
    }

    fun addHorizontalPlane(
        minX: Float, maxX: Float,
        minZ: Float, maxZ: Float,
        y: Float,
        normalUp: Boolean,
        uvScale: Float = 0.5f
    ) {
        val dx = (maxX - minX) * uvScale
        val dz = (maxZ - minZ) * uvScale
        if (normalUp) {
            addQuad(
                minX, y, maxZ, 0f, 1f, 0f, 0f, dz,
                maxX, y, maxZ, 0f, 1f, 0f, dx, dz,
                maxX, y, minZ, 0f, 1f, 0f, dx, 0f,
                minX, y, minZ, 0f, 1f, 0f, 0f, 0f
            )
        } else {
            addQuad(
                minX, y, minZ, 0f, -1f, 0f, 0f, dz,
                maxX, y, minZ, 0f, -1f, 0f, dx, dz,
                maxX, y, maxZ, 0f, -1f, 0f, dx, 0f,
                minX, y, maxZ, 0f, -1f, 0f, 0f, 0f
            )
        }
    }

    fun addOctahedron(radius: Float, height: Float) {
        val r = radius
        val h = height
        // Top pyramid
        addTri(0f, h, 0f, -r, 0f, r, r, 0f, r, 0f, 0.7f, 0.7f)
        addTri(0f, h, 0f, r, 0f, r, r, 0f, -r, 0.7f, 0.7f, 0f)
        addTri(0f, h, 0f, r, 0f, -r, -r, 0f, -r, 0f, 0.7f, -0.7f)
        addTri(0f, h, 0f, -r, 0f, -r, -r, 0f, r, -0.7f, 0.7f, 0f)
        // Bottom pyramid
        addTri(0f, -h, 0f, r, 0f, r, -r, 0f, r, 0f, -0.7f, 0.7f)
        addTri(0f, -h, 0f, r, 0f, -r, r, 0f, r, 0.7f, -0.7f, 0f)
        addTri(0f, -h, 0f, -r, 0f, -r, r, 0f, -r, 0f, -0.7f, -0.7f)
        addTri(0f, -h, 0f, -r, 0f, r, -r, 0f, -r, -0.7f, -0.7f, 0f)
    }

    private fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        pushVertex(x1, y1, z1, nx, ny, nz, 0.5f, 0f)
        pushVertex(x2, y2, z2, nx, ny, nz, 0f, 1f)
        pushVertex(x3, y3, z3, nx, ny, nz, 1f, 1f)
    }

    private fun addQuad(
        x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float, u1: Float, v1: Float,
        x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float, u2: Float, v2: Float,
        x3: Float, y3: Float, z3: Float, nx3: Float, ny3: Float, nz3: Float, u3: Float, v3: Float,
        x4: Float, y4: Float, z4: Float, nx4: Float, ny4: Float, nz4: Float, u4: Float, v4: Float
    ) {
        pushVertex(x1, y1, z1, nx1, ny1, nz1, u1, v1)
        pushVertex(x2, y2, z2, nx2, ny2, nz2, u2, v2)
        pushVertex(x3, y3, z3, nx3, ny3, nz3, u3, v3)

        pushVertex(x1, y1, z1, nx1, ny1, nz1, u1, v1)
        pushVertex(x3, y3, z3, nx3, ny3, nz3, u3, v3)
        pushVertex(x4, y4, z4, nx4, ny4, nz4, u4, v4)
    }

    private fun pushVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float
    ) {
        floats.add(x); floats.add(y); floats.add(z)
        floats.add(nx); floats.add(ny); floats.add(nz)
        floats.add(u); floats.add(v)
    }

    fun build(): MeshData {
        val arr = floats.toFloatArray()
        val buf: FloatBuffer = ByteBuffer.allocateDirect(arr.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(arr); position(0) }

        val vaos = IntArray(1)
        val vbos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        GLES30.glGenBuffers(1, vbos, 0)

        GLES30.glBindVertexArray(vaos[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbos[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, arr.size * 4, buf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
        return MeshData(vaos[0], vbos[0], arr.size / 8)
    }
}
