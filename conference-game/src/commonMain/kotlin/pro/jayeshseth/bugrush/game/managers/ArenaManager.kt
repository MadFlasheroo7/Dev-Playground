package pro.jayeshseth.bugrush.game.managers

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextMeasurer
import com.pandulapeter.kubriko.Kubriko
import com.pandulapeter.kubriko.gamepadInput.GamepadButton
import com.pandulapeter.kubriko.gamepadInput.GamepadInputManager
import com.pandulapeter.kubriko.gamepadInput.GamepadState
import pro.jayeshseth.bugrush.audio.NoOpSoundPlayer
import pro.jayeshseth.bugrush.audio.SoundEffect
import pro.jayeshseth.bugrush.audio.SoundPlayer
import pro.jayeshseth.bugrush.game.actors.ArenaVoxelRendererActor
import pro.jayeshseth.bugrush.game.actors.BossVoxelActor
import pro.jayeshseth.bugrush.game.actors.BugHazardActor
import pro.jayeshseth.bugrush.game.actors.BugType
import pro.jayeshseth.bugrush.game.actors.CompanionDroneVoxelActor
import pro.jayeshseth.bugrush.game.actors.CrateVoxelActor
import pro.jayeshseth.bugrush.game.actors.DamageResult
import pro.jayeshseth.bugrush.game.actors.DataRelayTowerActor
import pro.jayeshseth.bugrush.game.actors.DecoyVoxelActor
import pro.jayeshseth.bugrush.game.actors.BountyBeaconVoxelActor
import pro.jayeshseth.bugrush.game.actors.ElevatorPadVoxelActor
import pro.jayeshseth.bugrush.game.actors.ExplosiveBarrelVoxelActor
import pro.jayeshseth.bugrush.game.actors.GemVoxelActor
import pro.jayeshseth.bugrush.game.actors.GunDropVoxelActor
import pro.jayeshseth.bugrush.game.actors.LaserFenceVoxelActor
import pro.jayeshseth.bugrush.game.actors.OverclockConduitVoxelActor
import pro.jayeshseth.bugrush.game.actors.PlayerArchetype
import pro.jayeshseth.bugrush.game.actors.PlayerVoxelActor
import pro.jayeshseth.bugrush.game.actors.ProjectileVoxelActor
import pro.jayeshseth.bugrush.game.actors.ServerRackVoxelActor
import pro.jayeshseth.bugrush.game.actors.TechBarricadeActor
import pro.jayeshseth.bugrush.game.actors.TreeVoxelActor
import pro.jayeshseth.bugrush.game.actors.TriviaShardVoxelActor
import pro.jayeshseth.bugrush.game.actors.TurretVoxelActor
import pro.jayeshseth.bugrush.game.actors.WeaponType
import pro.jayeshseth.bugrush.game.map.PerlinNoise
import pro.jayeshseth.bugrush.game.renderer.NoOpSpaceBackground
import pro.jayeshseth.bugrush.game.renderer.SpaceBackground
import pro.jayeshseth.bugrush.game.renderer.VoxelCuboid
import pro.jayeshseth.bugrush.trivia.KotlinQuestionBank
import pro.jayeshseth.bugrush.trivia.PowerUpType
import pro.jayeshseth.bugrush.trivia.QuestionTier
import pro.jayeshseth.bugrush.leaderboard.LeaderboardEntry
import pro.jayeshseth.bugrush.leaderboard.LocalLeaderboardManager
import pro.jayeshseth.bugrush.trivia.TriviaQuestion
import pro.jayeshseth.bugrush.trivia.VersionPerk
import com.pandulapeter.kubriko.manager.ActorManager
import com.pandulapeter.kubriko.manager.Manager
import com.pandulapeter.kubriko.manager.StateManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random


data class DebrisParticle(
    var x: Float,
    var y: Float,
    var z: Float,
    var vx: Float,
    var vy: Float,
    var vz: Float,
    val size: Float,
    val color: Color,
    var lifeMs: Int,
    val maxLifeMs: Int
)

data class FloatingCombatText(
    var worldX: Float,
    var worldY: Float,
    var worldZ: Float,
    val text: String,
    val color: Color,
    var lifeMs: Int,
    val maxLifeMs: Int = 1000
)

data class FloorTrace(
    val x: Float,
    val y: Float,
    val z: Float = -2f,
    val sizeX: Float,
    val sizeY: Float,
    val sizeZ: Float = 2f,
    val baseColor: Color,
    val pulsePhase: Float = 0f,
    val pulseSpeed: Float = 2.5f,
    val minAlpha: Float = 0.35f,
    val maxAlpha: Float = 0.95f
) {
    val cachedCuboid: VoxelCuboid = VoxelCuboid(
        x = x,
        y = y,
        z = z,
        sizeX = sizeX,
        sizeY = sizeY,
        sizeZ = sizeZ,
        baseColor = baseColor.copy(alpha = (minAlpha + maxAlpha) * 0.5f),
        isFloor = true
    )
}

class ArenaChunk(
    val chunkX: Int,
    val chunkY: Int,
    val minWorldX: Float,
    val maxWorldX: Float,
    val minWorldY: Float,
    val maxWorldY: Float
) {
    val floorCuboids = mutableListOf<VoxelCuboid>()
    val staticPropCuboids = mutableListOf<VoxelCuboid>()
    val centerX: Float = (minWorldX + maxWorldX) * 0.5f
    val centerY: Float = (minWorldY + maxWorldY) * 0.5f

    fun clear() {
        floorCuboids.clear()
        staticPropCuboids.clear()
    }
}

data class ProceduralIsland(
    val centerX: Float,
    val centerY: Float,
    val radius: Float,
    val jitterSeed: Float,
    val districtIndex: Int,
    val districtName: String
)

enum class ScreenShakeTier(val intensity: Float) {
    MICRO(3f),
    MEDIUM(7f),
    HEAVY(16f),
    CATACLYSM(24f)
}

enum class CrisisEvent(
    val title: String,
    val description: String,
    val durationSeconds: Int,
    val bannerColor: Color
) {
    MEMORY_LEAK_SURGE(
        title = "CRISIS: MEMORY LEAK SURGE",
        description = "TOXIC GREEN BUGS INCOMING • 2X SCORE MULTIPLIER ACTIVE!",
        durationSeconds = 15,
        bannerColor = Color(0xFF00E676)
    ),
    GRID_OVERCHARGE(
        title = "CRISIS: GRID OVERCHARGE",
        description = "DEFENSIVE LASERS OVERCLOCKED • INFINITE REFACTOR FIREWALL!",
        durationSeconds = 15,
        bannerColor = Color(0xFFFF007F)
    )
}

class ArenaManager(
    var soundPlayer: SoundPlayer = NoOpSoundPlayer,
    val spaceBackground: SpaceBackground = NoOpSpaceBackground
) : Manager() {

    private val actorManager by manager<ActorManager>()
    private val stateManager by manager<StateManager>()
    var gamepadInputManager: GamepadInputManager? = null

    // Track button & trigger states for edge-triggered gamepad handling
    var actionCooldownMs: Int = 0
    private var wasDpadUpPressed = false
    private var wasDpadDownPressed = false
    private var wasSlideLeftPressed = false
    private var wasSlideRightPressed = false
    private var wasRtPressed = false
    private var wasSouthPressed = false
    private var wasMenuPressed = false
    private var wasBackPressed = false
    private var wasCodexPressed = false
    private var wasRanksTogglePressed = false

    private val _sessionState = MutableStateFlow(GameSessionState.STARTUP)
    val sessionState = _sessionState.asStateFlow()
    var isBriefingFromStartupFlow: Boolean = false

    private val _isStartupLeaderboardVisible = MutableStateFlow(false)
    val isStartupLeaderboardVisible = _isStartupLeaderboardVisible.asStateFlow()

    fun toggleStartupLeaderboard() {
        _isStartupLeaderboardVisible.value = !_isStartupLeaderboardVisible.value
    }

    fun openStartupLeaderboard() {
        _isStartupLeaderboardVisible.value = true
        _sessionState.value = GameSessionState.STARTUP
    }

    fun closeStartupLeaderboard() {
        _isStartupLeaderboardVisible.value = false
    }

    private val _startupMenuIndex = MutableStateFlow(0)
    val startupMenuIndex = _startupMenuIndex.asStateFlow()

    fun navigateStartupMenu(delta: Int) {
        _startupMenuIndex.value = (_startupMenuIndex.value + delta).mod(3)
    }

    fun moveStartupMenuUp() {
        navigateStartupMenu(-1)
    }

    fun moveStartupMenuDown() {
        navigateStartupMenu(1)
    }

    fun selectStartupMenuItem(index: Int) {
        _startupMenuIndex.value = index.coerceIn(0, 2)
    }

    fun confirmStartupMenuSelection() {
        if (_isStartupLeaderboardVisible.value) {
            closeStartupLeaderboard()
            soundPlayer.playSfx(SoundEffect.GEM_CHIME)
            return
        }
        when (_startupMenuIndex.value) {
            0 -> {
                soundPlayer.playSfx(SoundEffect.TRIVIA_CORRECT)
                startNameEntry()
            }
            1 -> {
                soundPlayer.playSfx(SoundEffect.GEM_CHIME)
                openStartupBriefing()
            }
            2 -> {
                soundPlayer.playSfx(SoundEffect.GEM_CHIME)
                openStartupLeaderboard()
            }
        }
    }

    private val _remainingTimeSeconds = MutableStateFlow(120)
    val remainingTimeSeconds = _remainingTimeSeconds.asStateFlow()

    private val _score = MutableStateFlow(0)
    val score = _score.asStateFlow()

    fun addScore(points: Int, allowDuringTrivia: Boolean = false) {
        if (_sessionState.value == GameSessionState.TRIVIA_MODAL && !allowDuringTrivia) return
        _score.value += points
    }

    private val _multiplier = MutableStateFlow(1)
    val multiplier = _multiplier.asStateFlow()

    private val _streakGems = MutableStateFlow(0)
    val streakGems = _streakGems.asStateFlow()

    private val _gemsCollectedTotal = MutableStateFlow(0)
    val gemsCollectedTotal = _gemsCollectedTotal.asStateFlow()

    private val _bugsSquashedTotal = MutableStateFlow(0)
    val bugsSquashedTotal = _bugsSquashedTotal.asStateFlow()

    private val _triviaCorrectCount = MutableStateFlow(0)
    val triviaCorrectCount = _triviaCorrectCount.asStateFlow()

    private val _triviaAttemptedCount = MutableStateFlow(0)
    val triviaAttemptedCount = _triviaAttemptedCount.asStateFlow()

    private val _activePowerUp = MutableStateFlow<PowerUpType?>(null)
    val activePowerUp = _activePowerUp.asStateFlow()

    private val _powerUpRemainingSeconds = MutableStateFlow(0)
    val powerUpRemainingSeconds = _powerUpRemainingSeconds.asStateFlow()

    private val _bossHp = MutableStateFlow<Pair<Int, Int>?>(null) // (current, max)
    val bossHp = _bossHp.asStateFlow()

    private val _bossWarningSiren = MutableStateFlow(false)
    val bossWarningSiren = _bossWarningSiren.asStateFlow()

    private val _bossKernelPanic = MutableStateFlow(false)
    val bossKernelPanic = _bossKernelPanic.asStateFlow()

    private val _selectedArchetype = MutableStateFlow(PlayerArchetype.CYBER_CODER)
    val selectedArchetype = _selectedArchetype.asStateFlow()

    private val _dashCooldownFraction = MutableStateFlow(0f)
    val dashCooldownFraction = _dashCooldownFraction.asStateFlow()

    private val _hasPlayerFiredFirstBullet = MutableStateFlow(false)
    val hasPlayerFiredFirstBullet = _hasPlayerFiredFirstBullet.asStateFlow()

    private val _currentTriviaQuestion = MutableStateFlow<TriviaQuestion?>(null)
    val currentTriviaQuestion = _currentTriviaQuestion.asStateFlow()

    private val _triviaFeedback = MutableStateFlow<String?>(null)
    val triviaFeedback = _triviaFeedback.asStateFlow()

    private val _triviaLockoutRemainingMs = MutableStateFlow(0)
    val triviaLockoutRemainingMs = _triviaLockoutRemainingMs.asStateFlow()

    private val _triviaSelectedAnswerIndex = MutableStateFlow<Int?>(null)
    val triviaSelectedAnswerIndex = _triviaSelectedAnswerIndex.asStateFlow()

    private val _triviaRevealedAnswerIndex = MutableStateFlow<Int?>(null)
    val triviaRevealedAnswerIndex = _triviaRevealedAnswerIndex.asStateFlow()

    private val _triviaRevealCountdownMs = MutableStateFlow(0)
    val triviaRevealCountdownMs = _triviaRevealCountdownMs.asStateFlow()

    private val _triviaPickupCooldownMs = MutableStateFlow(0)
    val triviaPickupCooldownMs = _triviaPickupCooldownMs.asStateFlow()

    private val _ultimateMagnetRemainingMs = MutableStateFlow(0)
    val ultimateMagnetRemainingMs = _ultimateMagnetRemainingMs.asStateFlow()

    // Conference Developer Handle
    private val _playerHandle = MutableStateFlow("")
    val playerHandle = _playerHandle.asStateFlow()

    fun updatePlayerHandle(newHandle: String) {
        _playerHandle.value = newHandle
    }

    val proceduralIslands = mutableListOf<ProceduralIsland>()

    private val _activeWorldSeed = MutableStateFlow(0L)
    val activeWorldSeed = _activeWorldSeed.asStateFlow()

    fun computeWorldSeed(handle: String = playerHandle.value, floor: Int = currentFloor.value): Long {
        return Companion.computeWorldSeed(handle, floor)
    }

    fun setScoreForTest(value: Int) {
        _score.value = value
    }

    fun setRemainingTimeForTest(seconds: Int) {
        _remainingTimeSeconds.value = seconds
    }

    // Killstreak tracking & Banners
    private val _killstreak = MutableStateFlow(0)
    val killstreak = _killstreak.asStateFlow()

    private val _killstreakBanner = MutableStateFlow<String?>(null)
    val killstreakBanner = _killstreakBanner.asStateFlow()
    private var killstreakBannerTimerMs = 0

    // Roguelite Perks
    private val _unlockedPerks = MutableStateFlow<Set<VersionPerk>>(emptySet())
    val unlockedPerks = _unlockedPerks.asStateFlow()

    private val _perkSelectionOptions = MutableStateFlow<List<VersionPerk>?>(null)
    val perkSelectionOptions = _perkSelectionOptions.asStateFlow()

    // Chargeable Archetype Ultimate Ability
    private val _ultimateMeter = MutableStateFlow(0f)
    val ultimateMeter: StateFlow<Float> = _ultimateMeter.asStateFlow()

    // Weapon Evolution
    private val _isWeaponEvolved = MutableStateFlow(false)
    val isWeaponEvolved: StateFlow<Boolean> = _isWeaponEvolved.asStateFlow()

    // Dynamic Crisis Events
    private val _activeCrisisEvent = MutableStateFlow<CrisisEvent?>(null)
    val activeCrisisEvent: StateFlow<CrisisEvent?> = _activeCrisisEvent.asStateFlow()

    private val _activeCrisisTimerSeconds = MutableStateFlow(0)
    val activeCrisisTimerSeconds: StateFlow<Int> = _activeCrisisTimerSeconds.asStateFlow()

    private var crisisSchedulerTimerMs: Int = 50000
    private var crisisAccumulatorMs: Int = 0

    // Screen Shake & Hit-Stop
    var shakeIntensity: Float = 0f
    val shakeOffsetX: Float get() = if (shakeIntensity > 0.01f) (Random.nextFloat() * 2f - 1f) * (shakeIntensity * 0.15f).coerceAtMost(5f) else 0f
    val shakeOffsetY: Float get() = if (shakeIntensity > 0.01f) (Random.nextFloat() * 2f - 1f) * (shakeIntensity * 0.15f).coerceAtMost(5f) else 0f

    fun addScreenShake(amount: Float) {
        shakeIntensity = (shakeIntensity + amount).coerceAtMost(32f)
    }

    fun triggerScreenShake(tier: ScreenShakeTier) {
        addScreenShake(tier.intensity)
    }

    var hitStopTimerMs: Int = 0
    var roundOverInputCooldownMs: Int = 0

    fun triggerHitStop(durationMs: Int = 45) {
        hitStopTimerMs = durationMs
    }

    // Floating Combat Text & Physics Debris Particles
    private val floatingTexts = mutableListOf<FloatingCombatText>()
    private val debrisParticles = mutableListOf<DebrisParticle>()
    var textMeasurer: TextMeasurer? = null

    fun getFloatingTextsSnapshot(): List<FloatingCombatText> =
        synchronized(floatingTexts) { floatingTexts.toList() }

    fun addFloatingText(x: Float, y: Float, text: String, color: Color, durationMs: Int = 900) {
        synchronized(floatingTexts) {
            floatingTexts.add(FloatingCombatText(x, y, 22f, text, color, durationMs, durationMs))
        }
    }

    fun spawnDebris(x: Float, y: Float, z: Float, color: Color, count: Int = 8, speed: Float = 0.25f, size: Float = 6f) {
        synchronized(debrisParticles) {
            for (i in 0 until count) {
                val angle = Random.nextFloat() * 6.28318f
                val horizSpeed = (Random.nextFloat() * 0.8f + 0.2f) * speed
                val vx = cos(angle) * horizSpeed
                val vy = sin(angle) * horizSpeed
                val vz = (Random.nextFloat() * 0.5f + 0.35f) * speed
                val life = Random.nextInt(400, 950)
                debrisParticles.add(
                    DebrisParticle(x, y, z, vx, vy, vz, size, color, life, life)
                )
            }
        }
    }

    var player = PlayerVoxelActor(3100f, 3100f, archetype = _selectedArchetype.value)

    // Active Weapon & Defensive Shield States
    private val _activeWeapon = MutableStateFlow(player.activeWeapon)
    val activeWeapon = _activeWeapon.asStateFlow()

    private val _isFirewallShieldActive = MutableStateFlow(player.isFirewallShieldActive)
    val isFirewallShieldActive = _isFirewallShieldActive.asStateFlow()

    private val _firewallRechargeTimerMs = MutableStateFlow(0)
    val firewallRechargeTimerMs = _firewallRechargeTimerMs.asStateFlow()

    // Reactive Shader Callbacks & Screen Projection
    var onTriggerShockwave: ((screenX: Float, screenY: Float, intensity: Float) -> Unit)? = null
    var onTriggerGlitch: ((durationMs: Int, intensity: Float) -> Unit)? = null
    var onTriggerCrimsonAlert: ((durationMs: Int, intensity: Float) -> Unit)? = null
    var onTriggerCombatImpact: ((intensity: Float) -> Unit)? = null
    var onUpdateShader: ((deltaTimeMs: Int) -> Unit)? = null

    var screenWidth: Float = 1920f
    var screenHeight: Float = 1080f

    fun projectWorldToScreen(worldX: Float, worldY: Float, groundZ: Float = 0f): Pair<Float, Float> {
        val scX = screenWidth * 0.5f
        val scY = screenHeight * 0.55f
        val offset = pro.jayeshseth.bugrush.game.renderer.IsometricProjection.project(
            worldX = worldX,
            worldY = worldY,
            worldZ = groundZ,
            cameraCenterX = smoothCameraX,
            cameraCenterY = smoothCameraY,
            screenCenterX = scX,
            screenCenterY = scY,
            zoom = smoothZoom,
            cameraAngleRad = currentCameraAngleRad
        )
        return Pair(offset.x, offset.y)
    }

    fun isInView(worldX: Float, worldY: Float, groundZ: Float = 0f, margin: Float = 40f): Boolean {
        if (screenWidth <= 0f || screenHeight <= 0f) {
            val dx = worldX - player.posX
            val dy = worldY - player.posY
            return (dx * dx + dy * dy) <= (1100f * 1100f)
        }
        val scX = screenWidth * 0.5f + shakeOffsetX
        val scY = screenHeight * 0.55f + shakeOffsetY
        val offset = pro.jayeshseth.bugrush.game.renderer.IsometricProjection.project(
            worldX = worldX,
            worldY = worldY,
            worldZ = groundZ,
            cameraCenterX = smoothCameraX,
            cameraCenterY = smoothCameraY,
            screenCenterX = scX,
            screenCenterY = scY,
            zoom = smoothZoom,
            cameraAngleRad = currentCameraAngleRad
        )
        return pro.jayeshseth.bugrush.game.renderer.IsometricProjection.isInViewport(
            screenX = offset.x,
            screenY = offset.y,
            viewportWidth = screenWidth,
            viewportHeight = screenHeight,
            margin = margin
        )
    }

    fun isBugInView(bug: BugHazardActor, margin: Float = 40f): Boolean =
        isInView(bug.posX, bug.posY, bug.posZ, margin)

    fun isCrateInView(crate: CrateVoxelActor, margin: Float = 40f): Boolean =
        isInView(crate.posX, crate.posY, crate.posZ, margin)

    fun isBossInView(boss: BossVoxelActor, margin: Float = 70f): Boolean =
        isInView(boss.posX, boss.posY, boss.posZ, margin)

    data class RangeDamageResult(
        val damage: Int,
        val isBoosted: Boolean,
        val isFalloff: Boolean,
        val distance: Float
    )

    fun calculateRangeDamage(
        baseDamage: Int,
        distance: Float,
        isHeavyRailgun: Boolean = false
    ): RangeDamageResult {
        return when {
            distance <= 250f -> RangeDamageResult(
                damage = baseDamage + 1,
                isBoosted = true,
                isFalloff = false,
                distance = distance
            )
            distance <= 600f -> RangeDamageResult(
                damage = baseDamage,
                isBoosted = false,
                isFalloff = false,
                distance = distance
            )
            else -> RangeDamageResult(
                damage = if (isHeavyRailgun || baseDamage >= 2) (baseDamage - 1).coerceAtLeast(1) else 1,
                isBoosted = false,
                isFalloff = isHeavyRailgun || baseDamage >= 2,
                distance = distance
            )
        }
    }

    internal fun updateBugSwarmAI(deltaTimeMs: Int) {
        if (hitStopTimerMs > 0) return
        val isTrivia = _sessionState.value == GameSessionState.TRIVIA_MODAL
        val shouldAttract = _hasPlayerFiredFirstBullet.value
        bugs.forEach { bug ->
            val activeDecoy = decoys.firstOrNull { distance(it.posX, it.posY, bug.posX, bug.posY) < it.tauntRadius }
            val targetX = activeDecoy?.posX ?: player.posX
            val targetY = activeDecoy?.posY ?: player.posY
            if (isTrivia) {
                // ALL bugs in the game attack when answering trivia
                bug.updateSwarmAI(targetX, targetY, deltaTimeMs, bugs)
            } else if ((shouldAttract || activeDecoy != null) && bug.bugType == BugType.NORMAL && isBugInView(bug)) {
                bug.updateSwarmAI(targetX, targetY, deltaTimeMs, bugs)
            } else {
                bug.hasSwarmTarget = false
            }
        }
    }

    fun triggerWorldShockwave(worldX: Float, worldY: Float, intensity: Float = 0.85f) {
        val (sx, sy) = projectWorldToScreen(worldX, worldY)
        onTriggerShockwave?.invoke(sx, sy, intensity)
    }

    fun calculateScreenAngleTo(targetWorldX: Float, targetWorldY: Float): Float {
        val relX = targetWorldX - player.posX
        val relY = targetWorldY - player.posY
        val cosA = cos(currentCameraAngleRad)
        val sinA = sin(currentCameraAngleRad)
        val rotX = relX * cosA - relY * sinA
        val rotY = relX * sinA + relY * cosA
        val screenDx = (rotX - rotY) * 0.5f * pro.jayeshseth.bugrush.game.renderer.IsometricProjection.TILE_WIDTH_MULTIPLIER
        val screenDy = (rotX + rotY) * 0.5f * pro.jayeshseth.bugrush.game.renderer.IsometricProjection.TILE_HEIGHT_MULTIPLIER
        return kotlin.math.atan2(screenDy, screenDx)
    }
    val bugs = mutableListOf<BugHazardActor>()
    internal val gems = mutableListOf<GemVoxelActor>()
    val trees = mutableListOf<TreeVoxelActor>()
    val serverRacks = mutableListOf<ServerRackVoxelActor>()
    val dataRelayTowers = mutableListOf<DataRelayTowerActor>()
    val techBarricades = mutableListOf<TechBarricadeActor>()
    val crates = mutableListOf<CrateVoxelActor>()
    internal val triviaShards = mutableListOf<TriviaShardVoxelActor>()
    val gunDrops = mutableListOf<GunDropVoxelActor>()
    val projectiles = mutableListOf<ProjectileVoxelActor>()
    private val turrets = mutableListOf<TurretVoxelActor>()
    val decoys = mutableListOf<DecoyVoxelActor>()
    val explosiveBarrels = mutableListOf<ExplosiveBarrelVoxelActor>()
    val overclockConduits = mutableListOf<OverclockConduitVoxelActor>()
    val laserFences = mutableListOf<LaserFenceVoxelActor>()
    val bountyBeacons = mutableListOf<BountyBeaconVoxelActor>()
    private var drone: CompanionDroneVoxelActor? = null
    var boss: BossVoxelActor? = null
    private var hasSpawnedBoss = false
    private var bossSirenTimerMs = 0
    private var bossTelegraphMs = 0

    // Procedural Perlin Map Data
    private var perlinNoise = PerlinNoise()
    val proceduralFloorTiles = mutableListOf<VoxelCuboid>()
    val proceduralFloorTraces = mutableListOf<FloorTrace>()
    private val proceduralWalls = mutableListOf<VoxelCuboid>()
    val walkableCells = mutableSetOf<Pair<Int, Int>>()
    var cachedWalkableList: List<Pair<Int, Int>> = emptyList()
    val isCellWalkable = Array(61) { BooleanArray(61) }
    val cellHeights = mutableMapOf<Pair<Int, Int>, Float>()
    val ramps = mutableSetOf<Pair<Pair<Int, Int>, Pair<Int, Int>>>()
    private var cloudAnimTime: Float = 0f
    var arenaPulseTime: Float = 0f

    val arenaChunks = Array(64) { idx ->
        val cx = idx % 8
        val cy = idx / 8
        val minX = 100f + cx * 8 * 100f
        val maxX = 100f + minOf((cx + 1) * 8, 61) * 100f
        val minY = 100f + cy * 8 * 100f
        val maxY = 100f + minOf((cy + 1) * 8, 61) * 100f
        ArenaChunk(cx, cy, minX, maxX, minY, maxY)
    }

    private val cachedVisibleFloor = ArrayList<VoxelCuboid>(1024)
    private val cachedVisibleDynamic = ArrayList<VoxelCuboid>(512)
    private val cachedResultList = ArrayList<VoxelCuboid>(1536)

    fun getChunk(worldX: Float, worldY: Float): ArenaChunk? {
        val cx = ((worldX - 100f) / 800f).toInt().coerceIn(0, 7)
        val cy = ((worldY - 100f) / 800f).toInt().coerceIn(0, 7)
        return arenaChunks[cy * 8 + cx]
    }

    private fun addFloorTile(cuboid: VoxelCuboid) {
        proceduralFloorTiles.add(cuboid)
        getChunk(cuboid.x, cuboid.y)?.floorCuboids?.add(cuboid)
    }

    private fun addFloorTrace(trace: FloorTrace) {
        proceduralFloorTraces.add(trace)
        getChunk(trace.x, trace.y)?.floorCuboids?.add(trace.cachedCuboid)
    }

    fun bakeChunkStaticProps() {
        for (chunk in arenaChunks) {
            chunk.staticPropCuboids.clear()
        }
        for (tree in trees) {
            getChunk(tree.posX, tree.posY)?.staticPropCuboids?.addAll(tree.emitVoxelCuboids())
        }
        for (rack in serverRacks) {
            getChunk(rack.posX, rack.posY)?.staticPropCuboids?.addAll(rack.emitVoxelCuboids())
        }
        for (tower in dataRelayTowers) {
            getChunk(tower.posX, tower.posY)?.staticPropCuboids?.addAll(tower.emitVoxelCuboids())
        }
        for (b in techBarricades) {
            getChunk(b.posX, b.posY)?.staticPropCuboids?.addAll(b.emitVoxelCuboids())
        }
        for (conduit in overclockConduits) {
            getChunk(conduit.posX, conduit.posY)?.staticPropCuboids?.addAll(conduit.emitVoxelCuboids())
        }
        for (fence in laserFences) {
            getChunk((fence.x1 + fence.x2) * 0.5f, (fence.y1 + fence.y2) * 0.5f)?.staticPropCuboids?.addAll(fence.emitVoxelCuboids())
        }
        for (beacon in bountyBeacons) {
            getChunk(beacon.posX, beacon.posY)?.staticPropCuboids?.addAll(beacon.emitVoxelCuboids())
        }
        for (w in proceduralWalls) {
            getChunk(w.x, w.y)?.staticPropCuboids?.add(w)
        }
    }

    fun isChunkInViewport(chunk: ArenaChunk): Boolean {
        if (screenWidth <= 0f || screenHeight <= 0f) {
            val dx = chunk.centerX - smoothCameraX
            val dy = chunk.centerY - smoothCameraY
            return (dx * dx + dy * dy) <= (1850f * 1850f)
        }
        val scX = screenWidth * 0.5f + shakeOffsetX
        val scY = screenHeight * 0.55f + shakeOffsetY
        val z = smoothZoom
        val ang = currentCameraAngleRad

        val p1 = pro.jayeshseth.bugrush.game.renderer.IsometricProjection.project(chunk.minWorldX, chunk.minWorldY, 0f, smoothCameraX, smoothCameraY, scX, scY, z, ang)
        val p2 = pro.jayeshseth.bugrush.game.renderer.IsometricProjection.project(chunk.maxWorldX, chunk.minWorldY, 0f, smoothCameraX, smoothCameraY, scX, scY, z, ang)
        val p3 = pro.jayeshseth.bugrush.game.renderer.IsometricProjection.project(chunk.minWorldX, chunk.maxWorldY, 0f, smoothCameraX, smoothCameraY, scX, scY, z, ang)
        val p4 = pro.jayeshseth.bugrush.game.renderer.IsometricProjection.project(chunk.maxWorldX, chunk.maxWorldY, 0f, smoothCameraX, smoothCameraY, scX, scY, z, ang)

        val minSx = minOf(p1.x, minOf(p2.x, minOf(p3.x, p4.x)))
        val maxSx = maxOf(p1.x, maxOf(p2.x, maxOf(p3.x, p4.x)))
        val minSy = minOf(p1.y, minOf(p2.y, minOf(p3.y, p4.y)))
        val maxSy = maxOf(p1.y, maxOf(p2.y, maxOf(p3.y, p4.y)))

        val margin = 140f
        return !(maxSx < -margin || minSx > screenWidth + margin || maxSy < -margin || minSy > screenHeight + margin)
    }

    // Floor Progression State
    val currentFloor = MutableStateFlow(1)
    val bugsSquashedThisFloor = MutableStateFlow(0)
    val bugsTargetForElevator = MutableStateFlow(8)
    val isElevatorOnline = MutableStateFlow(false)
    var elevatorPad: ElevatorPadVoxelActor? = null

    // Floor Transition Splash Banner
    val floorAscensionSplashTimerMs = MutableStateFlow(0)
    val floorAscensionTitle = MutableStateFlow("")
    val floorAscensionSubtitle = MutableStateFlow("")

    // Waypoint Navigation & Bounty Telemetry
    val nearestBugDistance = MutableStateFlow<Float?>(null)
    val nearestBugAngleRad = MutableStateFlow<Float?>(null)
    val elevatorDistance = MutableStateFlow<Float?>(null)
    val elevatorAngleRad = MutableStateFlow<Float?>(null)
    val activeBountyDistance = MutableStateFlow<Float?>(null)
    val activeBountyAngleRad = MutableStateFlow<Float?>(null)
    val activeBountyRemainingKills = MutableStateFlow<Int?>(null)
    val activeBountyTimeSeconds = MutableStateFlow<Int?>(null)
    val bossDistance = MutableStateFlow<Float?>(null)
    val bossAngleRad = MutableStateFlow<Float?>(null)

    data class FloorTheme(
        val floorNumber: Int,
        val title: String,
        val subtitle: String,
        val primaryTraceColor: Color,
        val secondaryTraceColor: Color,
        val floorBaseColor: Color,
        val elevatedPlateauColor: Color,
        val highDeckColor: Color,
        val stairColor: Color,
        val stairStripeColor: Color,
        val wallColor: Color,
        val wallCapColor: Color,
        val bugTarget: Int
    )

    fun getFloorTheme(floor: Int): FloorTheme {
        return when ((floor - 1) % 4) {
            0 -> FloorTheme(
                floorNumber = floor,
                title = "SILICON VALLEY",
                subtitle = "Neutralize 8 rogue memory leaks to power extraction",
                primaryTraceColor = Color(0xFF00E5FF),
                secondaryTraceColor = Color(0x6600E5FF),
                floorBaseColor = Color(0xFF14202B),
                elevatedPlateauColor = Color(0xFF1E3545),
                highDeckColor = Color(0xFF264A63),
                stairColor = Color(0xFF00B0FF),
                stairStripeColor = Color(0xFF76FF03),
                wallColor = Color(0xFF21272E),
                wallCapColor = Color(0xFF00E5FF),
                bugTarget = 8
            )
            1 -> FloorTheme(
                floorNumber = floor,
                title = "DEEP MEMORY BANK",
                subtitle = "Corrupted bytecode threads detected • 12 bugs to activate elevator",
                primaryTraceColor = Color(0xFFFF007F),
                secondaryTraceColor = Color(0x66FF007F),
                floorBaseColor = Color(0xFF180E28),
                elevatedPlateauColor = Color(0xFF2A1545),
                highDeckColor = Color(0xFF3F1D68),
                stairColor = Color(0xFFD500F9),
                stairStripeColor = Color(0xFFFF4081),
                wallColor = Color(0xFF221133),
                wallCapColor = Color(0xFFFF007F),
                bugTarget = 12
            )
            2 -> FloorTheme(
                floorNumber = floor,
                title = "OVERCLOCKED CORE",
                subtitle = "Severe thermal throttling! • 16 bugs to extract before meltdown",
                primaryTraceColor = Color(0xFFFF6D00),
                secondaryTraceColor = Color(0x66FF3D00),
                floorBaseColor = Color(0xFF241008),
                elevatedPlateauColor = Color(0xFF3D1A0D),
                highDeckColor = Color(0xFF5A2510),
                stairColor = Color(0xFFFF9100),
                stairStripeColor = Color(0xFFFFD600),
                wallColor = Color(0xFF33140A),
                wallCapColor = Color(0xFFFF3D00),
                bugTarget = 16
            )
            else -> FloorTheme(
                floorNumber = floor,
                title = "QUANTUM SINGULARITY",
                subtitle = "WARNING: OutOfMemoryError TITAN incoming • Survive & eliminate 20 bugs",
                primaryTraceColor = Color(0xFF00FF66),
                secondaryTraceColor = Color(0x6600E676),
                floorBaseColor = Color(0xFF060F0A),
                elevatedPlateauColor = Color(0xFF0E2419),
                highDeckColor = Color(0xFF163D2A),
                stairColor = Color(0xFF00E676),
                stairStripeColor = Color(0xFF69F0AE),
                wallColor = Color(0xFF0B1F14),
                wallCapColor = Color(0xFF00FF66),
                bugTarget = 20
            )
        }
    }

    init {
        player.onDashTriggered = { onPlayerDashExecuted(player.posX, player.posY) }
        generateMapCells()
    }

    fun getGroundZ(worldX: Float, worldY: Float): Float = 0f

    // Procedural Perlin Arena Boundary Collision Check (O(1) grid lookup against random irregular borders)
    fun isPointWalkable(px: Float, py: Float): Boolean {
        val step = 100f
        val gridMin = 100f
        val gx = ((px - gridMin + step * 0.5f) / step).toInt()
        val gy = ((py - gridMin + step * 0.5f) / step).toInt()
        if (gx in 0..60 && gy in 0..60) {
            return isCellWalkable[gx][gy]
        }
        return false
    }

    fun isStepWalkable(fromX: Float, fromY: Float, toX: Float, toY: Float): Boolean {
        return isPointWalkable(toX, toY)
    }

    fun isPositionWalkable(x: Float, y: Float, radius: Float = 16f): Boolean {
        if (!isPointWalkable(x, y)) return false
        if (!isPointWalkable(x - radius, y)) return false
        if (!isPointWalkable(x + radius, y)) return false
        if (!isPointWalkable(x, y - radius)) return false
        if (!isPointWalkable(x, y + radius)) return false
        val diag = radius * 0.707f
        if (!isPointWalkable(x - diag, y - diag)) return false
        if (!isPointWalkable(x + diag, y - diag)) return false
        if (!isPointWalkable(x - diag, y + diag)) return false
        if (!isPointWalkable(x + diag, y + diag)) return false
        return true
    }

    // Dynamic Camera State (Rotation, Velocity Lookahead, and Dynamic Zoom)
    private var cameraAngleIndex: Int = 0
    var targetCameraAngleRad: Float = 0f
    var currentCameraAngleRad: Float = 0f
    var smoothCameraX: Float = 3100f
    var smoothCameraY: Float = 3100f
    var smoothZoom: Float = 0.52f * DEFAULT_ZOOM_MULTIPLIER

    // Manual & Dynamic Zoom Control (Z: Zoom In, O: Zoom Out, 0: Reset)
    private val _zoomMultiplier = MutableStateFlow(DEFAULT_ZOOM_MULTIPLIER)
    val zoomMultiplier = _zoomMultiplier.asStateFlow()
    var targetZoomMultiplier: Float = DEFAULT_ZOOM_MULTIPLIER

    fun formatZoom(value: Float): String {
        return ((value * 100).toInt() / 100f).toString()
    }

    fun zoomIn() {
        targetZoomMultiplier = (targetZoomMultiplier * 1.25f).coerceAtMost(100f)
        _triviaFeedback.value = "🔍 ZOOM: ${formatZoom(targetZoomMultiplier)}x"
        soundPlayer.playSfx(SoundEffect.LASER_PEW)
    }

    fun zoomOut() {
        targetZoomMultiplier = (targetZoomMultiplier / 1.25f).coerceAtLeast(0.005f)
        _triviaFeedback.value = "🔍 ZOOM: ${formatZoom(targetZoomMultiplier)}x"
        soundPlayer.playSfx(SoundEffect.DASH_WHOOSH)
    }

    fun resetZoom() {
        targetZoomMultiplier = DEFAULT_ZOOM_MULTIPLIER
        _triviaFeedback.value = "🔍 ZOOM RESET: ${formatZoom(DEFAULT_ZOOM_MULTIPLIER)}x"
        soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
    }

    fun rotateCameraClockwise() {
        cameraAngleIndex = (cameraAngleIndex + 1) % 4
        targetCameraAngleRad += (kotlin.math.PI.toFloat() * 0.5f)
        val deg = cameraAngleIndex * 90
        _triviaFeedback.value = "🎥 CAMERA ROTATED: $deg°"
        soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
    }

    fun rotateCameraCounterClockwise() {
        cameraAngleIndex = (cameraAngleIndex + 3) % 4
        targetCameraAngleRad -= (kotlin.math.PI.toFloat() * 0.5f)
        val deg = cameraAngleIndex * 90
        _triviaFeedback.value = "🎥 CAMERA ROTATED: $deg°"
        soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
    }

    // Mouse Aim Coordinates & Reticle
    var aimWorldX: Float = 1000f
    var aimWorldY: Float = 1000f
    var isMouseAiming: Boolean = false

    fun updateMouseAim(worldX: Float, worldY: Float) {
        aimWorldX = worldX
        aimWorldY = worldY
        isMouseAiming = true
        player.setAimDirection(worldX - player.posX, worldY - player.posY)
    }

    fun clearMouseAim() {
        isMouseAiming = false
        player.isAimOverridden = false
    }

    private var timeAccumulatorMs = 0
    private var powerUpAccumulatorMs = 0
    private var gemRespawnTimerMs = 0
    private var bugRespawnTimerMs = 0

    public override fun onInitialize(kubriko: Kubriko) {
        stateManager.isFocused
            .onEach(stateManager::updateIsRunning)
            .launchIn(scope)
        stateManager.updateIsRunning(true)
        startStartupMode()
    }

    fun selectArchetype(archetype: PlayerArchetype) {
        _selectedArchetype.value = archetype
        player.archetype = archetype
        player.activeWeapon = when (archetype) {
            PlayerArchetype.KOTLIN_BOT -> WeaponType.TWIN_PULSE
            PlayerArchetype.ARCH_DEV -> WeaponType.HEAVY_RAILGUN
            PlayerArchetype.CYBER_CODER -> WeaponType.RAPID_BYTE_BLASTER
        }
        _activeWeapon.value = player.activeWeapon
    }

    fun toggleMute() {
        soundPlayer.toggleMute()
    }

    val isMuted: Boolean get() = soundPlayer.isMuted

    fun setDirectMove(dx: Float, dy: Float) {
        if (_sessionState.value == GameSessionState.ATTRACT && (dx != 0f || dy != 0f)) {
            startBriefing()
            return
        }
        if (_sessionState.value == GameSessionState.BRIEFING) return
        val worldDx: Float
        val worldDy: Float
        if (currentCameraAngleRad != 0f) {
            val cosA = cos(currentCameraAngleRad)
            val sinA = sin(currentCameraAngleRad)
            worldDx = dx * cosA + dy * sinA
            worldDy = -dx * sinA + dy * cosA
        } else {
            worldDx = dx
            worldDy = dy
        }
        player.setDirectMove(worldDx, worldDy)
    }

    fun triggerPlayerDash() {
        if (_sessionState.value != GameSessionState.PLAYING) return
        val dashX = player.posX
        val dashY = player.posY
        if (player.triggerDash()) {
            onPlayerDashExecuted(dashX, dashY)
        }
    }

    fun onPlayerDashExecuted(dashX: Float = player.posX, dashY: Float = player.posY) {
        soundPlayer.playSfx(SoundEffect.DASH_WHOOSH)
        addScreenShake(3.5f)
        spawnDebris(dashX, dashY, 10f, Color(0xFF00E5FF), count = 6, speed = 0.18f, size = 4f)
        triggerWorldShockwave(dashX, dashY, intensity = 0.85f)
        onTriggerCombatImpact?.invoke(0.5f)

        // If Coroutines Turret perk is active, deploy turret at dash start point!
        if (player.hasCoroutinesTurrets) {
            val turret = TurretVoxelActor(dashX, dashY)
            turrets.add(turret)
            runCatching { actorManager.add(turret) }
            addFloatingText(dashX, dashY, "TURRET DEPLOYED!", Color(0xFF76FF03))
        }
    }


    private var lastNoAmmoFeedbackMs: Long = 0L

    fun firePlayerWeapon(explicitDirX: Float? = null, explicitDirY: Float? = null) {
        if (_sessionState.value != GameSessionState.PLAYING) return

        val isSpread = _activePowerUp.value == PowerUpType.SPEED_MAGNET
        val cost = if (isSpread) 3 else player.activeWeapon.ammoCost
        if (_score.value <= 0 || _score.value < cost) {
            val now = timeAccumulatorMs.toLong() + (_remainingTimeSeconds.value * 1000L)
            if (kotlin.math.abs(now - lastNoAmmoFeedbackMs) > 600L || lastNoAmmoFeedbackMs == 0L) {
                lastNoAmmoFeedbackMs = now
                addFloatingText(player.posX, player.posY - 15f, "NO AMMO!", Color(0xFFFF5252), durationMs = 600)
                soundPlayer.playSfx(SoundEffect.DEFLECT)
            }
            return
        }

        if (!player.canShoot()) return

        _score.value = (_score.value - cost).coerceAtLeast(0)

        var aimX = explicitDirX
        var aimY = explicitDirY

        // Smart Target Assist for keyboard & gamepad when no mouse cursor aim is active
        if (aimX == null && aimY == null && !isMouseAiming) {
            val target = findSmartTarget(player.posX, player.posY, player.headingX, player.headingY)
            if (target != null) {
                val dx = target.first - player.posX
                val dy = target.second - player.posY
                val len = sqrt(dx * dx + dy * dy).coerceAtLeast(0.001f)
                aimX = dx / len
                aimY = dy / len
            }
        }

        val newBullets = player.fireWeapon(isSpreadShot = isSpread, overrideDirX = aimX, overrideDirY = aimY)
        if (newBullets.isNotEmpty()) {
            _hasPlayerFiredFirstBullet.value = true
        }
        projectiles.addAll(newBullets)
        runCatching { actorManager.add(newBullets) }

        // Procedural Audio SFX according to weapon
        when (player.activeWeapon) {
            WeaponType.HEAVY_RAILGUN, WeaponType.QUANTUM_SINGULARITY_CANNON -> {
                soundPlayer.playSfx(SoundEffect.RAILGUN_BLAST)
                addScreenShake(if (player.activeWeapon == WeaponType.QUANTUM_SINGULARITY_CANNON) 7f else 4.5f)
            }
            WeaponType.PLASMA_FLAK_CANNON, WeaponType.QUAD_HELIX_DISRUPTOR -> {
                soundPlayer.playSfx(SoundEffect.FLAK_BURST)
                addScreenShake(3.5f)
            }
            WeaponType.NOVA_360_BLASTER -> {
                soundPlayer.playSfx(SoundEffect.FLAK_BURST)
                addScreenShake(6f)
            }
            WeaponType.HYPER_PLASMA_GATLING -> {
                soundPlayer.playSfx(SoundEffect.LASER_PEW)
                addScreenShake(2f)
            }
            else -> {
                soundPlayer.playSfx(SoundEffect.LASER_PEW)
            }
        }
    }

    private fun findSmartTarget(px: Float, py: Float, hx: Float, hy: Float): Pair<Float, Float>? {
        val hlen = sqrt(hx * hx + hy * hy).coerceAtLeast(0.001f)
        val nhx = hx / hlen
        val nhy = hy / hlen

        // Priority 1: Boss if active and within 700 units
        boss?.let { b ->
            if (!b.isDefeated) {
                val d = distance(px, py, b.posX, b.posY)
                if (d < 700f) return Pair(b.posX, b.posY)
            }
        }

        // Priority 2: Memory Leak Bugs
        val memoryLeakBug = bugs.filter { it.isMemoryLeak }.minByOrNull { distance(px, py, it.posX, it.posY) }
        if (memoryLeakBug != null && distance(px, py, memoryLeakBug.posX, memoryLeakBug.posY) < 550f) {
            val dx = memoryLeakBug.posX - px
            val dy = memoryLeakBug.posY - py
            val d = distance(px, py, memoryLeakBug.posX, memoryLeakBug.posY)
            val dot = (nhx * dx + nhy * dy) / d
            if (dot > 0.35f || d < 220f) {
                return Pair(memoryLeakBug.posX, memoryLeakBug.posY)
            }
        }

        // Priority 3: Normal / Swarmer / Phantom Bugs
        val closestBug = bugs.minByOrNull { distance(px, py, it.posX, it.posY) }
        if (closestBug != null && distance(px, py, closestBug.posX, closestBug.posY) < 500f) {
            val dx = closestBug.posX - px
            val dy = closestBug.posY - py
            val d = distance(px, py, closestBug.posX, closestBug.posY)
            val dot = (nhx * dx + nhy * dy) / d
            if (dot > 0.30f || d < 200f) {
                return Pair(closestBug.posX, closestBug.posY)
            }
        }

        // Priority 4: Crates
        val closestCrate = crates.filter { !it.isDestroyed }.minByOrNull { distance(px, py, it.posX, it.posY) }
        if (closestCrate != null && distance(px, py, closestCrate.posX, closestCrate.posY) < 350f) {
            val dx = closestCrate.posX - px
            val dy = closestCrate.posY - py
            val d = distance(px, py, closestCrate.posX, closestCrate.posY)
            val dot = (nhx * dx + nhy * dy) / d
            if (dot > 0.40f) {
                return Pair(closestCrate.posX, closestCrate.posY)
            }
        }

        return null
    }

    var isBriefingPausedFromGame: Boolean = false
        private set

    private val _briefingSlideIndex = MutableStateFlow(0)
    val briefingSlideIndex: StateFlow<Int> = _briefingSlideIndex.asStateFlow()

    fun nextBriefingSlide() {
        if (_briefingSlideIndex.value < 4) {
            _briefingSlideIndex.value++
        } else {
            dismissBriefing()
        }
    }

    fun prevBriefingSlide() {
        if (_briefingSlideIndex.value > 0) {
            _briefingSlideIndex.value--
        }
    }

    fun setBriefingSlide(slide: Int) {
        _briefingSlideIndex.value = slide.coerceIn(0, 4)
    }

    fun startStartupMode() {
        soundPlayer.stopBgm()
        soundPlayer.stopAllAudio()
        soundPlayer.startTitleTheme()
        isBriefingPausedFromGame = false
        isBriefingFromStartupFlow = false
        _isStartupLeaderboardVisible.value = false
        _startupMenuIndex.value = 0
        _sessionState.value = GameSessionState.STARTUP
        _playerHandle.value = ""
        clearArena()
        spawnInitialEntities(isStartup = true)
    }

    fun startAttractMode() {
        soundPlayer.stopBgm()
        soundPlayer.stopAllAudio()
        soundPlayer.startTitleTheme()
        isBriefingPausedFromGame = false
        isBriefingFromStartupFlow = false
        _isStartupLeaderboardVisible.value = false
        _startupMenuIndex.value = 0
        _sessionState.value = GameSessionState.ATTRACT
        _playerHandle.value = ""
        clearArena()
        spawnInitialEntities(isStartup = true)
    }

    fun startNameEntry() {
        soundPlayer.stopTitleTheme()
        _playerHandle.value = ""
        _sessionState.value = GameSessionState.NAME_ENTRY
    }

    fun startCountdown() {
        soundPlayer.stopTitleTheme()
        _sessionState.value = GameSessionState.COUNTDOWN
    }

    fun openStartupBriefing() {
        soundPlayer.stopTitleTheme()
        isBriefingPausedFromGame = false
        isBriefingFromStartupFlow = true
        _briefingSlideIndex.value = 0
        setDirectMove(0f, 0f)
        _sessionState.value = GameSessionState.BRIEFING
    }

    fun startBriefing(isPausedFromPlaying: Boolean = false, isFromStartup: Boolean = false) {
        soundPlayer.stopTitleTheme()
        if (isFromStartup) {
            _playerHandle.value = ""
        }
        isBriefingPausedFromGame = isPausedFromPlaying
        isBriefingFromStartupFlow = isFromStartup || (!isPausedFromPlaying && (_sessionState.value == GameSessionState.STARTUP || isBriefingFromStartupFlow))
        _briefingSlideIndex.value = 0
        setDirectMove(0f, 0f)
        if (isPausedFromPlaying) {
            player.isPaused = true
            player.setDirectMove(0f, 0f)
            bugs.forEach { it.isPaused = true }
            projectiles.forEach { it.isFrozen = true }
            soundPlayer.pauseBgm()
        }
        _sessionState.value = GameSessionState.BRIEFING
    }

    fun dismissBriefing() {
        if (isBriefingPausedFromGame) {
            isBriefingPausedFromGame = false
            _sessionState.value = GameSessionState.PLAYING
            player.isPaused = false
            bugs.forEach { it.isPaused = false }
            projectiles.forEach { it.isFrozen = false }
            soundPlayer.resumeBgm()
        } else if (isBriefingFromStartupFlow) {
            isBriefingFromStartupFlow = false
            startStartupMode()
        } else {
            startNewGame()
        }
    }

    fun startNewGame() {
        isBriefingPausedFromGame = false
        _hasPlayerFiredFirstBullet.value = false
        val seed = computeWorldSeed(playerHandle.value, 1)
        _activeWorldSeed.value = seed
        perlinNoise = PerlinNoise(seed = seed)
        _remainingTimeSeconds.value = 120
        _score.value = 100
        _multiplier.value = 1
        _streakGems.value = 0
        _gemsCollectedTotal.value = 0
        _bugsSquashedTotal.value = 0
        _triviaCorrectCount.value = 0
        _triviaAttemptedCount.value = 0
        _activePowerUp.value = null
        _powerUpRemainingSeconds.value = 0
        _bossHp.value = null
        _bossWarningSiren.value = false
        _bossKernelPanic.value = false
        _currentTriviaQuestion.value = null
        _triviaFeedback.value = null
        _triviaSelectedAnswerIndex.value = null
        _triviaRevealedAnswerIndex.value = null
        _triviaRevealCountdownMs.value = 0
        _triviaPickupCooldownMs.value = 0
        _ultimateMagnetRemainingMs.value = 0
        KotlinQuestionBank.resetSessionQuestions()
        _killstreak.value = 0
        _killstreakBanner.value = null
        killstreakBannerTimerMs = 0
        _unlockedPerks.value = emptySet()
        _perkSelectionOptions.value = null
        hasSpawnedBoss = false
        bossSirenTimerMs = 0
        bossTelegraphMs = 0
        shakeIntensity = 0f

        cameraAngleIndex = 0
        targetCameraAngleRad = 0f
        currentCameraAngleRad = 0f
        smoothCameraX = 3100f
        smoothCameraY = 3100f
        _zoomMultiplier.value = DEFAULT_ZOOM_MULTIPLIER
        targetZoomMultiplier = DEFAULT_ZOOM_MULTIPLIER
        smoothZoom = 0.52f * DEFAULT_ZOOM_MULTIPLIER

        currentFloor.value = 1
        bugsSquashedThisFloor.value = 0
        val floor1Theme = getFloorTheme(1)
        bugsTargetForElevator.value = 15
        isElevatorOnline.value = false
        floorAscensionTitle.value = "FLOOR 1: ${floor1Theme.title}"
        floorAscensionSubtitle.value = floor1Theme.subtitle
        floorAscensionSplashTimerMs.value = 2500

        timeAccumulatorMs = 0
        powerUpAccumulatorMs = 0
        gemRespawnTimerMs = 0
        bugRespawnTimerMs = 0

        clearArena()
        spawnInitialEntities()

        player.isEntranceShieldActive = true
        player.entranceShieldTimerMs = 5000
        player.hasAmmo = {
            val cost = if (_activePowerUp.value == PowerUpType.SPEED_MAGNET) 3 else player.activeWeapon.ammoCost
            _score.value >= cost
        }
        addFloatingText(player.posX, player.posY, "🛡️ ENTRANCE SHIELD (5s)", Color(0xFF00E5FF), durationMs = 2000)

        _sessionState.value = GameSessionState.PLAYING
        soundPlayer.startBgm()
    }

    fun ascendToNextFloor() {
        val nextFloor = currentFloor.value + 1
        currentFloor.value = nextFloor
        bugsSquashedThisFloor.value = 0
        isElevatorOnline.value = false
        elevatorPad?.isActive = false

        val theme = getFloorTheme(nextFloor)
        bugsTargetForElevator.value = theme.bugTarget
        floorAscensionTitle.value = "⚡ SYSTEM OVERCLOCK: TIER UPGRADE! (SECTOR $nextFloor)"
        floorAscensionSubtitle.value = "${theme.title} • ${theme.subtitle}"
        floorAscensionSplashTimerMs.value = 3500

        val bonus = 2500 * _multiplier.value
        addScore(bonus)
        _multiplier.value = (_multiplier.value + 1).coerceAtMost(5)
        soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
        addScreenShake(14f)
        addFloatingText(player.posX, player.posY, "⚡ SYSTEM OVERCLOCK! +$bonus PTS", Color(0xFFFFD600))

        spawnGems(25)
        spawnBugs(16)

        if (nextFloor >= 4 && !hasSpawnedBoss && _remainingTimeSeconds.value <= 60) {
            triggerBossEncounter()
        }
    }

    fun triggerBossEncounter(force: Boolean = false) {
        if (hasSpawnedBoss) return
        if (!force && _remainingTimeSeconds.value > 60) return
        hasSpawnedBoss = true
        val bossX = 3100f
        val bossY = 750f
        val newBoss = BossVoxelActor(bossX, bossY, posZ = 0f, maxHp = 35)
        boss = newBoss
        runCatching { actorManager.add(newBoss) }
        _bossHp.value = Pair(newBoss.hp, newBoss.maxHp)
        _bossWarningSiren.value = true
        bossSirenTimerMs = 5500
        bossTelegraphMs = 2500
        soundPlayer.playSfx(SoundEffect.BOSS_SPAWN_SIREN)
        addScreenShake(12f)
        _triviaFeedback.value = "🚨 TITAN ALERT: OutOfMemoryError DETECTED IN SECTOR! PREPARE DEFENSES!"
        addFloatingText(bossX, bossY, "TITAN ARRIVAL!", Color(0xFFFF1744), durationMs = 2000)
    }

    fun pauseGame() {
        if (_sessionState.value == GameSessionState.PLAYING) {
            _sessionState.value = GameSessionState.PAUSED
            player.isPaused = true
            player.setDirectMove(0f, 0f)
            bugs.forEach { it.isPaused = true }
            projectiles.forEach { it.isFrozen = true }
            soundPlayer.pauseBgm()
        }
    }

    fun resumeGame() {
        if (_sessionState.value == GameSessionState.PAUSED) {
            _sessionState.value = GameSessionState.PLAYING
            player.isPaused = false
            bugs.forEach { it.isPaused = false }
            projectiles.forEach { it.isFrozen = false }
            soundPlayer.resumeBgm()
        }
    }

    fun quitToStartup() {
        clearArena()
        startStartupMode()
    }

    fun pollGamepadInput() {
        val manager = gamepadInputManager ?: return
        val primary = manager.gamepads.firstOrNull { it.isConnected } ?: return

        val isDpadUp = primary.isPressed(GamepadButton.DPAD_UP) || primary.leftStickY < -0.45f
        val isDpadDown = primary.isPressed(GamepadButton.DPAD_DOWN) || primary.leftStickY > 0.45f
        val isDpadLeft = primary.isPressed(GamepadButton.DPAD_LEFT) || primary.leftStickX < -0.45f || primary.isPressed(GamepadButton.LEFT_SHOULDER)
        val isDpadRight = primary.isPressed(GamepadButton.DPAD_RIGHT) || primary.leftStickX > 0.45f || primary.isPressed(GamepadButton.RIGHT_SHOULDER)
        val isRt = primary.rightTrigger > 0.4f || primary.isPressed(GamepadButton.RIGHT_TRIGGER)
        val isSouth = primary.isPressed(GamepadButton.SOUTH)
        val isMenu = primary.isPressed(GamepadButton.START)
        val isBack = primary.isPressed(GamepadButton.EAST) || primary.isPressed(GamepadButton.SELECT)
        val isCodex = primary.isPressed(GamepadButton.WEST)
        val isRanks = primary.isPressed(GamepadButton.NORTH)

        when (_sessionState.value) {
            GameSessionState.STARTUP -> {
                if (!_isStartupLeaderboardVisible.value) {
                    if (isDpadUp && !wasDpadUpPressed) {
                        moveStartupMenuUp()
                        soundPlayer.playSfx(SoundEffect.LASER_PEW)
                    }
                    if (isDpadDown && !wasDpadDownPressed) {
                        moveStartupMenuDown()
                        soundPlayer.playSfx(SoundEffect.LASER_PEW)
                    }
                }
                if (actionCooldownMs <= 0 && ((isRt && !wasRtPressed) || (isSouth && !wasSouthPressed) || (isMenu && !wasMenuPressed))) {
                    actionCooldownMs = 220
                    confirmStartupMenuSelection()
                }
                if (actionCooldownMs <= 0 && isBack && !wasBackPressed) {
                    if (_isStartupLeaderboardVisible.value) {
                        actionCooldownMs = 220
                        closeStartupLeaderboard()
                        soundPlayer.playSfx(SoundEffect.GEM_CHIME)
                    }
                }
                if (actionCooldownMs <= 0 && isCodex && !wasCodexPressed) {
                    actionCooldownMs = 220
                    openStartupBriefing()
                    soundPlayer.playSfx(SoundEffect.GEM_CHIME)
                }
                if (actionCooldownMs <= 0 && isRanks && !wasRanksTogglePressed) {
                    actionCooldownMs = 220
                    toggleStartupLeaderboard()
                    soundPlayer.playSfx(SoundEffect.GEM_CHIME)
                }
            }
            GameSessionState.BRIEFING -> {
                if (isDpadRight && !wasSlideRightPressed) {
                    nextBriefingSlide()
                    soundPlayer.playSfx(SoundEffect.LASER_PEW)
                }
                if (isDpadLeft && !wasSlideLeftPressed) {
                    prevBriefingSlide()
                    soundPlayer.playSfx(SoundEffect.LASER_PEW)
                }
                if (actionCooldownMs <= 0 && ((isRt && !wasRtPressed) || (isSouth && !wasSouthPressed) || (isMenu && !wasMenuPressed) || (isBack && !wasBackPressed))) {
                    actionCooldownMs = 220
                    soundPlayer.playSfx(SoundEffect.TRIVIA_CORRECT)
                    dismissBriefing()
                }
            }
            GameSessionState.PLAYING -> {
                if (actionCooldownMs <= 0 && isMenu && !wasMenuPressed) {
                    actionCooldownMs = 250
                    pauseGame()
                }
            }
            GameSessionState.PAUSED -> {
                if (actionCooldownMs <= 0 && ((isMenu && !wasMenuPressed) || (isRt && !wasRtPressed) || (isSouth && !wasSouthPressed))) {
                    actionCooldownMs = 250
                    resumeGame()
                } else if (actionCooldownMs <= 0 && isBack && !wasBackPressed) {
                    actionCooldownMs = 250
                    quitToStartup()
                }
            }
            GameSessionState.ROUND_OVER -> {
                if (roundOverInputCooldownMs <= 0) {
                    if (actionCooldownMs <= 0 && ((isSouth && !wasSouthPressed) || (isRt && !wasRtPressed))) {
                        actionCooldownMs = 250
                        openStartupLeaderboard()
                    } else if (actionCooldownMs <= 0 && ((isBack && !wasBackPressed) || (isMenu && !wasMenuPressed))) {
                        actionCooldownMs = 250
                        quitToStartup()
                    }
                }
            }
            else -> {}
        }

        wasDpadUpPressed = isDpadUp
        wasDpadDownPressed = isDpadDown
        wasSlideLeftPressed = isDpadLeft
        wasSlideRightPressed = isDpadRight
        wasRtPressed = isRt
        wasSouthPressed = isSouth
        wasMenuPressed = isMenu
        wasBackPressed = isBack
        wasCodexPressed = isCodex
        wasRanksTogglePressed = isRanks
    }

    public override fun onUpdate(deltaTimeInMilliseconds: Int) {
        arenaPulseTime += deltaTimeInMilliseconds * 0.001f
        if (actionCooldownMs > 0) {
            actionCooldownMs -= deltaTimeInMilliseconds
        }
        pollGamepadInput()
        when (_sessionState.value) {
            GameSessionState.STARTUP -> {}
            GameSessionState.NAME_ENTRY -> {}
            GameSessionState.COUNTDOWN -> {}
            GameSessionState.ATTRACT -> {}
            GameSessionState.BRIEFING -> {}
            GameSessionState.PLAYING,
            GameSessionState.TRIVIA_MODAL -> {
                updatePlayingSession(deltaTimeInMilliseconds)
            }
            GameSessionState.PAUSED -> {}
            GameSessionState.ROUND_OVER -> {
                if (roundOverInputCooldownMs > 0) {
                    roundOverInputCooldownMs = (roundOverInputCooldownMs - deltaTimeInMilliseconds).coerceAtLeast(0)
                }
            }
        }
    }

    fun update(deltaTimeInMilliseconds: Int) = onUpdate(deltaTimeInMilliseconds)

    internal fun updatePlayingSession(deltaTimeMs: Int) {
        // Dynamic Camera Angle Interpolation
        val angleDiff = targetCameraAngleRad - currentCameraAngleRad
        if (kotlin.math.abs(angleDiff) > 0.001f) {
            currentCameraAngleRad += angleDiff * (0.008f * deltaTimeMs).coerceIn(0.01f, 0.25f)
        } else {
            currentCameraAngleRad = targetCameraAngleRad
        }
        val twoPi = 2f * kotlin.math.PI.toFloat()
        if (currentCameraAngleRad >= twoPi && targetCameraAngleRad >= twoPi) {
            currentCameraAngleRad -= twoPi
            targetCameraAngleRad -= twoPi
        } else if (currentCameraAngleRad <= -twoPi && targetCameraAngleRad <= -twoPi) {
            currentCameraAngleRad += twoPi
            targetCameraAngleRad += twoPi
        }
        player.cameraAngleRad = currentCameraAngleRad

        // Hit-Stop Micro-Freeze (45ms pause on killing blows/railgun hits; pauses actor updates while keeping rendering smooth)
        if (hitStopTimerMs > 0) {
            hitStopTimerMs = (hitStopTimerMs - deltaTimeMs).coerceAtLeast(0)
            shakeIntensity = (shakeIntensity - deltaTimeMs * 0.08f).coerceAtLeast(0f)
        }

        // Dynamic Crisis Event Scheduling (~every 50s)
        if (_activeCrisisEvent.value == null) {
            crisisSchedulerTimerMs -= deltaTimeMs
            if (crisisSchedulerTimerMs <= 0) {
                crisisSchedulerTimerMs = 50000
                val nextEvent = if (Random.nextBoolean()) CrisisEvent.MEMORY_LEAK_SURGE else CrisisEvent.GRID_OVERCHARGE
                triggerCrisisEvent(nextEvent)
            }
        } else {
            crisisAccumulatorMs += deltaTimeMs
            while (crisisAccumulatorMs >= 1000) {
                crisisAccumulatorMs -= 1000
                val remaining = (_activeCrisisTimerSeconds.value - 1).coerceAtLeast(0)
                _activeCrisisTimerSeconds.value = remaining
                if (remaining <= 0) {
                    _activeCrisisEvent.value = null
                    addFloatingText(player.posX, player.posY, "CRISIS RESOLVED!", Color(0xFF00E5FF))
                }
            }
        }

        // Check player proximity to elevator extraction pad (backward compatibility)
        elevatorPad?.checkPlayerProximity(player.posX, player.posY)

        // 1. Overclock Power Conduits
        for (conduit in overclockConduits) {
            if (conduit.checkActivation(player.posX, player.posY)) {
                activatePowerUp(conduit.powerUpType, durationSeconds = 6)
                soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                addScreenShake(6f)
                spawnDebris(conduit.posX, conduit.posY, 10f, Color(0xFFFF007F), count = 16, speed = 0.4f)
                val buffLabel = when (conduit.powerUpType) {
                    PowerUpType.SPEED_MAGNET -> "HYPER-SPEED"
                    PowerUpType.FREEZE_SHIELD -> "FREEZE-SHIELD"
                    PowerUpType.MEGA_FRENZY_NUKE -> "FRENZY-NUKE"
                    PowerUpType.OVERCHARGE_INVINCIBLE -> "OVERCHARGE"
                }
                addFloatingText(player.posX, player.posY, "⚡ OVERCLOCK: $buffLabel!", Color(0xFFFF007F))
                _triviaFeedback.value = "⚡ OVERCLOCK CONDUIT ENGAGED: $buffLabel (6s)!"
            }
        }

        // 3. Dynamic Laser Sweep Fences
        for (fence in laserFences) {
            if (fence.isLaserActive) {
                val bugsCrossing = bugs.filter { it.hp > 0 && fence.isPointNearBeam(it.posX, it.posY, 20f) }
                bugsCrossing.forEach { bug ->
                    bug.hp = 0
                    _bugsSquashedTotal.value += 1
                    bugsSquashedThisFloor.value += 1

                    bountyBeacons.filter { it.isActive }.forEach { beacon ->
                        if (beacon.recordKill()) {
                            val bountyPts = 5000 * _multiplier.value
                            addScore(bountyPts)
                            _multiplier.value = (_multiplier.value + 1).coerceAtMost(5)
                            soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                            addScreenShake(15f)
                            addFloatingText(player.posX, player.posY, "🎯 BOUNTY CLAIMED! +$bountyPts PTS", Color(0xFFFFD600))
                            _triviaFeedback.value = "🏆 BOUNTY COMPLETE! +$bountyPts PTS • MULTIPLIER UP!"
                        }
                    }

                    addScore(150 * _multiplier.value)
                    _streakGems.value += 1
                    soundPlayer.playSfx(SoundEffect.BUG_POP)
                    addScreenShake(4f)
                    spawnDebris(bug.posX, bug.posY, 12f, Color(0xFFFF1744), count = 12, speed = 0.4f)
                    addFloatingText(bug.posX, bug.posY, "⚡ VAPORIZED!", Color(0xFFFF1744))
                    val gem = GemVoxelActor(bug.posX, bug.posY, pointValue = 100)
                    gems.add(gem)
                    runCatching { actorManager.add(gem) }

                    if (bugsSquashedThisFloor.value >= bugsTargetForElevator.value) {
                        ascendToNextFloor()
                    }
                }
                if (bugsCrossing.isNotEmpty()) {
                    bugs.removeAll(bugsCrossing)
                    runCatching { actorManager.remove(bugsCrossing) }
                }
            }
        }

        // 4. District Bounty Beacons
        for (beacon in bountyBeacons) {
            if (beacon.checkInteraction(player.posX, player.posY)) {
                soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                addScreenShake(8f)
                spawnDebris(beacon.posX, beacon.posY, 14f, Color(0xFFFFD600), count = 20, speed = 0.5f)
                addFloatingText(beacon.posX, beacon.posY, "🎯 BOUNTY: ${beacon.districtName}!", Color(0xFFFFD600))
                _triviaFeedback.value = "🎯 BOUNTY STARTED: PURGE ${beacon.targetKills} BUGS IN 15s!"
                spawnBugs(6)
            }
        }

        // 5. Waypoint Navigation Telemetry (Priority 1: Active Bounty, Priority 2: Titan Boss, Priority 3: Nearest Bug)
        val activeBeacon = bountyBeacons.firstOrNull { it.isActive }
        if (activeBeacon != null) {
            val d = distance(player.posX, player.posY, activeBeacon.posX, activeBeacon.posY)
            activeBountyDistance.value = d
            activeBountyAngleRad.value = calculateScreenAngleTo(activeBeacon.posX, activeBeacon.posY)
            activeBountyRemainingKills.value = (activeBeacon.targetKills - activeBeacon.currentKills).coerceAtLeast(0)
            activeBountyTimeSeconds.value = (activeBeacon.remainingTimeMs / 1000).coerceAtLeast(0)
        } else {
            activeBountyDistance.value = null
            activeBountyAngleRad.value = null
            activeBountyRemainingKills.value = null
            activeBountyTimeSeconds.value = null
        }

        val activeBoss = boss
        if (activeBoss != null && !activeBoss.isDefeated) {
            val d = distance(player.posX, player.posY, activeBoss.posX, activeBoss.posY)
            bossDistance.value = d
            bossAngleRad.value = calculateScreenAngleTo(activeBoss.posX, activeBoss.posY)
        } else {
            bossDistance.value = null
            bossAngleRad.value = null
        }

        val livingBugs = bugs.filter { it.hp > 0 }
        if (livingBugs.isNotEmpty()) {
            val nearest = livingBugs.minByOrNull { distance(player.posX, player.posY, it.posX, it.posY) }
            if (nearest != null) {
                val d = distance(player.posX, player.posY, nearest.posX, nearest.posY)
                nearestBugDistance.value = d
                nearestBugAngleRad.value = calculateScreenAngleTo(nearest.posX, nearest.posY)
            }
        } else {
            nearestBugDistance.value = null
            nearestBugAngleRad.value = null
        }

        // Waypoint to elevator pad, active bounty beacon, or active boss
        if (elevatorPad != null && elevatorPad?.isActive == true) {
            elevatorPad?.let { pad ->
                val d = distance(player.posX, player.posY, pad.posX, pad.posY)
                elevatorDistance.value = d
                elevatorAngleRad.value = calculateScreenAngleTo(pad.posX, pad.posY)
            }
        } else if (activeBeacon != null) {
            elevatorDistance.value = activeBountyDistance.value
            elevatorAngleRad.value = activeBountyAngleRad.value
        } else if (activeBoss != null && !activeBoss.isDefeated) {
            elevatorDistance.value = bossDistance.value
            elevatorAngleRad.value = bossAngleRad.value
        } else {
            elevatorDistance.value = null
            elevatorAngleRad.value = null
        }

        // Decrement floor ascension splash timer
        if (floorAscensionSplashTimerMs.value > 0) {
            floorAscensionSplashTimerMs.value = (floorAscensionSplashTimerMs.value - deltaTimeMs).coerceAtLeast(0)
        }

        // Camera Velocity & Heading Lookahead
        val targetCamX = player.posX + player.headingX * 60f
        val targetCamY = player.posY + player.headingY * 60f
        val camLerp = (0.006f * deltaTimeMs).coerceIn(0.01f, 0.25f)
        smoothCameraX += (targetCamX - smoothCameraX) * camLerp
        smoothCameraY += (targetCamY - smoothCameraY) * camLerp

        // Dynamic Combat Zoom combined with User-Controlled Unbounded Zoom
        val currentZM = _zoomMultiplier.value
        val newZM = currentZM + (targetZoomMultiplier - currentZM) * (0.015f * deltaTimeMs).coerceIn(0.02f, 0.4f)
        _zoomMultiplier.value = newZM

        val combatBaseZoom = when {
            boss?.isKernelPanic == true -> 0.45f
            boss != null && !boss!!.isDefeated -> 0.48f
            player.isDashing || player.isSpeedBoostActive -> 0.47f
            else -> 0.52f
        }
        val targetZoom = combatBaseZoom * newZM
        val zoomLerp = (0.01f * deltaTimeMs).coerceIn(0.02f, 0.3f)
        smoothZoom += (targetZoom - smoothZoom) * zoomLerp

        // 1. Session Timer (120s)
        timeAccumulatorMs += deltaTimeMs
        if (timeAccumulatorMs >= 1000) {
            timeAccumulatorMs -= 1000
            val newTime = _remainingTimeSeconds.value - 1
            _remainingTimeSeconds.value = newTime
            if (newTime <= 0) {
                endRound()
                return
            }
        }

        // Trivia Pickup Cooldown countdown (10s post-answer)
        if (_triviaPickupCooldownMs.value > 0) {
            _triviaPickupCooldownMs.value = (_triviaPickupCooldownMs.value - deltaTimeMs).coerceAtLeast(0)
        }

        // Ultimate Magnet Timer countdown (3s post-ultimate)
        if (_ultimateMagnetRemainingMs.value > 0) {
            _ultimateMagnetRemainingMs.value = (_ultimateMagnetRemainingMs.value - deltaTimeMs).coerceAtLeast(0)
        }

        // Trivia Lockout countdown in real-time
        if (_sessionState.value == GameSessionState.TRIVIA_MODAL && _triviaLockoutRemainingMs.value > 0) {
            _triviaLockoutRemainingMs.value = (_triviaLockoutRemainingMs.value - deltaTimeMs).coerceAtLeast(0)
        }

        // Trivia Answer Reveal & Auto-Dismissal countdown
        if (_sessionState.value == GameSessionState.TRIVIA_MODAL && _triviaRevealCountdownMs.value > 0) {
            val remainingMs = (_triviaRevealCountdownMs.value - deltaTimeMs).coerceAtLeast(0)
            _triviaRevealCountdownMs.value = remainingMs
            if (remainingMs == 0) {
                val question = _currentTriviaQuestion.value
                val selected = _triviaSelectedAnswerIndex.value
                val isCorrect = question != null && selected == question.correctIndex
                if (isCorrect) {
                    val available = VersionPerk.values().filterNot { _unlockedPerks.value.contains(it) }
                    if (available.isNotEmpty()) {
                        val perksToShow = available.shuffled().take(3)
                        _perkSelectionOptions.value = perksToShow
                        _triviaSelectedAnswerIndex.value = null
                        _triviaRevealedAnswerIndex.value = null
                        // Stay in TRIVIA_MODAL to show perk selection
                    } else {
                        // All perks unlocked: bonus score
                        addScore(1000, allowDuringTrivia = true)
                        _triviaFeedback.value = "ALL VERSION UPGRADES MASTERED! +1000 BONUS PTS!"
                        player.isMovementLocked = false
                        _sessionState.value = GameSessionState.PLAYING
                        _currentTriviaQuestion.value = null
                        _perkSelectionOptions.value = null
                        _triviaSelectedAnswerIndex.value = null
                        _triviaRevealedAnswerIndex.value = null
                    }
                } else {
                    player.isMovementLocked = false
                    _sessionState.value = GameSessionState.PLAYING
                    _currentTriviaQuestion.value = null
                    _perkSelectionOptions.value = null
                    _triviaSelectedAnswerIndex.value = null
                    _triviaRevealedAnswerIndex.value = null
                }
            }
        }

        // 2. Screen Shake Decay & Cloud Animation
        cloudAnimTime += deltaTimeMs * 0.0004f
        if (shakeIntensity > 0f) {
            shakeIntensity = (shakeIntensity - deltaTimeMs * 0.08f).coerceAtLeast(0f)
        }

        // 3. Killstreak Banner Decay
        if (killstreakBannerTimerMs > 0) {
            killstreakBannerTimerMs -= deltaTimeMs
            if (killstreakBannerTimerMs <= 0) {
                _killstreakBanner.value = null
            }
        }

        // 4. Update Floating Combat Texts & Debris Particles (zero-allocation in-place iteration)
        synchronized(floatingTexts) {
            var i = 0
            while (i < floatingTexts.size) {
                val ft = floatingTexts[i]
                ft.lifeMs -= deltaTimeMs
                if (ft.lifeMs <= 0) {
                    floatingTexts.removeAt(i)
                } else {
                    ft.worldZ += 0.038f * deltaTimeMs
                    i++
                }
            }
        }

        synchronized(debrisParticles) {
            var i = 0
            while (i < debrisParticles.size) {
                val p = debrisParticles[i]
                p.lifeMs -= deltaTimeMs
                if (p.lifeMs <= 0) {
                    debrisParticles.removeAt(i)
                } else {
                    p.x += p.vx * deltaTimeMs
                    p.y += p.vy * deltaTimeMs
                    p.z += p.vz * deltaTimeMs
                    p.vz -= 0.0009f * deltaTimeMs // Gravity
                    if (p.z < 0f) {
                        p.z = 0f
                        p.vz = -p.vz * 0.45f // Bounce
                        p.vx *= 0.72f
                        p.vy *= 0.72f
                    }
                    i++
                }
            }
        }

        // 5. Dash Cooldown Gauge & Reactive Shader drivers
        _dashCooldownFraction.value = (player.dashCooldownMs.toFloat() / player.maxDashCooldownMs.toFloat()).coerceIn(0f, 1f)
        _activeWeapon.value = player.activeWeapon
        _isFirewallShieldActive.value = player.isFirewallShieldActive
        _firewallRechargeTimerMs.value = player.firewallRechargeTimerMs
        onUpdateShader?.invoke(deltaTimeMs)

        // 6. Boss Warning Siren Timer
        if (bossSirenTimerMs > 0) {
            bossSirenTimerMs -= deltaTimeMs
            if (bossSirenTimerMs <= 0) {
                _bossWarningSiren.value = false
            }
        }

        // 7. Power-Up Duration Timer
        if (_activePowerUp.value != null) {
            powerUpAccumulatorMs += deltaTimeMs
            if (powerUpAccumulatorMs >= 1000) {
                powerUpAccumulatorMs -= 1000
                val remaining = _powerUpRemainingSeconds.value - 1
                _powerUpRemainingSeconds.value = remaining
                if (remaining <= 0) {
                    deactivatePowerUp()
                }
            }
        }

        // 8. Companion Drone Update & Auto-Combat
        drone?.let { d ->
            val droneShots = d.updateOrbitAndCombat(player.posX, player.posY, deltaTimeMs, bugs)
            if (droneShots.isNotEmpty()) {
                projectiles.addAll(droneShots)
                runCatching { actorManager.add(droneShots) }
                soundPlayer.playSfx(SoundEffect.LASER_PEW)
            }

            // Suction gems towards drone (suspended while answering trivia)
            if (_sessionState.value != GameSessionState.TRIVIA_MODAL) {
                gems.forEach { gem ->
                    val dist = distance(d.posX, d.posY, gem.posX, gem.posY)
                    if (dist < d.suctionRadius) {
                        gem.pullTowards(player.posX, player.posY, 0.65f * deltaTimeMs)
                    }
                }
            }
        }

        // 9. Automated Turrets Update
        val expiredTurrets = mutableListOf<TurretVoxelActor>()
        turrets.forEach { t ->
            val turretShots = t.updateAndCombat(deltaTimeMs, bugs)
            if (turretShots.isNotEmpty()) {
                projectiles.addAll(turretShots)
                runCatching { actorManager.add(turretShots) }
                soundPlayer.playSfx(SoundEffect.LASER_PEW)
            }
            if (t.isExpired) {
                expiredTurrets.add(t)
            }
        }
        if (expiredTurrets.isNotEmpty()) {
            turrets.removeAll(expiredTurrets)
            runCatching { actorManager.remove(expiredTurrets) }
        }

        // 9b. Holo-Decoys Update
        val expiredDecoys = mutableListOf<DecoyVoxelActor>()
        decoys.forEach { d ->
            val decoyShots = d.updateAndCombat(deltaTimeMs, bugs.filter { it.hp > 0 })
            if (decoyShots.isNotEmpty()) {
                projectiles.addAll(decoyShots)
                runCatching { actorManager.add(decoyShots) }
                soundPlayer.playSfx(SoundEffect.LASER_PEW)
            }
            if (d.isExpired) {
                expiredDecoys.add(d)
            }
        }
        if (expiredDecoys.isNotEmpty()) {
            decoys.removeAll(expiredDecoys)
            runCatching { actorManager.remove(expiredDecoys) }
        }

        // 10. Boss Wave Trigger at remainingTime <= 60s
        if (!hasSpawnedBoss && _remainingTimeSeconds.value <= 60) {
            triggerBossEncounter()
        }

        // 11. Update Boss AI & Phase 2 Kernel Panic Mode
        if (bossTelegraphMs > 0) {
            bossTelegraphMs -= deltaTimeMs
        } else if (hitStopTimerMs <= 0) {
            boss?.let { b ->
                if (!b.isDefeated) {
                    val bossProjectiles = b.updateTowards(player.posX, player.posY, deltaTimeMs)
                    if (bossProjectiles.isNotEmpty()) {
                        projectiles.addAll(bossProjectiles)
                        runCatching { actorManager.add(bossProjectiles) }
                    }

                    // Phase 2 Minion Swarm Trigger
                    if (b.isEnraged && !b.hasTriggeredPhase2Minions) {
                        b.hasTriggeredPhase2Minions = true
                        _triviaFeedback.value = "⚡ TITAN ENRAGED! Crimson Phase & Minion Swarm!"
                        soundPlayer.playSfx(SoundEffect.BOSS_SPAWN_SIREN)
                        addScreenShake(10f)
                        for (i in 0 until 4) {
                            spawnSingleBug(type = BugType.MEMORY_LEAK)
                        }
                    }

                    // Phase 2 "Kernel Panic" Trigger (HP <= 40%)
                    if (b.isKernelPanic && !b.hasTriggeredKernelPanic) {
                        b.hasTriggeredKernelPanic = true
                        _bossKernelPanic.value = true
                        soundPlayer.playSfx(SoundEffect.KERNEL_PANIC)
                        addScreenShake(18f)
                        _triviaFeedback.value = "🚨 KERNEL PANIC DETECTED! TITAN ENTERING 5-LASER SWEEP OVERDRIVE! 🚨"
                        addFloatingText(b.posX, b.posY, "KERNEL PANIC OVERDRIVE!", Color(0xFFFF1744), durationMs = 1600)
                        spawnDebris(b.posX, b.posY, 40f, Color(0xFFFF1744), count = 24, speed = 0.45f)
                        triggerWorldShockwave(b.posX, b.posY, intensity = 1.0f)
                        onTriggerGlitch?.invoke(850, 1.0f)
                        onTriggerCrimsonAlert?.invoke(1200, 1.0f)
                        onTriggerCombatImpact?.invoke(1.0f)
                    }

                    // Boss vs Player contact (with i-frames & knockback)
                    if (!player.isInvulnerable && distance(player.posX, player.posY, b.posX, b.posY) < player.collisionRadius + b.collisionRadius) {
                        val kx = player.posX - b.posX
                        val ky = player.posY - b.posY
                        val klen = sqrt(kx * kx + ky * ky).coerceAtLeast(0.001f)
                        onPlayerHit(kx / klen, ky / klen, isBossHit = true)
                    }
                }
            }
        }

        // 12. Environmental Collisions (Server Racks, Trees, Crates, Relay Towers, Barricades)
        val minBugDist = 70f
        serverRacks.forEach { rack ->
            player.pushOutOf(rack.posX, rack.posY, player.collisionRadius + rack.collisionRadius)
            for (i in bugs.indices) {
                val bug = bugs[i]
                if (kotlin.math.abs(bug.posX - rack.posX) < minBugDist && kotlin.math.abs(bug.posY - rack.posY) < minBugDist) {
                    bug.pushOutOf(rack.posX, rack.posY, bug.collisionRadius + rack.collisionRadius)
                }
            }
        }

        trees.forEach { tree ->
            player.pushOutOf(tree.posX, tree.posY, player.collisionRadius + tree.collisionRadius)
            for (i in bugs.indices) {
                val bug = bugs[i]
                if (kotlin.math.abs(bug.posX - tree.posX) < minBugDist && kotlin.math.abs(bug.posY - tree.posY) < minBugDist) {
                    bug.pushOutOf(tree.posX, tree.posY, bug.collisionRadius + tree.collisionRadius)
                }
            }
        }

        crates.forEach { crate ->
            if (!crate.isDestroyed) {
                player.pushOutOf(crate.posX, crate.posY, player.collisionRadius + crate.collisionRadius)
                for (i in bugs.indices) {
                    val bug = bugs[i]
                    if (kotlin.math.abs(bug.posX - crate.posX) < minBugDist && kotlin.math.abs(bug.posY - crate.posY) < minBugDist) {
                        bug.pushOutOf(crate.posX, crate.posY, bug.collisionRadius + crate.collisionRadius)
                    }
                }
            }
        }

        dataRelayTowers.forEach { tower ->
            player.pushOutOf(tower.posX, tower.posY, player.collisionRadius + tower.collisionRadius)
            for (i in bugs.indices) {
                val bug = bugs[i]
                if (kotlin.math.abs(bug.posX - tower.posX) < minBugDist && kotlin.math.abs(bug.posY - tower.posY) < minBugDist) {
                    bug.pushOutOf(tower.posX, tower.posY, bug.collisionRadius + tower.collisionRadius)
                }
            }
        }

        techBarricades.forEach { barricade ->
            player.pushOutOf(barricade.posX, barricade.posY, player.collisionRadius + barricade.collisionRadius)
            for (i in bugs.indices) {
                val bug = bugs[i]
                if (kotlin.math.abs(bug.posX - barricade.posX) < minBugDist && kotlin.math.abs(bug.posY - barricade.posY) < minBugDist) {
                    bug.pushOutOf(barricade.posX, barricade.posY, bug.collisionRadius + barricade.collisionRadius)
                }
            }
        }

        explosiveBarrels.forEach { barrel ->
            if (!barrel.isDestroyed) {
                player.pushOutOf(barrel.posX, barrel.posY, player.collisionRadius + barrel.collisionRadius)
                for (i in bugs.indices) {
                    val bug = bugs[i]
                    if (kotlin.math.abs(bug.posX - barrel.posX) < minBugDist && kotlin.math.abs(bug.posY - barrel.posY) < minBugDist) {
                        bug.pushOutOf(barrel.posX, barrel.posY, bug.collisionRadius + barrel.collisionRadius)
                    }
                }
            }
        }

        bountyBeacons.forEach { beacon ->
            player.pushOutOf(beacon.posX, beacon.posY, player.collisionRadius + beacon.collisionRadius)
            for (i in bugs.indices) {
                val bug = bugs[i]
                if (kotlin.math.abs(bug.posX - beacon.posX) < minBugDist && kotlin.math.abs(bug.posY - beacon.posY) < minBugDist) {
                    bug.pushOutOf(beacon.posX, beacon.posY, bug.collisionRadius + beacon.collisionRadius)
                }
            }
        }

        // 13. Bug Swarm AI Update: Only red bugs (BugType.NORMAL) and only bugs currently in view steer toward player
        updateBugSwarmAI(deltaTimeMs)

        // 14. Progressive Wave Escalation & High-Density Bug Spawning (Scaled for 61x61 Arena)
        bugRespawnTimerMs += deltaTimeMs
        val isLateWave = _remainingTimeSeconds.value <= 60
        val maxBugs = if (isLateWave) 180 else 130
        val respawnInterval = if (isLateWave) 380 else 600

        if (bugRespawnTimerMs >= respawnInterval && bugs.size < maxBugs) {
            bugRespawnTimerMs = 0
            val spawnBatch = if (isLateWave) 5 else 4
            for (i in 0 until spawnBatch) {
                val spawnType = selectProgressiveBugType()
                spawnSingleBug(type = spawnType)
                if (spawnType == BugType.SWARMER) {
                    repeat(5) { spawnSingleBug(type = BugType.SWARMER) }
                } else if (spawnType == BugType.NORMAL) {
                    repeat(2) { spawnSingleBug(type = BugType.NORMAL) }
                }
            }
        }

        // 14. Gem Respawns & Magnet (Scaled ammo/scoring opportunities)
        gemRespawnTimerMs += deltaTimeMs
        if (gemRespawnTimerMs >= 2200 && gems.size < 80) {
            gemRespawnTimerMs = 0
            spawnGems(10)
        }
        val isAnsweringTrivia = _sessionState.value == GameSessionState.TRIVIA_MODAL || _currentTriviaQuestion.value != null
        val isMagnetActive = (_activePowerUp.value == PowerUpType.SPEED_MAGNET || _ultimateMagnetRemainingMs.value > 0) && !isAnsweringTrivia
        if (isMagnetActive) {
            val magnetRadius = 380f
            gems.forEach { gem ->
                val dist = distance(player.posX, player.posY, gem.posX, gem.posY)
                if (dist < magnetRadius) {
                    gem.pullTowards(player.posX, player.posY, 0.55f * deltaTimeMs)
                }
            }
            triviaShards.forEach { shard ->
                val dist = distance(player.posX, player.posY, shard.posX, shard.posY)
                if (dist < magnetRadius) {
                    shard.pullTowards(player.posX, player.posY, 0.55f * deltaTimeMs)
                }
            }
        }

        // 15. Gem Pickups (suspended while answering trivia)
        if (!isAnsweringTrivia) {
            val pickupRadius = 38f
            val collectedGems = mutableListOf<GemVoxelActor>()
            gems.forEach { gem ->
                if (distance(player.posX, player.posY, gem.posX, gem.posY) < pickupRadius) {
                    collectedGems.add(gem)
                    onGemCollected(gem)
                }
            }
            if (collectedGems.isNotEmpty()) {
                gems.removeAll(collectedGems)
                runCatching { actorManager.remove(collectedGems) }
            }
        }

        // 16. Trivia Shard Pickups (Triggers Question Modal, locked out while answering or during 10s cooldown!)
        if (!isAnsweringTrivia && _triviaPickupCooldownMs.value <= 0) {
            val collectedShards = mutableListOf<TriviaShardVoxelActor>()
            for (shard in triviaShards) {
                if (!shard.isCollected && distance(player.posX, player.posY, shard.posX, shard.posY) < 38f) {
                    shard.isCollected = true
                    collectedShards.add(shard)
                    triggerShardTrivia(shard.tier)
                    break // Prevent picking multiple questions in the same frame
                }
            }
            if (collectedShards.isNotEmpty()) {
                triviaShards.removeAll(collectedShards)
                runCatching { actorManager.remove(collectedShards) }
            }
        }

        // 16b. Gun Drop Pickups (Immediately equips weapon archetype!)
        if (!isAnsweringTrivia) {
            val collectedDrops = mutableListOf<GunDropVoxelActor>()
            gunDrops.forEach { drop ->
                if (!drop.isCollected && distance(player.posX, player.posY, drop.posX, drop.posY) < (player.collisionRadius + drop.collisionRadius)) {
                    drop.isCollected = true
                    collectedDrops.add(drop)
                    player.activeWeapon = drop.weaponType
                    _activeWeapon.value = drop.weaponType
                    if (_isWeaponEvolved.value) {
                        evolveActiveWeapon()
                    }
                    soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                    addScreenShake(3.5f)
                    addFloatingText(drop.posX, drop.posY, "+ ${drop.weaponType.displayName.uppercase()} EQUIPPED!", Color(0xFF00E5FF), durationMs = 1500)
                    _triviaFeedback.value = "🔫 WEAPON EQUIPPED: ${drop.weaponType.displayName}!"
                }
            }
            if (collectedDrops.isNotEmpty()) {
                gunDrops.removeAll(collectedDrops)
                runCatching { actorManager.remove(collectedDrops) }
            }
        }

        // 17. Bug vs Player Collisions
        bugs.forEach { bug ->
            val dist = distance(player.posX, player.posY, bug.posX, bug.posY)
            val minDist = player.collisionRadius + bug.collisionRadius
            if (dist < minDist) {
                player.pushOutOf(bug.posX, bug.posY, minDist)
                bug.pushOutOf(player.posX, player.posY, minDist)
                if (!player.isInvulnerable && !player.isStunned && _activePowerUp.value != PowerUpType.FREEZE_SHIELD && !bug.isFrozen) {
                    val kx = player.posX - bug.posX
                    val ky = player.posY - bug.posY
                    val klen = sqrt(kx * kx + ky * ky).coerceAtLeast(0.001f)
                    onPlayerHit(kx / klen, ky / klen, isBossHit = false)
                }
            }
        }

        // 18. Projectile Collisions (Bullets vs Bugs, Crates, Boss, Racks & Trees)
        val bulletsToRemove = mutableListOf<ProjectileVoxelActor>()
        val bugsToKill = mutableListOf<BugHazardActor>()
        val cratesToDestroy = mutableListOf<CrateVoxelActor>()

        projectiles.forEach { bullet ->
            if (bullet.isDestroyed) {
                bulletsToRemove.add(bullet)
                return@forEach
            }

            // Despawn off-screen player bullets
            if (bullet.isPlayerProjectile && !isInView(bullet.posX, bullet.posY, margin = 160f)) {
                bullet.isDestroyed = true
                bulletsToRemove.add(bullet)
                return@forEach
            }

            // Bullet vs Server Racks & Trees
            for (rack in serverRacks) {
                if (distance(bullet.posX, bullet.posY, rack.posX, rack.posY) < rack.collisionRadius + 8f) {
                    bullet.isDestroyed = true
                    bulletsToRemove.add(bullet)
                    spawnDebris(bullet.posX, bullet.posY, 12f, Color(0xFF37474F), count = 3, size = 3f)
                    return@forEach
                }
            }
            for (tree in trees) {
                if (distance(bullet.posX, bullet.posY, tree.posX, tree.posY) < tree.collisionRadius + 8f) {
                    bullet.isDestroyed = true
                    bulletsToRemove.add(bullet)
                    spawnDebris(bullet.posX, bullet.posY, 12f, Color(0xFF00E676), count = 3, size = 3f)
                    return@forEach
                }
            }
            for (tower in dataRelayTowers) {
                if (distance(bullet.posX, bullet.posY, tower.posX, tower.posY) < tower.collisionRadius + 8f) {
                    bullet.isDestroyed = true
                    bulletsToRemove.add(bullet)
                    spawnDebris(bullet.posX, bullet.posY, 12f, Color(0xFF00E5FF), count = 3, size = 3f)
                    return@forEach
                }
            }
            for (barricade in techBarricades) {
                if (distance(bullet.posX, bullet.posY, barricade.posX, barricade.posY) < barricade.collisionRadius + 8f) {
                    bullet.isDestroyed = true
                    bulletsToRemove.add(bullet)
                    spawnDebris(bullet.posX, bullet.posY, 10f, Color(0xFFFFD600), count = 3, size = 3f)
                    return@forEach
                }
            }

            if (bullet.isPlayerProjectile) {
                // Bullet vs Explosive Barrel
                for (barrel in explosiveBarrels) {
                    if (!barrel.isDestroyed && distance(bullet.posX, bullet.posY, barrel.posX, barrel.posY) < barrel.collisionRadius + 10f) {
                        bullet.isDestroyed = true
                        bulletsToRemove.add(bullet)
                        if (barrel.takeDamage(1)) {
                            detonateBarrel(barrel)
                        } else {
                            soundPlayer.playSfx(SoundEffect.DEFLECT)
                            addScreenShake(3f)
                            spawnDebris(barrel.posX, barrel.posY, 8f, Color(0xFFFFD600), count = 6, speed = 0.3f)
                        }
                        return@forEach
                    }
                }

                // Bullet vs Bounty Beacon
                for (beacon in bountyBeacons) {
                    if (beacon.isReadyToTrigger && distance(bullet.posX, bullet.posY, beacon.posX, beacon.posY) < beacon.collisionRadius + 12f) {
                        bullet.isDestroyed = true
                        bulletsToRemove.add(bullet)
                        beacon.startBounty()
                        soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                        addScreenShake(8f)
                        spawnDebris(beacon.posX, beacon.posY, 14f, Color(0xFFFFD600), count = 20, speed = 0.5f)
                        addFloatingText(beacon.posX, beacon.posY, "🎯 BOUNTY: ${beacon.districtName}!", Color(0xFFFFD600))
                        _triviaFeedback.value = "🎯 BOUNTY STARTED: PURGE ${beacon.targetKills} BUGS IN 15s!"
                        spawnBugs(6)
                        return@forEach
                    }
                }

                // Bullet vs Destructible Crate
                for (crate in crates) {
                    if (!crate.isDestroyed && isCrateInView(crate) && distance(bullet.posX, bullet.posY, crate.posX, crate.posY) < crate.collisionRadius + 10f) {
                        bullet.isDestroyed = true
                        bulletsToRemove.add(bullet)

                        val dist = distance(bullet.originX, bullet.originY, crate.posX, crate.posY)
                        val calcDmg = calculateRangeDamage(bullet.damage, dist, bullet.damage >= 2)
                        val destroyed = crate.takeDamage(calcDmg.damage)

                        if (destroyed) {
                            cratesToDestroy.add(crate)
                            spawnDebris(crate.posX, crate.posY, 14f, Color(0xFFFFB300), count = 12, speed = 0.3f)
                            addScreenShake(if (calcDmg.isBoosted) 3.5f else 2f)

                            val shatterText = if (calcDmg.isBoosted) "-${calcDmg.damage} HP BOOST!" else "-${calcDmg.damage} HP"
                            addFloatingText(crate.posX, crate.posY, shatterText, if (calcDmg.isBoosted) Color(0xFFFFD600) else Color(0xFFFFB300))

                            // Drop Trivia Shard or Gems
                            if (crate.containsTriviaShard) {
                                val shardTier = Random.nextInt(1, 4)
                                val shard = TriviaShardVoxelActor(crate.posX, crate.posY, tier = shardTier)
                                triviaShards.add(shard)
                                runCatching { actorManager.add(shard) }
                                _triviaFeedback.value = "📦 CRATE HACKED! Kotlin Byte Shard Dropped!"
                                addFloatingText(crate.posX, crate.posY - 12f, "BYTE SHARD!", Color(0xFF00E5FF))
                            } else {
                                for (i in 0 until 3) {
                                    val offsetDist = 20f + i * 10f
                                    val gem = GemVoxelActor(crate.posX + offsetDist, crate.posY + offsetDist, pointValue = 120)
                                    gems.add(gem)
                                    runCatching { actorManager.add(gem) }
                                }
                            }
                            // 50% chance to drop random weapon
                            if (Random.nextFloat() < 0.50f) {
                                spawnRandomGunDrop(crate.posX, crate.posY)
                            }
                        } else {
                            soundPlayer.playSfx(SoundEffect.DEFLECT)
                            addScreenShake(1.5f)
                            spawnDebris(crate.posX, crate.posY, 10f, Color(0xFF8D6E63), count = 6, speed = 0.25f, size = 3f)
                            addFloatingText(crate.posX, crate.posY, "-${calcDmg.damage} HP", Color(0xFFFFB300))
                        }
                        return@forEach
                    }
                }

                // Bullet vs Bug
                for (bug in bugs) {
                    if (bug.hp > 0 && isBugInView(bug) && distance(bullet.posX, bullet.posY, bug.posX, bug.posY) < bug.collisionRadius + 16f) {
                        bullet.isDestroyed = true
                        bulletsToRemove.add(bullet)

                        val dist = distance(bullet.originX, bullet.originY, bug.posX, bug.posY)
                        val calcDmg = calculateRangeDamage(bullet.damage, dist, bullet.damage >= 2)
                        val appliedDamage = if (bullet.damage == 1) 1 else calcDmg.damage

                        val damageResult = bug.takeDamage(
                            amount = appliedDamage,
                            bulletDirX = bullet.dirX,
                            bulletDirY = bullet.dirY,
                            isHeavyRailgun = bullet.damage >= 2
                        )

                        when (damageResult) {
                            DamageResult.DEFLECTED -> {
                                soundPlayer.playSfx(SoundEffect.DEFLECT)
                                addScreenShake(2f)
                                addFloatingText(bug.posX, bug.posY, "DEFLECTED!", Color(0xFF00E5FF))
                                spawnDebris(bullet.posX, bullet.posY, 12f, Color(0xFF00E5FF), count = 5, size = 4f)
                            }
                            DamageResult.KILLED -> {
                                bugsToKill.add(bug)
                                _bugsSquashedTotal.value += 1
                                bugsSquashedThisFloor.value += 1
                                chargeUltimate(0.02f)
                                triggerHitStop(45)

                                bountyBeacons.filter { it.isActive }.forEach { beacon ->
                                    if (beacon.recordKill()) {
                                        val bountyPts = 5000 * _multiplier.value
                                        addScore(bountyPts)
                                        _multiplier.value = (_multiplier.value + 1).coerceAtMost(5)
                                        soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                                        addScreenShake(15f)
                                        addFloatingText(player.posX, player.posY, "🎯 BOUNTY CLAIMED! +$bountyPts PTS", Color(0xFFFFD600))
                                        _triviaFeedback.value = "🏆 BOUNTY COMPLETE! +$bountyPts PTS • MULTIPLIER UP!"
                                    }
                                }

                                if (bugsSquashedThisFloor.value >= bugsTargetForElevator.value) {
                                    ascendToNextFloor()
                                }
                                val points = when (bug.bugType) {
                                    BugType.DEADLOCK -> 350
                                    BugType.MEMORY_LEAK -> 250
                                    BugType.PHANTOM -> 220
                                    BugType.SWARMER -> 100
                                    BugType.NORMAL -> 150
                                }
                                addScore(points * _multiplier.value)
                                _streakGems.value += 1

                                soundPlayer.playSfx(SoundEffect.BUG_POP)
                                addScreenShake(if (calcDmg.isBoosted) 4.5f else 3f)

                                // Voxel Shatter Debris burst matching bug type color
                                val bugColor = when (bug.bugType) {
                                    BugType.MEMORY_LEAK -> Color(0xFF00E676)
                                    BugType.DEADLOCK -> Color(0xFF00E5FF)
                                    BugType.PHANTOM -> Color(0xFFB388FF)
                                    BugType.SWARMER -> Color(0xFFFFD600)
                                    BugType.NORMAL -> Color(0xFFFF1744)
                                }
                                spawnDebris(bug.posX, bug.posY, 12f, bugColor, count = 12, speed = 0.28f)
                                addFloatingText(bug.posX, bug.posY, "+${points * _multiplier.value} PTS", Color(0xFF00E676))
                                if (calcDmg.isBoosted && bullet.damage >= 2) {
                                    val boostText = if (appliedDamage >= 3) "-$appliedDamage CRIT BOOST!" else "-$appliedDamage HP BOOST!"
                                    addFloatingText(bug.posX, bug.posY - 15f, boostText, Color(0xFFFFD600))
                                }

                                // Shockwave on elite bug kills or supercharge attacks
                                if (bug.isMemoryLeak || bug.isDeadlock || bug.isPhantom) {
                                    triggerWorldShockwave(bug.posX, bug.posY, intensity = 0.65f)
                                    onTriggerCombatImpact?.invoke(0.7f)
                                } else if (bullet.isSuperCharge || bullet.damage >= 2) {
                                    triggerWorldShockwave(bug.posX, bug.posY, intensity = 0.8f)
                                    onTriggerCombatImpact?.invoke(0.6f)
                                } else {
                                    onTriggerCombatImpact?.invoke(0.3f)
                                }

                                // Killstreak progression
                                registerKill()

                                // Drops
                                if (bug.isMemoryLeak && Random.nextFloat() < 0.65f) {
                                    val shard = TriviaShardVoxelActor(bug.posX, bug.posY, tier = Random.nextInt(2, 4))
                                    triviaShards.add(shard)
                                    runCatching { actorManager.add(shard) }
                                    _triviaFeedback.value = "💾 MEMORY LEAK ELIMINATED! Byte Shard Dropped!"
                                    addFloatingText(bug.posX, bug.posY, "BYTE SHARD!", Color(0xFF00E5FF))
                                } else if (Random.nextBoolean()) {
                                    val dropGem = GemVoxelActor(bug.posX, bug.posY, pointValue = 150)
                                    gems.add(dropGem)
                                    runCatching { actorManager.add(dropGem) }
                                }

                                // Gun drops: 10% on red bugs, 30% on tiny colored bugs
                                val gunDropChance = if (bug.bugType == BugType.NORMAL) 0.10f else 0.30f
                                if (Random.nextFloat() < gunDropChance) {
                                    spawnRandomGunDrop(bug.posX, bug.posY)
                                }
                            }
                            DamageResult.HIT -> {
                                soundPlayer.playSfx(SoundEffect.PLAYER_HIT)
                                addScreenShake(if (calcDmg.isBoosted) 2.5f else 1.5f)
                                if (bullet.damage >= 2) {
                                    triggerHitStop(45)
                                }
                                spawnDebris(bullet.posX, bullet.posY, 12f, Color.White, count = 4, size = 3f)
                                if (calcDmg.isBoosted && bullet.damage >= 2) {
                                    val boostText = if (appliedDamage >= 3) "-$appliedDamage CRIT BOOST!" else "-$appliedDamage HP BOOST!"
                                    addFloatingText(bug.posX, bug.posY, boostText, Color(0xFFFFD600))
                                } else {
                                    addFloatingText(bug.posX, bug.posY, "-$appliedDamage HP", Color(0xFFFFD54F))
                                }
                            }
                        }
                        return@forEach
                    }
                }

                // Bullet vs Boss
                boss?.let { b ->
                    if (!bullet.isDestroyed && !b.isDefeated && isBossInView(b) && distance(bullet.posX, bullet.posY, b.posX, b.posY) < b.collisionRadius + 14f) {
                        bullet.isDestroyed = true
                        bulletsToRemove.add(bullet)
                        val dist = distance(bullet.originX, bullet.originY, b.posX, b.posY)
                        val calcDmg = calculateRangeDamage(bullet.damage, dist, bullet.damage >= 2)
                        val dead = b.takeDamage(calcDmg.damage)
                        _bossHp.value = Pair(b.hp.coerceAtLeast(0), b.maxHp)
                        addScore(100 * _multiplier.value)
                        addScreenShake(if (calcDmg.isBoosted) 4f else 3f)
                        if (dead || bullet.damage >= 2) {
                            triggerHitStop(45)
                        }
                        spawnDebris(bullet.posX, bullet.posY, 25f, Color(0xFFFF5252), count = 6, size = 4f)
                        val critText = if (calcDmg.isBoosted) "-${calcDmg.damage} CRIT BOOST!" else "-${calcDmg.damage} CRIT!"
                        addFloatingText(b.posX, b.posY, critText, Color(0xFFFFD600))

                        if (dead) {
                            addScore(6000 * _multiplier.value)
                            _bossHp.value = null
                            _bossKernelPanic.value = false
                            soundPlayer.playSfx(SoundEffect.TRIVIA_CORRECT)
                            addScreenShake(24f)
                            spawnDebris(b.posX, b.posY, 30f, Color(0xFFFF1744), count = 40, speed = 0.5f, size = 8f)
                            addFloatingText(b.posX, b.posY, "TITAN SLAIN! +6000 PTS!", Color(0xFFFFD600), durationMs = 2000)
                            _triviaFeedback.value = "🏆 OutOfMemory TITAN DEFEATED! +6000 PTS!"
                            triggerWorldShockwave(b.posX, b.posY, intensity = 1.0f)
                            onTriggerCombatImpact?.invoke(1.0f)
                            runCatching { actorManager.remove(b) }
                            boss = null
                            // Spawn victory gems ring
                            for (i in 0 until 14) {
                                val angle = i * (6.28318f / 14f)
                                val gx = (b.posX + cos(angle) * 130f).coerceIn(120f, 6080f)
                                val gy = (b.posY + sin(angle) * 130f).coerceIn(120f, 6080f)
                                val vicGem = GemVoxelActor(gx, gy, pointValue = 300)
                                gems.add(vicGem)
                                runCatching { actorManager.add(vicGem) }
                            }
                        }
                        return@forEach
                    }
                }
            } else {
                // Enemy Bullet vs Player (Invulnerable while dashing or in i-frames!)
                if (!player.isInvulnerable && distance(bullet.posX, bullet.posY, player.posX, player.posY) < player.collisionRadius + 8f) {
                    bullet.isDestroyed = true
                    bulletsToRemove.add(bullet)
                    onPlayerHit(bullet.dirX, bullet.dirY, isBossHit = false)
                }
            }
        }

        if (bulletsToRemove.isNotEmpty()) {
            projectiles.removeAll(bulletsToRemove)
            runCatching { actorManager.remove(bulletsToRemove) }
        }
        if (bugsToKill.isNotEmpty()) {
            bugs.removeAll(bugsToKill)
            runCatching { actorManager.remove(bugsToKill) }
        }
        if (cratesToDestroy.isNotEmpty()) {
            crates.removeAll(cratesToDestroy)
            runCatching { actorManager.remove(cratesToDestroy) }
        }
    }

    private fun selectProgressiveBugType(): BugType {
        val remaining = _remainingTimeSeconds.value
        return when {
            remaining > 90 -> {
                // 0-30s: Normal bugs + Swarmers
                if (Random.nextFloat() < 0.45f) BugType.SWARMER else BugType.NORMAL
            }
            remaining > 60 -> {
                // 30-60s: Phantoms + Armored Deadlocks + Memory Leaks + Swarmers
                val roll = Random.nextFloat()
                when {
                    roll < 0.35f -> BugType.SWARMER
                    roll < 0.55f -> BugType.NORMAL
                    roll < 0.70f -> BugType.DEADLOCK
                    roll < 0.85f -> BugType.MEMORY_LEAK
                    else -> BugType.PHANTOM
                }
            }
            else -> {
                // 60s+: High swarmer density alongside all variants
                val roll = Random.nextFloat()
                if (roll < 0.40f) BugType.SWARMER else BugType.values().random()
            }
        }
    }

    private fun registerKill() {
        val streak = _killstreak.value + 1
        _killstreak.value = streak

        when (streak) {
            5 -> {
                _killstreakBanner.value = "🔥 DOUBLE COMMIT! (5 STREAK)"
                killstreakBannerTimerMs = 2400
                soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                addScreenShake(4f)
            }
            10 -> {
                _killstreakBanner.value = "⚡ TRIPLE THREAD! (10 STREAK)"
                killstreakBannerTimerMs = 2400
                soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                addScreenShake(6f)
            }
            15 -> {
                _killstreakBanner.value = "🚀 COMPILATION SPREE! (15 STREAK)"
                killstreakBannerTimerMs = 2600
                soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                addScreenShake(8f)
            }
            20 -> {
                _killstreakBanner.value = "👑 GODLIKE REFACTOR! (20 STREAK)"
                killstreakBannerTimerMs = 3000
                soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                addScreenShake(12f)
            }
        }
    }

    fun onGemCollected(gem: GemVoxelActor) {
        if (_sessionState.value == GameSessionState.TRIVIA_MODAL) return
        soundPlayer.playSfx(SoundEffect.GEM_CHIME)
        val currentMult = _multiplier.value
        val pointAward = 50 * currentMult
        addScore(pointAward)
        _gemsCollectedTotal.value += 1

        val currentStreak = _streakGems.value + 1
        _streakGems.value = currentStreak

        if (currentStreak >= 30) _multiplier.value = 5
        else if (currentStreak >= 20) _multiplier.value = 4
        else if (currentStreak >= 10) _multiplier.value = 3
        else if (currentStreak >= 5) _multiplier.value = 2

        addFloatingText(gem.posX, gem.posY, "+$pointAward PTS", Color(0xFF00E5FF))
        spawnDebris(gem.posX, gem.posY, 8f, Color(0xFF00E5FF), count = 4, size = 3f)
        chargeUltimate(0.015f)
    }

    fun killBug(bug: BugHazardActor, isAoEOrLaser: Boolean = false, isUltimateKill: Boolean = false) {
        bug.hp = 0
        bugs.remove(bug)
        runCatching { actorManager.remove(bug) }
        _bugsSquashedTotal.value += 1
        bugsSquashedThisFloor.value += 1
        if (!isUltimateKill) {
            chargeUltimate(0.02f)
        }
        triggerHitStop(45)

        bountyBeacons.filter { it.isActive }.forEach { beacon ->
            if (beacon.recordKill()) {
                val bountyPts = 5000 * _multiplier.value
                addScore(bountyPts)
                _multiplier.value = (_multiplier.value + 1).coerceAtMost(5)
                soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
                addScreenShake(15f)
                addFloatingText(player.posX, player.posY, "🎯 BOUNTY CLAIMED! +$bountyPts PTS", Color(0xFFFFD600))
                _triviaFeedback.value = "🏆 BOUNTY COMPLETE! +$bountyPts PTS • MULTIPLIER UP!"
            }
        }

        val points = 25
        addScore(points * _multiplier.value)
        _streakGems.value += 1

        soundPlayer.playSfx(SoundEffect.BUG_POP)
        addScreenShake(if (isAoEOrLaser) 5f else 3f)

        val gem = GemVoxelActor(bug.posX, bug.posY, pointValue = 50)
        gems.add(gem)
        runCatching { actorManager.add(gem) }

        val bugColor = when (bug.bugType) {
            BugType.MEMORY_LEAK -> Color(0xFF00E676)
            BugType.DEADLOCK -> Color(0xFF00E5FF)
            BugType.PHANTOM -> Color(0xFFB388FF)
            BugType.SWARMER -> Color(0xFFFFD600)
            BugType.NORMAL -> Color(0xFFFF1744)
        }
        spawnDebris(bug.posX, bug.posY, 10f, bugColor, count = 10, speed = 0.35f)
        addFloatingText(bug.posX, bug.posY, "+${points * _multiplier.value} PTS", Color(0xFF00E676))

        if (bugsSquashedThisFloor.value >= bugsTargetForElevator.value) {
            ascendToNextFloor()
        }
    }

    fun detonateBarrel(barrel: ExplosiveBarrelVoxelActor) {
        if (barrel.isDetonated) return
        barrel.detonate()
        soundPlayer.playSfx(SoundEffect.BUG_POP)
        addScreenShake(20f)
        spawnDebris(barrel.posX, barrel.posY, 16f, Color(0xFFFF3D00), count = 25, speed = 0.7f, size = 6f)
        spawnDebris(barrel.posX, barrel.posY, 12f, Color(0xFFFFD600), count = 20, speed = 0.5f, size = 4f)
        addFloatingText(barrel.posX, barrel.posY, "💥 CRITICAL DETONATION! 500 DMG", Color(0xFFFF3D00))
        triggerWorldShockwave(barrel.posX, barrel.posY, intensity = 0.9f)
        onTriggerCombatImpact?.invoke(0.85f)

        addScore(150 * _multiplier.value)

        // 1. AoE Damage to all bugs within 140f
        val affectedBugs = bugs.filter { it.hp > 0 && distance(it.posX, it.posY, barrel.posX, barrel.posY) <= barrel.explosionRadius }.toList()
        affectedBugs.forEach { bug ->
            killBug(bug, isAoEOrLaser = true)
        }

        // Damage Boss Titan if in blast radius
        boss?.let { b ->
            if (!b.isDefeated && distance(b.posX, b.posY, barrel.posX, barrel.posY) <= barrel.explosionRadius + b.collisionRadius) {
                val dead = b.takeDamage(10)
                _bossHp.value = Pair(b.hp.coerceAtLeast(0), b.maxHp)
                addScore(500 * _multiplier.value)
                soundPlayer.playSfx(SoundEffect.RAILGUN_BLAST)
                addScreenShake(12f)
                spawnDebris(barrel.posX, barrel.posY, 25f, Color(0xFFFF5252), count = 15, size = 6f)
                addFloatingText(b.posX, b.posY, "-10 HP BARREL BLAST!", Color(0xFFFFD600))
                if (dead) {
                    addScore(6000 * _multiplier.value)
                    _bossHp.value = null
                    _bossKernelPanic.value = false
                    soundPlayer.playSfx(SoundEffect.TRIVIA_CORRECT)
                    addScreenShake(24f)
                    spawnDebris(b.posX, b.posY, 30f, Color(0xFFFF1744), count = 40, speed = 0.5f, size = 8f)
                    addFloatingText(b.posX, b.posY, "TITAN SLAIN! +6000 PTS!", Color(0xFFFFD600), durationMs = 2000)
                    _triviaFeedback.value = "🏆 OutOfMemory TITAN DEFEATED! +6000 PTS!"
                    triggerWorldShockwave(b.posX, b.posY, intensity = 1.0f)
                    onTriggerCombatImpact?.invoke(1.0f)
                    runCatching { actorManager.remove(b) }
                    boss = null
                    for (i in 0 until 14) {
                        val angle = i * (6.28318f / 14f)
                        val gx = (b.posX + cos(angle) * 130f).coerceIn(120f, 6080f)
                        val gy = (b.posY + sin(angle) * 130f).coerceIn(120f, 6080f)
                        val vicGem = GemVoxelActor(gx, gy, pointValue = 300)
                        gems.add(vicGem)
                        runCatching { actorManager.add(vicGem) }
                    }
                }
            }
        }

        // 2. Chain reaction to other nearby barrels
        val nearbyBarrels = explosiveBarrels.filter { !it.isDetonated && distance(it.posX, it.posY, barrel.posX, barrel.posY) <= barrel.explosionRadius }
        nearbyBarrels.forEach { other ->
            detonateBarrel(other)
        }

        // 3. Destroy crates within explosion radius
        val nearbyCrates = crates.filter { !it.isDestroyed && distance(it.posX, it.posY, barrel.posX, barrel.posY) <= barrel.explosionRadius }
        nearbyCrates.forEach { crate ->
            crate.isDestroyed = true
            spawnDebris(crate.posX, crate.posY, 14f, Color(0xFFFFB300), count = 12, speed = 0.3f)
            val gem = GemVoxelActor(crate.posX, crate.posY, pointValue = 120)
            gems.add(gem)
            runCatching { actorManager.add(gem) }
            if (Random.nextFloat() < 0.50f) {
                spawnRandomGunDrop(crate.posX, crate.posY)
            }
        }
    }

    fun onPlayerHit(knockbackDirX: Float = 0f, knockbackDirY: Float = 0f, isBossHit: Boolean = false) {
        if (player.isInvulnerable) return

        // Refactor Firewall perk blocks 1 incoming hit!
        if (player.hasRefactorFirewall && player.isFirewallShieldActive) {
            player.isFirewallShieldActive = false
            player.firewallRechargeTimerMs = 20000
            soundPlayer.playSfx(SoundEffect.RAILGUN_BLAST)
            addScreenShake(5f)
            spawnDebris(player.posX, player.posY, 18f, Color(0xFF00E5FF), count = 14, speed = 0.35f, size = 5f)
            addFloatingText(player.posX, player.posY, "🛡️ FIREWALL BLOCKED!", Color(0xFF00E5FF), durationMs = 1200)
            return
        }

        soundPlayer.playSfx(SoundEffect.PLAYER_HIT)
        val stunTime = if (isBossHit) 190 else 150
        val iFrames = if (isBossHit) 1400 else 1100
        val knockbackForce = if (isBossHit) 80f else 40f

        player.triggerHit(stunDurationMs = stunTime, iFramesMs = iFrames)
        player.applyKnockback(knockbackDirX, knockbackDirY, force = knockbackForce)
        addScreenShake(if (isBossHit) 14f else 8f)
        spawnDebris(player.posX, player.posY, 16f, Color(0xFFFF5252), count = 8, size = 4f)
        addFloatingText(player.posX, player.posY, "HIT!", Color(0xFFFF5252))

        val isTrivia = _sessionState.value == GameSessionState.TRIVIA_MODAL
        val penalty = if (isTrivia) 100 else 50
        _score.value = (_score.value - penalty).coerceAtLeast(0)
        val penaltyText = if (isTrivia) "-100 PTS! [2X DAMAGE]" else "-50 PTS!"
        addFloatingText(player.posX, player.posY - 20f, penaltyText, Color(0xFFFF1744))

        triggerWorldShockwave(player.posX, player.posY, intensity = 0.75f)
        onTriggerGlitch?.invoke(if (isBossHit) 600 else 350, if (isBossHit) 0.95f else 0.7f)
        onTriggerCrimsonAlert?.invoke(if (isBossHit) 900 else 600, if (isBossHit) 0.95f else 0.75f)
        onTriggerCombatImpact?.invoke(0.9f)

        _killstreak.value = 0
        _streakGems.value = (_streakGems.value / 2)
        if (_activePowerUp.value != PowerUpType.MEGA_FRENZY_NUKE) {
            _multiplier.value = (_multiplier.value - 1).coerceAtLeast(1)
        }
    }

    fun rollRandomWeaponType(): WeaponType {
        val roll = Random.nextFloat() * 100f
        return when {
            roll < 25f -> WeaponType.TWIN_PULSE // 25%
            roll < 50f -> WeaponType.TRIPLE_SPREAD // 25%
            roll < 70f -> WeaponType.HEAVY_RAILGUN // 20%
            roll < 90f -> WeaponType.PLASMA_FLAK_CANNON // 20%
            else -> WeaponType.NOVA_360_BLASTER // 10%
        }
    }

    fun spawnRandomGunDrop(x: Float, y: Float): GunDropVoxelActor {
        val weapon = rollRandomWeaponType()
        val drop = GunDropVoxelActor(x, y, posZ = 0f, weaponType = weapon)
        gunDrops.add(drop)
        runCatching { actorManager.add(drop) }
        return drop
    }

    fun triggerTriviaModal(tierLevel: Int = 1) {
        if (_sessionState.value == GameSessionState.TRIVIA_MODAL || _currentTriviaQuestion.value != null) return
        triggerShardTrivia(tierLevel)
    }

    private fun triggerShardTrivia(tierLevel: Int) {
        if (_sessionState.value == GameSessionState.TRIVIA_MODAL || _currentTriviaQuestion.value != null) return
        val tier = when (tierLevel) {
            3 -> QuestionTier.TIER_3_HARD
            2 -> QuestionTier.TIER_2_MEDIUM
            else -> QuestionTier.TIER_1_EASY
        }
        val question = KotlinQuestionBank.getNextQuestion(tier)
        _currentTriviaQuestion.value = question
        _triviaSelectedAnswerIndex.value = null
        _triviaRevealedAnswerIndex.value = null
        _triviaRevealCountdownMs.value = 0
        _sessionState.value = GameSessionState.TRIVIA_MODAL
        player.isMovementLocked = true
        player.setDirectMove(0f, 0f)
        _triviaLockoutRemainingMs.value = 2000
    }

    fun submitTriviaAnswer(selectedIndex: Int) {
        if (_triviaLockoutRemainingMs.value > 0 || _triviaRevealedAnswerIndex.value != null) return
        val question = _currentTriviaQuestion.value ?: return
        if (selectedIndex !in question.options.indices) return
        _triviaPickupCooldownMs.value = 10000
        _triviaAttemptedCount.value += 1
        _triviaSelectedAnswerIndex.value = selectedIndex
        _triviaRevealedAnswerIndex.value = question.correctIndex
        _triviaRevealCountdownMs.value = 1300

        if (selectedIndex == question.correctIndex) {
            soundPlayer.playSfx(SoundEffect.TRIVIA_CORRECT)
            _triviaCorrectCount.value += 1
            addScore(question.tier.pointValue, allowDuringTrivia = true)
            _triviaFeedback.value = "CORRECT! +${question.tier.pointValue} PTS & ${question.powerUp.title} ACTIVATED!"
            activatePowerUp(question.powerUp)

            // 90% chance to drop random weapon near the player on correct trivia answer
            if (Random.nextFloat() < 0.90f) {
                val dropAngle = Random.nextFloat() * 6.28318f
                val dropDist = Random.nextFloat() * 35f + 25f
                spawnRandomGunDrop(
                    (player.posX + cos(dropAngle) * dropDist).coerceIn(100f, 6100f),
                    (player.posY + sin(dropAngle) * dropDist).coerceIn(100f, 6100f)
                )
            }
        } else {
            soundPlayer.playSfx(SoundEffect.TRIVIA_WRONG)
            _triviaFeedback.value = "INCORRECT! Hack failed."
        }
    }

    fun selectVersionPerk(perk: VersionPerk) {
        unlockPerk(perk)
        _perkSelectionOptions.value = null
        _currentTriviaQuestion.value = null
        _triviaSelectedAnswerIndex.value = null
        _triviaRevealedAnswerIndex.value = null
        _triviaRevealCountdownMs.value = 0
        player.isMovementLocked = false
        _sessionState.value = GameSessionState.PLAYING
    }

    fun unlockPerk(perk: VersionPerk) {
        _unlockedPerks.value = _unlockedPerks.value + perk
        soundPlayer.playSfx(SoundEffect.UPGRADE_UNLOCKED)
        addScreenShake(5f)
        addFloatingText(player.posX, player.posY, "PERK: ${perk.title}!", Color(0xFF00E5FF), durationMs = 1500)
        _triviaFeedback.value = "UPGRADE INSTALLED: ${perk.title} • ${perk.subtitle}"

        when (perk) {
            VersionPerk.GARBAGE_COLLECTOR_DRONE -> {
                player.hasGarbageCollectorDrone = true
                val newDrone = CompanionDroneVoxelActor(player.posX, player.posY)
                drone = newDrone
                runCatching { actorManager.add(newDrone) }
            }
            VersionPerk.COROUTINES_TURRET -> {
                player.hasCoroutinesTurrets = true
            }
            VersionPerk.JIT_COMPILER -> {
                player.hasJitCompiler = true
            }
            VersionPerk.REFACTOR_FIREWALL -> {
                player.hasRefactorFirewall = true
                player.isFirewallShieldActive = true
            }
        }

        // Evolve active weapon upon reaching Kotlin 2.0+ perk level (or >= 2 perks)
        if (_unlockedPerks.value.size >= 2) {
            evolveActiveWeapon()
        }
    }

    fun evolveActiveWeapon() {
        val current = player.activeWeapon
        val evolved = when (current) {
            WeaponType.RAPID_BYTE_BLASTER -> WeaponType.HYPER_PLASMA_GATLING
            WeaponType.TWIN_PULSE -> WeaponType.QUAD_HELIX_DISRUPTOR
            WeaponType.HEAVY_RAILGUN -> WeaponType.QUANTUM_SINGULARITY_CANNON
            else -> current
        }
        if (evolved != current) {
            player.activeWeapon = evolved
            _activeWeapon.value = evolved
            _isWeaponEvolved.value = true
            soundPlayer.playSfx(SoundEffect.VOICE_OVERCLOCK)
            triggerScreenShake(ScreenShakeTier.HEAVY)
            addFloatingText(player.posX, player.posY, "🔥 WEAPON EVOLVED: ${evolved.displayName}!", Color(0xFFFFD600), durationMs = 2000)
            _triviaFeedback.value = "🔥 WEAPON EVOLVED: ${evolved.displayName}!"
        }
    }

    fun advanceVersionPerk() {
        val available = VersionPerk.values().filterNot { _unlockedPerks.value.contains(it) }
        if (available.isNotEmpty()) {
            selectVersionPerk(available.first())
        } else {
            evolveActiveWeapon()
        }
    }

    fun chargeUltimate(amount: Float) {
        val old = _ultimateMeter.value
        val newMeter = (old + amount).coerceIn(0.0f, 1.0f)
        _ultimateMeter.value = newMeter
        if (newMeter >= 1.0f && old < 1.0f) {
            soundPlayer.playSfx(SoundEffect.VOICE_ULTIMATE_READY)
            addFloatingText(player.posX, player.posY, "⚡ ULTIMATE READY! [Q / LT]", Color(0xFFFFD600), durationMs = 1500)
        }
    }

    fun triggerUltimateAbility(): Boolean {
        if (_ultimateMeter.value < 1.0f) return false
        _ultimateMeter.value = 0.0f
        _ultimateMagnetRemainingMs.value = 3000
        soundPlayer.playSfx(SoundEffect.SFX_ULTIMATE_DETONATION)
        triggerScreenShake(ScreenShakeTier.CATACLYSM)
        triggerWorldShockwave(player.posX, player.posY, intensity = 1.0f)
        onTriggerCombatImpact?.invoke(0.9f)
        triggerHitStop(55)

        when (player.archetype) {
            PlayerArchetype.CYBER_CODER -> {
                soundPlayer.playSfx(SoundEffect.VOICE_OVERCLOCK)
                addFloatingText(player.posX, player.posY, "⚡ ORBITAL COMPILER STRIKE!", Color(0xFF00E5FF), durationMs = 2000)
                _triviaFeedback.value = "💥 ORBITAL COMPILER STRIKE: PURGING ALL NEARBY ANOMALIES!"
                val strikeRadius = 1200f
                val targets = bugs.filter { distance(player.posX, player.posY, it.posX, it.posY) <= strikeRadius }
                targets.forEach { targetBug ->
                    spawnDebris(targetBug.posX, targetBug.posY, 20f, Color(0xFF00E5FF), count = 16, speed = 0.6f)
                    killBug(targetBug, isAoEOrLaser = true, isUltimateKill = true)
                }
                boss?.let { b ->
                    if (!b.isDefeated && distance(player.posX, player.posY, b.posX, b.posY) <= strikeRadius) {
                        b.takeDamage(15)
                        addFloatingText(b.posX, b.posY, "-15 ORBITAL CRIT!", Color(0xFFFF1744))
                        spawnDebris(b.posX, b.posY, 30f, Color(0xFF00E5FF), count = 25, speed = 0.8f)
                    }
                }
            }
            PlayerArchetype.KOTLIN_BOT -> {
                soundPlayer.playSfx(SoundEffect.VOICE_RAMPAGE)
                addFloatingText(player.posX, player.posY, "💥 EMP OVERLOAD PURGE!", Color(0xFF76FF03), durationMs = 2000)
                _triviaFeedback.value = "⚡ EMP OVERLOAD: ENEMY PROJECTILES WIPED • SWARMS VAPORIZED!"
                val enemyBullets = projectiles.filter { !it.isPlayerProjectile }
                if (enemyBullets.isNotEmpty()) {
                    enemyBullets.forEach { bullet ->
                        bullet.isDestroyed = true
                        spawnDebris(bullet.posX, bullet.posY, 10f, Color(0xFF76FF03), count = 4, size = 4f)
                    }
                    projectiles.removeAll(enemyBullets)
                    runCatching { actorManager.remove(enemyBullets) }
                }
                val allLivingBugs = bugs.filter { it.hp > 0 }
                allLivingBugs.forEach { bug ->
                    if (bug.isMemoryLeak || bug.isDeadlock || bug.isPhantom) {
                        bug.freeze(5000)
                        bug.takeDamage(1, 0f, 0f, isHeavyRailgun = true)
                        addFloatingText(bug.posX, bug.posY, "⚡ EMP FROZEN!", Color(0xFF00E5FF))
                    } else {
                        spawnDebris(bug.posX, bug.posY, 12f, Color(0xFF76FF03), count = 10, speed = 0.4f)
                        killBug(bug, isAoEOrLaser = true)
                    }
                }
                boss?.let { b ->
                    if (!b.isDefeated) {
                        b.takeDamage(8)
                        addFloatingText(b.posX, b.posY, "-8 EMP DISRUPT!", Color(0xFF76FF03))
                    }
                }
            }
            PlayerArchetype.ARCH_DEV -> {
                soundPlayer.playSfx(SoundEffect.VOICE_TITAN_ALERT)
                addFloatingText(player.posX, player.posY, "🛡️ HOLO-DECOY MATRIX DEPLOYED!", Color(0xFFD500F9), durationMs = 2000)
                _triviaFeedback.value = "🤖 HOLO-DECOYS DEPLOYED: TAUNT AGGRO ACTIVE (10s)!"
                val decoy1 = DecoyVoxelActor(player.posX - 70f, player.posY - 40f, remainingLifeMs = 10000)
                val decoy2 = DecoyVoxelActor(player.posX + 70f, player.posY + 40f, remainingLifeMs = 10000)
                decoys.add(decoy1)
                decoys.add(decoy2)
                runCatching { actorManager.add(listOf(decoy1, decoy2)) }
                spawnDebris(decoy1.posX, decoy1.posY, 16f, Color(0xFFD500F9), count = 12, speed = 0.4f)
                spawnDebris(decoy2.posX, decoy2.posY, 16f, Color(0xFFD500F9), count = 12, speed = 0.4f)
            }
        }
        return true
    }

    fun triggerPlayerUltimate(): Boolean = triggerUltimateAbility()

    fun triggerCrisisEvent(event: CrisisEvent = CrisisEvent.MEMORY_LEAK_SURGE) {
        _activeCrisisEvent.value = event
        _activeCrisisTimerSeconds.value = event.durationSeconds
        crisisAccumulatorMs = 0
        soundPlayer.playSfx(SoundEffect.VOICE_CRISIS_SURGE)
        triggerScreenShake(ScreenShakeTier.HEAVY)
        addFloatingText(player.posX, player.posY, "🚨 ${event.title}!", event.bannerColor, durationMs = 2500)
        _triviaFeedback.value = "🚨 ${event.title} • ${event.description}"

        when (event) {
            CrisisEvent.MEMORY_LEAK_SURGE -> {
                repeat(6) {
                    spawnSingleBug(type = BugType.MEMORY_LEAK)
                }
                _multiplier.value = (_multiplier.value * 2).coerceAtMost(8)
            }
            CrisisEvent.GRID_OVERCHARGE -> {
                player.isFirewallShieldActive = true
                player.invulnerableTimerMs = event.durationSeconds * 1000
            }
        }
    }

    fun activatePowerUp(powerUp: PowerUpType, durationSeconds: Int = powerUp.durationSeconds) {
        _activePowerUp.value = powerUp
        _powerUpRemainingSeconds.value = durationSeconds
        powerUpAccumulatorMs = 0

        when (powerUp) {
            PowerUpType.OVERCHARGE_INVINCIBLE -> {
                player.invulnerableTimerMs = durationSeconds * 1000
                player.isSpeedBoostActive = true
                player.isShieldActive = true
                _multiplier.value = 5
            }
            PowerUpType.SPEED_MAGNET -> {
                player.isSpeedBoostActive = true
            }
            PowerUpType.FREEZE_SHIELD -> {
                player.isShieldActive = true
                bugs.forEach { it.isFrozen = true }
            }
            PowerUpType.MEGA_FRENZY_NUKE -> {
                _multiplier.value = 5
                addScore(bugs.size * 300)
                runCatching { actorManager.remove(bugs) }
                bugs.clear()
                spawnBugs(6)
            }
        }
    }

    private fun deactivatePowerUp() {
        _activePowerUp.value = null
        player.isSpeedBoostActive = false
        player.isShieldActive = (player.archetype == PlayerArchetype.ARCH_DEV)
        if (player.invulnerableTimerMs > 1500) {
            player.invulnerableTimerMs = 0
        }
        bugs.forEach { it.isFrozen = false }
        _multiplier.value = if (_streakGems.value >= 10) 3 else if (_streakGems.value >= 5) 2 else 1
    }

    internal fun endRound() {
        soundPlayer.stopBgm()
        soundPlayer.stopAllSfx()
        soundPlayer.startTitleTheme()
        roundOverInputCooldownMs = 1800
        _sessionState.value = GameSessionState.ROUND_OVER
        LocalLeaderboardManager.addEntry(
            LeaderboardEntry(
                playerName = playerHandle.value.trim().ifBlank { "OPERATOR" },
                score = _score.value,
                gemsCollected = _gemsCollectedTotal.value,
                triviaCorrect = _triviaCorrectCount.value,
                triviaAttempted = _triviaAttemptedCount.value,
                highestMultiplier = _multiplier.value,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    private fun clearArena() {
        runCatching { actorManager.removeAll() }
        bugs.clear()
        gems.clear()
        trees.clear()
        serverRacks.clear()
        dataRelayTowers.clear()
        techBarricades.clear()
        crates.clear()
        explosiveBarrels.clear()
        overclockConduits.clear()
        laserFences.clear()
        bountyBeacons.clear()
        triviaShards.clear()
        gunDrops.clear()
        projectiles.clear()
        turrets.clear()
        decoys.clear()
        _ultimateMeter.value = 0f
        _isWeaponEvolved.value = false
        _activeCrisisEvent.value = null
        _activeCrisisTimerSeconds.value = 0
        hitStopTimerMs = 0
        drone = null
        boss = null
        hasSpawnedBoss = false
        player.isMovementLocked = false
        _triviaLockoutRemainingMs.value = 0
        _triviaSelectedAnswerIndex.value = null
        _triviaRevealedAnswerIndex.value = null
        _triviaRevealCountdownMs.value = 0
        _triviaPickupCooldownMs.value = 0
        _ultimateMagnetRemainingMs.value = 0
        proceduralFloorTiles.clear()
        proceduralFloorTraces.clear()
        proceduralWalls.clear()
        for (chunk in arenaChunks) {
            chunk.clear()
        }
        walkableCells.clear()
        cachedWalkableList = emptyList()
        for (arr in isCellWalkable) {
            arr.fill(false)
        }
        synchronized(debrisParticles) { debrisParticles.clear() }
        synchronized(floatingTexts) { floatingTexts.clear() }
    }

    private fun spawnInitialEntities(isStartup: Boolean = false) {
        spawnMapStructures()

        player = PlayerVoxelActor(3100f, 3100f, archetype = _selectedArchetype.value)
        player.isPaused = isStartup
        player.isMovementLocked = isStartup
        player.groundZProvider = ::getGroundZ
        player.posZ = getGroundZ(3100f, 3100f)
        player.onGamepadButton = ::handleGamepadButton
        player.onFireWeaponTriggered = ::firePlayerWeapon
        player.onDashTriggered = { onPlayerDashExecuted(player.posX, player.posY) }
        player.canMoveTo = ::isPositionWalkable
        player.cameraAngleRad = currentCameraAngleRad
        runCatching {
            actorManager.add(player)
            actorManager.add(ArenaVoxelRendererActor(this))
        }
        _activeWeapon.value = player.activeWeapon
        _isFirewallShieldActive.value = player.isFirewallShieldActive

        player.hasAmmo = {
            val cost = if (_activePowerUp.value == PowerUpType.SPEED_MAGNET) 3 else player.activeWeapon.ammoCost
            _score.value >= cost
        }

        if (!isStartup) {
            spawnGems(140)
            spawnBugs(120)
        }
    }

    fun generateMapCells(
        candidateRacks: MutableList<Pair<Float, Float>> = mutableListOf(),
        candidateTrees: MutableList<Pair<Float, Float>> = mutableListOf(),
        candidateCrates: MutableList<Pair<Float, Float>> = mutableListOf(),
        candidateBarrels: MutableList<Pair<Float, Float>> = mutableListOf(),
        candidateBarricades: MutableList<Pair<Float, Float>> = mutableListOf()
    ) {
        val seed = computeWorldSeed(playerHandle.value, currentFloor.value)
        _activeWorldSeed.value = seed
        perlinNoise = PerlinNoise(seed = seed)
        val mapRandom = Random(seed)

        proceduralFloorTiles.clear()
        proceduralFloorTraces.clear()
        proceduralWalls.clear()
        for (chunk in arenaChunks) {
            chunk.clear()
        }
        walkableCells.clear()
        for (arr in isCellWalkable) {
            arr.fill(false)
        }
        cellHeights.clear()
        ramps.clear()
        proceduralIslands.clear()

        val theme = getFloorTheme(currentFloor.value)
        val step = 100f
        val gridMin = 100f
        val gridMax = 6100f
        val numSteps = ((gridMax - gridMin) / step).toInt() + 1 // 61 (gx in 0..60, gy in 0..60)
        val center = 3100f

        val seedX = mapRandom.nextFloat() * 1000f
        val seedY = mapRandom.nextFloat() * 1000f

        val archetypeId = ((((seed ushr 32) xor seed) and 0x7FFFFFFFFFFFFFFFL) % 4L).toInt()

        val rawLand = Array(numSteps) { BooleanArray(numSteps) }
        for (gx in 0 until numSteps) {
            for (gy in 0 until numSteps) {
                val worldX = gridMin + gx * step
                val worldY = gridMin + gy * step
                val distCenter = distance(worldX, worldY, center, center)

                val nx = (worldX - center) * 0.0011f + seedX
                val ny = (worldY - center) * 0.0011f + seedY
                val inBounds = gx in 1..59 && gy in 1..59
                val isCenterHub = distCenter <= 380f

                val borderDist = minOf(gx, 60 - gx, gy, 60 - gy)
                val borderPenalty = if (borderDist <= 2) (3 - borderDist) * 0.5f else 0f

                val isSolid = when (archetypeId) {
                    0 -> { // Archetype 0: Sprawling Cyber-Metropolis with Canal Trenches
                        val elevation = perlinNoise.fbm2D(nx, ny, octaves = 4)
                        val canalNoise = perlinNoise.noise2D(nx * 2.2f + 11.3f, ny * 2.2f + 37.1f)
                        val isCanal = kotlin.math.abs(canalNoise) < 0.11f
                        val isBridge = ((gx % 9 in 4..5) || (gy % 9 in 4..5)) && kotlin.math.abs(canalNoise) < 0.24f
                        (elevation - borderPenalty > -0.10f && (!isCanal || isBridge)) || isCenterHub
                    }
                    1 -> { // Archetype 1: Twin Continents & The Great Rift
                        val riftWarp = perlinNoise.noise2D(nx * 1.5f + 25f, ny * 1.5f + 50f) * 10f
                        val riftAxis = (gx - gy).toFloat() + riftWarp
                        val isRift = kotlin.math.abs(riftAxis) < 3.2f
                        val isCauseway = kotlin.math.abs(gx + gy - 60) <= 2 ||
                                (gx in 12..15 && gy in 12..15) ||
                                (gx in 45..48 && gy in 45..48)
                        val elevation = perlinNoise.fbm2D(nx, ny, octaves = 3)
                        ((!isRift || isCauseway) && (elevation - borderPenalty > -0.18f)) || isCenterHub
                    }
                    2 -> { // Archetype 2: Crescent Bay & Horseshoe Citadel
                        val angle = kotlin.math.atan2((gy - 30).toFloat(), (gx - 30).toFloat())
                        val rad = kotlin.math.sqrt(((gx - 30) * (gx - 30) + (gy - 30) * (gy - 30)).toFloat())
                        val bayWarp = perlinNoise.noise2D(nx * 2f, ny * 2f) * 0.35f
                        val inBaySector = (angle + bayWarp) in -0.3f..1.1f && rad in 5.5f..23f
                        val isCenterIsland = rad <= 5.5f
                        val isSkyBridge = (kotlin.math.abs(angle - (-0.3f)) < 0.12f || kotlin.math.abs(angle - 1.1f) < 0.12f) && rad <= 14f
                        val elevation = perlinNoise.fbm2D(nx, ny, octaves = 3)
                        isCenterIsland || isCenterHub || ((!inBaySector || isSkyBridge) && (elevation - borderPenalty > -0.22f))
                    }
                    else -> { // Archetype 3: Quad-Continent Archipelago
                        val crossWarpX = perlinNoise.noise2D(nx * 1.8f, ny * 1.8f) * 4f
                        val crossWarpY = perlinNoise.noise2D(nx * 1.8f + 30f, ny * 1.8f + 60f) * 4f
                        val isSeaChannel = (kotlin.math.abs(gx - 30 + crossWarpX) < 2.5f || kotlin.math.abs(gy - 30 + crossWarpY) < 2.5f)
                        val isMainCauseway = (kotlin.math.abs(gx - 30) <= 2 && kotlin.math.abs(gy - 30) <= 22) ||
                                (kotlin.math.abs(gy - 30) <= 2 && kotlin.math.abs(gx - 30) <= 22)
                        val isDiagonalBridge = kotlin.math.abs(kotlin.math.abs(gx - 30) - kotlin.math.abs(gy - 30)) < 1.8f && kotlin.math.abs(gx - 30) in 12..18
                        val elevation = perlinNoise.fbm2D(nx, ny, octaves = 3)
                        isCenterHub || ((!isSeaChannel || isMainCauseway || isDiagonalBridge) && (elevation - borderPenalty > -0.18f))
                    }
                }

                rawLand[gx][gy] = inBounds && isSolid
            }
        }

        // Traversability & Component Connectivity:
        // Run BFS from center cell (30, 30), find secondary landmasses (>= 8 cells),
        // and carve 3-tile wide causeways to central continent. Discard small specks (< 8 cells).
        val cardinals = listOf(Pair(0, 1), Pair(0, -1), Pair(1, 0), Pair(-1, 0))
        val visited = Array(numSteps) { BooleanArray(numSteps) }

        val centralContinent = mutableSetOf<Pair<Int, Int>>()
        val mainQueue = ArrayDeque<Pair<Int, Int>>()
        val startCell = Pair(30, 30)
        visited[30][30] = true
        centralContinent.add(startCell)
        mainQueue.add(startCell)

        while (mainQueue.isNotEmpty()) {
            val (cx, cy) = mainQueue.removeFirst()
            for ((dx, dy) in cardinals) {
                val nx = cx + dx
                val ny = cy + dy
                if (nx in 1..59 && ny in 1..59 && rawLand[nx][ny] && !visited[nx][ny]) {
                    visited[nx][ny] = true
                    centralContinent.add(Pair(nx, ny))
                    mainQueue.add(Pair(nx, ny))
                }
            }
        }

        val secondaryComponents = mutableListOf<MutableList<Pair<Int, Int>>>()
        for (gx in 1..59) {
            for (gy in 1..59) {
                if (rawLand[gx][gy] && !visited[gx][gy]) {
                    val component = mutableListOf<Pair<Int, Int>>()
                    val q = ArrayDeque<Pair<Int, Int>>()
                    q.add(Pair(gx, gy))
                    visited[gx][gy] = true
                    component.add(Pair(gx, gy))
                    while (q.isNotEmpty()) {
                        val (cx, cy) = q.removeFirst()
                        for ((dx, dy) in cardinals) {
                            val nx = cx + dx
                            val ny = cy + dy
                            if (nx in 1..59 && ny in 1..59 && rawLand[nx][ny] && !visited[nx][ny]) {
                                visited[nx][ny] = true
                                component.add(Pair(nx, ny))
                                q.add(Pair(nx, ny))
                            }
                        }
                    }
                    secondaryComponents.add(component)
                }
            }
        }

        val causewayCells = mutableSetOf<Pair<Int, Int>>()
        val connectedLand = centralContinent.toMutableSet()
        val islandsToConnect = secondaryComponents.filter { it.size >= 8 }.toMutableList()

        while (islandsToConnect.isNotEmpty()) {
            var bestIslandIdx = -1
            var bestIslandCell = Pair(0, 0)
            var bestTargetCell = Pair(0, 0)
            var minSqDist = Float.MAX_VALUE

            for (idx in islandsToConnect.indices) {
                val island = islandsToConnect[idx]
                for (c1 in island) {
                    for (c2 in connectedLand) {
                        val dx = (c1.first - c2.first).toFloat()
                        val dy = (c1.second - c2.second).toFloat()
                        val d2 = dx * dx + dy * dy
                        if (d2 < minSqDist) {
                            minSqDist = d2
                            bestIslandIdx = idx
                            bestIslandCell = c1
                            bestTargetCell = c2
                        }
                    }
                }
            }

            if (bestIslandIdx != -1) {
                val island = islandsToConnect.removeAt(bestIslandIdx)
                var currX = bestIslandCell.first
                var currY = bestIslandCell.second
                val targetX = bestTargetCell.first
                val targetY = bestTargetCell.second

                val stepX = if (targetX >= currX) 1 else -1
                val stepY = if (targetY >= currY) 1 else -1

                fun carvePoint(x: Int, y: Int) {
                    for (ox in -1..1) {
                        for (oy in -1..1) {
                            if (kotlin.math.abs(ox) + kotlin.math.abs(oy) <= 1) {
                                val cx = (x + ox).coerceIn(1, 59)
                                val cy = (y + oy).coerceIn(1, 59)
                                causewayCells.add(Pair(cx, cy))
                                connectedLand.add(Pair(cx, cy))
                            }
                        }
                    }
                }

                while (currX != targetX) {
                    carvePoint(currX, currY)
                    currX += stepX
                }
                while (currY != targetY) {
                    carvePoint(currX, currY)
                    currY += stepY
                }
                carvePoint(targetX, targetY)

                connectedLand.addAll(island)
            } else {
                break
            }
        }

        for (cell in connectedLand) {
            val (gx, gy) = cell
            if (gx in 1..59 && gy in 1..59) {
                isCellWalkable[gx][gy] = true
                walkableCells.add(cell)
                cellHeights[cell] = 0f
            }
        }

        // Dynamic Organic Biomes & 4 Conference District Anchors
        val districtNames = listOf(
            "CYBER-GARDEN GROVE",
            "QUANTUM SERVER CITADEL",
            "SOUTH INDUSTRIAL DEPOT",
            "SCRAPYARD REFINERY"
        )

        fun getDistrictForPoint(worldX: Float, worldY: Float): Int {
            val dx = worldX - center
            val dy = worldY - center
            val warpDist = perlinNoise.noise2D(worldX * 0.0012f + seedX, worldY * 0.0012f + seedY) * 360f
            val wDx = dx + warpDist
            val wDy = dy - warpDist
            return if (kotlin.math.abs(wDx) > kotlin.math.abs(wDy)) {
                if (wDx < 0f) 0 else 2 // 0: West (Cyber-Garden Grove), 2: East (South Industrial Depot)
            } else {
                if (wDy < 0f) 1 else 3 // 1: North (Quantum Server Citadel), 3: South (Scrapyard Refinery)
            }
        }

        for (d in 0..3) {
            val targetAngle = when (d) {
                0 -> kotlin.math.PI.toFloat()
                1 -> -kotlin.math.PI.toFloat() * 0.5f
                2 -> 0f
                else -> kotlin.math.PI.toFloat() * 0.5f
            }
            val angleJitter = (mapRandom.nextFloat() - 0.5f) * 0.4f
            val distJitter = 1600f + mapRandom.nextFloat() * 600f
            val targetX = center + kotlin.math.cos(targetAngle + angleJitter) * distJitter
            val targetY = center + kotlin.math.sin(targetAngle + angleJitter) * distJitter

            val districtCells = walkableCells.filter { (gx, gy) ->
                val wx = gridMin + gx * step
                val wy = gridMin + gy * step
                getDistrictForPoint(wx, wy) == d && distance(wx, wy, center, center) > 600f
            }
            val bestCell = if (districtCells.isNotEmpty()) {
                districtCells.minByOrNull { (gx, gy) ->
                    val wx = gridMin + gx * step
                    val wy = gridMin + gy * step
                    val dx = wx - targetX
                    val dy = wy - targetY
                    dx * dx + dy * dy
                } ?: districtCells.first()
            } else {
                walkableCells.minByOrNull { (gx, gy) ->
                    val wx = gridMin + gx * step
                    val wy = gridMin + gy * step
                    val dx = wx - targetX
                    val dy = wy - targetY
                    dx * dx + dy * dy
                } ?: Pair(30, 30)
            }

            val cX = gridMin + bestCell.first * step
            val cY = gridMin + bestCell.second * step
            val baseRadius = 450f
            val jitterSeed = (d + 1) * 17.33f + mapRandom.nextFloat() * 10f
            proceduralIslands.add(
                ProceduralIsland(
                    centerX = cX,
                    centerY = cY,
                    radius = baseRadius,
                    jitterSeed = jitterSeed,
                    districtIndex = d,
                    districtName = districtNames[d]
                )
            )
        }

        // Candidate Props on Valid Walkable Cells
        for ((gx, gy) in walkableCells) {
            val worldX = gridMin + gx * step
            val worldY = gridMin + gy * step
            val distCenter = distance(worldX, worldY, center, center)

            if (distCenter > 450f && Pair(gx, gy) !in causewayCells) {
                val pNoise = perlinNoise.noise2D(gx * 0.18f, gy * 0.18f)
                val fbmVal = perlinNoise.fbm2D(gx * 0.14f, gy * 0.14f, octaves = 3)
                val absNoise = kotlin.math.abs(pNoise)
                val district = getDistrictForPoint(worldX, worldY)

                when (district) {
                    0 -> { // Cyber-Garden Grove: Trees & Crates
                        candidateTrees.add(Pair(worldX, worldY))
                        if (absNoise in 0.08f..0.38f) {
                            candidateCrates.add(Pair(worldX, worldY))
                        }
                    }
                    1 -> { // Quantum Server Citadel: Server Racks
                        candidateRacks.add(Pair(worldX, worldY))
                    }
                    2 -> { // South Industrial Depot: Crates
                        candidateCrates.add(Pair(worldX, worldY))
                    }
                    3 -> { // Scrapyard Refinery: Explosive Barrels
                        candidateBarrels.add(Pair(worldX, worldY))
                    }
                }
                if (fbmVal in 0.44f..0.56f || (gx + gy) % 7 == 0) {
                    candidateBarricades.add(Pair(worldX, worldY))
                }
            }
        }

        // Phase 2: Emit Floor Tiles & District Micro-Biomes (flat plane at Z = -6f, top surface at Z = 0f)
        val ensureBridgeTrace = causewayCells.isEmpty()
        var hasAddedBridgeTrace = false

        for (gx in 0 until numSteps) {
            for (gy in 0 until numSteps) {
                val worldX = gridMin + gx * step
                val worldY = gridMin + gy * step
                val cell = Pair(gx, gy)

                if (walkableCells.contains(cell)) {
                    val distCenter = distance(worldX, worldY, center, center)
                    val isCauseway = causewayCells.contains(cell)

                    when {
                        // 1. Central Grand CPU Core Plaza (distCenter <= 350f)
                        distCenter <= 350f -> {
                            val isCpuCore = distCenter <= 250f
                            val floorCol = if (isCpuCore) Color(0xFF0D1B2A) else Color(0xFF162330)
                            addFloorTile(
                                VoxelCuboid(worldX, worldY, -6f, 96f, 96f, 6f, floorCol, isFloor = true)
                            )
                            val goldPhase = if (isCpuCore) (gx + gy) * 0.4f else distCenter * 0.015f
                            addFloorTrace(
                                FloorTrace(
                                    x = worldX,
                                    y = worldY,
                                    z = -2f,
                                    sizeX = if (isCpuCore) 80f else 88f,
                                    sizeY = if (isCpuCore) 8f else 10f,
                                    sizeZ = 2f,
                                    baseColor = Color(0xFFFFD600),
                                    pulsePhase = goldPhase,
                                    pulseSpeed = 2.5f,
                                    minAlpha = 0.45f,
                                    maxAlpha = 0.95f
                                )
                            )
                            if (gx == 30) {
                                addFloorTrace(
                                    FloorTrace(
                                        x = worldX,
                                        y = worldY,
                                        z = -2f,
                                        sizeX = 14f,
                                        sizeY = 96f,
                                        sizeZ = 2f,
                                        baseColor = Color(0xFF00E5FF),
                                        pulsePhase = gy * 0.25f,
                                        pulseSpeed = 3f,
                                        minAlpha = 0.45f,
                                        maxAlpha = 1.0f
                                    )
                                )
                            }
                            if (gy == 30) {
                                addFloorTrace(
                                    FloorTrace(
                                        x = worldX,
                                        y = worldY,
                                        z = -2f,
                                        sizeX = 96f,
                                        sizeY = 14f,
                                        sizeZ = 2f,
                                        baseColor = Color(0xFF00E5FF),
                                        pulsePhase = gx * 0.25f,
                                        pulseSpeed = 3f,
                                        minAlpha = 0.45f,
                                        maxAlpha = 1.0f
                                    )
                                )
                            }
                        }

                        // 2. Cyber-Bridge Causeways connecting islands across the digital abyss
                        isCauseway || (ensureBridgeTrace && distCenter in 750f..1150f && (gx + gy) % 6 == 0) -> {
                            hasAddedBridgeTrace = true
                            addFloorTile(
                                VoxelCuboid(worldX, worldY, -6f, 96f, 96f, 6f, Color(0xFF101B26), isFloor = true)
                            )
                            addFloorTrace(
                                FloorTrace(
                                    x = worldX,
                                    y = worldY,
                                    z = -2f,
                                    sizeX = 24f,
                                    sizeY = 24f,
                                    sizeZ = 2f,
                                    baseColor = Color(0xFF00E5FF),
                                    pulsePhase = (gx + gy) * 0.35f,
                                    pulseSpeed = 3f,
                                    minAlpha = 0.50f,
                                    maxAlpha = 0.95f
                                )
                            )
                            addFloorTrace(
                                FloorTrace(
                                    x = worldX,
                                    y = worldY,
                                    z = -2f,
                                    sizeX = 90f,
                                    sizeY = 6f,
                                    sizeZ = 2f,
                                    baseColor = Color(0xFFFFD600),
                                    pulsePhase = 0f,
                                    pulseSpeed = 2f,
                                    minAlpha = 0.40f,
                                    maxAlpha = 0.85f
                                )
                            )
                        }

                        // 3. Dynamic Organic Conference District Biomes
                        else -> {
                            val district = getDistrictForPoint(worldX, worldY)
                            when (district) {
                                0 -> { // Cyber-Garden Grove (West)
                                    addFloorTile(
                                        VoxelCuboid(worldX, worldY, -6f, 96f, 96f, 6f, Color(0xFF20132B), isFloor = true)
                                    )
                                    addFloorTrace(
                                        FloorTrace(
                                            x = worldX,
                                            y = worldY,
                                            z = -2f,
                                            sizeX = 14f,
                                            sizeY = 76f,
                                            sizeZ = 2f,
                                            baseColor = Color(0xFFE040FB),
                                            pulsePhase = (gx + gy) * 0.4f,
                                            pulseSpeed = 2f,
                                            minAlpha = 0.40f,
                                            maxAlpha = 0.95f
                                        )
                                    )
                                }
                                1 -> { // Quantum Server Citadel (North)
                                    addFloorTile(
                                        VoxelCuboid(worldX, worldY, -6f, 96f, 96f, 6f, Color(0xFF141F30), isFloor = true)
                                    )
                                    addFloorTrace(
                                        FloorTrace(
                                            x = worldX,
                                            y = worldY,
                                            z = -2f,
                                            sizeX = 12f,
                                            sizeY = 96f,
                                            sizeZ = 2f,
                                            baseColor = Color(0xFF00E5FF),
                                            pulsePhase = gy * 0.35f,
                                            pulseSpeed = 2.5f,
                                            minAlpha = 0.40f,
                                            maxAlpha = 0.95f
                                        )
                                    )
                                }
                                2 -> { // South Industrial Depot (East)
                                    addFloorTile(
                                        VoxelCuboid(worldX, worldY, -6f, 96f, 96f, 6f, Color(0xFF221A15), isFloor = true)
                                    )
                                    addFloorTrace(
                                        FloorTrace(
                                            x = worldX,
                                            y = worldY,
                                            z = -2f,
                                            sizeX = 74f,
                                            sizeY = 18f,
                                            sizeZ = 2f,
                                            baseColor = Color(0xFFFFD600),
                                            pulsePhase = (gx - gy) * 0.4f,
                                            pulseSpeed = 3f,
                                            minAlpha = 0.40f,
                                            maxAlpha = 0.95f
                                        )
                                    )
                                }
                                else -> { // Scrapyard Refinery (South)
                                    addFloorTile(
                                        VoxelCuboid(worldX, worldY, -6f, 96f, 96f, 6f, Color(0xFF151D18), isFloor = true)
                                    )
                                    addFloorTrace(
                                        FloorTrace(
                                            x = worldX,
                                            y = worldY,
                                            z = -2f,
                                            sizeX = 46f,
                                            sizeY = 46f,
                                            sizeZ = 2f,
                                            baseColor = Color(0xFF00E676),
                                            pulsePhase = (gx + gy) * 0.5f,
                                            pulseSpeed = 1.8f,
                                            minAlpha = 0.40f,
                                            maxAlpha = 0.95f
                                        )
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Outer Digital Abyss Floor Tile
                    addFloorTile(
                        VoxelCuboid(worldX, worldY, -30f, 96f, 96f, 4f, Color(0xFF060A0F), isFloor = true)
                    )
                    if ((gx + gy) % 3 == 0) {
                        addFloorTile(
                            VoxelCuboid(worldX, worldY, -28f, 96f, 6f, 2f, theme.secondaryTraceColor.copy(alpha = 0.25f), isFloor = true)
                        )
                    }
                }
            }
        }

        if (!hasAddedBridgeTrace) {
            val outerWalkable = walkableCells.filter { (gx, gy) ->
                distance(gridMin + gx * step, gridMin + gy * step, center, center) in 600f..1400f
            }.take(4)
            for ((gx, gy) in outerWalkable) {
                val wx = gridMin + gx * step
                val wy = gridMin + gy * step
                addFloorTrace(
                    FloorTrace(
                        x = wx,
                        y = wy,
                        z = -2f,
                        sizeX = 24f,
                        sizeY = 24f,
                        sizeZ = 2f,
                        baseColor = Color(0xFF00E5FF),
                        pulsePhase = (gx + gy) * 0.35f,
                        pulseSpeed = 3f,
                        minAlpha = 0.50f,
                        maxAlpha = 0.95f
                    )
                )
            }
        }

        // Phase 3: Outer Perimeter Boundary Walls with Neon Glowing Warning Caps
        for ((gx, gy) in walkableCells) {
            val wx = gridMin + gx * step
            val wy = gridMin + gy * step

            val directions = listOf(
                Triple(0, -1, Pair(wx, wy - 46f)),
                Triple(0, 1, Pair(wx, wy + 46f)),
                Triple(-1, 0, Pair(wx - 46f, wy)),
                Triple(1, 0, Pair(wx + 46f, wy))
            )
            for ((dx, dy, wallPos) in directions) {
                val cellB = Pair(gx + dx, gy + dy)
                if (!walkableCells.contains(cellB)) {
                    // Outer perimeter wall at flat Z = 0f
                    val szX = if (dx == 0) 96f else 12f
                    val szY = if (dy == 0) 96f else 12f
                    proceduralWalls.add(VoxelCuboid(wallPos.first, wallPos.second, 0f, szX, szY, 26f, theme.wallColor))
                    proceduralWalls.add(VoxelCuboid(wallPos.first, wallPos.second, 26f, if (dx == 0) 96f else 6f, if (dy == 0) 96f else 6f, 4f, theme.wallCapColor))
                }
            }
        }
    }

    private fun spawnMapStructures() {
        val candidateRacks = mutableListOf<Pair<Float, Float>>()
        val candidateTrees = mutableListOf<Pair<Float, Float>>()
        val candidateCrates = mutableListOf<Pair<Float, Float>>()
        val candidateBarrels = mutableListOf<Pair<Float, Float>>()
        val candidateBarricades = mutableListOf<Pair<Float, Float>>()
        generateMapCells(candidateRacks, candidateTrees, candidateCrates, candidateBarrels, candidateBarricades)

        // Clear existing map props before repopulating
        serverRacks.clear()
        trees.clear()
        crates.clear()
        techBarricades.clear()
        explosiveBarrels.clear()
        overclockConduits.clear()
        laserFences.clear()
        bountyBeacons.clear()
        gunDrops.clear()

        val occupied = mutableSetOf<Pair<Float, Float>>()

        val s = 100f
        val gm = 100f
        fun snapToWalkable(x: Float, y: Float, avoidOccupied: Boolean = false): Pair<Float, Float> {
            val walkable = walkableCells.toList()
            if (walkable.isEmpty()) return Pair(3100f, 3100f)
            val pool = if (avoidOccupied) walkable.filter { (gx, gy) -> Pair(gm + gx * s, gm + gy * s) !in occupied } else walkable
            val validPool = if (pool.isNotEmpty()) pool else walkable
            val nearest = validPool.minByOrNull { distance(x, y, gm + it.first * s, gm + it.second * s) }
            return if (nearest != null) Pair(gm + nearest.first * s, gm + nearest.second * s) else Pair(3100f, 3100f)
        }

        // Helper to pick candidates with minimum separation distance and anti-clumping spatial dispersion
        fun pickSpacedCandidates(
            candidates: List<Pair<Float, Float>>,
            count: Int,
            minSeparation: Float
        ): List<Pair<Float, Float>> {
            val selected = mutableListOf<Pair<Float, Float>>()
            // Shuffle candidates deterministically based on activeWorldSeed
            val randomizedCandidates = candidates.shuffled(Random(activeWorldSeed.value xor 0x5A5A5A5AL))
            for (c in randomizedCandidates) {
                if (selected.size >= count) break
                val tooClose = occupied.any { distance(c.first, c.second, it.first, it.second) < minSeparation } ||
                        selected.any { distance(c.first, c.second, it.first, it.second) < minSeparation }
                if (!tooClose) {
                    selected.add(c)
                    occupied.add(c)
                }
            }
            // If primary spacing was too strict to reach count, do a second relaxed pass (75% separation)
            if (selected.size < count) {
                val relaxed = minSeparation * 0.75f
                for (c in randomizedCandidates) {
                    if (selected.size >= count) break
                    if (c in selected) continue
                    val tooClose = occupied.any { distance(c.first, c.second, it.first, it.second) < relaxed } ||
                            selected.any { distance(c.first, c.second, it.first, it.second) < relaxed }
                    if (!tooClose) {
                        selected.add(c)
                        occupied.add(c)
                    }
                }
            }
            return selected
        }

        // Attach Extraction Elevator pad to the furthest walkable tile from center
        val furthestCell = walkableCells.maxByOrNull { (gx, gy) ->
            val wx = gm + gx * s
            val wy = gm + gy * s
            distance(wx, wy, 3100f, 3100f)
        } ?: Pair(30, 30)
        val padPos = Pair(gm + furthestCell.first * s, gm + furthestCell.second * s)
        val newElevator = ElevatorPadVoxelActor(
            posX = padPos.first,
            posY = padPos.second,
            posZ = 0f,
            isActive = isElevatorOnline.value,
            onStepOnElevator = ::ascendToNextFloor
        )
        elevatorPad = newElevator
        runCatching { actorManager.add(newElevator) }
        occupied.add(padPos)

        val gardenIsland = proceduralIslands.firstOrNull { it.districtIndex == 0 } ?: proceduralIslands[0]
        val citadelIsland = proceduralIslands.firstOrNull { it.districtIndex == 1 } ?: proceduralIslands[1 % proceduralIslands.size]
        val industrialIsland = proceduralIslands.firstOrNull { it.districtIndex == 2 } ?: proceduralIslands[2 % proceduralIslands.size]
        val scrapyardIsland = proceduralIslands.firstOrNull { it.districtIndex == 3 } ?: proceduralIslands[3 % proceduralIslands.size]

        // 1. Procedural Server Racks (36 racks) - Server Citadel Island & Flanks
        val chosenRacks = pickSpacedCandidates(candidateRacks, count = 36, minSeparation = 130f)
        serverRacks.addAll(chosenRacks.map { (x, y) -> ServerRackVoxelActor(x, y, posZ = 0f) })

        // 2. Procedural Trees (36 trees) - Cyber-Garden Grove Island & Flanks
        val chosenTrees = pickSpacedCandidates(candidateTrees, count = 36, minSeparation = 130f)
        trees.addAll(chosenTrees.map { (x, y) -> TreeVoxelActor(x, y, posZ = 0f) })

        // 3. High-Tier Crate Cache at Cyber-Garden Island & Procedural Crates
        val gardenCachePositions = listOf(
            Pair(gardenIsland.centerX - 60f, gardenIsland.centerY),
            Pair(gardenIsland.centerX + 60f, gardenIsland.centerY),
            Pair(gardenIsland.centerX, gardenIsland.centerY + 60f)
        )
        val gardenCrates = gardenCachePositions.map { snapToWalkable(it.first, it.second, avoidOccupied = true) }
        gardenCrates.forEach { p ->
            occupied.add(p)
            crates.add(CrateVoxelActor(p.first, p.second, posZ = 0f, containsTriviaShard = true))
        }

        // Data Vault Bunker on Citadel Island: 4 clustered server racks and 4 Trivia Shard crates
        val citadelVaultCrates = listOf(
            Pair(citadelIsland.centerX - 50f, citadelIsland.centerY - 50f),
            Pair(citadelIsland.centerX + 50f, citadelIsland.centerY - 50f),
            Pair(citadelIsland.centerX - 50f, citadelIsland.centerY + 50f),
            Pair(citadelIsland.centerX + 50f, citadelIsland.centerY + 50f)
        ).map { snapToWalkable(it.first, it.second, avoidOccupied = true) }
        citadelVaultCrates.forEach { p ->
            occupied.add(p)
            crates.add(CrateVoxelActor(p.first, p.second, posZ = 0f, containsTriviaShard = true))
        }

        val chosenCrates = pickSpacedCandidates(candidateCrates, count = 42, minSeparation = 100f)
        crates.addAll(chosenCrates.mapIndexed { idx, (x, y) -> CrateVoxelActor(x, y, posZ = 0f, containsTriviaShard = (idx < 14)) })

        // 4. Procedural Explosive Byte Barrels (32 barrels) - Scrapyard Refinery & Flanks
        val chosenBarrels = pickSpacedCandidates(candidateBarrels, count = 32, minSeparation = 120f)
        explosiveBarrels.addAll(chosenBarrels.map { (x, y) -> ExplosiveBarrelVoxelActor(x, y, posZ = 0f) })

        // 5. Central Defensive Barricades & Procedural Tech Barricades around center (3100, 3100)
        val rawCenterBarricades = listOf(
            Pair(3100f, 2720f) to true,
            Pair(3100f, 3480f) to true,
            Pair(2720f, 3100f) to false,
            Pair(3480f, 3100f) to false
        )
        val centerBarricades = rawCenterBarricades.mapNotNull { (pos, isH) ->
            val p = snapToWalkable(pos.first, pos.second, avoidOccupied = true)
            if (isPointWalkable(p.first, p.second)) {
                occupied.add(p)
                TechBarricadeActor(p.first, p.second, posZ = 0f, isHorizontal = isH)
            } else null
        }
        techBarricades.addAll(centerBarricades)

        val sortedBarricades = candidateBarricades.sortedByDescending { (x, y) -> perlinNoise.noise2D(y * 0.015f, x * 0.015f) }
        val chosenBarricades = pickSpacedCandidates(sortedBarricades, count = 24, minSeparation = 90f).toMutableList()
        if (chosenBarricades.size < 24) {
            for (cand in sortedBarricades) {
                if (chosenBarricades.size >= 24) break
                if (cand !in chosenBarricades && cand !in occupied) {
                    chosenBarricades.add(cand)
                    occupied.add(cand)
                }
            }
        }
        techBarricades.addAll(chosenBarricades.mapIndexed { idx, (x, y) ->
            TechBarricadeActor(x, y, posZ = 0f, isHorizontal = (idx % 2 == 0))
        })

        // 6. Data Relay Towers (4 towers across districts)
        val citadelTowerPos = snapToWalkable(citadelIsland.centerX, citadelIsland.centerY, avoidOccupied = true)
        val gardenTowerPos = snapToWalkable(gardenIsland.centerX, gardenIsland.centerY, avoidOccupied = true)
        val industrialTowerPos = snapToWalkable(industrialIsland.centerX, industrialIsland.centerY, avoidOccupied = true)
        val centerTowerPos = snapToWalkable(3100f, 2550f, avoidOccupied = true)
        val towerPositions = listOf(citadelTowerPos, gardenTowerPos, industrialTowerPos, centerTowerPos)
        dataRelayTowers.addAll(towerPositions.map { p ->
            occupied.add(p)
            DataRelayTowerActor(p.first, p.second, posZ = 0f)
        })

        // 7. Overclock Power Conduits (1 on each themed island)
        val conduitPlacements = listOf(
            gardenIsland to PowerUpType.MEGA_FRENZY_NUKE,
            citadelIsland to PowerUpType.OVERCHARGE_INVINCIBLE,
            industrialIsland to PowerUpType.SPEED_MAGNET,
            scrapyardIsland to PowerUpType.FREEZE_SHIELD
        )
        overclockConduits.addAll(conduitPlacements.map { (island, pType) ->
            val p = snapToWalkable(island.centerX + 70f, island.centerY - 50f, avoidOccupied = true)
            occupied.add(p)
            OverclockConduitVoxelActor(p.first, p.second, posZ = 0f, powerUpType = pType)
        })

        // 8. Dynamic Laser Barricades (Four 360f-wide Central Plaza Gates + Bridge Choke Barriers)
        // Guarding the 4 cardinal approaches to the Central CPU Hub (100% within the r <= 380f plaza)
        val cardinalLaserGates = listOf(
            LaserFenceVoxelActor(2920f, 2780f, 3280f, 2780f, posZ = 0f, onDurationMs = 3800, offDurationMs = 2200), // North Gate (360f wide)
            LaserFenceVoxelActor(2920f, 3420f, 3280f, 3420f, posZ = 0f, onDurationMs = 3800, offDurationMs = 2200), // South Gate (360f wide)
            LaserFenceVoxelActor(3420f, 2920f, 3420f, 3280f, posZ = 0f, onDurationMs = 3800, offDurationMs = 2200), // East Gate (360f wide)
            LaserFenceVoxelActor(2780f, 2920f, 2780f, 3280f, posZ = 0f, onDurationMs = 3800, offDurationMs = 2200)  // West Gate (360f wide)
        )
        cardinalLaserGates.forEach { fence ->
            if (isPointWalkable(fence.x1, fence.y1) && isPointWalkable(fence.x2, fence.y2)) {
                laserFences.add(fence)
                // Flank each pylon with protective Tech Barricade blast walls
                val isHorizontal = (fence.y1 == fence.y2)
                if (isHorizontal) {
                    val pLeft = snapToWalkable(fence.x1 - 35f, fence.y1, avoidOccupied = true)
                    val pRight = snapToWalkable(fence.x2 + 35f, fence.y2, avoidOccupied = true)
                    if (isPointWalkable(pLeft.first, pLeft.second)) {
                        occupied.add(pLeft)
                        techBarricades.add(TechBarricadeActor(pLeft.first, pLeft.second, posZ = 0f, isHorizontal = false))
                    }
                    if (isPointWalkable(pRight.first, pRight.second)) {
                        occupied.add(pRight)
                        techBarricades.add(TechBarricadeActor(pRight.first, pRight.second, posZ = 0f, isHorizontal = false))
                    }
                } else {
                    val pTop = snapToWalkable(fence.x1, fence.y1 - 35f, avoidOccupied = true)
                    val pBottom = snapToWalkable(fence.x2, fence.y2 + 35f, avoidOccupied = true)
                    if (isPointWalkable(pTop.first, pTop.second)) {
                        occupied.add(pTop)
                        techBarricades.add(TechBarricadeActor(pTop.first, pTop.second, posZ = 0f, isHorizontal = true))
                    }
                    if (isPointWalkable(pBottom.first, pBottom.second)) {
                        occupied.add(pBottom)
                        techBarricades.add(TechBarricadeActor(pBottom.first, pBottom.second, posZ = 0f, isHorizontal = true))
                    }
                }
            }
        }

        // Highway Bridge Choke Point Laser Gates across main causeways
        val bridgeLaserCandidates = listOf(
            LaserFenceVoxelActor(3020f, 2180f, 3180f, 2180f, posZ = 0f, onDurationMs = 3500, offDurationMs = 2500),
            LaserFenceVoxelActor(3020f, 4020f, 3180f, 4020f, posZ = 0f, onDurationMs = 3500, offDurationMs = 2500),
            LaserFenceVoxelActor(4020f, 3020f, 4020f, 3180f, posZ = 0f, onDurationMs = 3500, offDurationMs = 2500),
            LaserFenceVoxelActor(2180f, 3020f, 2180f, 3180f, posZ = 0f, onDurationMs = 3500, offDurationMs = 2500)
        )
        bridgeLaserCandidates.forEach { fence ->
            if (isPointWalkable(fence.x1, fence.y1) && isPointWalkable(fence.x2, fence.y2)) {
                laserFences.add(fence)
            }
        }

        // 9. District Bounty Beacons (1 in each themed island)
        val beaconPlacements = listOf(
            gardenIsland to "CYBER-GARDEN GROVE",
            citadelIsland to "QUANTUM SERVER CITADEL",
            industrialIsland to "SOUTH INDUSTRIAL DEPOT",
            scrapyardIsland to "SCRAPYARD REFINERY"
        )
        bountyBeacons.addAll(beaconPlacements.map { (island, name) ->
            val p = snapToWalkable(island.centerX - 70f, island.centerY + 50f, avoidOccupied = true)
            occupied.add(p)
            BountyBeaconVoxelActor(p.first, p.second, posZ = 0f, districtName = name, targetKills = 8)
        })

        // 10. Guaranteed Armory Cache Depots with Weapon Drops (Heavy Railgun & Triple Spread)
        val railgunPos = snapToWalkable(industrialIsland.centerX - 40f, industrialIsland.centerY - 40f, avoidOccupied = true)
        occupied.add(railgunPos)
        val railgun = GunDropVoxelActor(railgunPos.first, railgunPos.second, posZ = 0f, weaponType = WeaponType.HEAVY_RAILGUN)
        gunDrops.add(railgun)

        val scatterPos = snapToWalkable(scrapyardIsland.centerX + 40f, scrapyardIsland.centerY + 40f, avoidOccupied = true)
        occupied.add(scatterPos)
        val scatterLaser = GunDropVoxelActor(scatterPos.first, scatterPos.second, posZ = 0f, weaponType = WeaponType.TRIPLE_SPREAD)
        gunDrops.add(scatterLaser)

        // 11. Locked Security Vaults (Expanded fortified tech compounds with wide laser barricades)
        val vault1Pos = snapToWalkable(gardenIsland.centerX + 180f, gardenIsland.centerY - 180f, avoidOccupied = true)
        if (isPointWalkable(vault1Pos.first, vault1Pos.second)) {
            occupied.add(vault1Pos)
            val vLeft = snapToWalkable(vault1Pos.first - 70f, vault1Pos.second, avoidOccupied = true)
            val vRight = snapToWalkable(vault1Pos.first + 70f, vault1Pos.second, avoidOccupied = true)
            val vBack = snapToWalkable(vault1Pos.first, vault1Pos.second - 70f, avoidOccupied = true)
            if (isPointWalkable(vLeft.first, vLeft.second)) techBarricades.add(TechBarricadeActor(vLeft.first, vLeft.second, posZ = 0f, isHorizontal = false))
            if (isPointWalkable(vRight.first, vRight.second)) techBarricades.add(TechBarricadeActor(vRight.first, vRight.second, posZ = 0f, isHorizontal = false))
            if (isPointWalkable(vBack.first, vBack.second)) techBarricades.add(TechBarricadeActor(vBack.first, vBack.second, posZ = 0f, isHorizontal = true))

            val crateP1 = snapToWalkable(vault1Pos.first - 25f, vault1Pos.second, avoidOccupied = true)
            val crateP2 = snapToWalkable(vault1Pos.first + 25f, vault1Pos.second, avoidOccupied = true)
            if (isPointWalkable(crateP1.first, crateP1.second)) crates.add(CrateVoxelActor(crateP1.first, crateP1.second, posZ = 0f, containsTriviaShard = true))
            if (isPointWalkable(crateP2.first, crateP2.second)) crates.add(CrateVoxelActor(crateP2.first, crateP2.second, posZ = 0f, containsTriviaShard = true))

            val pGate1 = snapToWalkable(vault1Pos.first - 65f, vault1Pos.second + 70f, avoidOccupied = false)
            val pGate2 = snapToWalkable(vault1Pos.first + 65f, vault1Pos.second + 70f, avoidOccupied = false)
            if (isPointWalkable(pGate1.first, pGate1.second) && isPointWalkable(pGate2.first, pGate2.second)) {
                laserFences.add(LaserFenceVoxelActor(pGate1.first, pGate1.second, pGate2.first, pGate2.second, posZ = 0f, onDurationMs = 3200, offDurationMs = 2400))
            }
        }

        val vault2Pos = snapToWalkable(scrapyardIsland.centerX - 180f, scrapyardIsland.centerY + 180f, avoidOccupied = true)
        if (isPointWalkable(vault2Pos.first, vault2Pos.second)) {
            occupied.add(vault2Pos)
            val vLeft = snapToWalkable(vault2Pos.first - 70f, vault2Pos.second, avoidOccupied = true)
            val vRight = snapToWalkable(vault2Pos.first + 70f, vault2Pos.second, avoidOccupied = true)
            val vBack = snapToWalkable(vault2Pos.first, vault2Pos.second + 70f, avoidOccupied = true)
            if (isPointWalkable(vLeft.first, vLeft.second)) techBarricades.add(TechBarricadeActor(vLeft.first, vLeft.second, posZ = 0f, isHorizontal = false))
            if (isPointWalkable(vRight.first, vRight.second)) techBarricades.add(TechBarricadeActor(vRight.first, vRight.second, posZ = 0f, isHorizontal = false))
            if (isPointWalkable(vBack.first, vBack.second)) techBarricades.add(TechBarricadeActor(vBack.first, vBack.second, posZ = 0f, isHorizontal = true))

            val crateP1 = snapToWalkable(vault2Pos.first - 25f, vault2Pos.second, avoidOccupied = true)
            val crateP2 = snapToWalkable(vault2Pos.first + 25f, vault2Pos.second, avoidOccupied = true)
            if (isPointWalkable(crateP1.first, crateP1.second)) crates.add(CrateVoxelActor(crateP1.first, crateP1.second, posZ = 0f, containsTriviaShard = true))
            if (isPointWalkable(crateP2.first, crateP2.second)) crates.add(CrateVoxelActor(crateP2.first, crateP2.second, posZ = 0f, containsTriviaShard = true))

            val pGate1 = snapToWalkable(vault2Pos.first - 65f, vault2Pos.second - 70f, avoidOccupied = false)
            val pGate2 = snapToWalkable(vault2Pos.first + 65f, vault2Pos.second - 70f, avoidOccupied = false)
            if (isPointWalkable(pGate1.first, pGate1.second) && isPointWalkable(pGate2.first, pGate2.second)) {
                laserFences.add(LaserFenceVoxelActor(pGate1.first, pGate1.second, pGate2.first, pGate2.second, posZ = 0f, onDurationMs = 3200, offDurationMs = 2400))
            }
        }

        cachedWalkableList = walkableCells.toList()
        bakeChunkStaticProps()

        // Register actors with actorManager
        runCatching {
            actorManager.add(serverRacks)
            actorManager.add(trees)
            actorManager.add(crates)
            actorManager.add(dataRelayTowers)
            actorManager.add(techBarricades)
            actorManager.add(explosiveBarrels)
            actorManager.add(overclockConduits)
            actorManager.add(laserFences)
            actorManager.add(bountyBeacons)
            actorManager.add(gunDrops)
        }
    }

    fun handleGamepadButton(button: GamepadButton) {
        val isNavButton = when (button) {
            GamepadButton.DPAD_UP, GamepadButton.DPAD_DOWN,
            GamepadButton.DPAD_LEFT, GamepadButton.DPAD_RIGHT,
            GamepadButton.LEFT_SHOULDER, GamepadButton.RIGHT_SHOULDER -> true
            else -> false
        }
        if (actionCooldownMs > 0 && !isNavButton) return

        when (_sessionState.value) {
            GameSessionState.STARTUP -> {
                when (button) {
                    GamepadButton.DPAD_UP -> {
                        if (!_isStartupLeaderboardVisible.value) {
                            moveStartupMenuUp()
                            soundPlayer.playSfx(SoundEffect.LASER_PEW)
                        }
                    }
                    GamepadButton.DPAD_DOWN -> {
                        if (!_isStartupLeaderboardVisible.value) {
                            moveStartupMenuDown()
                            soundPlayer.playSfx(SoundEffect.LASER_PEW)
                        }
                    }
                    GamepadButton.RIGHT_TRIGGER, GamepadButton.SOUTH, GamepadButton.START -> {
                        actionCooldownMs = 220
                        confirmStartupMenuSelection()
                    }
                    GamepadButton.EAST -> {
                        if (_isStartupLeaderboardVisible.value) {
                            actionCooldownMs = 220
                            closeStartupLeaderboard()
                            soundPlayer.playSfx(SoundEffect.GEM_CHIME)
                        }
                    }
                    GamepadButton.WEST -> {
                        actionCooldownMs = 220
                        openStartupBriefing()
                        soundPlayer.playSfx(SoundEffect.GEM_CHIME)
                    }
                    GamepadButton.NORTH -> {
                        actionCooldownMs = 220
                        toggleStartupLeaderboard()
                        soundPlayer.playSfx(SoundEffect.GEM_CHIME)
                    }
                    else -> {}
                }
            }
            GameSessionState.ATTRACT -> {
                when (button) {
                    GamepadButton.WEST -> selectArchetype(PlayerArchetype.CYBER_CODER)
                    GamepadButton.NORTH -> selectArchetype(PlayerArchetype.KOTLIN_BOT)
                    GamepadButton.EAST -> selectArchetype(PlayerArchetype.ARCH_DEV)
                    GamepadButton.START, GamepadButton.SOUTH -> startBriefing()
                    GamepadButton.SELECT -> startBriefing()
                    else -> {}
                }
            }
            GameSessionState.BRIEFING -> {
                when (button) {
                    GamepadButton.START, GamepadButton.SOUTH, GamepadButton.EAST -> {
                        actionCooldownMs = 220
                        dismissBriefing()
                    }
                    GamepadButton.DPAD_RIGHT, GamepadButton.RIGHT_SHOULDER -> nextBriefingSlide()
                    GamepadButton.DPAD_LEFT, GamepadButton.LEFT_SHOULDER -> prevBriefingSlide()
                    else -> {}
                }
            }
            GameSessionState.TRIVIA_MODAL -> {
                _perkSelectionOptions.value?.let { perks ->
                    when (button) {
                        GamepadButton.SOUTH -> if (perks.isNotEmpty()) selectVersionPerk(perks[0])
                        GamepadButton.EAST -> if (perks.size > 1) selectVersionPerk(perks[1])
                        GamepadButton.WEST -> if (perks.size > 2) selectVersionPerk(perks[2])
                        else -> {}
                    }
                    return
                }

                if (_triviaLockoutRemainingMs.value > 0 || _triviaRevealedAnswerIndex.value != null) return

                when (button) {
                    GamepadButton.SOUTH -> submitTriviaAnswer(0)
                    GamepadButton.EAST -> submitTriviaAnswer(1)
                    GamepadButton.WEST -> submitTriviaAnswer(2)
                    GamepadButton.NORTH -> submitTriviaAnswer(3)
                    else -> {}
                }
            }
            GameSessionState.PLAYING -> {
                when (button) {
                    GamepadButton.START -> {
                        actionCooldownMs = 250
                        pauseGame()
                    }
                    GamepadButton.SELECT -> {
                        actionCooldownMs = 250
                        startBriefing(isPausedFromPlaying = true)
                    }
                    GamepadButton.LEFT_TRIGGER -> {
                        triggerUltimateAbility()
                    }
                    else -> {}
                }
            }
            GameSessionState.PAUSED -> {
                when (button) {
                    GamepadButton.START, GamepadButton.SOUTH, GamepadButton.RIGHT_TRIGGER -> {
                        actionCooldownMs = 250
                        resumeGame()
                    }
                    GamepadButton.EAST, GamepadButton.SELECT -> {
                        actionCooldownMs = 250
                        quitToStartup()
                    }
                    else -> {}
                }
            }
            GameSessionState.ROUND_OVER -> {
                if (roundOverInputCooldownMs > 0) return
                when (button) {
                    GamepadButton.SOUTH, GamepadButton.RIGHT_TRIGGER, GamepadButton.START -> {
                        actionCooldownMs = 250
                        openStartupLeaderboard()
                    }
                    else -> {}
                }
            }
            else -> {}
        }
    }

    private fun spawnGems(count: Int) {
        val newGems = mutableListOf<GemVoxelActor>()
        val step = 100f
        val gridMin = 100f
        val walkableList = walkableCells.toList()
        for (i in 0 until count) {
            val cell = if (walkableList.isNotEmpty()) walkableList.random() else Pair(30, 30)
            val gx = (gridMin + cell.first * step + Random.nextInt(-35, 35)).coerceIn(120f, 6080f)
            val gy = (gridMin + cell.second * step + Random.nextInt(-35, 35)).coerceIn(120f, 6080f)
            val gz = cellHeights[cell] ?: 0f
            newGems.add(GemVoxelActor(gx, gy, posZ = gz))
        }
        gems.addAll(newGems)
        runCatching { actorManager.add(newGems) }
    }

    fun spawnSingleBug(type: BugType? = null) {
        val selectedType = type ?: selectProgressiveBugType()
        val step = 100f
        val gridMin = 100f
        val walkableList = if (cachedWalkableList.isNotEmpty()) cachedWalkableList else walkableCells.toList().also { cachedWalkableList = it }
        var chosenCell: Pair<Int, Int>? = null
        val px = player.posX
        val py = player.posY
        val wantTactical = Random.nextFloat() < 0.75f
        if (walkableList.isNotEmpty()) {
            for (attempt in 0 until 14) {
                val candidate = walkableList.random()
                val wx = gridMin + candidate.first * step
                val wy = gridMin + candidate.second * step
                val d = distance(px, py, wx, wy)
                if (wantTactical && d in 420f..1150f) {
                    chosenCell = candidate
                    break
                } else if (!wantTactical && d > 400f) {
                    chosenCell = candidate
                    break
                } else if (chosenCell == null && d > 400f) {
                    chosenCell = candidate
                }
            }
        }
        val cell = chosenCell ?: if (walkableList.isNotEmpty()) walkableList.random() else Pair(30, 30)

        val bx = (gridMin + cell.first * step + Random.nextInt(-25, 25)).coerceIn(120f, 6080f)
        val by = (gridMin + cell.second * step + Random.nextInt(-25, 25)).coerceIn(120f, 6080f)
        val bz = cellHeights[cell] ?: 0f
        val bug = BugHazardActor(bx, by, posZ = bz, bugType = selectedType)
        bug.canMoveTo = ::isPointWalkable
        bugs.add(bug)
        runCatching { actorManager.add(bug) }
    }

    private fun spawnBugs(count: Int) {
        for (i in 0 until count) {
            spawnSingleBug()
        }
    }

    private fun emitKotlinCrestCuboids(time: Float): List<VoxelCuboid> {
        val list = mutableListOf<VoxelCuboid>()
        val cx = 3100f
        val cy = 3100f
        val hoverZ = 32f + sin(time * 3f) * 4f
        val pulse = (sin(time * 4f) * 0.5f + 0.5f)
        val alpha = 0.80f + 0.20f * pulse

        // Holographic Base Emitter Rings on CPU Core Floor (flush with flat walkable floor at Z = 0f)
        list.add(VoxelCuboid(cx, cy, -6f, 54f, 54f, 6f, Color(0xFF1E2838), isFloor = true))
        list.add(VoxelCuboid(cx, cy, -3f, 38f, 38f, 3f, Color(0xFF00E5FF).copy(alpha = alpha), isFloor = true))
        list.add(VoxelCuboid(cx, cy, -1f, 22f, 22f, 1f, Color(0xFFFFD600).copy(alpha = alpha), isFloor = true))

        // Vertical Hologram Projector Beam (semi-transparent, projecting upward from Z = 0f)
        list.add(VoxelCuboid(cx, cy, 0f, 10f, 10f, hoverZ, Color(0x337F52FF)))

        // Kotlin "K" Spine (Left Column, height 36 units)
        list.add(VoxelCuboid(cx - 10f, cy, hoverZ, 8f, 8f, 12f, Color(0xFF7F52FF).copy(alpha = alpha)))
        list.add(VoxelCuboid(cx - 10f, cy, hoverZ + 12f, 8f, 8f, 12f, Color(0xFF9C27B0).copy(alpha = alpha)))
        list.add(VoxelCuboid(cx - 10f, cy, hoverZ + 24f, 8f, 8f, 12f, Color(0xFFC711E1).copy(alpha = alpha)))

        // Center Junction
        list.add(VoxelCuboid(cx - 2f, cy, hoverZ + 14f, 8f, 8f, 8f, Color(0xFFAB47BC).copy(alpha = alpha)))

        // Upper Diagonal Arm (Orange/Amber gradient)
        list.add(VoxelCuboid(cx + 6f, cy, hoverZ + 22f, 8f, 8f, 8f, Color(0xFFFF5722).copy(alpha = alpha)))
        list.add(VoxelCuboid(cx + 14f, cy, hoverZ + 28f, 8f, 8f, 10f, Color(0xFFFF9800).copy(alpha = alpha)))

        // Lower Diagonal Arm (Violet/Blue gradient)
        list.add(VoxelCuboid(cx + 6f, cy, hoverZ + 8f, 8f, 8f, 8f, Color(0xFF7F52FF).copy(alpha = alpha)))
        list.add(VoxelCuboid(cx + 14f, cy, hoverZ, 8f, 8f, 8f, Color(0xFF3F51B5).copy(alpha = alpha)))

        // Crown Diode Beacon
        list.add(VoxelCuboid(cx + 2f, cy, hoverZ + 40f, 6f, 6f, 6f, Color(0xFFFFD600).copy(alpha = alpha)))

        return list
    }

    fun emitVoxelCuboids(): List<VoxelCuboid> = getAllVoxelCuboids()

    fun getAllVoxelCuboids(): List<VoxelCuboid> {
        cachedVisibleFloor.clear()
        cachedVisibleDynamic.clear()
        cachedResultList.clear()

        // Lazy-populate chunks if floor tiles exist but chunks were not populated
        if (arenaChunks.all { it.floorCuboids.isEmpty() } && proceduralFloorTiles.isNotEmpty()) {
            for (tile in proceduralFloorTiles) {
                getChunk(tile.x, tile.y)?.floorCuboids?.add(tile)
            }
            for (trace in proceduralFloorTraces) {
                getChunk(trace.x, trace.y)?.floorCuboids?.add(trace.cachedCuboid)
            }
            bakeChunkStaticProps()
        }

        // 1. Chunks (Floor tiles, Traces, and Pre-baked Static Props)
        for (i in arenaChunks.indices) {
            val chunk = arenaChunks[i]
            if (isChunkInViewport(chunk)) {
                cachedVisibleFloor.addAll(chunk.floorCuboids)
                cachedVisibleDynamic.addAll(chunk.staticPropCuboids)
            }
        }

        // 2. Central CPU Core Kotlin "K" Voxel Crest (at 3100, 3100)
        if (isInView(3100f, 3100f, 0f, 120f)) {
            cachedVisibleDynamic.addAll(emitKotlinCrestCuboids(arenaPulseTime))
        }

        // 3. Holographic Elevator Extraction Pad
        elevatorPad?.let { pad ->
            if (isInView(pad.posX, pad.posY, pad.posZ, 120f)) {
                cachedVisibleDynamic.addAll(pad.emitVoxelCuboids())
            }
        }

        // 4. Destructible Crates
        for (i in crates.indices) {
            val crate = crates[i]
            if (!crate.isDestroyed && isInView(crate.posX, crate.posY, crate.posZ, 60f)) {
                cachedVisibleDynamic.addAll(crate.emitVoxelCuboids())
            }
        }

        // 5. Explosive Byte Barrels
        for (i in explosiveBarrels.indices) {
            val barrel = explosiveBarrels[i]
            if (!barrel.isDestroyed && !barrel.isDetonated && isInView(barrel.posX, barrel.posY, barrel.posZ, 60f)) {
                cachedVisibleDynamic.addAll(barrel.emitVoxelCuboids())
            }
        }

        // 6. Dropped Trivia Shards & Gun Drops
        for (i in triviaShards.indices) {
            val shard = triviaShards[i]
            if (!shard.isCollected && isInView(shard.posX, shard.posY, margin = 50f)) {
                cachedVisibleDynamic.addAll(shard.emitVoxelCuboids())
            }
        }
        for (i in gunDrops.indices) {
            val drop = gunDrops[i]
            if (!drop.isCollected && isInView(drop.posX, drop.posY, drop.posZ, 50f)) {
                cachedVisibleDynamic.addAll(drop.emitVoxelCuboids())
            }
        }

        // 7. Gems
        for (i in gems.indices) {
            val gem = gems[i]
            if (isInView(gem.posX, gem.posY, gem.posZ, 50f)) {
                cachedVisibleDynamic.addAll(gem.emitVoxelCuboids())
            }
        }

        // 8. Turrets & Decoys
        for (i in turrets.indices) {
            val turret = turrets[i]
            if (isInView(turret.posX, turret.posY, margin = 70f)) {
                cachedVisibleDynamic.addAll(turret.emitVoxelCuboids())
            }
        }
        for (i in decoys.indices) {
            val decoy = decoys[i]
            if (isInView(decoy.posX, decoy.posY, margin = 70f)) {
                cachedVisibleDynamic.addAll(decoy.emitVoxelCuboids())
            }
        }

        // 9. Companion Drone
        drone?.let { d ->
            if (isInView(d.posX, d.posY, d.posZ, 60f)) {
                cachedVisibleDynamic.addAll(d.emitVoxelCuboids())
            }
        }

        // 10. Bugs
        for (i in bugs.indices) {
            val bug = bugs[i]
            if (bug.hp > 0 && isBugInView(bug, 60f)) {
                cachedVisibleDynamic.addAll(bug.emitVoxelCuboids())
            }
        }

        // 11. Boss Titan
        boss?.let { b ->
            if (!b.isDefeated && isBossInView(b, 140f)) {
                cachedVisibleDynamic.addAll(b.emitVoxelCuboids())
            }
        }

        // 12. Projectiles
        for (i in projectiles.indices) {
            val proj = projectiles[i]
            if (!proj.isDestroyed && isInView(proj.posX, proj.posY, margin = 50f)) {
                cachedVisibleDynamic.addAll(proj.emitVoxelCuboids())
            }
        }

        // 13. Shatter Debris Particles (direct indexed iteration, zero .toList() allocation)
        synchronized(debrisParticles) {
            for (i in debrisParticles.indices) {
                val p = debrisParticles[i]
                if (isInView(p.x, p.y, p.z, 40f)) {
                    val alpha = (p.lifeMs.toFloat() / p.maxLifeMs.toFloat()).coerceIn(0f, 1f)
                    cachedVisibleDynamic.add(
                        VoxelCuboid(
                            x = p.x,
                            y = p.y,
                            z = p.z,
                            sizeX = p.size,
                            sizeY = p.size,
                            sizeZ = p.size,
                            baseColor = p.color.copy(alpha = alpha)
                        )
                    )
                }
            }
        }

        // 14. Player
        cachedVisibleDynamic.addAll(player.emitVoxelCuboids())

        // 15. Volumetric Cyber-Clouds along the Horizon Perimeter (only when intersecting viewport)
        val cloudClusters = 36
        val twoPi = 6.2831853f
        val px = player.posX
        val py = player.posY
        for (i in 0 until cloudClusters) {
            val angle = (i * twoPi / cloudClusters) + cloudAnimTime * (if (i % 2 == 0) 0.5f else -0.35f)
            val rad = 3100f + sin(i * 1.6f + cloudAnimTime * 1.5f) * 220f
            val cx = px + cos(angle) * rad
            val cy = py + sin(angle) * rad
            val cz = 14f + sin(i.toFloat() + cloudAnimTime) * 14f
            val size = 110f + (i % 4) * 26f
            val height = 28f + (i % 3) * 10f

            if (isInView(cx, cy, cz, margin = size)) {
                val cloudColor = when (i % 3) {
                    0 -> Color(0x4400E5FF)
                    1 -> Color(0x55E0F7FA)
                    else -> Color(0x387C4DFF)
                }
                cachedVisibleDynamic.add(
                    VoxelCuboid(
                        x = cx,
                        y = cy,
                        z = cz,
                        sizeX = size,
                        sizeY = size,
                        sizeZ = height,
                        baseColor = cloudColor
                    )
                )
            }
        }

        cachedVisibleDynamic.sortBy { it.depth }
        cachedResultList.addAll(cachedVisibleFloor)
        cachedResultList.addAll(cachedVisibleDynamic)
        return cachedResultList
    }

    fun getPlayerPosition(): Pair<Float, Float> = Pair(player.posX, player.posY)

    private fun distance(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x1 - x2
        val dy = y1 - y2
        return sqrt(dx * dx + dy * dy)
    }

    companion object {
        const val DEFAULT_ZOOM_MULTIPLIER = 1.95f

        fun computeWorldSeed(handle: String, floor: Int = 1): Long {
            val clean = handle.trim().ifBlank { "OPERATOR" }
            var hash = -0x340d631b7bdddcdbL // 0xcbf29ce484222325UL.toLong()
            for (c in clean) {
                hash = hash xor c.code.toLong()
                hash *= 0x100000001b3L
            }
            return hash xor (floor.toLong() * -0x61c8864680b583ebL)
        }
    }
}
