package com.example.game.ui3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.BossAction
import com.example.game.model.BossElement
import com.example.game.model.BossState
import com.example.game.model.DragonState
import com.example.game.model.Enemy
import com.example.game.model.EnemyType
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.HazardKind
import com.example.game.model.LevelTheme
import com.example.game.model.PickupKind
import com.example.game.model.ProjectileKind
import com.example.game.model.SceneryKind
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class ProjectedEnemyBar(
    val id: Int,
    val screenX: Float,
    val screenY: Float,
    val hpRatio: Float
)

data class ProjectedFloatingText(
    val id: Int,
    val screenX: Float,
    val screenY: Float,
    val text: String,
    val colorArgb: Long,
    val alpha: Float
)

data class OverlayProjectionSnapshot(
    val enemyBars: List<ProjectedEnemyBar> = emptyList(),
    val floatingTexts: List<ProjectedFloatingText> = emptyList()
)

private data class ThemeLighting(
    val fogRgb: FloatArray,
    val sunDir: FloatArray,
    val sunColor: FloatArray,
    val skyColor: FloatArray,
    val groundColor: FloatArray
)

class Game3DRenderer(
    private val context: Context,
    private val pipelineConfig: RenderPipelineConfig = RenderPipelineConfig(),
    private val onOverlaysProjected: (OverlayProjectionSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile
    var latestState: GameUiState = GameUiState()

    private val shader = ShaderProgram3D()
    private val textures = TextureManager()

    private lateinit var cubeMesh: MeshData
    private lateinit var coneMesh: MeshData
    private lateinit var octaMesh: MeshData
    private lateinit var ringMesh: MeshData
    private lateinit var discMesh: MeshData
    private lateinit var cylinderMesh: MeshData
    private lateinit var icoMesh: MeshData
    private lateinit var domeMesh: MeshData
    private lateinit var sphereMesh: MeshData
    private lateinit var wingMesh: MeshData

    private var customHeroDragon: GpuModel3D? = null

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val invModelMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempWorldVec = FloatArray(4)
    private val tempClipVec = FloatArray(4)

    private var viewportW = 1
    private var viewportH = 1
    private var animClock = 0f

    override fun onSurfaceCreated(unused: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        shader.compile()
        textures.initProceduralTextures()

        cubeMesh = MeshBuilder.createUnitCube().apply { uploadToGpu() }
        coneMesh = MeshBuilder.createCone(14).apply { uploadToGpu() }
        octaMesh = MeshBuilder.createOctahedron().apply { uploadToGpu() }
        ringMesh = MeshBuilder.createRing(28, 0.72f).apply { uploadToGpu() }
        discMesh = MeshBuilder.createDisc(22).apply { uploadToGpu() }
        cylinderMesh = MeshBuilder.createCylinder(14).apply { uploadToGpu() }
        icoMesh = MeshBuilder.createIcosphere(subdivide = true).apply { uploadToGpu() }
        domeMesh = MeshBuilder.createDomeCap(16).apply { uploadToGpu() }
        sphereMesh = MeshBuilder.createUvSphere(10, 16).apply { uploadToGpu() }
        wingMesh = MeshBuilder.createDragonWingMesh().apply { uploadToGpu() }

        customHeroDragon = Model3DLoader.tryLoadHeroDragon(context, textures)
    }

    override fun onSurfaceChanged(unused: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, aspect, 0.8f, 155f)
    }

    override fun onDrawFrame(unused: GL10?) {
        animClock += 0.016f
        val state = latestState
        val lighting = lightingForTheme(state.levelTheme)

        GLES20.glClearColor(lighting.fogRgb[0], lighting.fogRgb[1], lighting.fogRgb[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        GLES20.glUseProgram(shader.programId)
        GLES20.glUniform3fv(shader.uFogColorLoc, 1, lighting.fogRgb, 0)
        GLES20.glUniform3fv(shader.uSunDirLoc, 1, lighting.sunDir, 0)
        GLES20.glUniform3fv(shader.uSunColorLoc, 1, lighting.sunColor, 0)
        GLES20.glUniform3fv(shader.uSkyColorLoc, 1, lighting.skyColor, 0)
        GLES20.glUniform3fv(shader.uGroundColorLoc, 1, lighting.groundColor, 0)
        GLES20.glUniform1f(shader.uTimeLoc, animClock)
        applyDynamicPointLight(state)

        val shakeX = if (state.screenShake > 0.02f) (Random.nextFloat() - 0.5f) * state.screenShake * 0.5f else 0f
        val shakeY = if (state.screenShake > 0.02f) (Random.nextFloat() - 0.5f) * state.screenShake * 0.5f else 0f
        val eyeX = state.camera.eyeX + shakeX
        val eyeY = state.camera.eyeY + shakeY
        val eyeZ = state.camera.eyeZ
        GLES20.glUniform3f(shader.uCameraPosLoc, eyeX, eyeY, eyeZ)

        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX, eyeY, eyeZ,
            state.camera.targetX, state.camera.targetY, state.camera.targetZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Bind multi-texture splatting units for Lost Forest terrain
        bindTextureUnit(0, textures.texWhite, shader.uTexPrimaryLoc)
        bindTextureUnit(1, textures.texDirt, shader.uTexDirtLoc)
        bindTextureUnit(2, textures.texMud, shader.uTexMudLoc)
        bindTextureUnit(3, textures.texWater, shader.uTexWaterLoc)

        // 1. 3D Platforms & Log Bridges
        val (platBody, platTop) = when (state.levelTheme) {
            LevelTheme.ASHEN_WOODS -> Pair(floatArrayOf(0.32f, 0.24f, 0.16f, 1f), floatArrayOf(0.88f, 0.96f, 0.88f, 1f))
            LevelTheme.SHADOW_REFUGE -> Pair(floatArrayOf(0.12f, 0.10f, 0.16f, 1f), floatArrayOf(0.46f, 0.34f, 0.64f, 1f))
            LevelTheme.ABYSS_CITADEL -> Pair(floatArrayOf(0.18f, 0.11f, 0.13f, 1f), floatArrayOf(0.95f, 0.45f, 0.16f, 1f))
            LevelTheme.FROST_PEAKS -> Pair(floatArrayOf(0.18f, 0.32f, 0.46f, 1f), floatArrayOf(0.76f, 0.94f, 1.00f, 1f))
            LevelTheme.STORM_TEMPLE -> Pair(floatArrayOf(0.18f, 0.20f, 0.30f, 1f), floatArrayOf(0.36f, 0.62f, 0.86f, 1f))
        }

        for (p in state.platforms) {
            if (p.isLogBridge) {
                setMaterial(textures.texBark, texScale = 2.2f, renderMode = 0f, spec = 0.08f, shininess = 12f)
                val bark = floatArrayOf(0.84f, 0.72f, 0.58f, 1f)
                val barkAlt = floatArrayOf(0.76f, 0.64f, 0.52f, 1f)
                val logY = p.topY - 0.28f
                drawHorizontalLog(p.x - 0.48f, logY, p.z, 1.05f, p.depth, 5f, bark)
                drawHorizontalLog(p.x + 0.48f, logY - 0.04f, p.z + 0.15f, 0.95f, p.depth * 0.95f, -4f, barkAlt)
            } else {
                val patternMode = when {
                    state.levelTheme == LevelTheme.ASHEN_WOODS && p.topY <= 0.05f -> 2f
                    state.levelTheme == LevelTheme.ASHEN_WOODS -> 3f
                    else -> 1f
                }
                val topThickness = 0.24f.coerceAtMost(p.height * 0.5f)
                val bodyHeight = (p.height - topThickness).coerceAtLeast(0.1f)
                val bodyCenterY = p.topY - topThickness - bodyHeight * 0.5f
                val topCenterY = p.topY - topThickness * 0.5f

                setMaterial(textures.texDirt, texScale = 2.0f, renderMode = 0f, spec = 0.04f, shininess = 8f)
                drawTransformed(cubeMesh, p.x, bodyCenterY, p.z, 0f, p.width, bodyHeight, p.depth, platBody)

                when (patternMode) {
                    2f -> {
                        setMaterial(textures.texGrass, texScale = 1.0f, renderMode = 2f, spec = 0.08f, shininess = 14f)
                        drawTransformed(cubeMesh, p.x, topCenterY, p.z, 0f, p.width + 0.08f, topThickness, p.depth + 0.08f, platTop)
                    }
                    3f -> {
                        setMaterial(textures.texRock, texScale = 2.2f, renderMode = 0f, spec = 0.12f, shininess = 18f)
                        drawTransformed(cubeMesh, p.x, topCenterY, p.z, 0f, p.width + 0.08f, topThickness, p.depth + 0.08f, floatArrayOf(0.84f, 0.92f, 0.82f, 1f))
                    }
                    else -> {
                        setMaterial(textures.texDungeonTile, texScale = 1.0f, renderMode = 1f, spec = 0.20f, shininess = 24f)
                        drawTransformed(cubeMesh, p.x, topCenterY, p.z, 0f, p.width + 0.08f, topThickness, p.depth + 0.08f, platTop)
                    }
                }
            }
        }

        // 2. 3D Hazards
        for (hz in state.hazards) {
            when (hz.kind) {
                HazardKind.LAVA_POOL -> {
                    setMaterial(textures.texWater, texScale = 4.0f, renderMode = 0f, spec = 0.45f, shininess = 32f)
                    drawTransformed(
                        cubeMesh,
                        hz.x, hz.y, hz.z,
                        0f, hz.width, 0.4f, hz.depth,
                        floatArrayOf(1.0f, 0.44f, 0.10f, 1f),
                        emissive = floatArrayOf(0.75f, 0.25f, 0.02f)
                    )
                }
                HazardKind.SWAMP_WATER -> {
                    setMaterial(textures.texLeaves, texScale = 1.2f, renderMode = 0f, spec = 0.22f, shininess = 24f)
                    for (i in 0 until 5) {
                        val lx = hz.x + sin(i * 2.1f + hz.z) * (hz.width * 0.32f)
                        val lz = hz.z + cos(i * 1.7f + hz.x) * (hz.depth * 0.32f)
                        drawTransformed(
                            discMesh,
                            lx, hz.y + 0.05f, lz,
                            i * 55f, 0.65f, 1f, 0.58f,
                            floatArrayOf(0.45f, 0.88f, 0.48f, 0.94f)
                        )
                    }
                }
                HazardKind.SPIKES -> {
                    setMaterial(textures.texRock, texScale = 1.0f, renderMode = 0f, spec = 0.65f, shininess = 48f)
                    for (ix in 0 until 3) {
                        for (iz in 0 until 3) {
                            val sx = hz.x - hz.width * 0.35f + (ix / 2f) * hz.width * 0.7f
                            val sz = hz.z - hz.depth * 0.35f + (iz / 2f) * hz.depth * 0.7f
                            drawTransformed(
                                coneMesh,
                                sx, hz.y + 0.42f, sz,
                                0f, 0.45f, 0.85f, 0.45f,
                                floatArrayOf(0.84f, 0.90f, 0.95f, 1f)
                            )
                        }
                    }
                }
            }
        }

        // 3. 3D Scenery Props & Elemental Boss Gate
        val gateAccent = when (state.levelTheme) {
            LevelTheme.ASHEN_WOODS -> floatArrayOf(0.24f, 0.90f, 0.44f, 0.92f)
            LevelTheme.SHADOW_REFUGE -> floatArrayOf(0.55f, 0.20f, 0.85f, 0.92f)
            LevelTheme.ABYSS_CITADEL -> floatArrayOf(1.0f, 0.38f, 0.08f, 0.92f)
            LevelTheme.FROST_PEAKS -> floatArrayOf(0.20f, 0.88f, 1.0f, 0.92f)
            LevelTheme.STORM_TEMPLE -> floatArrayOf(1.0f, 0.88f, 0.22f, 0.92f)
        }
        for (sc in state.scenery) {
            when (sc.kind) {
                SceneryKind.ASHEN_TREE -> {
                    val trunkH = 3.2f * sc.scale
                    setMaterial(textures.texBark, texScale = 1.8f, renderMode = 0f, spec = 0.06f, shininess = 10f)
                    drawTransformed(cylinderMesh, sc.x, sc.y + trunkH * 0.5f, sc.z, 0f, 0.64f * sc.scale, trunkH, 0.64f * sc.scale, floatArrayOf(0.76f, 0.66f, 0.55f, 1f))

                    setMaterial(
                        textures.texLeaves, texScale = 2.0f, renderMode = 0f,
                        spec = 0.10f, shininess = 16f,
                        rimColor = floatArrayOf(0.08f, 0.22f, 0.08f)
                    )
                    val leafDark = floatArrayOf(0.68f, 0.86f, 0.64f, 1f)
                    val leafMid = floatArrayOf(0.80f, 0.96f, 0.72f, 1f)
                    val leafLight = floatArrayOf(0.92f, 1.00f, 0.78f, 1f)
                    drawTransformed(icoMesh, sc.x, sc.y + trunkH + 0.5f * sc.scale, sc.z, 15f, 2.9f * sc.scale, 2.3f * sc.scale, 2.9f * sc.scale, leafDark)
                    drawTransformed(icoMesh, sc.x - 0.7f * sc.scale, sc.y + trunkH + 0.9f * sc.scale, sc.z + 0.4f * sc.scale, 42f, 2.1f * sc.scale, 1.9f * sc.scale, 2.1f * sc.scale, leafMid)
                    drawTransformed(icoMesh, sc.x + 0.6f * sc.scale, sc.y + trunkH + 1.15f * sc.scale, sc.z - 0.4f * sc.scale, 75f, 2.0f * sc.scale, 1.9f * sc.scale, 2.0f * sc.scale, leafLight)
                }
                SceneryKind.FOREST_ROCK -> {
                    setMaterial(textures.texRock, texScale = 1.6f, renderMode = 0f, spec = 0.16f, shininess = 20f)
                    drawTransformed(icoMesh, sc.x, sc.y + 0.35f * sc.scale, sc.z, sc.x * 18f, 1.45f * sc.scale, 0.95f * sc.scale, 1.25f * sc.scale, floatArrayOf(0.88f, 0.92f, 0.88f, 1f))
                    drawTransformed(icoMesh, sc.x + 0.55f * sc.scale, sc.y + 0.22f * sc.scale, sc.z + 0.3f * sc.scale, sc.z * 11f, 0.85f * sc.scale, 0.65f * sc.scale, 0.85f * sc.scale, floatArrayOf(0.76f, 0.92f, 0.72f, 1f))
                }
                SceneryKind.GLOW_MUSHROOM -> {
                    val stemColor = floatArrayOf(0.88f, 0.92f, 0.90f, 1f)
                    val capColor = when ((abs((sc.x * 3f + sc.z).toInt())) % 4) {
                        0 -> floatArrayOf(0.28f, 0.94f, 1.0f, 1f)
                        1 -> floatArrayOf(1.0f, 0.44f, 0.86f, 1f)
                        2 -> floatArrayOf(1.0f, 0.88f, 0.36f, 1f)
                        else -> floatArrayOf(0.66f, 0.58f, 1.0f, 1f)
                    }
                    val pulse = 0.42f + sin(animClock * 2.5f + sc.z) * 0.10f
                    val em = floatArrayOf(capColor[0] * pulse, capColor[1] * pulse, capColor[2] * pulse)
                    setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.15f, shininess = 14f)
                    drawTransformed(cylinderMesh, sc.x, sc.y + 0.30f * sc.scale, sc.z, 0f, 0.16f * sc.scale, 0.60f * sc.scale, 0.16f * sc.scale, stemColor)
                    setMaterial(textures.texMushroomCap, texScale = 2.0f, renderMode = 0f, spec = 0.48f, shininess = 32f, rimColor = em)
                    drawTransformed(domeMesh, sc.x, sc.y + 0.54f * sc.scale, sc.z, 0f, 0.85f * sc.scale, 0.65f * sc.scale, 0.85f * sc.scale, capColor, em)
                }
                SceneryKind.FOREST_HILL -> {
                    setMaterial(textures.texLeaves, texScale = 4.5f, renderMode = 0f, spec = 0.04f, shininess = 8f)
                    drawTransformed(icoMesh, sc.x, sc.y + 2.0f * sc.scale, sc.z, sc.z * 5f, 11.5f * sc.scale, 6.2f * sc.scale, 11.5f * sc.scale, floatArrayOf(0.56f, 0.72f, 0.54f, 1f))
                    drawTransformed(icoMesh, sc.x + 2.5f * sc.scale, sc.y + 1.4f * sc.scale, sc.z + 2.5f * sc.scale, 25f, 8.2f * sc.scale, 4.4f * sc.scale, 8.2f * sc.scale, floatArrayOf(0.64f, 0.80f, 0.58f, 1f))
                }
                SceneryKind.FALLEN_LOG -> {
                    setMaterial(textures.texBark, texScale = 2.0f, renderMode = 0f, spec = 0.08f, shininess = 12f)
                    drawHorizontalLog(sc.x, sc.y + 0.18f, sc.z, 0.72f * sc.scale, 3.6f * sc.scale, 24f, floatArrayOf(0.80f, 0.68f, 0.54f, 1f))
                }
                SceneryKind.SHADOW_MONOLITH -> {
                    setMaterial(textures.texDungeonTile, texScale = 1.6f, renderMode = 0f, spec = 0.35f, shininess = 28f)
                    drawTransformed(cubeMesh, sc.x, sc.y + 2.4f * sc.scale, sc.z, 0f, 1.1f * sc.scale, 4.8f * sc.scale, 1.1f * sc.scale, floatArrayOf(0.24f, 0.22f, 0.32f, 1f))
                    setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.6f, shininess = 48f)
                    drawTransformed(octaMesh, sc.x, sc.y + 5.2f * sc.scale, sc.z, animClock * 45f, 0.55f * sc.scale, 0.9f * sc.scale, 0.55f * sc.scale, floatArrayOf(0.55f, 0.20f, 0.88f, 1f), floatArrayOf(0.35f, 0.08f, 0.58f))
                }
                SceneryKind.OBSIDIAN_SPIRE -> {
                    setMaterial(textures.texRock, texScale = 1.6f, renderMode = 0f, spec = 0.40f, shininess = 32f)
                    drawTransformed(coneMesh, sc.x, sc.y + 2.2f * sc.scale, sc.z, 0f, 1.5f * sc.scale, 4.4f * sc.scale, 1.5f * sc.scale, floatArrayOf(0.34f, 0.20f, 0.26f, 1f))
                    setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.6f, shininess = 48f)
                    drawTransformed(octaMesh, sc.x, sc.y + 4.3f * sc.scale, sc.z, animClock * 40f, 0.45f * sc.scale, 0.7f * sc.scale, 0.45f * sc.scale, floatArrayOf(1f, 0.45f, 0.1f, 1f), floatArrayOf(0.7f, 0.25f, 0.02f))
                }
                SceneryKind.ICE_CRYSTAL -> {
                    setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.90f, shininess = 64f, rimColor = floatArrayOf(0.28f, 0.72f, 0.95f))
                    drawTransformed(coneMesh, sc.x, sc.y + 2.0f * sc.scale, sc.z, 0f, 1.4f * sc.scale, 4.0f * sc.scale, 1.4f * sc.scale, floatArrayOf(0.45f, 0.88f, 1.0f, 0.92f), floatArrayOf(0.12f, 0.35f, 0.48f))
                    drawTransformed(coneMesh, sc.x + 0.65f * sc.scale, sc.y + 1.2f * sc.scale, sc.z + 0.3f * sc.scale, 18f, 0.8f * sc.scale, 2.4f * sc.scale, 0.8f * sc.scale, floatArrayOf(0.65f, 0.95f, 1.0f, 0.92f), floatArrayOf(0.15f, 0.32f, 0.42f))
                }
                SceneryKind.STORM_OBELISK -> {
                    setMaterial(textures.texDungeonTile, texScale = 1.6f, renderMode = 0f, spec = 0.40f, shininess = 32f)
                    drawTransformed(cubeMesh, sc.x, sc.y + 2.4f * sc.scale, sc.z, 0f, 1.0f * sc.scale, 4.8f * sc.scale, 1.0f * sc.scale, floatArrayOf(0.30f, 0.34f, 0.48f, 1f))
                    setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.75f, shininess = 56f)
                    drawTransformed(octaMesh, sc.x, sc.y + 5.2f * sc.scale, sc.z, animClock * 110f, 0.6f * sc.scale, 0.8f * sc.scale, 0.6f * sc.scale, floatArrayOf(1.0f, 0.88f, 0.20f, 1f), floatArrayOf(0.68f, 0.55f, 0.08f))
                }
                SceneryKind.TORCH -> {
                    setMaterial(textures.texBark, texScale = 1f, renderMode = 0f, spec = 0.1f, shininess = 10f)
                    drawTransformed(cubeMesh, sc.x, sc.y + 1.0f * sc.scale, sc.z, 0f, 0.24f, 2.0f * sc.scale, 0.24f, floatArrayOf(0.65f, 0.52f, 0.44f, 1f))
                    val flicker = 0.55f + sin(animClock * 14f + sc.x) * 0.12f
                    setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.2f, shininess = 16f)
                    drawTransformed(octaMesh, sc.x, sc.y + 2.2f * sc.scale, sc.z, animClock * 90f, flicker, flicker * 1.4f, flicker, floatArrayOf(1f, 0.65f, 0.1f, 1f), floatArrayOf(0.9f, 0.45f, 0.05f))
                }
                SceneryKind.BOSS_GATE -> {
                    val pillarW = 0.9f * sc.scale
                    val pillarH = 4.6f * sc.scale
                    val halfSpan = 2.9f * sc.scale
                    val stone = floatArrayOf(0.65f, 0.70f, 0.68f, 1f)
                    val em = floatArrayOf(gateAccent[0] * 0.55f, gateAccent[1] * 0.55f, gateAccent[2] * 0.55f)
                    setMaterial(textures.texRock, texScale = 1.8f, renderMode = 0f, spec = 0.22f, shininess = 24f)
                    drawTransformed(cubeMesh, sc.x - halfSpan, sc.y + pillarH * 0.5f, sc.z, 0f, pillarW, pillarH, pillarW, stone)
                    drawTransformed(cubeMesh, sc.x + halfSpan, sc.y + pillarH * 0.5f, sc.z, 0f, pillarW, pillarH, pillarW, stone)
                    drawTransformed(cubeMesh, sc.x, sc.y + pillarH + 0.35f * sc.scale, sc.z, 0f, halfSpan * 2f + pillarW * 1.2f, 0.85f * sc.scale, pillarW * 1.15f, stone)

                    setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.55f, shininess = 40f)
                    if (!state.gateUnlocked) {
                        val pulseAlpha = 0.45f + sin(animClock * 4f) * 0.1f
                        val sealedBarrier = floatArrayOf(0.95f, 0.22f, 0.18f, pulseAlpha)
                        val sealedEm = floatArrayOf(0.68f, 0.14f, 0.08f)
                        drawTransformed(
                            cubeMesh,
                            sc.x, sc.y + pillarH * 0.46f, sc.z,
                            0f,
                            halfSpan * 1.8f, pillarH * 0.85f, 0.28f,
                            sealedBarrier, sealedEm
                        )
                        drawTransformed(
                            octaMesh,
                            sc.x, sc.y + pillarH * 0.52f, sc.z,
                            animClock * 35f,
                            0.75f * sc.scale, 1.15f * sc.scale, 0.45f * sc.scale,
                            floatArrayOf(1f, 0.72f, 0.20f, 0.96f),
                            floatArrayOf(0.75f, 0.40f, 0.06f)
                        )
                    } else {
                        drawTransformed(octaMesh, sc.x, sc.y + pillarH * 0.58f, sc.z, animClock * 65f, 0.9f * sc.scale, 1.4f * sc.scale, 0.4f * sc.scale, gateAccent, em)
                    }
                }
            }
        }

        // Ambient Forest Fireflies (luciérnagas) in Level 1
        if (state.levelTheme == LevelTheme.ASHEN_WOODS) {
            setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0f, shininess = 8f)
            val baseZ = state.dragon.z
            val fireflyColor = floatArrayOf(0.75f, 1.0f, 0.45f, 0.92f)
            val fireflyEm = floatArrayOf(0.65f, 0.95f, 0.35f)
            for (i in 0 until 28) {
                val fx = sin(i * 1.9f + animClock * 0.42f) * 14f
                val fy = 0.7f + (sin(i * 2.7f + animClock * 1.1f) * 0.5f + 0.5f) * 3.4f
                val fz = baseZ - 26f + ((i * 3.1f + animClock * 0.8f) % 44f)
                val pulse = 0.14f + sin(animClock * 4f + i) * 0.05f
                drawTransformed(octaMesh, fx, fy, fz, 0f, pulse, pulse, pulse, fireflyColor, fireflyEm)
            }
        }

        // 4. 3D Pickups
        setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.7f, shininess = 48f)
        for (pk in state.pickups) {
            val bobY = pk.y + sin(pk.bobOffset) * 0.22f
            val spin = animClock * 110f + pk.id * 25f
            when (pk.kind) {
                PickupKind.HEART_MEAT -> {
                    drawTransformed(octaMesh, pk.x, bobY, pk.z, spin, 0.65f, 0.65f, 0.65f, floatArrayOf(1f, 0.22f, 0.32f, 1f), floatArrayOf(0.45f, 0.08f, 0.12f))
                }
                PickupKind.FURY_CRYSTAL -> {
                    drawTransformed(octaMesh, pk.x, bobY, pk.z, spin, 0.55f, 0.9f, 0.55f, floatArrayOf(1f, 0.58f, 0.12f, 1f), floatArrayOf(0.55f, 0.28f, 0.04f))
                }
                PickupKind.DRAGON_GEM -> {
                    drawTransformed(octaMesh, pk.x, bobY, pk.z, spin, 0.65f, 0.75f, 0.65f, floatArrayOf(1f, 0.82f, 0.22f, 1f), floatArrayOf(0.48f, 0.35f, 0.05f))
                }
            }
        }

        // 5. Boss Target Ring & Boss 3D
        state.boss?.let { boss ->
            if (!boss.defeated) {
                if (boss.action == BossAction.JUMP_CRUSH_ASCEND) {
                    setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.2f, shininess = 16f)
                    drawTransformed(
                        ringMesh,
                        boss.targetCrushX, 0.08f, boss.targetCrushZ,
                        0f, 2.6f, 1f, 2.6f,
                        floatArrayOf(1f, 0.15f, 0.25f, 0.85f),
                        emissive = floatArrayOf(0.8f, 0.08f, 0.12f)
                    )
                }
                drawBoss3D(boss, state)
            }
        }

        // 6. Enemies 3D
        for (en in state.enemies) {
            drawEnemy3D(en, state)
        }

        // 7. Hero Dragon 3D (loads custom .glb/.obj if present, else textured sculpted Emerald Dragon)
        drawDragon3D(state.dragon, state)

        // 8. Shockwave Rings 3D
        setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.3f, shininess = 24f)
        for (sw in state.shockwaves) {
            val alpha = (sw.life / 0.75f).coerceIn(0.15f, 0.9f)
            val r = ((sw.colorArgb shr 16) and 0xFF) / 255f
            val g = ((sw.colorArgb shr 8) and 0xFF) / 255f
            val b = (sw.colorArgb and 0xFF) / 255f
            drawTransformed(
                ringMesh,
                sw.x, sw.y, sw.z,
                0f, sw.currentRadius, 1f, sw.currentRadius,
                floatArrayOf(r, g, b, alpha),
                emissive = floatArrayOf(r * 0.7f, g * 0.7f, b * 0.7f)
            )
        }

        // 9. Projectiles 3D
        for (pr in state.projectiles) {
            when (pr.kind) {
                ProjectileKind.BOSS_LEAF_BLADE -> {
                    val col = floatArrayOf(0.24f, 0.88f, 0.34f, 1f)
                    drawTransformed(
                        octaMesh,
                        pr.x, pr.y, pr.z,
                        animClock * 520f, pr.radius * 3.0f, pr.radius * 0.55f, pr.radius * 2.2f,
                        col, floatArrayOf(0.10f, 0.45f, 0.16f)
                    )
                }
                ProjectileKind.BOSS_DARK_ORB -> {
                    val col = floatArrayOf(0.05f, 0.04f, 0.08f, 1f)
                    drawTransformed(
                        sphereMesh,
                        pr.x, pr.y, pr.z,
                        animClock * 260f, pr.radius * 2.4f, pr.radius * 2.4f, pr.radius * 2.4f,
                        col, floatArrayOf(0.42f, 0.08f, 0.65f)
                    )
                }
                ProjectileKind.BOSS_WIND_GUST -> {
                    val col = floatArrayOf(0.75f, 0.95f, 1.0f, 0.9f)
                    drawTransformed(
                        ringMesh,
                        pr.x, pr.y, pr.z,
                        animClock * 420f, pr.radius * 2.3f, 1.5f, pr.radius * 2.3f,
                        col, floatArrayOf(0.45f, 0.78f, 0.95f)
                    )
                }
                ProjectileKind.DRAGON_FIREBALL,
                ProjectileKind.GOBLIN_BOLT,
                ProjectileKind.IMP_FIRE,
                ProjectileKind.SALAMANDER_EMBER,
                ProjectileKind.BOSS_FIRE_ORB,
                ProjectileKind.BOSS_ICE_SHARD,
                ProjectileKind.BOSS_LIGHTNING_BOLT -> {
                    val col = when (pr.kind) {
                        ProjectileKind.DRAGON_FIREBALL -> floatArrayOf(1f, 0.52f, 0.08f, 1f)
                        ProjectileKind.GOBLIN_BOLT -> floatArrayOf(0.42f, 1f, 0.18f, 1f)
                        ProjectileKind.IMP_FIRE -> floatArrayOf(1f, 0.25f, 0.05f, 1f)
                        ProjectileKind.SALAMANDER_EMBER -> floatArrayOf(1f, 0.65f, 0.10f, 1f)
                        ProjectileKind.BOSS_FIRE_ORB -> floatArrayOf(1f, 0.30f, 0.06f, 1f)
                        ProjectileKind.BOSS_ICE_SHARD -> floatArrayOf(0.30f, 0.92f, 1f, 1f)
                        ProjectileKind.BOSS_LIGHTNING_BOLT -> floatArrayOf(1f, 0.92f, 0.22f, 1f)
                        else -> floatArrayOf(1f, 0.52f, 0.08f, 1f)
                    }
                    val em = floatArrayOf(col[0] * 0.8f, col[1] * 0.8f, col[2] * 0.8f)
                    val sy = if (pr.kind == ProjectileKind.BOSS_ICE_SHARD) pr.radius * 2.8f else pr.radius * 2.1f
                    drawTransformed(
                        octaMesh,
                        pr.x, pr.y, pr.z,
                        animClock * 240f, pr.radius * 2.1f, sy, pr.radius * 2.1f,
                        col, em
                    )
                }
            }
        }

        // 10. 3D Particles
        for (pt in state.particles) {
            val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            val r = ((pt.colorArgb shr 16) and 0xFF) / 255f
            val g = ((pt.colorArgb shr 8) and 0xFF) / 255f
            val b = (pt.colorArgb and 0xFF) / 255f
            val s = pt.size * (0.4f + alpha * 0.7f)
            drawTransformed(
                octaMesh,
                pt.x, pt.y, pt.z,
                0f, s, s, s,
                floatArrayOf(r, g, b, alpha),
                emissive = floatArrayOf(r * 0.7f, g * 0.7f, b * 0.7f)
            )
        }

        // 11. Project 3D positions to 2D screen coordinates
        if (state.phase == GamePhase.PLAYING) {
            val projectedBars = ArrayList<ProjectedEnemyBar>(state.enemies.size)
            for (en in state.enemies) {
                val screen = projectToScreen(en.x, en.y + en.height + 0.45f, en.z)
                if (screen != null) {
                    projectedBars += ProjectedEnemyBar(
                        id = en.id,
                        screenX = screen.first,
                        screenY = screen.second,
                        hpRatio = (en.hp.toFloat() / en.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)
                    )
                }
            }
            val projectedTexts = ArrayList<ProjectedFloatingText>(state.floatingTexts.size)
            for (ft in state.floatingTexts) {
                val screen = projectToScreen(ft.x, ft.y, ft.z)
                if (screen != null) {
                    projectedTexts += ProjectedFloatingText(
                        id = ft.id,
                        screenX = screen.first,
                        screenY = screen.second,
                        text = ft.text,
                        colorArgb = ft.colorArgb,
                        alpha = (ft.life / 0.9f).coerceIn(0f, 1f)
                    )
                }
            }
            onOverlaysProjected(OverlayProjectionSnapshot(projectedBars, projectedTexts))
        } else {
            onOverlaysProjected(OverlayProjectionSnapshot())
        }
    }

    private fun lightingForTheme(theme: LevelTheme): ThemeLighting {
        return when (theme) {
            LevelTheme.ASHEN_WOODS -> ThemeLighting(
                fogRgb = floatArrayOf(0.14f, 0.27f, 0.20f),
                sunDir = floatArrayOf(0.45f, 0.85f, 0.35f),
                sunColor = floatArrayOf(0.95f, 0.96f, 0.82f),
                skyColor = floatArrayOf(0.42f, 0.58f, 0.48f),
                groundColor = floatArrayOf(0.16f, 0.24f, 0.14f)
            )
            LevelTheme.SHADOW_REFUGE -> ThemeLighting(
                fogRgb = floatArrayOf(0.05f, 0.04f, 0.10f),
                sunDir = floatArrayOf(-0.35f, 0.85f, 0.40f),
                sunColor = floatArrayOf(0.68f, 0.56f, 0.95f),
                skyColor = floatArrayOf(0.24f, 0.18f, 0.36f),
                groundColor = floatArrayOf(0.08f, 0.06f, 0.12f)
            )
            LevelTheme.ABYSS_CITADEL -> ThemeLighting(
                fogRgb = floatArrayOf(0.18f, 0.05f, 0.05f),
                sunDir = floatArrayOf(0.40f, 0.78f, 0.48f),
                sunColor = floatArrayOf(1.00f, 0.68f, 0.42f),
                skyColor = floatArrayOf(0.42f, 0.20f, 0.16f),
                groundColor = floatArrayOf(0.22f, 0.08f, 0.04f)
            )
            LevelTheme.FROST_PEAKS -> ThemeLighting(
                fogRgb = floatArrayOf(0.10f, 0.22f, 0.30f),
                sunDir = floatArrayOf(0.35f, 0.88f, 0.32f),
                sunColor = floatArrayOf(0.84f, 0.95f, 1.00f),
                skyColor = floatArrayOf(0.38f, 0.58f, 0.72f),
                groundColor = floatArrayOf(0.14f, 0.24f, 0.34f)
            )
            LevelTheme.STORM_TEMPLE -> ThemeLighting(
                fogRgb = floatArrayOf(0.07f, 0.09f, 0.20f),
                sunDir = floatArrayOf(-0.42f, 0.82f, 0.38f),
                sunColor = floatArrayOf(0.86f, 0.88f, 1.00f),
                skyColor = floatArrayOf(0.28f, 0.36f, 0.58f),
                groundColor = floatArrayOf(0.10f, 0.12f, 0.22f)
            )
        }
    }

    private fun bindTextureUnit(unit: Int, texId: Int, uniformLoc: Int) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (texId != 0) texId else textures.texWhite)
        GLES20.glUniform1i(uniformLoc, unit)
    }

    private fun setMaterial(
        textureId: Int,
        texScale: Float = 1f,
        renderMode: Float = 0f,
        spec: Float = 0.20f,
        shininess: Float = 20f,
        rimColor: FloatArray = ZERO_RIM
    ) {
        bindTextureUnit(0, textureId, shader.uTexPrimaryLoc)
        GLES20.glUniform1f(shader.uTexScaleLoc, texScale)
        GLES20.glUniform1f(shader.uRenderModeLoc, renderMode)
        GLES20.glUniform1f(shader.uSpecularStrengthLoc, spec)
        GLES20.glUniform1f(shader.uShininessLoc, shininess)
        GLES20.glUniform3fv(shader.uRimColorLoc, 1, rimColor, 0)
    }

    private fun drawHorizontalLog(
        x: Float, y: Float, z: Float,
        diameter: Float, length: Float,
        yawDeg: Float,
        color: FloatArray
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, diameter, length, diameter)
        submitMesh(cylinderMesh, color, ZERO_EMISSIVE)
    }

    private fun findShadowY(state: GameUiState, x: Float, y: Float, z: Float): Float {
        var best = -10f
        for (p in state.platforms) {
            val hw = p.width * 0.5f
            val hd = p.depth * 0.5f
            if (x > p.x - hw && x < p.x + hw && z > p.z - hd && z < p.z + hd && p.topY <= y + 0.35f) {
                if (p.topY > best) best = p.topY
            }
        }
        return if (best > -9f) best + 0.07f else 0.07f
    }

    private fun drawShadowDisc(x: Float, y: Float, z: Float, radius: Float, alpha: Float) {
        setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0f, shininess = 4f)
        GLES20.glDepthMask(false)
        drawTransformed(discMesh, x, y, z, 0f, radius, 1f, radius, floatArrayOf(0f, 0f, 0f, alpha))
        GLES20.glDepthMask(true)
    }

    private fun drawDragon3D(d: DragonState, state: GameUiState) {
        val shadowY = findShadowY(state, d.x, d.y, d.z)
        drawShadowDisc(d.x, shadowY, d.z, 1.05f, 0.38f)

        if (d.invulnTimer > 0f && ((d.invulnTimer * 18f).toInt() % 2 == 0)) return

        val crushGlow = when {
            d.isCrushing -> floatArrayOf(0.6f, 0.45f, 0.08f)
            d.chillTimer > 0f -> floatArrayOf(0.15f, 0.45f, 0.7f)
            else -> ZERO_EMISSIVE
        }

        // If user supplied a custom 3D model (.glb/.obj) in assets/, render it directly with textures!
        val custom = customHeroDragon
        if (custom != null) {
            val bob = if (d.onGround) sin(d.wingPhase * 0.7f) * 0.03f else sin(d.wingPhase) * 0.07f
            for (part in custom.parts) {
                val tex = if (part.textureId != 0) part.textureId else textures.texDragonScales
                setMaterial(
                    textureId = tex,
                    texScale = 1f,
                    renderMode = 0f,
                    spec = 0.36f,
                    shininess = 28f,
                    rimColor = floatArrayOf(0.18f, 0.42f, 0.16f)
                )
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, d.x, d.y + bob, d.z)
                Matrix.rotateM(modelMatrix, 0, d.yawDeg, 0f, 1f, 0f)
                submitMesh(part.mesh, part.baseColor, crushGlow)
            }
            return
        }

        // Sculpted & Textured Emerald Dragon matching the game's green dragon hero
        val dragonGreen = floatArrayOf(0.24f, 0.78f, 0.28f, 1f)
        val darkGreen = floatArrayOf(0.14f, 0.54f, 0.18f, 1f)
        val creamGold = floatArrayOf(0.98f, 0.87f, 0.46f, 1f)
        val wingAmber = floatArrayOf(1.0f, 0.64f, 0.18f, 1f)
        val hornIvory = floatArrayOf(0.92f, 0.84f, 0.58f, 1f)
        val eyeAmber = floatArrayOf(1.0f, 0.78f, 0.18f, 1f)
        val eyePupil = floatArrayOf(0.08f, 0.06f, 0.05f, 1f)
        val rim = floatArrayOf(0.18f, 0.45f, 0.16f)

        val breathBob = if (d.onGround) sin(d.wingPhase * 0.6f) * 0.035f else 0f

        setMaterial(textures.texDragonScales, texScale = 2.4f, renderMode = 0f, spec = 0.36f, shininess = 28f, rimColor = rim)

        // Sculpted muscular torso & chest + golden belly plates
        drawPartRelative(sphereMesh, d.x, d.y + 0.68f + breathBob, d.z, d.yawDeg, 0f, 0f, 0.04f, 0.98f, 0.90f, 1.38f, dragonGreen, crushGlow)
        drawPartRelative(sphereMesh, d.x, d.y + 0.56f + breathBob, d.z, d.yawDeg, 0f, 0f, -0.18f, 0.68f, 0.66f, 1.02f, creamGold, crushGlow)

        // Arched neck & sculpted dragon head + snout
        drawPartRelative(cylinderMesh, d.x, d.y + 1.05f + breathBob, d.z, d.yawDeg, 0f, 0f, -0.50f, 0.44f, 0.55f, 0.44f, dragonGreen, crushGlow)
        drawPartRelative(sphereMesh, d.x, d.y + 1.28f + breathBob, d.z, d.yawDeg, 0f, 0f, -0.74f, 0.72f, 0.62f, 0.86f, dragonGreen, crushGlow)
        drawPartRelative(sphereMesh, d.x, d.y + 1.18f + breathBob, d.z, d.yawDeg, 0f, 0f, -1.04f, 0.48f, 0.36f, 0.56f, dragonGreen, crushGlow)

        // Articulated lower jaw (opens when breathing fire / shooting)
        val jawDrop = if (d.jawOpen > 0f) -0.12f else 0f
        drawPartRelative(sphereMesh, d.x, d.y + 0.99f + breathBob + jawDrop, d.z, d.yawDeg, 0f, 0f, -0.94f, 0.42f, 0.18f, 0.52f, creamGold, crushGlow)

        // Expressive eyes
        setMaterial(textures.texWhite, texScale = 1f, renderMode = 0f, spec = 0.85f, shininess = 60f)
        drawPartRelative(sphereMesh, d.x, d.y + 1.35f + breathBob, d.z, d.yawDeg, -0.24f, 0f, -0.98f, 0.18f, 0.18f, 0.16f, eyeAmber)
        drawPartRelative(sphereMesh, d.x, d.y + 1.35f + breathBob, d.z, d.yawDeg, 0.24f, 0f, -0.98f, 0.18f, 0.18f, 0.16f, eyeAmber)
        drawPartRelative(sphereMesh, d.x, d.y + 1.35f + breathBob, d.z, d.yawDeg, -0.25f, 0f, -1.05f, 0.08f, 0.10f, 0.08f, eyePupil)
        drawPartRelative(sphereMesh, d.x, d.y + 1.35f + breathBob, d.z, d.yawDeg, 0.25f, 0f, -1.05f, 0.08f, 0.10f, 0.08f, eyePupil)

        // Twin curved horns + orange dorsal crest ridges
        setMaterial(textures.texDragonScales, texScale = 1.6f, renderMode = 0f, spec = 0.40f, shininess = 32f, rimColor = rim)
        drawPartRelative(coneMesh, d.x, d.y + 1.66f + breathBob, d.z, d.yawDeg, -0.22f, 0f, -0.58f, 0.18f, 0.48f, 0.18f, hornIvory)
        drawPartRelative(coneMesh, d.x, d.y + 1.66f + breathBob, d.z, d.yawDeg, 0.22f, 0f, -0.58f, 0.18f, 0.48f, 0.18f, hornIvory)
        for (ridgeIdx in 0..2) {
            drawPartRelative(
                coneMesh,
                d.x, d.y + 1.18f - ridgeIdx * 0.14f + breathBob, d.z,
                d.yawDeg,
                0f, 0f, -0.32f + ridgeIdx * 0.34f,
                0.13f, 0.26f, 0.18f,
                wingAmber
            )
        }

        // Articulated hind legs & clawed feet
        val stride = sin(d.wingPhase * 0.7f) * (if (d.onGround && (abs(d.vx) + abs(d.vz)) > 0.5f) 0.18f else 0f)
        drawPartRelative(cylinderMesh, d.x, d.y + 0.28f, d.z, d.yawDeg, -0.34f, 0f, 0.18f + stride, 0.26f, 0.52f, 0.28f, darkGreen, crushGlow)
        drawPartRelative(cylinderMesh, d.x, d.y + 0.28f, d.z, d.yawDeg, 0.34f, 0f, 0.18f - stride, 0.26f, 0.52f, 0.28f, darkGreen, crushGlow)

        // Segmented tapering tail + flame-leaf tail tip
        drawPartRelative(coneMesh, d.x, d.y + 0.54f + breathBob, d.z, d.yawDeg, 0f, 0f, 0.98f, 0.40f, 0.38f, 1.10f, dragonGreen, crushGlow)
        drawPartRelative(octaMesh, d.x, d.y + 0.56f + breathBob, d.z, d.yawDeg, 0f, 0f, 1.54f, 0.26f, 0.22f, 0.36f, wingAmber)

        // Swept-back articulated Dragon Wings (bone spars + amber-gold membrane)
        val flapDeg = sin(d.wingPhase) * 28f
        drawSculptedWing(d.x, d.y + 0.94f + breathBob, d.z, d.yawDeg, hingeX = -0.38f, rollDeg = flapDeg, span = 1.48f, wingColor = wingAmber, sparColor = darkGreen)
        drawSculptedWing(d.x, d.y + 0.94f + breathBob, d.z, d.yawDeg, hingeX = 0.38f, rollDeg = -flapDeg, span = 1.48f, wingColor = wingAmber, sparColor = darkGreen)
    }

    private fun drawSculptedWing(
        rootX: Float, rootY: Float, rootZ: Float,
        yawDeg: Float,
        hingeX: Float,
        rollDeg: Float,
        span: Float,
        wingColor: FloatArray,
        sparColor: FloatArray
    ) {
        val sign = if (hingeX < 0f) -1f else 1f
        // Wing membrane
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rootX, rootY, rootZ)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, hingeX, 0f, 0.12f)
        Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sign * span, 1f, 1.25f)
        submitMesh(wingMesh, wingColor, ZERO_EMISSIVE)

        // Leading wing bone spar
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rootX, rootY, rootZ)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, hingeX, 0.05f, -0.22f)
        Matrix.rotateM(modelMatrix, 0, rollDeg, 0f, 0f, 1f)
        Matrix.translateM(modelMatrix, 0, sign * span * 0.45f, 0.04f, -0.06f)
        Matrix.scaleM(modelMatrix, 0, span * 0.95f, 0.11f, 0.11f)
        submitMesh(cubeMesh, sparColor, ZERO_EMISSIVE)
    }

    private fun drawEnemy3D(e: Enemy, state: GameUiState) {
        val shadowY = findShadowY(state, e.x, e.y, e.z)
        drawShadowDisc(e.x, shadowY, e.z, e.radius * 1.1f, 0.36f)
        val flash = e.hitFlashTimer > 0f
        val em = if (flash) floatArrayOf(0.8f, 0.8f, 0.8f) else ZERO_EMISSIVE
        setMaterial(textures.texDragonScales, texScale = 1.6f, renderMode = 0f, spec = 0.25f, shininess = 20f)

        when (e.type) {
            EnemyType.GOBLIN_SHOOTER -> {
                val green = if (flash) floatArrayOf(1f, 1f, 1f, 1f) else floatArrayOf(0.28f, 0.72f, 0.30f, 1f)
                drawPartRelative(sphereMesh, e.x, e.y + 0.55f, e.z, e.yawDeg, 0f, 0f, 0f, 0.74f, 0.92f, 0.64f, green, em)
                drawPartRelative(sphereMesh, e.x, e.y + 1.18f, e.z, e.yawDeg, 0f, 0f, 0f, 0.56f, 0.50f, 0.56f, floatArrayOf(0.40f, 0.84f, 0.40f, 1f), em)
                drawPartRelative(cubeMesh, e.x, e.y + 0.65f, e.z, e.yawDeg, 0.42f, 0f, -0.45f, 0.18f, 0.18f, 0.78f, floatArrayOf(0.85f, 0.72f, 0.55f, 1f), em)
            }
            EnemyType.CRUSHER_GOLEM -> {
                setMaterial(textures.texRock, texScale = 1.8f, renderMode = 0f, spec = 0.20f, shininess = 18f)
                val slate = if (flash) floatArrayOf(1f, 1f, 1f, 1f) else floatArrayOf(0.54f, 0.62f, 0.68f, 1f)
                drawPartRelative(cubeMesh, e.x, e.y + 0.95f, e.z, e.yawDeg, 0f, 0f, 0f, 1.35f, 1.65f, 1.1f, slate, em)
                drawPartRelative(cubeMesh, e.x, e.y + 1.0f, e.z, e.yawDeg, 0f, 0f, -0.58f, 0.65f, 0.45f, 0.15f, floatArrayOf(1f, 0.38f, 0.05f, 1f), floatArrayOf(0.6f, 0.2f, 0.02f))
                drawPartRelative(cubeMesh, e.x, e.y + 0.85f, e.z, e.yawDeg, -0.82f, 0f, -0.15f, 0.42f, 1.1f, 0.45f, slate, em)
                drawPartRelative(cubeMesh, e.x, e.y + 0.85f, e.z, e.yawDeg, 0.82f, 0f, -0.15f, 0.42f, 1.1f, 0.45f, slate, em)
            }
            EnemyType.FIRE_IMP -> {
                val red = if (flash) floatArrayOf(1f, 1f, 1f, 1f) else floatArrayOf(0.92f, 0.16f, 0.14f, 1f)
                drawPartRelative(octaMesh, e.x, e.y + 0.68f, e.z, e.yawDeg, 0f, 0f, 0f, 0.95f, 1.1f, 0.95f, red, if (flash) em else floatArrayOf(0.3f, 0.05f, 0.02f))
                val flap = sin(e.animPhase) * 28f
                drawSculptedWing(e.x, e.y + 0.75f, e.z, e.yawDeg, -0.35f, flap, 0.95f, floatArrayOf(1f, 0.45f, 0.08f, 1f), red)
                drawSculptedWing(e.x, e.y + 0.75f, e.z, e.yawDeg, 0.35f, -flap, 0.95f, floatArrayOf(1f, 0.45f, 0.08f, 1f), red)
            }
            EnemyType.MAGMA_SALAMANDER -> {
                val mag = if (flash) floatArrayOf(1f, 1f, 1f, 1f) else floatArrayOf(0.94f, 0.34f, 0.08f, 1f)
                drawPartRelative(sphereMesh, e.x, e.y + 0.45f, e.z, e.yawDeg, 0f, 0f, 0f, 0.88f, 0.68f, 1.48f, mag, em)
                drawPartRelative(coneMesh, e.x, e.y + 0.92f, e.z, e.yawDeg, 0f, 0f, 0f, 0.35f, 0.45f, 0.35f, floatArrayOf(1f, 0.75f, 0.15f, 1f), floatArrayOf(0.4f, 0.25f, 0.02f))
            }
        }
    }

    private fun drawBoss3D(b: BossState, state: GameUiState) {
        val shadowY = findShadowY(state, b.x, b.y, b.z)
        drawShadowDisc(b.x, shadowY, b.z, 2.3f, 0.45f)
        val flash = b.hitFlashTimer > 0f

        val baseBody = when (b.element) {
            BossElement.FOREST_LEAVES -> floatArrayOf(0.28f, 0.22f, 0.14f, 1f)
            BossElement.SHADOW_DARKNESS -> floatArrayOf(0.08f, 0.06f, 0.12f, 1f)
            BossElement.FIRE_INFERNO -> floatArrayOf(0.22f, 0.12f, 0.16f, 1f)
            BossElement.ICE_FROST -> floatArrayOf(0.34f, 0.68f, 0.90f, 1f)
            BossElement.STORM_LIGHTNING_WIND -> floatArrayOf(0.18f, 0.22f, 0.40f, 1f)
        }
        val body = when {
            flash -> floatArrayOf(1f, 1f, 1f, 1f)
            b.enraged -> floatArrayOf(
                (baseBody[0] + 0.18f).coerceAtMost(1f),
                (baseBody[1] + 0.05f).coerceAtMost(1f),
                (baseBody[2] + 0.22f).coerceAtMost(1f),
                1f
            )
            else -> baseBody
        }
        val accent = when (b.element) {
            BossElement.FOREST_LEAVES -> floatArrayOf(0.22f, 0.85f, 0.38f, 1f)
            BossElement.SHADOW_DARKNESS -> floatArrayOf(0.62f, 0.18f, 0.92f, 1f)
            BossElement.FIRE_INFERNO -> floatArrayOf(1.0f, 0.34f, 0.08f, 1f)
            BossElement.ICE_FROST -> floatArrayOf(0.45f, 0.94f, 1.0f, 1f)
            BossElement.STORM_LIGHTNING_WIND -> floatArrayOf(1.0f, 0.88f, 0.22f, 1f)
        }
        val hornColor = when (b.element) {
            BossElement.FOREST_LEAVES -> floatArrayOf(0.45f, 0.88f, 0.32f, 1f)
            BossElement.SHADOW_DARKNESS -> floatArrayOf(0.22f, 0.15f, 0.35f, 1f)
            BossElement.ICE_FROST -> floatArrayOf(0.85f, 0.98f, 1f, 1f)
            BossElement.STORM_LIGHTNING_WIND -> floatArrayOf(0.55f, 0.92f, 1f, 1f)
            BossElement.FIRE_INFERNO -> floatArrayOf(1f, 0.78f, 0.22f, 1f)
        }
        val emBoost = if (b.enraged) 0.55f else 0.35f
        val em = if (flash) floatArrayOf(0.85f, 0.85f, 0.85f) else floatArrayOf(accent[0] * emBoost, accent[1] * emBoost, accent[2] * emBoost)

        setMaterial(
            textures.texDragonScales, texScale = 2.8f, renderMode = 0f,
            spec = 0.42f, shininess = 32f,
            rimColor = floatArrayOf(accent[0] * 0.45f, accent[1] * 0.45f, accent[2] * 0.45f)
        )
        drawPartRelative(sphereMesh, b.x, b.y + 1.35f, b.z, b.yawDeg, 0f, 0f, 0f, 2.2f, 1.85f, 2.9f, body, em)
        drawPartRelative(octaMesh, b.x, b.y + 1.35f, b.z, b.yawDeg, 0f, 0f, -1.35f, 1.1f, 1.1f, 0.5f, accent, em)
        drawPartRelative(sphereMesh, b.x, b.y + 2.55f, b.z, b.yawDeg, 0f, 0f, -1.65f, 1.4f, 1.15f, 1.7f, body, em)
        drawPartRelative(coneMesh, b.x, b.y + 3.35f, b.z, b.yawDeg, -0.5f, 0f, -1.3f, 0.35f, 1.1f, 0.35f, hornColor)
        drawPartRelative(coneMesh, b.x, b.y + 3.35f, b.z, b.yawDeg, 0.5f, 0f, -1.3f, 0.35f, 1.1f, 0.35f, hornColor)

        val flap = sin(b.wingPhase) * 26f
        drawSculptedWing(b.x, b.y + 2.0f, b.z, b.yawDeg, -1.0f, flap, 3.2f, accent, body)
        drawSculptedWing(b.x, b.y + 2.0f, b.z, b.yawDeg, 1.0f, -flap, 3.2f, accent, body)
    }

    private fun drawPartRelative(
        mesh: MeshData,
        rootX: Float, rootY: Float, rootZ: Float, yawDeg: Float,
        offX: Float, offY: Float, offZ: Float,
        sx: Float, sy: Float, sz: Float,
        color: FloatArray,
        emissive: FloatArray = ZERO_EMISSIVE
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rootX, rootY, rootZ)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, offX, offY, offZ)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitMesh(mesh, color, emissive)
    }

    private fun drawTransformed(
        mesh: MeshData,
        x: Float, y: Float, z: Float,
        yawDeg: Float,
        sx: Float, sy: Float, sz: Float,
        color: FloatArray,
        emissive: FloatArray = ZERO_EMISSIVE
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitMesh(mesh, color, emissive)
    }

    private fun applyDynamicPointLight(state: GameUiState) {
        if (!pipelineConfig.enableDynamicPointLight) {
            GLES20.glUniform3f(shader.uPointLightPosLoc, 0f, 0f, 0f)
            GLES20.glUniform3f(shader.uPointLightColorLoc, 0f, 0f, 0f)
            GLES20.glUniform1f(shader.uPointLightRadiusLoc, 1f)
            return
        }
        val d = state.dragon
        val playerFireball = state.projectiles.firstOrNull { it.kind == ProjectileKind.DRAGON_FIREBALL }
        when {
            d.isBreathingFire -> {
                val yawRad = Math.toRadians(d.yawDeg.toDouble())
                val lx = d.x - sin(yawRad).toFloat() * 3.0f
                val lz = d.z - cos(yawRad).toFloat() * 3.0f
                GLES20.glUniform3f(shader.uPointLightPosLoc, lx, d.y + 1.5f, lz)
                GLES20.glUniform3f(shader.uPointLightColorLoc, 1.0f, 0.56f, 0.14f)
                GLES20.glUniform1f(shader.uPointLightRadiusLoc, 14f)
            }
            playerFireball != null -> {
                GLES20.glUniform3f(shader.uPointLightPosLoc, playerFireball.x, playerFireball.y + 0.4f, playerFireball.z)
                GLES20.glUniform3f(shader.uPointLightColorLoc, 1.0f, 0.52f, 0.12f)
                GLES20.glUniform1f(shader.uPointLightRadiusLoc, 12f)
            }
            state.levelTheme == LevelTheme.ASHEN_WOODS -> {
                GLES20.glUniform3f(shader.uPointLightPosLoc, d.x, d.y + 2.6f, d.z - 2.0f)
                GLES20.glUniform3f(shader.uPointLightColorLoc, 0.36f, 0.72f, 0.42f)
                GLES20.glUniform1f(shader.uPointLightRadiusLoc, 14f)
            }
            else -> {
                val accent = when (state.levelTheme) {
                    LevelTheme.SHADOW_REFUGE -> floatArrayOf(0.45f, 0.20f, 0.75f)
                    LevelTheme.ABYSS_CITADEL -> floatArrayOf(0.85f, 0.34f, 0.08f)
                    LevelTheme.FROST_PEAKS -> floatArrayOf(0.26f, 0.72f, 0.90f)
                    LevelTheme.STORM_TEMPLE -> floatArrayOf(0.68f, 0.62f, 0.24f)
                    else -> floatArrayOf(0.36f, 0.72f, 0.42f)
                }
                GLES20.glUniform3f(shader.uPointLightPosLoc, d.x, d.y + 2.6f, d.z - 1.5f)
                GLES20.glUniform3fv(shader.uPointLightColorLoc, 1, accent, 0)
                GLES20.glUniform1f(shader.uPointLightRadiusLoc, 13f)
            }
        }
    }

    private fun submitMesh(mesh: MeshData, color: FloatArray, emissive: FloatArray) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelLoc, 1, false, modelMatrix, 0)
        if (pipelineConfig.enableNormalMatrix && Matrix.invertM(invModelMatrix, 0, modelMatrix, 0)) {
            Matrix.transposeM(normalMatrix, 0, invModelMatrix, 0)
            GLES20.glUniformMatrix4fv(shader.uNormalMatLoc, 1, false, normalMatrix, 0)
        } else {
            GLES20.glUniformMatrix4fv(shader.uNormalMatLoc, 1, false, modelMatrix, 0)
        }
        GLES20.glUniform4fv(shader.uColorLoc, 1, color, 0)
        GLES20.glUniform3fv(shader.uEmissiveLoc, 1, emissive, 0)

        GLES20.glEnableVertexAttribArray(shader.aPositionLoc)
        GLES20.glEnableVertexAttribArray(shader.aNormalLoc)
        GLES20.glEnableVertexAttribArray(shader.aTexCoordLoc)

        if (mesh.vboId != 0) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboId)
            GLES20.glVertexAttribPointer(shader.aPositionLoc, 3, GLES20.GL_FLOAT, false, MeshBuilder.STRIDE_BYTES, 0)
            GLES20.glVertexAttribPointer(shader.aNormalLoc, 3, GLES20.GL_FLOAT, false, MeshBuilder.STRIDE_BYTES, 12)
            GLES20.glVertexAttribPointer(shader.aTexCoordLoc, 2, GLES20.GL_FLOAT, false, MeshBuilder.STRIDE_BYTES, 24)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        } else {
            val buf = mesh.buffer
            buf.position(0)
            GLES20.glVertexAttribPointer(shader.aPositionLoc, 3, GLES20.GL_FLOAT, false, MeshBuilder.STRIDE_BYTES, buf)
            buf.position(3)
            GLES20.glVertexAttribPointer(shader.aNormalLoc, 3, GLES20.GL_FLOAT, false, MeshBuilder.STRIDE_BYTES, buf)
            buf.position(6)
            GLES20.glVertexAttribPointer(shader.aTexCoordLoc, 2, GLES20.GL_FLOAT, false, MeshBuilder.STRIDE_BYTES, buf)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        }
    }

    private fun projectToScreen(wx: Float, wy: Float, wz: Float): Pair<Float, Float>? {
        tempWorldVec[0] = wx
        tempWorldVec[1] = wy
        tempWorldVec[2] = wz
        tempWorldVec[3] = 1f
        Matrix.multiplyMV(tempClipVec, 0, vpMatrix, 0, tempWorldVec, 0)
        val w = tempClipVec[3]
        if (w <= 0.1f) return null
        val ndcX = tempClipVec[0] / w
        val ndcY = tempClipVec[1] / w
        if (ndcX < -1.15f || ndcX > 1.15f || ndcY < -1.15f || ndcY > 1.15f) return null
        val sx = (ndcX * 0.5f + 0.5f) * viewportW
        val sy = (0.5f - ndcY * 0.5f) * viewportH
        return Pair(sx, sy)
    }

    companion object {
        private val ZERO_EMISSIVE = floatArrayOf(0f, 0f, 0f)
        private val ZERO_RIM = floatArrayOf(0f, 0f, 0f)
    }
}
