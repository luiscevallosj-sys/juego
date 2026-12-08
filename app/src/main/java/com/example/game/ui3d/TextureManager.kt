package com.example.game.ui3d

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates seamless mipmapped OpenGL ES 2D textures for Lost Forest terrain,
 * dragon scales, tree bark, foliage, rocks, glowing mushrooms, and custom 3D models.
 */
class TextureManager {

    var texGrass: Int = 0; private set
    var texDirt: Int = 0; private set
    var texMud: Int = 0; private set
    var texWater: Int = 0; private set
    var texBark: Int = 0; private set
    var texLeaves: Int = 0; private set
    var texRock: Int = 0; private set
    var texDragonScales: Int = 0; private set
    var texDungeonTile: Int = 0; private set
    var texMushroomCap: Int = 0; private set
    var texWhite: Int = 0; private set

    fun initProceduralTextures() {
        texWhite = uploadBitmap(createSolidBitmap(Color.WHITE), generateMipmap = false)
        texGrass = uploadBitmap(generateGrassBitmap(256))
        texDirt = uploadBitmap(generateDirtBitmap(256))
        texMud = uploadBitmap(generateMudBitmap(256))
        texWater = uploadBitmap(generateWaterBitmap(256))
        texBark = uploadBitmap(generateBarkBitmap(256))
        texLeaves = uploadBitmap(generateLeavesBitmap(256))
        texRock = uploadBitmap(generateRockBitmap(256))
        texDragonScales = uploadBitmap(generateDragonScalesBitmap(256))
        texDungeonTile = uploadBitmap(generateDungeonTileBitmap(256))
        texMushroomCap = uploadBitmap(generateMushroomCapBitmap(256))
    }

    fun loadTextureFromBytes(bytes: ByteArray): Int {
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return 0
        val id = uploadBitmap(bmp)
        bmp.recycle()
        return id
    }

    fun loadTextureFromAsset(context: Context, assetPath: String): Int {
        return runCatching {
            context.assets.open(assetPath).use { stream ->
                val bmp = BitmapFactory.decodeStream(stream) ?: return 0
                val id = uploadBitmap(bmp)
                bmp.recycle()
                id
            }
        }.getOrDefault(0)
    }

    private fun uploadBitmap(bmp: Bitmap, generateMipmap: Boolean = true): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        if (texId == 0) return 0

        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
        if (generateMipmap) {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        } else {
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        }
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        if (generateMipmap) {
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return texId
    }

    private fun createSolidBitmap(color: Int): Bitmap {
        return Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
    }

    private fun generateGrassBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val nLow = tileFbm(u * 4f, v * 4f, 4f, 11)
                val blades = tileFbm(u * 20f, v * 12f, 20f, 37)
                val speck = hash2D(x, y, 71)
                val r = (36 + nLow * 34 + blades * 28 + if (speck > 0.94f) 24f else 0f).toInt().coerceIn(0, 255)
                val g = (105 + nLow * 56 + blades * 38 + speck * 12f).toInt().coerceIn(0, 255)
                val b = (32 + nLow * 26 + blades * 16).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateDirtBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val n = tileFbm(u * 6f, v * 6f, 6f, 103)
                val grit = hash2D(x / 2, y / 2, 131)
                val pebble = if (hash2D(x / 3, y / 3, 149) > 0.92f) 28 else 0
                val r = (74 + n * 38 + grit * 20 + pebble).toInt().coerceIn(0, 255)
                val g = (50 + n * 28 + grit * 14 + pebble).toInt().coerceIn(0, 255)
                val b = (30 + n * 18 + grit * 10 + pebble).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateMudBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val n = tileFbm(u * 5f, v * 5f, 5f, 211)
                val wet = sin((u + v * 0.5f) * 2f * PI.toFloat() * 3f) * 0.5f + 0.5f
                val r = (46 + n * 24 + wet * 8).toInt().coerceIn(0, 255)
                val g = (33 + n * 18 + wet * 7).toInt().coerceIn(0, 255)
                val b = (21 + n * 12 + wet * 5).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateWaterBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val wave1 = sin(u * 2f * PI.toFloat() * 4f + cos(v * 2f * PI.toFloat() * 3f) * 1.4f) * 0.5f + 0.5f
                val wave2 = cos(v * 2f * PI.toFloat() * 5f - sin(u * 2f * PI.toFloat() * 4f) * 1.2f) * 0.5f + 0.5f
                val caustic = (wave1 * wave2)
                val r = (36 + caustic * 46).toInt().coerceIn(0, 255)
                val g = (108 + caustic * 74).toInt().coerceIn(0, 255)
                val b = (92 + caustic * 62).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateBarkBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val ridge = sin(u * 2f * PI.toFloat() * 14f + tileFbm(u * 6f, v * 4f, 6f, 307) * 3.5f) * 0.5f + 0.5f
                val grain = tileFbm(u * 12f, v * 4f, 12f, 313)
                val r = (68 + ridge * 46 + grain * 22).toInt().coerceIn(0, 255)
                val g = (43 + ridge * 30 + grain * 14).toInt().coerceIn(0, 255)
                val b = (22 + ridge * 16 + grain * 8).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateLeavesBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val cluster = tileFbm(u * 8f, v * 8f, 8f, 401)
                val leaf = tileFbm(u * 18f, v * 18f, 18f, 419)
                val r = (36 + cluster * 38 + leaf * 28).toInt().coerceIn(0, 255)
                val g = (112 + cluster * 62 + leaf * 44).toInt().coerceIn(0, 255)
                val b = (40 + cluster * 24 + leaf * 18).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateRockBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val n1 = tileFbm(u * 5f, v * 5f, 5f, 503)
                val n2 = tileFbm(u * 14f, v * 14f, 14f, 521)
                val crack = if (abs(n1 - 0.5f) < 0.045f) -26f else 0f
                val moss = if (n1 > 0.64f) (n1 - 0.64f) * 85f else 0f
                val r = (102 + n1 * 46 + n2 * 22 + crack - moss * 0.35f).toInt().coerceIn(0, 255)
                val g = (108 + n1 * 48 + n2 * 24 + crack + moss * 0.6f).toInt().coerceIn(0, 255)
                val b = (104 + n1 * 42 + n2 * 20 + crack - moss * 0.4f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(r, g, b)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateDragonScalesBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        val scaleCols = 14f
        val scaleRows = 14f
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val row = floor(v * scaleRows).toInt()
                val sx = (u * scaleCols) + if (row % 2 == 1) 0.5f else 0f
                val sy = v * scaleRows
                val fx = (sx - floor(sx)) - 0.5f
                val fy = (sy - floor(sy)) - 0.5f
                val dist = sqrt(fx * fx + fy * fy)
                val dome = (1f - (dist / 0.62f)).coerceIn(0f, 1f)
                val rim = if (dist in 0.44f..0.56f) -0.18f else 0f
                val shade = (0.76f + dome * 0.32f + rim).coerceIn(0.45f, 1.15f)
                val v255 = (shade * 225f).toInt().coerceIn(0, 255)
                val g255 = (shade * 245f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(v255, g255, v255)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateDungeonTileBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val gx = abs((u * 2f) % 1f - 0.5f)
                val gy = abs((v * 2f) % 1f - 0.5f)
                val bevel = maxOf(gx, gy)
                val stone = tileFbm(u * 8f, v * 8f, 8f, 607)
                val grout = if (bevel > 0.46f) 0.58f else if (bevel > 0.42f) 1.12f else 0.90f
                val c = ((175 + stone * 60) * grout).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(c, c, c)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun generateMushroomCapBitmap(size: Int): Bitmap {
        val pixels = IntArray(size * size)
        val spots = listOf(
            Triple(0.25f, 0.30f, 0.11f),
            Triple(0.72f, 0.36f, 0.09f),
            Triple(0.48f, 0.68f, 0.12f),
            Triple(0.18f, 0.78f, 0.08f),
            Triple(0.84f, 0.76f, 0.10f)
        )
        for (y in 0 until size) {
            val v = y.toFloat() / size
            for (x in 0 until size) {
                val u = x.toFloat() / size
                var spotBoost = 0f
                for ((sx, sy, sr) in spots) {
                    val dx = minOf(abs(u - sx), 1f - abs(u - sx))
                    val dy = minOf(abs(v - sy), 1f - abs(v - sy))
                    if (sqrt(dx * dx + dy * dy) < sr) {
                        spotBoost = 1f
                        break
                    }
                }
                val base = (205 + spotBoost * 50 - v * 28).toInt().coerceIn(0, 255)
                pixels[y * size + x] = Color.rgb(base, base, base)
            }
        }
        return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun tileFbm(x: Float, y: Float, period: Float, seed: Int): Float {
        return valueNoisePeriodic(x, y, period, seed) * 0.65f +
            valueNoisePeriodic(x * 2f, y * 2f, period * 2f, seed + 17) * 0.35f
    }

    private fun valueNoisePeriodic(x: Float, y: Float, period: Float, seed: Int): Float {
        val p = period.toInt().coerceAtLeast(1)
        val xi = floor(x).toInt()
        val yi = floor(y).toInt()
        val fx = x - xi
        val fy = y - yi
        val sx = fx * fx * (3f - 2f * fx)
        val sy = fy * fy * (3f - 2f * fy)

        val x0 = ((xi % p) + p) % p
        val y0 = ((yi % p) + p) % p
        val x1 = (x0 + 1) % p
        val y1 = (y0 + 1) % p

        val n00 = hash2D(x0, y0, seed)
        val n10 = hash2D(x1, y0, seed)
        val n01 = hash2D(x0, y1, seed)
        val n11 = hash2D(x1, y1, seed)

        val nx0 = n00 + (n10 - n00) * sx
        val nx1 = n01 + (n11 - n01) * sx
        return nx0 + (nx1 - nx0) * sy
    }

    private fun hash2D(x: Int, y: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 1442695041
        h = (h xor (h shr 13)) * 1274126177
        h = h xor (h shr 16)
        return (h and 0xFFFF) / 65535f
    }
}
