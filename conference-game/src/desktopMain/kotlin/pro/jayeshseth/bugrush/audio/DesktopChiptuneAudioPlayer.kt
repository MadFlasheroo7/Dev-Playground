package pro.jayeshseth.bugrush.audio

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip
import javax.sound.sampled.DataLine
import javax.sound.sampled.FloatControl

/**
 * Procedural 8-bit chiptune audio player for JVM Desktop.
 * Plays mathematically synthesized in-memory waveforms with zero external file dependencies.
 * Tolerates headless / audio-less environments gracefully without crashing.
 *
 * Employs a pre-allocated bounded Clip pool with rewinding to guarantee zero runtime thread leaks,
 * zero clip re-creation, and zero audio deadlocks.
 */
class DesktopChiptuneAudioPlayer : SoundPlayer {

    enum class MusicType { TITLE, BGM }

    private val format = AudioFormat(44100f, 16, 1, true, false)

    // SFX pool with fixed thread count to prevent thread explosion under high bug counts
    private val sfxExecutor = Executors.newFixedThreadPool(2) { runnable ->
        Thread(runnable, "chiptune-sfx-worker").apply { isDaemon = true }
    }

    // Dedicated SINGLE-THREAD executor for background music to strictly serialize transitions
    private val musicExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "chiptune-music-worker").apply { isDaemon = true }
    }

    private val sfxBuffers = ConcurrentHashMap<SoundEffect, ByteArray>()
    private var bgmBuffer: ByteArray? = null
    private var titleBuffer: ByteArray? = null

    // Pre-allocated bounded clip pools per SoundEffect (2 clips each, ~38 total)
    private val sfxClipPool = ConcurrentHashMap<SoundEffect, Array<Clip>>()
    private val sfxClipIndices = ConcurrentHashMap<SoundEffect, AtomicInteger>()

    // Dedicated permanent clips for title and background music
    @Volatile
    private var titleClip: Clip? = null
    @Volatile
    private var bgmClip: Clip? = null

    // Generation counters to immediately invalidate sleeping/queued tasks on state change
    private val musicGeneration = AtomicInteger(0)
    private val sfxGeneration = AtomicInteger(0)

    @Volatile
    private var currentMusicType: MusicType? = null
    @Volatile
    private var targetMusicType: MusicType? = null
    @Volatile
    private var isMusicPaused: Boolean = false

    @Volatile
    private var _isMuted: Boolean = false
    override val isMuted: Boolean get() = _isMuted

    init {
        // Pre-synthesize buffers and pre-allocate Clip pools in background
        sfxExecutor.submit {
            try {
                val info = DataLine.Info(Clip::class.java, format)
                val lineSupported = AudioSystem.isLineSupported(info)

                // 1. Synthesize and open Title Theme & BGM FIRST so startup music is never delayed or dropped
                val tBuf = ChiptuneSynthesizer.synthesizeTitleTheme().also { titleBuffer = it }
                val bBuf = ChiptuneSynthesizer.synthesizeBgm().also { bgmBuffer = it }

                if (lineSupported) {
                    try {
                        val tClip = AudioSystem.getLine(info) as Clip
                        tClip.open(format, tBuf, 0, tBuf.size)
                        titleClip = tClip

                        val bClip = AudioSystem.getLine(info) as Clip
                        bClip.open(format, bBuf, 0, bBuf.size)
                        bgmClip = bClip
                    } catch (_: Throwable) {}
                }

                // If startup theme or BGM was requested while clips were loading, start playback now
                val requested = targetMusicType
                if (requested != null && !_isMuted && !isMusicPaused) {
                    playMusic(requested)
                }

                // 2. Synthesize and pre-allocate SFX clips
                for (sfx in SoundEffect.values()) {
                    val buf = ChiptuneSynthesizer.synthesizeSfx(sfx)
                    sfxBuffers[sfx] = buf
                    if (lineSupported) {
                        try {
                            val clips = Array(2) {
                                val c = AudioSystem.getLine(info) as Clip
                                c.open(format, buf, 0, buf.size)
                                c
                            }
                            sfxClipPool[sfx] = clips
                            sfxClipIndices[sfx] = AtomicInteger(0)
                        } catch (_: Throwable) {}
                    }
                }
            } catch (_: Throwable) {
                // Ignore synthesis / audio device issues in headless environments
            }
        }
    }

    override fun playSfx(sfx: SoundEffect) {
        if (_isMuted) return

        val pool = sfxClipPool[sfx]
        if (pool != null && pool.isNotEmpty()) {
            val counter = sfxClipIndices[sfx] ?: return
            val idx = (counter.getAndIncrement() and 0x7FFFFFFF) % pool.size
            val clip = pool[idx]
            val gen = sfxGeneration.get()

            sfxExecutor.submit {
                try {
                    if (gen != sfxGeneration.get() || _isMuted) return@submit
                    if (clip.isOpen) {
                        clip.stop()
                        clip.framePosition = 0
                        clip.start()
                    }
                } catch (_: Throwable) {}
            }
        }
    }

    override fun stopAllSfx() {
        sfxGeneration.incrementAndGet()
        for ((_, clips) in sfxClipPool) {
            for (clip in clips) {
                try {
                    if (clip.isOpen) {
                        clip.stop()
                    }
                } catch (_: Throwable) {}
            }
        }
    }

    override fun stopAllAudio() {
        musicGeneration.incrementAndGet()
        targetMusicType = null
        isMusicPaused = false
        stopAllSfx()
        musicExecutor.submit {
            stopAllMusicInternal()
        }
    }

    private fun stopAllMusicInternal() {
        try {
            titleClip?.let {
                if (it.isOpen) it.stop()
            }
        } catch (_: Throwable) {}
        try {
            bgmClip?.let {
                if (it.isOpen) it.stop()
            }
        } catch (_: Throwable) {}
        currentMusicType = null
    }

    private fun setClipVolume(clip: Clip?, linearVolume: Float) {
        if (clip == null || !clip.isOpen) return
        try {
            if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                val gainControl = clip.getControl(FloatControl.Type.MASTER_GAIN) as FloatControl
                val minGain = gainControl.minimum
                val maxGain = 0f.coerceAtMost(gainControl.maximum)
                if (linearVolume <= 0.001f) {
                    gainControl.value = minGain
                } else {
                    val dB = (20.0 * kotlin.math.log10(linearVolume.toDouble().coerceIn(0.0001, 1.0))).toFloat()
                    gainControl.value = dB.coerceIn(minGain, maxGain)
                }
            } else if (clip.isControlSupported(FloatControl.Type.VOLUME)) {
                val volControl = clip.getControl(FloatControl.Type.VOLUME) as FloatControl
                val target = (volControl.minimum + (volControl.maximum - volControl.minimum) * linearVolume).coerceIn(volControl.minimum, volControl.maximum)
                volControl.value = target
            }
        } catch (_: Throwable) {}
    }

    private fun fadeIn(clip: Clip?, durationMs: Long = 400L, expectedGen: Int) {
        if (clip == null || !clip.isOpen) return
        setClipVolume(clip, 0.05f)
        val steps = 8
        val stepDelay = (durationMs / steps).coerceAtLeast(10L)
        for (i in 1..steps) {
            if (expectedGen != musicGeneration.get() || _isMuted || isMusicPaused) {
                if (targetMusicType != currentMusicType) {
                    try { clip.stop() } catch (_: Throwable) {}
                }
                break
            }
            setClipVolume(clip, i.toFloat() / steps)
            try { Thread.sleep(stepDelay) } catch (_: Throwable) {
                if (targetMusicType != currentMusicType) {
                    try { clip.stop() } catch (_: Throwable) {}
                }
                break
            }
        }
    }

    private fun playMusic(type: MusicType) {
        val gen = musicGeneration.incrementAndGet()
        targetMusicType = type
        isMusicPaused = false
        if (_isMuted) {
            musicExecutor.submit { stopAllMusicInternal() }
            return
        }

        musicExecutor.submit {
            try {
                if (gen != musicGeneration.get()) return@submit

                val targetClip = when (type) {
                    MusicType.TITLE -> {
                        bgmClip?.let { if (it.isOpen && it.isRunning) it.stop() }
                        titleClip
                    }
                    MusicType.BGM -> {
                        titleClip?.let { if (it.isOpen && it.isRunning) it.stop() }
                        bgmClip
                    }
                }

                if (targetClip != null && targetClip.isOpen) {
                    if (currentMusicType == type && targetClip.isRunning) {
                        return@submit
                    }
                    targetClip.stop()
                    targetClip.framePosition = 0
                    setClipVolume(targetClip, 0.05f)
                    targetClip.loop(Clip.LOOP_CONTINUOUSLY)
                    currentMusicType = type
                    fadeIn(targetClip, 400L, gen)
                }
            } catch (_: Throwable) {
                // Graceful fallback
            }
        }
    }

    override fun startTitleTheme() {
        playMusic(MusicType.TITLE)
    }

    override fun stopTitleTheme() {
        musicGeneration.incrementAndGet()
        targetMusicType = null
        isMusicPaused = false
        musicExecutor.submit {
            try {
                titleClip?.let { if (it.isOpen) it.stop() }
            } catch (_: Throwable) {}
            if (currentMusicType == MusicType.TITLE) currentMusicType = null
        }
    }

    override fun startBgm() {
        playMusic(MusicType.BGM)
    }

    override fun stopBgm() {
        musicGeneration.incrementAndGet()
        targetMusicType = null
        isMusicPaused = false
        musicExecutor.submit {
            try {
                bgmClip?.let { if (it.isOpen) it.stop() }
            } catch (_: Throwable) {}
            if (currentMusicType == MusicType.BGM) currentMusicType = null
        }
    }

    override fun pauseBgm() {
        if (targetMusicType == MusicType.BGM) {
            isMusicPaused = true
            musicExecutor.submit {
                val clip = bgmClip
                if (clip != null && clip.isOpen) {
                    try { clip.stop() } catch (_: Throwable) {}
                }
            }
        }
    }

    override fun resumeBgm() {
        if (targetMusicType == MusicType.BGM && isMusicPaused && !_isMuted) {
            isMusicPaused = false
            val gen = musicGeneration.incrementAndGet()
            musicExecutor.submit {
                if (gen != musicGeneration.get()) return@submit
                val clip = bgmClip
                if (clip != null && clip.isOpen && !clip.isRunning) {
                    setClipVolume(clip, 0.05f)
                    clip.loop(Clip.LOOP_CONTINUOUSLY)
                    fadeIn(clip, 400L, gen)
                } else if (clip == null || !clip.isOpen) {
                    playMusic(MusicType.BGM)
                }
            }
        }
    }

    override fun toggleMute() {
        _isMuted = !_isMuted
        if (_isMuted) {
            stopAllAudio()
        } else {
            val restore = targetMusicType ?: MusicType.TITLE
            playMusic(restore)
        }
    }
}
