package pro.jayeshseth.bugrush.audio

enum class SoundEffect {
    LASER_PEW,
    RAILGUN_BLAST,
    FLAK_BURST,
    DASH_WHOOSH,
    GEM_CHIME,
    BUG_POP,
    PLAYER_HIT,
    TRIVIA_CORRECT,
    TRIVIA_WRONG,
    BOSS_SPAWN_SIREN,
    KERNEL_PANIC,
    UPGRADE_UNLOCKED,
    DEFLECT,
    VOICE_OVERCLOCK,
    VOICE_TITAN_ALERT,
    VOICE_ULTIMATE_READY,
    VOICE_CRISIS_SURGE,
    VOICE_RAMPAGE,
    SFX_ULTIMATE_DETONATION
}

interface SoundPlayer {
    fun playSfx(sfx: SoundEffect)
    fun startBgm()
    fun stopBgm()
    fun pauseBgm()
    fun resumeBgm()
    fun startTitleTheme()
    fun stopTitleTheme()
    fun toggleMute()
    val isMuted: Boolean
    fun stopAllSfx() {}
    fun stopAllAudio() {}
}

object NoOpSoundPlayer : SoundPlayer {
    override fun playSfx(sfx: SoundEffect) {}
    override fun startBgm() {}
    override fun stopBgm() {}
    override fun pauseBgm() {}
    override fun resumeBgm() {}
    override fun startTitleTheme() {}
    override fun stopTitleTheme() {}
    override fun toggleMute() {}
    override val isMuted: Boolean = false
    override fun stopAllSfx() {}
    override fun stopAllAudio() {}
}

