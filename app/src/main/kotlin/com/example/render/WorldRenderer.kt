package com.example.render

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.BuildingEntity
import com.example.game.BuildingType
import com.example.game.GameCatalog
import com.example.game.GameEngine
import com.example.game.ResourceKind
import com.example.game.ResourceNode
import com.example.game.VillagerEntity
import com.example.game.VillagerState
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class WorldRenderer(private val engine: GameEngine) : GLSurfaceView.Renderer {

    private lateinit var meshes: MeshLibrary

    private var litProgram = 0
    private var vtxColorProgram = 0

    // Uniform/Attribute handles for uniform-color shader
    private var uMvp = 0
    private var uModel = 0
    private var uColor = 0
    private var uEmissive = 0
    private var uUnlit = 0
    private var uCamPos = 0
    private var aPos = 0
    private var aNorm = 0

    // Handles for vertex-color shader
    private var vcMvp = 0
    private var vcModel = 0
    private var vcCamPos = 0
    private var vcPos = 0
    private var vcNorm = 0
    private var vcCol = 0

    private var viewW = 1
    private var viewH = 1
    private var lastNano = 0L

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val stack = Array(8) { FloatArray(16) }
    private var stackDepth = 0

    private val pendingTaps = ConcurrentLinkedQueue<Pair<Float, Float>>()

    // Static decorative world data (hills, clouds, birds) matching index.html
    private data class HillData(val x: Float, val z: Float, val w: Float, val h: Float, val d: Float, val rotY: Float, val col: Int, val snowCap: Boolean)
    private data class CloudData(var x: Float, val y: Float, val z: Float, val puffs: List<FloatArray>)
    private data class BirdData(val phase: Float, val r: Float, val h: Float, val speed: Float)

    private val hills = mutableListOf<HillData>()
    private val clouds = mutableListOf<CloudData>()
    private val birds = mutableListOf<BirdData>()

    init {
        val rng = Random(1337)
        fun r(a: Float, b: Float) = a + rng.nextFloat() * (b - a)
        for (i in 0 until 40) {
            val a = i / 40f * (PI * 2).toFloat() + r(-0.06f, 0.06f)
            val d = r(148f, 188f)
            val h = r(16f, 38f)
            hills.add(
                HillData(
                    x = cos(a) * d,
                    z = sin(a) * d,
                    w = r(24f, 40f),
                    h = h,
                    d = r(24f, 40f),
                    rotY = r(0f, 3f),
                    col = if (i % 3 != 0) 0x5D9455 else 0x6B7F8E,
                    snowCap = h > 27f
                )
            )
        }
        for (i in 0 until 9) {
            val puffs = (0 until 4).map { j ->
                floatArrayOf(j * 2.6f - 4f, r(-0.4f, 0.4f), r(-1f, 1f), r(2.4f, 4f), r(1f, 1.5f), r(1.8f, 2.6f))
            }
            clouds.add(CloudData(r(-180f, 180f), r(42f, 62f), r(-180f, 120f), puffs))
        }
        for (b in 0 until 5) {
            birds.add(BirdData(r(0f, 6f), r(22f, 55f), r(15f, 22f), r(0.04f, 0.08f)))
        }
    }

    fun queueTap(sx: Float, sy: Float) {
        pendingTaps.add(sx to sy)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0x8E / 255f, 0xC9 / 255f, 0xEE / 255f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        litProgram = compileProgram(VERT_LIT, FRAG_LIT)
        uMvp = GLES20.glGetUniformLocation(litProgram, "uMvp")
        uModel = GLES20.glGetUniformLocation(litProgram, "uModel")
        uColor = GLES20.glGetUniformLocation(litProgram, "uColor")
        uEmissive = GLES20.glGetUniformLocation(litProgram, "uEmissive")
        uUnlit = GLES20.glGetUniformLocation(litProgram, "uUnlit")
        uCamPos = GLES20.glGetUniformLocation(litProgram, "uCamPos")
        aPos = GLES20.glGetAttribLocation(litProgram, "aPos")
        aNorm = GLES20.glGetAttribLocation(litProgram, "aNorm")

        vtxColorProgram = compileProgram(VERT_VCOL, FRAG_VCOL)
        vcMvp = GLES20.glGetUniformLocation(vtxColorProgram, "uMvp")
        vcModel = GLES20.glGetUniformLocation(vtxColorProgram, "uModel")
        vcCamPos = GLES20.glGetUniformLocation(vtxColorProgram, "uCamPos")
        vcPos = GLES20.glGetAttribLocation(vtxColorProgram, "aPos")
        vcNorm = GLES20.glGetAttribLocation(vtxColorProgram, "aNorm")
        vcCol = GLES20.glGetAttribLocation(vtxColorProgram, "aColor")

        meshes = MeshLibrary()
        lastNano = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewW = max(1, width)
        viewH = max(1, height)
        GLES20.glViewport(0, 0, viewW, viewH)
        Matrix.perspectiveM(projMatrix, 0, 46f, viewW.toFloat() / viewH.toFloat(), 0.5f, 800f)
        if (width < height) {
            synchronized(engine.lock) {
                if (engine.camDist < 48f && !engine.started) engine.camDist = 48f
            }
        }
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNano) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastNano = now

        engine.step(dt)

        val camX: Float
        val camY: Float
        val camZ: Float
        val tgtX: Float
        val tgtZ: Float
        synchronized(engine.lock) {
            val sp = sin(engine.camPitch)
            val cp = cos(engine.camPitch)
            tgtX = engine.camTargetX
            tgtZ = engine.camTargetZ
            camX = tgtX + sin(engine.camYaw) * sp * engine.camDist
            camY = cp * engine.camDist
            camZ = tgtZ + cos(engine.camYaw) * sp * engine.camDist
        }

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, tgtX, 0f, tgtZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Process pending screen taps on GL thread using exact vpMatrix
        while (true) {
            val tap = pendingTaps.poll() ?: break
            handleTapAt(tap.first, tap.second)
        }

        engine.updateProjectedFloats(vpMatrix, viewW, viewH)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Vertex-colored ground, grass tufts, and flowers
        GLES20.glUseProgram(vtxColorProgram)
        GLES20.glUniform3f(vcCamPos, camX, camY, camZ)
        Matrix.setIdentityM(modelMatrix, 0)
        drawVertexColorMesh(meshes.terrain)
        drawVertexColorMesh(meshes.grassTufts)
        drawVertexColorMesh(meshes.flowers)

        // 2. Uniform-color 3D meshes
        GLES20.glUseProgram(litProgram)
        GLES20.glUniform3f(uCamPos, camX, camY, camZ)

        val t = engine.elapsed
        // Plaza & 6 radiating paths
        drawPlazaAndPaths()
        // Lakes
        drawLakes(t)
        // Distant hills
        drawHills()

        // World entities under lock (take lightweight snapshot or iterate under lock quickly)
        synchronized(engine.lock) {
            // Soft contact shadows first (depth write off so no z-fighting)
            GLES20.glDepthMask(false)
            drawShadows()
            GLES20.glDepthMask(true)

            // Resource nodes
            for (n in engine.nodes) {
                drawNode(n, t)
            }

            // Buildings
            for (b in engine.buildings) {
                drawBuilding(b, t)
            }

            // Villagers
            for (v in engine.villagers) {
                val isSelected = v.id in engine.selectedVillagerIds
                drawVillager(v, isSelected, t, engine.started)
            }

            // Target ring
            if (engine.targetRingTimer > 0f) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, engine.targetRingX, 0.08f, engine.targetRingZ)
                Matrix.rotateM(modelMatrix, 0, -90f, 1f, 0f, 0f)
                Matrix.scaleM(modelMatrix, 0, 1.6f, 1.6f, 1f)
                drawMesh(meshes.ring, 0xFFE27A, alpha = 0.95f, unlit = true)
            }

            // Clouds & Birds
            for (c in clouds) {
                c.x += dt * 1.4f
                if (c.x > 200f) c.x = -200f
                drawCloud(c)
            }
            for (b in birds) {
                drawBird(b, t)
            }

            // Particles
            for (pt in engine.particles) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, pt.x, pt.y, pt.z)
                Matrix.rotateM(modelMatrix, 0, pt.rot * 57.3f, 1f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.16f, 0.16f, 0.16f)
                val alpha = (1f - pt.t / pt.life).coerceIn(0f, 1f)
                drawMesh(meshes.box, pt.colorRgb, alpha = alpha, unlit = true)
            }

            // Placement ghost
            val placing = engine.placingType
            if (placing != null && engine.ghostPlaced) {
                drawGhost(placing, engine.ghostX, engine.ghostZ, engine.ghostValid)
            }
        }
    }

    // --- Raycasting ---
    private fun handleTapAt(sx: Float, sy: Float) {
        val invVP = FloatArray(16)
        if (!Matrix.invertM(invVP, 0, vpMatrix, 0)) return
        val ndcX = (sx / viewW) * 2f - 1f
        val ndcY = -(sy / viewH) * 2f + 1f

        val near = FloatArray(4)
        val far = FloatArray(4)
        Matrix.multiplyMV(near, 0, invVP, 0, floatArrayOf(ndcX, ndcY, -1f, 1f), 0)
        Matrix.multiplyMV(far, 0, invVP, 0, floatArrayOf(ndcX, ndcY, 1f, 1f), 0)
        if (abs(near[3]) < 1e-5f || abs(far[3]) < 1e-5f) return

        val ox = near[0] / near[3]
        val oy = near[1] / near[3]
        val oz = near[2] / near[3]
        val fx = far[0] / far[3]
        val fy = far[1] / far[3]
        val fz = far[2] / far[3]

        var dx = fx - ox
        var dy = fy - oy
        var dz = fz - oz
        val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(1e-6f)
        dx /= len; dy /= len; dz /= len

        var groundX: Float? = null
        var groundZ: Float? = null
        if (abs(dy) > 1e-4f) {
            val tGround = -oy / dy
            if (tGround > 0f) {
                groundX = ox + dx * tGround
                groundZ = oz + dz * tGround
            }
        }

        fun raySphereDist(cx: Float, cy: Float, cz: Float, r: Float): Float? {
            val vx = cx - ox; val vy = cy - oy; val vz = cz - oz
            val proj = vx * dx + vy * dy + vz * dz
            if (proj < 0f) return null
            val d2 = (vx * vx + vy * vy + vz * vz) - proj * proj
            return if (d2 <= r * r) proj else null
        }

        var hitVillagerId: Int? = null
        var hitNodeId: Int? = null
        var hitBuildingId: Int? = null
        var bestT = Float.MAX_VALUE

        synchronized(engine.lock) {
            if (engine.placingType == null) {
                for (v in engine.villagers) {
                    val d = raySphereDist(v.x, 1.0f, v.z, 1.15f)
                    if (d != null && d < bestT) {
                        bestT = d
                        hitVillagerId = v.id
                    }
                }
                for (n in engine.nodes) {
                    if (n.amount <= 0f) continue
                    val cy = if (n.kind == ResourceKind.WOOD) 2.2f else 0.8f
                    val d = raySphereDist(n.x, cy, n.z, n.radius + 0.9f)
                    if (d != null && d < bestT) {
                        bestT = d
                        hitVillagerId = null
                        hitNodeId = n.id
                    }
                }
                for (b in engine.buildings) {
                    val d = raySphereDist(b.x, 1.6f, b.z, b.radius + 0.5f)
                    if (d != null && d < bestT) {
                        bestT = d
                        hitVillagerId = null
                        hitNodeId = null
                        hitBuildingId = b.id
                    }
                }
            }
        }

        engine.handleWorldTap(hitVillagerId, hitNodeId, hitBuildingId, groundX, groundZ)
    }

    // --- Drawing Helpers ---
    private fun pushMatrix() {
        System.arraycopy(modelMatrix, 0, stack[stackDepth], 0, 16)
        stackDepth++
    }

    private fun popMatrix() {
        stackDepth--
        System.arraycopy(stack[stackDepth], 0, modelMatrix, 0, 16)
    }

    private fun drawVertexColorMesh(mesh: GlMesh) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(vcMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(vcModel, 1, false, modelMatrix, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboId)
        val stride = 9 * 4
        GLES20.glEnableVertexAttribArray(vcPos)
        GLES20.glVertexAttribPointer(vcPos, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glEnableVertexAttribArray(vcNorm)
        GLES20.glVertexAttribPointer(vcNorm, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
        GLES20.glEnableVertexAttribArray(vcCol)
        GLES20.glVertexAttribPointer(vcCol, 3, GLES20.GL_FLOAT, false, stride, 6 * 4)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(vcPos)
        GLES20.glDisableVertexAttribArray(vcNorm)
        GLES20.glDisableVertexAttribArray(vcCol)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun drawMesh(
        mesh: GlMesh,
        colorRgb: Int,
        alpha: Float = 1f,
        emissive: Float = 0f,
        unlit: Boolean = false
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        val r = ((colorRgb shr 16) and 0xFF) / 255f
        val g = ((colorRgb shr 8) and 0xFF) / 255f
        val b = (colorRgb and 0xFF) / 255f
        GLES20.glUniform4f(uColor, r, g, b, alpha)
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uUnlit, if (unlit) 1f else 0f)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, mesh.vboId)
        val stride = 6 * 4
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glEnableVertexAttribArray(aNorm)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        GLES20.glDisableVertexAttribArray(aPos)
        GLES20.glDisableVertexAttribArray(aNorm)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun drawPart(
        mesh: GlMesh,
        colorRgb: Int,
        x: Float, y: Float, z: Float,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
        rxDeg: Float = 0f, ryDeg: Float = 0f, rzDeg: Float = 0f,
        alpha: Float = 1f, emissive: Float = 0f, unlit: Boolean = false
    ) {
        pushMatrix()
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (ryDeg != 0f) Matrix.rotateM(modelMatrix, 0, ryDeg, 0f, 1f, 0f)
        if (rxDeg != 0f) Matrix.rotateM(modelMatrix, 0, rxDeg, 1f, 0f, 0f)
        if (rzDeg != 0f) Matrix.rotateM(modelMatrix, 0, rzDeg, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        drawMesh(mesh, colorRgb, alpha, emissive, unlit)
        popMatrix()
    }

    private fun drawPlazaAndPaths() {
        Matrix.setIdentityM(modelMatrix, 0)
        drawPart(meshes.disc, 0xC9A86A, 0f, 0.03f, 0f, 7.5f, 7.5f, 1f, rxDeg = -90f)
        drawPart(meshes.ringThin, 0xA8A29A, 0f, 0.035f, 0f, 8.1f, 8.1f, 1f, rxDeg = -90f)
        val paths = arrayOf(
            floatArrayOf(-1f, -0.35f, 72f),
            floatArrayOf(0.85f, -0.6f, 64f),
            floatArrayOf(0.25f, 1f, 62f),
            floatArrayOf(-0.7f, 0.75f, 58f),
            floatArrayOf(0.95f, 0.45f, 52f),
            floatArrayOf(-0.25f, -1f, 58f)
        )
        for (p in paths) {
            val len = p[2]
            val ang = kotlin.math.atan2(p[1], p[0])
            drawPart(
                meshes.box, 0xC9A86A,
                cos(ang) * len * 0.5f, 0.02f, sin(ang) * len * 0.5f,
                len, 0.04f, 2.2f,
                ryDeg = -ang * 57.2958f
            )
        }
    }

    private fun drawLakes(t: Float) {
        Matrix.setIdentityM(modelMatrix, 0)
        val waterAlpha = 0.88f + sin(t * 1.4f) * 0.05f
        for (lk in GameCatalog.LAKES) {
            drawPart(meshes.disc, 0xE3CF9A, lk.x, 0.025f, lk.z, lk.rx + 1.6f, lk.rz + 1.6f, 1f, rxDeg = -90f)
            drawPart(meshes.disc, 0x3D8FC4, lk.x, 0.09f, lk.z, lk.rx, lk.rz, 1f, rxDeg = -90f, alpha = waterAlpha)
        }
    }

    private fun drawHills() {
        Matrix.setIdentityM(modelMatrix, 0)
        for (h in hills) {
            drawPart(meshes.cone6, h.col, h.x, h.h * 0.5f - 1f, h.z, h.w, h.h, h.d, ryDeg = h.rotY * 57.3f)
            if (h.snowCap) {
                drawPart(meshes.cone6, 0xFFFFFF, h.x, h.h - 1f - h.h * 0.14f, h.z, 8f, h.h * 0.3f, 8f, ryDeg = h.rotY * 57.3f)
            }
        }
    }

    private fun drawShadows() {
        Matrix.setIdentityM(modelMatrix, 0)
        val shCol = 0x26441E
        for (n in engine.nodes) {
            if (n.amount <= 0f) continue
            val r = n.radius * 1.25f
            drawPart(meshes.disc, shCol, n.x + 0.3f, 0.045f, n.z + 0.2f, r, r, 1f, rxDeg = -90f, alpha = 0.28f, unlit = true)
        }
        for (b in engine.buildings) {
            val sx = (b.hw ?: b.radius) * 1.15f
            val sz = (b.hd ?: b.radius) * 1.15f
            drawPart(meshes.disc, shCol, b.x + 0.4f, 0.045f, b.z + 0.3f, sx, sz, 1f, rxDeg = -90f, alpha = 0.26f, unlit = true)
        }
        for (v in engine.villagers) {
            drawPart(meshes.disc, shCol, v.x + 0.1f, 0.048f, v.z + 0.1f, 0.55f, 0.55f, 1f, rxDeg = -90f, alpha = 0.28f, unlit = true)
        }
    }

    private fun drawNode(n: ResourceNode, t: Float) {
        if (n.amount <= 0f && n.kind != ResourceKind.WOOD) return
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, n.x, 0f, n.z)
        if (n.amount <= 0f && n.kind == ResourceKind.WOOD) {
            // Tree stump
            Matrix.rotateM(modelMatrix, 0, n.rotY * 57.3f, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 1f, 0.35f, 1f)
            val s = n.baseScale
            drawPart(meshes.cyl, 0x7A5230, 0f, 0.9f * s, 0f, 0.26f * s, 1.8f * s, 0.26f * s)
            return
        }
        val frac = (n.amount / n.max).coerceIn(0f, 1f)
        val sc = max(0.25f, 0.45f + 0.55f * frac)
        Matrix.scaleM(modelMatrix, 0, sc, sc, sc)

        when (n.kind) {
            ResourceKind.WOOD -> {
                Matrix.rotateM(modelMatrix, 0, n.rotY * 57.3f, 0f, 1f, 0f)
                val sway = sin(t * 1.1f + n.swayPhase) * 0.7f
                Matrix.rotateM(modelMatrix, 0, sway, 0f, 0f, 1f)
                val s = n.baseScale
                drawPart(meshes.cyl, 0x7A5230, 0f, 0.9f * s, 0f, 0.26f * s, 1.8f * s, 0.26f * s)
                if (n.isPine) {
                    drawPart(meshes.cone, 0x2E6B34, 0f, 2.9f * s, 0f, 1.7f * s, 3f * s, 1.7f * s)
                    drawPart(meshes.cone, 0x3A7D3C, 0f, 4.4f * s, 0f, 1.25f * s, 2.4f * s, 1.25f * s)
                    drawPart(meshes.cone, 0x2E6B34, 0f, 5.7f * s, 0f, 0.8f * s, 1.7f * s, 0.8f * s)
                } else {
                    val col = if (n.seed % 2 == 0) 0x4F9A44 else 0x65B04E
                    drawPart(meshes.sphere, col, 0f, 3.3f * s, 0f, 1.9f * s, 1.7f * s, 1.9f * s)
                    drawPart(meshes.sphere, 0x65B04E, 0.9f * s, 2.5f * s, 0.4f * s, 1.1f * s, 1f * s, 1.1f * s)
                    drawPart(meshes.sphere, 0x4F9A44, -0.9f * s, 2.6f * s, -0.3f * s, 1f * s, 0.95f * s, 1f * s)
                }
            }
            ResourceKind.STONE -> {
                val s = n.baseScale
                val rot = (n.seed and 255).toFloat()
                drawPart(meshes.rock, 0x8D959D, 0f, s * 0.62f, 0f, s, s * 0.85f, s, rxDeg = rot, ryDeg = rot * 1.3f)
                drawPart(meshes.rock, 0x6E767E, s * 0.8f, s * 0.35f, s * 0.3f, s * 0.55f, s * 0.45f, s * 0.55f, ryDeg = rot)
                drawPart(meshes.rock, 0x8D959D, -s * 0.75f, s * 0.3f, -s * 0.2f, s * 0.45f, s * 0.4f, s * 0.45f)
            }
            ResourceKind.FOOD -> {
                drawPart(meshes.sphere, 0x4F9A44, 0f, 0.75f, 0f, 1.25f, 0.85f, 1.25f)
                drawPart(meshes.sphere, 0x65B04E, 0.7f, 0.55f, 0.35f, 0.8f, 0.6f, 0.8f)
                drawPart(meshes.sphere, 0x3A7D3C, -0.7f, 0.55f, -0.3f, 0.75f, 0.58f, 0.75f)
                for (i in 0 until 6) {
                    val a = ((n.seed + i * 73) % 628) / 100f
                    val dist = 0.7f + ((n.seed + i * 19) % 45) / 100f
                    val by = 0.5f + ((n.seed + i * 31) % 75) / 100f
                    drawPart(meshes.sphere, 0xC23B4E, cos(a) * dist, by, sin(a) * dist, 0.13f, 0.13f, 0.13f)
                }
            }
        }
    }

    private fun houseBody(w: Float, h: Float, d: Float, wallCol: Int, roofCol: Int) {
        drawPart(meshes.box, wallCol, 0f, h * 0.5f, 0f, w, h, d)
        val corners = arrayOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1)
        for ((cx, cz) in corners) {
            drawPart(meshes.box, 0x6E4A26, cx * (w * 0.5f - 0.09f), h * 0.5f, cz * (d * 0.5f - 0.09f), 0.2f, h, 0.2f)
        }
        drawPart(meshes.box, 0x6E4A26, 0f, h - 0.12f, d * 0.5f + 0.02f, w, 0.24f, 0.08f)
        drawPart(meshes.roofPrism, roofCol, 0f, h, 0f, w + 0.7f, h * 0.62f, d + 0.7f)
        drawPart(meshes.box, 0x5D3D1E, 0f, 0.75f, d * 0.5f + 0.05f, 0.72f, 1.5f, 0.1f)
        drawPart(meshes.sphere, 0xD9A83C, 0.24f, 0.78f, d * 0.5f + 0.13f, 0.07f, 0.07f, 0.07f)
        drawPart(meshes.box, 0xFFD977, -w / 4f, h * 0.58f, d * 0.5f + 0.04f, 0.62f, 0.62f, 0.08f, emissive = 0.55f)
        drawPart(meshes.box, 0xFFD977, w / 4f, h * 0.58f, d * 0.5f + 0.04f, 0.62f, 0.62f, 0.08f, emissive = 0.55f)
        drawPart(meshes.box, 0xFFD977, w * 0.5f + 0.04f, h * 0.58f, 0f, 0.08f, 0.58f, 0.58f, emissive = 0.55f)
        drawPart(meshes.box, 0xA8A29A, w * 0.3f, h + h * 0.42f, -d * 0.18f, 0.45f, 1.1f, 0.45f)
    }

    private fun drawBuilding(b: BuildingEntity, t: Float) {
        val roofMats = intArrayOf(0xA8442F, 0x7A4A2A, 0x3F6391, 0x8A5A8E, 0x4D7A52)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, b.x, 0f, b.z)
        Matrix.rotateM(modelMatrix, 0, b.rotY * 57.2958f, 0f, 1f, 0f)

        val baseScale = if (b.type == BuildingType.TOWN_HALL) 1f + (b.level - 1) * 0.22f else 1f
        val sy = if (b.done) baseScale else baseScale * (0.12f + 0.88f * b.progress.coerceIn(0f, 1f))
        Matrix.scaleM(modelMatrix, 0, baseScale, sy, baseScale)

        drawBuildingGeometry(b.type, b.level, b.roofColorIdx, b.wallAlt, roofMats, t)

        if (!b.done) {
            val r = b.radius * 0.92f
            val poles = arrayOf(-r to -r, r to -r, -r to r, r to r)
            for ((px, pz) in poles) {
                drawPart(meshes.cyl, 0x6E4A26, px, 1.7f, pz, 0.07f, 3.4f, 0.07f)
            }
            drawPart(meshes.box, 0x6E4A26, 0f, 3.3f, -r, r * 2f, 0.1f, 0.1f)
            drawPart(meshes.box, 0x6E4A26, 0f, 3.3f, r, r * 2f, 0.1f, 0.1f)
        }
    }

    private fun drawBuildingGeometry(
        type: BuildingType,
        level: Int,
        roofColorIdx: Int,
        wallAlt: Boolean,
        roofMats: IntArray,
        t: Float
    ) {
        val wall1 = 0xF3E3C2
        val wall2 = 0xE8D3AC
        val timber = 0x6E4A26
        val stone = 0xA8A29A
        val roofR = 0xA8442F
        val roofBl = 0x3F6391
        val roofB = 0x7A4A2A

        when (type) {
            BuildingType.TOWN_HALL -> {
                houseBody(6.4f, 3.4f, 5.2f, wall1, roofR)
                drawPart(meshes.box, stone, -3.4f, 3.1f, 0f, 2f, 6.2f, 2f)
                drawPart(meshes.cone, roofBl, -3.4f, 7.3f, 0f, 1.8f, 2.4f, 1.8f)
                drawPart(meshes.cyl, 0xFFFFFF, -3.4f, 5.2f, 1.03f, 0.62f, 0.62f, 0.1f, rxDeg = 90f)
                drawPart(meshes.box, timber, -3.4f, 5.35f, 1.1f, 0.08f, 0.4f, 0.05f)
                drawPart(meshes.box, timber, -3.25f, 5.2f, 1.1f, 0.34f, 0.08f, 0.05f)
                drawPart(meshes.box, 0xFFD977, -3.4f, 3.4f, 1.03f, 0.6f, 0.9f, 0.08f, emissive = 0.55f)
                // Flag
                drawPart(meshes.cyl, timber, 0f, 6.1f, 0f, 0.06f, 2.4f, 0.06f)
                drawPart(meshes.box, 0xC23B4E, 0.75f, 6.9f, 0f, 1.5f, 0.75f, 0.05f, ryDeg = sin(t * 3.2f) * 16f)
                // Steps + banners
                drawPart(meshes.box, stone, 0f, 0.16f, 3.1f, 2.6f, 0.32f, 1.1f)
                drawPart(meshes.box, roofBl, -1.9f, 2.2f, 2.66f, 0.7f, 1.7f, 0.07f)
                drawPart(meshes.box, roofBl, 1.9f, 2.2f, 2.66f, 0.7f, 1.7f, 0.07f)
                if (level >= 2) {
                    pushMatrix()
                    Matrix.translateM(modelMatrix, 0, 4.6f, 0f, -0.4f)
                    houseBody(3.2f, 2.4f, 3f, wall2, roofBl)
                    popMatrix()
                }
                if (level >= 3) {
                    pushMatrix()
                    Matrix.translateM(modelMatrix, 0, -5.6f, 0f, 2.6f)
                    houseBody(2.8f, 2.2f, 2.6f, wall1, roofR)
                    popMatrix()
                }
            }
            BuildingType.HOUSE -> {
                houseBody(3.4f, 2.2f, 3f, if (wallAlt) wall1 else wall2, roofMats[roofColorIdx % roofMats.size])
                drawPart(meshes.box, 0xC9A86A, 0f, 0.05f, 2.2f, 1.1f, 0.08f, 1.6f)
                val flwCols = intArrayOf(0xFF8FB0, 0xFFD94D, 0xFFFFFF)
                for (i in 0 until 4) {
                    val fx = -1.3f + i * 0.85f
                    drawPart(meshes.sphere, flwCols[i % 3], fx, 0.22f, 1.85f, 0.13f, 0.13f, 0.13f)
                }
            }
            BuildingType.ROW_HOUSES -> {
                val offsets = floatArrayOf(-3.6f, 0f, 3.6f)
                offsets.forEachIndexed { idx, off ->
                    pushMatrix()
                    Matrix.translateM(modelMatrix, 0, off, 0f, 0f)
                    houseBody(3.3f, 2.4f + (if (idx == 1) 0.35f else 0f), 3f,
                        if (idx == 1) wall2 else wall1, roofMats[idx % roofMats.size])
                    popMatrix()
                }
                drawPart(meshes.box, 0xC9A86A, 0f, 0.05f, 2.3f, 10.8f, 0.08f, 1.5f)
                val flwCols = intArrayOf(0xFF8FB0, 0xFFD94D, 0xFFFFFF)
                for (ri in 0 until 7) {
                    drawPart(meshes.sphere, flwCols[ri % 3], -4.8f + ri * 1.6f, 0.22f, 1.85f, 0.13f, 0.13f, 0.13f)
                }
            }
            BuildingType.STONE_HOUSE -> {
                houseBody(3.4f, 3.1f, 3f, stone, roofBl)
                drawPart(meshes.box, 0xFFD977, -0.85f, 2.45f, 1.54f, 0.55f, 0.7f, 0.08f, emissive = 0.55f)
                drawPart(meshes.box, 0xFFD977, 0.85f, 2.45f, 1.54f, 0.55f, 0.7f, 0.08f, emissive = 0.55f)
                drawPart(meshes.box, 0xC9A86A, 0f, 0.05f, 2.2f, 1.1f, 0.08f, 1.6f)
            }
            BuildingType.BAKERY -> {
                houseBody(4.2f, 2.6f, 3.4f, wall1, 0xC26A3C)
                drawPart(meshes.sphere, 0xB08A6A, 2.9f, 0.95f, 0.6f, 1.15f, 1.05f, 1.15f)
                drawPart(meshes.cyl, 0x6E767E, 2.9f, 2.5f, 0.6f, 0.3f, 1.6f, 0.3f)
                drawPart(meshes.box, 0x8A5A2E, 0f, 2.05f, 1.78f, 1.7f, 0.55f, 0.1f)
                drawPart(meshes.sphere, 0xE6BC4E, -0.45f, 2.05f, 1.86f, 0.2f, 0.2f, 0.08f)
                drawPart(meshes.sphere, 0xE6BC4E, 0.45f, 2.05f, 1.86f, 0.2f, 0.2f, 0.08f)
                for (bi in 0 until 3) {
                    drawPart(meshes.cyl, 0x7A5230, -2.9f, 0.4f, -0.8f + bi * 0.8f, 0.3f, 1.5f, 0.3f, rzDeg = 90f)
                }
            }
            BuildingType.FARM -> {
                drawPart(meshes.box, 0x7A5A34, 0f, 0.09f, 0f, 6.6f, 0.18f, 6.6f)
                for (r in 0 until 5) {
                    drawPart(meshes.box, 0x8A683C, 0f, 0.2f, -2.6f + r * 1.3f, 6.2f, 0.12f, 0.7f)
                    for (c in 0 until 7) {
                        val wx = -2.7f + c * 0.9f
                        val wz = -2.6f + r * 1.3f
                        drawPart(meshes.cone, 0xE6BC4E, wx, 0.62f, wz, 0.24f, 0.85f, 0.24f)
                    }
                }
                for (f in -3..3) {
                    drawPart(meshes.box, timber, f * 1.05f, 0.4f, -3.45f, 0.12f, 0.8f, 0.12f)
                    drawPart(meshes.box, timber, f * 1.05f, 0.4f, 3.45f, 0.12f, 0.8f, 0.12f)
                    drawPart(meshes.box, timber, -3.45f, 0.4f, f * 1.05f, 0.12f, 0.8f, 0.12f)
                    drawPart(meshes.box, timber, 3.45f, 0.4f, f * 1.05f, 0.12f, 0.8f, 0.12f)
                }
                drawPart(meshes.box, timber, 0f, 0.62f, -3.45f, 6.9f, 0.1f, 0.08f)
                drawPart(meshes.box, timber, 0f, 0.62f, 3.45f, 6.9f, 0.1f, 0.08f)
                drawPart(meshes.box, timber, -3.45f, 0.62f, 0f, 0.08f, 0.1f, 6.9f)
                drawPart(meshes.box, timber, 3.45f, 0.62f, 0f, 0.08f, 0.1f, 6.9f)
                // Scarecrow
                drawPart(meshes.cyl, timber, 2.2f, 1f, -2.2f, 0.07f, 2f, 0.07f)
                drawPart(meshes.box, 0xB5563C, 2.2f, 1.45f, -2.2f, 1.3f, 0.14f, 0.14f)
                drawPart(meshes.sphere, 0xF2C894, 2.2f, 2.15f, -2.2f, 0.3f, 0.3f, 0.3f)
                drawPart(meshes.cone, 0xE6BC4E, 2.2f, 2.5f, -2.2f, 0.48f, 0.4f, 0.48f)
            }
            BuildingType.LUMBER -> {
                houseBody(4.2f, 2.5f, 3.4f, wall2, roofB)
                for (li in 0 until 5) {
                    val ly = 0.35f + (if (li > 2) 0.62f else 0f)
                    val lz = -1f + (li % 3) * 0.75f
                    drawPart(meshes.cyl, 0x7A5230, -3.1f, ly, lz, 0.34f, 2.6f, 0.34f, rzDeg = 90f)
                    drawPart(meshes.cyl, 0xE0B878, -4.42f, ly, lz, 0.3f, 0.06f, 0.3f, rzDeg = 90f)
                }
                drawPart(meshes.cyl, 0xC7CED4, 3f, 0.95f, 1.2f, 0.75f, 0.75f, 0.09f, rxDeg = 90f, rzDeg = t * 126f)
                drawPart(meshes.box, timber, 3f, 0.45f, 1.2f, 1.7f, 0.9f, 0.9f)
            }
            BuildingType.QUARRY -> {
                houseBody(3.8f, 2.4f, 3.2f, stone, roofBl)
                drawPart(meshes.rock, 0x8D959D, -2.9f, 0.6f, 0.8f, 1f, 0.8f, 1f)
                drawPart(meshes.rock, 0x6E767E, -2.2f, 0.4f, 1.9f, 0.65f, 0.55f, 0.65f)
                drawPart(meshes.rock, 0x8D959D, 2.8f, 0.5f, 1.4f, 0.8f, 0.65f, 0.8f)
                drawPart(meshes.box, stone, 2.7f, 0.35f, -1.2f, 1.1f, 0.7f, 0.8f)
                drawPart(meshes.box, stone, 2.7f, 1.0f, -1.2f, 0.9f, 0.6f, 0.7f)
                drawPart(meshes.cyl, timber, -2.6f, 2.2f, -1.6f, 0.13f, 4.4f, 0.13f)
                drawPart(meshes.box, timber, -1.4f, 4.3f, -1.6f, 2.8f, 0.16f, 0.16f)
                drawPart(meshes.cyl, timber, -0.2f, 3.6f, -1.6f, 0.03f, 1.4f, 0.03f)
                drawPart(meshes.rock, 0x8D959D, -0.2f, 2.7f, -1.6f, 0.42f, 0.38f, 0.42f)
            }
            BuildingType.WORKSHOP -> {
                houseBody(4.6f, 2.9f, 3.8f, wall1, 0x5D6B73)
                drawPart(meshes.cyl, 0x6E767E, 1.5f, 4.6f, -0.8f, 0.34f, 2.2f, 0.34f)
                drawPart(meshes.torus, 0xB08A3C, 0f, 2.1f, 1.98f, rzDeg = t * 126f)
                drawPart(meshes.box, timber, -3f, 0.5f, 1f, 1.4f, 1f, 1f)
                drawPart(meshes.cyl, 0x7A5230, 3f, 0.55f, 1.2f, 0.5f, 1.1f, 0.5f)
            }
            BuildingType.WINDMILL -> {
                drawPart(meshes.windmillTower, wall1, 0f, 3.2f, 0f)
                drawPart(meshes.cone, roofB, 0f, 7.3f, 0f, 1.65f, 2f, 1.65f)
                drawPart(meshes.box, 0x5D3D1E, 0f, 0.8f, 1.55f, 0.75f, 1.6f, 0.12f)
                drawPart(meshes.box, 0xFFD977, 0f, 3.6f, 1.32f, 0.55f, 0.7f, 0.1f, emissive = 0.55f)
                drawPart(meshes.box, 0xFFD977, 0f, 5.2f, 1.18f, 0.5f, 0.6f, 0.1f, emissive = 0.55f)
                pushMatrix()
                Matrix.translateM(modelMatrix, 0, 0f, 6.3f, 1.35f)
                Matrix.rotateM(modelMatrix, 0, t * 40f, 0f, 0f, 1f)
                for (bi in 0 until 4) {
                    pushMatrix()
                    Matrix.rotateM(modelMatrix, 0, bi * 90f, 0f, 0f, 1f)
                    drawPart(meshes.box, timber, 0f, 1.7f, 0f, 0.14f, 3.4f, 0.08f)
                    drawPart(meshes.box, 0xFFFFFF, 0.48f, 2.15f, -0.02f, 0.85f, 2.3f, 0.04f)
                    popMatrix()
                }
                popMatrix()
                drawPart(meshes.sphere, timber, 0f, 6.3f, 1.45f, 0.3f, 0.3f, 0.3f)
            }
            BuildingType.PARK -> {
                drawPart(meshes.disc, 0x6FB455, 0f, 0.04f, 0f, 3.7f, 3.7f, 1f, rxDeg = -90f)
                drawPart(meshes.cyl, stone, 0f, 0.45f, 0f, 1.7f, 0.9f, 1.7f)
                drawPart(meshes.cyl, 0x3D8FC4, 0f, 0.92f, 0f, 1.45f, 0.12f, 1.45f)
                drawPart(meshes.cyl, stone, 0f, 1.4f, 0f, 0.28f, 1.1f, 0.28f)
                drawPart(meshes.cyl, stone, 0f, 1.95f, 0f, 0.75f, 0.22f, 0.75f)
                val jetSy = 1f + sin(t * 6f) * 0.18f
                drawPart(meshes.cone, 0xBFE6FF, 0f, 2.6f, 0f, 0.3f, 1.1f * jetSy, 0.3f, alpha = 0.75f)
                val benches = arrayOf(
                    floatArrayOf(-2.6f, 1.4f, 34f),
                    floatArrayOf(2.6f, 1.4f, -34f),
                    floatArrayOf(-2.6f, -1.6f, -34f),
                    floatArrayOf(2.6f, -1.6f, 34f)
                )
                for (bp in benches) {
                    pushMatrix()
                    Matrix.translateM(modelMatrix, 0, bp[0], 0f, bp[1])
                    Matrix.rotateM(modelMatrix, 0, bp[2], 0f, 1f, 0f)
                    drawPart(meshes.box, timber, 0f, 0.45f, 0f, 1.5f, 0.1f, 0.45f)
                    drawPart(meshes.box, timber, 0f, 0.85f, -0.22f, 1.5f, 0.45f, 0.08f)
                    drawPart(meshes.box, timber, -0.6f, 0.22f, 0f, 0.1f, 0.45f, 0.4f)
                    drawPart(meshes.box, timber, 0.6f, 0.22f, 0f, 0.1f, 0.45f, 0.4f)
                    popMatrix()
                }
                val flwCols = intArrayOf(0xFF8FB0, 0xFFD94D, 0xC39BFF, 0xFFFFFF)
                for (fi2 in 0 until 16) {
                    val fa = fi2 * 0.3927f
                    val fd = 2.4f + (fi2 % 3) * 0.38f
                    drawPart(meshes.sphere, flwCols[fi2 % 4], cos(fa) * fd, 0.25f, sin(fa) * fd, 0.15f, 0.15f, 0.15f)
                }
                drawPart(meshes.cyl, 0x7A5230, -3f, 1f, -2.6f, 0.2f, 2f, 0.2f)
                drawPart(meshes.sphere, 0x4F9A44, -3f, 3f, -2.6f, 1.35f, 1.2f, 1.35f)
            }
            BuildingType.VILLAGER -> Unit
        }
    }

    private fun drawVillager(v: VillagerEntity, isSelected: Boolean, t: Float, started: Boolean) {
        val shirtColors = intArrayOf(0xB5563C, 0x4A7FB5, 0x5D9455, 0xC2A13C, 0x8A5A8E, 0x3F8A8A, 0xD97B3F, 0x6B7F3C)
        val skinColors = intArrayOf(0xF2C894, 0xE8B07E, 0xC98A5A, 0x9A6A42)
        val shirt = shirtColors[v.shirtColorIdx % shirtColors.size]
        val skin = skinColors[v.skinColorIdx % skinColors.size]

        val moving = started && (v.state == VillagerState.TO_NODE || v.state == VillagerState.MOVE ||
            v.state == VillagerState.TO_DROP || v.state == VillagerState.WANDER)
        val bob = if (moving) abs(sin(t * 9f + v.phase)) * 0.09f else sin(t * 2f + v.phase) * 0.02f
        val swingDeg = if (moving) sin(t * 9f + v.phase) * 37f else 0f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, v.x, bob, v.z)
        Matrix.rotateM(modelMatrix, 0, v.facing * 57.2958f, 0f, 1f, 0f)
        if (started && v.state == VillagerState.GATHER) {
            val chop = sin(t * 11f + v.phase)
            Matrix.rotateM(modelMatrix, 0, (0.12f + chop * 0.05f) * 57.2958f, 1f, 0f, 0f)
        }

        // Legs
        val pantCol = 0x5D4A33
        pushMatrix()
        Matrix.translateM(modelMatrix, 0, -0.16f, 0.62f, 0f)
        Matrix.rotateM(modelMatrix, 0, swingDeg, 1f, 0f, 0f)
        drawPart(meshes.box, pantCol, 0f, -0.3f, 0f, 0.24f, 0.62f, 0.26f)
        popMatrix()

        pushMatrix()
        Matrix.translateM(modelMatrix, 0, 0.16f, 0.62f, 0f)
        Matrix.rotateM(modelMatrix, 0, -swingDeg, 1f, 0f, 0f)
        drawPart(meshes.box, pantCol, 0f, -0.3f, 0f, 0.24f, 0.62f, 0.26f)
        popMatrix()

        // Torso & belt
        drawPart(meshes.villagerBody, shirt, 0f, 1.0f, 0f)
        drawPart(meshes.box, 0x6E4A26, 0f, 0.68f, 0f, 0.62f, 0.14f, 0.5f)

        // Arms
        val armLDeg: Float
        val armRDeg: Float
        if (started && v.state == VillagerState.GATHER) {
            val chop = sin(t * 11f + v.phase)
            armRDeg = (-1.9f + chop * 0.85f) * 57.2958f
            armLDeg = (-0.4f + chop * 0.3f) * 57.2958f
        } else if (v.carry > 0) {
            armLDeg = -28f
            armRDeg = -28f
        } else {
            armLDeg = -swingDeg * 0.8f
            armRDeg = swingDeg * 0.8f
        }
        pushMatrix()
        Matrix.translateM(modelMatrix, 0, -0.42f, 1.3f, 0f)
        Matrix.rotateM(modelMatrix, 0, armLDeg, 1f, 0f, 0f)
        drawPart(meshes.box, shirt, 0f, -0.3f, 0f, 0.2f, 0.62f, 0.22f)
        drawPart(meshes.sphere, skin, 0f, -0.66f, 0f, 0.13f, 0.13f, 0.13f)
        popMatrix()

        pushMatrix()
        Matrix.translateM(modelMatrix, 0, 0.42f, 1.3f, 0f)
        Matrix.rotateM(modelMatrix, 0, armRDeg, 1f, 0f, 0f)
        drawPart(meshes.box, shirt, 0f, -0.3f, 0f, 0.2f, 0.62f, 0.22f)
        drawPart(meshes.sphere, skin, 0f, -0.66f, 0f, 0.13f, 0.13f, 0.13f)
        popMatrix()

        // Head & eyes
        drawPart(meshes.sphere, skin, 0f, 1.68f, 0f, 0.34f, 0.36f, 0.34f)
        drawPart(meshes.sphere, 0x2A2118, -0.12f, 1.72f, 0.3f, 0.045f, 0.045f, 0.045f)
        drawPart(meshes.sphere, 0x2A2118, 0.12f, 1.72f, 0.3f, 0.045f, 0.045f, 0.045f)

        // Hat
        when (v.hatStyle) {
            0 -> {
                drawPart(meshes.cyl, 0xE6BC4E, 0f, 1.95f, 0f, 0.52f, 0.07f, 0.52f)
                drawPart(meshes.cyl, 0xE6BC4E, 0f, 2.08f, 0f, 0.3f, 0.24f, 0.3f)
            }
            1 -> drawPart(meshes.cone, shirt, 0f, 2.12f, 0f, 0.4f, 0.55f, 0.4f)
            else -> drawPart(meshes.sphere, 0x4A3520, 0f, 1.86f, -0.03f, 0.36f, 0.26f, 0.36f)
        }

        // Carry bundle
        if (v.carry > 0) {
            val bCol = when (v.carryKind) {
                ResourceKind.WOOD -> 0x7A5230
                ResourceKind.STONE -> 0x8D959D
                else -> 0xE6BC4E
            }
            drawPart(meshes.box, bCol, 0f, 1.15f, -0.48f, 0.55f, 0.55f, 0.4f)
        }

        // Selection ring
        if (isSelected) {
            val s = 1f + sin(t * 5f) * 0.08f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, v.x, 0.07f, v.z)
            Matrix.rotateM(modelMatrix, 0, -90f, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, s, s, 1f)
            drawMesh(meshes.ring, 0x7FE07A, alpha = 0.95f, unlit = true)
        }
    }

    private fun drawCloud(c: CloudData) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, c.x, c.y, c.z)
        for (p in c.puffs) {
            drawPart(meshes.sphere, 0xFFFFFF, p[0], p[1], p[2], p[3], p[4], p[5], alpha = 0.92f)
        }
    }

    private fun drawBird(b: BirdData, t: Float) {
        val a = t * b.speed + b.phase
        val bx = cos(a) * b.r
        val by = b.h + sin(t * 0.8f + b.phase) * 1.2f
        val bz = sin(a) * b.r - 8f
        val flapDeg = sin(t * 9f + b.phase) * 31.5f

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, bx, by, bz)
        Matrix.rotateM(modelMatrix, 0, -a * 57.2958f, 0f, 1f, 0f)
        drawPart(meshes.box, 0x33404D, -0.4f, 0f, 0f, 0.8f, 0.04f, 0.26f, rzDeg = flapDeg)
        drawPart(meshes.box, 0x33404D, 0.4f, 0f, 0f, 0.8f, 0.04f, 0.26f, rzDeg = -flapDeg)
    }

    private fun drawGhost(type: BuildingType, x: Float, z: Float, valid: Boolean) {
        val def = GameCatalog.bdef(type) ?: return
        val gCol = if (valid) 0x7FE07A else 0xE04A3A
        val roofMats = intArrayOf(gCol, gCol, gCol, gCol, gCol)

        GLES20.glDepthMask(false)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, 0f, z)
        // Simple ghost silhouette
        val hw = def.hw ?: (def.radius * 0.85f)
        val hd = def.hd ?: (def.radius * 0.85f)
        drawPart(meshes.box, gCol, 0f, 1.3f, 0f, hw * 1.9f, 2.4f, hd * 1.7f, alpha = 0.45f, unlit = true)
        drawPart(meshes.roofPrism, gCol, 0f, 2.5f, 0f, hw * 2.1f, 1.4f, hd * 1.9f, alpha = 0.45f, unlit = true)

        if (def.hw != null && def.hd != null) {
            val ow = def.hw + 0.3f
            val od = def.hd + 0.3f
            drawPart(meshes.box, 0xFFFFFF, 0f, 0.09f, -od, ow * 2f, 0.06f, 0.18f, alpha = 0.9f, unlit = true)
            drawPart(meshes.box, 0xFFFFFF, 0f, 0.09f, od, ow * 2f, 0.06f, 0.18f, alpha = 0.9f, unlit = true)
            drawPart(meshes.box, 0xFFFFFF, -ow, 0.09f, 0f, 0.18f, 0.06f, od * 2f, alpha = 0.9f, unlit = true)
            drawPart(meshes.box, 0xFFFFFF, ow, 0.09f, 0f, 0.18f, 0.06f, od * 2f, alpha = 0.9f, unlit = true)
        } else {
            drawPart(meshes.ringThin, 0xFFFFFF, 0f, 0.08f, 0f, def.radius, def.radius, 1f, rxDeg = -90f, alpha = 0.85f, unlit = true)
        }
        GLES20.glDepthMask(true)
        // Silence unused variable warning
        roofMats.size
    }

    private fun compileProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        return s
    }

    companion object {
        private const val VERT_LIT = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vWorldNorm = normalize((uModel * vec4(aNorm, 0.0)).xyz);
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAG_LIT = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uEmissive;
            uniform float uUnlit;
            uniform vec3 uCamPos;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            void main() {
                vec3 col;
                if (uUnlit > 0.5) {
                    col = uColor.rgb;
                } else {
                    vec3 n = normalize(vWorldNorm);
                    vec3 sunDir = normalize(vec3(45.0, 65.0, 25.0));
                    vec3 fillDir = normalize(vec3(-40.0, 30.0, -35.0));
                    float ndl = max(dot(n, sunDir), 0.0);
                    float fill = max(dot(n, fillDir), 0.0) * 0.25;
                    float hemi = n.y * 0.5 + 0.5;
                    vec3 amb = mix(vec3(0.36, 0.54, 0.28), vec3(0.75, 0.89, 1.0), hemi) * 0.55;
                    vec3 sunCol = vec3(1.0, 0.95, 0.85) * ndl * 0.95;
                    vec3 fillCol = vec3(0.85, 0.92, 1.0) * fill;
                    col = uColor.rgb * (amb + sunCol + fillCol) + uColor.rgb * uEmissive;
                }
                float dist = length(vWorldPos - uCamPos);
                float fog = clamp((dist - 150.0) / 210.0, 0.0, 1.0);
                vec3 fogColor = vec3(0.66, 0.83, 0.94);
                col = mix(col, fogColor, fog);
                gl_FragColor = vec4(col, uColor.a);
            }
        """

        private const val VERT_VCOL = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            attribute vec3 aPos;
            attribute vec3 aNorm;
            attribute vec3 aColor;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            varying vec3 vColor;
            void main() {
                vec4 wp = uModel * vec4(aPos, 1.0);
                vWorldPos = wp.xyz;
                vWorldNorm = normalize((uModel * vec4(aNorm, 0.0)).xyz);
                vColor = aColor;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val FRAG_VCOL = """
            precision mediump float;
            uniform vec3 uCamPos;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            varying vec3 vColor;
            void main() {
                vec3 n = normalize(vWorldNorm);
                vec3 sunDir = normalize(vec3(45.0, 65.0, 25.0));
                float ndl = max(dot(n, sunDir), 0.0);
                float hemi = n.y * 0.5 + 0.5;
                vec3 amb = mix(vec3(0.36, 0.54, 0.28), vec3(0.75, 0.89, 1.0), hemi) * 0.55;
                vec3 sunCol = vec3(1.0, 0.95, 0.85) * ndl * 0.85;
                vec3 col = vColor * (amb + sunCol);
                float dist = length(vWorldPos - uCamPos);
                float fog = clamp((dist - 150.0) / 210.0, 0.0, 1.0);
                vec3 fogColor = vec3(0.66, 0.83, 0.94);
                col = mix(col, fogColor, fog);
                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}
