package com.example.model

import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Centralized, live-editable configuration for every arcade mini-game, boss, economy price,
 * CRT visual shader, voice pitch, and debug cheat toggle.
 * Supports deterministic JSON persistence and AI Studio diff-report generation.
 */
data class GameTuningConfig(
    // Global & Economy
    val globalGameSpeed: Float = 1.0f,
    val startingQuarters: Int = 5,
    val startingTickets: Int = 75,
    val baseTicketReward: Int = 45,
    val silverMultiplier: Float = 1.35f,
    val goldMultiplier: Float = 1.75f,
    val jackpotMultiplier: Float = 2.50f,
    val shopRelicBaseCost: Int = 90,
    val shopConsumableCost: Int = 45,
    val shopQuarterCost: Int = 65,
    val shopGachaCost: Int = 60,
    val shopRerollBaseCost: Int = 25,
    val pawnRefundRatio: Float = 0.55f,

    // 1. Brick Breaker
    val brickTargetScore: Int = 900,
    val brickRoundSeconds: Float = 42f,
    val brickStartingBalls: Int = 3,
    val brickBallSpeed: Float = 1.0f,
    val brickPaddleWidth: Float = 0.24f,
    val brickTntRadius: Float = 1.0f,
    val brickPinataChance: Float = 0.16f,
    val brickTicketDropChance: Float = 0.25f,

    // 2. Whack-a-Bot Reflex Grid
    val whackTargetScore: Int = 850,
    val whackRoundSeconds: Float = 35f,
    val whackPopupDuration: Float = 1.25f,
    val whackSpawnInterval: Float = 0.52f,
    val whackBombRatio: Float = 0.18f,
    val whackArmoredRatio: Float = 0.24f,
    val whackComboDecayRate: Float = 1.0f,

    // 3. Space Invader Shooter
    val spaceTargetScore: Int = 1000,
    val spaceRoundSeconds: Float = 38f,
    val spaceAlienSpeed: Float = 1.0f,
    val spaceAutoFireRate: Float = 1.0f,
    val spaceSpecialChargeRate: Float = 1.0f,
    val spaceEnemyFireRate: Float = 1.0f,

    // 4. Skee-Ball Target Roll
    val skeeTargetScore: Int = 950,
    val skeeBallCount: Int = 7,
    val skeeSwipePowerScale: Float = 1.0f,
    val skeeSpinCurveScale: Float = 1.0f,
    val skeeRingRadiusScale: Float = 1.0f,

    // 5. Claw Machine Prize Grab
    val clawTargetScore: Int = 800,
    val clawRoundSeconds: Float = 40f,
    val clawSwayAmplitude: Float = 1.0f,
    val clawBaseGripStrength: Float = 0.78f,
    val clawDropSpeed: Float = 1.0f,

    // 6. Rhythm Beat Tapper
    val rhythmTargetScore: Int = 950,
    val rhythmRoundSeconds: Float = 36f,
    val rhythmNoteSpeed: Float = 1.0f,
    val rhythmSpawnBpm: Float = 118f,
    val rhythmPerfectWindow: Float = 0.09f,
    val rhythmGoodWindow: Float = 0.17f,

    // 7. 3D Pinball Table
    val pinballTargetScore: Int = 1000,
    val pinballRoundSeconds: Float = 44f,
    val pinballGravityScale: Float = 1.0f,
    val pinballBumperBounce: Float = 1.0f,

    // 8. 3D Shooting Gallery
    val galleryTargetScore: Int = 950,
    val galleryRoundSeconds: Float = 38f,
    val galleryTrackSpeed: Float = 1.0f,
    val galleryArmoredChance: Float = 0.25f,

    // 9. 3D Neon Air Hockey
    val hockeyTargetScore: Int = 900,
    val hockeyRoundSeconds: Float = 42f,
    val hockeyPuckSpeed: Float = 1.0f,
    val hockeyAiSkill: Float = 1.0f,

    // 10. 3D Basketball Hoops
    val hoopsTargetScore: Int = 900,
    val hoopsRoundSeconds: Float = 40f,
    val hoopsBackboardSpeed: Float = 1.0f,
    val hoopsRimRadiusScale: Float = 1.0f,

    // 11. 3D Tower Stacker (Modern)
    val stackerTargetScore: Int = 900,
    val stackerRoundSeconds: Float = 40f,
    val stackerSlideSpeed: Float = 1.0f,

    // 12. 3D Cyclone Light Stopper (Modern)
    val cycloneTargetScore: Int = 950,
    val cycloneRoundSeconds: Float = 36f,
    val cycloneSpinSpeed: Float = 1.0f,

    // 13. 3D Coin Pusher Avalanche (Modern)
    val pusherTargetScore: Int = 900,
    val pusherRoundSeconds: Float = 42f,
    val pusherShelfSpeed: Float = 1.0f,

    // 14. 3D Arcade Hopper 64 (Modern)
    val hopperTargetScore: Int = 850,
    val hopperRoundSeconds: Float = 38f,
    val hopperTrafficSpeed: Float = 1.0f,

    // 15. 3D Juicy Fruit-Slice 64 (Modern)
    val fruitTargetScore: Int = 950,
    val fruitRoundSeconds: Float = 36f,
    val fruitTossRate: Float = 1.0f,

    // 16. 3D Plinko-Drop Cascade (Modern)
    val plinkoTargetScore: Int = 900,
    val plinkoBallCount: Int = 8,
    val plinkoPegBounce: Float = 1.0f,

    // 17. 3D Carnival Ring-Toss 64 (Modern)
    val ringTargetScore: Int = 900,
    val ringCount: Int = 8,
    val ringPegSpeed: Float = 1.0f,

    // 18. 3D Key-Master Unlock (Modern)
    val keyTargetScore: Int = 900,
    val keyRoundSeconds: Float = 36f,
    val keySlideSpeed: Float = 1.0f,

    // 19. 3D Reel-Em-In Fishing 64 (Modern)
    val fishingTargetScore: Int = 900,
    val fishingRoundSeconds: Float = 40f,
    val fishingPullStrength: Float = 1.0f,

    // 20. 3D Laser-Vault Dodge (Modern)
    val laserTargetScore: Int = 950,
    val laserRoundSeconds: Float = 36f,
    val laserBeamSpeed: Float = 1.0f,

    // Mascot-Machine Bosses & Elite Wardens
    val bossPhaseScoreBase: Int = 750,
    val bossSabotageInterval: Float = 7.5f,
    val bossGlitchDuration: Float = 2.4f,
    val bossOverdriveSpeedMult: Float = 1.18f,
    val eliteWardenSabotageInterval: Float = 9.0f,

    // N64 Visuals, Audio & Sandbox Cheats
    val crtScanlineIntensity: Float = 0.28f,
    val crtCurvatureGlow: Float = 0.65f,
    val googlyEyeScale: Float = 1.0f,
    val fogStrength: Float = 0.72f,
    val textureVibrancy: Float = 0.90f,
    val particleIntensity: Float = 1.0f,
    val cameraShakeScale: Float = 1.0f,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.75f,
    val voicePitchScale: Float = 1.0f,
    val godMode: Boolean = false,
    val showHitboxes: Boolean = false,
    val showDebugWrench: Boolean = true
) {
    fun resetEconomy(): GameTuningConfig {
        val d = DEFAULT
        return copy(
            globalGameSpeed = d.globalGameSpeed,
            startingQuarters = d.startingQuarters,
            startingTickets = d.startingTickets,
            baseTicketReward = d.baseTicketReward,
            silverMultiplier = d.silverMultiplier,
            goldMultiplier = d.goldMultiplier,
            jackpotMultiplier = d.jackpotMultiplier,
            shopRelicBaseCost = d.shopRelicBaseCost,
            shopConsumableCost = d.shopConsumableCost,
            shopQuarterCost = d.shopQuarterCost,
            shopGachaCost = d.shopGachaCost,
            shopRerollBaseCost = d.shopRerollBaseCost,
            pawnRefundRatio = d.pawnRefundRatio
        )
    }

    fun resetCabinet(type: ArcadeGameType): GameTuningConfig {
        val d = DEFAULT
        return when (type) {
            ArcadeGameType.BRICK_BREAKER -> copy(
                brickTargetScore = d.brickTargetScore,
                brickRoundSeconds = d.brickRoundSeconds,
                brickStartingBalls = d.brickStartingBalls,
                brickBallSpeed = d.brickBallSpeed,
                brickPaddleWidth = d.brickPaddleWidth,
                brickTntRadius = d.brickTntRadius,
                brickPinataChance = d.brickPinataChance,
                brickTicketDropChance = d.brickTicketDropChance
            )
            ArcadeGameType.WHACK_A_BOT -> copy(
                whackTargetScore = d.whackTargetScore,
                whackRoundSeconds = d.whackRoundSeconds,
                whackPopupDuration = d.whackPopupDuration,
                whackSpawnInterval = d.whackSpawnInterval,
                whackBombRatio = d.whackBombRatio,
                whackArmoredRatio = d.whackArmoredRatio,
                whackComboDecayRate = d.whackComboDecayRate
            )
            ArcadeGameType.SPACE_INVADER -> copy(
                spaceTargetScore = d.spaceTargetScore,
                spaceRoundSeconds = d.spaceRoundSeconds,
                spaceAlienSpeed = d.spaceAlienSpeed,
                spaceAutoFireRate = d.spaceAutoFireRate,
                spaceSpecialChargeRate = d.spaceSpecialChargeRate,
                spaceEnemyFireRate = d.spaceEnemyFireRate
            )
            ArcadeGameType.SKEE_BALL -> copy(
                skeeTargetScore = d.skeeTargetScore,
                skeeBallCount = d.skeeBallCount,
                skeeSwipePowerScale = d.skeeSwipePowerScale,
                skeeSpinCurveScale = d.skeeSpinCurveScale,
                skeeRingRadiusScale = d.skeeRingRadiusScale
            )
            ArcadeGameType.CLAW_MACHINE -> copy(
                clawTargetScore = d.clawTargetScore,
                clawRoundSeconds = d.clawRoundSeconds,
                clawSwayAmplitude = d.clawSwayAmplitude,
                clawBaseGripStrength = d.clawBaseGripStrength,
                clawDropSpeed = d.clawDropSpeed
            )
            ArcadeGameType.RHYTHM_TAPPER -> copy(
                rhythmTargetScore = d.rhythmTargetScore,
                rhythmRoundSeconds = d.rhythmRoundSeconds,
                rhythmNoteSpeed = d.rhythmNoteSpeed,
                rhythmSpawnBpm = d.rhythmSpawnBpm,
                rhythmPerfectWindow = d.rhythmPerfectWindow,
                rhythmGoodWindow = d.rhythmGoodWindow
            )
            ArcadeGameType.PINBALL_TABLE -> copy(
                pinballTargetScore = d.pinballTargetScore,
                pinballRoundSeconds = d.pinballRoundSeconds,
                pinballGravityScale = d.pinballGravityScale,
                pinballBumperBounce = d.pinballBumperBounce
            )
            ArcadeGameType.SHOOTING_GALLERY -> copy(
                galleryTargetScore = d.galleryTargetScore,
                galleryRoundSeconds = d.galleryRoundSeconds,
                galleryTrackSpeed = d.galleryTrackSpeed,
                galleryArmoredChance = d.galleryArmoredChance
            )
            ArcadeGameType.AIR_HOCKEY -> copy(
                hockeyTargetScore = d.hockeyTargetScore,
                hockeyRoundSeconds = d.hockeyRoundSeconds,
                hockeyPuckSpeed = d.hockeyPuckSpeed,
                hockeyAiSkill = d.hockeyAiSkill
            )
            ArcadeGameType.BASKETBALL_HOOPS -> copy(
                hoopsTargetScore = d.hoopsTargetScore,
                hoopsRoundSeconds = d.hoopsRoundSeconds,
                hoopsBackboardSpeed = d.hoopsBackboardSpeed,
                hoopsRimRadiusScale = d.hoopsRimRadiusScale
            )
            ArcadeGameType.TOWER_STACKER -> copy(
                stackerTargetScore = d.stackerTargetScore,
                stackerRoundSeconds = d.stackerRoundSeconds,
                stackerSlideSpeed = d.stackerSlideSpeed
            )
            ArcadeGameType.CYCLONE_STOPPER -> copy(
                cycloneTargetScore = d.cycloneTargetScore,
                cycloneRoundSeconds = d.cycloneRoundSeconds,
                cycloneSpinSpeed = d.cycloneSpinSpeed
            )
            ArcadeGameType.COIN_PUSHER -> copy(
                pusherTargetScore = d.pusherTargetScore,
                pusherRoundSeconds = d.pusherRoundSeconds,
                pusherShelfSpeed = d.pusherShelfSpeed
            )
            ArcadeGameType.ARCADE_HOPPER -> copy(
                hopperTargetScore = d.hopperTargetScore,
                hopperRoundSeconds = d.hopperRoundSeconds,
                hopperTrafficSpeed = d.hopperTrafficSpeed
            )
            ArcadeGameType.FRUIT_SLICE -> copy(
                fruitTargetScore = d.fruitTargetScore,
                fruitRoundSeconds = d.fruitRoundSeconds,
                fruitTossRate = d.fruitTossRate
            )
            ArcadeGameType.PLINKO_DROP -> copy(
                plinkoTargetScore = d.plinkoTargetScore,
                plinkoBallCount = d.plinkoBallCount,
                plinkoPegBounce = d.plinkoPegBounce
            )
            ArcadeGameType.RING_TOSS -> copy(
                ringTargetScore = d.ringTargetScore,
                ringCount = d.ringCount,
                ringPegSpeed = d.ringPegSpeed
            )
            ArcadeGameType.KEY_MASTER -> copy(
                keyTargetScore = d.keyTargetScore,
                keyRoundSeconds = d.keyRoundSeconds,
                keySlideSpeed = d.keySlideSpeed
            )
            ArcadeGameType.ARCADE_FISHING -> copy(
                fishingTargetScore = d.fishingTargetScore,
                fishingRoundSeconds = d.fishingRoundSeconds,
                fishingPullStrength = d.fishingPullStrength
            )
            ArcadeGameType.LASER_DODGE -> copy(
                laserTargetScore = d.laserTargetScore,
                laserRoundSeconds = d.laserRoundSeconds,
                laserBeamSpeed = d.laserBeamSpeed
            )
        }
    }

    fun resetBosses(): GameTuningConfig {
        val d = DEFAULT
        return copy(
            bossPhaseScoreBase = d.bossPhaseScoreBase,
            bossSabotageInterval = d.bossSabotageInterval,
            bossGlitchDuration = d.bossGlitchDuration,
            bossOverdriveSpeedMult = d.bossOverdriveSpeedMult,
            eliteWardenSabotageInterval = d.eliteWardenSabotageInterval
        )
    }

    fun resetVisualsAndAudio(): GameTuningConfig {
        val d = DEFAULT
        return copy(
            crtScanlineIntensity = d.crtScanlineIntensity,
            crtCurvatureGlow = d.crtCurvatureGlow,
            googlyEyeScale = d.googlyEyeScale,
            fogStrength = d.fogStrength,
            textureVibrancy = d.textureVibrancy,
            particleIntensity = d.particleIntensity,
            cameraShakeScale = d.cameraShakeScale,
            musicVolume = d.musicVolume,
            sfxVolume = d.sfxVolume,
            voicePitchScale = d.voicePitchScale
        )
    }

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("globalGameSpeed", globalGameSpeed.toDouble())
        put("startingQuarters", startingQuarters)
        put("startingTickets", startingTickets)
        put("baseTicketReward", baseTicketReward)
        put("silverMultiplier", silverMultiplier.toDouble())
        put("goldMultiplier", goldMultiplier.toDouble())
        put("jackpotMultiplier", jackpotMultiplier.toDouble())
        put("shopRelicBaseCost", shopRelicBaseCost)
        put("shopConsumableCost", shopConsumableCost)
        put("shopQuarterCost", shopQuarterCost)
        put("shopGachaCost", shopGachaCost)
        put("shopRerollBaseCost", shopRerollBaseCost)
        put("pawnRefundRatio", pawnRefundRatio.toDouble())

        put("brickTargetScore", brickTargetScore)
        put("brickRoundSeconds", brickRoundSeconds.toDouble())
        put("brickStartingBalls", brickStartingBalls)
        put("brickBallSpeed", brickBallSpeed.toDouble())
        put("brickPaddleWidth", brickPaddleWidth.toDouble())
        put("brickTntRadius", brickTntRadius.toDouble())
        put("brickPinataChance", brickPinataChance.toDouble())
        put("brickTicketDropChance", brickTicketDropChance.toDouble())

        put("whackTargetScore", whackTargetScore)
        put("whackRoundSeconds", whackRoundSeconds.toDouble())
        put("whackPopupDuration", whackPopupDuration.toDouble())
        put("whackSpawnInterval", whackSpawnInterval.toDouble())
        put("whackBombRatio", whackBombRatio.toDouble())
        put("whackArmoredRatio", whackArmoredRatio.toDouble())
        put("whackComboDecayRate", whackComboDecayRate.toDouble())

        put("spaceTargetScore", spaceTargetScore)
        put("spaceRoundSeconds", spaceRoundSeconds.toDouble())
        put("spaceAlienSpeed", spaceAlienSpeed.toDouble())
        put("spaceAutoFireRate", spaceAutoFireRate.toDouble())
        put("spaceSpecialChargeRate", spaceSpecialChargeRate.toDouble())
        put("spaceEnemyFireRate", spaceEnemyFireRate.toDouble())

        put("skeeTargetScore", skeeTargetScore)
        put("skeeBallCount", skeeBallCount)
        put("skeeSwipePowerScale", skeeSwipePowerScale.toDouble())
        put("skeeSpinCurveScale", skeeSpinCurveScale.toDouble())
        put("skeeRingRadiusScale", skeeRingRadiusScale.toDouble())

        put("clawTargetScore", clawTargetScore)
        put("clawRoundSeconds", clawRoundSeconds.toDouble())
        put("clawSwayAmplitude", clawSwayAmplitude.toDouble())
        put("clawBaseGripStrength", clawBaseGripStrength.toDouble())
        put("clawDropSpeed", clawDropSpeed.toDouble())

        put("rhythmTargetScore", rhythmTargetScore)
        put("rhythmRoundSeconds", rhythmRoundSeconds.toDouble())
        put("rhythmNoteSpeed", rhythmNoteSpeed.toDouble())
        put("rhythmSpawnBpm", rhythmSpawnBpm.toDouble())
        put("rhythmPerfectWindow", rhythmPerfectWindow.toDouble())
        put("rhythmGoodWindow", rhythmGoodWindow.toDouble())

        put("pinballTargetScore", pinballTargetScore)
        put("pinballRoundSeconds", pinballRoundSeconds.toDouble())
        put("pinballGravityScale", pinballGravityScale.toDouble())
        put("pinballBumperBounce", pinballBumperBounce.toDouble())

        put("galleryTargetScore", galleryTargetScore)
        put("galleryRoundSeconds", galleryRoundSeconds.toDouble())
        put("galleryTrackSpeed", galleryTrackSpeed.toDouble())
        put("galleryArmoredChance", galleryArmoredChance.toDouble())

        put("hockeyTargetScore", hockeyTargetScore)
        put("hockeyRoundSeconds", hockeyRoundSeconds.toDouble())
        put("hockeyPuckSpeed", hockeyPuckSpeed.toDouble())
        put("hockeyAiSkill", hockeyAiSkill.toDouble())

        put("hoopsTargetScore", hoopsTargetScore)
        put("hoopsRoundSeconds", hoopsRoundSeconds.toDouble())
        put("hoopsBackboardSpeed", hoopsBackboardSpeed.toDouble())
        put("hoopsRimRadiusScale", hoopsRimRadiusScale.toDouble())

        put("stackerTargetScore", stackerTargetScore)
        put("stackerRoundSeconds", stackerRoundSeconds.toDouble())
        put("stackerSlideSpeed", stackerSlideSpeed.toDouble())

        put("cycloneTargetScore", cycloneTargetScore)
        put("cycloneRoundSeconds", cycloneRoundSeconds.toDouble())
        put("cycloneSpinSpeed", cycloneSpinSpeed.toDouble())

        put("pusherTargetScore", pusherTargetScore)
        put("pusherRoundSeconds", pusherRoundSeconds.toDouble())
        put("pusherShelfSpeed", pusherShelfSpeed.toDouble())

        put("hopperTargetScore", hopperTargetScore)
        put("hopperRoundSeconds", hopperRoundSeconds.toDouble())
        put("hopperTrafficSpeed", hopperTrafficSpeed.toDouble())

        put("fruitTargetScore", fruitTargetScore)
        put("fruitRoundSeconds", fruitRoundSeconds.toDouble())
        put("fruitTossRate", fruitTossRate.toDouble())

        put("plinkoTargetScore", plinkoTargetScore)
        put("plinkoBallCount", plinkoBallCount)
        put("plinkoPegBounce", plinkoPegBounce.toDouble())

        put("ringTargetScore", ringTargetScore)
        put("ringCount", ringCount)
        put("ringPegSpeed", ringPegSpeed.toDouble())

        put("keyTargetScore", keyTargetScore)
        put("keyRoundSeconds", keyRoundSeconds.toDouble())
        put("keySlideSpeed", keySlideSpeed.toDouble())

        put("fishingTargetScore", fishingTargetScore)
        put("fishingRoundSeconds", fishingRoundSeconds.toDouble())
        put("fishingPullStrength", fishingPullStrength.toDouble())

        put("laserTargetScore", laserTargetScore)
        put("laserRoundSeconds", laserRoundSeconds.toDouble())
        put("laserBeamSpeed", laserBeamSpeed.toDouble())

        put("bossPhaseScoreBase", bossPhaseScoreBase)
        put("bossSabotageInterval", bossSabotageInterval.toDouble())
        put("bossGlitchDuration", bossGlitchDuration.toDouble())
        put("bossOverdriveSpeedMult", bossOverdriveSpeedMult.toDouble())
        put("eliteWardenSabotageInterval", eliteWardenSabotageInterval.toDouble())

        put("crtScanlineIntensity", crtScanlineIntensity.toDouble())
        put("crtCurvatureGlow", crtCurvatureGlow.toDouble())
        put("googlyEyeScale", googlyEyeScale.toDouble())
        put("fogStrength", fogStrength.toDouble())
        put("textureVibrancy", textureVibrancy.toDouble())
        put("particleIntensity", particleIntensity.toDouble())
        put("cameraShakeScale", cameraShakeScale.toDouble())
        put("musicVolume", musicVolume.toDouble())
        put("sfxVolume", sfxVolume.toDouble())
        put("voicePitchScale", voicePitchScale.toDouble())
        put("godMode", godMode)
        put("showHitboxes", showHitboxes)
        put("showDebugWrench", showDebugWrench)
    }

    fun toJsonString(): String = toJsonObject().toString(2)

    fun buildAiStudioExportReport(): String {
        val d = DEFAULT
        val diffs = mutableListOf<String>()

        fun checkFloat(category: String, key: String, defVal: Float, curVal: Float) {
            if (abs(defVal - curVal) > 0.004f) {
                diffs += "[$category] $key: ${"%.2f".format(Locale.US, defVal)} -> ${"%.2f".format(Locale.US, curVal)}"
            }
        }
        fun checkInt(category: String, key: String, defVal: Int, curVal: Int) {
            if (defVal != curVal) {
                diffs += "[$category] $key: $defVal -> $curVal"
            }
        }
        fun checkBool(category: String, key: String, defVal: Boolean, curVal: Boolean) {
            if (defVal != curVal) {
                diffs += "[$category] $key: $defVal -> $curVal"
            }
        }

        checkFloat("Global & Economy", "globalGameSpeed", d.globalGameSpeed, globalGameSpeed)
        checkInt("Global & Economy", "startingQuarters", d.startingQuarters, startingQuarters)
        checkInt("Global & Economy", "startingTickets", d.startingTickets, startingTickets)
        checkInt("Global & Economy", "baseTicketReward", d.baseTicketReward, baseTicketReward)
        checkFloat("Global & Economy", "silverMultiplier", d.silverMultiplier, silverMultiplier)
        checkFloat("Global & Economy", "goldMultiplier", d.goldMultiplier, goldMultiplier)
        checkFloat("Global & Economy", "jackpotMultiplier", d.jackpotMultiplier, jackpotMultiplier)
        checkInt("Global & Economy", "shopRelicBaseCost", d.shopRelicBaseCost, shopRelicBaseCost)
        checkInt("Global & Economy", "shopConsumableCost", d.shopConsumableCost, shopConsumableCost)
        checkInt("Global & Economy", "shopQuarterCost", d.shopQuarterCost, shopQuarterCost)
        checkInt("Global & Economy", "shopGachaCost", d.shopGachaCost, shopGachaCost)
        checkInt("Global & Economy", "shopRerollBaseCost", d.shopRerollBaseCost, shopRerollBaseCost)
        checkFloat("Global & Economy", "pawnRefundRatio", d.pawnRefundRatio, pawnRefundRatio)

        checkInt("Brick Breaker", "brickTargetScore", d.brickTargetScore, brickTargetScore)
        checkFloat("Brick Breaker", "brickRoundSeconds", d.brickRoundSeconds, brickRoundSeconds)
        checkInt("Brick Breaker", "brickStartingBalls", d.brickStartingBalls, brickStartingBalls)
        checkFloat("Brick Breaker", "brickBallSpeed", d.brickBallSpeed, brickBallSpeed)
        checkFloat("Brick Breaker", "brickPaddleWidth", d.brickPaddleWidth, brickPaddleWidth)
        checkFloat("Brick Breaker", "brickTntRadius", d.brickTntRadius, brickTntRadius)
        checkFloat("Brick Breaker", "brickPinataChance", d.brickPinataChance, brickPinataChance)
        checkFloat("Brick Breaker", "brickTicketDropChance", d.brickTicketDropChance, brickTicketDropChance)

        checkInt("Whack-a-Bot", "whackTargetScore", d.whackTargetScore, whackTargetScore)
        checkFloat("Whack-a-Bot", "whackRoundSeconds", d.whackRoundSeconds, whackRoundSeconds)
        checkFloat("Whack-a-Bot", "whackPopupDuration", d.whackPopupDuration, whackPopupDuration)
        checkFloat("Whack-a-Bot", "whackSpawnInterval", d.whackSpawnInterval, whackSpawnInterval)
        checkFloat("Whack-a-Bot", "whackBombRatio", d.whackBombRatio, whackBombRatio)
        checkFloat("Whack-a-Bot", "whackArmoredRatio", d.whackArmoredRatio, whackArmoredRatio)
        checkFloat("Whack-a-Bot", "whackComboDecayRate", d.whackComboDecayRate, whackComboDecayRate)

        checkInt("Space Invader", "spaceTargetScore", d.spaceTargetScore, spaceTargetScore)
        checkFloat("Space Invader", "spaceRoundSeconds", d.spaceRoundSeconds, spaceRoundSeconds)
        checkFloat("Space Invader", "spaceAlienSpeed", d.spaceAlienSpeed, spaceAlienSpeed)
        checkFloat("Space Invader", "spaceAutoFireRate", d.spaceAutoFireRate, spaceAutoFireRate)
        checkFloat("Space Invader", "spaceSpecialChargeRate", d.spaceSpecialChargeRate, spaceSpecialChargeRate)
        checkFloat("Space Invader", "spaceEnemyFireRate", d.spaceEnemyFireRate, spaceEnemyFireRate)

        checkInt("Skee-Ball", "skeeTargetScore", d.skeeTargetScore, skeeTargetScore)
        checkInt("Skee-Ball", "skeeBallCount", d.skeeBallCount, skeeBallCount)
        checkFloat("Skee-Ball", "skeeSwipePowerScale", d.skeeSwipePowerScale, skeeSwipePowerScale)
        checkFloat("Skee-Ball", "skeeSpinCurveScale", d.skeeSpinCurveScale, skeeSpinCurveScale)
        checkFloat("Skee-Ball", "skeeRingRadiusScale", d.skeeRingRadiusScale, skeeRingRadiusScale)

        checkInt("Claw Machine", "clawTargetScore", d.clawTargetScore, clawTargetScore)
        checkFloat("Claw Machine", "clawRoundSeconds", d.clawRoundSeconds, clawRoundSeconds)
        checkFloat("Claw Machine", "clawSwayAmplitude", d.clawSwayAmplitude, clawSwayAmplitude)
        checkFloat("Claw Machine", "clawBaseGripStrength", d.clawBaseGripStrength, clawBaseGripStrength)
        checkFloat("Claw Machine", "clawDropSpeed", d.clawDropSpeed, clawDropSpeed)

        checkInt("Rhythm Tapper", "rhythmTargetScore", d.rhythmTargetScore, rhythmTargetScore)
        checkFloat("Rhythm Tapper", "rhythmRoundSeconds", d.rhythmRoundSeconds, rhythmRoundSeconds)
        checkFloat("Rhythm Tapper", "rhythmNoteSpeed", d.rhythmNoteSpeed, rhythmNoteSpeed)
        checkFloat("Rhythm Tapper", "rhythmSpawnBpm", d.rhythmSpawnBpm, rhythmSpawnBpm)
        checkFloat("Rhythm Tapper", "rhythmPerfectWindow", d.rhythmPerfectWindow, rhythmPerfectWindow)
        checkFloat("Rhythm Tapper", "rhythmGoodWindow", d.rhythmGoodWindow, rhythmGoodWindow)

        checkInt("Pinball Table", "pinballTargetScore", d.pinballTargetScore, pinballTargetScore)
        checkFloat("Pinball Table", "pinballRoundSeconds", d.pinballRoundSeconds, pinballRoundSeconds)
        checkFloat("Pinball Table", "pinballGravityScale", d.pinballGravityScale, pinballGravityScale)
        checkFloat("Pinball Table", "pinballBumperBounce", d.pinballBumperBounce, pinballBumperBounce)

        checkInt("Shooting Gallery", "galleryTargetScore", d.galleryTargetScore, galleryTargetScore)
        checkFloat("Shooting Gallery", "galleryRoundSeconds", d.galleryRoundSeconds, galleryRoundSeconds)
        checkFloat("Shooting Gallery", "galleryTrackSpeed", d.galleryTrackSpeed, galleryTrackSpeed)
        checkFloat("Shooting Gallery", "galleryArmoredChance", d.galleryArmoredChance, galleryArmoredChance)

        checkInt("Air Hockey", "hockeyTargetScore", d.hockeyTargetScore, hockeyTargetScore)
        checkFloat("Air Hockey", "hockeyRoundSeconds", d.hockeyRoundSeconds, hockeyRoundSeconds)
        checkFloat("Air Hockey", "hockeyPuckSpeed", d.hockeyPuckSpeed, hockeyPuckSpeed)
        checkFloat("Air Hockey", "hockeyAiSkill", d.hockeyAiSkill, hockeyAiSkill)

        checkInt("Basketball Hoops", "hoopsTargetScore", d.hoopsTargetScore, hoopsTargetScore)
        checkFloat("Basketball Hoops", "hoopsRoundSeconds", d.hoopsRoundSeconds, hoopsRoundSeconds)
        checkFloat("Basketball Hoops", "hoopsBackboardSpeed", d.hoopsBackboardSpeed, hoopsBackboardSpeed)
        checkFloat("Basketball Hoops", "hoopsRimRadiusScale", d.hoopsRimRadiusScale, hoopsRimRadiusScale)

        checkInt("Tower Stacker", "stackerTargetScore", d.stackerTargetScore, stackerTargetScore)
        checkFloat("Tower Stacker", "stackerRoundSeconds", d.stackerRoundSeconds, stackerRoundSeconds)
        checkFloat("Tower Stacker", "stackerSlideSpeed", d.stackerSlideSpeed, stackerSlideSpeed)

        checkInt("Cyclone Stopper", "cycloneTargetScore", d.cycloneTargetScore, cycloneTargetScore)
        checkFloat("Cyclone Stopper", "cycloneRoundSeconds", d.cycloneRoundSeconds, cycloneRoundSeconds)
        checkFloat("Cyclone Stopper", "cycloneSpinSpeed", d.cycloneSpinSpeed, cycloneSpinSpeed)

        checkInt("Coin Pusher", "pusherTargetScore", d.pusherTargetScore, pusherTargetScore)
        checkFloat("Coin Pusher", "pusherRoundSeconds", d.pusherRoundSeconds, pusherRoundSeconds)
        checkFloat("Coin Pusher", "pusherShelfSpeed", d.pusherShelfSpeed, pusherShelfSpeed)

        checkInt("Arcade Hopper", "hopperTargetScore", d.hopperTargetScore, hopperTargetScore)
        checkFloat("Arcade Hopper", "hopperRoundSeconds", d.hopperRoundSeconds, hopperRoundSeconds)
        checkFloat("Arcade Hopper", "hopperTrafficSpeed", d.hopperTrafficSpeed, hopperTrafficSpeed)

        checkInt("Fruit Slice", "fruitTargetScore", d.fruitTargetScore, fruitTargetScore)
        checkFloat("Fruit Slice", "fruitRoundSeconds", d.fruitRoundSeconds, fruitRoundSeconds)
        checkFloat("Fruit Slice", "fruitTossRate", d.fruitTossRate, fruitTossRate)

        checkInt("Plinko Drop", "plinkoTargetScore", d.plinkoTargetScore, plinkoTargetScore)
        checkInt("Plinko Drop", "plinkoBallCount", d.plinkoBallCount, plinkoBallCount)
        checkFloat("Plinko Drop", "plinkoPegBounce", d.plinkoPegBounce, plinkoPegBounce)

        checkInt("Ring Toss", "ringTargetScore", d.ringTargetScore, ringTargetScore)
        checkInt("Ring Toss", "ringCount", d.ringCount, ringCount)
        checkFloat("Ring Toss", "ringPegSpeed", d.ringPegSpeed, ringPegSpeed)

        checkInt("Key Master", "keyTargetScore", d.keyTargetScore, keyTargetScore)
        checkFloat("Key Master", "keyRoundSeconds", d.keyRoundSeconds, keyRoundSeconds)
        checkFloat("Key Master", "keySlideSpeed", d.keySlideSpeed, keySlideSpeed)

        checkInt("Arcade Fishing", "fishingTargetScore", d.fishingTargetScore, fishingTargetScore)
        checkFloat("Arcade Fishing", "fishingRoundSeconds", d.fishingRoundSeconds, fishingRoundSeconds)
        checkFloat("Arcade Fishing", "fishingPullStrength", d.fishingPullStrength, fishingPullStrength)

        checkInt("Laser Dodge", "laserTargetScore", d.laserTargetScore, laserTargetScore)
        checkFloat("Laser Dodge", "laserRoundSeconds", d.laserRoundSeconds, laserRoundSeconds)
        checkFloat("Laser Dodge", "laserBeamSpeed", d.laserBeamSpeed, laserBeamSpeed)

        checkInt("Bosses & Elites", "bossPhaseScoreBase", d.bossPhaseScoreBase, bossPhaseScoreBase)
        checkFloat("Bosses & Elites", "bossSabotageInterval", d.bossSabotageInterval, bossSabotageInterval)
        checkFloat("Bosses & Elites", "bossGlitchDuration", d.bossGlitchDuration, bossGlitchDuration)
        checkFloat("Bosses & Elites", "bossOverdriveSpeedMult", d.bossOverdriveSpeedMult, bossOverdriveSpeedMult)
        checkFloat("Bosses & Elites", "eliteWardenSabotageInterval", d.eliteWardenSabotageInterval, eliteWardenSabotageInterval)

        checkFloat("Visuals & Audio", "crtScanlineIntensity", d.crtScanlineIntensity, crtScanlineIntensity)
        checkFloat("Visuals & Audio", "crtCurvatureGlow", d.crtCurvatureGlow, crtCurvatureGlow)
        checkFloat("Visuals & Audio", "googlyEyeScale", d.googlyEyeScale, googlyEyeScale)
        checkFloat("Visuals & Audio", "fogStrength", d.fogStrength, fogStrength)
        checkFloat("Visuals & Audio", "textureVibrancy", d.textureVibrancy, textureVibrancy)
        checkFloat("Visuals & Audio", "particleIntensity", d.particleIntensity, particleIntensity)
        checkFloat("Visuals & Audio", "cameraShakeScale", d.cameraShakeScale, cameraShakeScale)
        checkFloat("Visuals & Audio", "musicVolume", d.musicVolume, musicVolume)
        checkFloat("Visuals & Audio", "sfxVolume", d.sfxVolume, sfxVolume)
        checkFloat("Visuals & Audio", "voicePitchScale", d.voicePitchScale, voicePitchScale)
        checkBool("Debug Cheats", "godMode", d.godMode, godMode)
        checkBool("Debug Cheats", "showHitboxes", d.showHitboxes, showHitboxes)

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        return buildString {
            appendLine("# TOKEN SPIRE - AI STUDIO TUNING EXPORT")
            appendLine("# Exported: $timestamp")
            appendLine("# Instructions: Paste or upload this text file into Google AI Studio chat")
            appendLine("# and say: \"Apply these tuning adjustments permanently to GameTuningConfig.kt\"")
            appendLine()
            appendLine("=== MODIFIED SETTINGS DIFF (${diffs.size} changes) ===")
            if (diffs.isEmpty()) {
                appendLine("(No values differ from factory defaults)")
            } else {
                diffs.forEach { appendLine(it) }
            }
            appendLine()
            appendLine("=== FULL TUNING CONFIG JSON ===")
            appendLine(toJsonString())
        }
    }

    companion object {
        val DEFAULT = GameTuningConfig()

        fun fromJsonString(json: String?): GameTuningConfig {
            if (json.isNullOrBlank()) return DEFAULT
            return runCatching {
                val o = JSONObject(json)
                val d = DEFAULT
                GameTuningConfig(
                    globalGameSpeed = o.optDouble("globalGameSpeed", d.globalGameSpeed.toDouble()).toFloat(),
                    startingQuarters = o.optInt("startingQuarters", d.startingQuarters),
                    startingTickets = o.optInt("startingTickets", d.startingTickets),
                    baseTicketReward = o.optInt("baseTicketReward", d.baseTicketReward),
                    silverMultiplier = o.optDouble("silverMultiplier", d.silverMultiplier.toDouble()).toFloat(),
                    goldMultiplier = o.optDouble("goldMultiplier", d.goldMultiplier.toDouble()).toFloat(),
                    jackpotMultiplier = o.optDouble("jackpotMultiplier", d.jackpotMultiplier.toDouble()).toFloat(),
                    shopRelicBaseCost = o.optInt("shopRelicBaseCost", d.shopRelicBaseCost),
                    shopConsumableCost = o.optInt("shopConsumableCost", d.shopConsumableCost),
                    shopQuarterCost = o.optInt("shopQuarterCost", d.shopQuarterCost),
                    shopGachaCost = o.optInt("shopGachaCost", d.shopGachaCost),
                    shopRerollBaseCost = o.optInt("shopRerollBaseCost", d.shopRerollBaseCost),
                    pawnRefundRatio = o.optDouble("pawnRefundRatio", d.pawnRefundRatio.toDouble()).toFloat(),

                    brickTargetScore = o.optInt("brickTargetScore", d.brickTargetScore),
                    brickRoundSeconds = o.optDouble("brickRoundSeconds", d.brickRoundSeconds.toDouble()).toFloat(),
                    brickStartingBalls = o.optInt("brickStartingBalls", d.brickStartingBalls),
                    brickBallSpeed = o.optDouble("brickBallSpeed", d.brickBallSpeed.toDouble()).toFloat(),
                    brickPaddleWidth = o.optDouble("brickPaddleWidth", d.brickPaddleWidth.toDouble()).toFloat(),
                    brickTntRadius = o.optDouble("brickTntRadius", d.brickTntRadius.toDouble()).toFloat(),
                    brickPinataChance = o.optDouble("brickPinataChance", d.brickPinataChance.toDouble()).toFloat(),
                    brickTicketDropChance = o.optDouble("brickTicketDropChance", d.brickTicketDropChance.toDouble()).toFloat(),

                    whackTargetScore = o.optInt("whackTargetScore", d.whackTargetScore),
                    whackRoundSeconds = o.optDouble("whackRoundSeconds", d.whackRoundSeconds.toDouble()).toFloat(),
                    whackPopupDuration = o.optDouble("whackPopupDuration", d.whackPopupDuration.toDouble()).toFloat(),
                    whackSpawnInterval = o.optDouble("whackSpawnInterval", d.whackSpawnInterval.toDouble()).toFloat(),
                    whackBombRatio = o.optDouble("whackBombRatio", d.whackBombRatio.toDouble()).toFloat(),
                    whackArmoredRatio = o.optDouble("whackArmoredRatio", d.whackArmoredRatio.toDouble()).toFloat(),
                    whackComboDecayRate = o.optDouble("whackComboDecayRate", d.whackComboDecayRate.toDouble()).toFloat(),

                    spaceTargetScore = o.optInt("spaceTargetScore", d.spaceTargetScore),
                    spaceRoundSeconds = o.optDouble("spaceRoundSeconds", d.spaceRoundSeconds.toDouble()).toFloat(),
                    spaceAlienSpeed = o.optDouble("spaceAlienSpeed", d.spaceAlienSpeed.toDouble()).toFloat(),
                    spaceAutoFireRate = o.optDouble("spaceAutoFireRate", d.spaceAutoFireRate.toDouble()).toFloat(),
                    spaceSpecialChargeRate = o.optDouble("spaceSpecialChargeRate", d.spaceSpecialChargeRate.toDouble()).toFloat(),
                    spaceEnemyFireRate = o.optDouble("spaceEnemyFireRate", d.spaceEnemyFireRate.toDouble()).toFloat(),

                    skeeTargetScore = o.optInt("skeeTargetScore", d.skeeTargetScore),
                    skeeBallCount = o.optInt("skeeBallCount", d.skeeBallCount),
                    skeeSwipePowerScale = o.optDouble("skeeSwipePowerScale", d.skeeSwipePowerScale.toDouble()).toFloat(),
                    skeeSpinCurveScale = o.optDouble("skeeSpinCurveScale", d.skeeSpinCurveScale.toDouble()).toFloat(),
                    skeeRingRadiusScale = o.optDouble("skeeRingRadiusScale", d.skeeRingRadiusScale.toDouble()).toFloat(),

                    clawTargetScore = o.optInt("clawTargetScore", d.clawTargetScore),
                    clawRoundSeconds = o.optDouble("clawRoundSeconds", d.clawRoundSeconds.toDouble()).toFloat(),
                    clawSwayAmplitude = o.optDouble("clawSwayAmplitude", d.clawSwayAmplitude.toDouble()).toFloat(),
                    clawBaseGripStrength = o.optDouble("clawBaseGripStrength", d.clawBaseGripStrength.toDouble()).toFloat(),
                    clawDropSpeed = o.optDouble("clawDropSpeed", d.clawDropSpeed.toDouble()).toFloat(),

                    rhythmTargetScore = o.optInt("rhythmTargetScore", d.rhythmTargetScore),
                    rhythmRoundSeconds = o.optDouble("rhythmRoundSeconds", d.rhythmRoundSeconds.toDouble()).toFloat(),
                    rhythmNoteSpeed = o.optDouble("rhythmNoteSpeed", d.rhythmNoteSpeed.toDouble()).toFloat(),
                    rhythmSpawnBpm = o.optDouble("rhythmSpawnBpm", d.rhythmSpawnBpm.toDouble()).toFloat(),
                    rhythmPerfectWindow = o.optDouble("rhythmPerfectWindow", d.rhythmPerfectWindow.toDouble()).toFloat(),
                    rhythmGoodWindow = o.optDouble("rhythmGoodWindow", d.rhythmGoodWindow.toDouble()).toFloat(),

                    pinballTargetScore = o.optInt("pinballTargetScore", d.pinballTargetScore),
                    pinballRoundSeconds = o.optDouble("pinballRoundSeconds", d.pinballRoundSeconds.toDouble()).toFloat(),
                    pinballGravityScale = o.optDouble("pinballGravityScale", d.pinballGravityScale.toDouble()).toFloat(),
                    pinballBumperBounce = o.optDouble("pinballBumperBounce", d.pinballBumperBounce.toDouble()).toFloat(),

                    galleryTargetScore = o.optInt("galleryTargetScore", d.galleryTargetScore),
                    galleryRoundSeconds = o.optDouble("galleryRoundSeconds", d.galleryRoundSeconds.toDouble()).toFloat(),
                    galleryTrackSpeed = o.optDouble("galleryTrackSpeed", d.galleryTrackSpeed.toDouble()).toFloat(),
                    galleryArmoredChance = o.optDouble("galleryArmoredChance", d.galleryArmoredChance.toDouble()).toFloat(),

                    hockeyTargetScore = o.optInt("hockeyTargetScore", d.hockeyTargetScore),
                    hockeyRoundSeconds = o.optDouble("hockeyRoundSeconds", d.hockeyRoundSeconds.toDouble()).toFloat(),
                    hockeyPuckSpeed = o.optDouble("hockeyPuckSpeed", d.hockeyPuckSpeed.toDouble()).toFloat(),
                    hockeyAiSkill = o.optDouble("hockeyAiSkill", d.hockeyAiSkill.toDouble()).toFloat(),

                    hoopsTargetScore = o.optInt("hoopsTargetScore", d.hoopsTargetScore),
                    hoopsRoundSeconds = o.optDouble("hoopsRoundSeconds", d.hoopsRoundSeconds.toDouble()).toFloat(),
                    hoopsBackboardSpeed = o.optDouble("hoopsBackboardSpeed", d.hoopsBackboardSpeed.toDouble()).toFloat(),
                    hoopsRimRadiusScale = o.optDouble("hoopsRimRadiusScale", d.hoopsRimRadiusScale.toDouble()).toFloat(),

                    stackerTargetScore = o.optInt("stackerTargetScore", d.stackerTargetScore),
                    stackerRoundSeconds = o.optDouble("stackerRoundSeconds", d.stackerRoundSeconds.toDouble()).toFloat(),
                    stackerSlideSpeed = o.optDouble("stackerSlideSpeed", d.stackerSlideSpeed.toDouble()).toFloat(),

                    cycloneTargetScore = o.optInt("cycloneTargetScore", d.cycloneTargetScore),
                    cycloneRoundSeconds = o.optDouble("cycloneRoundSeconds", d.cycloneRoundSeconds.toDouble()).toFloat(),
                    cycloneSpinSpeed = o.optDouble("cycloneSpinSpeed", d.cycloneSpinSpeed.toDouble()).toFloat(),

                    pusherTargetScore = o.optInt("pusherTargetScore", d.pusherTargetScore),
                    pusherRoundSeconds = o.optDouble("pusherRoundSeconds", d.pusherRoundSeconds.toDouble()).toFloat(),
                    pusherShelfSpeed = o.optDouble("pusherShelfSpeed", d.pusherShelfSpeed.toDouble()).toFloat(),

                    hopperTargetScore = o.optInt("hopperTargetScore", d.hopperTargetScore),
                    hopperRoundSeconds = o.optDouble("hopperRoundSeconds", d.hopperRoundSeconds.toDouble()).toFloat(),
                    hopperTrafficSpeed = o.optDouble("hopperTrafficSpeed", d.hopperTrafficSpeed.toDouble()).toFloat(),

                    fruitTargetScore = o.optInt("fruitTargetScore", d.fruitTargetScore),
                    fruitRoundSeconds = o.optDouble("fruitRoundSeconds", d.fruitRoundSeconds.toDouble()).toFloat(),
                    fruitTossRate = o.optDouble("fruitTossRate", d.fruitTossRate.toDouble()).toFloat(),

                    plinkoTargetScore = o.optInt("plinkoTargetScore", d.plinkoTargetScore),
                    plinkoBallCount = o.optInt("plinkoBallCount", d.plinkoBallCount),
                    plinkoPegBounce = o.optDouble("plinkoPegBounce", d.plinkoPegBounce.toDouble()).toFloat(),

                    ringTargetScore = o.optInt("ringTargetScore", d.ringTargetScore),
                    ringCount = o.optInt("ringCount", d.ringCount),
                    ringPegSpeed = o.optDouble("ringPegSpeed", d.ringPegSpeed.toDouble()).toFloat(),

                    keyTargetScore = o.optInt("keyTargetScore", d.keyTargetScore),
                    keyRoundSeconds = o.optDouble("keyRoundSeconds", d.keyRoundSeconds.toDouble()).toFloat(),
                    keySlideSpeed = o.optDouble("keySlideSpeed", d.keySlideSpeed.toDouble()).toFloat(),

                    fishingTargetScore = o.optInt("fishingTargetScore", d.fishingTargetScore),
                    fishingRoundSeconds = o.optDouble("fishingRoundSeconds", d.fishingRoundSeconds.toDouble()).toFloat(),
                    fishingPullStrength = o.optDouble("fishingPullStrength", d.fishingPullStrength.toDouble()).toFloat(),

                    laserTargetScore = o.optInt("laserTargetScore", d.laserTargetScore),
                    laserRoundSeconds = o.optDouble("laserRoundSeconds", d.laserRoundSeconds.toDouble()).toFloat(),
                    laserBeamSpeed = o.optDouble("laserBeamSpeed", d.laserBeamSpeed.toDouble()).toFloat(),

                    bossPhaseScoreBase = o.optInt("bossPhaseScoreBase", d.bossPhaseScoreBase),
                    bossSabotageInterval = o.optDouble("bossSabotageInterval", d.bossSabotageInterval.toDouble()).toFloat(),
                    bossGlitchDuration = o.optDouble("bossGlitchDuration", d.bossGlitchDuration.toDouble()).toFloat(),
                    bossOverdriveSpeedMult = o.optDouble("bossOverdriveSpeedMult", d.bossOverdriveSpeedMult.toDouble()).toFloat(),
                    eliteWardenSabotageInterval = o.optDouble("eliteWardenSabotageInterval", d.eliteWardenSabotageInterval.toDouble()).toFloat(),

                    crtScanlineIntensity = o.optDouble("crtScanlineIntensity", d.crtScanlineIntensity.toDouble()).toFloat(),
                    crtCurvatureGlow = o.optDouble("crtCurvatureGlow", d.crtCurvatureGlow.toDouble()).toFloat(),
                    googlyEyeScale = o.optDouble("googlyEyeScale", d.googlyEyeScale.toDouble()).toFloat(),
                    fogStrength = o.optDouble("fogStrength", d.fogStrength.toDouble()).toFloat(),
                    textureVibrancy = o.optDouble("textureVibrancy", d.textureVibrancy.toDouble()).toFloat(),
                    particleIntensity = o.optDouble("particleIntensity", d.particleIntensity.toDouble()).toFloat(),
                    cameraShakeScale = o.optDouble("cameraShakeScale", d.cameraShakeScale.toDouble()).toFloat(),
                    musicVolume = o.optDouble("musicVolume", d.musicVolume.toDouble()).toFloat(),
                    sfxVolume = o.optDouble("sfxVolume", d.sfxVolume.toDouble()).toFloat(),
                    voicePitchScale = o.optDouble("voicePitchScale", d.voicePitchScale.toDouble()).toFloat(),
                    godMode = o.optBoolean("godMode", d.godMode),
                    showHitboxes = o.optBoolean("showHitboxes", d.showHitboxes),
                    showDebugWrench = o.optBoolean("showDebugWrench", d.showDebugWrench)
                )
            }.getOrDefault(DEFAULT)
        }
    }
}
