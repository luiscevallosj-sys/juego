package com.example.game.ui3d

import android.content.Context
import android.opengl.Matrix
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class ParsedModelSubMesh(
    val vertices: FloatArray, // 8 floats per vertex: x, y, z, nx, ny, nz, u, v
    val baseColor: FloatArray,
    val textureBytes: ByteArray?
)

data class ParsedModel3D(
    val subMeshes: List<ParsedModelSubMesh>
)

data class GpuModelPart(
    val mesh: MeshData,
    val baseColor: FloatArray,
    val textureId: Int
)

data class GpuModel3D(
    val parts: List<GpuModelPart>
)

/**
 * Loads custom 3D character/prop models (.glb glTF 2.0 binary or .obj Wavefront)
 * from app/src/main/assets/ or assets/models/, normalizes scale & origin, and
 * uploads VBOs + embedded textures directly to OpenGL.
 */
object Model3DLoader {

    private val preferredAssetNames = listOf(
        "dragon.glb",
        "player_dragon.glb",
        "dragon.obj",
        "player_dragon.obj"
    )

    fun tryLoadHeroDragon(context: Context, textureManager: TextureManager): GpuModel3D? {
        val candidatePath = findHeroModelAssetPath(context) ?: return null
        val bytes = runCatching {
            context.assets.open(candidatePath).use { it.readBytes() }
        }.getOrNull() ?: return null

        val parsed = when {
            candidatePath.endsWith(".glb", ignoreCase = true) -> parseGlb(bytes)
            candidatePath.endsWith(".obj", ignoreCase = true) -> {
                val mtlText = loadCompanionMtl(context, candidatePath, bytes.decodeToString())
                parseObj(bytes.decodeToString(), mtlText) { texName ->
                    val folder = candidatePath.substringBeforeLast('/', "")
                    val texPath = if (folder.isEmpty()) texName else "$folder/$texName"
                    runCatching { context.assets.open(texPath).use { it.readBytes() } }.getOrNull()
                }
            }
            else -> null
        } ?: return null

        if (parsed.subMeshes.isEmpty()) return null

        val parts = parsed.subMeshes.mapNotNull { sub ->
            if (sub.vertices.isEmpty()) return@mapNotNull null
            val mesh = MeshBuilder.toMesh(sub.vertices).apply { uploadToGpu() }
            val texId = sub.textureBytes?.let { textureManager.loadTextureFromBytes(it) } ?: 0
            GpuModelPart(
                mesh = mesh,
                baseColor = sub.baseColor,
                textureId = texId
            )
        }
        return if (parts.isNotEmpty()) GpuModel3D(parts) else null
    }

    private fun findHeroModelAssetPath(context: Context): String? {
        val searchDirs = listOf("", "models")
        for (dir in searchDirs) {
            val entries = runCatching { context.assets.list(dir)?.toList().orEmpty() }.getOrDefault(emptyList())
            for (pref in preferredAssetNames) {
                val match = entries.firstOrNull { it.equals(pref, ignoreCase = true) }
                if (match != null) return if (dir.isEmpty()) match else "$dir/$match"
            }
            val anyModel = entries.firstOrNull {
                it.endsWith(".glb", ignoreCase = true) || it.endsWith(".obj", ignoreCase = true)
            }
            if (anyModel != null) return if (dir.isEmpty()) anyModel else "$dir/$anyModel"
        }
        return null
    }

    private fun loadCompanionMtl(context: Context, objPath: String, objText: String): String? {
        val mtlLine = objText.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("mtllib ", ignoreCase = true) }
            ?: return null
        val mtlName = mtlLine.substringAfter(' ').trim()
        val folder = objPath.substringBeforeLast('/', "")
        val mtlPath = if (folder.isEmpty()) mtlName else "$folder/$mtlName"
        return runCatching {
            context.assets.open(mtlPath).use { it.readBytes().decodeToString() }
        }.getOrNull()
    }

    fun parseGlb(glbBytes: ByteArray): ParsedModel3D? {
        if (glbBytes.size < 20) return null
        val buf = ByteBuffer.wrap(glbBytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        val version = buf.int
        val totalLen = buf.int
        if (magic != 0x46546C67 || version != 2 || totalLen > glbBytes.size) return null

        var jsonText: String? = null
        var binChunk: ByteArray? = null

        while (buf.remaining() >= 8) {
            val chunkLen = buf.int
            val chunkType = buf.int
            if (chunkLen < 0 || chunkLen > buf.remaining()) break
            val chunkBytes = ByteArray(chunkLen)
            buf.get(chunkBytes)
            when (chunkType) {
                0x4E4F534A -> jsonText = chunkBytes.decodeToString()
                0x004E4942 -> binChunk = chunkBytes
            }
        }

        val root = runCatching { JSONObject(jsonText ?: return null) }.getOrNull() ?: return null
        val bin = binChunk ?: ByteArray(0)
        val accessors = root.optJSONArray("accessors") ?: return null
        val bufferViews = root.optJSONArray("bufferViews") ?: return null
        val meshes = root.optJSONArray("meshes") ?: return null
        val materials = root.optJSONArray("materials")
        val textures = root.optJSONArray("textures")
        val images = root.optJSONArray("images")
        val nodes = root.optJSONArray("nodes")

        // Collect (meshIndex, worldMatrix) pairs via scene hierarchy
        val meshInstances = mutableListOf<Pair<Int, FloatArray>>()
        if (nodes != null && nodes.length() > 0) {
            val scenes = root.optJSONArray("scenes")
            val sceneIdx = root.optInt("scene", 0)
            val rootNodes = scenes?.optJSONObject(sceneIdx)?.optJSONArray("nodes")
            val identity = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
            if (rootNodes != null) {
                for (i in 0 until rootNodes.length()) {
                    traverseGltfNode(nodes, rootNodes.optInt(i), identity, meshInstances)
                }
            } else {
                for (i in 0 until nodes.length()) {
                    val n = nodes.optJSONObject(i) ?: continue
                    if (n.has("mesh")) {
                        val m = computeNodeLocalMatrix(n)
                        meshInstances += Pair(n.getInt("mesh"), m)
                    }
                }
            }
        }
        if (meshInstances.isEmpty()) {
            val identity = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }
            for (mi in 0 until meshes.length()) {
                meshInstances += Pair(mi, identity)
            }
        }

        val rawSubs = mutableListOf<ParsedModelSubMesh>()
        for ((meshIdx, worldMat) in meshInstances) {
            val meshObj = meshes.optJSONObject(meshIdx) ?: continue
            val primitives = meshObj.optJSONArray("primitives") ?: continue
            for (pi in 0 until primitives.length()) {
                val prim = primitives.optJSONObject(pi) ?: continue
                val mode = prim.optInt("mode", 4)
                if (mode != 4) continue // TRIANGLES only
                val attrs = prim.optJSONObject("attributes") ?: continue
                val posAccIdx = attrs.optInt("POSITION", -1)
                if (posAccIdx < 0) continue

                val positions = readAccessorFloats(accessors, bufferViews, bin, posAccIdx, 3) ?: continue
                val vertCount = positions.size / 3
                val normals = attrs.optInt("NORMAL", -1).takeIf { it >= 0 }
                    ?.let { readAccessorFloats(accessors, bufferViews, bin, it, 3) }
                val uvs = attrs.optInt("TEXCOORD_0", -1).takeIf { it >= 0 }
                    ?.let { readAccessorFloats(accessors, bufferViews, bin, it, 2) }
                val indices = prim.optInt("indices", -1).takeIf { it >= 0 }
                    ?.let { readAccessorIndices(accessors, bufferViews, bin, it) }
                    ?: IntArray(vertCount) { it }

                val out = FloatArray((indices.size / 3) * 3 * MeshBuilder.FLOATS_PER_VERTEX)
                var ptr = 0
                val pVec = FloatArray(4)
                val pRes = FloatArray(4)
                val nVec = FloatArray(4)
                val nRes = FloatArray(4)

                fun transformPos(idx: Int): FloatArray {
                    val b = idx * 3
                    pVec[0] = positions[b]; pVec[1] = positions[b + 1]; pVec[2] = positions[b + 2]; pVec[3] = 1f
                    Matrix.multiplyMV(pRes, 0, worldMat, 0, pVec, 0)
                    return floatArrayOf(pRes[0], pRes[1], pRes[2])
                }

                fun transformNorm(idx: Int, fallback: FloatArray): FloatArray {
                    if (normals == null || idx * 3 + 2 >= normals.size) return fallback
                    val b = idx * 3
                    nVec[0] = normals[b]; nVec[1] = normals[b + 1]; nVec[2] = normals[b + 2]; nVec[3] = 0f
                    Matrix.multiplyMV(nRes, 0, worldMat, 0, nVec, 0)
                    val len = sqrt(nRes[0] * nRes[0] + nRes[1] * nRes[1] + nRes[2] * nRes[2]).coerceAtLeast(0.0001f)
                    return floatArrayOf(nRes[0] / len, nRes[1] / len, nRes[2] / len)
                }

                var t = 0
                while (t + 2 < indices.size) {
                    val i0 = indices[t]
                    val i1 = indices[t + 1]
                    val i2 = indices[t + 2]
                    val a = transformPos(i0)
                    val b = transformPos(i1)
                    val c = transformPos(i2)
                    val faceN = computeFaceNormal(a, b, c)
                    val na = transformNorm(i0, faceN)
                    val nb = transformNorm(i1, faceN)
                    val nc = transformNorm(i2, faceN)

                    val uv0 = if (uvs != null && i0 * 2 + 1 < uvs.size) Pair(uvs[i0 * 2], uvs[i0 * 2 + 1]) else Pair(0f, 0f)
                    val uv1 = if (uvs != null && i1 * 2 + 1 < uvs.size) Pair(uvs[i1 * 2], uvs[i1 * 2 + 1]) else Pair(0f, 0f)
                    val uv2 = if (uvs != null && i2 * 2 + 1 < uvs.size) Pair(uvs[i2 * 2], uvs[i2 * 2 + 1]) else Pair(0f, 0f)

                    ptr = writeVert(out, ptr, a, na, uv0.first, uv0.second)
                    ptr = writeVert(out, ptr, b, nb, uv1.first, uv1.second)
                    ptr = writeVert(out, ptr, c, nc, uv2.first, uv2.second)
                    t += 3
                }

                var baseColor = floatArrayOf(1f, 1f, 1f, 1f)
                var texBytes: ByteArray? = null
                val matIdx = prim.optInt("material", -1)
                if (matIdx >= 0 && materials != null) {
                    val mat = materials.optJSONObject(matIdx)
                    val pbr = mat?.optJSONObject("pbrMetallicRoughness")
                    val factor = pbr?.optJSONArray("baseColorFactor")
                    if (factor != null && factor.length() == 4) {
                        baseColor = floatArrayOf(
                            factor.optDouble(0, 1.0).toFloat(),
                            factor.optDouble(1, 1.0).toFloat(),
                            factor.optDouble(2, 1.0).toFloat(),
                            factor.optDouble(3, 1.0).toFloat()
                        )
                    }
                    val texIdx = pbr?.optJSONObject("baseColorTexture")?.optInt("index", -1) ?: -1
                    if (texIdx >= 0 && textures != null && images != null) {
                        val imgIdx = textures.optJSONObject(texIdx)?.optInt("source", -1) ?: -1
                        if (imgIdx >= 0) {
                            val imgObj = images.optJSONObject(imgIdx)
                            val bvIdx = imgObj?.optInt("bufferView", -1) ?: -1
                            if (bvIdx >= 0) {
                                texBytes = readBufferViewSlice(bufferViews, bin, bvIdx)
                            } else {
                                val uri = imgObj?.optString("uri", "").orEmpty()
                                if (uri.startsWith("data:") && uri.contains(";base64,")) {
                                    val b64 = uri.substringAfter(";base64,")
                                    texBytes = runCatching { Base64.decode(b64, Base64.DEFAULT) }.getOrNull()
                                }
                            }
                        }
                    }
                }

                rawSubs += ParsedModelSubMesh(
                    vertices = if (ptr == out.size) out else out.copyOf(ptr),
                    baseColor = baseColor,
                    textureBytes = texBytes
                )
            }
        }

        if (rawSubs.isEmpty()) return null
        return ParsedModel3D(normalizeHeroScaleAndGround(rawSubs))
    }

    fun parseObj(
        objText: String,
        mtlText: String? = null,
        textureBytesProvider: (String) -> ByteArray? = { null }
    ): ParsedModel3D? {
        val positions = mutableListOf<FloatArray>()
        val uvs = mutableListOf<FloatArray>()
        val normals = mutableListOf<FloatArray>()
        val mtlColors = mutableMapOf<String, FloatArray>()
        val mtlTextures = mutableMapOf<String, ByteArray?>()

        if (mtlText != null) {
            var currentMtl = ""
            for (rawLine in mtlText.lineSequence()) {
                val line = rawLine.trim()
                when {
                    line.startsWith("newmtl ") -> currentMtl = line.substringAfter("newmtl ").trim()
                    line.startsWith("Kd ") && currentMtl.isNotEmpty() -> {
                        val parts = line.split(Regex("\\s+"))
                        if (parts.size >= 4) {
                            mtlColors[currentMtl] = floatArrayOf(
                                parts[1].toFloatOrNull() ?: 1f,
                                parts[2].toFloatOrNull() ?: 1f,
                                parts[3].toFloatOrNull() ?: 1f,
                                1f
                            )
                        }
                    }
                    line.startsWith("map_Kd ") && currentMtl.isNotEmpty() -> {
                        val texName = line.substringAfter("map_Kd ").trim()
                        mtlTextures[currentMtl] = textureBytesProvider(texName)
                    }
                }
            }
        }

        val groupedVertices = linkedMapOf<String, MutableList<Float>>()
        var activeMtl = "__default__"

        fun resolveIndex(raw: String, size: Int): Int {
            val idx = raw.toIntOrNull() ?: return -1
            return if (idx < 0) size + idx else idx - 1
        }

        for (rawLine in objText.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split(Regex("\\s+"))
            when (parts[0]) {
                "v" -> if (parts.size >= 4) {
                    positions += floatArrayOf(
                        parts[1].toFloatOrNull() ?: 0f,
                        parts[2].toFloatOrNull() ?: 0f,
                        parts[3].toFloatOrNull() ?: 0f
                    )
                }
                "vt" -> if (parts.size >= 3) {
                    uvs += floatArrayOf(
                        parts[1].toFloatOrNull() ?: 0f,
                        1f - (parts[2].toFloatOrNull() ?: 0f)
                    )
                }
                "vn" -> if (parts.size >= 4) {
                    normals += floatArrayOf(
                        parts[1].toFloatOrNull() ?: 0f,
                        parts[2].toFloatOrNull() ?: 1f,
                        parts[3].toFloatOrNull() ?: 0f
                    )
                }
                "usemtl" -> if (parts.size >= 2) {
                    activeMtl = parts[1]
                }
                "f" -> if (parts.size >= 4) {
                    val out = groupedVertices.getOrPut(activeMtl) { ArrayList() }
                    val faceVerts = parts.drop(1)
                    for (i in 1 until faceVerts.size - 1) {
                        val tri = listOf(faceVerts[0], faceVerts[i], faceVerts[i + 1])
                        val triPos = Array(3) { floatArrayOf(0f, 0f, 0f) }
                        val triUv = Array(3) { floatArrayOf(0f, 0f) }
                        val triNorm = Array<FloatArray?>(3) { null }
                        var valid = true
                        for (k in 0..2) {
                            val tokens = tri[k].split('/')
                            val pi = resolveIndex(tokens[0], positions.size)
                            if (pi !in positions.indices) { valid = false; break }
                            triPos[k] = positions[pi]
                            if (tokens.size >= 2 && tokens[1].isNotEmpty()) {
                                val ti = resolveIndex(tokens[1], uvs.size)
                                if (ti in uvs.indices) triUv[k] = uvs[ti]
                            }
                            if (tokens.size >= 3 && tokens[2].isNotEmpty()) {
                                val ni = resolveIndex(tokens[2], normals.size)
                                if (ni in normals.indices) triNorm[k] = normals[ni]
                            }
                        }
                        if (!valid) continue
                        val faceN = computeFaceNormal(triPos[0], triPos[1], triPos[2])
                        for (k in 0..2) {
                            val n = triNorm[k] ?: faceN
                            out.add(triPos[k][0]); out.add(triPos[k][1]); out.add(triPos[k][2])
                            out.add(n[0]); out.add(n[1]); out.add(n[2])
                            out.add(triUv[k][0]); out.add(triUv[k][1])
                        }
                    }
                }
            }
        }

        val subs = groupedVertices.entries.mapNotNull { (mtlKey, verts) ->
            if (verts.isEmpty()) return@mapNotNull null
            ParsedModelSubMesh(
                vertices = verts.toFloatArray(),
                baseColor = mtlColors[mtlKey] ?: floatArrayOf(1f, 1f, 1f, 1f),
                textureBytes = mtlTextures[mtlKey]
            )
        }
        if (subs.isEmpty()) return null
        return ParsedModel3D(normalizeHeroScaleAndGround(subs))
    }

    private fun normalizeHeroScaleAndGround(subs: List<ParsedModelSubMesh>): List<ParsedModelSubMesh> {
        var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
        var minZ = Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
        for (sub in subs) {
            var i = 0
            while (i + 2 < sub.vertices.size) {
                val x = sub.vertices[i]
                val y = sub.vertices[i + 1]
                val z = sub.vertices[i + 2]
                if (x < minX) minX = x; if (x > maxX) maxX = x
                if (y < minY) minY = y; if (y > maxY) maxY = y
                if (z < minZ) minZ = z; if (z > maxZ) maxZ = z
                i += MeshBuilder.FLOATS_PER_VERTEX
            }
        }
        val cx = (minX + maxX) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val spanY = (maxY - minY).coerceAtLeast(0.001f)
        val spanXZ = max(maxX - minX, maxZ - minZ).coerceAtLeast(0.001f)
        val scale = min(1.85f / spanY, 2.6f / spanXZ)

        return subs.map { sub ->
            val normVerts = sub.vertices.copyOf()
            var i = 0
            while (i + 2 < normVerts.size) {
                normVerts[i] = (normVerts[i] - cx) * scale
                normVerts[i + 1] = (normVerts[i + 1] - minY) * scale
                normVerts[i + 2] = (normVerts[i + 2] - cz) * scale
                i += MeshBuilder.FLOATS_PER_VERTEX
            }
            sub.copy(vertices = normVerts)
        }
    }

    private fun traverseGltfNode(
        nodes: JSONArray,
        nodeIdx: Int,
        parentMat: FloatArray,
        outInstances: MutableList<Pair<Int, FloatArray>>
    ) {
        val node = nodes.optJSONObject(nodeIdx) ?: return
        val local = computeNodeLocalMatrix(node)
        val world = FloatArray(16)
        Matrix.multiplyMM(world, 0, parentMat, 0, local, 0)
        if (node.has("mesh")) {
            outInstances += Pair(node.getInt("mesh"), world)
        }
        val children = node.optJSONArray("children")
        if (children != null) {
            for (i in 0 until children.length()) {
                traverseGltfNode(nodes, children.optInt(i), world, outInstances)
            }
        }
    }

    private fun computeNodeLocalMatrix(node: JSONObject): FloatArray {
        val m = FloatArray(16)
        val matArr = node.optJSONArray("matrix")
        if (matArr != null && matArr.length() == 16) {
            for (i in 0 until 16) m[i] = matArr.optDouble(i, 0.0).toFloat()
            return m
        }
        Matrix.setIdentityM(m, 0)
        val trans = node.optJSONArray("translation")
        if (trans != null && trans.length() == 3) {
            Matrix.translateM(
                m, 0,
                trans.optDouble(0, 0.0).toFloat(),
                trans.optDouble(1, 0.0).toFloat(),
                trans.optDouble(2, 0.0).toFloat()
            )
        }
        val rot = node.optJSONArray("rotation")
        if (rot != null && rot.length() == 4) {
            val qx = rot.optDouble(0, 0.0).toFloat()
            val qy = rot.optDouble(1, 0.0).toFloat()
            val qz = rot.optDouble(2, 0.0).toFloat()
            val qw = rot.optDouble(3, 1.0).toFloat()
            val rMat = quaternionToMatrix(qx, qy, qz, qw)
            val tmp = FloatArray(16)
            Matrix.multiplyMM(tmp, 0, m, 0, rMat, 0)
            System.arraycopy(tmp, 0, m, 0, 16)
        }
        val scale = node.optJSONArray("scale")
        if (scale != null && scale.length() == 3) {
            Matrix.scaleM(
                m, 0,
                scale.optDouble(0, 1.0).toFloat(),
                scale.optDouble(1, 1.0).toFloat(),
                scale.optDouble(2, 1.0).toFloat()
            )
        }
        return m
    }

    private fun quaternionToMatrix(x: Float, y: Float, z: Float, w: Float): FloatArray {
        val xx = x * x; val yy = y * y; val zz = z * z
        val xy = x * y; val xz = x * z; val yz = y * z
        val wx = w * x; val wy = w * y; val wz = w * z
        return floatArrayOf(
            1f - 2f * (yy + zz), 2f * (xy + wz), 2f * (xz - wy), 0f,
            2f * (xy - wz), 1f - 2f * (xx + zz), 2f * (yz + wx), 0f,
            2f * (xz + wy), 2f * (yz - wx), 1f - 2f * (xx + yy), 0f,
            0f, 0f, 0f, 1f
        )
    }

    private fun readBufferViewSlice(bufferViews: JSONArray, bin: ByteArray, bvIdx: Int): ByteArray? {
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val offset = bv.optInt("byteOffset", 0)
        val length = bv.optInt("byteLength", 0)
        if (offset < 0 || length <= 0 || offset + length > bin.size) return null
        return bin.copyOfRange(offset, offset + length)
    }

    private fun readAccessorFloats(
        accessors: JSONArray,
        bufferViews: JSONArray,
        bin: ByteArray,
        accessorIdx: Int,
        components: Int
    ): FloatArray? {
        val acc = accessors.optJSONObject(accessorIdx) ?: return null
        if (acc.optInt("componentType", 0) != 5126) return null // FLOAT
        val count = acc.optInt("count", 0)
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx < 0 || count <= 0) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val start = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val stride = max(components * 4, bv.optInt("byteStride", 0))
        val result = FloatArray(count * components)
        val bb = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) {
            val base = start + i * stride
            if (base + components * 4 > bin.size) break
            for (c in 0 until components) {
                result[i * components + c] = bb.getFloat(base + c * 4)
            }
        }
        return result
    }

    private fun readAccessorIndices(
        accessors: JSONArray,
        bufferViews: JSONArray,
        bin: ByteArray,
        accessorIdx: Int
    ): IntArray? {
        val acc = accessors.optJSONObject(accessorIdx) ?: return null
        val compType = acc.optInt("componentType", 0)
        val count = acc.optInt("count", 0)
        val bvIdx = acc.optInt("bufferView", -1)
        if (bvIdx < 0 || count <= 0) return null
        val bv = bufferViews.optJSONObject(bvIdx) ?: return null
        val start = bv.optInt("byteOffset", 0) + acc.optInt("byteOffset", 0)
        val elemBytes = when (compType) {
            5121 -> 1
            5123 -> 2
            5125 -> 4
            else -> return null
        }
        val stride = max(elemBytes, bv.optInt("byteStride", 0))
        val out = IntArray(count)
        val bb = ByteBuffer.wrap(bin).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) {
            val off = start + i * stride
            if (off + elemBytes > bin.size) break
            out[i] = when (compType) {
                5121 -> bin[off].toInt() and 0xFF
                5123 -> bb.getShort(off).toInt() and 0xFFFF
                5125 -> bb.getInt(off)
                else -> 0
            }
        }
        return out
    }

    private fun computeFaceNormal(a: FloatArray, b: FloatArray, c: FloatArray): FloatArray {
        val ux = b[0] - a[0]; val uy = b[1] - a[1]; val uz = b[2] - a[2]
        val vx = c[0] - a[0]; val vy = c[1] - a[1]; val vz = c[2] - a[2]
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        return floatArrayOf(nx, ny, nz)
    }

    private fun writeVert(
        out: FloatArray,
        startPtr: Int,
        p: FloatArray,
        n: FloatArray,
        u: Float,
        v: Float
    ): Int {
        var ptr = startPtr
        out[ptr++] = p[0]; out[ptr++] = p[1]; out[ptr++] = p[2]
        out[ptr++] = n[0]; out[ptr++] = n[1]; out[ptr++] = n[2]
        out[ptr++] = u; out[ptr++] = v
        return ptr
    }
}
