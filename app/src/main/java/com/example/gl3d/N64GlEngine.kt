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
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Compact RGBA color helper for OpenGL uniforms.
 */
data class GlColor(val r: Float, val g: Float, val b: Float, val a: Float = 1f) {
    companion object {
        val Gold = GlColor(1.0f, 0.82f, 0.08f)
        val WarmGold = GlColor(0.95f, 0.65f, 0.05f)
        val Brass = GlColor(0.86f, 0.66f, 0.24f)
        val VelvetPurple = GlColor(0.48f, 0.15f, 0.66f)
        val DeepIndigo = GlColor(0.09f, 0.06f, 0.22f)
        val CabinetPlum = GlColor(0.20f, 0.12f, 0.38f)
        val Magenta = GlColor(1.0f, 0.20f, 0.56f)
        val Cyan = GlColor(0.02f, 0.92f, 1.0f)
        val Teal = GlColor(0.12f, 0.68f, 0.66f)
        val VictoryGreen = GlColor(0.18f, 0.92f, 0.44f)
        val GlitchLime = GlColor(0.68f, 1.0f, 0.18f)
        val BombRed = GlColor(0.98f, 0.24f, 0.20f)
        val Orange = GlColor(1.0f, 0.54f, 0.14f)
        val Cream = GlColor(0.99f, 0.96f, 0.87f)
        val White = GlColor(1.0f, 1.0f, 1.0f)
        val Charcoal = GlColor(0.13f, 0.11f, 0.18f)
        val DarkWood = GlColor(0.38f, 0.19f, 0.11f)
        val WarmWood = GlColor(0.72f, 0.45f, 0.24f)
        val SlothBrown = GlColor(0.56f, 0.39f, 0.27f)
        val Chrome = GlColor(0.82f, 0.87f, 0.95f)
        val GlassCyan = GlColor(0.48f, 0.94f, 1.0f, 0.72f)
        val WarmSunbeam = GlColor(1.0f, 0.90f, 0.62f, 0.22f)
    }
}

/**
 * Interleaved UV-mapped triangle mesh buffer:
 * pos.xyz (3) + normal.xyz (3) + uv.st (2) = 8 floats (32 bytes) per vertex!
 */
class N64Mesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / 8
    val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }
}

/**
 * Reusable high-craft UV-mapped parametric N64 3D mesh library:
 * smoother spheres, domes, capsules, cylinders, cones, toruses, octahedral gems,
 * vaulted skylight arch ribs, extruded stars, swept wings, boxes, wedges, and shadow quads.
 */
class N64MeshLibrary {
    val sphere: N64Mesh = buildSphere(18, 12, 0f, PI.toFloat())
    val hemisphere: N64Mesh = buildSphere(16, 8, 0f, (PI * 0.52).toFloat())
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
    val quad: N64Mesh = buildHorizontalQuad()
    val archRib: N64Mesh = buildVaultedArchRib(12, 1.0f, 0.14f)

    companion object {
        private fun emitTri(
            out: MutableList<Float>,
            x0: Float, y0: Float, z0: Float, nx0: Float, ny0: Float, nz0: Float, u0: Float, v0: Float,
            x1: Float, y1: Float, z1: Float, nx1: Float, ny1: Float, nz1: Float, u1: Float, v1: Float,
            x2: Float, y2: Float, z2: Float, nx2: Float, ny2: Float, nz2: Float, u2: Float, v2: Float
        ) {
            out.add(x0); out.add(y0); out.add(z0); out.add(nx0); out.add(ny0); out.add(nz0); out.add(u0); out.add(v0)
            out.add(x1); out.add(y1); out.add(z1); out.add(nx1); out.add(ny1); out.add(nz1); out.add(u1); out.add(v1)
            out.add(x2); out.add(y2); out.add(z2); out.add(nx2); out.add(ny2); out.add(nz2); out.add(u2); out.add(v2)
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

        private fun buildSphere(slices: Int, stacks: Int, phiStart: Float, phiEnd: Float): N64Mesh {
            val v = ArrayList<Float>(slices * stacks * 48)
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
                    emitTri(
                        v,
                        x00, y0, z00, x00, y0, z00, u0, v0,
                        x01, y1, z01, x01, y1, z01, u0, v1,
                        x11, y1, z11, x11, y1, z11, u1, v1
                    )
                    emitTri(
                        v,
                        x00, y0, z00, x00, y0, z00, u0, v0,
                        x11, y1, z11, x11, y1, z11, u1, v1,
                        x10, y0, z10, x10, y0, z10, u1, v0
                    )
                }
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildCapsule(slices: Int, radius: Float, halfCyl: Float): N64Mesh {
            val v = ArrayList<Float>(slices * 160)
            // Center cylinder
            for (i in 0 until slices) {
                val u0 = i.toFloat() / slices
                val u1 = (i + 1).toFloat() / slices
                val a0 = (2.0 * PI * u0).toFloat()
                val a1 = (2.0 * PI * u1).toFloat()
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                emitTri(
                    v,
                    c0 * radius, halfCyl, s0 * radius, c0, 0f, s0, u0, 0.25f,
                    c0 * radius, -halfCyl, s0 * radius, c0, 0f, s0, u0, 0.75f,
                    c1 * radius, -halfCyl, s1 * radius, c1, 0f, s1, u1, 0.75f
                )
                emitTri(
                    v,
                    c0 * radius, halfCyl, s0 * radius, c0, 0f, s0, u0, 0.25f,
                    c1 * radius, -halfCyl, s1 * radius, c1, 0f, s1, u1, 0.75f,
                    c1 * radius, halfCyl, s1 * radius, c1, 0f, s1, u1, 0.25f
                )
            }
            // Top & bottom hemisphere caps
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
                            emitTri(
                                v,
                                r0 * c0, y0, r0 * s0, nr0 * c0, ny0, nr0 * s0, u0, f0 * 0.25f,
                                r1 * c0, y1, r1 * s0, nr1 * c0, ny1, nr1 * s0, u0, f1 * 0.25f,
                                r1 * c1, y1, r1 * s1, nr1 * c1, ny1, nr1 * s1, u1, f1 * 0.25f
                            )
                            emitTri(
                                v,
                                r0 * c0, y0, r0 * s0, nr0 * c0, ny0, nr0 * s0, u0, f0 * 0.25f,
                                r1 * c1, y1, r1 * s1, nr1 * c1, ny1, nr1 * s1, u1, f1 * 0.25f,
                                r0 * c1, y0, r0 * s1, nr0 * c1, ny0, nr0 * s1, u1, f0 * 0.25f
                            )
                        } else {
                            emitTri(
                                v,
                                r0 * c0, y0, r0 * s0, nr0 * c0, ny0, nr0 * s0, u0, 1f - f0 * 0.25f,
                                r1 * c1, y1, r1 * s1, nr1 * c1, ny1, nr1 * s1, u1, 1f - f1 * 0.25f,
                                r1 * c0, y1, r1 * s0, nr1 * c0, ny1, nr1 * s0, u0, 1f - f1 * 0.25f
                            )
                            emitTri(
                                v,
                                r0 * c0, y0, r0 * s0, nr0 * c0, ny0, nr0 * s0, u0, 1f - f0 * 0.25f,
                                r0 * c1, y0, r0 * s1, nr0 * c1, ny0, nr0 * s1, u1, 1f - f0 * 0.25f,
                                r1 * c1, y1, r1 * s1, nr1 * c1, ny1, nr1 * s1, u1, 1f - f1 * 0.25f
                            )
                        }
                    }
                }
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildCylinder(slices: Int, topR: Float, botR: Float): N64Mesh {
            val v = ArrayList<Float>(slices * 96)
            val halfH = 0.5f
            for (i in 0 until slices) {
                val u0 = i.toFloat() / slices
                val u1 = (i + 1).toFloat() / slices
                val a0 = (2.0 * PI * u0).toFloat()
                val a1 = (2.0 * PI * u1).toFloat()
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                emitTri(
                    v,
                    c0 * topR, halfH, s0 * topR, c0, 0.18f, s0, u0, 0f,
                    c0 * botR, -halfH, s0 * botR, c0, 0.18f, s0, u0, 1f,
                    c1 * botR, -halfH, s1 * botR, c1, 0.18f, s1, u1, 1f
                )
                emitTri(
                    v,
                    c0 * topR, halfH, s0 * topR, c0, 0.18f, s0, u0, 0f,
                    c1 * botR, -halfH, s1 * botR, c1, 0.18f, s1, u1, 1f,
                    c1 * topR, halfH, s1 * topR, c1, 0.18f, s1, u1, 0f
                )
                emitTri(
                    v,
                    0f, halfH, 0f, 0f, 1f, 0f, 0.5f, 0.5f,
                    c1 * topR, halfH, s1 * topR, 0f, 1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f,
                    c0 * topR, halfH, s0 * topR, 0f, 1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f
                )
                emitTri(
                    v,
                    0f, -halfH, 0f, 0f, -1f, 0f, 0.5f, 0.5f,
                    c0 * botR, -halfH, s0 * botR, 0f, -1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f,
                    c1 * botR, -halfH, s1 * botR, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f
                )
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildCone(slices: Int): N64Mesh {
            val v = ArrayList<Float>(slices * 48)
            for (i in 0 until slices) {
                val u0 = i.toFloat() / slices
                val u1 = (i + 1).toFloat() / slices
                val a0 = (2.0 * PI * u0).toFloat()
                val a1 = (2.0 * PI * u1).toFloat()
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                emitFlatTri(v, 0f, 0.5f, 0f, c0, -0.5f, s0, c1, -0.5f, s1, 0.5f, 0f, u0, 1f, u1, 1f)
                emitTri(
                    v,
                    0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f,
                    c1, -0.5f, s1, 0f, -1f, 0f, 0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f,
                    c0, -0.5f, s0, 0f, -1f, 0f, 0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f
                )
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildTorus(majorSegs: Int, minorSegs: Int, majorR: Float, minorR: Float): N64Mesh {
            val v = ArrayList<Float>(majorSegs * minorSegs * 48)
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
                    emitTri(
                        v,
                        p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], mu0 * 3f, mv0,
                        p10[0], p10[1], p10[2], p10[3], p10[4], p10[5], mu1 * 3f, mv0,
                        p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], mu1 * 3f, mv1
                    )
                    emitTri(
                        v,
                        p00[0], p00[1], p00[2], p00[3], p00[4], p00[5], mu0 * 3f, mv0,
                        p11[0], p11[1], p11[2], p11[3], p11[4], p11[5], mu1 * 3f, mv1,
                        p01[0], p01[1], p01[2], p01[3], p01[4], p01[5], mu0 * 3f, mv1
                    )
                }
            }
            return N64Mesh(v.toFloatArray())
        }

        private fun buildExtrudedStar(points: Int, outerR: Float, innerR: Float, halfDepth: Float): N64Mesh {
            val v = ArrayList<Float>(points * 96)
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
            val v = ArrayList<Float>(192)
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
            val v = ArrayList<Float>(96)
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
            val v = ArrayList<Float>(192)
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
            val v = ArrayList<Float>(288)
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
            val v = ArrayList<Float>(48)
            val h = 0.5f
            emitTri(v, -h, 0f, h, 0f, 1f, 0f, 0f, 1f, h, 0f, h, 0f, 1f, 0f, 1f, 1f, h, 0f, -h, 0f, 1f, 0f, 1f, 0f)
            emitTri(v, -h, 0f, h, 0f, 1f, 0f, 0f, 1f, h, 0f, -h, 0f, 1f, 0f, 1f, 0f, -h, 0f, -h, 0f, 1f, 0f, 0f, 0f)
            return N64Mesh(v.toFloatArray())
        }

        /**
         * Curved 3D semi-circular mall skylight arch rib spanning X in [-radius, +radius], Y in [0, +radius].
         */
        private fun buildVaultedArchRib(segs: Int, radius: Float, thickness: Float): N64Mesh {
            val v = ArrayList<Float>(segs * 192)
            val halfZ = thickness * 0.65f
            for (i in 0 until segs) {
                val a0 = (PI * i / segs).toFloat()
                val a1 = (PI * (i + 1) / segs).toFloat()
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)
                val rIn = radius - thickness
                val rOut = radius
                // Front face
                emitFlatTri(v, c0 * rIn, s0 * rIn, halfZ, c0 * rOut, s0 * rOut, halfZ, c1 * rOut, s1 * rOut, halfZ)
                emitFlatTri(v, c0 * rIn, s0 * rIn, halfZ, c1 * rOut, s1 * rOut, halfZ, c1 * rIn, s1 * rIn, halfZ)
                // Back face
                emitFlatTri(v, c0 * rIn, s0 * rIn, -halfZ, c1 * rOut, s1 * rOut, -halfZ, c0 * rOut, s0 * rOut, -halfZ)
                emitFlatTri(v, c0 * rIn, s0 * rIn, -halfZ, c1 * rIn, s1 * rIn, -halfZ, c1 * rOut, s1 * rOut, -halfZ)
                // Inner underside (visible from mall floor!)
                emitFlatTri(v, c0 * rIn, s0 * rIn, -halfZ, c0 * rIn, s0 * rIn, halfZ, c1 * rIn, s1 * rIn, halfZ)
                emitFlatTri(v, c0 * rIn, s0 * rIn, -halfZ, c1 * rIn, s1 * rIn, halfZ, c1 * rIn, s1 * rIn, -halfZ)
                // Outer ridge
                emitFlatTri(v, c0 * rOut, s0 * rOut, halfZ, c0 * rOut, s0 * rOut, -halfZ, c1 * rOut, s1 * rOut, -halfZ)
                emitFlatTri(v, c0 * rOut, s0 * rOut, halfZ, c1 * rOut, s1 * rOut, -halfZ, c1 * rOut, s1 * rOut, halfZ)
            }
            return N64Mesh(v.toFloatArray())
        }
    }
}

/**
 * Stateful hierarchical OpenGL ES 2.0 3D drawing context with matrix stack,
 * procedural painted N64 bitmap textures, three-point Rareware warm-key/cool-fill lighting,
 * Fresnel rim, Blinn-Phong specular, atmospheric distance fog, and soft grounded contact shadows!
 */
class N64DrawCtx(val meshes: N64MeshLibrary) {
    private val textures = N64TextureBank()

    private var program = 0
    private var aPos = 0
    private var aNorm = 0
    private var aUv = 0
    private var uMvp = 0
    private var uModel = 0
    private var uBaseColor = 0
    private var uRimColor = 0
    private var uSpecStrength = 0
    private var uPatternMode = 0
    private var uTime = 0
    private var uCamPos = 0
    private var uTexture = 0
    private var uUvScale = 0
    private var uTexMix = 0
    private var uEmissive = 0
    private var uFogColor = 0
    private var uFogStart = 0
    private var uFogEnd = 0
    private var uFogStrength = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val stack = Array(24) { FloatArray(16) }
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
        uMvp = GLES20.glGetUniformLocation(program, "uMvpMatrix")
        uModel = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uBaseColor = GLES20.glGetUniformLocation(program, "uBaseColor")
        uRimColor = GLES20.glGetUniformLocation(program, "uRimColor")
        uSpecStrength = GLES20.glGetUniformLocation(program, "uSpecStrength")
        uPatternMode = GLES20.glGetUniformLocation(program, "uPatternMode")
        uTime = GLES20.glGetUniformLocation(program, "uTime")
        uCamPos = GLES20.glGetUniformLocation(program, "uCamPos")
        uTexture = GLES20.glGetUniformLocation(program, "uTexture")
        uUvScale = GLES20.glGetUniformLocation(program, "uUvScale")
        uTexMix = GLES20.glGetUniformLocation(program, "uTexMix")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogStart = GLES20.glGetUniformLocation(program, "uFogStart")
        uFogEnd = GLES20.glGetUniformLocation(program, "uFogEnd")
        uFogStrength = GLES20.glGetUniformLocation(program, "uFogStrength")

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

        Matrix.perspectiveM(projMatrix, 0, fovY, aspect.coerceAtLeast(0.25f), 0.2f, 95f)
        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, centerX, centerY, centerZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        stackTop = 0
        Matrix.setIdentityM(stack[0], 0)
        GLES20.glUniform1f(uTime, timeSec)
        GLES20.glUniform3f(uCamPos, eyeX, eyeY, eyeZ)
        GLES20.glUniform1i(uTexture, 0)
        setFog(fogColor, fogStart, fogEnd, N64VisualTuning.fogStrength)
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
     * Draw a soft grounded Banjo/Conker contact shadow disc on a floor plane (disables depth write
     * so overlapping transparent shadows never z-clip geometry!).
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
            rimColor = GlColor.DeepIndigo,
            specStrength = 0f,
            pattern = N64Pattern.SHADOW_BLOB,
            uvScale = 1f,
            emissive = 0f
        )
        pop()
        GLES20.glDepthMask(true)
    }

    /**
     * Draw a soft translucent Rareware N64 volumetric-style skylight sunbeam or neon cone!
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
            emissive = 0.75f
        )
        pop()
        GLES20.glDepthMask(true)
    }

    fun drawMesh(
        mesh: N64Mesh,
        color: GlColor,
        rimColor: GlColor = GlColor.Cyan,
        specStrength: Float = 0.45f,
        pattern: Int = N64Pattern.SOLID,
        uvScale: Float = defaultUvScaleFor(pattern),
        emissive: Float = 0f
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
        GLES20.glUniform1f(
            uTexMix,
            if (pattern == N64Pattern.SHADOW_BLOB) 1.0f
            else if (pattern == N64Pattern.SOLID) 0.0f
            else N64VisualTuning.textureVibrancy.coerceIn(0.15f, 1.0f)
        )
        GLES20.glUniform1f(uEmissive, emissive)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.getTextureId(pattern))

        val buf = mesh.buffer
        val stride = 32 // 8 floats * 4 bytes
        buf.position(0)
        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(3)
        GLES20.glEnableVertexAttribArray(aNorm)
        GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, buf)

        buf.position(6)
        GLES20.glEnableVertexAttribArray(aUv)
        GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, buf)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, mesh.vertexCount)
    }

    private fun defaultUvScaleFor(pattern: Int): Float = when (pattern) {
        N64Pattern.MALL_CARPET -> 3.5f
        N64Pattern.WOODGRAIN -> 2.4f
        N64Pattern.CHECKER_TILE -> 3.2f
        N64Pattern.BRICK_WALL -> 1.8f
        N64Pattern.STARFIELD -> 2.0f
        N64Pattern.VELVET_PLUSH -> 2.5f
        else -> 1.0f
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            varying vec2 vTexCoord;
            void main() {
                vec4 wp = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = wp.xyz;
                vWorldNorm = normalize(mat3(uModelMatrix) * aNormal);
                vTexCoord = aTexCoord;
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
            uniform float uUvScale;
            uniform float uTexMix;
            uniform float uEmissive;
            uniform vec3 uFogColor;
            uniform float uFogStart;
            uniform float uFogEnd;
            uniform float uFogStrength;
            varying vec3 vWorldPos;
            varying vec3 vWorldNorm;
            varying vec2 vTexCoord;

            void main() {
                // Fast-path soft radial contact shadow decal
                if (uPatternMode == 11) {
                    vec4 sh = texture2D(uTexture, vTexCoord);
                    float distS = length(uCamPos - vWorldPos);
                    float fogS = clamp((distS - uFogStart) / max(uFogEnd - uFogStart, 0.1), 0.0, 1.0) * uFogStrength;
                    gl_FragColor = vec4(sh.rgb, sh.a * uBaseColor.a * (1.0 - fogS * 0.75));
                    return;
                }

                vec3 n = normalize(vWorldNorm);
                vec3 v = normalize(uCamPos - vWorldPos);

                // World-planar UV projection for large floors so carpet/wood/tiles never stretch!
                vec2 uv = vTexCoord * uUvScale;
                if ((uPatternMode == 1 || uPatternMode == 2 || uPatternMode == 3) && abs(n.y) > 0.72) {
                    uv = vWorldPos.xz * (uUvScale * 0.16);
                } else if (uPatternMode == 10) {
                    uv = vTexCoord * uUvScale + vec2(uTime * 0.015, uTime * 0.008);
                }

                vec4 texSample = texture2D(uTexture, uv);
                vec3 col = mix(uBaseColor.rgb, uBaseColor.rgb * texSample.rgb * 1.18, uTexMix);

                // Extra animated N64 shimmer on CRT screens & brushed chrome/gold
                if (uPatternMode == 4) {
                    float scan = 0.88 + 0.12 * sin(vWorldPos.y * 44.0 + uTime * 9.0);
                    col = col * 1.28 * scan;
                } else if (uPatternMode == 5) {
                    float sheen = 0.5 + 0.5 * sin((n.x * 4.5 + n.y * 3.8) + uTime * 1.6);
                    col = mix(col * 0.90, col * 1.26 + vec3(0.14, 0.12, 0.08), sheen * 0.48);
                }

                // Banjo-Kazooie / Conker Three-Point Warm Sunset Key + Cool Sky Fill + Warm Ground Bounce!
                vec3 keyDir = normalize(vec3(0.46, 0.86, 0.54));
                vec3 fillDir = normalize(vec3(-0.68, 0.28, 0.46));
                vec3 bounceDir = normalize(vec3(0.0, -0.95, 0.30));

                // Half-Lambert soft wrap makes low-poly silhouettes feel plush and painted rather than harsh!
                float keyDiff = pow(max(dot(n, keyDir) * 0.58 + 0.42, 0.0), 1.35);
                float fillDiff = max(dot(n, fillDir), 0.0);
                float bounceDiff = max(dot(n, bounceDir), 0.0);

                vec3 hemiAmbient = mix(vec3(0.18, 0.11, 0.29), vec3(0.42, 0.36, 0.52), n.y * 0.5 + 0.5);
                vec3 lighting = hemiAmbient
                    + vec3(1.00, 0.93, 0.80) * keyDiff * 0.80
                    + vec3(0.38, 0.52, 0.88) * fillDiff * 0.32
                    + vec3(0.48, 0.32, 0.56) * bounceDiff * 0.24;

                // Crisp Blinn-Phong glossy specular + vibrant Rareware Fresnel rim
                vec3 halfVec = normalize(keyDir + v);
                float spec = pow(max(dot(n, halfVec), 0.0), 24.0) * uSpecStrength;
                float rim = pow(1.0 - max(dot(n, v), 0.0), 2.6) * 0.46;

                vec3 finalRgb = col * lighting + vec3(1.0, 0.96, 0.85) * spec + uRimColor * rim + col * uEmissive;
                if (uPatternMode == 4) {
                    finalRgb = col * (1.0 + uEmissive * 0.5) + uRimColor * rim * 0.55;
                }

                // Warm world-tinted N64 atmospheric distance fog!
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
 * Reusable real-time OpenGL ES 2.0 3D Compose Viewport.
 * Gracefully falls back to a styled gradient placeholder in Compose Preview or headless Robolectric JVM tests.
 */
@Composable
fun N64GlViewport(
    modifier: Modifier = Modifier,
    fallbackColor: Color = Color(0xFF140B2D),
    onRenderFrame: (ctx: N64DrawCtx, timeSec: Float, aspect: Float) -> Unit
) {
    val isHeadless = LocalInspectionMode.current ||
        Build.FINGERPRINT.contains("robolectric", ignoreCase = true) ||
        Build.PRODUCT.contains("robolectric", ignoreCase = true)

    if (isHeadless) {
        Box(
            modifier = modifier.background(
                Brush.verticalGradient(listOf(fallbackColor, Color(0xFF0A051A)))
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
                setEGLConfigChooser(8, 8, 8, 8, 16, 0)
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
