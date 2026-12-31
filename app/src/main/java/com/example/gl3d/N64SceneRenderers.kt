package com.example.gl3d

import com.example.model.BossMascotType
import com.example.model.EliteWarden
import com.example.model.MallWorldTheme
import com.example.model.MapNode
import com.example.model.NodeType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Warm Rareware Banjo-Kazooie / Banjo-Tooie / Conker's Bad Fur Day OpenGL ES 2.0 3D Scenes:
 * - Sunlit 3D painted Sky Domes with drifting clouds
 * - Spiral Mountain grass-to-cobble dual-texture blended plazas & cozy honey-oak timber architecture
 * - Live dynamic colored point lights (warm brass lanterns, golden torches, hearth glow)
 * - Grounded height-reactive contact shadows & animated friendly NPCs!
 */
object N64SceneRenderers {

    /**
     * Sunlit Rareware Storybook Arcade Atrium Diorama for the Title/Lobby screen!
     */
    fun renderLobbyShowcase(ctx: N64DrawCtx, timeSec: Float, aspect: Float, eyeScale: Float) {
        val camAngle = sin(timeSec * 0.34f) * 0.34f
        ctx.beginFrame(
            clearColor = GlColor(0.32f, 0.64f, 0.92f),
            timeSec = timeSec,
            aspect = aspect,
            fovY = 44f,
            eyeX = sin(camAngle) * 6.8f,
            eyeY = 3.45f + sin(timeSec * 0.65f) * 0.20f,
            eyeZ = cos(camAngle) * 6.8f,
            centerX = 0f,
            centerY = 1.25f,
            centerZ = 0f,
            fogColor = GlColor(0.95f, 0.84f, 0.62f),
            fogStart = 11f,
            fogEnd = 34f
        )

        // 3D Painted Rareware Sunny Sky Dome + drifting fluffy clouds!
        ctx.drawSkyDome(
            timeSec = timeSec,
            zenithColor = GlColor(0.20f, 0.56f, 0.94f),
            horizonColor = GlColor(1.0f, 0.87f, 0.60f),
            cloudPuffs = 7
        )

        // 2 Conker-style live dynamic colored point lights (warm golden lantern + glowing marquee)
        ctx.setPointLight(0, -2.1f, 2.8f, 1.8f, GlColor(1.0f, 0.78f, 0.34f), radius = 9.0f)
        ctx.setPointLight(1, 2.2f, 2.6f, -1.2f, GlColor(0.98f, 0.60f, 0.26f), radius = 8.5f)

        // Carved Honey-Oak Timber Atrium Skylight Arches overhead!
        for (idx in -1..1) {
            ctx.push()
            ctx.translate(0f, -0.1f, idx * 2.8f - 1.2f)
            ctx.scale(4.9f, 4.1f, 1.25f)
            ctx.drawMesh(ctx.meshes.archRib, GlColor.HoneyOak, GlColor.JiggyGold, 0.5f, N64Pattern.WOODGRAIN)
            ctx.pop()
        }
        // Brass & Crimson Carnival Marquee Crossbeam with spinning Jiggy stars!
        ctx.push()
        ctx.translate(0f, 3.72f, -1.6f)
        ctx.scale(4.4f, 0.28f, 0.30f)
        ctx.drawMesh(ctx.meshes.box, GlColor.KazooieRed, GlColor.JiggyGold, 0.8f, N64Pattern.CARNIVAL_STRIPES)
        ctx.pop()
        for (side in listOf(-1.8f, 0f, 1.8f)) {
            ctx.push()
            ctx.translate(side, 3.75f, -1.35f)
            ctx.rotate(timeSec * 72f + side * 40f, 0f, 1f, 0f)
            ctx.scale(0.34f)
            ctx.drawMesh(ctx.meshes.star, GlColor.JiggyGold, GlColor.Cream, 1.0f, N64Pattern.METALLIC, emissive = 0.28f)
            ctx.pop()
        }

        // Surrounding Spiral Mountain Emerald Grass Hill Ring (dual-texture blended with mossy cobble!)
        ctx.push()
        ctx.translate(0f, -0.62f, 0f)
        ctx.scale(18f, 0.52f, 18f)
        ctx.drawMesh(
            mesh = ctx.meshes.cylinder,
            color = GlColor.SpiralEmerald,
            rimColor = GlColor.WarmGold,
            specStrength = 0.18f,
            pattern = N64Pattern.GRASS_DIRT,
            uvScale = 5.5f,
            secondaryPattern = N64Pattern.MOSSY_STONE,
            blendMix = 0.32f
        )
        ctx.pop()

        // Cozy Storybook Mossy Cobblestone + Honey-Oak Turntable Plaza!
        ctx.push()
        ctx.translate(0f, -0.32f, 0f)
        ctx.scale(6.6f, 0.58f, 6.6f)
        ctx.drawMesh(
            mesh = ctx.meshes.cylinder,
            color = GlColor(0.92f, 0.82f, 0.68f),
            rimColor = GlColor.JiggyGold,
            specStrength = 0.32f,
            pattern = N64Pattern.MOSSY_STONE,
            uvScale = 2.8f,
            secondaryPattern = N64Pattern.MALL_CARPET,
            blendMix = 0.38f
        )
        ctx.pop()
        // Gleaming Hammered Brass Stage Bezel Ring (MatCap reflective!)
        ctx.push()
        ctx.translate(0f, -0.02f, 0f)
        ctx.scale(3.30f, 0.36f, 3.30f)
        ctx.drawMesh(ctx.meshes.torus, GlColor.Brass, GlColor.Cream, 1.0f, N64Pattern.METALLIC, reflectivity = 0.62f)
        ctx.pop()

        // Height-Reactive Grounded Shadows!
        val tokenY = 2.38f + sin(timeSec * 2.4f) * 0.18f
        ctx.drawHeightShadow(0f, 0.0f, -0.4f, heightAboveFloor = tokenY * 0.6f, baseRadius = 1.05f, baseAlpha = 0.52f)
        ctx.drawContactShadow(-1.45f, 0.01f, 1.35f, radiusX = 0.85f, alpha = 0.58f)
        ctx.drawContactShadow(1.65f, 0.01f, 1.25f, radiusX = 0.72f, alpha = 0.55f)

        // Centerpiece Giant Gleaming 3D Gold Quarter hovering above stage!
        ctx.push()
        ctx.translate(0f, tokenY, -0.4f)
        ctx.scale(1.10f)
        N64CharacterRigs.draw3DGoldenToken(ctx, timeSec, spinSpeed = 75f)
        ctx.pop()

        // Bouncing 3D Clink Velvet Coin-Pouch Buddy front-left!
        ctx.push()
        ctx.translate(-1.45f, 0.95f, 1.35f)
        ctx.rotate(24f, 0f, 1f, 0f)
        ctx.scale(0.88f)
        N64CharacterRigs.draw3DClink(ctx, timeSec, eyeScale)
        ctx.pop()

        // Friendly Barnaby the Arcade Bear waving front-right!
        ctx.push()
        ctx.translate(1.65f, 0.72f, 1.25f)
        ctx.rotate(-28f, 0f, 1f, 0f)
        ctx.scale(0.86f)
        N64CharacterRigs.draw3DFriendlyNpcCritter(ctx, npcIndex = 0, timeSec = timeSec, eyeScale = eyeScale)
        ctx.pop()

        // Semi-circle of 3 Warm Storybook Living Arcade Cabinets!
        val cabSpecs = listOf(
            Triple(-2.35f, -1.6f, GlColor.KazooieRed to GlColor.JiggyGold),
            Triple(0.0f, -2.40f, GlColor.BanjoCobalt to GlColor.Cream),
            Triple(2.35f, -1.6f, GlColor.TavernAmber to GlColor.HoneyLeaf)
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

        // Orbiting Winged Golden Tickets + Floating Honeycomb Sparkle Motes!
        for (i in 0..2) {
            val a = timeSec * 1.05f + i * 2.094f
            ctx.push()
            ctx.translate(cos(a) * 2.55f, 1.90f + sin(a * 1.8f) * 0.34f, sin(a) * 1.85f)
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
            ctx.scale(0.09f)
            ctx.drawMesh(ctx.meshes.octaGem, GlColor.JiggyGold, GlColor.Cream, 1.0f, N64Pattern.METALLIC, emissive = 0.45f)
            ctx.pop()
        }

        // Warm Afternoon Storybook Sunbeams slanting through the timber skylight!
        ctx.drawLightBeam(-1.4f, 2.4f, -0.8f, radius = 1.35f, height = 5.5f, tiltDeg = 14f + sin(timeSec * 0.6f) * 4f, color = GlColor(1.0f, 0.90f, 0.58f, 0.14f))
        ctx.drawLightBeam(1.5f, 2.4f, -1.0f, radius = 1.20f, height = 5.5f, tiltDeg = -10f + cos(timeSec * 0.5f) * 4f, color = GlColor(1.0f, 0.82f, 0.46f, 0.11f))
    }

    /**
     * Sunlit Rareware 3D Perspective Mall Floor Diorama behind the Illustrated Landmark Mall Map!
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
        val skyZenith = when (worldTheme) {
            MallWorldTheme.NEON_PLAZA -> GlColor(0.24f, 0.58f, 0.92f)
            MallWorldTheme.FOOD_JUNGLE -> GlColor(0.26f, 0.64f, 0.54f)
            MallWorldTheme.ASTRO_DOME -> GlColor(0.14f, 0.24f, 0.56f)
        }
        val skyHorizon = when (worldTheme) {
            MallWorldTheme.NEON_PLAZA -> GlColor(1.0f, 0.86f, 0.58f)
            MallWorldTheme.FOOD_JUNGLE -> GlColor(0.98f, 0.84f, 0.50f)
            MallWorldTheme.ASTRO_DOME -> GlColor(0.54f, 0.48f, 0.78f)
        }
        val floorCol = when (worldTheme) {
            MallWorldTheme.NEON_PLAZA -> GlColor(0.86f, 0.76f, 0.62f)
            MallWorldTheme.FOOD_JUNGLE -> GlColor(0.76f, 0.54f, 0.30f)
            MallWorldTheme.ASTRO_DOME -> GlColor(0.68f, 0.62f, 0.56f)
        }
        val floorPattern = when (worldTheme) {
            MallWorldTheme.NEON_PLAZA -> N64Pattern.MOSSY_STONE
            MallWorldTheme.FOOD_JUNGLE -> N64Pattern.WOODGRAIN
            MallWorldTheme.ASTRO_DOME -> N64Pattern.CHECKER_TILE
        }
        val secondaryFloor = when (worldTheme) {
            MallWorldTheme.NEON_PLAZA -> N64Pattern.GRASS_DIRT
            MallWorldTheme.FOOD_JUNGLE -> N64Pattern.GRASS_DIRT
            MallWorldTheme.ASTRO_DOME -> N64Pattern.HONEYCOMB_BRASS
        }

        val focusZ = -10.5f + scrollFractionFromTop.coerceIn(0f, 1f) * 21.0f
        ctx.beginFrame(
            clearColor = skyZenith,
            timeSec = timeSec,
            aspect = aspect,
            fovY = 46f,
            eyeX = sin(timeSec * 0.38f) * 0.30f,
            eyeY = 6.2f,
            eyeZ = focusZ + 8.6f,
            centerX = 0f,
            centerY = 0.7f,
            centerZ = focusZ - 1.4f,
            fogColor = skyHorizon,
            fogStart = 14f,
            fogEnd = 36f
        )

        ctx.drawSkyDome(timeSec, zenithColor = skyZenith, horizonColor = skyHorizon, cloudPuffs = 6)

        // Warm walking lantern point lights following the player's scrolled corridor view!
        ctx.setPointLight(0, -3.2f, 2.8f, focusZ + 2.0f, GlColor(1.0f, 0.80f, 0.38f), radius = 11f)
        ctx.setPointLight(1, 3.2f, 2.8f, focusZ - 3.5f, GlColor(1.0f, 0.68f, 0.30f), radius = 11f)

        // Wide Spiral Mountain Emerald Meadows flanking the promenade!
        ctx.push()
        ctx.translate(0f, -0.58f, 0f)
        ctx.scale(26f, 0.45f, 40f)
        ctx.drawMesh(ctx.meshes.box, GlColor.SpiralEmerald, GlColor.WarmGold, 0.2f, N64Pattern.GRASS_DIRT, uvScale = 6.0f)
        ctx.pop()

        // Dual-Texture Blended Storybook Boardwalk / Cobble Promenade!
        ctx.push()
        ctx.translate(0f, -0.25f, 0f)
        ctx.scale(9.6f, 0.5f, 35f)
        ctx.drawMesh(
            mesh = ctx.meshes.box,
            color = floorCol,
            rimColor = GlColor.JiggyGold,
            specStrength = 0.28f,
            pattern = floorPattern,
            uvScale = 3.2f,
            secondaryPattern = secondaryFloor,
            blendMix = 0.35f
        )
        ctx.pop()

        // Warm Timber Arches & World-Themed Storybook Props!
        renderMallOverheadSkylights(ctx, worldTheme, timeSec)

        for (side in listOf(-1f, 1f)) {
            // Carved Honey-Oak Promenade Railings
            ctx.push()
            ctx.translate(side * 4.75f, 0.28f, 0f)
            ctx.scale(0.30f, 0.52f, 35f)
            ctx.drawMesh(ctx.meshes.box, GlColor.HoneyOak, GlColor.JiggyGold, 0.45f, N64Pattern.WOODGRAIN)
            ctx.pop()

            for (rowProp in -3..3) {
                val pz = rowProp * 4.2f
                ctx.drawContactShadow(side * 3.85f, 0.01f, pz, radiusX = 0.65f, alpha = 0.48f)
                ctx.push()
                ctx.translate(side * 3.85f, 0f, pz)
                when (worldTheme) {
                    MallWorldTheme.NEON_PLAZA -> {
                        // Potted Storybook Palm & Brass Mall Lamp!
                        ctx.push()
                        ctx.translate(0f, 0.35f, 0f)
                        ctx.scale(0.46f, 0.68f, 0.46f)
                        ctx.drawMesh(ctx.meshes.taperedCyl, GlColor.Terracotta, GlColor.JiggyGold, 0.4f, N64Pattern.BRICK_WALL)
                        ctx.pop()
                        ctx.push()
                        ctx.translate(0f, 1.35f, 0f)
                        ctx.scale(0.18f, 1.55f, 0.18f)
                        ctx.drawMesh(ctx.meshes.cylinder, GlColor.WarmWood, GlColor.Gold, 0.3f, N64Pattern.WOODGRAIN)
                        ctx.pop()
                        for (f in 0..3) {
                            ctx.push()
                            ctx.translate(0f, 2.22f, 0f)
                            ctx.rotate(f * 90f + sin(timeSec * 2.2f + pz) * 6f, 0f, 1f, 0f)
                            ctx.rotate(-22f, 0f, 0f, 1f)
                            ctx.scale(0.70f, 0.24f, 0.36f)
                            ctx.drawMesh(ctx.meshes.wing, GlColor.HoneyLeaf, GlColor.JiggyGold, 0.45f)
                            ctx.pop()
                        }
                    }
                    MallWorldTheme.FOOD_JUNGLE -> {
                        // Carved Tiki Torch Totem + Spotted Banjo Toadstool!
                        ctx.push()
                        ctx.translate(0f, 1.0f, 0f)
                        ctx.scale(0.44f, 2.0f, 0.44f)
                        ctx.drawMesh(ctx.meshes.cylinder, GlColor.DarkWood, GlColor.Orange, 0.35f, N64Pattern.WOODGRAIN)
                        ctx.pop()
                        ctx.push()
                        ctx.translate(0f, 2.28f, 0f)
                        ctx.scale(0.34f + sin(timeSec * 10f + pz) * 0.06f, 0.55f, 0.34f)
                        ctx.drawMesh(ctx.meshes.cone, GlColor.JiggyGold, GlColor.KazooieRed, 1.0f, N64Pattern.NEON_CRT, emissive = 0.6f)
                        ctx.pop()
                        ctx.push()
                        ctx.translate(-side * 0.45f, 0.36f, 0.35f)
                        ctx.scale(0.42f, 0.32f, 0.42f)
                        ctx.drawMesh(ctx.meshes.hemisphere, GlColor.KazooieRed, GlColor.Cream, 0.7f, N64Pattern.MUSHROOM_SPOTS)
                        ctx.pop()
                    }
                    MallWorldTheme.ASTRO_DOME -> {
                        // Brass Orrery Planet Lantern!
                        val bob = 1.65f + sin(timeSec * 2.2f + pz) * 0.22f
                        ctx.push()
                        ctx.translate(0f, bob, 0f)
                        ctx.scale(0.46f)
                        ctx.drawMesh(ctx.meshes.sphere, GlColor.BanjoCobalt, GlColor.JiggyGold, 0.9f, N64Pattern.STARFIELD)
                        ctx.pop()
                        ctx.push()
                        ctx.translate(0f, bob, 0f)
                        ctx.rotate(24f, 1f, 0f, 1f)
                        ctx.rotate(timeSec * 55f, 0f, 1f, 0f)
                        ctx.scale(0.72f, 0.14f, 0.72f)
                        ctx.drawMesh(ctx.meshes.torus, GlColor.JiggyGold, GlColor.Cream, 1.0f, N64Pattern.METALLIC, emissive = 0.25f)
                        ctx.pop()
                    }
                }
                ctx.pop()
            }
        }

        // Gleaming Brass Escalator Rising Behind Row 6 Boss!
        for (step in 0..5) {
            ctx.push()
            ctx.translate(0f, 0.28f + step * 0.34f, -13.5f - step * 0.65f)
            ctx.scale(3.2f, 0.24f, 0.56f)
            ctx.drawMesh(ctx.meshes.box, GlColor.Brass, GlColor.JiggyGold, 0.95f, N64Pattern.METALLIC)
            ctx.pop()
        }

        // Render Every Map Node in 3D behind the Landmark Map overlay!
        nodes.forEach { node ->
            val nx = (node.lane - 1) * 2.25f
            val nz = 11.5f - node.row * 3.85f
            val isReachable = node.id in reachableIds
            val shadowR = when (node.type) {
                NodeType.ZONE_BOSS -> 1.45f
                NodeType.ELITE_CABINET -> 1.08f
                else -> 0.88f
            }
            ctx.drawContactShadow(nx, 0.015f, nz, radiusX = shadowR, radiusZ = shadowR * 0.92f, alpha = 0.54f)

            ctx.push()
            ctx.translate(nx, 0f, nz)
            when (node.type) {
                NodeType.ZONE_BOSS -> {
                    ctx.translate(0f, 1.42f, 0f)
                    ctx.scale(1.02f)
                    N64CharacterRigs.draw3DBossRig(ctx, worldTheme.bossType, timeSec, false, false, eyeScale)
                }
                NodeType.PRIZE_COUNTER -> draw3DPrizeCounterBooth(ctx, timeSec, isReachable, node.cleared, eyeScale)
                NodeType.FOOD_COURT -> draw3DPizzaOvenBooth(ctx, timeSec, isReachable, node.cleared, eyeScale)
                NodeType.MYSTERY_EVENT -> {
                    ctx.push()
                    ctx.translate(0f, 0.36f, 0f)
                    ctx.scale(0.72f)
                    ctx.drawMesh(ctx.meshes.cylinder, GlColor.Brass, GlColor.JiggyGold, 0.7f, N64Pattern.HONEYCOMB_BRASS)
                    ctx.pop()
                    ctx.push()
                    ctx.translate(0f, 1.28f + sin(timeSec * 4f) * 0.14f, 0f)
                    ctx.rotate(timeSec * 90f, 0f, 1f, 0f)
                    ctx.scale(0.56f)
                    ctx.drawMesh(ctx.meshes.star, GlColor.JiggyGold, GlColor.Cream, 1.0f, N64Pattern.METALLIC, emissive = 0.32f)
                    ctx.pop()
                }
                NodeType.ELITE_CABINET -> {
                    ctx.scale(1.12f)
                    N64CharacterRigs.draw3DArcadeCabinet(ctx, GlColor.KazooieRed, GlColor.JiggyGold, timeSec, isReachable, node.cleared, eyeScale)
                    if (!node.cleared && node.warden != null) {
                        ctx.push()
                        ctx.translate(0f, 2.38f, 0.15f)
                        ctx.scale(0.58f)
                        N64CharacterRigs.draw3DEliteWardenRig(ctx, node.warden, timeSec, sabotageActive = isReachable, eyeScale = eyeScale)
                        ctx.pop()
                    }
                }
                NodeType.CABINET -> {
                    N64CharacterRigs.draw3DArcadeCabinet(ctx, GlColor.BanjoCobalt, GlColor.JiggyGold, timeSec, isReachable, node.cleared, eyeScale)
                }
            }
            ctx.pop()
        }
    }

    private fun renderMallOverheadSkylights(ctx: N64DrawCtx, worldTheme: MallWorldTheme, timeSec: Float) {
        for (bay in -2..2) {
            val az = bay * 6.2f
            ctx.push()
            ctx.translate(0f, 0.15f, az)
            ctx.scale(5.3f, 4.6f, 1.35f)
            val archCol = when (worldTheme) {
                MallWorldTheme.NEON_PLAZA -> GlColor.HoneyOak
                MallWorldTheme.FOOD_JUNGLE -> GlColor.DarkWood
                MallWorldTheme.ASTRO_DOME -> GlColor.Brass
            }
            val archPat = if (worldTheme == MallWorldTheme.ASTRO_DOME) N64Pattern.METALLIC else N64Pattern.WOODGRAIN
            ctx.drawMesh(ctx.meshes.archRib, archCol, GlColor.JiggyGold, 0.65f, archPat)
            ctx.pop()

            val sway = sin(timeSec * 2.2f + bay) * 9f
            for (side in listOf(-2.0f, 2.0f)) {
                ctx.push()
                ctx.translate(side, 3.65f, az)
                ctx.rotate(sway, 0f, 0f, 1f)
                ctx.scale(0.30f, 0.42f, 0.30f)
                ctx.drawMesh(ctx.meshes.octaGem, GlColor.WarmLantern, GlColor.Cream, 1.0f, N64Pattern.NEON_CRT, emissive = 0.65f)
                ctx.pop()
            }
            if (bay % 2 == 0) {
                ctx.drawLightBeam(0f, 2.5f, az, radius = 1.55f, height = 5.5f, tiltDeg = 10f, color = GlColor(1.0f, 0.90f, 0.60f, 0.10f))
            }
        }
    }

    private fun draw3DPrizeCounterBooth(ctx: N64DrawCtx, timeSec: Float, highlighted: Boolean, cleared: Boolean, eyeScale: Float) {
        ctx.push()
        if (highlighted) ctx.translate(0f, abs(sin(timeSec * 4.8f)) * 0.10f, 0f)
        ctx.push()
        ctx.translate(0f, 0.42f, 0f)
        ctx.scale(1.12f, 0.82f, 0.76f)
        ctx.drawMesh(ctx.meshes.box, if (cleared) GlColor.CabinetPlum else GlColor.HoneyOak, GlColor.JiggyGold, 0.45f, N64Pattern.WOODGRAIN)
        ctx.pop()
        ctx.push()
        ctx.translate(0f, 1.42f, 0.05f)
        ctx.scale(1.26f, 0.36f, 0.88f)
        ctx.drawMesh(ctx.meshes.wedge, if (cleared) GlColor.CabinetPlum else GlColor.KazooieRed, GlColor.Cream, 0.7f, N64Pattern.CARNIVAL_STRIPES)
        ctx.pop()
        for (side in listOf(-0.48f, 0.48f)) {
            ctx.push()
            ctx.translate(side, 1.05f, 0.30f)
            ctx.scale(0.08f, 0.75f, 0.08f)
            ctx.drawMesh(ctx.meshes.cylinder, GlColor.Brass, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
            ctx.pop()
        }
        ctx.push()
        ctx.translate(0f, 1.08f, 0.06f)
        ctx.scale(0.32f)
        N64CharacterRigs.draw3DGoldenToken(ctx, timeSec, spinSpeed = 110f)
        ctx.pop()
        ctx.push()
        ctx.translate(0f, 1.42f, 0.46f)
        N64CharacterRigs.drawGooglyEyes3D(ctx, 0.32f * eyeScale, 0.11f * eyeScale, lidColor = GlColor.KazooieRed, timeSec = timeSec)
        ctx.pop()
        ctx.pop()
    }

    private fun draw3DPizzaOvenBooth(ctx: N64DrawCtx, timeSec: Float, highlighted: Boolean, cleared: Boolean, eyeScale: Float) {
        ctx.push()
        if (highlighted) ctx.translate(0f, abs(sin(timeSec * 4.5f)) * 0.10f, 0f)
        ctx.push()
        ctx.translate(0f, 0.45f, 0f)
        ctx.scale(0.95f, 0.88f, 0.85f)
        ctx.drawMesh(ctx.meshes.box, if (cleared) GlColor.CabinetPlum else GlColor.Terracotta, GlColor.Gold, 0.35f, N64Pattern.BRICK_WALL)
        ctx.pop()
        ctx.push()
        ctx.translate(0f, 0.90f, 0f)
        ctx.scale(0.68f, 0.62f, 0.68f)
        ctx.drawMesh(ctx.meshes.hemisphere, if (cleared) GlColor.CabinetPlum else GlColor.KazooieRed, GlColor.Gold, 0.45f, N64Pattern.BRICK_WALL)
        ctx.pop()
        ctx.push()
        ctx.translate(0f, 0.54f, 0.42f)
        ctx.scale(0.52f, 0.38f, 0.08f)
        ctx.drawMesh(ctx.meshes.box, GlColor.WarmLantern, GlColor.Orange, 1.0f, N64Pattern.NEON_CRT, emissive = 0.7f)
        ctx.pop()
        ctx.push()
        ctx.translate(0.32f, 1.55f, -0.15f)
        ctx.scale(0.18f, 0.55f, 0.18f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.Charcoal, GlColor.Orange, 0.5f)
        ctx.pop()
        ctx.push()
        ctx.translate(0f, 1.15f, 0.52f)
        N64CharacterRigs.drawGooglyEyes3D(ctx, 0.30f * eyeScale, 0.11f * eyeScale, lidColor = GlColor.HoneyLeaf, timeSec = timeSec)
        ctx.pop()
        ctx.pop()
    }

    /**
     * Warm Tavern/Throne 3D Boss Spotlight Stage!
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
            clearColor = GlColor(0.24f, 0.12f, 0.09f),
            timeSec = timeSec,
            aspect = aspect,
            fovY = 42f,
            eyeX = sin(timeSec * 0.9f) * 0.9f,
            eyeY = 0.88f,
            eyeZ = 4.3f,
            centerX = 0f,
            centerY = 0.15f,
            centerZ = 0f,
            fogColor = GlColor(0.32f, 0.16f, 0.10f),
            fogStart = 6f,
            fogEnd = 18f
        )
        ctx.setPointLight(0, -1.8f, 1.6f, 1.8f, GlColor(1.0f, 0.76f, 0.30f), radius = 7.5f)
        ctx.setPointLight(1, 1.8f, 1.0f, 1.2f, GlColor(0.95f, 0.32f, 0.22f), radius = 6.5f)

        ctx.push()
        ctx.translate(0f, -1.25f, 0f)
        ctx.scale(2.5f, 0.28f, 2.5f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.Brass, GlColor.JiggyGold, 0.8f, N64Pattern.HONEYCOMB_BRASS)
        ctx.pop()
        ctx.drawContactShadow(0f, -1.09f, 0f, radiusX = 1.2f, alpha = 0.62f)
        ctx.drawLightBeam(0f, 0.6f, -0.3f, radius = 1.4f, height = 4.2f, tiltDeg = 0f, color = GlColor(1.0f, 0.72f, 0.32f, 0.14f))

        N64CharacterRigs.draw3DBossRig(ctx, bossType, timeSec, shieldActive, glitchActive, eyeScale)
    }

    /**
     * Warm Storybook 3D Elite Mini-Boss Warden Spotlight Stage!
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
            clearColor = GlColor(0.26f, 0.14f, 0.10f),
            timeSec = timeSec,
            aspect = aspect,
            fovY = 42f,
            eyeX = sin(timeSec * 1.1f) * 0.85f,
            eyeY = 0.78f,
            eyeZ = 3.7f,
            centerX = 0f,
            centerY = 0.18f,
            centerZ = 0f,
            fogColor = GlColor(0.36f, 0.18f, 0.12f),
            fogStart = 5.5f,
            fogEnd = 16f
        )
        ctx.setPointLight(0, -1.6f, 1.8f, 1.8f, GlColor(1.0f, 0.78f, 0.34f), radius = 7f)
        ctx.setPointLight(1, 1.6f, 0.8f, 1.4f, GlColor(1.0f, 0.45f, 0.18f), radius = 6f)

        ctx.push()
        ctx.translate(0f, -1.15f, 0f)
        ctx.scale(2.1f, 0.24f, 2.1f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.HoneyOak, GlColor.JiggyGold, 0.6f, N64Pattern.WOODGRAIN)
        ctx.pop()
        ctx.drawContactShadow(0f, -1.01f, 0f, radiusX = 0.95f, alpha = 0.58f)
        ctx.drawLightBeam(0f, 0.6f, -0.2f, radius = 1.2f, height = 3.8f, tiltDeg = 6f, color = GlColor(1.0f, 0.72f, 0.26f, 0.15f))

        N64CharacterRigs.draw3DEliteWardenRig(ctx, warden, timeSec, sabotageActive, eyeScale)
    }

    /**
     * Warm Storybook 3D Arcade Cabinet Exterior Briefing Showcase!
     */
    fun renderCabinetExterior(
        ctx: N64DrawCtx,
        isElite: Boolean,
        timeSec: Float,
        aspect: Float,
        eyeScale: Float
    ) {
        ctx.beginFrame(
            clearColor = GlColor(0.24f, 0.48f, 0.76f),
            timeSec = timeSec,
            aspect = aspect,
            fovY = 40f,
            eyeX = sin(timeSec * 1.1f) * 1.25f,
            eyeY = 1.50f,
            eyeZ = 3.65f,
            centerX = 0f,
            centerY = 1.0f,
            centerZ = 0f,
            fogColor = GlColor(0.92f, 0.80f, 0.58f),
            fogStart = 6.5f,
            fogEnd = 18f
        )
        ctx.drawSkyDome(timeSec, zenithColor = GlColor(0.22f, 0.56f, 0.90f), horizonColor = GlColor(1.0f, 0.86f, 0.58f), cloudPuffs = 4)
        ctx.setPointLight(0, -1.8f, 2.2f, 2.0f, GlColor(1.0f, 0.82f, 0.36f), radius = 7.5f)

        ctx.push()
        ctx.translate(0f, -0.18f, 0f)
        ctx.scale(2.3f, 0.32f, 2.3f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.HoneyOak, GlColor.JiggyGold, 0.4f, N64Pattern.MOSSY_STONE, secondaryPattern = N64Pattern.GRASS_DIRT, blendMix = 0.35f)
        ctx.pop()
        ctx.drawContactShadow(0f, 0.01f, 0f, radiusX = 0.92f, alpha = 0.60f)
        ctx.drawLightBeam(0f, 1.8f, -0.2f, radius = 1.2f, height = 4.2f, tiltDeg = 8f, color = GlColor(1.0f, 0.90f, 0.58f, 0.14f))

        N64CharacterRigs.draw3DArcadeCabinet(
            ctx = ctx,
            bodyColor = if (isElite) GlColor.KazooieRed else GlColor.BanjoCobalt,
            screenColor = if (isElite) GlColor.JiggyGold else GlColor.Cream,
            timeSec = timeSec,
            highlighted = true,
            eyeScale = eyeScale
        )
    }
}
