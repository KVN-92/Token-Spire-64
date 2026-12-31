package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.ArcadeCatalog
import com.example.model.ArcadeGameType
import com.example.model.EliteWarden
import com.example.model.GameTuningConfig
import com.example.model.NodeType
import com.example.model.OwnedRelic
import org.junit.Assert.assertEquals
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
    fun `app name and core roguelite map generation with 13 games and elite wardens work`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Token Spire", appName)

        // Verify all 13 classic + modern cabinets and 4 named Elite Wardens exist
        assertEquals(13, ArcadeGameType.entries.size)
        assertEquals(4, EliteWarden.entries.size)
        assertTrue("Expected modern redemption cabinets", ArcadeGameType.entries.count { it.isModernCabinet } >= 3)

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
    fun `uncapped relic synergies and AI Studio tuning diff export work`() {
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
        assertTrue(exportTxt.contains("[Bosses & Elites] eliteWardenSabotageInterval: 9.00 -> 6.50"))
        assertTrue(exportTxt.contains("[Visuals & Audio] fogStrength: 0.72 -> 0.45"))
        assertTrue(exportTxt.contains("[Visuals & Audio] textureVibrancy: 0.90 -> 0.98"))
        assertTrue(exportTxt.contains("[Visuals & Audio] particleIntensity: 1.00 -> 1.50"))
        assertTrue(exportTxt.contains("[Visuals & Audio] cameraShakeScale: 1.00 -> 1.35"))
        assertTrue(exportTxt.contains("=== FULL TUNING CONFIG JSON ==="))
    }
}
