package com.example.physics

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Unified 120Hz Fixed-Timestep 3D Rigid-Body Physics Engine for Token Spire's arcade mini-games.
 * Pure Kotlin (zero Android dependencies) for deterministic simulation across 60Hz/90Hz/120Hz displays
 * and direct JVM unit testing.
 */
data class RigidBody3D(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var rotX: Float = 0f,
    var rotY: Float = 0f,
    var rotZ: Float = 0f,
    var angVx: Float = 0f,
    var angVy: Float = 0f,
    var angVz: Float = 0f,
    var mass: Float = 1.0f,
    var radius: Float = 0.045f,
    var restitution: Float = 0.62f,
    var kineticFriction: Float = 0.38f,
    var linearDrag: Float = 0.12f,
    var isGrounded: Boolean = true,
    var isStopped: Boolean = false
) {
    val speedXZ: Float get() = hypot(vx, vz)
    val speed3D: Float get() = sqrt(vx * vx + vy * vy + vz * vz)
}

/**
 * Fixed-timestep accumulator ensuring identical physics behavior on 60Hz, 90Hz, and 120Hz screens.
 */
class FixedTimestepLoop(
    val fixedDt: Float = 1f / 120f,
    private val maxSubSteps: Int = 8
) {
    private var accumulator: Float = 0f

    fun reset() {
        accumulator = 0f
    }

    fun advance(frameDtSec: Float, onStep: (dt: Float) -> Unit): Int {
        accumulator += frameDtSec.coerceIn(0f, 0.055f)
        var steps = 0
        while (accumulator >= fixedDt && steps < maxSubSteps) {
            onStep(fixedDt)
            accumulator -= fixedDt
            steps++
        }
        return steps
    }
}

/**
 * Rolling-window touch/pointer velocity tracker (measures the final ~95ms of a player's swipe)
 * so gentle pushes feel genuinely gentle and snappy flicks launch with crisp momentum!
 */
data class SwipeVelocity(
    val vxNorm: Float,      // normalized arena widths / sec (+right)
    val vyNorm: Float,      // normalized arena heights / sec (+upward flick!)
    val speedNorm: Float,
    val totalDragDist: Float
)

class SwipeVelocityTracker(private val windowMs: Long = 95L) {
    private data class Sample(val x: Float, val y: Float, val timeMs: Long)
    private val samples = ArrayDeque<Sample>(16)
    private var startX = 0f
    private var startY = 0f

    fun begin(xPx: Float, yPx: Float, timeMs: Long) {
        samples.clear()
        startX = xPx
        startY = yPx
        samples.addLast(Sample(xPx, yPx, timeMs))
    }

    fun addSample(xPx: Float, yPx: Float, timeMs: Long) {
        samples.addLast(Sample(xPx, yPx, timeMs))
        while (samples.size > 2 && timeMs - samples.first().timeMs > windowMs) {
            samples.removeFirst()
        }
    }

    fun computeVelocity(arenaWidthPx: Float, arenaHeightPx: Float, nowMs: Long): SwipeVelocity {
        val w = arenaWidthPx.coerceAtLeast(1f)
        val h = arenaHeightPx.coerceAtLeast(1f)
        if (samples.size < 2) return SwipeVelocity(0f, 0f, 0f, 0f)

        val latest = samples.last()
        // If the user paused their finger before lifting (>130ms idle), velocity decays cleanly to near zero!
        val idleMs = (nowMs - latest.timeMs).coerceAtLeast(0L)
        val idleDecay = (1f - idleMs / 160f).coerceIn(0.05f, 1f)

        val oldest = samples.first()
        val dtSec = ((latest.timeMs - oldest.timeMs).coerceAtLeast(12L)) / 1000f
        val vx = ((latest.x - oldest.x) / w) / dtSec * idleDecay
        // Screen Y goes down, so upward throw is (oldest.y - latest.y)
        val vyUp = ((oldest.y - latest.y) / h) / dtSec * idleDecay
        val dragDist = hypot((latest.x - startX) / w, (startY - latest.y) / h)
        return SwipeVelocity(
            vxNorm = vx,
            vyNorm = vyUp,
            speedNorm = hypot(vx, vyUp),
            totalDragDist = dragDist
        )
    }
}

/**
 * Skee-Ball 3D Pocket specification on the sloped wooden target board (normalized alley space:
 * x in [-0.46..+0.46], z from 0.0 throw line -> 1.0 back wall).
 */
data class SkeePocketSpec(
    val x: Float,
    val z: Float,
    val innerRadius: Float,
    val rimRadius: Float,
    val points: Int,
    val isGolden: Boolean = false
)

sealed class SkeeStepEvent {
    data object None : SkeeStepEvent()
    data class RimBounce(val intensity: Float) : SkeeStepEvent()
    data class RailBounce(val intensity: Float) : SkeeStepEvent()
    data object RampLaunched : SkeeStepEvent()
    data class PocketScored(val pocket: SkeePocketSpec) : SkeeStepEvent()
    data object CameToFullStop : SkeeStepEvent()
}

/**
 * Authentic 3D Skee-Ball Alley Physics Solver:
 * - Soft push: rolls smoothly along honey-oak alley under Coulomb wood friction and comes to a COMPLETE STOP!
 * - Medium push: climbs partway up the curved wooden ramp, stalls under gravity, rolls back and stops!
 * - Crisp flick: climbs the curved 3D wooden ramp (z = 0.50..0.64), launches into a parabolic 3D flight arc,
 *   lands on the sloped target board, bounces off raised 3D pocket rims (allowing bounce-ins & rim-outs!),
 *   and sinks cleanly into scoring pockets!
 */
object SkeeBallPhysics {
    const val ALLEY_HALF_WIDTH = 0.44f
    const val RAMP_START_Z = 0.50f
    const val RAMP_LIP_Z = 0.64f
    const val BOARD_BACK_Z = 0.98f
    const val RAMP_PEAK_Y = 0.135f
    const val GRAVITY_Y = 2.65f
    const val WOOD_FRICTION_DECEL = 0.58f   // Coulomb kinetic friction decel on flat wood (units/s^2)
    const val STOP_SPEED_THRESHOLD = 0.028f // Clean static-friction full stop threshold!

    val defaultPockets: List<SkeePocketSpec> = listOf(
        SkeePocketSpec(x = 0.0f, z = 0.72f, innerRadius = 0.095f, rimRadius = 0.128f, points = 10),
        SkeePocketSpec(x = 0.0f, z = 0.80f, innerRadius = 0.080f, rimRadius = 0.112f, points = 20),
        SkeePocketSpec(x = 0.0f, z = 0.875f, innerRadius = 0.068f, rimRadius = 0.098f, points = 30),
        SkeePocketSpec(x = 0.0f, z = 0.935f, innerRadius = 0.056f, rimRadius = 0.084f, points = 50),
        SkeePocketSpec(x = -0.255f, z = 0.935f, innerRadius = 0.052f, rimRadius = 0.078f, points = 100, isGolden = true),
        SkeePocketSpec(x = 0.255f, z = 0.935f, innerRadius = 0.052f, rimRadius = 0.078f, points = 100, isGolden = true)
    )

    /**
     * Smooth curved wooden ramp height y(z) for z in [RAMP_START_Z, RAMP_LIP_Z].
     */
    fun rampHeightAt(z: Float): Float {
        if (z <= RAMP_START_Z) return 0f
        if (z >= RAMP_LIP_Z) return RAMP_PEAK_Y
        val t = (z - RAMP_START_Z) / (RAMP_LIP_Z - RAMP_START_Z)
        return RAMP_PEAK_Y * t * t
    }

    /**
     * Slope dy/dz of the curved ramp at position z.
     */
    fun rampSlopeAt(z: Float): Float {
        if (z <= RAMP_START_Z || z >= RAMP_LIP_Z) return 0f
        val len = RAMP_LIP_Z - RAMP_START_Z
        val t = (z - RAMP_START_Z) / len
        return (2f * RAMP_PEAK_Y * t) / len
    }

    /**
     * Sloped wooden scoring deck floor height behind the ramp lip (z > RAMP_LIP_Z).
     */
    fun scoringBoardHeightAt(z: Float): Float {
        if (z <= RAMP_LIP_Z) return 0f
        val t = ((z - RAMP_LIP_Z) / (BOARD_BACK_Z - RAMP_LIP_Z)).coerceIn(0f, 1f)
        return 0.02f + t * 0.14f
    }

    /**
     * Converts a player's measured swipe velocity into a realistic initial 3D ball launch velocity!
     * Notice: NO forced huge minimum velocity — soft pushes stay genuinely soft and roll to a full stop!
     */
    fun createBallFromSwipe(
        startX: Float,
        swipe: SwipeVelocity,
        powerScale: Float = 1.0f
    ): RigidBody3D {
        // Gentle nudge -> vz around 0.22..0.50 (stops gracefully on lane!)
        // Crisp flick -> vz around 0.85..1.48 (climbs ramp, arcs cleanly into 30/50/100 pockets!)
        val rawUp = swipe.vyNorm.coerceAtLeast(0f)
        val vz = (rawUp * 0.62f * powerScale).coerceIn(0.08f, 1.65f)
        val vx = (swipe.vxNorm * 0.30f * powerScale).coerceIn(-0.62f, 0.62f)
        return RigidBody3D(
            x = startX.coerceIn(-0.34f, 0.34f),
            y = 0f,
            z = 0.08f,
            vx = vx,
            vy = 0f,
            vz = vz,
            radius = 0.044f,
            restitution = 0.56f,
            kineticFriction = WOOD_FRICTION_DECEL,
            linearDrag = 0.10f,
            isGrounded = true,
            isStopped = false
        )
    }

    /**
     * Steps the Skee-Ball by one fixed 1/120s physics tick!
     */
    fun step(
        ball: RigidBody3D,
        dt: Float,
        pockets: List<SkeePocketSpec> = defaultPockets,
        targetScale: Float = 1.0f,
        hasLaunchedRamp: Boolean
    ): SkeeStepEvent {
        if (ball.isStopped) return SkeeStepEvent.None
        var event: SkeeStepEvent = SkeeStepEvent.None

        // 1. Apply forces depending on whether ball is on wood lane/ramp, airborne, or on scoring deck
        if (ball.isGrounded && !hasLaunchedRamp && ball.z <= RAMP_LIP_Z) {
            // Flat lane + curved wooden ramp!
            val slope = rampSlopeAt(ball.z)
            if (slope > 0.001f) {
                // Gravity pulling ball back down the ramp curve
                val slopeAngleSin = slope / sqrt(1f + slope * slope)
                ball.vz -= GRAVITY_Y * slopeAngleSin * 0.52f * dt
            }

            // True Coulomb kinetic wood rolling friction opposing motion
            val speed = ball.speedXZ
            if (speed > 0.0001f) {
                val frictionDecel = (ball.kineticFriction + ball.linearDrag * speed) * dt
                val newSpeed = (speed - frictionDecel).coerceAtLeast(0f)
                val ratio = newSpeed / speed
                ball.vx *= ratio
                ball.vz *= ratio
            }

            ball.x += ball.vx * dt
            ball.z += ball.vz * dt
            ball.y = rampHeightAt(ball.z)

            // Visible 3D rolling spin proportional to distance rolled!
            ball.rotX -= (ball.vz * dt / ball.radius) * 57.2958f
            ball.rotZ += (ball.vx * dt / ball.radius) * 57.2958f

            // Did ball launch off the lip of the curved ramp?!
            if (ball.z >= RAMP_LIP_Z && ball.vz > 0.14f) {
                val lipSlope = rampSlopeAt(RAMP_LIP_Z - 0.005f)
                ball.isGrounded = false
                ball.vy = (ball.vz * lipSlope * 0.72f).coerceIn(0.45f, 1.45f)
                ball.vz *= 0.78f // forward energy converts into upward arc
                return SkeeStepEvent.RampLaunched
            }

            // Static friction full-stop check (not rolling backward on steep ramp)
            if (ball.z <= RAMP_START_Z + 0.02f && ball.speedXZ < STOP_SPEED_THRESHOLD) {
                ball.vx = 0f
                ball.vy = 0f
                ball.vz = 0f
                ball.isStopped = true
                return SkeeStepEvent.CameToFullStop
            }
            // If ball rolled backward off the start of the lane, stop gently at return lip
            if (ball.z < 0.03f && ball.vz < 0f) {
                ball.z = 0.03f
                ball.vx = 0f
                ball.vz = 0f
                ball.isStopped = true
                return SkeeStepEvent.CameToFullStop
            }
        } else {
            // 2. Airborne 3D flight or bouncing/rolling on the sloped scoring target board!
            ball.vy -= GRAVITY_Y * dt
            val airDragFactor = (1f - ball.linearDrag * 0.45f * dt).coerceIn(0.9f, 1f)
            ball.vx *= airDragFactor
            ball.vz *= airDragFactor

            ball.x += ball.vx * dt
            ball.y += ball.vy * dt
            ball.z += ball.vz * dt

            ball.rotX -= (ball.vz * dt / ball.radius) * 52f
            ball.rotZ += (ball.vx * dt / ball.radius) * 52f

            val floorY = if (ball.z > RAMP_LIP_Z) scoringBoardHeightAt(ball.z) else rampHeightAt(ball.z)

            // Check 3D pocket captures & raised wooden/brass rim bounces when near scoring deck height!
            if (ball.z > RAMP_LIP_Z + 0.01f && ball.y <= floorY + 0.055f) {
                for (pocket in pockets) {
                    val innerR = pocket.innerRadius * targetScale
                    val rimR = pocket.rimRadius * targetScale
                    val dx = ball.x - pocket.x
                    val dz = ball.z - pocket.z
                    val dist = hypot(dx, dz)

                    // Clean capture inside pocket opening (if descending or gently rolling in!)
                    if (dist < innerR && ball.vy <= 0.35f) {
                        ball.x = pocket.x
                        ball.z = pocket.z
                        ball.y = floorY - 0.03f
                        ball.vx = 0f
                        ball.vy = 0f
                        ball.vz = 0f
                        ball.isStopped = true
                        return SkeeStepEvent.PocketScored(pocket)
                    }

                    // Raised 3D pocket rim collision! Can cause dramatic rim-outs OR rim-in hops!
                    if (dist in innerR..rimR && ball.y <= floorY + 0.042f) {
                        val nx = if (dist > 0.0001f) dx / dist else 0f
                        val nz = if (dist > 0.0001f) dz / dist else 1f
                        val radialVel = ball.vx * nx + ball.vz * nz
                        // Reflect slightly off the raised lip and give a crisp miniature vertical hop!
                        val bounceStrength = max(abs(radialVel) * 0.68f, 0.14f)
                        // Slight inward/outward split depending on whether ball hit inner lip or outer lip
                        val midRim = (innerR + rimR) * 0.5f
                        val sign = if (dist < midRim) -0.45f else 1.0f
                        ball.vx += nx * bounceStrength * sign
                        ball.vz += nz * bounceStrength * sign
                        ball.vy = max(abs(ball.vy) * 0.42f, 0.24f)
                        ball.y = floorY + 0.044f
                        event = SkeeStepEvent.RimBounce(bounceStrength)
                    }
                }
            }

            // Bounce/settle onto sloped wooden scoring deck
            if (ball.y < floorY) {
                ball.y = floorY
                if (abs(ball.vy) > 0.16f) {
                    ball.vy = -ball.vy * 0.36f
                    ball.vx *= 0.86f
                    ball.vz *= 0.86f
                } else {
                    ball.vy = 0f
                    // Rolling friction on scoring board + gentle downward slope gravity toward player
                    ball.vz -= 0.36f * dt
                    val sp = ball.speedXZ
                    if (sp > 0.0001f) {
                        val decel = 0.68f * dt
                        val ns = (sp - decel).coerceAtLeast(0f)
                        ball.vx *= ns / sp
                        ball.vz *= ns / sp
                    }
                    if (ball.speedXZ < STOP_SPEED_THRESHOLD && ball.z > RAMP_LIP_Z) {
                        ball.vx = 0f
                        ball.vy = 0f
                        ball.vz = 0f
                        ball.isStopped = true
                        return SkeeStepEvent.CameToFullStop
                    }
                }
            }
        }

        // 3. Wooden side rails & cushioned back wall collisions
        val maxX = ALLEY_HALF_WIDTH - ball.radius
        if (ball.x < -maxX) {
            ball.x = -maxX
            val impact = abs(ball.vx)
            ball.vx = impact * 0.58f
            if (impact > 0.08f && event == SkeeStepEvent.None) event = SkeeStepEvent.RailBounce(impact)
        } else if (ball.x > maxX) {
            ball.x = maxX
            val impact = abs(ball.vx)
            ball.vx = -impact * 0.58f
            if (impact > 0.08f && event == SkeeStepEvent.None) event = SkeeStepEvent.RailBounce(impact)
        }

        if (ball.z > BOARD_BACK_Z - ball.radius) {
            ball.z = BOARD_BACK_Z - ball.radius
            val impact = abs(ball.vz)
            ball.vz = -impact * 0.40f
            if (impact > 0.08f && event == SkeeStepEvent.None) event = SkeeStepEvent.RailBounce(impact)
        }

        return event
    }
}

/**
 * Shared 2D/3D Rigid-Body Collision & Motion Solvers used across Pinball, Air Hockey,
 * Basketball Hoops, Brick Breaker, Coin Pusher, Claw Machine, Plinko, Ring Toss, Fruit Slice, and Fishing!
 */
object N64PhysicsSolvers {

    /**
     * Exact elastic circle-circle / sphere-sphere impulse collision in the XZ plane
     * with momentum conservation and overlap separation (Air Hockey, Coin Pusher, Plinko pucks!).
     */
    fun solveCircleCircleImpulse(
        a: RigidBody3D,
        b: RigidBody3D,
        restitution: Float = min(a.restitution, b.restitution)
    ): Boolean {
        val dx = b.x - a.x
        val dz = b.z - a.z
        val minDist = a.radius + b.radius
        val distSq = dx * dx + dz * dz
        if (distSq >= minDist * minDist) return false

        val dist = sqrt(distSq).coerceAtLeast(1e-5f)
        val nx = dx / dist
        val nz = dz / dist

        // Positional overlap separation weighted by inverse mass
        val invMa = if (a.mass > 0f) 1f / a.mass else 0f
        val invMb = if (b.mass > 0f) 1f / b.mass else 0f
        val invSum = invMa + invMb
        if (invSum <= 0f) return false

        val overlap = minDist - dist
        a.x -= nx * overlap * (invMa / invSum)
        a.z -= nz * overlap * (invMa / invSum)
        b.x += nx * overlap * (invMb / invSum)
        b.z += nz * overlap * (invMb / invSum)

        val rvx = b.vx - a.vx
        val rvz = b.vz - a.vz
        val velAlongNormal = rvx * nx + rvz * nz
        if (velAlongNormal > 0f) return true // already separating

        val j = -(1f + restitution.coerceIn(0f, 1.35f)) * velAlongNormal / invSum
        a.vx -= j * invMa * nx
        a.vz -= j * invMa * nz
        b.vx += j * invMb * nx
        b.vz += j * invMb * nz
        return true
    }

    /**
     * Elastic collision against an immovable circular pin/bumper (Pinball bumpers & Plinko pegs!).
     */
    fun solveCircleStaticPinImpulse(
        ball: RigidBody3D,
        pinX: Float,
        pinZ: Float,
        pinRadius: Float,
        restitution: Float = 0.82f,
        kickBoost: Float = 0f
    ): Boolean {
        val dx = ball.x - pinX
        val dz = ball.z - pinZ
        val minDist = ball.radius + pinRadius
        val distSq = dx * dx + dz * dz
        if (distSq >= minDist * minDist) return false

        val dist = sqrt(distSq).coerceAtLeast(1e-5f)
        val nx = dx / dist
        val nz = dz / dist
        ball.x = pinX + nx * minDist
        ball.z = pinZ + nz * minDist

        val vn = ball.vx * nx + ball.vz * nz
        if (vn < 0f) {
            ball.vx -= (1f + restitution) * vn * nx
            ball.vz -= (1f + restitution) * vn * nz
        }
        if (kickBoost > 0f) {
            ball.vx += nx * kickBoost
            ball.vz += nz * kickBoost
        }
        return true
    }

    /**
     * Swept circle-vs-line-segment impulse solver with moving segment surface velocity
     * (Pinball rotating flippers & slanting bumpers!).
     */
    fun solveCircleSegmentImpulse(
        ball: RigidBody3D,
        ax: Float, az: Float,
        bx: Float, bz: Float,
        segVelX: Float = 0f,
        segVelZ: Float = 0f,
        thickness: Float = 0.02f,
        restitution: Float = 0.85f
    ): Boolean {
        val abx = bx - ax
        val abz = bz - az
        val abLenSq = (abx * abx + abz * abz).coerceAtLeast(1e-6f)
        val t = (((ball.x - ax) * abx + (ball.z - az) * abz) / abLenSq).coerceIn(0f, 1f)
        val closestX = ax + abx * t
        val closestZ = az + abz * t

        val dx = ball.x - closestX
        val dz = ball.z - closestZ
        val minDist = ball.radius + thickness
        val distSq = dx * dx + dz * dz
        if (distSq >= minDist * minDist) return false

        val dist = sqrt(distSq).coerceAtLeast(1e-5f)
        val nx = dx / dist
        val nz = dz / dist
        ball.x = closestX + nx * minDist
        ball.z = closestZ + nz * minDist

        val rvx = ball.vx - segVelX
        val rvz = ball.vz - segVelZ
        val vn = rvx * nx + rvz * nz
        if (vn < 0f) {
            ball.vx -= (1f + restitution) * vn * nx
            ball.vz -= (1f + restitution) * vn * nz
        }
        return true
    }

    /**
     * Sphere-vs-AABB elastic impulse collision (Brick Breaker monster bricks & Coin Pusher walls!).
     */
    fun solveSphereAabbImpulse(
        ball: RigidBody3D,
        minX: Float, maxX: Float,
        minZ: Float, maxZ: Float,
        restitution: Float = 1.0f
    ): Boolean {
        val closestX = ball.x.coerceIn(minX, maxX)
        val closestZ = ball.z.coerceIn(minZ, maxZ)
        val dx = ball.x - closestX
        val dz = ball.z - closestZ
        val distSq = dx * dx + dz * dz
        if (distSq >= ball.radius * ball.radius) return false

        val dist = sqrt(distSq)
        val nx: Float
        val nz: Float
        if (dist > 1e-5f) {
            nx = dx / dist
            nz = dz / dist
            ball.x = closestX + nx * ball.radius
            ball.z = closestZ + nz * ball.radius
        } else {
            // Center inside AABB: push out along nearest axis
            val penLeft = abs(ball.x - minX)
            val penRight = abs(maxX - ball.x)
            val penTop = abs(ball.z - minZ)
            val penBot = abs(maxZ - ball.z)
            val m = min(min(penLeft, penRight), min(penTop, penBot))
            when (m) {
                penLeft -> { nx = -1f; nz = 0f; ball.x = minX - ball.radius }
                penRight -> { nx = 1f; nz = 0f; ball.x = maxX + ball.radius }
                penTop -> { nx = 0f; nz = -1f; ball.z = minZ - ball.radius }
                else -> { nx = 0f; nz = 1f; ball.z = maxZ + ball.radius }
            }
        }
        val vn = ball.vx * nx + ball.vz * nz
        if (vn < 0f) {
            ball.vx -= (1f + restitution) * vn * nx
            ball.vz -= (1f + restitution) * vn * nz
        }
        return true
    }

    /**
     * Damped angular pendulum step for Claw Machine cable sway & hanging lanterns!
     */
    fun stepDampedPendulum(
        angleRad: Float,
        angularVel: Float,
        carriageAccelX: Float,
        length: Float = 1.0f,
        gravity: Float = 9.8f,
        damping: Float = 1.85f,
        dt: Float
    ): Pair<Float, Float> {
        val alpha = -(gravity / length) * sin(angleRad) - (carriageAccelX / length) * cos(angleRad) - damping * angularVel
        val nextVel = angularVel + alpha * dt
        val nextAngle = (angleRad + nextVel * dt).coerceIn(-0.68f, 0.68f)
        return nextAngle to nextVel
    }

    /**
     * 3D Parabolic projectile integration with gravity, air drag, and 3D tumble spin
     * (Basketball Hoops, Carnival Ring-Toss, Juicy Fruit-Slice, Tower Stacker sheared blocks!).
     */
    fun stepParabolicProjectile(body: RigidBody3D, gravityY: Float, airDrag: Float, dt: Float) {
        body.vy -= gravityY * dt
        val drag = (1f - airDrag * dt).coerceIn(0.85f, 1f)
        body.vx *= drag
        body.vy *= drag
        body.vz *= drag
        body.x += body.vx * dt
        body.y += body.vy * dt
        body.z += body.vz * dt
        body.rotX += body.angVx * dt
        body.rotY += body.angVy * dt
        body.rotZ += body.angVz * dt
    }

    /**
     * Dynamic fishing-line reel tension physics solver for Reel-Em-In Fishing 64!
     */
    fun stepReelTension(
        currentTension: Float,
        fishPullForce: Float,
        isReeling: Boolean,
        dt: Float
    ): Float {
        val delta = if (isReeling) {
            (0.46f + fishPullForce * 0.58f) * dt
        } else {
            (-0.56f + fishPullForce * 0.14f) * dt
        }
        return (currentTension + delta).coerceIn(0f, 1f)
    }
}
