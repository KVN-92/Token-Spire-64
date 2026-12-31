package com.example.gl3d

import com.example.model.BossMascotType
import com.example.model.EliteWarden
import com.example.model.MallWorldTheme
import com.example.model.MapNode
import com.example.model.NodeType
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-level real-time OpenGL ES 2.0 3D scene builders with painted N64 textures,
 * warm Banjo/Conker atmospheric fog, grounded contact shadows, and animated skylight ceilings:
 * 1. Live 3D Arcade Entrance Lobby Diorama (skylight atrium, sunbeams, turntable, 3D cabinets, Clink)
 * 2. Live 3D Bottom-Up Mall Floor Diorama (Row 0 bottom -> Row 6 Boss Escalator top, world ceilings)
 * 3. Live 3D Cabinet Exterior Stage, Elite Warden Spotlight & Zone Boss Spotlight Stages
 */
object N64SceneRenderers {

    /**
     * Live spinning N64 Banjo/Conker-style 3D Lounge Diorama behind the Title/Lobby menu!
     */
    fun renderLobbyShowcase(ctx: N64DrawCtx, timeSec: Float, aspect: Float, eyeScale: Float) {
        val camAngle = sin(timeSec * 0.35f) * 0.36f
        val skyCol = GlColor(0.09f, 0.04f, 0.22f)
        ctx.beginFrame(
            clearColor = skyCol,
            timeSec = timeSec,
            aspect = aspect,
            fovY = 44f,
            eyeX = sin(camAngle) * 6.9f,
            eyeY = 3.55f + sin(timeSec * 0.7f) * 0.22f,
            eyeZ = cos(camAngle) * 6.9f,
            centerX = 0f,
            centerY = 1.25f,
            centerZ = 0f,
            fogColor = GlColor(0.16f, 0.07f, 0.30f),
            fogStart = 7.5f,
            fogEnd = 22f
        )

        // Vaulted 90s Mall Skylight Atrium Arches overhead!
        for (idx in -1..1) {
            ctx.push()
            ctx.translate(0f, -0.1f, idx * 2.8f - 1.2f)
            ctx.scale(4.8f, 4.1f, 1.2f)
            ctx.drawMesh(ctx.meshes.archRib, GlColor.Chrome, GlColor.Gold, 0.9f, N64Pattern.METALLIC)
            ctx.pop()
        }
        // Overhead glowing neon marquee arch bar & spinning star crests
        ctx.push()
        ctx.translate(0f, 3.72f, -1.6f)
        ctx.scale(4.4f, 0.26f, 0.28f)
        ctx.drawMesh(ctx.meshes.box, GlColor.Magenta, GlColor.Gold, 0.9f, N64Pattern.NEON_CRT, emissive = 0.45f)
        ctx.pop()
        for (side in listOf(-1.8f, 0f, 1.8f)) {
            ctx.push()
            ctx.translate(side, 3.75f, -1.35f)
            ctx.rotate(timeSec * 70f + side * 40f, 0f, 1f, 0f)
            ctx.scale(0.32f)
            ctx.drawMesh(ctx.meshes.star, GlColor.Gold, GlColor.Cream, 1.0f, N64Pattern.METALLIC, emissive = 0.35f)
            ctx.pop()
        }

        // 90s Blacklight Confetti Arcade Carpet Turntable Platform
        ctx.push()
        ctx.translate(0f, -0.32f, 0f)
        ctx.scale(6.4f, 0.56f, 6.4f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor(0.24f, 0.14f, 0.46f), GlColor.Magenta, 0.28f, N64Pattern.MALL_CARPET, uvScale = 2.8f)
        ctx.pop()
        // Outer brushed brass & neon gold stage bezel ring
        ctx.push()
        ctx.translate(0f, -0.02f, 0f)
        ctx.scale(3.22f, 0.36f, 3.22f)
        ctx.drawMesh(ctx.meshes.torus, GlColor.Gold, GlColor.Cyan, 0.95f, N64Pattern.METALLIC)
        ctx.pop()

        // Soft Grounded Contact Shadows under Clink, Cabinets, and Floating Gold Token!
        ctx.drawContactShadow(0f, 0.01f, -0.4f, radiusX = 0.95f, alpha = 0.44f)
        ctx.drawContactShadow(-1.35f, 0.01f, 1.35f, radiusX = 0.85f, alpha = 0.58f)

        // Centerpiece Giant Spinning 3D Gold Quarter hovering above stage!
        ctx.push()
        ctx.translate(0f, 2.38f + sin(timeSec * 2.4f) * 0.18f, -0.4f)
        ctx.scale(1.08f)
        N64CharacterRigs.draw3DGoldenToken(ctx, timeSec, spinSpeed = 75f)
        ctx.pop()

        // Bouncing 3D Clink Velvet Coin-Pouch Buddy front-left!
        ctx.push()
        ctx.translate(-1.35f, 0.95f, 1.35f)
        ctx.rotate(22f, 0f, 1f, 0f)
        ctx.scale(0.88f)
        N64CharacterRigs.draw3DClink(ctx, timeSec, eyeScale)
        ctx.pop()

        // Semi-circle of 3 Living Googly-Eyed 3D Arcade Cabinets behind the stage!
        val cabSpecs = listOf(
            Triple(-2.3f, -1.6f, GlColor.Magenta to GlColor.Cyan),
            Triple(0.0f, -2.35f, GlColor.Cyan to GlColor.Gold),
            Triple(2.3f, -1.6f, GlColor.Orange to GlColor.GlitchLime)
        )
        cabSpecs.forEachIndexed { idx, (cx, cz, cols) ->
            ctx.drawContactShadow(cx, 0.01f, cz, radiusX = 0.92f, radiusZ = 0.88f, alpha = 0.58f)
            ctx.push()
            ctx.translate(cx, 0f, cz)
            ctx.rotate((1 - idx) * 26f, 0f, 1f, 0f)
            ctx.scale(1.05f)
            N64CharacterRigs.draw3DArcadeCabinet(
                ctx = ctx,
                bodyColor = cols.first,
                screenColor = cols.second,
                timeSec = timeSec + idx * 0.9f,
                highlighted = idx == 1,
                eyeScale = eyeScale
            )
            ctx.pop()
        }

        // Orbiting Winged 3D Golden Tickets + Floating Sunbeam Sparkle Motes!
        for (i in 0..2) {
            val a = timeSec * 1.1f + i * 2.094f
            ctx.push()
            ctx.translate(cos(a) * 2.45f, 1.85f + sin(a * 1.8f) * 0.35f, sin(a) * 1.8f)
            ctx.scale(0.62f)
            N64CharacterRigs.draw3DGoldenTicket(ctx, timeSec + i, eyeScale)
            ctx.pop()
        }
        for (m in 0..7) {
            val a = timeSec * 0.55f + m * 0.785f
            val r = 1.6f + (m % 3) * 0.85f
            ctx.push()
            ctx.translate(cos(a) * r, 0.85f + ((timeSec * 0.4f + m * 0.37f) % 2.4f), sin(a) * r * 0.8f)
            ctx.rotate(timeSec * 120f, 0f, 1f, 1f)
            ctx.scale(0.08f)
            ctx.drawMesh(ctx.meshes.octaGem, GlColor.Gold, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.7f)
            ctx.pop()
        }

        // Warm Translucent N64 Mall Skylight Sunbeams sweeping softly across the stage!
        ctx.drawLightBeam(-1.4f, 2.4f, -0.8f, radius = 1.25f, height = 5.4f, tiltDeg = 14f + sin(timeSec * 0.6f) * 4f, color = GlColor(1.0f, 0.88f, 0.56f, 0.14f))
        ctx.drawLightBeam(1.5f, 2.4f, -1.0f, radius = 1.15f, height = 5.4f, tiltDeg = -12f + cos(timeSec * 0.5f) * 4f, color = GlColor(0.24f, 0.90f, 1.0f, 0.12f))
    }

    /**
     * True 3D Perspective Mall Floor Diorama synchronized to the Bottom-Up scrollable Mall Map!
     * scrollFractionFromTop: 1.0 = bottom entrance (Row 0), 0.0 = top boss escalator (Row 6).
     */
    fun renderMallDiorama(
        ctx: N64DrawCtx,
        worldTheme: MallWorldTheme,
        nodes: List<MapNode>,
        reachableIds: Set<String>,
        scrollFractionFromTop: Float,
        timeSec: Float,
        aspect: Float,
        eyeScale: Float
    ) {
        val clearCol = when (worldTheme) {
            MallWorldTheme.NEON_PLAZA -> GlColor(0.09f, 0.05f, 0.24f)
            MallWorldTheme.FOOD_JUNGLE -> GlColor(0.09f, 0.16f, 0.11f)
            MallWorldTheme.ASTRO_DOME -> GlColor(0.04f, 0.07f, 0.22f)
        }
        val fogCol = when (worldTheme) {
            MallWorldTheme.NEON_PLAZA -> GlColor(0.20f, 0.09f, 0.36f)
            MallWorldTheme.FOOD_JUNGLE -> GlColor(0.26f, 0.22f, 0.12f)
            MallWorldTheme.ASTRO_DOME -> GlColor(0.08f, 0.12f, 0.34f)
        }
        val floorCol = when (worldTheme) {
            MallWorldTheme.NEON_PLAZA -> GlColor(0.26f, 0.16f, 0.48f)
            MallWorldTheme.FOOD_JUNGLE -> GlColor(0.68f, 0.46f, 0.26f)
            MallWorldTheme.ASTRO_DOME -> GlColor(0.24f, 0.32f, 0.58f)
        }
        val floorPattern = when (worldTheme) {
            MallWorldTheme.NEON_PLAZA -> N64Pattern.MALL_CARPET
            MallWorldTheme.FOOD_JUNGLE -> N64Pattern.WOODGRAIN
            MallWorldTheme.ASTRO_DOME -> N64Pattern.CHECKER_TILE
        }

        // Row 0 sits at Z = +11.5 (bottom entrance), Row 6 Boss sits at Z = -11.6 (top escalator!)
        val focusZ = -10.5f + scrollFractionFromTop.coerceIn(0f, 1f) * 21.0f
        ctx.beginFrame(
            clearColor = clearCol,
            timeSec = timeSec,
            aspect = aspect,
            fovY = 46f,
            eyeX = sin(timeSec * 0.4f) * 0.32f,
            eyeY = 6.2f,
            eyeZ = focusZ + 8.6f,
            centerX = 0f,
            centerY = 0.7f,
            centerZ = focusZ - 1.4f,
            fogColor = fogCol,
            fogStart = 12f,
            fogEnd = 33f
        )

        // Long Painted 3D Mall Promenade Carpet / Jungle Boardwalk / Astro Checker Walkway
        ctx.push()
        ctx.translate(0f, -0.25f, 0f)
        ctx.scale(9.4f, 0.5f, 34f)
        ctx.drawMesh(ctx.meshes.box, floorCol, GlColor.Cyan, 0.28f, floorPattern, uvScale = 3.2f)
        ctx.pop()

        // Glowing Center Upward Pathway Runner Strip guiding player bottom -> top!
        for (chevron in -3..3) {
            val cz = chevron * 3.8f
            val pulse = 0.35f + 0.35f * sin(timeSec * 4.5f - chevron * 0.9f)
            ctx.push()
            ctx.translate(0f, 0.02f, cz)
            ctx.scale(0.55f, 0.03f, 0.55f)
            ctx.drawMesh(ctx.meshes.wedge, GlColor.Gold, GlColor.Cream, 0.8f, N64Pattern.NEON_CRT, emissive = pulse)
            ctx.pop()
        }

        // Animated World-Themed Overhead Mall Skylights, Signs & Corridor Architecture!
        renderMallOverheadSkylights(ctx, worldTheme, timeSec)

        // Glowing Neon Side Railings & World-Themed 3D Environmental Props flanking the mall!
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 4.65f, 0.26f, 0f)
            ctx.scale(0.26f, 0.48f, 34f)
            val railCol = when (worldTheme) {
                MallWorldTheme.NEON_PLAZA -> GlColor.Magenta
                MallWorldTheme.FOOD_JUNGLE -> GlColor.Orange
                MallWorldTheme.ASTRO_DOME -> GlColor.Cyan
            }
            ctx.drawMesh(ctx.meshes.box, railCol, GlColor.Gold, 0.75f, N64Pattern.NEON_CRT, emissive = 0.25f)
            ctx.pop()

            for (rowProp in -3..3) {
                val pz = rowProp * 4.2f
                ctx.drawContactShadow(side * 3.85f, 0.01f, pz, radiusX = 0.65f, alpha = 0.50f)
                ctx.push()
                ctx.translate(side * 3.85f, 0f, pz)
                when (worldTheme) {
                    MallWorldTheme.NEON_PLAZA -> {
                        // Potted 90s Mall Palm / Neon Lamp Pillar!
                        ctx.push()
                        ctx.translate(0f, 0.35f, 0f)
                        ctx.scale(0.46f, 0.68f, 0.46f)
                        ctx.drawMesh(ctx.meshes.taperedCyl, GlColor.Magenta, GlColor.Gold, 0.6f, N64Pattern.CARNIVAL_STRIPES)
                        ctx.pop()
                        ctx.push()
                        ctx.translate(0f, 1.35f, 0f)
                        ctx.scale(0.18f, 1.55f, 0.18f)
                        ctx.drawMesh(ctx.meshes.cylinder, GlColor.WarmWood, GlColor.Gold, 0.3f, N64Pattern.WOODGRAIN)
                        ctx.pop()
                        // Frond canopy
                        for (f in 0..3) {
                            ctx.push()
                            ctx.translate(0f, 2.22f, 0f)
                            ctx.rotate(f * 90f + sin(timeSec * 2.2f + pz) * 6f, 0f, 1f, 0f)
                            ctx.rotate(-22f, 0f, 0f, 1f)
                            ctx.scale(0.68f, 0.24f, 0.35f)
                            ctx.drawMesh(ctx.meshes.wing, GlColor.VictoryGreen, GlColor.Cyan, 0.5f)
                            ctx.pop()
                        }
                    }
                    MallWorldTheme.FOOD_JUNGLE -> {
                        // Carved Tiki Torch Totem + Spotted Banjo Toadstool beside it!
                        ctx.push()
                        ctx.translate(0f, 1.0f, 0f)
                        ctx.scale(0.44f, 2.0f, 0.44f)
                        ctx.drawMesh(ctx.meshes.cylinder, GlColor.DarkWood, GlColor.Orange, 0.35f, N64Pattern.WOODGRAIN)
                        ctx.pop()
                        ctx.push()
                        ctx.translate(0f, 2.28f, 0f)
                        ctx.scale(0.34f + sin(timeSec * 10f + pz) * 0.06f, 0.55f, 0.34f)
                        ctx.drawMesh(ctx.meshes.cone, GlColor.Gold, GlColor.BombRed, 1.0f, N64Pattern.NEON_CRT, emissive = 0.6f)
                        ctx.pop()
                        // Spotted toadstool mushroom at base
                        ctx.push()
                        ctx.translate(-side * 0.45f, 0.36f, 0.35f)
                        ctx.scale(0.42f, 0.32f, 0.42f)
                        ctx.drawMesh(ctx.meshes.hemisphere, GlColor.BombRed, GlColor.Cream, 0.7f, N64Pattern.MUSHROOM_SPOTS)
                        ctx.pop()
                    }
                    MallWorldTheme.ASTRO_DOME -> {
                        // Orbiting Floating Mini-Saturn Planet Lamp!
                        val bob = 1.65f + sin(timeSec * 2.2f + pz) * 0.22f
                        ctx.push()
                        ctx.translate(0f, bob, 0f)
                        ctx.scale(0.46f)
                        ctx.drawMesh(ctx.meshes.sphere, GlColor.Cyan, GlColor.Magenta, 0.9f, N64Pattern.STARFIELD)
                        ctx.pop()
                        ctx.push()
                        ctx.translate(0f, bob, 0f)
                        ctx.rotate(24f, 1f, 0f, 1f)
                        ctx.rotate(timeSec * 55f, 0f, 1f, 0f)
                        ctx.scale(0.72f, 0.14f, 0.72f)
                        ctx.drawMesh(ctx.meshes.torus, GlColor.Gold, GlColor.Cyan, 1.0f, N64Pattern.METALLIC, emissive = 0.3f)
                        ctx.pop()
                    }
                }
                ctx.pop()
            }
        }

        // Glowing 3D Escalator Rising Behind Row 6 Boss at Z = -14.5!
        for (step in 0..5) {
            ctx.push()
            ctx.translate(0f, 0.28f + step * 0.34f, -13.5f - step * 0.65f)
            ctx.scale(3.2f, 0.24f, 0.56f)
            ctx.drawMesh(ctx.meshes.box, GlColor.Chrome, GlColor.Cyan, 0.92f, N64Pattern.METALLIC)
            ctx.pop()
        }

        // Render Every Map Node with Grounded Contact Shadows + Distinct 3D Booths / Cabinets / Wardens!
        nodes.forEach { node ->
            val nx = (node.lane - 1) * 2.25f
            val nz = 11.5f - node.row * 3.85f
            val isReachable = node.id in reachableIds

            // Grounded Banjo/Conker contact shadow beneath every single node!
            val shadowR = when (node.type) {
                NodeType.ZONE_BOSS -> 1.45f
                NodeType.ELITE_CABINET -> 1.08f
                else -> 0.88f
            }
            ctx.drawContactShadow(nx, 0.015f, nz, radiusX = shadowR, radiusZ = shadowR * 0.92f, alpha = 0.58f)

            ctx.push()
            ctx.translate(nx, 0f, nz)
            when (node.type) {
                NodeType.ZONE_BOSS -> {
                    ctx.translate(0f, 1.42f, 0f)
                    ctx.scale(1.02f)
                    N64CharacterRigs.draw3DBossRig(
                        ctx = ctx,
                        bossType = worldTheme.bossType,
                        timeSec = timeSec,
                        shieldActive = false,
                        glitchActive = false,
                        eyeScale = eyeScale
                    )
                }
                NodeType.PRIZE_COUNTER -> {
                    // Distinct Striped Carnival 3D Prize Counter Booth with Brass Awning!
                    draw3DPrizeCounterBooth(ctx, timeSec, isReachable, node.cleared, eyeScale)
                }
                NodeType.FOOD_COURT -> {
                    // Distinct Painted-Brick 3D Food-Court Pizza Oven Booth!
                    draw3DPizzaOvenBooth(ctx, timeSec, isReachable, node.cleared, eyeScale)
                }
                NodeType.MYSTERY_EVENT -> {
                    // Spinning Mystery Star Pedestal with floating gem halo!
                    ctx.push()
                    ctx.translate(0f, 0.36f, 0f)
                    ctx.scale(0.72f, 0.72f, 0.72f)
                    ctx.drawMesh(ctx.meshes.cylinder, GlColor.VelvetPurple, GlColor.GlitchLime, 0.65f, N64Pattern.CARNIVAL_STRIPES)
                    ctx.pop()
                    ctx.push()
                    ctx.translate(0f, 1.28f + sin(timeSec * 4f) * 0.14f, 0f)
                    ctx.rotate(timeSec * 90f, 0f, 1f, 0f)
                    ctx.scale(0.56f)
                    ctx.drawMesh(ctx.meshes.star, GlColor.GlitchLime, GlColor.Gold, 1.0f, N64Pattern.METALLIC, emissive = 0.35f)
                    ctx.pop()
                    if (isReachable) {
                        ctx.push()
                        ctx.translate(0f, 0.08f, 0f)
                        ctx.scale(0.84f + sin(timeSec * 6f) * 0.08f, 0.22f, 0.84f + sin(timeSec * 6f) * 0.08f)
                        ctx.drawMesh(ctx.meshes.torus, GlColor.Gold, GlColor.Cream, 1.0f, N64Pattern.NEON_CRT, emissive = 0.5f)
                        ctx.pop()
                    }
                }
                NodeType.ELITE_CABINET -> {
                    ctx.scale(1.12f)
                    N64CharacterRigs.draw3DArcadeCabinet(
                        ctx, GlColor.Orange, GlColor.BombRed, timeSec, isReachable, node.cleared, eyeScale
                    )
                    if (!node.cleared && node.warden != null) {
                        ctx.push()
                        ctx.translate(0f, 2.38f, 0.15f)
                        ctx.scale(0.58f)
                        N64CharacterRigs.draw3DEliteWardenRig(ctx, node.warden, timeSec, sabotageActive = isReachable, eyeScale = eyeScale)
                        ctx.pop()
                    }
                }
                NodeType.CABINET -> {
                    N64CharacterRigs.draw3DArcadeCabinet(
                        ctx, GlColor.Magenta, GlColor.Cyan, timeSec, isReachable, node.cleared, eyeScale
                    )
                }
            }
            ctx.pop()
        }
    }

    private fun renderMallOverheadSkylights(ctx: N64DrawCtx, worldTheme: MallWorldTheme, timeSec: Float) {
        for (bay in -2..2) {
            val az = bay * 6.2f
            when (worldTheme) {
                MallWorldTheme.NEON_PLAZA -> {
                    // Vaulted Chrome Skylight Arch Rib + Neon Sign Bar + Spinning Mall Fan
                    ctx.push()
                    ctx.translate(0f, 0.1f, az)
                    ctx.scale(5.2f, 4.6f, 1.25f)
                    ctx.drawMesh(ctx.meshes.archRib, GlColor.Chrome, GlColor.Cyan, 0.9f, N64Pattern.METALLIC)
                    ctx.pop()

                    // Hanging Glowing Mall Neon Sign Beam
                    ctx.push()
                    ctx.translate(0f, 4.15f, az)
                    ctx.scale(3.6f, 0.28f, 0.25f)
                    val signCol = if (bay % 2 == 0) GlColor.Magenta else GlColor.Cyan
                    ctx.drawMesh(ctx.meshes.box, signCol, GlColor.Gold, 0.9f, N64Pattern.NEON_CRT, emissive = 0.55f)
                    ctx.pop()

                    // Soft warm skylight sunbeam slanting into the arcade aisle
                    if (bay % 2 == 0) {
                        ctx.drawLightBeam(
                            x = if (bay == 0) 0f else (bay * 0.9f),
                            y = 2.6f,
                            z = az,
                            radius = 1.45f,
                            height = 5.6f,
                            tiltDeg = 10f,
                            color = GlColor(1.0f, 0.90f, 0.65f, 0.10f)
                        )
                    }
                }
                MallWorldTheme.FOOD_JUNGLE -> {
                    // Warm Wooden Tiki Canopy Arch + Swaying Glowing Tiki Lanterns!
                    ctx.push()
                    ctx.translate(0f, 0.2f, az)
                    ctx.scale(5.3f, 4.5f, 1.4f)
                    ctx.drawMesh(ctx.meshes.archRib, GlColor.WarmWood, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
                    ctx.pop()
                    val sway = sin(timeSec * 2.4f + bay) * 10f
                    for (side in listOf(-2.0f, 2.0f)) {
                        ctx.push()
                        ctx.translate(side, 3.55f, az)
                        ctx.rotate(sway, 0f, 0f, 1f)
                        ctx.scale(0.32f, 0.44f, 0.32f)
                        ctx.drawMesh(ctx.meshes.octaGem, GlColor.Orange, GlColor.Gold, 1.0f, N64Pattern.NEON_CRT, emissive = 0.65f)
                        ctx.pop()
                    }
                    if (bay % 2 == 0) {
                        ctx.drawLightBeam(0f, 2.5f, az, radius = 1.6f, height = 5.4f, tiltDeg = -8f, color = GlColor(1.0f, 0.78f, 0.34f, 0.12f))
                    }
                }
                MallWorldTheme.ASTRO_DOME -> {
                    // Curved Cosmic Starfield Canopy & Pulsing Hologram Arches!
                    ctx.push()
                    ctx.translate(0f, 0.1f, az)
                    ctx.scale(5.4f, 4.8f, 1.2f)
                    ctx.drawMesh(ctx.meshes.archRib, GlColor.Cyan, GlColor.Magenta, 1.0f, N64Pattern.NEON_CRT, emissive = 0.38f)
                    ctx.pop()
                    ctx.push()
                    ctx.translate(sin(timeSec + bay) * 1.4f, 4.1f, az)
                    ctx.rotate(timeSec * 65f + bay * 30f, 0f, 1f, 0f)
                    ctx.scale(0.36f)
                    ctx.drawMesh(ctx.meshes.star, GlColor.Gold, GlColor.Cyan, 1.0f, N64Pattern.STARFIELD, emissive = 0.55f)
                    ctx.pop()
                }
            }
        }
    }

    private fun draw3DPrizeCounterBooth(ctx: N64DrawCtx, timeSec: Float, highlighted: Boolean, cleared: Boolean, eyeScale: Float) {
        ctx.push()
        if (highlighted) ctx.translate(0f, kotlin.math.abs(sin(timeSec * 4.8f)) * 0.10f, 0f)
        // Velvet counter base
        ctx.push()
        ctx.translate(0f, 0.42f, 0f)
        ctx.scale(1.12f, 0.82f, 0.76f)
        ctx.drawMesh(ctx.meshes.box, if (cleared) GlColor.CabinetPlum else GlColor.Teal, GlColor.Gold, 0.45f, N64Pattern.WOODGRAIN)
        ctx.pop()
        // Striped carnival awning canopy
        ctx.push()
        ctx.translate(0f, 1.42f, 0.05f)
        ctx.scale(1.26f, 0.36f, 0.88f)
        ctx.drawMesh(ctx.meshes.wedge, if (cleared) GlColor.CabinetPlum else GlColor.Gold, GlColor.Cream, 0.7f, N64Pattern.CARNIVAL_STRIPES)
        ctx.pop()
        // Side brass poles
        for (side in listOf(-0.48f, 0.48f)) {
            ctx.push()
            ctx.translate(side, 1.05f, 0.30f)
            ctx.scale(0.08f, 0.75f, 0.08f)
            ctx.drawMesh(ctx.meshes.cylinder, GlColor.Brass, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
            ctx.pop()
        }
        // Spinning gold token prize trophy on counter
        ctx.push()
        ctx.translate(0f, 1.08f, 0.06f)
        ctx.scale(0.32f)
        N64CharacterRigs.draw3DGoldenToken(ctx, timeSec, spinSpeed = 110f)
        ctx.pop()
        // Friendly eyes on awning
        ctx.push()
        ctx.translate(0f, 1.42f, 0.46f)
        N64CharacterRigs.drawGooglyEyes3D(ctx, spacing = 0.32f * eyeScale, radius = 0.11f * eyeScale, lidColor = GlColor.Gold)
        ctx.pop()
        if (highlighted) {
            ctx.push()
            ctx.translate(0f, 0.06f, 0f)
            val p = 0.86f + sin(timeSec * 6f) * 0.08f
            ctx.scale(p, 0.22f, p)
            ctx.drawMesh(ctx.meshes.torus, GlColor.Gold, GlColor.Cream, 1.0f, N64Pattern.NEON_CRT, emissive = 0.5f)
            ctx.pop()
        }
        ctx.pop()
    }

    private fun draw3DPizzaOvenBooth(ctx: N64DrawCtx, timeSec: Float, highlighted: Boolean, cleared: Boolean, eyeScale: Float) {
        ctx.push()
        if (highlighted) ctx.translate(0f, kotlin.math.abs(sin(timeSec * 4.5f)) * 0.10f, 0f)
        // Painted brick oven dome!
        ctx.push()
        ctx.translate(0f, 0.45f, 0f)
        ctx.scale(0.95f, 0.88f, 0.85f)
        ctx.drawMesh(ctx.meshes.box, if (cleared) GlColor.CabinetPlum else GlColor.Orange, GlColor.Gold, 0.35f, N64Pattern.BRICK_WALL)
        ctx.pop()
        ctx.push()
        ctx.translate(0f, 0.90f, 0f)
        ctx.scale(0.68f, 0.62f, 0.68f)
        ctx.drawMesh(ctx.meshes.hemisphere, if (cleared) GlColor.CabinetPlum else GlColor.BombRed, GlColor.Gold, 0.45f, N64Pattern.BRICK_WALL)
        ctx.pop()
        // Glowing warm pizza hearth window
        ctx.push()
        ctx.translate(0f, 0.54f, 0.42f)
        ctx.scale(0.52f, 0.38f, 0.08f)
        ctx.drawMesh(ctx.meshes.box, GlColor.Gold, GlColor.Orange, 1.0f, N64Pattern.NEON_CRT, emissive = 0.7f)
        ctx.pop()
        // Chimney stack
        ctx.push()
        ctx.translate(0.32f, 1.55f, -0.15f)
        ctx.scale(0.18f, 0.55f, 0.18f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.Charcoal, GlColor.Orange, 0.5f)
        ctx.pop()
        // Googly eyes on dome
        ctx.push()
        ctx.translate(0f, 1.15f, 0.52f)
        N64CharacterRigs.drawGooglyEyes3D(ctx, spacing = 0.30f * eyeScale, radius = 0.11f * eyeScale, lidColor = GlColor.VictoryGreen)
        ctx.pop()
        if (highlighted) {
            ctx.push()
            ctx.translate(0f, 0.06f, 0f)
            val p = 0.84f + sin(timeSec * 6f) * 0.08f
            ctx.scale(p, 0.22f, p)
            ctx.drawMesh(ctx.meshes.torus, GlColor.VictoryGreen, GlColor.Cream, 1.0f, N64Pattern.NEON_CRT, emissive = 0.5f)
            ctx.pop()
        }
        ctx.pop()
    }

    /**
     * Live 3D Boss Spotlight Stage (used in Boss Intro Card & Boss Arena Header!).
     */
    fun renderBossSpotlight(
        ctx: N64DrawCtx,
        bossType: BossMascotType,
        shieldActive: Boolean,
        glitchActive: Boolean,
        timeSec: Float,
        aspect: Float,
        eyeScale: Float
    ) {
        ctx.beginFrame(
            clearColor = GlColor(0.10f, 0.03f, 0.18f),
            timeSec = timeSec,
            aspect = aspect,
            fovY = 42f,
            eyeX = sin(timeSec * 0.9f) * 0.9f,
            eyeY = 0.88f,
            eyeZ = 4.3f,
            centerX = 0f,
            centerY = 0.15f,
            centerZ = 0f,
            fogColor = GlColor(0.18f, 0.05f, 0.24f),
            fogStart = 5.5f,
            fogEnd = 16f
        )
        // Spotlight floor pedestal + soft shadow + warm spotlight cone
        ctx.push()
        ctx.translate(0f, -1.25f, 0f)
        ctx.scale(2.4f, 0.28f, 2.4f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.CabinetPlum, GlColor.BombRed, 0.6f, N64Pattern.CHECKER_TILE)
        ctx.pop()
        ctx.drawContactShadow(0f, -1.09f, 0f, radiusX = 1.2f, alpha = 0.62f)
        ctx.drawLightBeam(0f, 0.6f, -0.3f, radius = 1.4f, height = 4.2f, tiltDeg = 0f, color = GlColor(1.0f, 0.35f, 0.35f, 0.14f))

        N64CharacterRigs.draw3DBossRig(
            ctx = ctx,
            bossType = bossType,
            timeSec = timeSec,
            shieldActive = shieldActive,
            glitchActive = glitchActive,
            eyeScale = eyeScale
        )
    }

    /**
     * Live 3D Elite Mini-Boss Warden Spotlight Stage (used in Elite Briefing, Gameplay Header & 1-of-3 Relic Draft!).
     */
    fun renderEliteWardenSpotlight(
        ctx: N64DrawCtx,
        warden: EliteWarden,
        sabotageActive: Boolean,
        timeSec: Float,
        aspect: Float,
        eyeScale: Float
    ) {
        ctx.beginFrame(
            clearColor = GlColor(0.12f, 0.04f, 0.20f),
            timeSec = timeSec,
            aspect = aspect,
            fovY = 42f,
            eyeX = sin(timeSec * 1.1f) * 0.85f,
            eyeY = 0.78f,
            eyeZ = 3.7f,
            centerX = 0f,
            centerY = 0.18f,
            centerZ = 0f,
            fogColor = GlColor(0.22f, 0.08f, 0.24f),
            fogStart = 5f,
            fogEnd = 15f
        )
        ctx.push()
        ctx.translate(0f, -1.15f, 0f)
        ctx.scale(2.0f, 0.24f, 2.0f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.CabinetPlum, GlColor.Orange, 0.7f, N64Pattern.MALL_CARPET)
        ctx.pop()
        ctx.drawContactShadow(0f, -1.01f, 0f, radiusX = 0.95f, alpha = 0.58f)
        ctx.drawLightBeam(0f, 0.6f, -0.2f, radius = 1.2f, height = 3.8f, tiltDeg = 6f, color = GlColor(1.0f, 0.64f, 0.18f, 0.16f))

        N64CharacterRigs.draw3DEliteWardenRig(
            ctx = ctx,
            warden = warden,
            timeSec = timeSec,
            sabotageActive = sabotageActive,
            eyeScale = eyeScale
        )
    }

    /**
     * Live 3D Living Arcade Cabinet Exterior Briefing Showcase!
     */
    fun renderCabinetExterior(
        ctx: N64DrawCtx,
        isElite: Boolean,
        timeSec: Float,
        aspect: Float,
        eyeScale: Float
    ) {
        ctx.beginFrame(
            clearColor = GlColor(0.09f, 0.04f, 0.22f),
            timeSec = timeSec,
            aspect = aspect,
            fovY = 40f,
            eyeX = sin(timeSec * 1.1f) * 1.25f,
            eyeY = 1.50f,
            eyeZ = 3.65f,
            centerX = 0f,
            centerY = 1.0f,
            centerZ = 0f,
            fogColor = GlColor(0.18f, 0.08f, 0.32f),
            fogStart = 5.5f,
            fogEnd = 16f
        )
        // Painted carpet spotlight platform + grounded shadow + skylight beam
        ctx.push()
        ctx.translate(0f, -0.18f, 0f)
        ctx.scale(2.2f, 0.32f, 2.2f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor(0.24f, 0.14f, 0.44f), GlColor.Gold, 0.4f, N64Pattern.MALL_CARPET)
        ctx.pop()
        ctx.drawContactShadow(0f, 0.01f, 0f, radiusX = 0.92f, alpha = 0.60f)
        ctx.drawLightBeam(0f, 1.8f, -0.2f, radius = 1.2f, height = 4.2f, tiltDeg = 8f, color = GlColor(1.0f, 0.90f, 0.58f, 0.14f))

        N64CharacterRigs.draw3DArcadeCabinet(
            ctx = ctx,
            bodyColor = if (isElite) GlColor.Orange else GlColor.Magenta,
            screenColor = if (isElite) GlColor.BombRed else GlColor.Cyan,
            timeSec = timeSec,
            highlighted = true,
            eyeScale = eyeScale
        )
    }
}
