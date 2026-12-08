package com.example.game.ui3d

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshData(
    val buffer: FloatBuffer,
    val vertexCount: Int
)

object MeshBuilder {

    fun createUnitCube(): MeshData {
        // 6 faces * 2 triangles * 3 vertices * 6 floats (x,y,z,nx,ny,nz)
        val data = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f,  0.5f,  0f, 0f, 1f,
             0.5f, -0.5f,  0.5f,  0f, 0f, 1f,
             0.5f,  0.5f,  0.5f,  0f, 0f, 1f,
            -0.5f, -0.5f,  0.5f,  0f, 0f, 1f,
             0.5f,  0.5f,  0.5f,  0f, 0f, 1f,
            -0.5f,  0.5f,  0.5f,  0f, 0f, 1f,
            // Back (-Z)
             0.5f, -0.5f, -0.5f,  0f, 0f, -1f,
            -0.5f, -0.5f, -0.5f,  0f, 0f, -1f,
            -0.5f,  0.5f, -0.5f,  0f, 0f, -1f,
             0.5f, -0.5f, -0.5f,  0f, 0f, -1f,
            -0.5f,  0.5f, -0.5f,  0f, 0f, -1f,
             0.5f,  0.5f, -0.5f,  0f, 0f, -1f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f,
            -0.5f, -0.5f,  0.5f, -1f, 0f, 0f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f,
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f,
            -0.5f,  0.5f, -0.5f, -1f, 0f, 0f,
            // Right (+X)
             0.5f, -0.5f,  0.5f,  1f, 0f, 0f,
             0.5f, -0.5f, -0.5f,  1f, 0f, 0f,
             0.5f,  0.5f, -0.5f,  1f, 0f, 0f,
             0.5f, -0.5f,  0.5f,  1f, 0f, 0f,
             0.5f,  0.5f, -0.5f,  1f, 0f, 0f,
             0.5f,  0.5f,  0.5f,  1f, 0f, 0f,
            // Top (+Y)
            -0.5f,  0.5f,  0.5f,  0f, 1f, 0f,
             0.5f,  0.5f,  0.5f,  0f, 1f, 0f,
             0.5f,  0.5f, -0.5f,  0f, 1f, 0f,
            -0.5f,  0.5f,  0.5f,  0f, 1f, 0f,
             0.5f,  0.5f, -0.5f,  0f, 1f, 0f,
            -0.5f,  0.5f, -0.5f,  0f, 1f, 0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f,  0f, -1f, 0f,
             0.5f, -0.5f, -0.5f,  0f, -1f, 0f,
             0.5f, -0.5f,  0.5f,  0f, -1f, 0f,
            -0.5f, -0.5f, -0.5f,  0f, -1f, 0f,
             0.5f, -0.5f,  0.5f,  0f, -1f, 0f,
            -0.5f, -0.5f,  0.5f,  0f, -1f, 0f
        )
        return toMesh(data)
    }

    fun createCone(segments: Int = 10): MeshData {
        val list = ArrayList<Float>(segments * 2 * 3 * 6)
        val tipY = 0.5f
        val baseY = -0.5f
        val r = 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val x0 = cos(a0) * r
            val z0 = sin(a0) * r
            val x1 = cos(a1) * r
            val z1 = sin(a1) * r

            val am = (a0 + a1) * 0.5f
            val nx = cos(am)
            val nz = sin(am)
            val ny = 0.5f
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)

            // Side triangle
            addVert(list, 0f, tipY, 0f, nx / nLen, ny / nLen, nz / nLen)
            addVert(list, x1, baseY, z1, nx / nLen, ny / nLen, nz / nLen)
            addVert(list, x0, baseY, z0, nx / nLen, ny / nLen, nz / nLen)

            // Base triangle
            addVert(list, 0f, baseY, 0f, 0f, -1f, 0f)
            addVert(list, x0, baseY, z0, 0f, -1f, 0f)
            addVert(list, x1, baseY, z1, 0f, -1f, 0f)
        }
        return toMesh(list.toFloatArray())
    }

    fun createOctahedron(): MeshData {
        val top = floatArrayOf(0f, 0.5f, 0f)
        val bot = floatArrayOf(0f, -0.5f, 0f)
        val p0 = floatArrayOf(0.5f, 0f, 0f)
        val p1 = floatArrayOf(0f, 0f, 0.5f)
        val p2 = floatArrayOf(-0.5f, 0f, 0f)
        val p3 = floatArrayOf(0f, 0f, -0.5f)

        val list = ArrayList<Float>(8 * 3 * 6)
        addFace(list, top, p1, p0)
        addFace(list, top, p2, p1)
        addFace(list, top, p3, p2)
        addFace(list, top, p0, p3)
        addFace(list, bot, p0, p1)
        addFace(list, bot, p1, p2)
        addFace(list, bot, p2, p3)
        addFace(list, bot, p3, p0)
        return toMesh(list.toFloatArray())
    }

    fun createRing(segments: Int = 24, innerRatio: Float = 0.72f): MeshData {
        val list = ArrayList<Float>(segments * 2 * 3 * 6)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val c0 = cos(a0)
            val s0 = sin(a0)
            val c1 = cos(a1)
            val s1 = sin(a1)

            addVert(list, c0 * innerRatio, 0f, s0 * innerRatio, 0f, 1f, 0f)
            addVert(list, c0, 0f, s0, 0f, 1f, 0f)
            addVert(list, c1, 0f, s1, 0f, 1f, 0f)

            addVert(list, c0 * innerRatio, 0f, s0 * innerRatio, 0f, 1f, 0f)
            addVert(list, c1, 0f, s1, 0f, 1f, 0f)
            addVert(list, c1 * innerRatio, 0f, s1 * innerRatio, 0f, 1f, 0f)
        }
        return toMesh(list.toFloatArray())
    }

    fun createDisc(segments: Int = 18): MeshData {
        val list = ArrayList<Float>(segments * 3 * 6)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            addVert(list, 0f, 0f, 0f, 0f, 1f, 0f)
            addVert(list, cos(a1), 0f, sin(a1), 0f, 1f, 0f)
            addVert(list, cos(a0), 0f, sin(a0), 0f, 1f, 0f)
        }
        return toMesh(list.toFloatArray())
    }

    private fun addFace(list: ArrayList<Float>, a: FloatArray, b: FloatArray, c: FloatArray) {
        val ux = b[0] - a[0]
        val uy = b[1] - a[1]
        val uz = b[2] - a[2]
        val vx = c[0] - a[0]
        val vy = c[1] - a[1]
        val vz = c[2] - a[2]
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        addVert(list, a[0], a[1], a[2], nx, ny, nz)
        addVert(list, b[0], b[1], b[2], nx, ny, nz)
        addVert(list, c[0], c[1], c[2], nx, ny, nz)
    }

    private fun addVert(list: ArrayList<Float>, x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float) {
        list.add(x); list.add(y); list.add(z)
        list.add(nx); list.add(ny); list.add(nz)
    }

    private fun toMesh(data: FloatArray): MeshData {
        val fb = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(data)
        fb.position(0)
        return MeshData(fb, data.size / 6)
    }
}
