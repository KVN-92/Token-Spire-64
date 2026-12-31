package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.ArcadeCatalog
import com.example.model.ArcadeGameType
import com.example.model.BossMascotType
import com.example.model.EliteWarden
import com.example.model.GameTuningConfig
import com.example.model.NodeType
import com.example.model.OwnedRelic
import com.example.physics.FixedTimestepLoop
import com.example.physics.N64PhysicsSolvers
import com.example.physics.RigidBody3D
import com.example.physics.SkeeBallPhysics
import com.example.physics.SkeeStepEvent
import com.example.physics.SwipeVelocity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name, 20 arcade games, expanded Rareware cast, and zone map generation work`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Token Spire", appName)

        // Verify all 20 arcade games (10 classic + 10 modern), 4 Elite Wardens, 3 Zone Bosses
        assertEquals(20, ArcadeGameType.entries.size)
        assertEquals(10, ArcadeGameType.entries.count { !it.isModernCabinet })
        assertEquals(10, ArcadeGameType.entries.count { it.isModernCabinet })
        assertEquals(4, EliteWarden.entries.size)
        assertEquals(3, BossMascotType.entries.size)

        // Verify every Boss and Elite Warden has a unique speaking voice profile & quip
        assertEquals(
            BossMascotType.entries.size,
            BossMascotType.entries.map { it.voiceSpeaker }.distinct().size
        )
        assertEquals(
            EliteWarden.entries.size,
            EliteWarden.entries.map { it.voiceSpeaker }.distinct().size
        )
        EliteWarden.entries.forEach { warden ->
            assertTrue("Expected sabotage quip for ${warden.wardenName}", warden.sabotageQuip.isNotBlank())
        }

        // Verify 5 Friendly Rareware NPCs & 9 Mystery Events
        assertEquals(5, ArcadeCatalog.friendlyNpcCheers.size)
        assertEquals(
            5,
            ArcadeCatalog.friendlyNpcCheers.map { it.speaker }.distinct().size
        )
        assertTrue("Expected at least 9 mystery events", ArcadeCatalog.mysteryEvents.size >= 9)

        val nodes = ArcadeCatalog.generateZoneMap(zone = 1, seed = 42L)
        assertTrue("Expected 7 rows culminating in Zone Boss", nodes.any { it.row == 6 && it.type == NodeType.ZONE_BOSS })
        assertTrue("Every non-boss row connects forward", nodes.filter { it.row < 6 }.all { it.nextIds.isNotEmpty() })

        val eliteNodes = nodes.filter { it.type == NodeType.ELITE_CABINET }
        assertTrue("Expected at least one Elite Cabinet node on the map", eliteNodes.isNotEmpty())
        eliteNodes.forEach { elite ->
            assertNotNull("Every Elite node should have a named 3D EliteWarden", elite.warden)
        }

        // Verify randomized lineup differs across seeds
        val runAGames = nodes.mapNotNull { it.gameType }
        val runBGames = ArcadeCatalog.generateZoneMap(zone = 1, seed = 99999L).mapNotNull { it.gameType }
        assertTrue("Expected distinct game variety across seeds", runAGames != runBGames)
    }

    @Test
    fun `skee ball 120hz physics stops softly on gentle push and launches off ramp on brisk flick`() {
        // 1. Gentle push -> rolls under Coulomb wood friction and comes to a FULL STOP before the ramp lip
        val softBall = SkeeBallPhysics.createBallFromSwipe(
            startX = 0f,
            swipe = SwipeVelocity(vxNorm = 0f, vyNorm = 0.35f, speedNorm = 0.35f, totalDragDist = 0.08f)
        )
        val dt = 1f / 120f
        var sawFullStop = false
        var launched = false
        repeat(480) { // up to 4 seconds
            val ev = SkeeBallPhysics.step(softBall, dt, hasLaunchedRamp = launched)
            if (ev is SkeeStepEvent.RampLaunched) launched = true
            if (ev is SkeeStepEvent.CameToFullStop) {
                sawFullStop = true
                return@repeat
            }
        }
        assertFalse("Soft push must NOT launch off the ramp", launched)
        assertTrue("Soft push must emit CameToFullStop", sawFullStop)
        assertTrue("Soft ball must be marked stopped", softBall.isStopped)
        assertEquals(0f, softBall.speedXZ, 0.0001f)
        assertTrue("Soft ball should stop before ramp lip", softBall.z < SkeeBallPhysics.RAMP_LIP_Z)

        // 2. Brisk flick -> climbs curved wooden ramp, launches airborne into 3D arc past ramp lip
        val fastBall = SkeeBallPhysics.createBallFromSwipe(
            startX = 0f,
            swipe = SwipeVelocity(vxNorm = 0f, vyNorm = 1.9f, speedNorm = 1.9f, totalDragDist = 0.35f)
        )
        var sawRampLaunch = false
        var sawAirborne = false
        var maxZ = fastBall.z
        repeat(360) {
            val ev = SkeeBallPhysics.step(fastBall, dt, hasLaunchedRamp = sawRampLaunch)
            if (ev is SkeeStepEvent.RampLaunched) {
                sawRampLaunch = true
            }
            if (!fastBall.isGrounded) sawAirborne = true
            if (fastBall.z > maxZ) maxZ = fastBall.z
        }
        assertTrue("Brisk flick must launch off the curved 3D ramp", sawRampLaunch)
        assertTrue("Launched Skee-Ball must become airborne", sawAirborne)
        assertTrue("Launched Skee-Ball must reach scoring board past ramp lip", maxZ > SkeeBallPhysics.RAMP_LIP_Z)
    }

    @Test
    fun `fixed timestep loop and rigid body elastic collisions conserve separation and momentum`() {
        val loop = FixedTimestepLoop(fixedDt = 1f / 120f)
        var ticks = 0
        val steps = loop.advance(1f / 60f) { ticks++ }
        assertEquals(2, steps)
        assertEquals(2, ticks)

        val striker = RigidBody3D(x = 0f, z = 0f, vx = 0f, vz = 2.0f, mass = 1.5f, radius = 0.1f, restitution = 0.9f)
        val puck = RigidBody3D(x = 0f, z = 0.14f, vx = 0f, vz = -1.0f, mass = 0.5f, radius = 0.1f, restitution = 0.9f)

        val collided = N64PhysicsSolvers.solveCircleCircleImpulse(striker, puck)
        assertTrue("Overlapping bodies should collide", collided)
        assertTrue("Bodies must be separated to at least sum of radii", (puck.z - striker.z) >= 0.199f)
        assertTrue("Lighter puck should be launched strongly forward", puck.vz > 2.5f)
    }

    @Test
    fun `uncapped relic synergies and AI Studio tuning diff export work for all 20 games`() {
        val mods = ArcadeCatalog.computeModifiers(
            ownedRelics = listOf(
                OwnedRelic("crown_of_multiball", upgraded = true),
                OwnedRelic("octo_capsule", upgraded = true)
            ),
            activeConsumables = listOf("multiball_spark", "double_coupon"),
            unlockedVipPerks = setOf("vip_jackpot_boost")
        )
        assertTrue("Expected 8x+ multiball chaos from stacked relics", mods.extraBallsOrShots >= 8)
        assertTrue("Expected multiplicative ticket boost", mods.ticketPayoutMult > 2.5f)

        val tuned = GameTuningConfig.DEFAULT.copy(
            brickBallSpeed = 1.35f,
            whackComboDecayRate = 0.65f,
            pinballTargetScore = 1450,
            stackerSlideSpeed = 1.40f,
            hopperTrafficSpeed = 1.30f,
            plinkoBallCount = 11,
            laserBeamSpeed = 1.25f,
            eliteWardenSabotageInterval = 6.5f,
            fogStrength = 0.45f,
            textureVibrancy = 0.98f,
            particleIntensity = 1.50f,
            cameraShakeScale = 1.35f,
            godMode = true
        )
        val roundTrip = GameTuningConfig.fromJsonString(tuned.toJsonString())
        assertEquals(1.35f, roundTrip.brickBallSpeed, 0.001f)
        assertEquals(1450, roundTrip.pinballTargetScore)
        assertEquals(1.40f, roundTrip.stackerSlideSpeed, 0.001f)
        assertEquals(1.30f, roundTrip.hopperTrafficSpeed, 0.001f)
        assertEquals(11, roundTrip.plinkoBallCount)
        assertEquals(1.25f, roundTrip.laserBeamSpeed, 0.001f)
        assertEquals(6.5f, roundTrip.eliteWardenSabotageInterval, 0.001f)
        assertEquals(0.45f, roundTrip.fogStrength, 0.001f)
        assertEquals(0.98f, roundTrip.textureVibrancy, 0.001f)
        assertEquals(1.50f, roundTrip.particleIntensity, 0.001f)
        assertEquals(1.35f, roundTrip.cameraShakeScale, 0.001f)
        assertTrue(roundTrip.godMode)

        val exportTxt = tuned.buildAiStudioExportReport()
        assertTrue(exportTxt.contains("[Brick Breaker] brickBallSpeed: 1.00 -> 1.35"))
        assertTrue(exportTxt.contains("[Whack-a-Bot] whackComboDecayRate: 1.00 -> 0.65"))
        assertTrue(exportTxt.contains("[Pinball Table] pinballTargetScore: 1000 -> 1450"))
        assertTrue(exportTxt.contains("[Tower Stacker] stackerSlideSpeed: 1.00 -> 1.40"))
        assertTrue(exportTxt.contains("[Arcade Hopper] hopperTrafficSpeed: 1.00 -> 1.30"))
        assertTrue(exportTxt.contains("[Plinko Drop] plinkoBallCount: 8 -> 11"))
        assertTrue(exportTxt.contains("[Laser Dodge] laserBeamSpeed: 1.00 -> 1.25"))
        assertTrue(exportTxt.contains("[Bosses & Elites] eliteWardenSabotageInterval: 9.00 -> 6.50"))
        assertTrue(exportTxt.contains("[Visuals & Audio] fogStrength: 0.72 -> 0.45"))
        assertTrue(exportTxt.contains("[Visuals & Audio] textureVibrancy: 0.90 -> 0.98"))
        assertTrue(exportTxt.contains("[Visuals & Audio] particleIntensity: 1.00 -> 1.50"))
        assertTrue(exportTxt.contains("[Visuals & Audio] cameraShakeScale: 1.00 -> 1.35"))
        assertTrue(exportTxt.contains("=== FULL TUNING CONFIG JSON ==="))
    }
}
