package com.example.game.ui3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Interleaved 3D mesh buffer: 8 floats per vertex (x, y, z, nx, ny, nz, u, v).
 * Supports GPU Vertex Buffer Object (VBO) upload for high-framerate rendering.
 */
class MeshData(
    val buffer: FloatBuffer,
    val vertexCount: Int
) {
    var vboId: Int = 0
        private set

    fun uploadToGpu() {
        if (vboId != 0) return
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        if (ids[0] != 0) {
            vboId = ids[0]
            buffer.position(0)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
            GLES20.glBufferData(
                GLES20.GL_ARRAY_BUFFER,
                buffer.capacity() * 4,
                buffer,
                GLES20.GL_STATIC_DRAW
            )
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        }
    }
}

object MeshBuilder {

    const val FLOATS_PER_VERTEX = 8
    const val STRIDE_BYTES = FLOATS_PER_VERTEX * 4

    fun createUnitCube(): MeshData {
        // 6 faces * 2 triangles * 3 vertices * 8 floats (x, y, z, nx, ny, nz, u, v)
        val data = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f,  0.5f,  0f, 0f, 1f,  0f, 1f,
             0.5f, -0.5f,  0.5f,  0f, 0f, 1f,  1f, 1f,
             0.5f,  0.5f,  0.5f,  0f, 0f, 1f,  1f, 0f,
            -0.5f, -0.5f,  0.5f,  0f, 0f, 1f,  0f, 1f,
             0.5f,  0.5f,  0.5f,  0f, 0f, 1f,  1f, 0f,
            -0.5f,  0.5f,  0.5f,  0f, 0f, 1f,  0f, 0f,
            // Back (-Z)
             0.5f, -0.5f, -0.5f,  0f, 0f, -1f, 0f, 1f,
            -0.5f, -0.5f, -0.5f,  0f, 0f, -1f, 1f, 1f,
            -0.5f,  0.5f, -0.5f,  0f, 0f, -1f, 1f, 0f,
             0.5f, -0.5f, -0.5f,  0f, 0f, -1f, 0f, 1f,
            -0.5f,  0.5f, -0.5f,  0f, 0f, -1f, 1f, 0f,
             0.5f,  0.5f, -0.5f,  0f, 0f, -1f, 0f, 0f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f,  0f, 1f,
            -0.5f, -0.5f,  0.5f, -1f, 0f, 0f,  1f, 1f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f,  1f, 0f,
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f,  0f, 1f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f,  1f, 0f,
            -0.5f,  0.5f, -0.5f, -1f, 0f, 0f,  0f, 0f,
            // Right (+X)
             0.5f, -0.5f,  0.5f,  1f, 0f, 0f,  0f, 1f,
             0.5f, -0.5f, -0.5f,  1f, 0f, 0f,  1f, 1f,
             0.5f,  0.5f, -0.5f,  1f, 0f, 0f,  1f, 0f,
             0.5f, -0.5f,  0.5f,  1f, 0f, 0f,  0f, 1f,
             0.5f,  0.5f, -0.5f,  1f, 0f, 0f,  1f, 0f,
             0.5f,  0.5f,  0.5f,  1f, 0f, 0f,  0f, 0f,
            // Top (+Y)
            -0.5f,  0.5f,  0.5f,  0f, 1f, 0f,  0f, 1f,
             0.5f,  0.5f,  0.5f,  0f, 1f, 0f,  1f, 1f,
             0.5f,  0.5f, -0.5f,  0f, 1f, 0f,  1f, 0f,
            -0.5f,  0.5f,  0.5f,  0f, 1f, 0f,  0f, 1f,
             0.5f,  0.5f, -0.5f,  0f, 1f, 0f,  1f, 0f,
            -0.5f,  0.5f, -0.5f,  0f, 1f, 0f,  0f, 0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f,  0f, -1f, 0f, 0f, 1f,
             0.5f, -0.5f, -0.5f,  0f, -1f, 0f, 1f, 1f,
             0.5f, -0.5f,  0.5f,  0f, -1f, 0f, 1f, 0f,
            -0.5f, -0.5f, -0.5f,  0f, -1f, 0f, 0f, 1f,
             0.5f, -0.5f,  0.5f,  0f, -1f, 0f, 1f, 0f,
            -0.5f, -0.5f,  0.5f,  0f, -1f, 0f, 0f, 0f
        )
        return toMesh(data)
    }

    fun createCone(segments: Int = 14): MeshData {
        val list = ArrayList<Float>(segments * 2 * 3 * FLOATS_PER_VERTEX)
        val tipY = 0.5f
        val baseY = -0.5f
        val r = 0.5f
        for (i in 0 until segments) {
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            val a0 = u0 * (2f * PI.toFloat())
            val a1 = u1 * (2f * PI.toFloat())
            val x0 = cos(a0) * r
            val z0 = sin(a0) * r
            val x1 = cos(a1) * r
            val z1 = sin(a1) * r

            val am = (a0 + a1) * 0.5f
            val nx = cos(am)
            val nz = sin(am)
            val ny = 0.5f
            val nLen = sqrt(nx * nx + ny * ny + nz * nz)

            addVert(list, 0f, tipY, 0f, nx / nLen, ny / nLen, nz / nLen, (u0 + u1) * 0.5f, 0f)
            addVert(list, x1, baseY, z1, nx / nLen, ny / nLen, nz / nLen, u1, 1f)
            addVert(list, x0, baseY, z0, nx / nLen, ny / nLen, nz / nLen, u0, 1f)

            addVert(list, 0f, baseY, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            addVert(list, x0, baseY, z0, 0f, -1f, 0f, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f)
            addVert(list, x1, baseY, z1, 0f, -1f, 0f, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f)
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

        val list = ArrayList<Float>(8 * 3 * FLOATS_PER_VERTEX)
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

    fun createRing(segments: Int = 28, innerRatio: Float = 0.72f): MeshData {
        val list = ArrayList<Float>(segments * 2 * 3 * FLOATS_PER_VERTEX)
        for (i in 0 until segments) {
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            val a0 = u0 * (2f * PI.toFloat())
            val a1 = u1 * (2f * PI.toFloat())
            val c0 = cos(a0)
            val s0 = sin(a0)
            val c1 = cos(a1)
            val s1 = sin(a1)

            addVert(list, c0 * innerRatio, 0f, s0 * innerRatio, 0f, 1f, 0f, u0, 0f)
            addVert(list, c0, 0f, s0, 0f, 1f, 0f, u0, 1f)
            addVert(list, c1, 0f, s1, 0f, 1f, 0f, u1, 1f)

            addVert(list, c0 * innerRatio, 0f, s0 * innerRatio, 0f, 1f, 0f, u0, 0f)
            addVert(list, c1, 0f, s1, 0f, 1f, 0f, u1, 1f)
            addVert(list, c1 * innerRatio, 0f, s1 * innerRatio, 0f, 1f, 0f, u1, 0f)
        }
        return toMesh(list.toFloatArray())
    }

    fun createDisc(segments: Int = 22): MeshData {
        val list = ArrayList<Float>(segments * 3 * FLOATS_PER_VERTEX)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            addVert(list, 0f, 0f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            addVert(list, cos(a1), 0f, sin(a1), 0f, 1f, 0f, 0.5f + cos(a1) * 0.5f, 0.5f + sin(a1) * 0.5f)
            addVert(list, cos(a0), 0f, sin(a0), 0f, 1f, 0f, 0.5f + cos(a0) * 0.5f, 0.5f + sin(a0) * 0.5f)
        }
        return toMesh(list.toFloatArray())
    }

    fun createCylinder(segments: Int = 14): MeshData {
        val list = ArrayList<Float>(segments * 4 * 3 * FLOATS_PER_VERTEX)
        val topY = 0.5f
        val botY = -0.5f
        val r = 0.5f
        for (i in 0 until segments) {
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            val a0 = u0 * (2f * PI.toFloat())
            val a1 = u1 * (2f * PI.toFloat())
            val x0 = cos(a0) * r
            val z0 = sin(a0) * r
            val x1 = cos(a1) * r
            val z1 = sin(a1) * r
            val nx0 = cos(a0)
            val nz0 = sin(a0)
            val nx1 = cos(a1)
            val nz1 = sin(a1)

            addVert(list, x0, botY, z0, nx0, 0f, nz0, u0 * 2f, 1f)
            addVert(list, x0, topY, z0, nx0, 0f, nz0, u0 * 2f, 0f)
            addVert(list, x1, topY, z1, nx1, 0f, nz1, u1 * 2f, 0f)

            addVert(list, x0, botY, z0, nx0, 0f, nz0, u0 * 2f, 1f)
            addVert(list, x1, topY, z1, nx1, 0f, nz1, u1 * 2f, 0f)
            addVert(list, x1, botY, z1, nx1, 0f, nz1, u1 * 2f, 1f)

            addVert(list, 0f, topY, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
            addVert(list, x1, topY, z1, 0f, 1f, 0f, 0.5f + cos(a1) * 0.45f, 0.5f + sin(a1) * 0.45f)
            addVert(list, x0, topY, z0, 0f, 1f, 0f, 0.5f + cos(a0) * 0.45f, 0.5f + sin(a0) * 0.45f)

            addVert(list, 0f, botY, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
            addVert(list, x0, botY, z0, 0f, -1f, 0f, 0.5f + cos(a0) * 0.45f, 0.5f + sin(a0) * 0.45f)
            addVert(list, x1, botY, z1, 0f, -1f, 0f, 0.5f + cos(a1) * 0.45f, 0.5f + sin(a1) * 0.45f)
        }
        return toMesh(list.toFloatArray())
    }

    /**
     * Smooth UV-mapped sphere (radius 0.5) for sculpted dragon torso, head, eyes, and organic orbs.
     */
    fun createUvSphere(stacks: Int = 10, slices: Int = 16): MeshData {
        val list = ArrayList<Float>(stacks * slices * 2 * 3 * FLOATS_PER_VERTEX)
        val r = 0.5f
        for (i in 0 until stacks) {
            val v0 = i.toFloat() / stacks
            val v1 = (i + 1).toFloat() / stacks
            val phi0 = v0 * PI.toFloat()
            val phi1 = v1 * PI.toFloat()

            for (j in 0 until slices) {
                val u0 = j.toFloat() / slices
                val u1 = (j + 1).toFloat() / slices
                val theta0 = u0 * 2f * PI.toFloat()
                val theta1 = u1 * 2f * PI.toFloat()

                val p00 = spherePoint(r, phi0, theta0)
                val p10 = spherePoint(r, phi1, theta0)
                val p11 = spherePoint(r, phi1, theta1)
                val p01 = spherePoint(r, phi0, theta1)

                addSphereVert(list, p00, u0, v0)
                addSphereVert(list, p10, u0, v1)
                addSphereVert(list, p11, u1, v1)

                addSphereVert(list, p00, u0, v0)
                addSphereVert(list, p11, u1, v1)
                addSphereVert(list, p01, u1, v0)
            }
        }
        return toMesh(list.toFloatArray())
    }

    /**
     * Subdivided 80-triangle icosphere for rich low-poly tree canopies, rocks, and hills.
     */
    fun createIcosphere(subdivide: Boolean = true): MeshData {
        val t = (1f + sqrt(5f)) / 2f
        val baseVerts = mutableListOf(
            normalizeRadius(floatArrayOf(-1f,  t, 0f)),
            normalizeRadius(floatArrayOf( 1f,  t, 0f)),
            normalizeRadius(floatArrayOf(-1f, -t, 0f)),
            normalizeRadius(floatArrayOf( 1f, -t, 0f)),
            normalizeRadius(floatArrayOf(0f, -1f,  t)),
            normalizeRadius(floatArrayOf(0f,  1f,  t)),
            normalizeRadius(floatArrayOf(0f, -1f, -t)),
            normalizeRadius(floatArrayOf(0f,  1f, -t)),
            normalizeRadius(floatArrayOf( t, 0f, -1f)),
            normalizeRadius(floatArrayOf( t, 0f,  1f)),
            normalizeRadius(floatArrayOf(-t, 0f, -1f)),
            normalizeRadius(floatArrayOf(-t, 0f,  1f))
        )
        var faces = listOf(
            intArrayOf(0, 11, 5), intArrayOf(0, 5, 1), intArrayOf(0, 1, 7), intArrayOf(0, 7, 10), intArrayOf(0, 10, 11),
            intArrayOf(1, 5, 9), intArrayOf(5, 11, 4), intArrayOf(11, 10, 2), intArrayOf(10, 7, 6), intArrayOf(7, 1, 8),
            intArrayOf(3, 9, 4), intArrayOf(3, 4, 2), intArrayOf(3, 2, 6), intArrayOf(3, 6, 8), intArrayOf(3, 8, 9),
            intArrayOf(4, 9, 5), intArrayOf(2, 4, 11), intArrayOf(6, 2, 10), intArrayOf(8, 6, 7), intArrayOf(9, 8, 1)
        )

        if (subdivide) {
            val midCache = HashMap<Long, Int>()
            fun midpoint(i1: Int, i2: Int): Int {
                val a = minOf(i1, i2).toLong()
                val b = maxOf(i1, i2).toLong()
                val key = (a shl 32) or b
                return midCache.getOrPut(key) {
                    val v1 = baseVerts[i1]
                    val v2 = baseVerts[i2]
                    val mid = normalizeRadius(
                        floatArrayOf((v1[0] + v2[0]) * 0.5f, (v1[1] + v2[1]) * 0.5f, (v1[2] + v2[2]) * 0.5f)
                    )
                    baseVerts.add(mid)
                    baseVerts.lastIndex
                }
            }
            val nextFaces = ArrayList<IntArray>(faces.size * 4)
            for (f in faces) {
                val a = midpoint(f[0], f[1])
                val b = midpoint(f[1], f[2])
                val c = midpoint(f[2], f[0])
                nextFaces += intArrayOf(f[0], a, c)
                nextFaces += intArrayOf(f[1], b, a)
                nextFaces += intArrayOf(f[2], c, b)
                nextFaces += intArrayOf(a, b, c)
            }
            faces = nextFaces
        }

        val list = ArrayList<Float>(faces.size * 3 * FLOATS_PER_VERTEX)
        for (f in faces) {
            addFace(list, baseVerts[f[0]], baseVerts[f[1]], baseVerts[f[2]])
        }
        return toMesh(list.toFloatArray())
    }

    fun createDomeCap(segments: Int = 16): MeshData {
        val list = ArrayList<Float>(segments * 3 * 3 * FLOATS_PER_VERTEX)
        val rOuter = 0.5f
        val rMid = 0.34f
        val yMid = 0.28f
        val yTop = 0.48f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val o0 = floatArrayOf(cos(a0) * rOuter, 0f, sin(a0) * rOuter)
            val o1 = floatArrayOf(cos(a1) * rOuter, 0f, sin(a1) * rOuter)
            val m0 = floatArrayOf(cos(a0) * rMid, yMid, sin(a0) * rMid)
            val m1 = floatArrayOf(cos(a1) * rMid, yMid, sin(a1) * rMid)
            val top = floatArrayOf(0f, yTop, 0f)
            addFace(list, o0, m1, m0)
            addFace(list, o0, o1, m1)
            addFace(list, m0, m1, top)
        }
        return toMesh(list.toFloatArray())
    }

    /**
     * Swept-back articulated dragon wing membrane mesh extending along +X from hinge x = 0..1.
     */
    fun createDragonWingMesh(): MeshData {
        val rootFront = floatArrayOf(0f, 0.04f, -0.35f)
        val rootBack = floatArrayOf(0f, -0.02f, 0.35f)
        val midFront = floatArrayOf(0.55f, 0.14f, -0.45f)
        val midScallop = floatArrayOf(0.50f, 0.02f, 0.24f)
        val tipOuter = floatArrayOf(1.05f, 0.06f, -0.10f)
        val tipLower = floatArrayOf(0.92f, -0.04f, 0.42f)

        val list = ArrayList<Float>(8 * 3 * FLOATS_PER_VERTEX)
        // Top surfaces (+Y)
        addFace(list, rootFront, rootBack, midScallop)
        addFace(list, rootFront, midScallop, midFront)
        addFace(list, midFront, midScallop, tipLower)
        addFace(list, midFront, tipLower, tipOuter)
        // Underside surfaces (-Y) for clean double-sided visibility from any camera angle
        addFace(list, rootFront, midScallop, rootBack)
        addFace(list, rootFront, midFront, midScallop)
        addFace(list, midFront, tipLower, midScallop)
        addFace(list, midFront, tipOuter, tipLower)
        return toMesh(list.toFloatArray())
    }

    private fun spherePoint(r: Float, phi: Float, theta: Float): FloatArray {
        val sinPhi = sin(phi)
        return floatArrayOf(
            r * sinPhi * cos(theta),
            r * cos(phi),
            r * sinPhi * sin(theta)
        )
    }

    private fun addSphereVert(list: ArrayList<Float>, p: FloatArray, u: Float, v: Float) {
        val len = sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]).coerceAtLeast(0.0001f)
        addVert(list, p[0], p[1], p[2], p[0] / len, p[1] / len, p[2] / len, u, v)
    }

    private fun normalizeRadius(v: FloatArray): FloatArray {
        val len = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]).coerceAtLeast(0.0001f)
        return floatArrayOf(v[0] / len * 0.5f, v[1] / len * 0.5f, v[2] / len * 0.5f)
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

        fun uvFor(p: FloatArray): Pair<Float, Float> {
            val u = (atan2(p[2].toDouble(), p[0].toDouble()) / (2.0 * PI) + 0.5).toFloat()
            val v = (p[1] + 0.5f).coerceIn(0f, 1f)
            return Pair(u, v)
        }

        val (ua, va) = uvFor(a)
        val (ub, vb) = uvFor(b)
        val (uc, vc) = uvFor(c)
        addVert(list, a[0], a[1], a[2], nx, ny, nz, ua, va)
        addVert(list, b[0], b[1], b[2], nx, ny, nz, ub, vb)
        addVert(list, c[0], c[1], c[2], nx, ny, nz, uc, vc)
    }

    private fun addVert(
        list: ArrayList<Float>,
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float
    ) {
        list.add(x); list.add(y); list.add(z)
        list.add(nx); list.add(ny); list.add(nz)
        list.add(u); list.add(v)
    }

    fun toMesh(data: FloatArray): MeshData {
        val fb = ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(data)
        fb.position(0)
        return MeshData(fb, data.size / FLOATS_PER_VERTEX)
    }
}
