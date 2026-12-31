package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class MusicMood {
    LOBBY_MARIMBA,
    MAP_NEON_PLAZA,
    MAP_FOOD_JUNGLE,
    MAP_ASTRO_DOME,
    SHOP_KACHING,
    CABINET_ACTION,
    BOSS_DANGER,
    GLITCHELDA_GLOAT
}

enum class VoiceSpeaker(
    val baseHz: Double,
    val pitchJitter: Double,
    val durationMs: Int,
    val waveType: Int // 0 = nasal Banjo/Conker mascot, 1 = brass register clack, 2 = warbly witch CRT, 3 = booming operatic boss
) {
    CLINK(560.0, 145.0, 52, 0),
    KACHING(245.0, 90.0, 58, 1),
    GLITCHELDA(345.0, 175.0, 64, 2),
    SLOTH_CHEF(155.0, 32.0, 86, 0),
    BADGER_RIVAL(420.0, 120.0, 48, 0),
    RACCOON_SHADY(295.0, 95.0, 50, 0),
    TALKING_PROP(485.0, 155.0, 46, 1),
    CABINET_GOOGLY(510.0, 135.0, 45, 2),
    BOSS_MASCOT(140.0, 68.0, 76, 3),

    // 5 Friendly Rareware-style Arcade NPCs
    BARNABY_BEAR(192.0, 48.0, 64, 0),
    PIP_FOX(615.0, 140.0, 44, 0),
    TOBY_TOAD(228.0, 58.0, 68, 0),
    MIMI_OWL(515.0, 112.0, 56, 0),
    SPARKS_FUSE(690.0, 195.0, 42, 1),

    // Individual Zone Bosses & Elite Wardens
    BOSS_BUMPER_BELLY(138.0, 62.0, 78, 3),
    BOSS_GRABBY_PAWS(176.0, 95.0, 82, 3),
    WARDEN_FLIPPER(255.0, 75.0, 58, 1),
    WARDEN_QUACKS(465.0, 160.0, 48, 0),
    WARDEN_PUCKZILLA(162.0, 54.0, 70, 3),
    WARDEN_SLAMDUNK(312.0, 104.0, 54, 0)
}

/**
 * Continuous streaming 6-channel polyphonic Rareware N64 synthesizer inspired by
 * Grant Kirkhope (Banjo-Kazooie / Banjo-Tooie) and Robin Beanland (Conker's Bad Fur Day).
 *
 * Streams seamless simultaneous instruments:
 *  - Ch 1: Bouncy Oom-Pah Tuba Bass
 *  - Ch 2: Cheeky Comedy Bassoon / Pizzicato counter-line
 *  - Ch 3: Chordal Wooden Marimba / Xylophone triad accompaniment
 *  - Ch 4: Muted Trumpet / Clarinet / Kazoo chromatic cartoon lead melody
 *  - Ch 5: Punchy Retro Organ / Synth-Funk stabs (swells in Cabinets & Bosses)
 *  - Ch 6: Timpani, Woodblock & Snare percussion
 *
 * Plus crisp Rareware N64 Menu UI sounds (xylophone plinks, brass confirms, bassoon backs,
 * pause marimba jingles, and character pitch-varied syllable voice grunts)!
 */
object N64SoundEngine {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile var isMuted: Boolean = false
    @Volatile var musicVolume: Float = 0.58f
    @Volatile var sfxVolume: Float = 0.78f
    @Volatile var voicePitchMultiplier: Float = 1.0f
    @Volatile var currentMood: MusicMood = MusicMood.LOBBY_MARIMBA

    private var musicJob: Job? = null

    private data class Arrangement(
        val rootMidi: Int,
        val bpm: Double,
        val lead: IntArray,       // 32 eighth-note steps, Int.MIN_VALUE = rest
        val bassoon: IntArray,    // 32 steps counter-melody / off-beat pluck
        val bass: IntArray,       // 16 quarter-note tuba oom-pah offsets
        val chordRoots: IntArray, // 8 half-note chord roots
        val chordMinor: BooleanArray,
        val brassLeadMix: Double,
        val marimbaMix: Double,
        val synthOrganMix: Double,
        val percussionEnergy: Double
    )

    private val REST = Int.MIN_VALUE

    // Banjo-Kazooie Spiral Mountain / Lobby buoyant bounce (C Major with cheeky #4 & 6th skips!)
    private val lobbyArr = Arrangement(
        rootMidi = 60, bpm = 136.0,
        lead = intArrayOf(
            0, 4, 7, 9, 12, REST, 9, 7, 6, 7, 9, 7, 4, REST, 2, 4,
            5, 9, 12, 14, 12, REST, 9, 7, 11, 9, 7, 5, 4, REST, 7, REST
        ),
        bassoon = intArrayOf(
            REST, 7, REST, 4, REST, 7, REST, 9, REST, 5, REST, 4, REST, 2, REST, 7,
            REST, 9, REST, 5, REST, 9, REST, 7, REST, 7, REST, 11, REST, 7, 5, 2
        ),
        bass = intArrayOf(-12, -5, -12, -5, -10, -3, -12, -5, -7, 0, -7, 0, -5, 2, -12, -5),
        chordRoots = intArrayOf(0, 0, 2, 0, 5, 5, 7, 0),
        chordMinor = booleanArrayOf(false, false, true, false, false, false, false, false),
        brassLeadMix = 0.42, marimbaMix = 0.72, synthOrganMix = 0.14, percussionEnergy = 0.55
    )

    // World 1: Neon Carpet Plaza (upbeat Banjo-Tooie hub + playful syncopated xylophone)
    private val neonPlazaArr = Arrangement(
        rootMidi = 62, bpm = 142.0,
        lead = intArrayOf(
            0, REST, 4, 7, 11, 9, 7, 4, 2, 5, 9, 7, 5, REST, 4, 2,
            0, 4, 7, 12, 14, 12, 9, 7, 11, 12, 9, 7, 4, REST, 0, REST
        ),
        bassoon = intArrayOf(
            REST, 4, REST, 7, REST, 9, REST, 4, REST, 5, REST, 9, REST, 7, REST, 5,
            REST, 4, REST, 7, REST, 12, REST, 9, REST, 7, REST, 11, 7, 4, 2, -1
        ),
        bass = intArrayOf(-12, -5, -12, -5, -10, -3, -10, -5, -12, -5, -7, 0, -5, 2, -12, -5),
        chordRoots = intArrayOf(0, 0, 2, 7, 0, 5, 7, 0),
        chordMinor = booleanArrayOf(false, false, true, false, false, false, false, false),
        brassLeadMix = 0.52, marimbaMix = 0.68, synthOrganMix = 0.25, percussionEnergy = 0.68
    )

    // World 2: Tiki Food-Court Jungle (tribal marimba-bongo groove like Mumbo's Mountain!)
    private val foodJungleArr = Arrangement(
        rootMidi = 59, bpm = 138.0,
        lead = intArrayOf(
            0, 3, 7, 10, 12, REST, 10, 7, 5, 7, 10, 7, 3, REST, 0, 3,
            5, 8, 12, 10, 8, 7, 5, 3, 7, 10, 12, 10, 7, 3, 0, REST
        ),
        bassoon = intArrayOf(
            0, REST, 7, REST, 3, REST, 10, REST, 5, REST, 7, REST, 3, REST, 0, REST,
            5, REST, 12, REST, 8, REST, 5, REST, 7, REST, 10, REST, 7, 5, 3, 2
        ),
        bass = intArrayOf(-12, -5, -12, -9, -7, -2, -12, -5, -7, 0, -7, -4, -5, 2, -12, -5),
        chordRoots = intArrayOf(0, 0, 5, 0, 5, 3, 7, 0),
        chordMinor = booleanArrayOf(true, true, true, true, true, false, false, true),
        brassLeadMix = 0.35, marimbaMix = 0.88, synthOrganMix = 0.12, percussionEnergy = 0.85
    )

    // World 3: Astro-Dome Megaplex (quirky sci-fi brass & sparkling xylophone)
    private val astroDomeArr = Arrangement(
        rootMidi = 64, bpm = 146.0,
        lead = intArrayOf(
            0, 4, 7, 11, 14, 12, 11, 7, 6, 7, 11, 14, 12, REST, 9, 7,
            5, 9, 12, 16, 14, 12, 9, 7, 11, 14, 12, 11, 7, 4, 0, REST
        ),
        bassoon = intArrayOf(
            REST, 7, 11, REST, 7, 4, REST, 7, REST, 6, 11, REST, 9, 7, REST, 4,
            REST, 9, 12, REST, 9, 5, REST, 7, REST, 11, 14, 11, 7, 4, 2, -1
        ),
        bass = intArrayOf(-12, -5, -8, -5, -10, -3, -6, -3, -7, 0, -7, 0, -5, 2, -12, -5),
        chordRoots = intArrayOf(0, 4, 2, 7, 5, 5, 7, 0),
        chordMinor = booleanArrayOf(false, true, true, false, false, false, false, false),
        brassLeadMix = 0.60, marimbaMix = 0.62, synthOrganMix = 0.45, percussionEnergy = 0.72
    )

    // Ka-Ching's Shop (sneaky tiptoe bassoon & muted trumpet pizzicato like Conker's Windy/Barn & Gruntilda's Lair!)
    private val shopSneakyArr = Arrangement(
        rootMidi = 57, bpm = 116.0,
        lead = intArrayOf(
            0, REST, 3, 6, 7, REST, 6, 3, 0, -1, 0, 3, 7, REST, REST, REST,
            5, REST, 8, 11, 12, REST, 11, 8, 7, 6, 7, 3, 0, REST, -5, REST
        ),
        bassoon = intArrayOf(
            0, 7, 3, 7, 6, 7, 3, 7, 0, 7, -1, 7, 0, 3, 6, 7,
            5, 12, 8, 12, 11, 12, 8, 12, 7, 6, 5, 3, 0, -1, -5, -1
        ),
        bass = intArrayOf(-12, -5, -12, -6, -12, -5, -12, -5, -7, 0, -7, -1, -5, -6, -12, -5),
        chordRoots = intArrayOf(0, 0, 0, 7, 5, 5, 7, 0),
        chordMinor = booleanArrayOf(true, true, true, false, true, true, false, true),
        brassLeadMix = 0.64, marimbaMix = 0.48, synthOrganMix = 0.16, percussionEnergy = 0.42
    )

    // Arcade Cabinet Action (high-energy Conker funk-brass + Banjo xylophone race!)
    private val cabinetActionArr = Arrangement(
        rootMidi = 60, bpm = 160.0,
        lead = intArrayOf(
            0, 3, 5, 6, 7, 10, 12, REST, 10, 7, 6, 5, 3, 5, 7, REST,
            12, 12, 10, 12, 15, 14, 12, 10, 7, 10, 12, 10, 7, 5, 3, 0
        ),
        bassoon = intArrayOf(
            0, 0, 7, 0, 10, 7, 5, 3, 0, 0, 7, 6, 5, 3, 0, -2,
            5, 5, 12, 5, 10, 7, 5, 3, 7, 7, 10, 7, 5, 3, 2, -1
        ),
        bass = intArrayOf(-12, -12, -5, -2, -12, -12, -5, -7, -7, -7, 0, -2, -5, -5, -2, -12),
        chordRoots = intArrayOf(0, 0, 3, 7, 5, 5, 7, 0),
        chordMinor = booleanArrayOf(true, true, false, false, true, true, false, true),
        brassLeadMix = 0.62, marimbaMix = 0.56, synthOrganMix = 0.68, percussionEnergy = 0.92
    )

    // Boss Danger & Glitchelda Gloat (theatrical Gruntilda / Great Mighty Poo operatic brass & timpani!)
    private val bossDangerArr = Arrangement(
        rootMidi = 58, bpm = 154.0,
        lead = intArrayOf(
            0, 1, 4, 7, 6, 7, 10, 7, 6, 4, 1, 0, -1, 0, 4, REST,
            7, 8, 12, 13, 12, 10, 8, 7, 6, 7, 10, 8, 7, 4, 1, 0
        ),
        bassoon = intArrayOf(
            0, 6, 7, 6, 0, 6, 7, 10, 6, 4, 1, 0, 7, 6, 4, 1,
            7, 12, 13, 12, 7, 10, 8, 7, 6, 4, 1, 0, -1, 1, 4, 7
        ),
        bass = intArrayOf(-12, -6, -12, -5, -12, -6, -11, -5, -5, 1, -5, 0, -6, -5, -12, -12),
        chordRoots = intArrayOf(0, 6, 1, 7, 5, 8, 6, 0),
        chordMinor = booleanArrayOf(true, true, false, false, true, false, true, true),
        brassLeadMix = 0.82, marimbaMix = 0.44, synthOrganMix = 0.72, percussionEnergy = 1.0
    )

    private fun arrangementFor(mood: MusicMood): Arrangement = when (mood) {
        MusicMood.LOBBY_MARIMBA -> lobbyArr
        MusicMood.MAP_NEON_PLAZA -> neonPlazaArr
        MusicMood.MAP_FOOD_JUNGLE -> foodJungleArr
        MusicMood.MAP_ASTRO_DOME -> astroDomeArr
        MusicMood.SHOP_KACHING -> shopSneakyArr
        MusicMood.CABINET_ACTION -> cabinetActionArr
        MusicMood.BOSS_DANGER -> bossDangerArr
        MusicMood.GLITCHELDA_GLOAT -> bossDangerArr.copy(bpm = 114.0, percussionEnergy = 0.65)
    }

    private fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun startMusicLoop() {
        if (musicJob?.isActive == true) return
        musicJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()

                val chunkSamples = 1024
                val pcm = ShortArray(chunkSamples)

                // Continuous phase accumulators across buffers (zero audio clicks!)
                var stepIndex = 0
                var sampleInStep = 0
                var leadPhase = 0.0
                var bassoonPhase = 0.0
                var tubaPhase = 0.0
                var chordPhase0 = 0.0
                var chordPhase1 = 0.0
                var chordPhase2 = 0.0
                var organPhase = 0.0

                while (isActive) {
                    if (isMuted || musicVolume <= 0.02f) {
                        pcm.fill(0)
                        track.write(pcm, 0, pcm.size)
                        delay(45L)
                        continue
                    }

                    val arr = arrangementFor(currentMood)
                    val samplesPerEighth = ((SAMPLE_RATE * 60.0) / (arr.bpm * 2.0)).toInt().coerceAtLeast(1800)

                    for (i in 0 until chunkSamples) {
                        if (sampleInStep >= samplesPerEighth) {
                            sampleInStep = 0
                            stepIndex = (stepIndex + 1) % 32
                        }

                        val tStep = sampleInStep.toDouble() / SAMPLE_RATE
                        val stepNorm = sampleInStep.toDouble() / samplesPerEighth

                        // 1. Oom-Pah Tuba Bass (plays on even 8th notes = every quarter beat!)
                        val tubaSemi = arr.bass[(stepIndex / 2) % arr.bass.size]
                        val tubaHz = midiToHz(arr.rootMidi + tubaSemi)
                        tubaPhase += (2.0 * PI * tubaHz) / SAMPLE_RATE
                        val tubaActive = (stepIndex % 2 == 0)
                        val tubaEnv = if (tubaActive) (1.0 - exp(-tStep * 45.0)) * exp(-tStep * 7.5) else exp(-(tStep + 0.14) * 9.0) * 0.35
                        val tubaVoice = (0.72 * sin(tubaPhase) + 0.32 * sin(tubaPhase * 2.0) + 0.12 * sin(tubaPhase * 3.0)) * tubaEnv

                        // 2. Cheeky Comedy Bassoon / Pizzicato counter-line
                        val bsnSemi = arr.bassoon[stepIndex]
                        var bsnVoice = 0.0
                        if (bsnSemi != REST) {
                            val bsnHz = midiToHz(arr.rootMidi - 12 + bsnSemi)
                            bassoonPhase += (2.0 * PI * bsnHz) / SAMPLE_RATE
                            val bsnEnv = exp(-tStep * 13.5)
                            // Reedy woody timbre (strong 2nd & 3rd harmonics)
                            bsnVoice = (0.50 * sin(bassoonPhase) + 0.42 * sin(bassoonPhase * 2.0) + 0.28 * sin(bassoonPhase * 3.0)) * bsnEnv
                        }

                        // 3. Chordal Wooden Marimba / Xylophone Triad Accompaniment
                        val chordIdx = (stepIndex / 4) % arr.chordRoots.size
                        val cRoot = arr.rootMidi + arr.chordRoots[chordIdx]
                        val cThird = cRoot + if (arr.chordMinor[chordIdx]) 3 else 4
                        val cFifth = cRoot + 7
                        val h0 = midiToHz(cRoot); val h1 = midiToHz(cThird); val h2 = midiToHz(cFifth)
                        chordPhase0 += (2.0 * PI * h0) / SAMPLE_RATE
                        chordPhase1 += (2.0 * PI * h1) / SAMPLE_RATE
                        chordPhase2 += (2.0 * PI * h2) / SAMPLE_RATE
                        val strumOn = (stepIndex % 2 == 1) || (stepIndex % 4 == 0)
                        val marimbaEnv = if (strumOn) exp(-tStep * 19.0) else 0.0
                        val chordVoice = (
                            sin(chordPhase0) + 0.25 * sin(chordPhase0 * 4.0) +
                            sin(chordPhase1) + 0.22 * sin(chordPhase1 * 4.0) +
                            sin(chordPhase2) + 0.20 * sin(chordPhase2 * 4.0)
                        ) * 0.34 * marimbaEnv * arr.marimbaMix

                        // 4. Expressive Muted Trumpet / Kazoo / Marimba Lead Melody
                        val leadSemi = arr.lead[stepIndex]
                        var leadVoice = 0.0
                        if (leadSemi != REST) {
                            val vibrato = 1.0 + 0.007 * sin(2.0 * PI * 6.2 * tStep)
                            val leadHz = midiToHz(arr.rootMidi + 12 + leadSemi) * vibrato
                            leadPhase += (2.0 * PI * leadHz) / SAMPLE_RATE
                            val brassEnv = (1.0 - exp(-tStep * 60.0)) * exp(-tStep * 6.5)
                            val mutedBrass = (0.55 * sin(leadPhase) + 0.38 * sin(leadPhase * 2.0) + 0.26 * sin(leadPhase * 3.0) + 0.14 * sin(leadPhase * 5.0)) * brassEnv
                            val xyloLead = (sin(leadPhase) + 0.35 * sin(leadPhase * 4.0)) * exp(-tStep * 22.0)
                            leadVoice = mutedBrass * arr.brassLeadMix + xyloLead * (arr.marimbaMix * 0.65)
                        }

                        // 5. Punchy Retro Organ / Electric Funk layer (Cabinets & Bosses)
                        var organVoice = 0.0
                        if (arr.synthOrganMix > 0.08 && leadSemi != REST) {
                            val orgHz = midiToHz(arr.rootMidi + leadSemi)
                            organPhase += (2.0 * PI * orgHz) / SAMPLE_RATE
                            val sq = if (sin(organPhase) >= 0.0) 0.55 else -0.55
                            organVoice = (sq * 0.6 + sin(organPhase * 2.0) * 0.4) * exp(-tStep * 10.0) * arr.synthOrganMix
                        }

                        // 6. Rareware Percussion (Timpani on beat 1, Woodblock on off-beats, Snare pop on beats 2 & 4)
                        var percVoice = 0.0
                        if (stepIndex % 4 == 0 && stepNorm < 0.45) {
                            // Booming pitched Timpani
                            val timpHz = 118.0 - stepNorm * 45.0
                            percVoice += sin(2.0 * PI * timpHz * tStep) * exp(-tStep * 24.0) * 0.55
                        } else if (stepIndex % 4 == 2 && stepNorm < 0.35) {
                            // Crisp Snare / Woodblock slap
                            val noise = Random.nextDouble(-1.0, 1.0)
                            percVoice += (noise * 0.45 + sin(2.0 * PI * 680.0 * tStep) * 0.55) * exp(-tStep * 36.0) * 0.42
                        } else if (stepNorm < 0.16) {
                            // Playful Xylophone/Woodblock tick
                            percVoice += sin(2.0 * PI * 1120.0 * tStep) * exp(-tStep * 52.0) * 0.22
                        }
                        percVoice *= arr.percussionEnergy

                        val mixed = (
                            tubaVoice * 0.38 +
                            bsnVoice * 0.26 +
                            chordVoice * 0.34 +
                            leadVoice * 0.42 +
                            organVoice * 0.24 +
                            percVoice * 0.28
                        ) * 0.42 * musicVolume

                        pcm[i] = (mixed * Short.MAX_VALUE).toInt().coerceIn(-31000, 31000).toShort()
                        sampleInStep++
                    }

                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
                // Gracefully no-op in headless JVM Robolectric environments
            } finally {
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }
    }

    fun setMood(mood: MusicMood) {
        currentMood = mood
        startMusicLoop()
    }

    // === AUTHENTIC RAREWARE N64 MENU UI SOUND EFFECTS ===

    /** Snappy wooden xylophone plink when hovering/toggling tabs or sliders (Banjo file menu feel!). */
    fun playMenuMove() = playWoodXyloChime(doubleArrayOf(783.99, 1046.50), 34)

    /** Joyful brass + marimba confirm ba-ding! when clicking primary buttons or picking a path! */
    fun playMenuConfirm() = playWoodXyloChime(doubleArrayOf(523.25, 659.25, 1046.50), 46)

    /** Comical descending bassoon boop when pressing Back / Cancel / Dismiss! */
    fun playMenuCancel() = playToneSweep(392.0, 210.0, 92, squareMix = 0.28)

    /** Playful 3-note Rareware pause / unpause marimba-honk jingle! */
    fun playPauseJingle(opening: Boolean) {
        if (opening) playWoodXyloChime(doubleArrayOf(587.33, 493.88, 392.00), 48)
        else playWoodXyloChime(doubleArrayOf(392.00, 523.25, 659.25), 44)
    }

    /** Ka-Ching brass service-bell ding + coin rattle on shop purchases! */
    fun playShopRegisterBell() = playWoodXyloChime(doubleArrayOf(1174.66, 1567.98, 2093.0), 54)

    /** Character-tuned pitch-varied Banjo/Conker gibberish syllable voice grunts! */
    fun playVoiceGrunt(speaker: VoiceSpeaker, syllableIndex: Int = 0) {
        if (isMuted || sfxVolume <= 0.02f) return
        scope.launch {
            runCatching {
                val contour = if (syllableIndex % 3 == 0) 1.09 else if (syllableIndex % 2 == 0) 0.92 else 1.0
                val hz = (speaker.baseHz * contour + Random.nextDouble(-speaker.pitchJitter, speaker.pitchJitter)) *
                    voicePitchMultiplier.coerceIn(0.5f, 1.8f)
                val samples = (SAMPLE_RATE * speaker.durationMs) / 1000
                val pcm = ShortArray(samples)
                for (i in 0 until samples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val progress = i.toDouble() / samples
                    val bend = 1.0 + 0.16 * sin(progress * PI)
                    val phase = 2.0 * PI * hz * bend * t
                    val raw = when (speaker.waveType) {
                        0 -> 0.56 * sin(phase) + 0.36 * sin(phase * 2.0) + 0.18 * sin(phase * 3.0)
                        1 -> (if (sin(phase) > 0) 0.62 else -0.62) + 0.28 * sin(phase * 4.2)
                        2 -> 0.55 * sin(phase + 1.9 * sin(2 * PI * 30.0 * t)) + 0.32 * (if (sin(phase * 1.5) > 0) 1 else -1)
                        else -> 0.55 * sin(phase) + 0.45 * sin(phase * 0.5) + 0.26 * (if (sin(phase) > 0) 1 else -1)
                    }
                    val env = sin(progress * PI) * 0.44 * sfxVolume
                    pcm[i] = (raw * env * Short.MAX_VALUE).toInt().coerceIn(-32000, 32000).toShort()
                }
                playOneShotPcm(pcm)
            }
        }
    }

    /** Multi-syllable Banjo-Kazooie / Conker rapid voice chatter burst! */
    fun playVoiceDialogue(speaker: VoiceSpeaker, syllables: Int = 3) {
        if (isMuted || sfxVolume <= 0.02f) return
        scope.launch {
            repeat(syllables.coerceIn(1, 6)) { i ->
                playVoiceGrunt(speaker, i)
                delay((speaker.durationMs + 18).toLong())
            }
        }
    }

    fun playJumpBoing() = playToneSweep(215.0, 620.0, 92, squareMix = 0.28)
    fun playPaddleBounce() = playToneSweep(350.0, 590.0, 52, squareMix = 0.30)
    fun playBrickChomp() = playWoodXyloChime(doubleArrayOf(523.25, 783.99), 34)
    fun playExplosion() = playNoiseBurst(140, lowFreqBoom = 105.0)
    fun playLaserPew() = playToneSweep(920.0, 270.0, 56, squareMix = 0.52)
    fun playSpecialBlast() = playWoodXyloChime(doubleArrayOf(261.63, 440.0, 659.25, 987.77), 42)
    fun playBotWhack() = playToneSweep(270.0, 640.0, 62, squareMix = 0.45)
    fun playBombHiss() = playNoiseBurst(175, lowFreqBoom = 72.0)
    fun playClawGrab() = playToneSweep(310.0, 510.0, 82, squareMix = 0.22)
    fun playSkeePocket() = playWoodXyloChime(doubleArrayOf(523.25, 659.25, 783.99), 42)
    fun playRhythmHit(perfect: Boolean) {
        if (perfect) playWoodXyloChime(doubleArrayOf(587.33, 880.0), 32)
        else playToneSweep(440.0, 520.0, 38, squareMix = 0.20)
    }
    fun playGoldenTicketCatch() = playWoodXyloChime(doubleArrayOf(659.25, 880.0, 1174.66, 1567.98), 36)
    fun playTicketClick() = playToneSweep(980.0, 1260.0, 22, squareMix = 0.65)
    fun playTicketTear() = playNoiseBurst(95, lowFreqBoom = 420.0)
    fun playJackpotFanfare() = playWoodXyloChime(doubleArrayOf(523.25, 659.25, 783.99, 1046.5, 1318.5), 62)
    fun playQuarterLost() = playWoodXyloChime(doubleArrayOf(392.0, 369.99, 329.63, 261.63), 80)
    fun playBossMorphGlitch() = playWoodXyloChime(doubleArrayOf(185.0, 740.0, 220.0, 932.0, 146.8), 46)

    private fun playWoodXyloChime(notesHz: DoubleArray, noteMs: Int) {
        if (isMuted || sfxVolume <= 0.02f) return
        scope.launch {
            runCatching {
                val perNote = (SAMPLE_RATE * noteMs) / 1000
                val pcm = ShortArray(perNote * notesHz.size)
                notesHz.forEachIndexed { idx, hz ->
                    for (i in 0 until perNote) {
                        val t = i.toDouble() / SAMPLE_RATE
                        val env = exp(-t * 16.0) * 0.42 * sfxVolume
                        // Authentic wooden xylophone bar + brass harmonic sparkle
                        val sample = (
                            0.65 * sin(2.0 * PI * hz * t) +
                            0.25 * sin(2.0 * PI * hz * 2.0 * t) +
                            0.24 * sin(2.0 * PI * hz * 4.0 * t)
                        ) * env
                        pcm[idx * perNote + i] = (sample * Short.MAX_VALUE).toInt().coerceIn(-31500, 31500).toShort()
                    }
                }
                playOneShotPcm(pcm)
            }
        }
    }

    private fun playToneSweep(startHz: Double, endHz: Double, durationMs: Int, squareMix: Double) {
        if (isMuted || sfxVolume <= 0.02f) return
        scope.launch {
            runCatching {
                val samples = (SAMPLE_RATE * durationMs) / 1000
                val pcm = ShortArray(samples)
                var phase = 0.0
                for (i in 0 until samples) {
                    val frac = i.toDouble() / samples
                    val hz = startHz + (endHz - startHz) * frac
                    phase += (2.0 * PI * hz) / SAMPLE_RATE
                    val sine = sin(phase)
                    val sq = if (sine >= 0.0) 0.78 else -0.78
                    val wave = sine * (1.0 - squareMix) + sq * squareMix
                    val env = (1.0 - frac * 0.85) * 0.38 * sfxVolume
                    pcm[i] = (wave * env * Short.MAX_VALUE).toInt().coerceIn(-31000, 31000).toShort()
                }
                playOneShotPcm(pcm)
            }
        }
    }

    private fun playNoiseBurst(durationMs: Int, lowFreqBoom: Double) {
        if (isMuted || sfxVolume <= 0.02f) return
        scope.launch {
            runCatching {
                val samples = (SAMPLE_RATE * durationMs) / 1000
                val pcm = ShortArray(samples)
                for (i in 0 until samples) {
                    val t = i.toDouble() / SAMPLE_RATE
                    val frac = i.toDouble() / samples
                    val noise = Random.nextDouble(-1.0, 1.0)
                    val boom = sin(2.0 * PI * lowFreqBoom * t)
                    val env = (1.0 - frac) * 0.40 * sfxVolume
                    pcm[i] = ((noise * 0.55 + boom * 0.45) * env * Short.MAX_VALUE).toInt().coerceIn(-31000, 31000).toShort()
                }
                playOneShotPcm(pcm)
            }
        }
    }

    private fun playOneShotPcm(pcm: ShortArray) {
        val byteCount = pcm.size * 2
        if (byteCount <= 0) return
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(
                maxOf(
                    byteCount,
                    AudioTrack.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                )
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        Thread.sleep(((pcm.size * 1000L) / SAMPLE_RATE) + 25L)
        track.stop()
        track.release()
    }
}
