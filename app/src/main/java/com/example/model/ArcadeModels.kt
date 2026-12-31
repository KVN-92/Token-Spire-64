package com.example.model

import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

enum class ArcadeGameType(
    val title: String,
    val eraBadge: String,
    val shortCode: String,
    val controlsHint: String,
    val cabinetQuip: String
) {
    BRICK_BREAKER(
        title = "Chomp-Brick Breaker",
        eraBadge = "1991 Rare-CRT 64",
        shortCode = "BRK",
        controlsHint = "Drag paddle left/right! Smash TNT, bumpers & fleeing golden piñatas! Tap to release sticky balls!",
        cabinetQuip = "Guh-huh! Those bricks upstairs bite back—and no, the devs didn't give you an Expansion Pak!"
    ),
    WHACK_A_BOT(
        title = "Whack-a-Gremlin Grid",
        eraBadge = "1984 Mech-LED 64",
        shortCode = "WHK",
        controlsHint = "Tap popping tin gremlins before combo decays! Double-tap hard-hats & dodge hissing red fizz-bombs!",
        cabinetQuip = "Oi, watch the glass, mate! Nine holes of grumpy tin gremlins and zero health-and-safety budget!"
    ),
    SPACE_INVADER(
        title = "Bug-UFO Blaster",
        eraBadge = "1980 Phosphor 64",
        shortCode = "SPC",
        controlsHint = "Drag starfighter with auto-blasters! Press the glowing CONTEXT SENSITIVE Mega Blast button when full!",
        cabinetQuip = "BING! See that big shiny button? It's Context Sensitive—means press it when glowing, genius!"
    ),
    SKEE_BALL(
        title = "Chatter-Mouth Skee Roll",
        eraBadge = "1987 Alley Ramp 64",
        shortCode = "SKE",
        controlsHint = "Swipe UP the 2.5D ramp! Swipe speed sets power; sideways curve spins balls into 1000-pt mouths!",
        cabinetQuip = "Feed my big golden gob! Miss the 1000-ring and Clink's gonna mock you till the sequel!"
    ),
    CLAW_MACHINE(
        title = "Grabby-Plush Crane",
        eraBadge = "1994 Glass Bay 64",
        shortCode = "CLW",
        controlsHint = "Drag gantry horizontally (watch the pendulum sway!) and smack DROP CLAW over squirming critters!",
        cabinetQuip = "Rigged? ME?! Perish the thought, sunshine—buy a sticky grip pin if your claws feel buttery!"
    ),
    RHYTHM_TAPPER(
        title = "Kazoo-Beat Tapper",
        eraBadge = "1998 Marimba-Synth 64",
        shortCode = "RHY",
        controlsHint = "Tap the 4 chunky N64 fret buttons as faceted 3D beat gems cross the glowing strike bar!",
        cabinetQuip = "Tuba oom-pah meets cyber-rave! Miss a beat and even the xylophone laughs at ya!"
    ),
    PINBALL_TABLE(
        title = "Bumper-Castle Pinball",
        eraBadge = "1992 Silverball 64",
        shortCode = "PIN",
        controlsHint = "Tap LEFT/RIGHT halves to snap chunky 3D flippers! Bash mushroom bumpers & drop-targets for MULTIBALL!",
        cabinetQuip = "Tilt me one more time, squirt, and I'll swallow your quarter whole! Now watch these bumpers bounce!"
    ),
    SHOOTING_GALLERY(
        title = "Quack-Shot Gallery",
        eraBadge = "1986 Carnival Lightgun 64",
        shortCode = "SHG",
        controlsHint = "Tap scrolling 3D carnival ducks & bullseyes! Double-tap armored tin ducks & dodge red dynamite!",
        cabinetQuip = "Step right up! Three tiers of cheeky tin ducks, zero refunds, and suspiciously spicy dynamite!"
    ),
    AIR_HOCKEY(
        title = "Turbo-Puck Air Hockey",
        eraBadge = "1995 Neon Rink 64",
        shortCode = "HOC",
        controlsHint = "Drag your cyan 3D striker to smash the glowing puck past the cheeky googly-eyed 3D AI goalie!",
        cabinetQuip = "Careful, mate—that AI mallet cheats, trash-talks, and has way better wrist snap than you!"
    ),
    BASKETBALL_HOOPS(
        title = "Hoops-Hoopster 64",
        eraBadge = "1993 Alley-Oop 64",
        shortCode = "BKT",
        controlsHint = "Swipe UP toward the 3D rim! Nail swishes in a row for ON-FIRE streaks as the backboard starts sliding!",
        cabinetQuip = "Nothing but net... or clanking violently off the plastic cage while Clink laughs hysterically!"
    ),
    TOWER_STACKER(
        title = "Stacker-Tower Drop",
        eraBadge = "2008 Modern Redemption 64",
        shortCode = "STK",
        controlsHint = "Tap SLAM when the gliding 3D neon block lines up! Overhangs shear off—climb high for MEGA multipliers!",
        cabinetQuip = "Modern mall redemption, 90s polygon sass! One pixel off and watch your tower crumble, sunshine!"
    ),
    CYCLONE_STOPPER(
        title = "Cyclone-Spin Stopper",
        eraBadge = "2012 LED Jackpot 64",
        shortCode = "CYC",
        controlsHint = "Tap STOP right as the orbiting 3D plasma orb hits the glowing JACKPOT bulb! Chain streaks for 5x fever!",
        cabinetQuip = "Twenty-four blinding bulbs and one tiny gold jackpot wedge—totally not rigged, cross my motherboard!"
    ),
    COIN_PUSHER(
        title = "Coin-Pusher Avalanche",
        eraBadge = "2016 Cascade Deck 64",
        shortCode = "CSH",
        controlsHint = "Tap left/center/right drop chutes to rain 3D quarters onto the sliding shelf and shove Golden Tickets off the edge!",
        cabinetQuip = "Just ONE more coin and the whole golden cliff collapses! Famous last words of every mall tourist!"
    );

    val isModernCabinet: Boolean
        get() = this == TOWER_STACKER || this == CYCLONE_STOPPER || this == COIN_PUSHER
}

enum class EliteWarden(
    val wardenName: String,
    val titleTag: String,
    val sabotageName: String,
    val introQuip: String,
    val defeatQuip: String
) {
    BARON_VON_FLIPPER(
        wardenName = "Baron Von Flipper",
        titleTag = "Monocled Spring-Bumper Aristocrat",
        sabotageName = "MONOCLE STATIC BURST",
        introQuip = "Hmph! A peasant with a velvet coin purse?! Guards, scramble his CRT controls!",
        defeatQuip = "My precious monocle! Take one of my Rare Charms and get out of my VIP lounge!"
    ),
    SIR_QUACKS_A_LOT(
        wardenName = "Sir Quacks-a-Lot",
        titleTag = "Tin-Plated Carnival Duck Knight",
        sabotageName = "ARMORED TIN WAVE",
        introQuip = "QUACK-HALT! None shall pass my shooting gallery without eating double-plated tin!",
        defeatQuip = "Bawk—I mean QUACK! Fine, pick a Rare Relic from my feathered hoard!"
    ),
    PUCK_ZILLA_64(
        wardenName = "Puck-zilla 64",
        titleTag = "Bully Hockey-Puck Bouncer",
        sabotageName = "TURBO ICE OVERCLOCK",
        introQuip = "Oi! Shrink-wrap yer thumbs, twerp—I'm cranking this cabinet to OVERDRIVE!",
        defeatQuip = "Oof, right in the vulcanized rubber! Go on, snag a Rare Relic, champ!"
    ),
    CAPTAIN_SLAM_DUNK(
        wardenName = "Captain Slam-Dunk",
        titleTag = "High-Top Swish Showboat",
        sabotageName = "REVERSE-JAM MIRROR",
        introQuip = "BOOM-SHAKALAKA! Let's see you score when I flip your joystick upside down!",
        defeatQuip = "Ankles officially broken! Respect, kid—draft a Rare Relic off the trophy rack!"
    )
}

enum class MallWorldTheme(
    val zoneNumber: Int,
    val title: String,
    val subtitle: String,
    val bossType: BossMascotType,
    val glitcheldaRhyme: String,
    val clinkQuip: String
) {
    NEON_PLAZA(
        zoneNumber = 1,
        title = "Neon Carpet Plaza",
        subtitle = "Blacklight Confetti Atrium",
        bossType = BossMascotType.KING_BUMPER_BELLY,
        glitcheldaRhyme = "Your token pouch looks awfully thin, you clumsy arcade pest / King Bumper-Belly waits upstairs to bounce you out my nest!",
        clinkQuip = "Did that TV-headed witch just rhyme 'pest' with 'nest'? Quick, grab relics before my zipper cringes off!"
    ),
    FOOD_JUNGLE(
        zoneNumber = 2,
        title = "Tiki Food-Court Jungle",
        subtitle = "Nacho-River Rainforest",
        bossType = BossMascotType.LORD_GRABBY_PAWS,
        glitcheldaRhyme = "Through sticky soda swamps you trudge with shiny lanyard pins / Yet Grabby-Paws will pinch your snacks before the third phase spins!",
        clinkQuip = "Even the potted palms have googly eyes watching our tickets. Let's stack multiball charms and break the framerate!"
    ),
    ASTRO_DOME(
        zoneNumber = 3,
        title = "Astro-Dome Megaplex",
        subtitle = "Rooftop Starlight Mainframe",
        bossType = BossMascotType.MADAM_GLITCHELDA_MECHA,
        glitcheldaRhyme = "You climbed my glowing escalators?! Bah! Prepare to weep / My morphing Mecha-CRT puts high-score dreams to sleep!",
        clinkQuip = "Top floor, partner! Time to turn this rhyming toaster into a 10,000-ticket paper receipt!"
    );

    companion object {
        fun forZone(zone: Int): MallWorldTheme = when ((zone - 1).coerceAtLeast(0) % 3) {
            0 -> NEON_PLAZA
            1 -> FOOD_JUNGLE
            else -> ASTRO_DOME
        }
    }
}

enum class BossMascotType(
    val bossName: String,
    val titleTag: String,
    val phaseGames: List<ArcadeGameType>,
    val introRhyme: String,
    val phaseMorphTaunt: String,
    val defeatCry: String
) {
    KING_BUMPER_BELLY(
        bossName = "King Bumper-Belly",
        titleTag = "Pompous Pinball-Jukebox Monarch",
        phaseGames = listOf(ArcadeGameType.PINBALL_TABLE, ArcadeGameType.BRICK_BREAKER, ArcadeGameType.BASKETBALL_HOOPS),
        introRhyme = "BWAH-HAH! Marvelous! Another skint tourist! Let's bounce your quarters across THREE cabinets!",
        phaseMorphTaunt = "OI, MY ROYAL CHROME! Right, eat static—let's see how your thumbs fancy THIS game!",
        defeatCry = "Bollocks to my springs! Dethroned by a talking coin purse—wah-buh-oooh!"
    ),
    LORD_GRABBY_PAWS(
        bossName = "Lord Grabby-Paws",
        titleTag = "The Great Mighty Gumball Tenor",
        phaseGames = listOf(ArcadeGameType.CLAW_MACHINE, ArcadeGameType.SHOOTING_GALLERY, ArcadeGameType.COIN_PUSHER),
        introRhyme = "MI-MI-MIII! I am the Great Mighty Gumball Crane, and I'm going to throw decoy bombs at your brain!",
        phaseMorphTaunt = "HOW UTTERLY RUDE! Flip the controller wires and cue the next act, maestro!",
        defeatCry = "Flushed down the prize chute! My agent promised me a Banjo-Threeie cameo...!"
    ),
    MADAM_GLITCHELDA_MECHA(
        bossName = "Glitchelda's Mecha-CRT",
        titleTag = "Rhyming Witch-Bot of Dubious Framerates",
        phaseGames = listOf(ArcadeGameType.SPACE_INVADER, ArcadeGameType.TOWER_STACKER, ArcadeGameType.CYCLONE_STOPPER),
        introRhyme = "Three screens of doom, reversed controls, and static in your eyes / Kiss every shiny quarter in that Cheeky Pouch goodbye!",
        phaseMorphTaunt = "DRAT YOUR SYNERGIES! Channel-surf into OVERDRIVE—try surviving THIS cartridge!",
        defeatCry = "NOOO! My CRT's cracked, my rhymes are flat—I'm trading this mall for a quiet flat!"
    )
}

enum class EliteMutator(val label: String, val desc: String, val ticketBonusMult: Float) {
    NONE("Standard", "Classic cabinet rules", 1.0f),
    BLACKOUT_SPOTLIGHT("Blackout Dimmer", "Dimmed CRT edges & +40% Ticket Payout", 1.40f),
    HYPER_OVERCLOCK("Hyper-Overclock", "1.28x Cabinet Speed & +50% Ticket Payout", 1.50f),
    MIRROR_CIRCUIT("Mirror Circuit", "Flipped horizontal motion & +45% Ticket Payout", 1.45f),
    GRAVITY_FLUX("Bouncy Flux", "Extra wild rebounds & +40% Ticket Payout", 1.40f)
}

enum class NodeType(val label: String) {
    CABINET("Arcade Cabinet"),
    ELITE_CABINET("High-Score Elite"),
    PRIZE_COUNTER("Ka-Ching's Shop"),
    FOOD_COURT("Sloth's Pizza Rest"),
    MYSTERY_EVENT("Mystery ? Spot"),
    ZONE_BOSS("Mascot Boss")
}

data class MapNode(
    val id: String,
    val row: Int, // 0..6 (row 0 = Bottom Entrance, row 6 = Boss guarding the escalator!)
    val lane: Int, // 0..2 isometric lanes across walkway
    val type: NodeType,
    val gameType: ArcadeGameType? = null,
    val mutator: EliteMutator = EliteMutator.NONE,
    val warden: EliteWarden? = null,
    val nextIds: List<String> = emptyList(),
    val cleared: Boolean = false
)

enum class RelicRarity(val label: String, val shopMultiplier: Float) {
    COMMON("Common Pin", 1.0f),
    RARE("Shiny Charm", 1.45f),
    BOSS("Boss Trophy", 2.1f)
}

data class RelicDef(
    val id: String,
    val name: String,
    val rarity: RelicRarity,
    val desc: String,
    val upgradedDesc: String,
    // Universal stackable cross-cabinet bonuses (multiplied by 1.5x when upgraded to +!)
    val extraProjectiles: Int = 0, // Multiball / twin-laser / extra skee-balls
    val sizeAndReachBonus: Float = 0f, // Paddle width / claw jaw width / skee ring radius / rhythm hitbox
    val speedAndRateBonus: Float = 0f, // Auto-fire rate / special charge / claw retract / combo freeze
    val gripAndWindowBonus: Float = 0f, // Claw grip strength / rhythm PERFECT window / whack popup time
    val ticketMagnetBonus: Float = 0f, // Auto-vacuum floating golden tickets + spawn bonus tickets
    val shieldBlocksPerGame: Int = 0, // Absorbs bomb hits / alien shots / failed ball drops
    val ticketMultiplierBonus: Float = 0f, // Multiplicative ticket payout boost!
    val shopDiscountBonus: Float = 0f,
    val maxQuarterBonus: Int = 0
)

data class OwnedRelic(
    val id: String,
    val upgraded: Boolean = false
)

data class ConsumableDef(
    val id: String,
    val name: String,
    val desc: String
)

data class VipPerkDef(
    val id: String,
    val name: String,
    val stampCost: Int,
    val desc: String
)

data class MysteryChoice(
    val label: String,
    val outcomeSummary: String,
    val deltaTickets: Int = 0,
    val deltaQuarters: Int = 0,
    val grantRandomRelic: Boolean = false,
    val grantRandomConsumable: Boolean = false,
    val upgradeRandomRelic: Boolean = false
)

data class MysteryEventDef(
    val id: String,
    val title: String,
    val npcName: String,
    val isAnimalNpc: Boolean,
    val chatter: String,
    val choices: List<MysteryChoice>
)

data class ComputedSynergyModifiers(
    val extraBallsOrShots: Int,
    val paddleAndReachScale: Float,
    val fireAndChargeScale: Float,
    val gripAndTimingBonus: Float,
    val ticketMagnetRadius: Float,
    val shieldCharges: Int,
    val ticketPayoutMult: Float,
    val shopDiscountRatio: Float,
    val laserPaddleEnabled: Boolean,
    val stickyMagnetPaddle: Boolean,
    val slowMoActive: Boolean
)

enum class PayoutTier(val badge: String, val fanfareLine: String) {
    FAILED("OUT OF TOKENS!", "Oof! Missed the target score—spend 1 Quarter to retry or limp ahead!"),
    BRONZE("BRONZE CLEAR!", "Solid arcade hustle! Paper tickets incoming!"),
    SILVER("SILVER STREAK!", "Ooh, shiny polygon skills! Bonus silver multiplier!"),
    GOLD("GOLDEN HIGH-SCORE!", "Wah-hoo! Ka-Ching's register is sweating bullets!"),
    JACKPOT("N64 MEGA JACKPOT!!", "BWAH-HAH-WOW! Screen-melting synergy! Tear off that massive strip!")
}

data class ActiveRunState(
    val zone: Int,
    val ascensionLevel: Int,
    val endlessActive: Boolean,
    val currentRow: Int, // -1 before picking row 0
    val currentNodeId: String?,
    val quarters: Int,
    val maxQuarters: Int,
    val tickets: Int,
    val totalScore: Long,
    val nodes: List<MapNode>,
    val relics: List<OwnedRelic>,
    val consumables: List<String>, // Max 3 pocket slots
    val layawayRelicId: String?,
    val activePreGameConsumables: List<String> = emptyList(),
    val shopRerollCount: Int = 0
) {
    fun toJsonString(): String {
        val root = JSONObject()
        root.put("zone", zone)
        root.put("ascensionLevel", ascensionLevel)
        root.put("endlessActive", endlessActive)
        root.put("currentRow", currentRow)
        root.put("currentNodeId", currentNodeId ?: "")
        root.put("quarters", quarters)
        root.put("maxQuarters", maxQuarters)
        root.put("tickets", tickets)
        root.put("totalScore", totalScore)
        root.put("layawayRelicId", layawayRelicId ?: "")
        root.put("shopRerollCount", shopRerollCount)

        val nodesArr = JSONArray()
        nodes.forEach { n ->
            nodesArr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("row", n.row)
                    put("lane", n.lane)
                    put("type", n.type.name)
                    put("gameType", n.gameType?.name ?: "")
                    put("mutator", n.mutator.name)
                    put("warden", n.warden?.name ?: "")
                    put("cleared", n.cleared)
                    put("nextIds", JSONArray(n.nextIds))
                }
            )
        }
        root.put("nodes", nodesArr)

        val relicArr = JSONArray()
        relics.forEach { r ->
            relicArr.put(JSONObject().apply {
                put("id", r.id)
                put("upgraded", r.upgraded)
            })
        }
        root.put("relics", relicArr)
        root.put("consumables", JSONArray(consumables))
        root.put("activePreGameConsumables", JSONArray(activePreGameConsumables))
        return root.toString()
    }

    companion object {
        fun fromJsonString(json: String): ActiveRunState? = runCatching {
            val o = JSONObject(json)
            val nodesArr = o.getJSONArray("nodes")
            val parsedNodes = buildList {
                for (i in 0 until nodesArr.length()) {
                    val no = nodesArr.getJSONObject(i)
                    val nextArr = no.getJSONArray("nextIds")
                    val nextList = List(nextArr.length()) { idx -> nextArr.getString(idx) }
                    val gName = no.optString("gameType", "")
                    val wName = no.optString("warden", "")
                    add(
                        MapNode(
                            id = no.getString("id"),
                            row = no.getInt("row"),
                            lane = no.getInt("lane"),
                            type = NodeType.valueOf(no.getString("type")),
                            gameType = if (gName.isNotEmpty()) runCatching { ArcadeGameType.valueOf(gName) }.getOrNull() else null,
                            mutator = runCatching { EliteMutator.valueOf(no.optString("mutator", "NONE")) }.getOrDefault(EliteMutator.NONE),
                            warden = if (wName.isNotEmpty()) runCatching { EliteWarden.valueOf(wName) }.getOrNull() else null,
                            nextIds = nextList,
                            cleared = no.optBoolean("cleared", false)
                        )
                    )
                }
            }
            val relicArr = o.getJSONArray("relics")
            val parsedRelics = List(relicArr.length()) { idx ->
                val ro = relicArr.getJSONObject(idx)
                OwnedRelic(ro.getString("id"), ro.optBoolean("upgraded", false))
            }
            val consArr = o.getJSONArray("consumables")
            val parsedCons = List(consArr.length()) { idx -> consArr.getString(idx) }
            val activeArr = o.optJSONArray("activePreGameConsumables") ?: JSONArray()
            val parsedActive = List(activeArr.length()) { idx -> activeArr.getString(idx) }

            ActiveRunState(
                zone = o.getInt("zone"),
                ascensionLevel = o.optInt("ascensionLevel", 0),
                endlessActive = o.optBoolean("endlessActive", false),
                currentRow = o.getInt("currentRow"),
                currentNodeId = o.optString("currentNodeId", "").ifEmpty { null },
                quarters = o.getInt("quarters"),
                maxQuarters = o.getInt("maxQuarters"),
                tickets = o.getInt("tickets"),
                totalScore = o.optLong("totalScore", 0L),
                nodes = parsedNodes,
                relics = parsedRelics,
                consumables = parsedCons,
                layawayRelicId = o.optString("layawayRelicId", "").ifEmpty { null },
                activePreGameConsumables = parsedActive,
                shopRerollCount = o.optInt("shopRerollCount", 0)
            )
        }.getOrNull()
    }
}

/**
 * Complete catalog of googly-eyed N64 Lanyard Relics, Pocket Consumables, VIP Perks,
 * Mystery Mall Events, and Isometric Escalator Map generation.
 */
object ArcadeCatalog {
    val relics: List<RelicDef> = listOf(
        RelicDef(
            id = "prism_splitter",
            name = "Googly Prism Splitter",
            rarity = RelicRarity.COMMON,
            desc = "+1 Extra Ball / Twin Shot / Skee-Ball across every cabinet!",
            upgradedDesc = "+2 Extra Balls / Triple Shots / Skee-Balls across every cabinet!",
            extraProjectiles = 1
        ),
        RelicDef(
            id = "slap_bracelet",
            name = "Radical Slap Bracelet",
            rarity = RelicRarity.COMMON,
            desc = "+28% Paddle, Claw Jaw, Skee Ring & Fret Hitbox reach!",
            upgradedDesc = "+45% Paddle, Claw Jaw, Skee Ring & Fret Hitbox reach!",
            sizeAndReachBonus = 0.28f
        ),
        RelicDef(
            id = "turbo_joystick",
            name = "Blinking Turbo Stick",
            rarity = RelicRarity.COMMON,
            desc = "+35% Auto-Fire, Special Charge & Claw Speed!",
            upgradedDesc = "+55% Auto-Fire, Special Charge & Claw Speed!",
            speedAndRateBonus = 0.35f
        ),
        RelicDef(
            id = "industrial_magnet",
            name = "Chomping Horseshoe Magnet",
            rarity = RelicRarity.COMMON,
            desc = "Vacuums nearby floating Golden Tickets & sticky-aims Brick Breaker launches!",
            upgradedDesc = "Huge Golden Ticket vacuum aura + sticky-aim paddle!",
            ticketMagnetBonus = 0.32f,
            sizeAndReachBonus = 0.12f
        ),
        RelicDef(
            id = "velcro_mitt",
            name = "Sticky Pizza Mitt",
            rarity = RelicRarity.COMMON,
            desc = "+25% Claw Grip Strength, Whack Pop-Up Time & Rhythm PERFECT window!",
            upgradedDesc = "+42% Claw Grip Strength, Whack Pop-Up Time & Rhythm PERFECT window!",
            gripAndWindowBonus = 0.25f
        ),
        RelicDef(
            id = "surge_protector",
            name = "Grumpy Surge Strip",
            rarity = RelicRarity.COMMON,
            desc = "Blocks the first Bomb, UFO Laser, or Ball Drain every cabinet!",
            upgradedDesc = "Blocks the first TWO Bombs, UFO Lasers, or Ball Drains every cabinet!",
            shieldBlocksPerGame = 1
        ),
        RelicDef(
            id = "golden_kazoo",
            name = "Shiny Golden Kazoo",
            rarity = RelicRarity.COMMON,
            desc = "+25% Ticket Strip Payouts on every cleared cabinet!",
            upgradedDesc = "+42% Ticket Strip Payouts on every cleared cabinet!",
            ticketMultiplierBonus = 0.25f
        ),
        RelicDef(
            id = "vip_mall_card",
            name = "Sassy Mall Club Card",
            rarity = RelicRarity.COMMON,
            desc = "Ka-Ching grumbles and discounts all Prize Counter prices by 22%!",
            upgradedDesc = "Discounts all Prize Counter prices by 35%!",
            shopDiscountBonus = 0.22f
        ),
        RelicDef(
            id = "laser_visor",
            name = "90s Laser-Tag Visor",
            rarity = RelicRarity.RARE,
            desc = "Mounts twin auto-firing plasma turrets onto your Brick Breaker paddle & boosts UFO fire +30%!",
            upgradedDesc = "Rapid-fire paddle laser turrets + +50% blaster rate!",
            speedAndRateBonus = 0.30f,
            sizeAndReachBonus = 0.15f
        ),
        RelicDef(
            id = "octo_capsule",
            name = " frantic Octo-Ball Capsule",
            rarity = RelicRarity.RARE,
            desc = "+2 Extra Projectiles/Multiballs & +20% Ticket Payouts!",
            upgradedDesc = "+3 Extra Projectiles/Multiballs & +35% Ticket Payouts!",
            extraProjectiles = 2,
            ticketMultiplierBonus = 0.20f
        ),
        RelicDef(
            id = "holographic_pog",
            name = "Holographic Slammer Pog",
            rarity = RelicRarity.RARE,
            desc = "+40% Ticket Payouts & huge Golden Ticket magnet pull!",
            upgradedDesc = "+65% Ticket Payouts & room-wide Golden Ticket magnet!",
            ticketMultiplierBonus = 0.40f,
            ticketMagnetBonus = 0.40f
        ),
        RelicDef(
            id = "fanny_pack_extender",
            name = "Neon Plush Fanny Pack",
            rarity = RelicRarity.RARE,
            desc = "+2 Max Quarters capacity and +20% Grip/Timing window!",
            upgradedDesc = "+3 Max Quarters capacity and +35% Grip/Timing window!",
            maxQuarterBonus = 2,
            gripAndWindowBonus = 0.20f
        ),
        RelicDef(
            id = "fever_cassette",
            name = "Kirkhope Marimba Tape",
            rarity = RelicRarity.RARE,
            desc = "+35% Speed/Charge, +25% Timing Window & +25% Tickets!",
            upgradedDesc = "+55% Speed/Charge, +40% Timing Window & +40% Tickets!",
            speedAndRateBonus = 0.35f,
            gripAndWindowBonus = 0.25f,
            ticketMultiplierBonus = 0.25f
        ),
        // BOSS TROPHY RELICS (Wild Slay the Spire Chaos!)
        RelicDef(
            id = "crown_of_multiball",
            name = "Bumper-Belly's 8-Ball Crown",
            rarity = RelicRarity.BOSS,
            desc = "BOSS RELIC: +3 Extra Balls/Lasers/Attempts & +35% Reach for screen-filling chaos!",
            upgradedDesc = "BOSS RELIC+: +5 Extra Balls/Lasers/Attempts & +50% Reach!",
            extraProjectiles = 3,
            sizeAndReachBonus = 0.35f
        ),
        RelicDef(
            id = "golden_hydraulic_claw",
            name = "Grabby-Paws' Opera Talons",
            rarity = RelicRarity.BOSS,
            desc = "BOSS RELIC: Unbreakable Claw Grip, +2 Safety Shields & +60% Ticket Payouts!",
            upgradedDesc = "BOSS RELIC+: Max Grip, +3 Safety Shields & +90% Ticket Payouts!",
            gripAndWindowBonus = 0.55f,
            shieldBlocksPerGame = 2,
            ticketMultiplierBonus = 0.60f
        ),
        RelicDef(
            id = "overclocked_crt_hat",
            name = "Witch's Overclocked Hat",
            rarity = RelicRarity.BOSS,
            desc = "BOSS RELIC: +2 Projectiles, +60% Fire/Charge Speed & auto-vacuums Golden Tickets!",
            upgradedDesc = "BOSS RELIC+: +3 Projectiles, +90% Fire/Charge Speed & mega ticket magnet!",
            extraProjectiles = 2,
            speedAndRateBonus = 0.60f,
            ticketMagnetBonus = 0.65f
        )
    )

    val consumables: List<ConsumableDef> = listOf(
        ConsumableDef("slow_mo_soda", "Blueberry Slow-Mo Slush", "Slows cabinet hazards & timer drain by 28% for the next game!"),
        ConsumableDef("double_coupon", "2x Golden Ticket Coupon", "DOUBLES your entire Ticket Strip payout on the next cabinet!"),
        ConsumableDef("shield_gum", "Bazooka Barrier Gum", "Grants +3 extra Bomb/Laser/Ball-Drain Safety Shields next game!"),
        ConsumableDef("pizza_bite", "Pocket Pepperoni Bite", "Instantly restores +2 shiny Gold Quarters right now!"),
        ConsumableDef("multiball_spark", "Chaos Multiball Sparkler", "Grants +3 Extra Balls / Spread Shots / Skee-Balls next game!")
    )

    val vipPerks: List<VipPerkDef> = listOf(
        VipPerkDef("vip_extra_quarter", "Chubby Token Pouch", 3, "Permanently start every Mall Run with +1 Max & Starting Quarter!"),
        VipPerkDef("vip_starter_tickets", "Birthday Ticket Roll", 3, "Permanently start every Mall Run with +60 extra Arcade Tickets!"),
        VipPerkDef("vip_starter_relic", "Lucky Lanyard Freebie", 5, "Start every Mall Run with a random Googly Common Relic clipped on!"),
        VipPerkDef("vip_jackpot_boost", "Golden Dispenser Gear", 6, "Permanently increases all Ticket Strip payouts by +20%!")
    )

    val mysteryEvents: List<MysteryEventDef> = listOf(
        MysteryEventDef(
            id = "badger_bet",
            title = "Backwards-Cap Badger's Wager",
            npcName = "Radley the Badger",
            isAnimalNpc = true,
            chatter = "Yo lanyard-dork! Bet 40 tickets you can't flick a quarter onto that fountain palm leaf! Double or nuttin'!",
            choices = listOf(
                MysteryChoice("Take the Trick-Shot Bet", "Boing! Nailed the leaf—Radley hands over +95 Tickets!", deltaTickets = 95),
                MysteryChoice("Trade 1 Quarter for His Pin", "Radley swaps his shiny lanyard relic for 1 Quarter!", deltaQuarters = -1, grantRandomRelic = true),
                MysteryChoice("Snag a Free Soda & Leave", "Swiped a pocket consumable while he flexed!", grantRandomConsumable = true)
            )
        ),
        MysteryEventDef(
            id = "sneezing_soda",
            title = "The Sneezing Soda Machine",
            npcName = "Fizz-O-Tron 64",
            isAnimalNpc = false,
            chatter = "AH-CHOO-BZZT! My coin chute's ticklish! Give me a gentle whack or feed me 30 tickets for a mystery can!",
            choices = listOf(
                MysteryChoice("Feed 30 Tickets", "Pop! Out rolls a shiny Relic capsule + a Slushie!", deltaTickets = -30, grantRandomRelic = true, grantRandomConsumable = true),
                MysteryChoice("Hip-Check the Machine", "CLUNK! Out spill +75 loose Tickets (and a bruised hip: -1 Quarter)!", deltaTickets = 75, deltaQuarters = -1),
                MysteryChoice("Pat Its Googly Eyes", "Purrs happily and spits out 1 shiny Gold Quarter!", deltaQuarters = 1)
            )
        ),
        MysteryEventDef(
            id = "raccoon_trenchcoat",
            title = "Shady Food-Court Raccoon",
            npcName = "Slyvester Raccoon",
            isAnimalNpc = true,
            chatter = "Psst! Keep it down before Ka-Ching hears! Want me to solder-overclock one of your lanyard pins?",
            choices = listOf(
                MysteryChoice("Pay 45 Tickets to Overclock", "Sparks fly! One of your Relics upgrades to its + tier!", deltaTickets = -45, upgradeRandomRelic = true),
                MysteryChoice("Buy Mystery Pin (1 Quarter)", "Traded 1 Quarter for an experimental googly charm!", deltaQuarters = -1, grantRandomRelic = true),
                MysteryChoice("Pickpocket Lost Tickets", "Found +55 stray tickets under the tiki bench!", deltaTickets = 55)
            )
        ),
        MysteryEventDef(
            id = "gossipy_trashcan",
            title = "Snarky Talking Ticket Wad",
            npcName = "Wadsworth (Cash-Ticket Stack)",
            isAnimalNpc = false,
            chatter = "Oi! Keep your mitts off me, mate! Look at me—crisp golden paper! Tell ya what, scratch my staple and I'll call over my shiny Relic mates, yeah?",
            choices = listOf(
                MysteryChoice("Pocket Wadsworth (+90 Tix)", "'HEY! Watch the perforations, you greedy git!' (+90 Tickets!)", deltaTickets = 90),
                MysteryChoice("Bribe Him (-1 Quarter)", "Wadsworth whistles and a shiny Relic hops onto your lanyard!", deltaQuarters = -1, grantRandomRelic = true),
                MysteryChoice("Context-Sensitive Lightbulb", "BING! Pulled a Slow-Mo Slushie & +40 Tickets out of thin air!", deltaTickets = 40, grantRandomConsumable = true)
            )
        )
    )

    fun relicById(id: String): RelicDef? = relics.find { it.id == id }
    fun consumableById(id: String): ConsumableDef? = consumables.find { it.id == id }

    fun computeModifiers(
        ownedRelics: List<OwnedRelic>,
        activeConsumables: List<String>,
        unlockedVipPerks: Set<String>
    ): ComputedSynergyModifiers {
        var extraProj = 0
        var reach = 1.0f
        var speedRate = 1.0f
        var gripWindow = 0f
        var magnet = 0.09f
        var shields = 0
        var ticketMult = if ("vip_jackpot_boost" in unlockedVipPerks) 1.20f else 1.0f
        var discount = 0f
        var hasLaserPaddle = false
        var hasStickyMagnet = false

        ownedRelics.forEach { owned ->
            val def = relicById(owned.id) ?: return@forEach
            val upMult = if (owned.upgraded) 1.5f else 1.0f
            val upIntBonus = if (owned.upgraded && def.extraProjectiles > 0) 1 else 0
            extraProj += def.extraProjectiles + upIntBonus
            reach += def.sizeAndReachBonus * upMult
            speedRate += def.speedAndRateBonus * upMult
            gripWindow += def.gripAndWindowBonus * upMult
            magnet += def.ticketMagnetBonus * upMult
            shields += def.shieldBlocksPerGame + (if (owned.upgraded && def.shieldBlocksPerGame > 0) 1 else 0)
            ticketMult *= (1.0f + def.ticketMultiplierBonus * upMult)
            discount = (discount + def.shopDiscountBonus * upMult).coerceAtMost(0.60f)
            if (def.id == "laser_visor") hasLaserPaddle = true
            if (def.id == "industrial_magnet") hasStickyMagnet = true
        }

        val slowMo = "slow_mo_soda" in activeConsumables
        if ("double_coupon" in activeConsumables) ticketMult *= 2.0f
        if ("shield_gum" in activeConsumables) shields += 3
        if ("multiball_spark" in activeConsumables) extraProj += 3

        return ComputedSynergyModifiers(
            extraBallsOrShots = extraProj,
            paddleAndReachScale = reach.coerceAtMost(2.35f),
            fireAndChargeScale = speedRate.coerceAtMost(3.5f),
            gripAndTimingBonus = gripWindow.coerceAtMost(1.2f),
            ticketMagnetRadius = magnet.coerceAtMost(0.75f),
            shieldCharges = shields,
            ticketPayoutMult = ticketMult,
            shopDiscountRatio = discount,
            laserPaddleEnabled = hasLaserPaddle,
            stickyMagnetPaddle = hasStickyMagnet,
            slowMoActive = slowMo
        )
    }

    /**
     * Generates a 7-row isometric branching Mall Zone DAG with 100% visible game icons.
     */
    fun generateZoneMap(zone: Int, seed: Long = System.currentTimeMillis()): List<MapNode> {
        val rng = Random(seed + zone * 7919L)
        // Completely random arcade lineup across all 13 classic + modern games every run!
        val shuffledDeck = ArcadeGameType.entries.shuffled(rng).toMutableList()
        fun nextRandomGame(): ArcadeGameType {
            if (shuffledDeck.isEmpty()) shuffledDeck.addAll(ArcadeGameType.entries.shuffled(rng))
            return shuffledDeck.removeAt(0)
        }
        val wardenDeck = EliteWarden.entries.shuffled(rng).toMutableList()
        fun nextRandomWarden(): EliteWarden {
            if (wardenDeck.isEmpty()) wardenDeck.addAll(EliteWarden.entries.shuffled(rng))
            return wardenDeck.removeAt(0)
        }
        val mutators = listOf(
            EliteMutator.BLACKOUT_SPOTLIGHT,
            EliteMutator.HYPER_OVERCLOCK,
            EliteMutator.MIRROR_CIRCUIT,
            EliteMutator.GRAVITY_FLUX
        )
        val rows = mutableListOf<List<MapNode>>()

        for (row in 0..6) {
            if (row == 6) {
                rows += listOf(
                    MapNode(
                        id = "z${zone}_r6_boss",
                        row = 6,
                        lane = 1,
                        type = NodeType.ZONE_BOSS
                    )
                )
                continue
            }
            val lanes = when (row) {
                0 -> listOf(0, 1, 2)
                3 -> listOf(0, 2) // Mid-floor Shop / Cabinet choice
                5 -> listOf(0, 1, 2) // Pre-boss Rest / Shop / Elite row
                else -> listOf(0, 1, 2)
            }
            val rowNodes = lanes.mapIndexed { idx, lane ->
                val nodeType = when {
                    row == 0 -> NodeType.CABINET
                    row == 1 -> if (idx == 1) NodeType.MYSTERY_EVENT else NodeType.CABINET
                    row == 2 -> if (idx == 1) NodeType.ELITE_CABINET else NodeType.CABINET
                    row == 3 -> if (idx == 0) NodeType.PRIZE_COUNTER else NodeType.CABINET
                    row == 4 -> when (idx) {
                        0 -> NodeType.ELITE_CABINET
                        1 -> NodeType.MYSTERY_EVENT
                        else -> NodeType.CABINET
                    }
                    row == 5 -> when (idx) {
                        0 -> NodeType.FOOD_COURT
                        1 -> NodeType.PRIZE_COUNTER
                        else -> NodeType.ELITE_CABINET
                    }
                    else -> NodeType.CABINET
                }
                val assignedGame = if (nodeType == NodeType.CABINET || nodeType == NodeType.ELITE_CABINET) {
                    nextRandomGame()
                } else null
                val assignedMutator = if (nodeType == NodeType.ELITE_CABINET) {
                    mutators[rng.nextInt(mutators.size)]
                } else EliteMutator.NONE
                val assignedWarden = if (nodeType == NodeType.ELITE_CABINET) {
                    nextRandomWarden()
                } else null

                MapNode(
                    id = "z${zone}_r${row}_l${lane}",
                    row = row,
                    lane = lane,
                    type = nodeType,
                    gameType = assignedGame,
                    mutator = assignedMutator,
                    warden = assignedWarden
                )
            }
            rows += rowNodes
        }

        // Wire clean isometric forward edges without orphaned nodes
        val wired = mutableListOf<MapNode>()
        for (r in 0..6) {
            val currentRow = rows[r]
            if (r == 6) {
                wired += currentRow
            } else {
                val nextRow = rows[r + 1]
                currentRow.forEach { node ->
                    val connected = nextRow.filter { kotlin.math.abs(it.lane - node.lane) <= 1 }
                        .ifEmpty { listOf(nextRow.first()) }
                    wired += node.copy(nextIds = connected.map { it.id })
                }
            }
        }
        return wired
    }
}
