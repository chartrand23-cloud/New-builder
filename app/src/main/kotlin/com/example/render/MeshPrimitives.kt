package com.example.render

import android.opengl.GLES20
import com.example.game.GameCatalog
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class GlMesh(
    val vboId: Int,
    val vertexCount: Int,
    val hasVertexColor: Boolean
)

class MeshLibrary {
    val box: GlMesh
    val cone: GlMesh
    val cone6: GlMesh
    val cyl: GlMesh
    val windmillTower: GlMesh
    val villagerBody: GlMesh
    val sphere: GlMesh
    val rock: GlMesh
    val disc: GlMesh
    val ring: GlMesh
    val ringThin: GlMesh
    val torus: GlMesh
    val roofPrism: GlMesh
    val terrain: GlMesh
    val grassTufts: GlMesh
    val flowers: GlMesh

    init {
        box = uploadPosNorm(buildBox())
        cone = uploadPosNorm(buildCone(1f, 1f, 8))
        cone6 = uploadPosNorm(buildCone(1f, 1f, 6))
        cyl = uploadPosNorm(buildCylinder(1f, 1f, 1f, 10))
        windmillTower = uploadPosNorm(buildCylinder(1.15f, 1.7f, 6.4f, 10))
        villagerBody = uploadPosNorm(buildCylinder(0.3f, 0.42f, 0.78f, 10))
        sphere = uploadPosNorm(buildSphere(12, 10))
        rock = uploadPosNorm(buildFacetedRock())
        disc = uploadPosNorm(buildDisc(1f, 28))
        ring = uploadPosNorm(buildRing(0.62f, 0.80f, 28))
        ringThin = uploadPosNorm(buildRing(0.92f, 1.0f, 36))
        torus = uploadPosNorm(buildTorus(0.62f, 0.20f, 8, 14))
        roofPrism = uploadPosNorm(buildRoofPrism())
        terrain = uploadPosNormCol(buildTerrain())
        val (tufts, flws) = buildGrassAndFlowers()
        grassTufts = uploadPosNormCol(tufts)
        flowers = uploadPosNormCol(flws)
    }

    private fun uploadPosNorm(data: FloatArray): GlMesh {
        val vbo = IntArray(1)
        GLES20.glGenBuffers(1, vbo, 0)
        val buf = toFloatBuffer(data)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, buf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return GlMesh(vbo[0], data.size / 6, false)
    }

    private fun uploadPosNormCol(data: FloatArray): GlMesh {
        val vbo = IntArray(1)
        GLES20.glGenBuffers(1, vbo, 0)
        val buf = toFloatBuffer(data)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo[0])
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size * 4, buf, GLES20.GL_STATIC_DRAW)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        return GlMesh(vbo[0], data.size / 9, true)
    }

    private fun toFloatBuffer(arr: FloatArray): FloatBuffer {
        val bb = ByteBuffer.allocateDirect(arr.size * 4)
        bb.order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(arr)
        fb.position(0)
        return fb
    }

    private fun MutableList<Float>.pushV(
        px: Float, py: Float, pz: Float,
        nx: Float, ny: Float, nz: Float
    ) {
        add(px); add(py); add(pz); add(nx); add(ny); add(nz)
    }

    private fun MutableList<Float>.pushTri(
        ax: Float, ay: Float, az: Float,
        bx: Float, by: Float, bz: Float,
        cx: Float, cy: Float, cz: Float
    ) {
        val ux = bx - ax; val uy = by - ay; val uz = bz - az
        val vx = cx - ax; val vy = cy - ay; val vz = cz - az
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-6f)
        nx /= len; ny /= len; nz /= len
        pushV(ax, ay, az, nx, ny, nz)
        pushV(bx, by, bz, nx, ny, nz)
        pushV(cx, cy, cz, nx, ny, nz)
    }

    private fun buildBox(): FloatArray {
        val out = ArrayList<Float>(36 * 6)
        val h = 0.5f
        // +Z front
        out.pushTri(-h, -h, h, h, -h, h, h, h, h)
        out.pushTri(-h, -h, h, h, h, h, -h, h, h)
        // -Z back
        out.pushTri(h, -h, -h, -h, -h, -h, -h, h, -h)
        out.pushTri(h, -h, -h, -h, h, -h, h, h, -h)
        // +X right
        out.pushTri(h, -h, h, h, -h, -h, h, h, -h)
        out.pushTri(h, -h, h, h, h, -h, h, h, h)
        // -X left
        out.pushTri(-h, -h, -h, -h, -h, h, -h, h, h)
        out.pushTri(-h, -h, -h, -h, h, h, -h, h, -h)
        // +Y top
        out.pushTri(-h, h, h, h, h, h, h, h, -h)
        out.pushTri(-h, h, h, h, h, -h, -h, h, -h)
        // -Y bottom
        out.pushTri(-h, -h, -h, h, -h, -h, h, -h, h)
        out.pushTri(-h, -h, -h, h, -h, h, -h, -h, h)
        return out.toFloatArray()
    }

    private fun buildCone(radius: Float, height: Float, segs: Int): FloatArray {
        val out = ArrayList<Float>(segs * 2 * 3 * 6)
        val hy = height * 0.5f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / segs) * (PI.toFloat() * 2f)
            val x0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val x1 = cos(a1) * radius; val z1 = sin(a1) * radius
            // Side
            out.pushTri(x1, -hy, z1, x0, -hy, z0, 0f, hy, 0f)
            // Base
            out.pushTri(0f, -hy, 0f, x0, -hy, z0, x1, -hy, z1)
        }
        return out.toFloatArray()
    }

    private fun buildCylinder(topR: Float, botR: Float, height: Float, segs: Int): FloatArray {
        val out = ArrayList<Float>(segs * 4 * 3 * 6)
        val hy = height * 0.5f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / segs) * (PI.toFloat() * 2f)
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val bx0 = c0 * botR; val bz0 = s0 * botR
            val bx1 = c1 * botR; val bz1 = s1 * botR
            val tx0 = c0 * topR; val tz0 = s0 * topR
            val tx1 = c1 * topR; val tz1 = s1 * topR
            // Side quad
            out.pushTri(bx1, -hy, bz1, bx0, -hy, bz0, tx0, hy, tz0)
            out.pushTri(bx1, -hy, bz1, tx0, hy, tz0, tx1, hy, tz1)
            // Top cap
            out.pushTri(0f, hy, 0f, tx1, hy, tz1, tx0, hy, tz0)
            // Bottom cap
            out.pushTri(0f, -hy, 0f, bx0, -hy, bz0, bx1, -hy, bz1)
        }
        return out.toFloatArray()
    }

    private fun buildSphere(lonSegs: Int, latSegs: Int): FloatArray {
        val out = ArrayList<Float>()
        for (lat in 0 until latSegs) {
            val t0 = (lat.toFloat() / latSegs) * PI.toFloat()
            val t1 = ((lat + 1).toFloat() / latSegs) * PI.toFloat()
            val y0 = cos(t0); val r0 = sin(t0)
            val y1 = cos(t1); val r1 = sin(t1)
            for (lon in 0 until lonSegs) {
                val p0 = (lon.toFloat() / lonSegs) * (PI.toFloat() * 2f)
                val p1 = ((lon + 1).toFloat() / lonSegs) * (PI.toFloat() * 2f)
                val ax = r0 * cos(p0); val az = r0 * sin(p0)
                val bx = r0 * cos(p1); val bz = r0 * sin(p1)
                val cx = r1 * cos(p1); val cz = r1 * sin(p1)
                val dx = r1 * cos(p0); val dz = r1 * sin(p0)

                if (lat > 0) {
                    out.pushV(ax, y0, az, ax, y0, az)
                    out.pushV(cx, y1, cz, cx, y1, cz)
                    out.pushV(bx, y0, bz, bx, y0, bz)
                }
                if (lat < latSegs - 1) {
                    out.pushV(ax, y0, az, ax, y0, az)
                    out.pushV(dx, y1, dz, dx, y1, dz)
                    out.pushV(cx, y1, cz, cx, y1, cz)
                }
            }
        }
        return out.toFloatArray()
    }

    private fun buildFacetedRock(): FloatArray {
        val out = ArrayList<Float>()
        val lonSegs = 6
        val latSegs = 4
        for (lat in 0 until latSegs) {
            val t0 = (lat.toFloat() / latSegs) * PI.toFloat()
            val t1 = ((lat + 1).toFloat() / latSegs) * PI.toFloat()
            val y0 = cos(t0); val r0 = sin(t0)
            val y1 = cos(t1); val r1 = sin(t1)
            for (lon in 0 until lonSegs) {
                val p0 = (lon.toFloat() / lonSegs) * (PI.toFloat() * 2f)
                val p1 = ((lon + 1).toFloat() / lonSegs) * (PI.toFloat() * 2f)
                val ax = r0 * cos(p0); val az = r0 * sin(p0)
                val bx = r0 * cos(p1); val bz = r0 * sin(p1)
                val cx = r1 * cos(p1); val cz = r1 * sin(p1)
                val dx = r1 * cos(p0); val dz = r1 * sin(p0)
                if (lat > 0) out.pushTri(ax, y0, az, cx, y1, cz, bx, y0, bz)
                if (lat < latSegs - 1) out.pushTri(ax, y0, az, dx, y1, dz, cx, y1, cz)
            }
        }
        return out.toFloatArray()
    }

    private fun buildDisc(radius: Float, segs: Int): FloatArray {
        val out = ArrayList<Float>(segs * 3 * 6)
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / segs) * (PI.toFloat() * 2f)
            out.pushV(0f, 0f, 0f, 0f, 0f, 1f)
            out.pushV(cos(a0) * radius, sin(a0) * radius, 0f, 0f, 0f, 1f)
            out.pushV(cos(a1) * radius, sin(a1) * radius, 0f, 0f, 0f, 1f)
        }
        return out.toFloatArray()
    }

    private fun buildRing(innerR: Float, outerR: Float, segs: Int): FloatArray {
        val out = ArrayList<Float>(segs * 6 * 6)
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / segs) * (PI.toFloat() * 2f)
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            out.pushV(c0 * innerR, s0 * innerR, 0f, 0f, 0f, 1f)
            out.pushV(c0 * outerR, s0 * outerR, 0f, 0f, 0f, 1f)
            out.pushV(c1 * outerR, s1 * outerR, 0f, 0f, 0f, 1f)

            out.pushV(c0 * innerR, s0 * innerR, 0f, 0f, 0f, 1f)
            out.pushV(c1 * outerR, s1 * outerR, 0f, 0f, 0f, 1f)
            out.pushV(c1 * innerR, s1 * innerR, 0f, 0f, 0f, 1f)
        }
        return out.toFloatArray()
    }

    private fun buildTorus(majorR: Float, minorR: Float, radialSegs: Int, tubSegs: Int): FloatArray {
        val out = ArrayList<Float>()
        for (i in 0 until tubSegs) {
            val u0 = (i.toFloat() / tubSegs) * (PI.toFloat() * 2f)
            val u1 = ((i + 1).toFloat() / tubSegs) * (PI.toFloat() * 2f)
            for (j in 0 until radialSegs) {
                val v0 = (j.toFloat() / radialSegs) * (PI.toFloat() * 2f)
                val v1 = ((j + 1).toFloat() / radialSegs) * (PI.toFloat() * 2f)

                fun pt(u: Float, v: Float): FloatArray {
                    val rr = majorR + minorR * cos(v)
                    return floatArrayOf(rr * cos(u), rr * sin(u), minorR * sin(v))
                }
                val a = pt(u0, v0)
                val b = pt(u1, v0)
                val c = pt(u1, v1)
                val d = pt(u0, v1)
                out.pushTri(a[0], a[1], a[2], b[0], b[1], b[2], c[0], c[1], c[2])
                out.pushTri(a[0], a[1], a[2], c[0], c[1], c[2], d[0], d[1], d[2])
            }
        }
        return out.toFloatArray()
    }

    private fun buildRoofPrism(): FloatArray {
        // Unit roof prism: width 1 (-0.5..0.5), height 1 (0..1), depth 1 (-0.5..0.5)
        val out = ArrayList<Float>(8 * 3 * 6)
        val hw = 0.5f
        val hd = 0.5f
        // Front gable (+Z)
        out.pushTri(-hw, 0f, hd, hw, 0f, hd, 0f, 1f, hd)
        // Back gable (-Z)
        out.pushTri(hw, 0f, -hd, -hw, 0f, -hd, 0f, 1f, -hd)
        // Left slope
        out.pushTri(-hw, 0f, -hd, -hw, 0f, hd, 0f, 1f, hd)
        out.pushTri(-hw, 0f, -hd, 0f, 1f, hd, 0f, 1f, -hd)
        // Right slope
        out.pushTri(hw, 0f, hd, hw, 0f, -hd, 0f, 1f, -hd)
        out.pushTri(hw, 0f, hd, 0f, 1f, -hd, 0f, 1f, hd)
        // Bottom
        out.pushTri(-hw, 0f, -hd, hw, 0f, -hd, hw, 0f, hd)
        out.pushTri(-hw, 0f, -hd, hw, 0f, hd, -hw, 0f, hd)
        return out.toFloatArray()
    }

    private fun buildTerrain(): FloatArray {
        val segs = 110
        val size = 580f
        val step = size / segs
        val half = size * 0.5f
        val out = ArrayList<Float>(segs * segs * 6 * 9)

        fun colorAt(wx: Float, wz: Float): FloatArray {
            // Note: PlaneGeometry rotated -PI/2 around X maps (x, y) -> (x, -y) in world (x, z)
            val py = -wz
            val n = sin(wx * 0.14f) * cos(py * 0.11f) +
                sin((wx + py) * 0.045f) * 0.7f +
                sin(wx * 0.03f - py * 0.05f) * 0.5f
            var r: Float
            var g: Float
            var b: Float
            when {
                n > 0.5f -> { // 0x6fb455
                    r = 0x6f / 255f; g = 0xb4 / 255f; b = 0x55 / 255f
                }
                n < -0.55f -> { // 0x4c8f3e
                    r = 0x4c / 255f; g = 0x8f / 255f; b = 0x3e / 255f
                }
                else -> { // 0x5da24a
                    r = 0x5d / 255f; g = 0xa2 / 255f; b = 0x4a / 255f
                }
            }
            val d = sqrt(wx * wx + wz * wz)
            if (d > 122f) {
                val t = min(1f, max(0f, (d - 122f) / 55f))
                val lr = 0x7f / 255f; val lg = 0xae / 255f; val lb = 0x62 / 255f
                r += (lr - r) * t
                g += (lg - g) * t
                b += (lb - b) * t
            }
            return floatArrayOf(r, g, b)
        }

        fun pushTerrainV(wx: Float, wz: Float) {
            val c = colorAt(wx, wz)
            out.add(wx); out.add(-0.02f); out.add(wz)
            out.add(0f); out.add(1f); out.add(0f)
            out.add(c[0]); out.add(c[1]); out.add(c[2])
        }

        for (iz in 0 until segs) {
            val z0 = -half + iz * step
            val z1 = z0 + step
            for (ix in 0 until segs) {
                val x0 = -half + ix * step
                val x1 = x0 + step
                pushTerrainV(x0, z0); pushTerrainV(x0, z1); pushTerrainV(x1, z1)
                pushTerrainV(x0, z0); pushTerrainV(x1, z1); pushTerrainV(x1, z0)
            }
        }
        return out.toFloatArray()
    }

    private fun buildGrassAndFlowers(): Pair<FloatArray, FloatArray> {
        val rng = Random(4242)
        fun r(a: Float, b: Float) = a + rng.nextFloat() * (b - a)
        fun inLake(x: Float, z: Float, pad: Float): Boolean {
            for (lk in GameCatalog.LAKES) {
                val dx = (x - lk.x) / (lk.rx + pad)
                val dz = (z - lk.z) / (lk.rz + pad)
                if (dx * dx + dz * dz < 1f) return true
            }
            return false
        }

        val tufts = ArrayList<Float>()
        val flowers = ArrayList<Float>()
        val flwCols = intArrayOf(0xFFD94D, 0xFF8FB0, 0xFFFFFF, 0xC39BFF)
        val tuftR = 0x4C / 255f; val tuftG = 0x94 / 255f; val tuftB = 0x40 / 255f
        var fi = 0

        for (i in 0 until 1100) {
            val a = r(0f, (PI * 2).toFloat())
            val d = 8f + rng.nextFloat().pow(0.75f) * 112f
            var x = cos(a) * d
            var z = sin(a) * d
            if (inLake(x, z, 1f)) {
                x += 18f; z -= 14f
            }
            val sx = r(0.22f, 0.4f)
            val sy = r(0.4f, 0.7f)
            val ry = r(0f, 3f)
            val c = cos(ry); val s = sin(ry)
            // 3-sided tiny cone tuft
            for (k in 0 until 3) {
                val k0 = (k / 3f) * (PI * 2).toFloat()
                val k1 = ((k + 1) / 3f) * (PI * 2).toFloat()
                val lx0 = cos(k0) * sx; val lz0 = sin(k0) * sx
                val lx1 = cos(k1) * sx; val lz1 = sin(k1) * sx
                val wx0 = x + lx0 * c - lz0 * s; val wz0 = z + lx0 * s + lz0 * c
                val wx1 = x + lx1 * c - lz1 * s; val wz1 = z + lx1 * s + lz1 * c
                val pts = arrayOf(
                    floatArrayOf(wx1, 0f, wz1),
                    floatArrayOf(wx0, 0f, wz0),
                    floatArrayOf(x, sy, z)
                )
                for (p in pts) {
                    tufts.add(p[0]); tufts.add(p[1]); tufts.add(p[2])
                    tufts.add(0f); tufts.add(1f); tufts.add(0f)
                    tufts.add(tuftR); tufts.add(tuftG); tufts.add(tuftB)
                }
            }
            if (fi < 280 && i % 4 == 0) {
                val fx = x + r(-1f, 1f)
                val fz = z + r(-1f, 1f)
                val fs = r(0.1f, 0.17f)
                val col = flwCols[fi % 4]
                val fr = ((col shr 16) and 0xFF) / 255f
                val fg = ((col shr 8) and 0xFF) / 255f
                val fb = (col and 0xFF) / 255f
                // tiny diamond flower head (2 crossed triangles / octahedron top)
                val fpts = arrayOf(
                    floatArrayOf(fx - fs, 0.25f, fz),
                    floatArrayOf(fx + fs, 0.25f, fz),
                    floatArrayOf(fx, 0.25f + fs, fz),
                    floatArrayOf(fx, 0.25f, fz - fs),
                    floatArrayOf(fx, 0.25f, fz + fs),
                    floatArrayOf(fx, 0.25f + fs, fz)
                )
                for (p in fpts) {
                    flowers.add(p[0]); flowers.add(p[1]); flowers.add(p[2])
                    flowers.add(0f); flowers.add(1f); flowers.add(0f)
                    flowers.add(fr); flowers.add(fg); flowers.add(fb)
                }
                fi++
            }
        }
        return tufts.toFloatArray() to flowers.toFloatArray()
    }
}
