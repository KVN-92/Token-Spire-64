package com.example.gl3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicInteger
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Compact RGBA color helper for OpenGL uniforms.
 * Includes warm Rareware Banjo-Kazooie / Banjo-Tooie / Conker storybook palette presets
 * while keeping legacy constants intact for full compatibility.
 */
data class GlColor(val r: Float, val g: Float, val b: Float, val a: Float = 1f) {
    companion object {
        // Rareware Storybook Focal Pops (Jiggy Gold, Kazooie Crimson, Banjo Cobalt, Spiral Emerald)
        val Gold = GlColor(1.0f, 0.79f, 0.10f)
        val JiggyGold = GlColor(1.0f, 0.80f, 0.12f)
        val WarmGold = GlColor(0.95f, 0.62f, 0.08f)
        val Brass = GlColor(0.86f, 0.66f, 0.26f)
        val KazooieRed = GlColor(0.92f, 0.24f, 0.18f)
        val BanjoCobalt = GlColor(0.18f, 0.56f, 0.96f)
        val SpiralEmerald = GlColor(0.24f, 0.62f, 0.28f)
        val HoneyLeaf = GlColor(0.28f, 0.78f, 0.34f)
        val MossyStone = GlColor(0.45f, 0.52f, 0.44f)
        val Terracotta = GlColor(0.75f, 0.36f, 0.23f)
        val TavernAmber = GlColor(0.92f, 0.62f, 0.24f)
        val SunnyAzure = GlColor(0.32f, 0.68f, 0.94f)
        val StorybookSky = GlColor(0.42f, 0.74f, 0.96f)
        val Mahogany = GlColor(0.22f, 0.13f, 0.08f)
        val HoneyOak = GlColor(0.56f, 0.35f, 0.18f)
        val WarmLantern = GlColor(1.0f, 0.78f, 0.32f)
        val PondTurquoise = GlColor(0.18f, 0.72f, 0.78f)
        val PlumBerry = GlColor(0.62f, 0.20f, 0.48f)

        // Warmed-up legacy aliases so every mini-game automatically benefits from storybook warmth
        val VelvetPurple = GlColor(0.52f, 0.20f, 0.64f)
        val DeepIndigo = GlColor(0.16f, 0.10f, 0.09f)
        val CabinetPlum = GlColor(0.30f, 0.18f, 0.14f)
        val Magenta = GlColor(0.92f, 0.26f, 0.48f)
        val Cyan = GlColor(0.20f, 0.74f, 0.92f)
        val Teal = GlColor(0.16f, 0.64f, 0.60f)
        val VictoryGreen = GlColor(0.24f, 0.80f, 0.38f)
        val GlitchLime = GlColor(0.68f, 0.92f, 0.20f)
        val BombRed = GlColor(0.94f, 0.24f, 0.18f)
        val Orange = GlColor(0.98f, 0.52f, 0.14f)
        val Cream = GlColor(0.99f, 0.95f, 0.85f)
        val White = GlColor(1.0f, 1.0f, 1.0f)
        val Charcoal = GlColor(0.18f, 0.14f, 0.13f)
        val DarkWood = GlColor(0.38f, 0.21f, 0.11f)
        val WarmWood = GlColor(0.74f, 0.47f, 0.24f)
        val SlothBrown = GlColor(0.58f, 0.40f, 0.26f)
        val Chrome = GlColor(0.86f, 0.88f, 0.92f)
        val GlassCyan = GlColor(0.52f, 0.90f, 0.98f, 0.72f)
        val WarmSunbeam = GlColor(1.0f, 0.88f, 0.56f, 0.20f)
    }
}

/**
 * Interleaved 12-float Rareware N64 triangle mesh with baked per-vertex RGBA ambient occlusion
 * & dual-texture blend weights, backed by lazy GPU-resident VBOs!
 * Layout: pos.xyz (3) + normal.xyz (3) + uv.st (2) + color.rgba (4) = 12 floats (48 bytes).
 */
class N64Mesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / 12
    val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    private var vboId: Int = 0
    private var uploadedContextId: Int = -1

    fun bindVbo(contextId: Int): Boolean {
        if (uploadedContextId != contextId || vboId == 0) {
            val ids = IntArray(1)
            GLES20.glGenBuffers(1, ids, 0)
            vboId = ids[0]
            if (vboId != 0) {
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
                buffer.position(0)
                GLES20.glBufferData(
                    GLES20.GL_ARRAY_BUFFER,
                    vertexCount * 12 * 4,
                    buffer,
                    GLES20.GL_STATIC_DRAW
                )
                uploadedContextId = contextId
                return true
            }
            return false
        }
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        return true
    }
}

/**
 * Reusable high-craft UV + Vertex-AO-baked Rareware N64 parametric 3D mesh library:
 * spheres, domes, capsules, cylinders, cones, toruses, octahedral gems, arch ribs,
 * extruded stars, swept wings, boxes, wedges, quads, 3D sky dome, curved Skee-Ball ramp,
 * Banjo Jiggy puzzle emblem, and fluffy cloud puffs!
 */
class N64MeshLibrary {
    val sphere: N64Mesh = buildSphere(18, 12, 0f, PI.toFloat())
    val hemisphere: N64Mesh = buildSphere(16, 8, 0f, (PI * 0.52).toFloat())
    val skyDome: N64Mesh = buildSkyDome(20, 10)
    val capsule: N64Mesh = buildCapsule(14, 0.45f, 0.45f)
    val cylinder: N64Mesh = buildCylinder(16, 1f, 1f)
    val taperedCyl: N64Mesh = buildCylinder(14, 0.62f, 1f)
    val cone: N64Mesh = buildCone(14)
    val torus: N64Mesh = buildTorus(22, 10, 1f, 0.24f)
    val thickTorus: N64Mesh = buildTorus(20, 10, 1f, 0.36f)
    val star: N64Mesh = buildExtrudedStar(5, 1.0f, 0.44f, 0.26f)
    val octaGem: N64Mesh = buildOctaGem()
    val wing: N64Mesh = buildSweptWing()
    val box: N64Mesh = buildUnitBox()
    val wedge: N64Mesh = buildWedge()
    val curvedRamp: N64Mesh = buildCurvedRamp(10)
    val quad: N64Mesh = buildHorizontalQuad()
    val archRib: N64Mesh = buildVaultedArchRib(12, 1.0f, 0.14f)

    companion object {
        /**
         * Computes Banjo-Kazooie / Conker baked per-vertex warm ambient occlusion (r,g,b)
         * plus vertical dual-texture blend alpha (a).
         */
        private fun bakeVertexColor(y: Float, ny: Float): FloatArray {
            val h = ((y + 0.65f) / 1.3f).coerceIn(0f, 1f)
            val up = (ny * 0.5f + 0.5f).coerceIn(0f, 1f)
            val ao = (0.70f + 0.20f * h + 0.16f * up).coerceIn(0.62f, 1.06f)
            // Warm sunlight boost on top crests, cozy rich mahogany tint in lower crevices
            val r = (ao * (0.98f + 0.04f * up)).coerceIn(0.58f, 1.08f)
            val g = (ao * (0.95f + 0.04f * up)).coerceIn(0.55f, 1.06f)
            val b = (ao * (0.90f + 0.02f * up)).coerceIn(0.50f, 1.02f)
            return floatArrayOf(r, g, b, h)
        }

        private fun emitVert(
            out: MutableList<Float>,
            x: Float, y: Float, z: Float,
            nx: Float, ny: Float, nz: Float,
            u: Float, v: Float,
            cr: Float? = null, cg: Float? = null, cb: Float? = null, ca: Float? = null
        ) {
            out.add(x); out.add(y); out.add(z)
            out.add(nx); out.add(ny); out.add(nz)
            out.add(u); out.add(v)
            if (cr != null && cg != null && cb != null && ca != null) {
                out.add(cr); out.add(cg); out.add(cb); out.add(ca)
            } else {
                val c = bakeVertexColor(y, ny)
                out.add(c[0]); out.add(c[1]); out.add(c[2]); out.add(c[3])
            }
        }

        private fun emitTri(
            out: MutableList<Float>,
            x0: Float, y0: Float, z0: Float, nx0: Float, ny0: Float, nz0: Float, u0: Float, v0: Float,
            x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float, u1: Float, v1: Float,
            x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float, u2: Float, v2: Float
        ) {
            emitVert(out, x0, y0, z0, nx0, ny0, nz0, u0, v0)
            emitVert(out, x1, y1, z1, nx1, ny1, nz1, u1, v1)
            emitVert(out, x2, y2, z2, nx2, ny2, nz2, u2, v2)
        }

        private fun emitFlatTri(
            out: MutableList<Float>,
            x0: Float, y0: Float, z0: Float,
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            u0: Float = x0 + 0.5f, v0: Float = y0 + 0.5f,
            u1: Float = x1 + 0.5f, v1: Float = y1 + 0.5f,
            u2: Float = x2 + 0.5f, v2: Float = y2 + 0.5f
        ) {
            val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
            val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= len; ny /= len; nz /= len
            emitTri(out, x0, y0, z0, nx, ny, nz, u0, v0, x1, y1, z1, nx, ny, nz, u1, v1, x2, y2, z2, nx, ny, nz, u2, v2)
        }

        /**
         * Inward-facing 3D Rareware Sky Dome with zenith-to-horizon vertex color gradient!
         */
        private fun buildSkyDome(slices: Int, stacks: Int): N64Mesh {
            val v = ArrayList<Float>(slices * stacks * 72)
            for (st in 0 until stacks) {
                val f0 = st.toFloat() / stacks
                val f1 = (st + 1).toFloat() / stacks
                val p0 = (PI * 0.58 * f0).toFloat()
                val p1 = (PI * 0.58 * f1).toFloat()
                val y0 = cos(p0); val r0 = sin(p0)
                val y1 = cos(p1); val r1 = sin(p1)
                // Vertex color encodes zenith (f=0) -> warm golden horizon (f=1)
                val z0 = (1f - f0).coerceIn(0f, 1f)
                val z1 = (1f - f1).coerceIn(0f, 1f)
                for (sl in 0 until slices) {
                    val u0 = sl.toFloat() / slices
                    val u1 = (sl + 1).toFloat() / slices
                    val t0 = (2.0 * PI * u0).toFloat()
                    val t1 = (2.0 * PI * u1).toFloat()
                    val x00 = r0 * cos(t0); val zz00 = r0 * sin(t0)
                    val x10 = r0 * cos(t1); val zz10 = r0 * sin(t1)
                    val x01 = r1 * cos(t0); val zz01 = r1 * sin(t0)
                    val x11 = r1 * cos(t1); val zz11 = r1 * sin(t1)

                    // Wind inward so sky renders from inside
                    emitVert(v, x00, y0, zz00, 0f, 1f, 0f, u0 * 2f, f0, 1f, 1f, 1f, z0)
                    emitVert(v, x11, y1, zz11, 0f, 1f, 0f, u1 * 2f, f1, 1f, 1f, 1f, z1)
                    emitVert(v, x01, y1, zz01, 0f, 1f, 0f, u0 * 2f, f1, 1f, 1f, 1f, z1)

                    emitVert(v, x00, y0, zz00, 0f, 1f, 0f, u0 * 2f, f0, 1f, 1f, 1f, z0)
                    emitVert(v, x10, y0, zz10, 0f, 1f, 0f, u1 * 2f, f0, 1f, 1f, 1f, z0)
                    emitVert(v, x11, y1, zz11, 0f, 1f, 0f, u1 * 2f, f1, 1f, 1f, 1f, z1)
                }
            }
            return N64Mesh(v.toFloatArray())
        }

        /**
         * Smooth curved 3D wooden launch ramp (X in [-0.5..0.5], Z from +0.5 bottom to -0.5 lip, Y from 0 to +1).
         */
        private fun buildCurvedRamp(segs: Int): N64Mesh {
            val v = ArrayList<Float>(segs * 216)
            val h = 0.5f
            for (i in 0 until segs) {
                val t0 = i.toFloat() / segs
                val t1 = (i + 1).toFloat() / segs
                val z0 = h - t0
                val z1 = h - t1
                val y0 = t0 * t0 - 0.5f
                val y1 = t1 * t1 - 0.5f
                // Top curved deck
                emitFlatTri(v, -h, y0, z0, h, y0, z0, h, y1, z1, 0f, t0, 1f, t0, 1f, t1)
                emitFlatTri(v, -h, y0, z0, h, y1, z1, -h, y1, z1, 0f, t0, 1f, t1, 0f, t1)
                // Left side wall
                emitFlatTri(v, -h, -h, z0, -h, y0, z0, -h, y1, z1)
                emitFlatTri(v, -h, -h, z0, -h, y1, z1, -h, -h, z1)
                // Right side wall
                emitFlatTri(v, h, -h, z0, h, y1, z1, h, y0, z0)
                emitFlatTri(v, h, -h, z0, h, -h, z1, h, y1, z1)
            }
            // Back cap
            emitFlatTri(v, -h, -h, -h, -h, h, -h, h, h, -h)
            emitFlatTri(v, -h, -h, -h, h, h, -h, h, -h, -h)
            return N64Mesh(v.toFloatArray())
        }

        private fun buildSphere(slices: Int, stacks: Int, phiStart: Float, phiEnd: Float): N64Mesh {
            val v = ArrayList<Float>(slices * stacks * 72)
            for (st in 0 until stacks) {
                val v0 = st.toFloat() / stacks
                val v1 = (st + 1).toFloat() / stacks
                val p0 = phiStart + (phiEnd - phiStart) * v0
                val p1 = phiStart + (phiEnd - phiStart) * v1
                val y0 = cos(p0); val r0 = sin(p0)
                val y1 = cos(p1); val r1 = sin(p1)
                for (sl in 0 until slices) {
                    val u0 = sl.toFloat() / slices
                    val u1 = (sl + 1).toFloat() / slices
                    val t0 = (2.0 * PI * u0).toFloat()
                    val t1 = (2.0 * PI * u1).toFloat()
                    val x00 = r0 * cos(t0); val z00 = r0 * sin(t0)
                    val x10 = r0 * cos(t1); val z10 = r0 * sin(t1)
                    val x01 = r1 * cos(t0); val z01 = r1 * sin(t0)
                    val x11 = r1 * cos(t1); val z11 = r1 * sin(t1)
                    emitTri(v, x00, y0, z00, x00, y0, z00, u0, v0, x01, y1, z01, x01, y1, z01, u0, v1, x11, y1, z11, x11, y1, z11, u1, v1)
                    emitTri(v, x00, y0, z00, x00, y0, z00, u0, v0, x11, y1, z11, x11, y1, z11, u1, v1, x10, y0, z10, x10, y0, z10, u1, v0)
                }
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildCapsule(slices: Int, radius: Float, halfCyl: Float): N64Mesh {
            val v = ArrayList<Float>(slices * 240)
            for (i in 0 until slices) {
                val u0 = i.toFloat() / slices
                val u1 = (i + 1).toFloat() / slices
                val a0 = (2.0 * PI * u0).toFloat()
                val a1 = (2.0 * PI * u1).toFloat()
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                emitTri(v, c0 * radius, halfCyl, s0 * radius, c0, 0f, s0, u0, 0.25f, c0 * radius, -halfCyl, s0 * radius, c0, 0f, s0, u0, 0.75f, c1 * radius, -halfCyl, s1 * radius, c1, 0f, s1, u1, 0.75f)
                emitTri(v, c0 * radius, halfCyl, s0 * radius, c0, 0f, s0, u0, 0.25f, c1 * radius, -halfCyl, s1 * radius, c1, 0f, s1, u1, 0.75f, c1 * radius, halfCyl, s1 * radius, c1, 0f, s1, u1, 0.25f)
            }
            val hemiStacks = 4
            for (cap in listOf(1f, -1f)) {
                for (st in 0 until hemiStacks) {
                    val f0 = st.toFloat() / hemiStacks
                    val f1 = (st + 1).toFloat() / hemiStacks
                    val p0 = (PI * 0.5 * f0).toFloat()
                    val p1 = (PI * 0.5 * f1).toFloat()
                    val y0 = cap * (halfCyl + cos(p0) * radius)
                    val y1 = cap * (halfCyl + cos(p1) * radius)
                    val r0 = sin(p0) * radius
                    val r1 = sin(p1) * radius
                    val ny0 = cap * cos(p0)
                    val ny1 = cap * cos(p1)
                    val nr0 = sin(p0)
                    val nr1 = sin(p1)
                    for (sl in 0 until slices) {
                        val u0 = sl.toFloat() / slices
                        val u1 = (sl + 1).toFloat() / slices
                        val t0 = (2.0 * PI * u0).toFloat()
                        val t1 = (2.0 * PI * u1).toFloat()
                        val c0 = cos(t0); val s0 = sin(t0)
                        val c1 = cos(t1); val s1 = sin(t1)
                        if (cap > 0f) {
                            emitTri(v, r0 * c0, y0, r0 * s0, nr0 * c0, ny0, nr0 * s0, u0, f0 * 0.25f, r1 * c0, y1, r1 * s0, nr1 * c0, ny1, nr1 * s0, u0, f1 * 0.25f, r1 * c1, y1, r1 * s1, nr1 * c1, ny1, nr1 * s1, u1, f1 * 0.25f)
                            emitTri(v, r0 * c0, y0, r0 * s0, nr0 * c0, ny0, nr0 * s0, u0, f0 * 0.25f, r1 * c1, y1, r1 * s1, nr1 * c1, ny1, nr1 * s1, u1, f1 * 0.25f, r0 * c1, y0, r0 * s1, nr0 * c1, ny0, nr0 * s1, u1, f0 * 0.25f)
                        } else {
                            emitTri(v, r0 * c0, y0, r0 * s0, nr0 * c0, ny0, nr0 * s0, u0, 1f - f0 * 0.25f, r1 * c1, y1, r1 * s1, nr1 * c1, ny1, nr1 * s1, u1, 1f - f1 * 0.25f, r1 * c0, y1, r1 * s0, nr1 * c0, ny1, nr1 * s0, u0, 1f - f1 * 0.25f)
                            emitTri(v, r0 * c0, y0, r0 * s0, nr0 * c0, ny0, nr0 * s0, u0, 1f - f0 * 0.25f, r0 * c1, y0, r0 * s1, nr0 * c1, ny0, nr0 * s1, u1, 1f - f0 * 0.25f, r1 * c1, y1, r1 * s1, nr1 * c1, ny1, nr1 * s1, u1, 1f - f1 * 0.25f)
                        }
                    }
                }
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildCylinder(slices: Int, topR: Float, botR: Float): N64Mesh {
            val v = ArrayList<Float>(slices * 144)
            val halfH = 0.5f
            for (i in 0 until slices) {
                val u0 = i.toFloat() / slices
                val u1 = (i + 1).toFloat() / slices
                val a0 = (2.0 * PI * u0).toFloat()
                val a1 = (2.0 * PI * u1).toFloat()
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                emitTri(v, c0 * topR, halfH, s0 * topR, c0, 0.18f, s0, u0, 0f, c0 * botR, -halfH, s0 * botR, c0, 0.18f, s0, u0, 1f, c1 * botR, -halfH, s1 * botR, c1, 0.18f, s1, u1, 1f)
                emitTri(v, c0 * topR, halfH, s0 * topR, c0, 0.18f, s0, u0, 0f, c1 * botR, -halfH, s1 * botR, c1, 0.18f, s1, u1, 1f, c1 * topR, halfH, s1 * topR, c1, 0.18f, s1, u1, 0f)
                emitTri(v, 0f, halfH, 0f, 0f, 1f, 0f, 0.5f, 0.5f, c1 * topR, halfH, s1 * topR, 0f, 1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, c0 * topR, halfH, s0 * topR, 0f, 1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f)
                emitTri(v, 0f, -halfH, 0f, 0f, -1f, 0f, 0.5f, 0.5f, c0 * botR, -halfH, s0 * botR, 0f, -1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f, c1 * botR, -halfH, s1 * botR, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f)
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildCone(slices: Int): N64Mesh {
            val v = ArrayList<Float>(slices * 72)
            for (i in 0 until slices) {
                val u0 = i.toFloat() / slices
                val u1 = (i + 1).toFloat() / slices
                val a0 = (2.0 * PI * u0).toFloat()
                val a1 = (2.0 * PI * u1).toFloat()
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                emitFlatTri(v, 0f, 0.5f, 0f, c0, -0.5f, s0, c1, -0.5f, s1, 0.5f, 0f, u0, 1f, u1, 1f)
                emitTri(v, 0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f, c1, -0.5f, s1, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f, c0, -0.5f, s0, 0f, -1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f)
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildTorus(majorSegs: Int, minorSegs: Int, majorR: Float, minorR: Float): N64Mesh {
            val v = ArrayList<Float>(majorSegs * minorSegs * 72)
            for (i in 0 until majorSegs) {
                val mu0 = i.toFloat() / majorSegs
                val mu1 = (i + 1).toFloat() / majorSegs
                val u0 = (2.0 * PI * mu0).toFloat()
                val u1 = (2.0 * PI * mu1).toFloat()
                val cu0 = cos(u0); val su0 = sin(u0)
                val cu1 = cos(u1); val su1 = sin(u1)
                for (j in 0 until minorSegs) {
                    val mv0 = j.toFloat() / minorSegs
                    val mv1 = (j + 1).toFloat() / minorSegs
                    val v0 = (2.0 * PI * mv0).toFloat()
                    val v1 = (2.0 * PI * mv1).toFloat()
                    val cv0 = cos(v0); val sv0 = sin(v0)
                    val cv1 = cos(v1); val sv1 = sin(v1)
                    fun pt(cu: Float, su: Float, cv: Float, sv: Float): FloatArray {
                        val r = majorR + minorR * cv
                        return floatArrayOf(r * cu, minorR * sv, r * su, cv * cu, sv, cv * su)
                    }
                    val p00 = pt(cu0, su0, cv0, sv0)
                    val p10 = pt(cu1, su1, cv0, sv0)
                    val p01 = pt(cu0, su0, cv1, sv1)
                    val p11 = pt(cu1, su1, cv1, sv1)
                    emitTri(v, p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], mu0 * 3f, mv0, p10[0], p10[1], p10[2], p10[3], p10[4], p10[5], mu1 * 3f, mv0, p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], mu1 * 3f, mv1)
                    emitTri(v, p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], mu0 * 3f, mv0, p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], mu1 * 3f, mv1, p01[0], p01[1], p01[2], p01[3], p01[4], p01[5], mu0 * 3f, mv1)
                }
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildExtrudedStar(points: Int, outerR: Float, innerR: Float, halfDepth: Float): N64Mesh {
            val v = ArrayList<Float>(points * 144)
            val total = points * 2
            val xs = FloatArray(total)
            val ys = FloatArray(total)
            for (i in 0 until total) {
                val a = (PI / 2.0 + i * PI / points).toFloat()
                val r = if (i % 2 == 0) outerR else innerR
                xs[i] = cos(a) * r
                ys[i] = sin(a) * r
            }
            for (i in 0 until total) {
                val n = (i + 1) % total
                emitFlatTri(v, 0f, 0f, halfDepth * 1.45f, xs[i], ys[i], 0f, xs[n], ys[n], 0f, 0.5f, 0.5f, xs[i] * 0.5f + 0.5f, ys[i] * 0.5f + 0.5f, xs[n] * 0.5f + 0.5f, ys[n] * 0.5f + 0.5f)
                emitFlatTri(v, 0f, 0f, -halfDepth * 1.45f, xs[n], ys[n], 0f, xs[i], ys[i], 0f, 0.5f, 0.5f, xs[n] * 0.5f + 0.5f, ys[n] * 0.5f + 0.5f, xs[i] * 0.5f + 0.5f, ys[i] * 0.5f + 0.5f)
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildOctaGem(): N64Mesh {
            val v = ArrayList<Float>(288)
            val top = floatArrayOf(0f, 0.72f, 0f)
            val bot = floatArrayOf(0f, -0.72f, 0f)
            val ring = arrayOf(
                floatArrayOf(0.55f, 0f, 0f),
                floatArrayOf(0f, 0f, 0.55f),
                floatArrayOf(-0.55f, 0f, 0f),
                floatArrayOf(0f, 0f, -0.55f)
            )
            for (i in 0 until 4) {
                val a = ring[i]
                val b = ring[(i + 1) % 4]
                emitFlatTri(v, top[0], top[1], top[2], b[0], b[1], b[2], a[0], a[1], a[2], 0.5f, 0f, 1f, 0.5f, 0f, 0.5f)
                emitFlatTri(v, bot[0], bot[1], bot[2], a[0], a[1], a[2], b[0], b[1], b[2], 0.5f, 1f, 0f, 0.5f, 1f, 0.5f)
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildSweptWing(): N64Mesh {
            val v = ArrayList<Float>(144)
            val rootTop = floatArrayOf(0f, 0.35f, 0f)
            val rootBot = floatArrayOf(0f, -0.45f, 0f)
            val tip = floatArrayOf(1.0f, -0.25f, -0.05f)
            val ridgeF = floatArrayOf(0.28f, -0.05f, 0.14f)
            val ridgeB = floatArrayOf(0.28f, -0.05f, -0.14f)
            emitFlatTri(v, rootTop[0], rootTop[1], rootTop[2], ridgeF[0], ridgeF[1], ridgeF[2], tip[0], tip[1], tip[2])
            emitFlatTri(v, rootBot[0], rootBot[1], rootBot[2], tip[0], tip[1], tip[2], ridgeF[0], ridgeF[1], ridgeF[2])
            emitFlatTri(v, rootTop[0], rootTop[1], rootTop[2], rootBot[0], rootBot[1], rootBot[2], ridgeF[0], ridgeF[1], ridgeF[2])
            emitFlatTri(v, rootTop[0], rootTop[1], rootTop[2], tip[0], tip[1], tip[2], ridgeB[0], ridgeB[1], ridgeB[2])
            emitFlatTri(v, rootBot[0], rootBot[1], rootBot[2], ridgeB[0], ridgeB[1], ridgeB[2], tip[0], tip[1], tip[2])
            emitFlatTri(v, rootTop[0], rootTop[1], rootTop[2], ridgeB[0], ridgeB[1], ridgeB[2], rootBot[0], rootBot[1], rootBot[2])
            return N64Mesh(v.toFloatArray())
        }

        private fun buildWedge(): N64Mesh {
            val v = ArrayList<Float>(288)
            val h = 0.5f
            emitFlatTri(v, -h, -h, h, h, -h, h, h, h, -h, 0f, 1f, 1f, 1f, 1f, 0f)
            emitFlatTri(v, -h, -h, h, h, h, -h, -h, h, -h, 0f, 1f, 1f, 0f, 0f, 0f)
            emitFlatTri(v, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 1f, 0f, 0f, 1f, 0f)
            emitFlatTri(v, -h, -h, -h, h, h, -h, h, -h, -h, 0f, 1f, 1f, 0f, 1f, 1f)
            emitFlatTri(v, -h, -h, h, -h, h, -h, -h, -h, -h, 1f, 1f, 0f, 0f, 0f, 1f)
            emitFlatTri(v, h, -h, h, h, -h, -h, h, h, -h, 0f, 1f, 1f, 1f, 1f, 0f)
            emitFlatTri(v, -h, -h, h, -h, -h, -h, h, -h, -h, 0f, 1f, 0f, 0f, 1f, 0f)
            emitFlatTri(v, -h, -h, h, h, -h, -h, h, -h, h, 0f, 1f, 1f, 0f, 1f, 1f)
            return N64Mesh(v.toFloatArray())
        }

        private fun buildUnitBox(): N64Mesh {
            val v = ArrayList<Float>(432)
            val h = 0.5f
            fun face(
                x0: Float, y0: Float, z0: Float,
                x1: Float, y1: Float, z1: Float,
                x2: Float, y2: Float, z2: Float,
                x3: Float, y3: Float, z3: Float,
                nx: Float, ny: Float, nz: Float
            ) {
                emitTri(v, x0, y0, z0, nx, ny, nz, 0f, 1f, x1, y1, z1, nx, ny, nz, 1f, 1f, x2, y2, z2, nx, ny, nz, 1f, 0f)
                emitTri(v, x0, y0, z0, nx, ny, nz, 0f, 1f, x2, y2, z2, nx, ny, nz, 1f, 0f, x3, y3, z3, nx, ny, nz, 0f, 0f)
            }
            face(-h, -h, h, h, -h, h, h, h, h, -h, h, h, 0f, 0f, 1f)
            face(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h, 0f, 0f, -1f)
            face(-h, h, h, h, h, h, h, h, -h, -h, h, -h, 0f, 1f, 0f)
            face(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h, 0f, -1f, 0f)
            face(-h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h, -1f, 0f, 0f)
            face(h, -h, h, h, -h, -h, h, h, -h, h, h, h, 1f, 0f, 0f)
            return N64Mesh(v.toFloatArray())
        }

        private fun buildHorizontalQuad(): N64Mesh {
            val v = ArrayList<Float>(72)
            val h = 0.5f
            emitTri(v, -h, 0f, h, 0f, 1f, 0f, 0f, 1f, h, 0f, h, 0f, 1f, 0f, 1f, 1f, h, 0f, -h, 0f, 1f, 0f, 1f, 0f)
            emitTri(v, -h, 0f, h, 0f, 1f, 0f, 0f, 1f, h, 0f, -h, 0f, 1f, 0f, 1f, 0f, -h, 0f, -h, 0f, 1f, 0f, 0f, 0f)
            return N64Mesh(v.toFloatArray())
        }

        private fun buildVaultedArchRib(segs: Int, radius: Float, thickness: Float): N64Mesh {
            val v = ArrayList<Float>(segs * 288)
            val halfZ = thickness * 0.65f
            for (i in 0 until segs) {
                val a0 = (PI * i / segs).toFloat()
                val a1 = (PI * (i + 1) / segs).toFloat()
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                val rIn = radius - thickness
                val rOut = radius
                emitFlatTri(v, c0 * rIn, s0 * rIn, halfZ, c0 * rOut, s0 * rOut, halfZ, c1 * rOut, s1 * rOut, halfZ)
                emitFlatTri(v, c0 * rIn, s0 * rIn, halfZ, c1 * rOut, s1 * rOut, halfZ, c1 * rIn, s1 * rIn, halfZ)
                emitFlatTri(v, c0 * rIn, s0 * rIn, -halfZ, c1 * rOut, s1 * rOut, -halfZ, c0 * rOut, s0 * rOut, -halfZ)
                emitFlatTri(v, c0 * rIn, s0 * rIn, -halfZ, c1 * rIn, s1 * rIn, -halfZ, c1 * rOut, s1 * rOut, -halfZ)
                emitFlatTri(v, c0 * rIn, s0 * rIn, -halfZ, c0 * rIn, s0 * rIn, halfZ, c1 * rIn, s1 * rIn, halfZ)
                emitFlatTri(v, c0 * rIn, s0 * rIn, -halfZ, c1 * rIn, s1 * rIn, halfZ, c1 * rIn, s1 * rIn, -halfZ)
                emitFlatTri(v, c0 * rOut, s0 * rOut, halfZ, c0 * rOut, s0 * rOut, -halfZ, c1 * rOut, s1 * rOut, -halfZ)
                emitFlatTri(v, c0 * rOut, s0 * rOut, halfZ, c1 * rOut, s1 * rOut, -halfZ, c1 * rOut, s1 * rOut, halfZ)
            }
            return N64Mesh(v.toFloatArray())
        }
    }
}

/**
 * Next-level Rareware N64 OpenGL ES 2.0 3D engine:
 * - GPU-resident VBOs with 12-float vertices (pos + normal + uv + baked RGBA AO/blend)
 * - Dual-texture vertex-alpha blending (Spiral Mountain grass-to-cobble / moss-on-brick)
 * - Conker-style spherical environment reflection mapping (MatCap)
 * - 2 live dynamic colored point lights + warm afternoon sun + cool sky hemisphere fill
 * - 3D painted sky domes, animated UV scrolling/water ripples, and height-reactive shadows!
 */
class N64DrawCtx(val meshes: N64MeshLibrary) {
    private val textures = N64TextureBank()
    private val contextId = nextContextId.incrementAndGet()

    private var program = 0
    private var aPos = 0
    private var aNorm = 0
    private var aUv = 0
    private var aColor = 0
    private var uMvp = 0
    private var uModel = 0
    private var uView = 0
    private var uBaseColor = 0
    private var uRimColor = 0
    private var uSpecStrength = 0
    private var uPatternMode = 0
    private var uTime = 0
    private var uCamPos = 0
    private var uTexture = 0
    private var uTexture2 = 0
    private var uMatCapTex = 0
    private var uUvScale = 0
    private var uUvOffset = 0
    private var uTexMix = 0
    private var uBlendTexMix = 0
    private var uReflectivity = 0
    private var uWaterRipple = 0
    private var uEmissive = 0
    private var uUnlitSky = 0
    private var uSkyHorizon = 0
    private var uFogColor = 0
    private var uFogStart = 0
    private var uFogEnd = 0
    private var uFogStrength = 0
    private var uPointPos0 = 0
    private var uPointCol0 = 0
    private var uPointRad0 = 0
    private var uPointPos1 = 0
    private var uPointCol1 = 0
    private var uPointRad1 = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val stack = Array(28) { FloatArray(16) }
    private var stackTop = 0
    private var camX = 0f
    private var camY = 0f
    private var camZ = 8f
    private var animTime = 0f

    fun initGl() {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
        }
        aPos = GLES20.glGetAttribLocation(program, "aPosition")
        aNorm = GLES20.glGetAttribLocation(program, "aNormal")
        aUv = GLES20.glGetAttribLocation(program, "aTexCoord")
        aColor = GLES20.glGetAttribLocation(program, "aColor")

        uMvp = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        uModel = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uView = GLES20.glGetUniformLocation(program, "uViewMatrix")
        uBaseColor = GLES20.glGetUniformLocation(program, "uBaseColor")
        uRimColor = GLES20.glGetUniformLocation(program, "uRimColor")
        uSpecStrength = GLES20.glGetUniformLocation(program, "uSpecStrength")
        uPatternMode = GLES20.glGetUniformLocation(program, "uPatternMode")
        uTime = GLES20.glGetUniformLocation(program, "uTime")
        uCamPos = GLES20.glGetUniformLocation(program, "uCamPos")
        uTexture = GLES20.glGetUniformLocation(program, "uTexture")
        uTexture2 = GLES20.glGetUniformLocation(program, "uTexture2")
        uMatCapTex = GLES20.glGetUniformLocation(program, "uMatCapTex")
        uUvScale = GLES20.glGetUniformLocation(program, "uUvScale")
        uUvOffset = GLES20.glGetUniformLocation(program, "uUvOffset")
        uTexMix = GLES20.glGetUniformLocation(program, "uTexMix")
        uBlendTexMix = GLES20.glGetUniformLocation(program, "uBlendTexMix")
        uReflectivity = GLES20.glGetUniformLocation(program, "uReflectivity")
        uWaterRipple = GLES20.glGetUniformLocation(program, "uWaterRipple")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uUnlitSky = GLES20.glGetUniformLocation(program, "uUnlitSky")
        uSkyHorizon = GLES20.glGetUniformLocation(program, "uSkyHorizon")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(program, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(program, "uFogEnd")
        uFogStrength = GLES20.glGetUniformLocation(program, "uFogStrength")
        uPointPos0 = GLES20.glGetUniformLocation(program, "uPointPos0")
        uPointCol0 = GLES20.glGetUniformLocation(program, "uPointCol0")
        uPointRad0 = GLES20.glGetUniformLocation(program, "uPointRad0")
        uPointPos1 = GLES20.glGetUniformLocation(program, "uPointPos1")
        uPointCol1 = GLES20.glGetUniformLocation(program, "uPointCol1")
        uPointRad1 = GLES20.glGetUniformLocation(program, "uPointRad1")

        textures.init()

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    fun beginFrame(
        clearColor: GlColor,
        timeSec: Float,
        aspect: Float,
        fovY: Float = 44f,
        eyeX: Float, eyeY: Float, eyeZ: Float,
        centerX: Float, centerY: Float, centerZ: Float,
        fogColor: GlColor = clearColor,
        fogStart: Float = 11.5f,
        fogEnd: Float = 36f
    ) {
        animTime = timeSec
        camX = eyeX; camY = eyeY; camZ = eyeZ
        GLES20.glClearColor(clearColor.r, clearColor.g, clearColor.b, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)

        Matrix.perspectiveM(projMatrix, 0, fovY, aspect.coerceAtLeast(0.25f), 0.2f, 110f)
        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, centerX, centerY, centerZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        stackTop = 0
        Matrix.setIdentityM(stack[0], 0)
        GLES20.glUniformMatrix4fv(uView, 1, false, viewMatrix, 0)
        GLES20.glUniform1f(uTime, timeSec)
        GLES20.glUniform3f(uCamPos, eyeX, eyeY, eyeZ)
        GLES20.glUniform1i(uTexture, 0)
        GLES20.glUniform1i(uTexture2, 1)
        GLES20.glUniform1i(uMatCapTex, 2)

        // Bind spherical MatCap reflection texture on texture unit 2 once per frame
        GLES20.glActiveTexture(GLES20.GL_TEXTURE2)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.getTextureId(N64Pattern.MATCAP_ENV))
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)

        clearPointLights()
        setFog(fogColor, fogStart, fogEnd, N64VisualTuning.fogStrength)
    }

    fun clearPointLights() {
        GLES20.glUniform3f(uPointPos0, 0f, 0f, 0f)
        GLES20.glUniform3f(uPointCol0, 0f, 0f, 0f)
        GLES20.glUniform1f(uPointRad0, 1f)
        GLES20.glUniform3f(uPointPos1, 0f, 0f, 0f)
        GLES20.glUniform3f(uPointCol1, 0f, 0f, 0f)
        GLES20.glUniform1f(uPointRad1, 1f)
    }

    /**
     * Configures one of the 2 Conker-style live dynamic colored point lights in world space!
     */
    fun setPointLight(index: Int, x: Float, y: Float, z: Float, color: GlColor, radius: Float = 7.0f) {
        if (index == 0) {
            GLES20.glUniform3f(uPointPos0, x, y, z)
            GLES20.glUniform3f(uPointCol0, color.r, color.g, color.b)
            GLES20.glUniform1f(uPointRad0, radius.coerceAtLeast(0.5f))
        } else {
            GLES20.glUniform3f(uPointPos1, x, y, z)
            GLES20.glUniform3f(uPointCol1, color.r, color.g, color.b)
            GLES20.glUniform1f(uPointRad1, radius.coerceAtLeast(0.5f))
        }
    }

    fun setFog(color: GlColor, start: Float = 11.5f, end: Float = 36f, strength: Float = N64VisualTuning.fogStrength) {
        GLES20.glUniform3f(uFogColor, color.r, color.g, color.b)
        GLES20.glUniform1f(uFogStart, start)
        GLES20.glUniform1f(uFogEnd, end)
        GLES20.glUniform1f(uFogStrength, strength.coerceIn(0f, 1f))
    }

    fun push() {
        if (stackTop + 1 < stack.size) {
            System.arraycopy(stack[stackTop], 0, stack[stackTop + 1], 0, 16)
            stackTop++
        }
    }

    fun pop() {
        if (stackTop > 0) stackTop--
    }

    fun translate(x: Float, y: Float, z: Float) {
        Matrix.translateM(stack[stackTop], 0, x, y, z)
    }

    fun rotate(deg: Float, ax: Float, ay: Float, az: Float) {
        Matrix.rotateM(stack[stackTop], 0, deg, ax, ay, az)
    }

    fun scale(sx: Float, sy: Float = sx, sz: Float = sx) {
        Matrix.scaleM(stack[stackTop], 0, sx, sy, sz)
    }

    /**
     * Renders a true 3D Rareware Storybook Sky Dome centered around the camera with drifting clouds!
     */
    fun drawSkyDome(
        timeSec: Float,
        zenithColor: GlColor = GlColor(0.24f, 0.58f, 0.94f),
        horizonColor: GlColor = GlColor(1.0f, 0.88f, 0.64f),
        cloudPuffs: Int = 6
    ) {
        GLES20.glDepthMask(false)
        GLES20.glUniform3f(uSkyHorizon, horizonColor.r, horizonColor.g, horizonColor.b)
        push()
        translate(camX, camY - 6f, camZ)
        scale(48f, 34f, 48f)
        drawMesh(
            mesh = meshes.skyDome,
            color = zenithColor,
            rimColor = horizonColor,
            specStrength = 0f,
            pattern = N64Pattern.SKY_CLOUDS,
            uvScale = 1.0f,
            uvOffsetX = timeSec * 0.008f,
            unlit = true
        )
        pop()

        // Drifting low-poly Banjo storybook cloud puffs!
        for (i in 0 until cloudPuffs) {
            val angle = i * (2f * PI.toFloat() / cloudPuffs) + timeSec * 0.028f
            val dist = 26f + (i % 2) * 5f
            val cx = camX + cos(angle) * dist
            val cz = camZ + sin(angle) * dist
            val cy = camY + 6.5f + (i % 3) * 2.2f
            push()
            translate(cx, cy, cz)
            scale(3.4f, 1.15f, 1.9f)
            drawMesh(
                mesh = meshes.sphere,
                color = GlColor(1.0f, 0.98f, 0.92f, 0.86f),
                rimColor = horizonColor,
                specStrength = 0f,
                pattern = N64Pattern.SOLID,
                emissive = 0.52f
            )
            pop()
        }
        GLES20.glDepthMask(true)
    }

    /**
     * Draw a soft grounded Banjo/Conker contact shadow disc on a floor plane.
     */
    fun drawContactShadow(
        x: Float,
        y: Float = 0.02f,
        z: Float = 0f,
        radiusX: Float = 1.0f,
        radiusZ: Float = radiusX,
        alpha: Float = 0.56f
    ) {
        GLES20.glDepthMask(false)
        push()
        translate(x, y, z)
        scale(radiusX * 2f, 1f, radiusZ * 2f)
        drawMesh(
            mesh = meshes.quad,
            color = GlColor(1f, 1f, 1f, alpha.coerceIn(0f, 0.92f)),
            rimColor = GlColor.Mahogany,
            specStrength = 0f,
            pattern = N64Pattern.SHADOW_BLOB,
            uvScale = 1f,
            emissive = 0f,
            reflectivity = 0f
        )
        pop()
        GLES20.glDepthMask(true)
    }

    /**
     * Height-reactive Banjo/Conker shadow that shrinks and softens smoothly as an object leaps!
     */
    fun drawHeightShadow(
        x: Float,
        floorY: Float,
        z: Float,
        heightAboveFloor: Float,
        baseRadius: Float = 0.55f,
        baseAlpha: Float = 0.62f
    ) {
        val h = heightAboveFloor.coerceAtLeast(0f)
        val factor = (1f / (1f + h * 0.48f)).coerceIn(0.28f, 1f)
        drawContactShadow(
            x = x,
            y = floorY + 0.015f,
            z = z,
            radiusX = baseRadius * (0.55f + 0.45f * factor),
            radiusZ = baseRadius * (0.55f + 0.45f * factor),
            alpha = baseAlpha * factor
        )
    }

    /**
     * Draw a soft translucent Rareware N64 volumetric-style skylight sunbeam cone!
     */
    fun drawLightBeam(
        x: Float,
        y: Float,
        z: Float,
        radius: Float = 1.4f,
        height: Float = 5.5f,
        tiltDeg: Float = 12f,
        color: GlColor = GlColor.WarmSunbeam
    ) {
        GLES20.glDepthMask(false)
        push()
        translate(x, y, z)
        rotate(tiltDeg, 0f, 0f, 1f)
        scale(radius, height, radius)
        drawMesh(
            mesh = meshes.taperedCyl,
            color = color,
            rimColor = color,
            specStrength = 0f,
            pattern = N64Pattern.NEON_CRT,
            uvScale = 1f,
            emissive = 0.72f,
            reflectivity = 0f
        )
        pop()
        GLES20.glDepthMask(true)
    }

    fun drawMesh(
        mesh: N64Mesh,
        color: GlColor,
        rimColor: GlColor = GlColor.WarmGold,
        specStrength: Float = 0.45f,
        pattern: Int = N64Pattern.SOLID,
        uvScale: Float = defaultUvScaleFor(pattern),
        emissive: Float = 0f,
        secondaryPattern: Int = -1,
        blendMix: Float = 0f,
        reflectivity: Float = defaultReflectivityFor(pattern),
        uvOffsetX: Float = 0f,
        uvOffsetY: Float = 0f,
        waterRipple: Float = if (pattern == N64Pattern.WATER_RIPPLE) 1.0f else 0f,
        unlit: Boolean = false
    ) {
        val model = stack[stackTop]
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, model, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, model, 0)
        GLES20.glUniform4f(uBaseColor, color.r, color.g, color.b, color.a)
        GLES20.glUniform3f(uRimColor, rimColor.r, rimColor.g, rimColor.b)
        GLES20.glUniform1f(uSpecStrength, specStrength)
        GLES20.glUniform1i(uPatternMode, pattern)
        GLES20.glUniform1f(uUvScale, uvScale)
        GLES20.glUniform2f(uUvOffset, uvOffsetX, uvOffsetY)
        GLES20.glUniform1f(
            uTexMix,
            when (pattern) {
                N64Pattern.SHADOW_BLOB, N64Pattern.SKY_CLOUDS -> 1.0f
                N64Pattern.SOLID -> 0.0f
                else -> N64VisualTuning.textureVibrancy.coerceIn(0.22f, 1.0f)
            }
        )
        GLES20.glUniform1f(uBlendTexMix, if (secondaryPattern >= 0) blendMix.coerceIn(0f, 1f) else 0f)
        GLES20.glUniform1f(uReflectivity, reflectivity.coerceIn(0f, 1f))
        GLES20.glUniform1f(uWaterRipple, waterRipple.coerceIn(0f, 1f))
        GLES20.glUniform1f(uEmissive, emissive)
        GLES20.glUniform1f(uUnlitSky, if (unlit) 1.0f else 0.0f)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.getTextureId(pattern))

        if (secondaryPattern >= 0 && blendMix > 0.001f) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.getTextureId(secondaryPattern))
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        }

        val stride = 48 // 12 floats * 4 bytes
        if (mesh.bindVbo(contextId)) {
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
            GLES20.glEnableVertexAttribArray(aNorm)
            GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, 12)
            GLES20.glEnableVertexAttribArray(aUv)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, 24)
            if (aColor >= 0) {
                GLES20.glEnableVertexAttribArray(aColor)
                GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, 32)
            }
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        } else {
            val buf = mesh.buffer
            buf.position(0)
            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buf)
            buf.position(3)
            GLES20.glEnableVertexAttribArray(aNorm)
            GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, buf)
            buf.position(6)
            GLES20.glEnableVertexAttribArray(aUv)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, buf)
            if (aColor >= 0) {
                buf.position(8)
                GLES20.glEnableVertexAttribArray(aColor)
                GLES20.glVertexAttribPointer(aColor, 4, GLES20.GL_FLOAT, false, stride, buf)
            }
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
        }
    }

    private fun defaultUvScaleFor(pattern: Int): Float = when (pattern) {
        N64Pattern.MALL_CARPET -> 3.2f
        N64Pattern.WOODGRAIN -> 2.4f
        N64Pattern.CHECKER_TILE -> 3.0f
        N64Pattern.BRICK_WALL -> 2.0f
        N64Pattern.STARFIELD -> 2.0f
        N64Pattern.VELVET_PLUSH -> 2.4f
        N64Pattern.GRASS_DIRT -> 2.8f
        N64Pattern.MOSSY_STONE -> 2.6f
        N64Pattern.HONEYCOMB_BRASS -> 2.2f
        N64Pattern.WATER_RIPPLE -> 2.6f
        else -> 1.0f
    }

    private fun defaultReflectivityFor(pattern: Int): Float = when (pattern) {
        N64Pattern.METALLIC -> 0.48f
        N64Pattern.HONEYCOMB_BRASS -> 0.36f
        N64Pattern.WATER_RIPPLE -> 0.40f
        else -> 0.0f
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private val nextContextId = AtomicInteger(0)

        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform mat4 uViewMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            attribute vec4 aColor;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            varying vec3 vViewNorm;
            varying vec2 vTexCoord;
            varying vec4 vVertColor;
            void main() {
                vec4 wp = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = wp.xyz;
                vec3 wn = normalize(mat3(uModelMatrix) * aNormal);
                vWorldNorm = wn;
                vViewNorm = normalize(mat3(uViewMatrix) * wn);
                vTexCoord = aTexCoord;
                vVertColor = aColor;
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uBaseColor;
            uniform vec3 uRimColor;
            uniform float uSpecStrength;
            uniform int uPatternMode;
            uniform float uTime;
            uniform vec3 uCamPos;
            uniform sampler2D uTexture;
            uniform sampler2D uTexture2;
            uniform sampler2D uMatCapTex;
            uniform float uUvScale;
            uniform vec2 uUvOffset;
            uniform float uTexMix;
            uniform float uBlendTexMix;
            uniform float uReflectivity;
            uniform float uWaterRipple;
            uniform float uEmissive;
            uniform float uUnlitSky;
            uniform vec3 uSkyHorizon;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform float uFogStrength;
            uniform vec3 uPointPos0;
            uniform vec3 uPointCol0;
            uniform float uPointRad0;
            uniform vec3 uPointPos1;
            uniform vec3 uPointCol1;
            uniform float uPointRad1;

            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            varying vec3 vViewNorm;
            varying vec2 vTexCoord;
            varying vec4 vVertColor;

            void main() {
                // Fast-path unlit 3D painted storybook sky dome
                if (uUnlitSky > 0.5) {
                    vec2 suv = vTexCoord * uUvScale + uUvOffset;
                    vec4 skyTex = texture2D(uTexture, suv);
                    vec3 grad = mix(uSkyHorizon, uBaseColor.rgb, vVertColor.a);
                    vec3 skyFinal = mix(grad, grad * 0.55 + skyTex.rgb * 0.55, 0.55);
                    gl_FragColor = vec4(clamp(skyFinal, 0.0, 1.0), 1.0);
                    return;
                }

                // Fast-path soft radial contact shadow decal
                if (uPatternMode == 11) {
                    vec4 sh = texture2D(uTexture, vTexCoord);
                    float distS = length(uCamPos - vWorldPos);
                    float fogS = clamp((distS - uFogStart) / max(uFogEnd - uFogStart, 0.1), 0.0, 1.0) * uFogStrength;
                    gl_FragColor = vec4(sh.rgb, sh.a * uBaseColor.a * (1.0 - fogS * 0.72));
                    return;
                }

                vec3 n = normalize(vWorldNorm);
                vec3 v = normalize(uCamPos - vWorldPos);

                // World-planar UV projection for floors/terrain so textures never stretch!
                vec2 uv = vTexCoord * uUvScale + uUvOffset;
                if ((uPatternMode == 1 || uPatternMode == 2 || uPatternMode == 3 || uPatternMode == 13 || uPatternMode == 14 || uPatternMode == 17) && abs(n.y) > 0.72) {
                    uv = vWorldPos.xz * (uUvScale * 0.16) + uUvOffset;
                } else if (uPatternMode == 10) {
                    uv = vTexCoord * uUvScale + vec2(uTime * 0.015, uTime * 0.008);
                }

                // Animated water caustic ripple distortion
                if (uWaterRipple > 0.05) {
                    uv.x += sin(uv.y * 5.2 + uTime * 2.4) * 0.035 * uWaterRipple;
                    uv.y += cos(uv.x * 4.8 + uTime * 2.1) * 0.035 * uWaterRipple;
                }

                vec4 texSample = texture2D(uTexture, uv);
                if (uBlendTexMix > 0.01) {
                    vec4 tex2 = texture2D(uTexture2, uv * 0.92);
                    float blendW = clamp(vVertColor.a * uBlendTexMix + 0.18 * sin(vWorldPos.x * 0.7 + vWorldPos.z * 0.7) * uBlendTexMix, 0.0, 1.0);
                    texSample = mix(texSample, tex2, blendW);
                }

                // Apply Banjo/Conker baked per-vertex warm ambient occlusion!
                vec3 col = mix(uBaseColor.rgb, uBaseColor.rgb * texSample.rgb * 1.15, uTexMix) * vVertColor.rgb;

                // Animated CRT shimmer
                if (uPatternMode == 4) {
                    float scan = 0.90 + 0.10 * sin(vWorldPos.y * 42.0 + uTime * 8.5);
                    col = col * 1.24 * scan;
                }

                // Warm Rareware Storybook Afternoon Sun Key + Azure Sky Fill + Cozy Honey Ground Bounce!
                vec3 keyDir = normalize(vec3(0.44, 0.88, 0.50));
                vec3 fillDir = normalize(vec3(-0.65, 0.35, 0.42));
                vec3 bounceDir = normalize(vec3(0.0, -0.95, 0.25));

                float keyDiff = pow(max(dot(n, keyDir) * 0.56 + 0.44, 0.0), 1.30);
                float fillDiff = max(dot(n, fillDir), 0.0);
                float bounceDiff = max(dot(n, bounceDir), 0.0);

                vec3 hemiAmbient = mix(vec3(0.28, 0.18, 0.12), vec3(0.46, 0.54, 0.66), n.y * 0.5 + 0.5);
                vec3 lighting = hemiAmbient
                    + vec3(1.02, 0.94, 0.76) * keyDiff * 0.82
                    + vec3(0.46, 0.68, 0.94) * fillDiff * 0.28
                    + vec3(0.54, 0.36, 0.22) * bounceDiff * 0.24;

                // Conker-style Live Dynamic Colored Point Lights (2 slots!)
                vec3 d0 = uPointPos0 - vWorldPos;
                float atten0 = clamp(1.0 - length(d0) / max(uPointRad0, 0.5), 0.0, 1.0);
                float ndl0 = max(dot(n, normalize(d0 + vec3(0.0001))), 0.0) * 0.65 + 0.35;
                lighting += uPointCol0 * (atten0 * atten0 * ndl0 * 1.15);

                vec3 d1 = uPointPos1 - vWorldPos;
                float atten1 = clamp(1.0 - length(d1) / max(uPointRad1, 0.5), 0.0, 1.0);
                float ndl1 = max(dot(n, normalize(d1 + vec3(0.0001))), 0.0) * 0.65 + 0.35;
                lighting += uPointCol1 * (atten1 * atten1 * ndl1 * 1.15);

                // Blinn-Phong glossy specular + warm storybook Fresnel rim
                vec3 halfVec = normalize(keyDir + v);
                float spec = pow(max(dot(n, halfVec), 0.0), 22.0) * uSpecStrength;
                float rim = pow(1.0 - max(dot(n, v), 0.0), 2.8) * 0.38;

                vec3 finalRgb = col * lighting + vec3(1.0, 0.95, 0.82) * spec + uRimColor * rim + col * uEmissive;

                // Conker Spherical Environment Reflection Mapping (MatCap) for gleaming gold, brass, water & glass!
                if (uReflectivity > 0.02) {
                    vec3 vn = normalize(vViewNorm);
                    vec2 matUv = clamp(vn.xy * 0.48 + 0.5, 0.02, 0.98);
                    vec3 envCol = texture2D(uMatCapTex, matUv).rgb;
                    finalRgb = mix(finalRgb, envCol * (0.42 + col * 0.88) + vec3(0.18, 0.14, 0.05) * spec, uReflectivity);
                }

                if (uPatternMode == 4) {
                    finalRgb = col * (1.0 + uEmissive * 0.5) + uRimColor * rim * 0.5;
                }

                // Warm storybook aerial perspective distance fog!
                float dist = length(uCamPos - vWorldPos);
                float fogFactor = clamp((dist - uFogStart) / max(uFogEnd - uFogStart, 0.1), 0.0, 1.0);
                fogFactor = fogFactor * fogFactor * uFogStrength;
                finalRgb = mix(finalRgb, uFogColor, fogFactor);

                gl_FragColor = vec4(clamp(finalRgb, 0.0, 1.0), uBaseColor.a);
            }
        """
    }
}

/**
 * Hardware 4x MSAA + 24-bit Depth EGLConfigChooser with graceful fallback to 2x MSAA,
 * 24-bit no-MSAA, and 16-bit no-MSAA so real hardware gets crisp anti-aliased polygons
 * while software/streaming emulators never fail EGL creation!
 */
private class N64MsaaConfigChooser : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        val attempts = listOf(
            intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 24, EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_SAMPLE_BUFFERS, 1, EGL10.EGL_SAMPLES, 4, EGL10.EGL_NONE
            ),
            intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, 4,
                EGL10.EGL_SAMPLE_BUFFERS, 1, EGL10.EGL_SAMPLES, 2, EGL10.EGL_NONE
            ),
            intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 24, EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE
            ),
            intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8, EGL10.EGL_ALPHA_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, 4, EGL10.EGL_NONE
            )
        )
        val numConfig = IntArray(1)
        for (spec in attempts) {
            if (egl.eglChooseConfig(display, spec, null, 0, numConfig) && numConfig[0] > 0) {
                val configs = arrayOfNulls<EGLConfig>(numConfig[0])
                if (egl.eglChooseConfig(display, spec, configs, configs.size, numConfig)) {
                    configs.firstOrNull()?.let { return it }
                }
            }
        }
        val fallback = arrayOfNulls<EGLConfig>(1)
        egl.eglChooseConfig(display, intArrayOf(EGL10.EGL_NONE), fallback, 1, numConfig)
        return fallback[0]!!
    }
}

/**
 * Reusable real-time OpenGL ES 2.0 3D Compose Viewport with 4x MSAA & GPU VBOs.
 * Gracefully falls back to a warm storybook gradient in Compose Preview or headless Robolectric JVM tests.
 */
@Composable
fun N64GlViewport(
    modifier: Modifier = Modifier,
    fallbackColor: Color = Color(0xFF3A2316),
    onRenderFrame: (ctx: N64DrawCtx, timeSec: Float, aspect: Float) -> Unit
) {
    val isHeadless = LocalInspectionMode.current ||
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
        Build.PRODUCT.contains("robolectric", ignoreCase = true)

    if (isHeadless) {
        Box(
            modifier = modifier.background(
                Brush.verticalGradient(listOf(fallbackColor, Color(0xFF21130C)))
            )
        )
        return
    }

    val latestRender = remember {
        object {
            @Volatile var callback: (N64DrawCtx, Float, Float) -> Unit = onRenderFrame
        }
    }
    latestRender.callback = onRenderFrame

    val renderer = remember {
        object : GLSurfaceView.Renderer {
            private var ctx: N64DrawCtx? = null
            private var aspect = 1f
            private val startNanos = System.nanoTime()

            override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
                val meshes = N64MeshLibrary()
                ctx = N64DrawCtx(meshes).apply { initGl() }
            }

            override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
                GLES20.glViewport(0, 0, width.coerceAtLeast(1), height.coerceAtLeast(1))
                aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
            }

            override fun onDrawFrame(gl: GL10?) {
                val drawCtx = ctx ?: return
                val elapsed = (System.nanoTime() - startNanos) / 1_000_000_000f
                latestRender.callback(drawCtx, elapsed, aspect)
            }
        }
    }

    var surfaceRef: GLSurfaceView? = null
    DisposableEffect(Unit) {
        onDispose {
            surfaceRef?.onPause()
        }
    }

    AndroidView(
        factory = { context: Context ->
            GLSurfaceView(context).apply {
                setEGLContextClientVersion(2)
                setEGLConfigChooser(N64MsaaConfigChooser())
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                surfaceRef = this
            }
        },
        update = { view ->
            surfaceRef = view
        },
        modifier = modifier
    )
}
