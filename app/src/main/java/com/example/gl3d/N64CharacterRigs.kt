package com.example.gl3d

import com.example.model.BossMascotType
import com.example.model.EliteWarden
import com.example.ui.components.EyeMood
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-part articulated Banjo-Kazooie / Banjo-Tooie / Conker inspired 3D character,
 * mascot boss, arcade cabinet, and mini-game critter rigs rendered via OpenGL ES 2.0!
 */
object N64CharacterRigs {

    /**
     * Expressive 3D spherical cartoon eyeballs with glossy speculars, animated pupils,
     * automatic Banjo/Conker blinking upper eyelids, and sculpted 3D eyebrows!
     */
    fun drawGooglyEyes3D(
        ctx: N64DrawCtx,
        spacing: Float = 0.34f,
        radius: Float = 0.16f,
        lookX: Float = 0f,
        lookY: Float = 0f,
        mood: EyeMood = EyeMood.CHEEKY,
        lidColor: GlColor = GlColor.HoneyOak,
        timeSec: Float = 0f
    ) {
        val px = lookX.coerceIn(-0.45f, 0.45f) * radius
        val py = lookY.coerceIn(-0.45f, 0.45f) * radius
        // Organic Rareware blink cycle every ~3.6 seconds (quick 140ms lid drop!)
        val blinkPhase = (timeSec % 3.6f)
        val blinkClosed = if (timeSec > 0f && blinkPhase > 3.44f) {
            sin(((blinkPhase - 3.44f) / 0.16f) * kotlin.math.PI.toFloat()).coerceIn(0f, 1f)
        } else 0f

        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * spacing * 0.5f, 0f, 0f)

            // Bulging glossy white 3D eyeball
            ctx.push()
            ctx.scale(radius, radius * 1.08f, radius * 0.88f)
            ctx.drawMesh(ctx.meshes.sphere, GlColor.White, GlColor.WarmGold, specStrength = 0.90f)
            ctx.pop()

            // Dark 3D pupil hemisphere
            ctx.push()
            ctx.translate(px, py, radius * 0.72f)
            ctx.scale(radius * 0.44f, radius * 0.48f, radius * 0.35f)
            ctx.drawMesh(ctx.meshes.sphere, GlColor.Charcoal, GlColor.White, specStrength = 0.95f)
            ctx.pop()

            // Specular white cartoon eye glint bead
            ctx.push()
            ctx.translate(px - radius * 0.16f, py + radius * 0.18f, radius * 0.95f)
            ctx.scale(radius * 0.16f)
            ctx.drawMesh(ctx.meshes.sphere, GlColor.White, GlColor.White, specStrength = 1.0f)
            ctx.pop()

            // Automatic animated blinking upper eyelid dome!
            if (blinkClosed > 0.05f) {
                ctx.push()
                ctx.translate(0f, radius * (0.14f - blinkClosed * 0.16f), 0.015f)
                ctx.rotate(90f * blinkClosed, 1f, 0f, 0f)
                ctx.scale(radius * 1.11f, radius * 1.14f, radius * 0.98f)
                ctx.drawMesh(ctx.meshes.hemisphere, lidColor, GlColor.WarmGold, 0.35f)
                ctx.pop()
            }

            // Expressive 3D eyelids & brows
            when (mood) {
                EyeMood.ANGRY -> {
                    ctx.push()
                    ctx.translate(0f, radius * 0.86f, radius * 0.45f)
                    ctx.rotate(if (side < 0f) -24f else 24f, 0f, 0f, 1f)
                    ctx.scale(radius * 1.8f, radius * 0.35f, radius * 0.55f)
                    ctx.drawMesh(ctx.meshes.box, GlColor.Charcoal, GlColor.KazooieRed, 0.25f)
                    ctx.pop()
                }
                EyeMood.GRUMPY, EyeMood.DEADPAN_CYNICAL -> {
                    // Classic Conker heavy half-closed weary upper eyelid dome!
                    ctx.push()
                    ctx.translate(0f, radius * 0.12f, 0.01f)
                    ctx.rotate(if (mood == EyeMood.DEADPAN_CYNICAL) -12f else 8f, 1f, 0f, 0f)
                    ctx.scale(radius * 1.09f, radius * 1.12f, radius * 0.96f)
                    ctx.drawMesh(ctx.meshes.hemisphere, lidColor, GlColor.Gold, 0.35f)
                    ctx.pop()
                }
                EyeMood.CHEEKY -> {
                    ctx.push()
                    ctx.translate(0f, radius * 1.02f, radius * 0.32f)
                    ctx.rotate(if (side < 0f) 15f else -10f, 0f, 0f, 1f)
                    ctx.scale(radius * 1.45f, radius * 0.26f, radius * 0.4f)
                    ctx.drawMesh(ctx.meshes.cylinder, lidColor, GlColor.Gold, 0.3f)
                    ctx.pop()
                }
                else -> Unit
            }
            ctx.pop()
        }
    }

    /**
     * Articulated Banjo-Kazooie / Conker hinged lower jaw that chatters playfully when speaking!
     */
    fun drawHingedJaw3D(
        ctx: N64DrawCtx,
        jawColor: GlColor,
        width: Float = 0.55f,
        openDeg: Float = 16f,
        hasGoldTooth: Boolean = false
    ) {
        ctx.push()
        ctx.rotate(openDeg.coerceIn(0f, 38f), 1f, 0f, 0f)
        // Lower chin lip
        ctx.push()
        ctx.translate(0f, -0.06f, 0.10f)
        ctx.scale(width, 0.16f, 0.30f)
        ctx.drawMesh(ctx.meshes.box, jawColor, GlColor.WarmGold, 0.45f)
        ctx.pop()
        // Playful cartoon teeth row!
        for (i in -2..2) {
            ctx.push()
            ctx.translate(i * (width * 0.18f), 0.03f, 0.22f)
            ctx.scale(0.08f, 0.09f, 0.07f)
            val isGold = hasGoldTooth && i == 1
            ctx.drawMesh(
                ctx.meshes.box,
                if (isGold) GlColor.JiggyGold else GlColor.Cream,
                GlColor.Gold,
                if (isGold) 1.0f else 0.7f,
                if (isGold) N64Pattern.METALLIC else N64Pattern.SOLID
            )
            ctx.pop()
        }
        ctx.pop()
    }

    /**
     * Friendly 3D Storybook Arcade NPCs (0 = Barnaby Bear, 1 = Pip the Roller-Skating Fox, 2 = Toby Toad)!
     */
    fun draw3DFriendlyNpcCritter(
        ctx: N64DrawCtx,
        npcIndex: Int,
        timeSec: Float,
        eyeScale: Float = 1f
    ) {
        val bounce = abs(sin(timeSec * 3.8f + npcIndex * 1.2f)) * 0.11f
        val squash = 1f + sin(timeSec * 7.6f + npcIndex) * 0.04f
        ctx.push()
        ctx.translate(0f, bounce, 0f)
        ctx.scale(1f / squash, squash, 1f / squash)
        ctx.rotate(sin(timeSec * 2.0f + npcIndex) * 16f, 0f, 1f, 0f)

        when (npcIndex % 3) {
            0 -> {
                // Barnaby the Arcade Bear (warm honey-brown fur, Banjo blue overalls, waving wrench!)
                ctx.push()
                ctx.translate(0f, -0.18f, 0f)
                ctx.scale(0.58f, 0.56f, 0.50f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.BanjoCobalt, GlColor.Cream, 0.35f, N64Pattern.VELVET_PLUSH)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.36f, 0.04f)
                ctx.scale(0.46f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.HoneyOak, GlColor.WarmGold, 0.35f, N64Pattern.VELVET_PLUSH)
                ctx.pop()
                // Round teddy bear ears
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 0.36f, 0.72f, 0f)
                    ctx.scale(0.18f)
                    ctx.drawMesh(ctx.meshes.sphere, GlColor.HoneyOak, GlColor.WarmGold, 0.35f)
                    ctx.pop()
                }
                // Cream bear muzzle + button nose
                ctx.push()
                ctx.translate(0f, 0.25f, 0.42f)
                ctx.scale(0.24f, 0.18f, 0.20f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Cream, GlColor.WarmGold, 0.45f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.32f, 0.58f)
                ctx.scale(0.09f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Charcoal, GlColor.White, 0.9f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.44f, 0.40f)
                drawGooglyEyes3D(ctx, 0.30f * eyeScale, 0.13f * eyeScale, mood = EyeMood.HAPPY, lidColor = GlColor.HoneyOak, timeSec = timeSec)
                ctx.pop()
            }
            1 -> {
                // Pip the Roller-Skating Fox (bright orange fur, pointy fox ears, cool cyan visor!)
                ctx.push()
                ctx.translate(0f, -0.18f, 0f)
                ctx.scale(0.48f, 0.52f, 0.44f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Orange, GlColor.Cream, 0.45f, N64Pattern.VELVET_PLUSH)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.34f, 0.04f)
                ctx.scale(0.44f, 0.40f, 0.44f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Orange, GlColor.Gold, 0.45f, N64Pattern.VELVET_PLUSH)
                ctx.pop()
                // Pointy fox ears
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 0.28f, 0.72f, 0f)
                    ctx.rotate(side * -18f, 0f, 0f, 1f)
                    ctx.scale(0.16f, 0.34f, 0.14f)
                    ctx.drawMesh(ctx.meshes.cone, GlColor.Orange, GlColor.Cream, 0.4f)
                    ctx.pop()
                }
                // Retro visor band
                ctx.push()
                ctx.translate(0f, 0.54f, 0.16f)
                ctx.scale(0.46f, 0.10f, 0.48f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.BanjoCobalt, GlColor.Cream, 0.85f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.38f, 0.42f)
                drawGooglyEyes3D(ctx, 0.28f * eyeScale, 0.12f * eyeScale, mood = EyeMood.CHEEKY, lidColor = GlColor.Orange, timeSec = timeSec)
                ctx.pop()
            }
            else -> {
                // Toby the Token Toad (lush emerald frog, brass vest, big cheerful grin!)
                ctx.push()
                ctx.scale(0.62f, 0.48f, 0.56f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.SpiralEmerald, GlColor.JiggyGold, 0.5f, N64Pattern.VELVET_PLUSH)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.42f, 0.24f)
                drawGooglyEyes3D(ctx, 0.44f * eyeScale, 0.18f * eyeScale, mood = EyeMood.HAPPY, lidColor = GlColor.SpiralEmerald, timeSec = timeSec)
                ctx.pop()
            }
        }
        ctx.pop()
    }

    /**
     * Spinning chunky 3D N64 Gold Arcade Quarter with thick torus rim & embossed 3D star!
     */
    fun draw3DGoldenToken(ctx: N64DrawCtx, timeSec: Float, spinSpeed: Float = 95f) {
        ctx.push()
        ctx.rotate(timeSec * spinSpeed, 0f, 1f, 0f)
        // Thick gold coin disc
        ctx.push()
        ctx.rotate(90f, 1f, 0f, 0f)
        ctx.scale(0.86f, 0.24f, 0.86f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.Gold, GlColor.Cream, specStrength = 0.95f, pattern = N64Pattern.METALLIC)
        ctx.pop()
        // Embossed rim ring
        ctx.push()
        ctx.rotate(90f, 1f, 0f, 0f)
        ctx.scale(0.88f, 0.6f, 0.88f)
        ctx.drawMesh(ctx.meshes.torus, GlColor.WarmGold, GlColor.Gold, specStrength = 1.0f, pattern = N64Pattern.METALLIC)
        ctx.pop()
        // Star emblem on both faces
        ctx.push()
        ctx.translate(0f, 0f, 0.14f)
        ctx.scale(0.46f, 0.46f, 0.3f)
        ctx.drawMesh(ctx.meshes.star, GlColor.Cream, GlColor.Gold, specStrength = 1.0f)
        ctx.pop()
        ctx.push()
        ctx.translate(0f, 0f, -0.14f)
        ctx.scale(0.46f, 0.46f, 0.3f)
        ctx.drawMesh(ctx.meshes.star, GlColor.Cream, GlColor.Gold, specStrength = 1.0f)
        ctx.pop()
        ctx.pop()
    }

    /**
     * Fluttering 3D Winged Golden Ticket with bobbing animation and cheerful 3D eyes!
     */
    fun draw3DGoldenTicket(ctx: N64DrawCtx, timeSec: Float, eyeScale: Float = 1f) {
        val flap = sin(timeSec * 12f) * 28f
        ctx.push()
        ctx.translate(0f, sin(timeSec * 5f) * 0.08f, 0f)
        ctx.rotate(sin(timeSec * 3.5f) * 14f, 0f, 1f, 0f)

        // Ticket body
        ctx.push()
        ctx.scale(0.82f, 0.46f, 0.16f)
        ctx.drawMesh(ctx.meshes.box, GlColor.Gold, GlColor.Cream, specStrength = 0.85f, pattern = N64Pattern.METALLIC)
        ctx.pop()

        // Fluttering left & right 3D wings
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.40f, 0.06f, 0f)
            ctx.rotate(side * flap, 0f, 0f, 1f)
            ctx.scale(side * 0.45f, 0.38f, 0.35f)
            ctx.drawMesh(ctx.meshes.wing, GlColor.Cream, GlColor.Gold, 0.7f)
            ctx.pop()
        }

        // Googly eyes
        ctx.push()
        ctx.translate(0f, 0.04f, 0.10f)
        drawGooglyEyes3D(ctx, spacing = 0.28f * eyeScale, radius = 0.11f * eyeScale, mood = EyeMood.HAPPY)
        ctx.pop()
        ctx.pop()
    }

    /**
     * CLINK: Sassy purple velvet drawstring coin-pouch buddy with gold zipper grin,
     * knotted cord tassel arms, star medallion, and expressive N64 3D eyes!
     */
    fun draw3DClink(ctx: N64DrawCtx, timeSec: Float, eyeScale: Float = 1f) {
        val bounce = abs(sin(timeSec * 4.2f)) * 0.12f
        ctx.push()
        ctx.translate(0f, bounce, 0f)
        ctx.rotate(sin(timeSec * 2.1f) * 14f, 0f, 1f, 0f)

        // Plump velvet plush pouch belly
        ctx.push()
        ctx.scale(0.84f, 0.86f, 0.76f)
        ctx.drawMesh(ctx.meshes.sphere, GlColor.VelvetPurple, GlColor.Magenta, 0.38f, N64Pattern.VELVET_PLUSH)
        ctx.pop()

        // Cinched ruffle top collar
        ctx.push()
        ctx.translate(0f, 0.84f, 0f)
        ctx.rotate(180f, 1f, 0f, 0f)
        ctx.scale(0.56f, 0.42f, 0.52f)
        ctx.drawMesh(ctx.meshes.taperedCyl, GlColor.VelvetPurple, GlColor.Magenta, 0.32f, N64Pattern.VELVET_PLUSH)
        ctx.pop()

        // Golden drawstring collar ring
        ctx.push()
        ctx.translate(0f, 0.62f, 0f)
        ctx.scale(0.46f, 0.36f, 0.44f)
        ctx.drawMesh(ctx.meshes.torus, GlColor.Gold, GlColor.Cream, 0.95f, N64Pattern.METALLIC)
        ctx.pop()

        // Swinging rounded capsule gold tassel arms + cheeky bouncing cartoon shoes!
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.76f, 0.08f, 0f)
            ctx.rotate(side * (26f + sin(timeSec * 5f + side) * 14f), 0f, 0f, 1f)
            ctx.push()
            ctx.scale(0.24f, 0.58f, 0.24f)
            ctx.drawMesh(ctx.meshes.capsule, GlColor.Gold, GlColor.Cream, 0.85f, N64Pattern.METALLIC)
            ctx.pop()
            ctx.push()
            ctx.translate(0f, -0.34f, 0f)
            ctx.scale(0.19f, 0.26f, 0.19f)
            ctx.drawMesh(ctx.meshes.cone, GlColor.WarmGold, GlColor.Gold, 0.75f, N64Pattern.METALLIC)
            ctx.pop()
            ctx.pop()

            // Bouncy Rareware cartoon sneakers underneath Clink!
            ctx.push()
            ctx.translate(side * 0.34f, -0.82f + kotlin.math.max(0f, sin(timeSec * 4.2f + side * 1.5f)) * 0.08f, 0.16f)
            ctx.scale(0.24f, 0.16f, 0.36f)
            ctx.drawMesh(ctx.meshes.sphere, GlColor.BombRed, GlColor.Cream, 0.65f)
            ctx.pop()
        }

        // Brass zipper toothy smile arc
        for (i in -3..3) {
            val a = i * 0.24f
            ctx.push()
            ctx.translate(sin(a) * 0.55f, -0.06f - cos(a) * 0.12f, 0.66f)
            ctx.scale(0.08f, 0.10f, 0.08f)
            ctx.drawMesh(ctx.meshes.box, GlColor.Gold, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
            ctx.pop()
        }

        // Embossed gold star medallion on belly
        ctx.push()
        ctx.translate(0f, -0.38f, 0.68f)
        ctx.scale(0.26f, 0.26f, 0.18f)
        ctx.drawMesh(ctx.meshes.star, GlColor.Gold, GlColor.Cream, 1.0f, N64Pattern.METALLIC)
        ctx.pop()

        // Big cheeky N64 3D eyes with organic blinking!
        ctx.push()
        ctx.translate(0f, 0.26f, 0.64f)
        drawGooglyEyes3D(ctx, spacing = 0.42f * eyeScale, radius = 0.20f * eyeScale, mood = EyeMood.CHEEKY, lidColor = GlColor.VelvetPurple, timeSec = timeSec)
        ctx.pop()
        ctx.pop()
    }

    /**
     * Upright 3D N64 Arcade Cabinet with angled marquee hood, glowing recessed CRT screen,
     * joystick deck, side panels, and blinking cabinet eyes!
     */
    fun draw3DArcadeCabinet(
        ctx: N64DrawCtx,
        bodyColor: GlColor,
        screenColor: GlColor,
        timeSec: Float,
        highlighted: Boolean = false,
        cleared: Boolean = false,
        eyeScale: Float = 1f
    ) {
        val bob = if (highlighted) abs(sin(timeSec * 5.2f)) * 0.14f else 0f
        ctx.push()
        ctx.translate(0f, bob, 0f)
        if (highlighted) {
            ctx.rotate(sin(timeSec * 3.5f) * 8f, 0f, 1f, 0f)
        }
        val mainCol = if (cleared) GlColor.CabinetPlum else bodyColor

        // Lower cabinet base pedestal with painted carnival side panels & glowing coin door!
        ctx.push()
        ctx.translate(0f, 0.45f, 0f)
        ctx.scale(0.86f, 0.90f, 0.78f)
        ctx.drawMesh(ctx.meshes.box, mainCol, GlColor.Gold, 0.38f, N64Pattern.CARNIVAL_STRIPES)
        ctx.pop()

        // Front metal coin-return door + glowing red coin-reject lights
        ctx.push()
        ctx.translate(0f, 0.38f, 0.40f)
        ctx.scale(0.42f, 0.44f, 0.04f)
        ctx.drawMesh(ctx.meshes.box, GlColor.Charcoal, GlColor.Chrome, 0.75f, N64Pattern.METALLIC)
        ctx.pop()
        for (slotX in listOf(-0.08f, 0.08f)) {
            ctx.push()
            ctx.translate(slotX, 0.46f, 0.43f)
            ctx.scale(0.07f, 0.09f, 0.03f)
            ctx.drawMesh(ctx.meshes.box, GlColor.BombRed, GlColor.Gold, 1.0f, N64Pattern.NEON_CRT, emissive = 0.7f)
            ctx.pop()
        }

        // Upper monitor housing + glowing T-molding side stripes!
        ctx.push()
        ctx.translate(0f, 1.15f, -0.08f)
        ctx.scale(0.84f, 0.62f, 0.62f)
        ctx.drawMesh(ctx.meshes.box, mainCol, GlColor.Cyan, 0.40f)
        ctx.pop()
        for (side in listOf(-0.44f, 0.44f)) {
            ctx.push()
            ctx.translate(side, 0.95f, 0.20f)
            ctx.scale(0.04f, 1.38f, 0.06f)
            ctx.drawMesh(ctx.meshes.box, if (highlighted) GlColor.Gold else GlColor.Cyan, GlColor.White, 1.0f, N64Pattern.NEON_CRT, emissive = 0.45f)
            ctx.pop()
        }

        // Glowing recessed CRT monitor glass
        ctx.push()
        ctx.translate(0f, 1.14f, 0.22f)
        ctx.rotate(-12f, 1f, 0f, 0f)
        ctx.scale(0.66f, 0.46f, 0.08f)
        ctx.drawMesh(
            ctx.meshes.box,
            if (cleared) GlColor.Charcoal else screenColor,
            GlColor.White,
            0.95f,
            pattern = if (cleared) N64Pattern.SOLID else N64Pattern.NEON_CRT,
            emissive = if (cleared) 0f else 0.35f
        )
        ctx.pop()

        // Angled illuminated marquee header
        ctx.push()
        ctx.translate(0f, 1.56f, 0.08f)
        ctx.scale(0.94f, 0.25f, 0.58f)
        ctx.drawMesh(
            ctx.meshes.wedge,
            if (highlighted) GlColor.Gold else GlColor.Magenta,
            GlColor.Cream,
            0.8f,
            N64Pattern.NEON_CRT,
            emissive = if (highlighted) 0.42f else 0.18f
        )
        ctx.pop()

        // Control deck + chrome stick + red joystick ball + 2 glowing arcade buttons!
        ctx.push()
        ctx.translate(0f, 0.88f, 0.38f)
        ctx.scale(0.88f, 0.14f, 0.38f)
        ctx.drawMesh(ctx.meshes.box, GlColor.Charcoal, GlColor.Cyan, 0.45f, N64Pattern.METALLIC)
        ctx.pop()
        ctx.push()
        ctx.translate(-0.22f, 0.96f, 0.46f)
        ctx.scale(0.03f, 0.10f, 0.03f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.Chrome, GlColor.White, 1.0f, N64Pattern.METALLIC)
        ctx.pop()
        ctx.push()
        ctx.translate(-0.22f, 1.03f, 0.46f)
        ctx.scale(0.08f)
        ctx.drawMesh(ctx.meshes.sphere, GlColor.BombRed, GlColor.Gold, 0.95f)
        ctx.pop()
        for ((bx, bCol) in listOf(0.08f to GlColor.VictoryGreen, 0.24f to GlColor.Gold)) {
            ctx.push()
            ctx.translate(bx, 0.96f, 0.46f)
            ctx.scale(0.07f, 0.05f, 0.07f)
            ctx.drawMesh(ctx.meshes.cylinder, bCol, GlColor.White, 0.95f, N64Pattern.NEON_CRT, emissive = 0.35f)
            ctx.pop()
        }

        // Living Banjo-Kazooie googly eyes perched on marquee!
        ctx.push()
        ctx.translate(0f, 1.58f, 0.36f)
        drawGooglyEyes3D(
            ctx,
            spacing = 0.28f * eyeScale,
            radius = 0.11f * eyeScale,
            mood = if (cleared) EyeMood.GRUMPY else if (highlighted) EyeMood.HAPPY else EyeMood.CHEEKY,
            lidColor = mainCol
        )
        ctx.pop()

        // Glowing selection halo ring under reachable cabinets!
        if (highlighted) {
            ctx.push()
            ctx.translate(0f, 0.06f, 0f)
            val pulse = 0.78f + sin(timeSec * 6f) * 0.09f
            ctx.scale(pulse, 0.22f, pulse)
            ctx.drawMesh(ctx.meshes.torus, GlColor.Gold, GlColor.Cream, 1.0f, N64Pattern.NEON_CRT, emissive = 0.55f)
            ctx.pop()
        }
        ctx.pop()
    }

    /**
     * Multi-part articulated 3D Zone Boss Rigs:
     * - King Bumper-Belly (Crown + Chrome Bumper Belly + Pinball Flipper Arms + Jukebox Pipes)
     * - Lord Grabby-Paws (Glass Gumball Dome + Colorful Gumballs + Mustache + Cape + 3-Prong Claws)
     * - Glitchelda's Mecha-CRT (Bent Witch Hat + Triple CRT Head + Orbiting Shield Pods + Tesla Coils)
     */
    fun draw3DBossRig(
        ctx: N64DrawCtx,
        bossType: BossMascotType,
        timeSec: Float,
        shieldActive: Boolean,
        glitchActive: Boolean,
        eyeScale: Float = 1f
    ) {
        val hoverY = sin(timeSec * 3.1f) * 0.14f
        ctx.push()
        ctx.translate(0f, hoverY, 0f)
        ctx.rotate(sin(timeSec * 1.8f) * 16f, 0f, 1f, 0f)

        when (bossType) {
            BossMascotType.KING_BUMPER_BELLY -> {
                // Giant flashing spherical pinball bumper torso
                val bellyCol = if (shieldActive) GlColor.Cyan else if (glitchActive) GlColor.GlitchLime else GlColor.BombRed
                ctx.push()
                ctx.scale(1.05f, 0.96f, 0.95f)
                ctx.drawMesh(ctx.meshes.sphere, bellyCol, GlColor.Gold, 0.95f, N64Pattern.METALLIC)
                ctx.pop()
                // Neon bumper equator ring
                ctx.push()
                ctx.scale(1.12f, 0.52f, 1.12f)
                ctx.drawMesh(ctx.meshes.thickTorus, GlColor.Gold, GlColor.Cream, 1.0f, N64Pattern.METALLIC)
                ctx.pop()
                // Royal 5-point spiked golden crown
                ctx.push()
                ctx.translate(0f, 0.96f, 0f)
                ctx.scale(0.58f, 0.30f, 0.58f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.Gold, GlColor.Cream, 1.0f, N64Pattern.METALLIC)
                for (i in 0..4) {
                    val a = (i * 72f) * (kotlin.math.PI / 180.0).toFloat()
                    ctx.push()
                    ctx.translate(cos(a) * 0.72f, 0.85f, sin(a) * 0.72f)
                    ctx.scale(0.28f, 0.95f, 0.28f)
                    ctx.drawMesh(ctx.meshes.cone, GlColor.Gold, GlColor.BombRed, 1.0f)
                    ctx.pop()
                }
                ctx.pop()
                // Twin pinball-flipper arms flapping menacingly
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 1.15f, -0.05f, 0.1f)
                    ctx.rotate(side * (20f + sin(timeSec * 6f) * 26f), 0f, 0f, 1f)
                    ctx.scale(side * 0.78f, 0.42f, 0.32f)
                    ctx.drawMesh(ctx.meshes.wing, GlColor.Chrome, GlColor.Cyan, 0.9f, N64Pattern.METALLIC)
                    ctx.pop()
                    // Rear jukebox exhaust pipe
                    ctx.push()
                    ctx.translate(side * 0.72f, 0.65f, -0.62f)
                    ctx.rotate(side * -18f, 0f, 0f, 1f)
                    ctx.scale(0.16f, 0.82f, 0.16f)
                    ctx.drawMesh(ctx.meshes.cylinder, GlColor.Brass, GlColor.Gold, 0.9f)
                    ctx.pop()
                }
                // Furious boss eyes + chattering gold-tooth jaw!
                ctx.push()
                ctx.translate(0f, 0.30f, 0.90f)
                drawGooglyEyes3D(ctx, spacing = 0.56f * eyeScale, radius = 0.24f * eyeScale, mood = EyeMood.ANGRY, lidColor = bellyCol, timeSec = timeSec)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, -0.18f, 0.86f)
                drawHingedJaw3D(ctx, jawColor = GlColor.Brass, width = 0.68f, openDeg = 10f + abs(sin(timeSec * 6.5f)) * 20f, hasGoldTooth = true)
                ctx.pop()
            }

            BossMascotType.LORD_GRABBY_PAWS -> {
                // Sweeping red velvet opera cape torso
                ctx.push()
                ctx.translate(0f, -0.45f, -0.15f)
                ctx.scale(1.05f, 1.25f, 0.85f)
                ctx.drawMesh(ctx.meshes.cone, GlColor.BombRed, GlColor.Gold, 0.4f)
                ctx.pop()
                // Golden brass neck collar
                ctx.push()
                ctx.translate(0f, 0.10f, 0f)
                ctx.scale(0.76f, 0.32f, 0.76f)
                ctx.drawMesh(ctx.meshes.torus, GlColor.Gold, GlColor.Cream, 0.95f)
                ctx.pop()
                // Translucent gumball dome head packed with colorful 3D gumballs!
                val gumCols = listOf(GlColor.Magenta, GlColor.Cyan, GlColor.Gold, GlColor.VictoryGreen, GlColor.Orange)
                for (i in 0..5) {
                    val a = timeSec * 1.4f + i * 1.05f
                    ctx.push()
                    ctx.translate(cos(a) * 0.34f, 0.54f + sin(a * 1.7f) * 0.16f, sin(a) * 0.34f)
                    ctx.scale(0.22f)
                    ctx.drawMesh(ctx.meshes.sphere, gumCols[i % gumCols.size], GlColor.White, 0.95f)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.56f, 0f)
                ctx.scale(0.84f, 0.82f, 0.84f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.GlassCyan, GlColor.White, 1.0f)
                ctx.pop()
                // Curled golden opera mustache
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 0.36f, 0.24f, 0.80f)
                    ctx.rotate(side * -18f, 0f, 0f, 1f)
                    ctx.scale(0.36f, 0.13f, 0.16f)
                    ctx.drawMesh(ctx.meshes.sphere, GlColor.Gold, GlColor.Cream, 0.8f)
                    ctx.pop()
                    // Snapping crane claw arms
                    ctx.push()
                    ctx.translate(side * 1.15f, -0.05f + sin(timeSec * 4.5f + side) * 0.18f, 0.25f)
                    ctx.rotate(side * -35f, 0f, 0f, 1f)
                    draw3DArticulatedClaw(ctx, openAngle = 22f + abs(sin(timeSec * 5f)) * 24f, scale = 0.72f)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.58f, 0.78f)
                drawGooglyEyes3D(ctx, spacing = 0.48f * eyeScale, radius = 0.22f * eyeScale, mood = EyeMood.DEADPAN_CYNICAL, lidColor = GlColor.VelvetPurple, timeSec = timeSec)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.08f, 0.76f)
                drawHingedJaw3D(ctx, jawColor = GlColor.Brass, width = 0.54f, openDeg = 8f + abs(sin(timeSec * 5.2f)) * 18f)
                ctx.pop()
            }

            BossMascotType.MADAM_GLITCHELDA_MECHA -> {
                // Curved witch CRT head + armored chassis
                ctx.push()
                ctx.scale(1.05f, 0.84f, 0.82f)
                ctx.drawMesh(ctx.meshes.box, GlColor.CabinetPlum, GlColor.GlitchLime, 0.65f, N64Pattern.METALLIC)
                ctx.pop()
                // Glowing neon witch phosphor face
                ctx.push()
                ctx.translate(0f, 0.02f, 0.42f)
                ctx.scale(0.86f, 0.64f, 0.08f)
                ctx.drawMesh(ctx.meshes.box, if (glitchActive) GlColor.Magenta else GlColor.GlitchLime, GlColor.White, 1.0f, N64Pattern.NEON_CRT)
                ctx.pop()
                // Crooked bent purple wizard hat (brim + 2 angled cone segments)
                ctx.push()
                ctx.translate(0f, 0.52f, 0f)
                ctx.scale(0.95f, 0.16f, 0.95f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.VelvetPurple, GlColor.Gold, 0.45f)
                ctx.pop()
                ctx.push()
                ctx.translate(0.06f, 0.98f, 0f)
                ctx.rotate(-14f, 0f, 0f, 1f)
                ctx.scale(0.62f, 0.95f, 0.62f)
                ctx.drawMesh(ctx.meshes.cone, GlColor.VelvetPurple, GlColor.Magenta, 0.45f)
                ctx.pop()
                // Orbiting mini shield satellites + crackling Tesla coils
                for (i in 0..2) {
                    val a = timeSec * 2.4f + i * 2.094f
                    ctx.push()
                    ctx.translate(cos(a) * 1.45f, sin(a * 1.5f) * 0.25f, sin(a) * 0.9f)
                    ctx.scale(0.24f)
                    ctx.drawMesh(ctx.meshes.star, if (shieldActive) GlColor.Cyan else GlColor.GlitchLime, GlColor.White, 1.0f)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.12f, 0.52f)
                drawGooglyEyes3D(ctx, spacing = 0.48f * eyeScale, radius = 0.21f * eyeScale, mood = EyeMood.ANGRY, lidColor = GlColor.VelvetPurple, timeSec = timeSec)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, -0.26f, 0.44f)
                drawHingedJaw3D(ctx, jawColor = GlColor.VelvetPurple, width = 0.58f, openDeg = 12f + abs(sin(timeSec * 8f)) * 18f, hasGoldTooth = true)
                ctx.pop()
            }
        }
        ctx.pop()
    }

    /**
     * Sculpted 3D Monster Brick (with horns, chomping fangs, or TNT barrel / winged piñata silhouette!).
     */
    fun draw3DMonsterBrick(
        ctx: N64DrawCtx,
        kind: Int, // 0=monster, 1=TNT barrel, 2=armored riveted, 3=golden piñata, 4=multiball capsule
        timeSec: Float,
        eyeScale: Float = 1f
    ) {
        when (kind) {
            1 -> {
                // Red 3D Cylindrical TNT Barrel with brass bands & sizzling spark!
                ctx.push()
                ctx.rotate(90f, 0f, 0f, 1f)
                ctx.scale(0.44f, 0.94f, 0.44f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.BombRed, GlColor.Orange, 0.55f)
                ctx.pop()
                for (ox in listOf(-0.26f, 0.26f)) {
                    ctx.push()
                    ctx.translate(ox, 0f, 0f)
                    ctx.rotate(90f, 0f, 0f, 1f)
                    ctx.scale(0.46f, 0.10f, 0.46f)
                    ctx.drawMesh(ctx.meshes.cylinder, GlColor.Gold, GlColor.Cream, 0.9f, N64Pattern.METALLIC)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.42f, 0f)
                ctx.scale(0.18f + sin(timeSec * 14f) * 0.05f)
                ctx.drawMesh(ctx.meshes.star, GlColor.Gold, GlColor.White, 1.0f)
                ctx.pop()
            }
            3 -> {
                // Winged Golden Piñata Critter!
                draw3DGoldenTicket(ctx, timeSec, eyeScale)
            }
            4 -> {
                // Glowing Cyan Multiball Capsule Pod!
                ctx.push()
                ctx.rotate(90f, 0f, 0f, 1f)
                ctx.scale(0.42f, 0.72f, 0.42f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.Cyan, GlColor.White, 0.95f, N64Pattern.NEON_CRT)
                ctx.pop()
                for (sx in listOf(-0.38f, 0.38f)) {
                    ctx.push()
                    ctx.translate(sx, 0f, 0f)
                    ctx.scale(0.42f)
                    ctx.drawMesh(ctx.meshes.sphere, GlColor.Gold, GlColor.White, 0.95f)
                    ctx.pop()
                }
            }
            else -> {
                // Sculpted Chomping N64 Monster Brick with twin horns & jagged white teeth!
                val col = if (kind == 2) GlColor.Orange else GlColor.Magenta
                ctx.push()
                ctx.scale(0.95f, 0.56f, 0.54f)
                ctx.drawMesh(ctx.meshes.sphere, col, GlColor.Gold, 0.55f, if (kind == 2) N64Pattern.METALLIC else N64Pattern.SOLID)
                ctx.pop()
                // Stubby cartoon horns
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 0.34f, 0.32f, 0.05f)
                    ctx.rotate(side * -22f, 0f, 0f, 1f)
                    ctx.scale(0.14f, 0.28f, 0.14f)
                    ctx.drawMesh(ctx.meshes.cone, GlColor.Cream, GlColor.Gold, 0.7f)
                    ctx.pop()
                }
                // Chomp fangs
                for (fx in listOf(-0.22f, 0.22f)) {
                    ctx.push()
                    ctx.translate(fx, -0.22f, 0.38f)
                    ctx.rotate(180f, 1f, 0f, 0f)
                    ctx.scale(0.09f, 0.18f, 0.09f)
                    ctx.drawMesh(ctx.meshes.cone, GlColor.White, GlColor.Cyan, 0.8f)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.05f, 0.42f)
                drawGooglyEyes3D(ctx, spacing = 0.36f * eyeScale, radius = 0.14f * eyeScale, mood = if (kind == 2) EyeMood.ANGRY else EyeMood.CHEEKY)
                ctx.pop()
            }
        }
    }

    /**
     * Sculpted 3D Whack-a-Gremlin critters: pointy-eared Tin Gremlin, Construction Hard-Hat Bot,
     * and Spherical Cast-Iron Fuse Bomb!
     */
    fun draw3DGremlinTarget(
        ctx: N64DrawCtx,
        kind: Int, // 0=gremlin, 1=armored hardhat, 2=bomb, 3=golden courier
        hp: Int,
        timeSec: Float,
        eyeScale: Float = 1f
    ) {
        when (kind) {
            3 -> draw3DGoldenTicket(ctx, timeSec, eyeScale)
            2 -> {
                // Spherical glossy black cast-iron cartoon bomb with brass neck & sparking fuse!
                ctx.push()
                ctx.scale(0.68f, 0.66f, 0.68f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Charcoal, GlColor.BombRed, 0.9f, N64Pattern.METALLIC)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.66f, 0f)
                ctx.scale(0.24f, 0.20f, 0.24f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.Brass, GlColor.Gold, 0.85f)
                ctx.pop()
                ctx.push()
                ctx.translate(0.14f, 0.95f, 0f)
                ctx.rotate(timeSec * 220f, 0f, 0f, 1f)
                ctx.scale(0.24f + sin(timeSec * 16f) * 0.06f)
                ctx.drawMesh(ctx.meshes.star, GlColor.Gold, GlColor.BombRed, 1.0f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.12f, 0.58f)
                drawGooglyEyes3D(ctx, spacing = 0.42f * eyeScale, radius = 0.18f * eyeScale, mood = EyeMood.ANGRY)
                ctx.pop()
            }
            else -> {
                val bodyCol = if (kind == 1) GlColor.Orange else GlColor.VictoryGreen
                // Rounded gremlin torso/head
                ctx.push()
                ctx.scale(0.64f, 0.72f, 0.58f)
                ctx.drawMesh(ctx.meshes.sphere, bodyCol, GlColor.Gold, 0.5f)
                ctx.pop()
                // Pointy cartoon ears!
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 0.68f, 0.18f, 0f)
                    ctx.rotate(side * -72f, 0f, 0f, 1f)
                    ctx.scale(0.20f, 0.44f, 0.16f)
                    ctx.drawMesh(ctx.meshes.cone, bodyCol, GlColor.GlitchLime, 0.4f)
                    ctx.pop()
                }
                // Removable 3D Construction Hard-Hat if Armored & HP >= 2!
                if (kind == 1 && hp >= 2) {
                    ctx.push()
                    ctx.translate(0f, 0.42f, 0f)
                    ctx.scale(0.76f, 0.58f, 0.74f)
                    ctx.drawMesh(ctx.meshes.hemisphere, GlColor.Gold, GlColor.Cream, 0.95f)
                    ctx.pop()
                    ctx.push()
                    ctx.translate(0f, 0.42f, 0.12f)
                    ctx.scale(0.84f, 0.10f, 0.88f)
                    ctx.drawMesh(ctx.meshes.cylinder, GlColor.WarmGold, GlColor.Gold, 0.85f)
                    ctx.pop()
                } else {
                    // Spinning brass wind-up key on gremlin crown!
                    ctx.push()
                    ctx.translate(0f, 0.82f, 0f)
                    ctx.rotate(timeSec * 180f, 0f, 1f, 0f)
                    ctx.scale(0.30f, 0.24f, 0.14f)
                    ctx.drawMesh(ctx.meshes.torus, GlColor.Gold, GlColor.Cream, 0.95f)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.14f, 0.50f)
                drawGooglyEyes3D(ctx, spacing = 0.40f * eyeScale, radius = 0.18f * eyeScale, mood = EyeMood.CHEEKY, lidColor = bodyCol)
                ctx.pop()
            }
        }
    }

    /**
     * Sculpted 3D Domed Bug-UFO Saucer with rotating saucer ring, glass dome & alien antennae!
     */
    fun draw3DBugUfo(
        ctx: N64DrawCtx,
        isDiveBomber: Boolean,
        isGold: Boolean,
        timeSec: Float,
        eyeScale: Float = 1f
    ) {
        val hullCol = when {
            isGold -> GlColor.Gold
            isDiveBomber -> GlColor.BombRed
            else -> GlColor.GlitchLime
        }
        ctx.push()
        ctx.rotate(sin(timeSec * 4f) * 10f, 0f, 0f, 1f)
        // Metallic saucer disc + spinning ring
        ctx.push()
        ctx.scale(0.85f, 0.26f, 0.85f)
        ctx.drawMesh(ctx.meshes.sphere, hullCol, GlColor.Cyan, 0.9f, N64Pattern.METALLIC)
        ctx.pop()
        ctx.push()
        ctx.rotate(timeSec * 120f, 0f, 1f, 0f)
        ctx.scale(0.76f, 0.26f, 0.76f)
        ctx.drawMesh(ctx.meshes.torus, GlColor.Chrome, GlColor.Magenta, 1.0f)
        ctx.pop()
        // Translucent cockpit dome
        ctx.push()
        ctx.translate(0f, 0.12f, 0f)
        ctx.scale(0.48f, 0.48f, 0.48f)
        ctx.drawMesh(ctx.meshes.hemisphere, GlColor.GlassCyan, GlColor.White, 1.0f)
        ctx.pop()
        // Bug antennae
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.26f, 0.56f, 0f)
            ctx.rotate(side * -24f, 0f, 0f, 1f)
            ctx.scale(0.06f, 0.34f, 0.06f)
            ctx.drawMesh(ctx.meshes.cylinder, GlColor.Magenta, GlColor.Gold, 0.7f)
            ctx.pop()
        }
        ctx.push()
        ctx.translate(0f, 0.18f, 0.48f)
        drawGooglyEyes3D(ctx, spacing = 0.36f * eyeScale, radius = 0.16f * eyeScale, mood = EyeMood.ANGRY)
        ctx.pop()
        ctx.pop()
    }

    /**
     * Swept-wing N64 3D Arwing-style Starfighter with banking tilt, canopy, blasters & glowing thrusters!
     */
    fun draw3DStarfighter(ctx: N64DrawCtx, bankDeg: Float, shielded: Boolean, timeSec: Float) {
        ctx.push()
        ctx.rotate(bankDeg, 0f, 0f, 1f)
        // Pointed nose cone fuselage
        ctx.push()
        ctx.scale(0.36f, 1.15f, 0.34f)
        ctx.drawMesh(ctx.meshes.cone, GlColor.Cream, GlColor.Cyan, 0.85f, N64Pattern.METALLIC)
        ctx.pop()
        // Swept left & right delta wings
        for (side in listOf(-1f, 1f)) {
            ctx.push()
            ctx.translate(side * 0.20f, -0.10f, 0f)
            ctx.scale(side * 0.92f, 0.78f, 0.65f)
            ctx.drawMesh(ctx.meshes.wing, GlColor.Cyan, GlColor.Magenta, 0.85f)
            ctx.pop()
        }
        // Glass cockpit canopy
        ctx.push()
        ctx.translate(0f, 0.02f, 0.22f)
        ctx.scale(0.22f, 0.34f, 0.18f)
        ctx.drawMesh(ctx.meshes.sphere, GlColor.Magenta, GlColor.White, 1.0f)
        ctx.pop()
        // Engine thruster flare
        ctx.push()
        ctx.translate(0f, -0.66f, 0f)
        ctx.scale(0.20f, 0.28f + sin(timeSec * 22f) * 0.08f, 0.20f)
        ctx.drawMesh(ctx.meshes.sphere, GlColor.Gold, GlColor.Orange, 1.0f, N64Pattern.NEON_CRT)
        ctx.pop()
        if (shielded) {
            ctx.push()
            ctx.scale(1.15f, 0.95f, 0.55f)
            ctx.drawMesh(ctx.meshes.torus, GlColor.VictoryGreen, GlColor.Cyan, 1.0f, N64Pattern.NEON_CRT)
            ctx.pop()
        }
        ctx.pop()
    }

    /**
     * Articulated 3-finger 3D Steel Claw whose curved prongs physically open and clamp!
     */
    fun draw3DArticulatedClaw(ctx: N64DrawCtx, openAngle: Float, scale: Float = 1f) {
        ctx.push()
        ctx.scale(scale)
        // Chrome top hub
        ctx.push()
        ctx.scale(0.36f, 0.32f, 0.36f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.Chrome, GlColor.Cyan, 0.95f, N64Pattern.METALLIC)
        ctx.pop()
        // 3 hinged prongs spaced 120 deg apart
        for (i in 0..2) {
            ctx.push()
            ctx.rotate(i * 120f, 0f, 1f, 0f)
            ctx.translate(0.20f, -0.10f, 0f)
            ctx.rotate(openAngle, 0f, 0f, 1f)
            // Upper arm
            ctx.push()
            ctx.translate(0.08f, -0.26f, 0f)
            ctx.rotate(-22f, 0f, 0f, 1f)
            ctx.scale(0.08f, 0.52f, 0.08f)
            ctx.drawMesh(ctx.meshes.cylinder, GlColor.Chrome, GlColor.Gold, 0.95f)
            ctx.pop()
            // Lower inward scoop tip
            ctx.push()
            ctx.translate(0.04f, -0.62f, 0f)
            ctx.rotate(34f, 0f, 0f, 1f)
            ctx.scale(0.09f, 0.42f, 0.09f)
            ctx.drawMesh(ctx.meshes.cone, GlColor.Gold, GlColor.Cream, 0.95f)
            ctx.pop()
            ctx.pop()
        }
        ctx.pop()
    }

    /**
     * Sculpted 3D Plush Critters for the Claw Machine:
     * 0 = Teddy Bear (round ears + snout + belly), 1 = Spiked Dino, 2 = Rubber Duck, 3 = Iron Anvil Dud!
     */
    fun draw3DPlushCritter(
        ctx: N64DrawCtx,
        species: Int,
        color: GlColor,
        timeSec: Float,
        eyeScale: Float = 1f
    ) {
        ctx.push()
        ctx.rotate(sin(timeSec * 3.5f + species) * 14f, 0f, 1f, 0f)
        when (species) {
            3 -> {
                // Heavy Iron Anvil Dud
                ctx.push()
                ctx.scale(0.75f, 0.48f, 0.48f)
                ctx.drawMesh(ctx.meshes.box, GlColor.Charcoal, GlColor.BombRed, 0.85f, N64Pattern.METALLIC)
                ctx.pop()
                ctx.push()
                ctx.translate(0.45f, 0.10f, 0f)
                ctx.rotate(-90f, 0f, 0f, 1f)
                ctx.scale(0.22f, 0.44f, 0.22f)
                ctx.drawMesh(ctx.meshes.cone, GlColor.Charcoal, GlColor.BombRed, 0.8f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.05f, 0.30f)
                drawGooglyEyes3D(ctx, spacing = 0.32f * eyeScale, radius = 0.14f * eyeScale, mood = EyeMood.GRUMPY)
                ctx.pop()
            }
            2 -> {
                // Plump 3D Rubber Duck with orange bill & tail tuft!
                ctx.push()
                ctx.scale(0.56f, 0.46f, 0.62f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Gold, GlColor.Cream, 0.7f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.40f, 0.14f)
                ctx.scale(0.38f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Gold, GlColor.Cream, 0.7f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.34f, 0.50f)
                ctx.rotate(90f, 1f, 0f, 0f)
                ctx.scale(0.22f, 0.28f, 0.14f)
                ctx.drawMesh(ctx.meshes.cone, GlColor.Orange, GlColor.Gold, 0.6f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.46f, 0.44f)
                drawGooglyEyes3D(ctx, spacing = 0.28f * eyeScale, radius = 0.12f * eyeScale, mood = EyeMood.HAPPY)
                ctx.pop()
            }
            1 -> {
                // Spiked 3D Mini-Dino with dorsal ridge cones & snout!
                ctx.push()
                ctx.scale(0.56f, 0.62f, 0.54f)
                ctx.drawMesh(ctx.meshes.sphere, color, GlColor.GlitchLime, 0.5f)
                ctx.pop()
                for (i in 0..2) {
                    ctx.push()
                    ctx.translate(0f, 0.52f - i * 0.14f, -0.18f - i * 0.14f)
                    ctx.scale(0.14f, 0.26f, 0.14f)
                    ctx.drawMesh(ctx.meshes.cone, GlColor.Gold, GlColor.Cream, 0.7f)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.14f, 0.46f)
                drawGooglyEyes3D(ctx, spacing = 0.34f * eyeScale, radius = 0.14f * eyeScale, mood = EyeMood.CHEEKY)
                ctx.pop()
            }
            else -> {
                // Cute 3D Teddy Bear with round ears, belly patch & stubby paws!
                ctx.push()
                ctx.translate(0f, -0.18f, 0f)
                ctx.scale(0.52f, 0.52f, 0.46f)
                ctx.drawMesh(ctx.meshes.sphere, color, GlColor.Cream, 0.4f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.34f, 0.04f)
                ctx.scale(0.44f)
                ctx.drawMesh(ctx.meshes.sphere, color, GlColor.Cream, 0.4f)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 0.36f, 0.66f, 0f)
                    ctx.scale(0.18f)
                    ctx.drawMesh(ctx.meshes.sphere, color, GlColor.Gold, 0.4f)
                    ctx.pop()
                }
                // Cream snout muzzle
                ctx.push()
                ctx.translate(0f, 0.24f, 0.42f)
                ctx.scale(0.22f, 0.16f, 0.16f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Cream, GlColor.Gold, 0.5f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.40f, 0.40f)
                drawGooglyEyes3D(ctx, spacing = 0.30f * eyeScale, radius = 0.13f * eyeScale, mood = EyeMood.HAPPY)
                ctx.pop()
            }
        }
        ctx.pop()
    }

    /**
     * 4 Distinct Banjo/Conker-style 3D Elite Mini-Boss Warden Rigs guarding ELITE_CABINET nodes!
     */
    fun draw3DEliteWardenRig(
        ctx: N64DrawCtx,
        warden: EliteWarden,
        timeSec: Float,
        sabotageActive: Boolean = false,
        eyeScale: Float = 1f
    ) {
        val hover = sin(timeSec * 4.0f) * 0.12f
        ctx.push()
        ctx.translate(0f, hover, 0f)
        ctx.rotate(sin(timeSec * 2.3f) * 18f, 0f, 1f, 0f)

        when (warden) {
            EliteWarden.BARON_VON_FLIPPER -> {
                // Monocled Spring-Bumper Aristocrat with tall purple top-hat & pinball cape!
                ctx.push()
                ctx.scale(0.86f, 0.78f, 0.82f)
                ctx.drawMesh(ctx.meshes.sphere, if (sabotageActive) GlColor.GlitchLime else GlColor.Orange, GlColor.Gold, 0.9f, N64Pattern.METALLIC)
                ctx.pop()
                ctx.push()
                ctx.scale(0.95f, 0.38f, 0.95f)
                ctx.drawMesh(ctx.meshes.thickTorus, GlColor.Gold, GlColor.Cream, 1.0f)
                ctx.pop()
                // Tall aristocratic top-hat
                ctx.push()
                ctx.translate(0f, 0.68f, 0f)
                ctx.scale(0.75f, 0.12f, 0.75f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.VelvetPurple, GlColor.Gold, 0.5f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 1.05f, 0f)
                ctx.scale(0.46f, 0.68f, 0.46f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.VelvetPurple, GlColor.Magenta, 0.5f)
                ctx.pop()
                // Shiny brass monocle ring over right eye
                ctx.push()
                ctx.translate(0.24f, 0.24f, 0.84f)
                ctx.rotate(90f, 1f, 0f, 0f)
                ctx.scale(0.24f, 0.12f, 0.24f)
                ctx.drawMesh(ctx.meshes.torus, GlColor.Gold, GlColor.Cream, 1.0f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.24f, 0.76f)
                drawGooglyEyes3D(ctx, spacing = 0.44f * eyeScale, radius = 0.19f * eyeScale, mood = EyeMood.DEADPAN_CYNICAL, lidColor = GlColor.Orange)
                ctx.pop()
            }
            EliteWarden.SIR_QUACKS_A_LOT -> {
                // Armored Tin Carnival Duck Knight with knight helm plume & shield!
                ctx.push()
                ctx.scale(0.76f, 0.72f, 0.82f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Chrome, GlColor.Cyan, 0.95f, N64Pattern.METALLIC)
                ctx.pop()
                // Orange duck bill protruding forward
                ctx.push()
                ctx.translate(0f, -0.05f, 0.82f)
                ctx.rotate(90f, 1f, 0f, 0f)
                ctx.scale(0.38f, 0.44f, 0.18f)
                ctx.drawMesh(ctx.meshes.cone, GlColor.Orange, GlColor.Gold, 0.8f)
                ctx.pop()
                // Knight crest plume
                ctx.push()
                ctx.translate(0f, 0.84f, 0f)
                ctx.scale(0.18f, 0.48f, 0.65f)
                ctx.drawMesh(ctx.meshes.wedge, GlColor.BombRed, GlColor.Gold, 0.7f)
                ctx.pop()
                // Flapping tin wings
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 0.82f, 0.05f, 0f)
                    ctx.rotate(side * (25f + sin(timeSec * 8f) * 20f), 0f, 0f, 1f)
                    ctx.scale(side * 0.56f, 0.34f, 0.28f)
                    ctx.drawMesh(ctx.meshes.wing, GlColor.Chrome, GlColor.Gold, 0.9f)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.26f, 0.74f)
                drawGooglyEyes3D(ctx, spacing = 0.42f * eyeScale, radius = 0.18f * eyeScale, mood = EyeMood.ANGRY)
                ctx.pop()
            }
            EliteWarden.PUCK_ZILLA_64 -> {
                // Bully Spiked Hockey-Puck Bouncer with neon visor & horns!
                ctx.push()
                ctx.rotate(90f, 1f, 0f, 0f)
                ctx.scale(0.95f, 0.44f, 0.95f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.Charcoal, GlColor.Cyan, 0.95f, N64Pattern.METALLIC)
                ctx.pop()
                ctx.push()
                ctx.rotate(90f, 1f, 0f, 0f)
                ctx.scale(0.98f, 0.55f, 0.98f)
                ctx.drawMesh(ctx.meshes.torus, if (sabotageActive) GlColor.BombRed else GlColor.Cyan, GlColor.White, 1.0f, N64Pattern.NEON_CRT)
                ctx.pop()
                for (side in listOf(-1f, 1f)) {
                    ctx.push()
                    ctx.translate(side * 0.62f, 0.72f, 0f)
                    ctx.rotate(side * -28f, 0f, 0f, 1f)
                    ctx.scale(0.20f, 0.46f, 0.20f)
                    ctx.drawMesh(ctx.meshes.cone, GlColor.Gold, GlColor.BombRed, 0.9f)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0f, 0.18f, 0.32f)
                drawGooglyEyes3D(ctx, spacing = 0.50f * eyeScale, radius = 0.21f * eyeScale, mood = EyeMood.ANGRY)
                ctx.pop()
            }
            EliteWarden.CAPTAIN_SLAM_DUNK -> {
                // Showboat Textured Basketball Mascot with neon sweatband & golden rim crown!
                ctx.push()
                ctx.scale(0.88f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Orange, GlColor.Gold, 0.65f, N64Pattern.BASKETBALL)
                ctx.pop()
                // Neon cyan sweatband torus
                ctx.push()
                ctx.translate(0f, 0.42f, 0f)
                ctx.scale(0.82f, 0.26f, 0.82f)
                ctx.drawMesh(ctx.meshes.torus, GlColor.Cyan, GlColor.White, 0.95f, N64Pattern.VELVET_PLUSH)
                ctx.pop()
                // Mini golden hoop crown on top
                ctx.push()
                ctx.translate(0f, 0.86f, 0f)
                ctx.scale(0.54f, 0.20f, 0.54f)
                ctx.drawMesh(ctx.meshes.thickTorus, GlColor.BombRed, GlColor.Gold, 1.0f, N64Pattern.METALLIC)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0.14f, 0.82f)
                drawGooglyEyes3D(ctx, spacing = 0.46f * eyeScale, radius = 0.20f * eyeScale, mood = EyeMood.CHEEKY, lidColor = GlColor.Orange)
                ctx.pop()
            }
        }
        ctx.pop()
    }

    /**
     * Chunky 3D Banjo-style Spotted Pinball Mushroom Bumper that flashes and squashes on impact!
     */
    fun draw3DMushroomBumper(ctx: N64DrawCtx, color: GlColor, flash: Float, timeSec: Float) {
        val pulse = 1.0f + flash * 0.26f
        ctx.push()
        ctx.scale(pulse, 1.0f - flash * 0.12f, pulse)
        // Base chrome pedestal
        ctx.push()
        ctx.scale(0.46f, 0.42f, 0.46f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.Chrome, GlColor.Cyan, 0.95f, N64Pattern.METALLIC)
        ctx.pop()
        // Painted spotted toadstool cap!
        ctx.push()
        ctx.translate(0f, 0.26f, 0f)
        ctx.scale(0.80f, 0.50f, 0.80f)
        ctx.drawMesh(
            ctx.meshes.hemisphere,
            if (flash > 0.2f) GlColor.Gold else color,
            GlColor.White,
            0.95f,
            N64Pattern.MUSHROOM_SPOTS,
            emissive = flash * 0.75f
        )
        ctx.pop()
        // Spinning top star crest
        ctx.push()
        ctx.translate(0f, 0.58f, 0f)
        ctx.rotate(timeSec * 80f, 0f, 1f, 0f)
        ctx.scale(0.32f, 0.14f, 0.32f)
        ctx.drawMesh(ctx.meshes.star, GlColor.Cream, GlColor.Gold, 1.0f, N64Pattern.METALLIC, emissive = 0.25f + flash * 0.6f)
        ctx.pop()
        ctx.pop()
    }

    /**
     * 3D Carnival Target (0=yellow duck, 1=armored tin duck, 2=bullseye disc, 3=red dynamite, 4=golden ticket)
     */
    fun draw3DGalleryTarget(ctx: N64DrawCtx, kind: Int, hp: Int, timeSec: Float, eyeScale: Float = 1f) {
        when (kind) {
            4 -> draw3DGoldenTicket(ctx, timeSec, eyeScale)
            3 -> draw3DMonsterBrick(ctx, kind = 1, timeSec = timeSec, eyeScale = eyeScale) // Red TNT barrel
            2 -> {
                // Red/White/Gold 3D Bullseye Disc
                ctx.push()
                ctx.rotate(90f, 1f, 0f, 0f)
                ctx.scale(0.65f, 0.16f, 0.65f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.BombRed, GlColor.White, 0.85f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0f, 0.09f)
                ctx.rotate(90f, 1f, 0f, 0f)
                ctx.scale(0.42f, 0.10f, 0.42f)
                ctx.drawMesh(ctx.meshes.cylinder, GlColor.Cream, GlColor.Gold, 0.9f)
                ctx.pop()
                ctx.push()
                ctx.translate(0f, 0f, 0.15f)
                ctx.scale(0.18f)
                ctx.drawMesh(ctx.meshes.sphere, GlColor.Gold, GlColor.White, 1.0f)
                ctx.pop()
            }
            else -> {
                val isArmored = kind == 1 && hp >= 2
                val bodyCol = if (isArmored) GlColor.Chrome else GlColor.Gold
                ctx.push()
                ctx.scale(0.60f, 0.44f, 0.50f)
                ctx.drawMesh(ctx.meshes.sphere, bodyCol, GlColor.Cream, 0.85f, if (isArmored) N64Pattern.METALLIC else N64Pattern.VELVET_PLUSH)
                ctx.pop()
                // Cheeky upturned carnival duck tail + flapping side wing!
                ctx.push()
                ctx.translate(-0.48f, 0.16f, 0f)
                ctx.rotate(35f, 0f, 0f, 1f)
                ctx.scale(0.26f, 0.22f, 0.24f)
                ctx.drawMesh(ctx.meshes.cone, bodyCol, GlColor.Cream, 0.75f)
                ctx.pop()
                ctx.push()
                ctx.translate(-0.04f, 0.04f, 0.42f)
                ctx.rotate(sin(timeSec * 10f) * 18f, 1f, 0f, 0f)
                ctx.scale(0.36f, 0.24f, 0.18f)
                ctx.drawMesh(ctx.meshes.wing, if (isArmored) GlColor.Cyan else GlColor.WarmGold, GlColor.Cream, 0.8f)
                ctx.pop()
                ctx.push()
                ctx.translate(0.18f, 0.38f, 0.04f)
                ctx.scale(0.36f)
                ctx.drawMesh(ctx.meshes.sphere, bodyCol, GlColor.Cyan, 0.8f)
                ctx.pop()
                ctx.push()
                ctx.translate(0.52f, 0.34f, 0.04f)
                ctx.rotate(-90f, 0f, 0f, 1f)
                ctx.scale(0.18f, 0.28f, 0.16f)
                ctx.drawMesh(ctx.meshes.cone, GlColor.Orange, GlColor.Gold, 0.7f)
                ctx.pop()
                if (isArmored) {
                    ctx.push()
                    ctx.translate(0.18f, 0.62f, 0.04f)
                    ctx.scale(0.40f, 0.32f, 0.40f)
                    ctx.drawMesh(ctx.meshes.hemisphere, GlColor.Cyan, GlColor.White, 1.0f, N64Pattern.METALLIC)
                    ctx.pop()
                }
                ctx.push()
                ctx.translate(0.18f, 0.42f, 0.34f)
                drawGooglyEyes3D(ctx, spacing = 0.26f * eyeScale, radius = 0.12f * eyeScale, mood = if (isArmored) EyeMood.ANGRY else EyeMood.CHEEKY)
                ctx.pop()
            }
        }
    }

    /**
     * 3D Neon Air Hockey Mallet with handle knob (and angry googly eyes for the cheeky AI bot!)
     */
    fun draw3DHockeyMallet(ctx: N64DrawCtx, color: GlColor, isAi: Boolean, eyeScale: Float = 1f) {
        ctx.push()
        ctx.scale(0.68f, 0.22f, 0.68f)
        ctx.drawMesh(ctx.meshes.cylinder, color, GlColor.White, 0.95f, N64Pattern.NEON_CRT)
        ctx.pop()
        ctx.push()
        ctx.translate(0f, 0.22f, 0f)
        ctx.scale(0.28f, 0.36f, 0.28f)
        ctx.drawMesh(ctx.meshes.cylinder, GlColor.Chrome, GlColor.Gold, 1.0f, N64Pattern.METALLIC)
        ctx.pop()
        if (isAi) {
            ctx.push()
            ctx.translate(0f, 0.32f, 0.28f)
            drawGooglyEyes3D(ctx, spacing = 0.34f * eyeScale, radius = 0.14f * eyeScale, mood = EyeMood.ANGRY)
            ctx.pop()
        }
    }
}
