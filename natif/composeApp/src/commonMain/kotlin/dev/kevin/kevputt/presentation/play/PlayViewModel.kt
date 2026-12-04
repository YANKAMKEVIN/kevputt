package dev.kevin.kevputt.presentation.play

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.kevin.kevputt.domain.bot.Caddie
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.game.Advance
import dev.kevin.kevputt.domain.game.Phase
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.RoundConfig
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.domain.game.ScoreName
import dev.kevin.kevputt.domain.game.Scoring
import dev.kevin.kevputt.domain.game.Settled
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.geometry.dist
import dev.kevin.kevputt.domain.model.GuideLength
import dev.kevin.kevputt.domain.model.Settings
import dev.kevin.kevputt.domain.physics.SimEvent
import dev.kevin.kevputt.domain.physics.Simulation
import dev.kevin.kevputt.domain.usecase.FinishRoundUseCase
import dev.kevin.kevputt.domain.usecase.KeepRoundUseCase
import dev.kevin.kevputt.domain.usecase.LoadRoundUseCase
import dev.kevin.kevputt.domain.usecase.ObserveSaveUseCase
import dev.kevin.kevputt.domain.usecase.RecordHoleUseCase
import dev.kevin.kevputt.presentation.AppConfig
import dev.kevin.kevputt.presentation.feedback.GameFeedback
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import dev.kevin.kevputt.presentation.navigation.PlayLaunch
import dev.kevin.kevputt.presentation.navigation.RoundSummary
import dev.kevin.kevputt.presentation.navigation.Route
import dev.kevin.kevputt.presentation.session.PlayerSession
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/** Dépendances de l'écran de jeu. */
class PlayDeps(
    val observeSave: ObserveSaveUseCase,
    val loadRound: LoadRoundUseCase,
    val keepRound: KeepRoundUseCase,
    val recordHole: RecordHoleUseCase,
    val finishRound: FinishRoundUseCase,
    val session: PlayerSession,
    val navigator: AppNavigator,
    val feedback: GameFeedback,
    val config: AppConfig,
    /** Où le caddie réfléchit (calcul lourd, hors du fil de l'interface). */
    val caddieDispatcher: CoroutineDispatcher = Dispatchers.Default,
)

/** Ce que la scène dessine pour la visée : direction, puissance et guide de trajectoire. */
class AimView(
    val angle: Double,
    val power: Double,
    val preview: List<Vec>,
)

/**
 * Écran de jeu, comme `PlayScreen` du web : boucle de jeu, visée, bandeaux, fin de trou, pause.
 * La scène est lue à chaque image par le peintre ; [frame] compte les images pour la redessiner.
 */
@Suppress("TooManyFunctions")
class PlayViewModel(
    launch: PlayLaunch,
    private val deps: PlayDeps,
) : ViewModel() {
    val round: Round = start(launch)
    val camera = Camera()
    val fx = Fx()
    val aim = AimController()

    /** Image courante (le peintre la lit pour se redessiner). */
    var frame by mutableLongStateOf(0L)
        private set

    /** Animation de la balle qui tombe dans la coupe (0 → 1). */
    var sink = 0.0
        private set

    /** Âge (s) du dernier choc de chaque champignon. */
    var bumperHits = DoubleArray(0)
        private set

    private val _ui = MutableStateFlow(PlayUiState())
    val ui: StateFlow<PlayUiState> = _ui.asStateFlow()

    /** Réveille la boucle d'images des parcours automatisés quand quelque chose bouge. */
    private val _wake = MutableStateFlow(0L)
    val wake: StateFlow<Long> = _wake.asStateFlow()

    private var intro = 0.0
    private var bannerLeft = 0.0
    private var toastLeft = 0.0
    private var holeEndShown = false
    private var finished = false
    private var caddieBusy = false
    private val caddies = HashMap<String, Caddie>()
    private var previewKey = ""
    private var preview: List<Vec> = emptyList()

    val settings: Settings get() = deps.observeSave().value.settings

    /** Mode des parcours automatisés : la boucle d'images s'endort quand rien ne bouge. */
    val fast: Boolean get() = deps.config.fast

    init {
        beginHole()
        deps.keepRound(round.snapshot())
    }

    private fun start(launch: PlayLaunch): Round =
        when (launch) {
            PlayLaunch.Resume -> deps.loadRound() ?: fallback()
            is PlayLaunch.New -> {
                val players = deps.session.players(deps.observeSave().value.names)
                Round(RoundConfig(launch.mode, launch.holeIds, players))
            }
        }

    /** Partie à reprendre devenue illisible : on retourne au titre (un trou d'entraînement tient la place). */
    private fun fallback(): Round {
        deps.navigator.home()
        val players = deps.session.players(deps.observeSave().value.names)
        return Round(RoundConfig(RoundMode.TROU, listOf(Course.holes.first().id), players))
    }

    fun onEvent(event: PlayEvent) {
        when (event) {
            PlayEvent.PauseClicked, PlayEvent.Backgrounded -> pause()
            PlayEvent.ResumeClicked -> resume()
            PlayEvent.SettingsClicked -> deps.navigator.open(Route.Settings)
            PlayEvent.QuitClicked -> quit()
            PlayEvent.OverviewToggled -> toggleOverview()
            PlayEvent.NextClicked -> next()
            PlayEvent.BackPressed -> if (_ui.value.paused) resume() else pause()
            PlayEvent.CaddieShot -> caddieShot()
        }
        poke()
    }

    /** Taille de la zone de jeu (dp). */
    fun resize(
        w: Double,
        h: Double,
    ) {
        camera.resize(w, h)
        camera.follow(round.ball.pos, snap = true)
        poke()
    }

    // ---- Visée au doigt (coordonnées en dp). ----

    fun aimDown(
        x: Double,
        y: Double,
    ) {
        hideBanner()
        aim.down(x, y)
        poke()
    }

    fun aimMove(
        x: Double,
        y: Double,
    ) {
        aim.move(x, y)
        poke()
    }

    fun aimUp(
        x: Double,
        y: Double,
    ) {
        aim.up(x, y)?.let(::shoot)
        poke()
    }

    fun aimCancel() {
        aim.cancel()
        poke()
    }

    /** Visée en cours, avec le guide de trajectoire selon les réglages. */
    fun aimView(): AimView? {
        val a = aim.aim ?: return null
        if (round.phase != Phase.AIM) return null
        val guide = settings.guide
        if (guide == GuideLength.AUCUN) {
            preview = emptyList()
        } else {
            val key = "${(a.angle * KEY_SCALE).toLong()}:${(a.power * KEY_SCALE).toLong()}:$guide"
            if (key != previewKey) {
                previewKey = key
                val maxT = if (guide == GuideLength.LONG) LONG_GUIDE else SHORT_GUIDE
                preview = Simulation.previewPath(round.compiled, round.ballNow(), a.angle, a.power, maxT)
            }
        }
        return AimView(a.angle, a.power, preview)
    }

    // ---- Boucle ----

    /** Une image : `rawDt` en secondes depuis la précédente. */
    fun frame(rawDt: Double) {
        val dt = min(MAX_DT, max(0.0, rawDt))
        if (!_ui.value.paused) update(dt * deps.config.speed, dt)
        frame++
    }

    /** Vrai tant que quelque chose bouge (la boucle des parcours automatisés s'endort sinon). */
    val isAnimating: Boolean
        get() {
            val u = _ui.value
            return !u.paused &&
                (
                    round.phase == Phase.ROLLING ||
                        (round.phase == Phase.HOLED && !holeEndShown) ||
                        fx.count > 0 || u.banner != null || u.toast != null || intro > 0 ||
                        camera.isMoving || aim.isActive
                )
        }

    private fun update(
        dt: Double,
        realDt: Double,
    ) {
        if (intro > 0) intro -= dt
        val canAim = aimable()
        aim.enabled = canAim
        val res = round.tick(dt)
        res.events.forEach(::onSimEvent)
        for (i in bumperHits.indices) bumperHits[i] += dt
        when (res.settled) {
            Settled.WATER -> toast(ToastKind.WATER)
            Settled.PICKED_UP -> toast(ToastKind.PICKED_UP)
            else -> Unit
        }
        if (res.settled != null && round.phase == Phase.AIM) deps.keepRound(round.snapshot())
        if (round.phase == Phase.HOLED) {
            sink = min(1.0, sink + dt * SINK_RATE)
            if (sink >= 1 && !holeEndShown) {
                holeEndShown = true
                holeEnd()
            }
        }
        if (intro <= INTRO_AIM || round.phase != Phase.AIM) camera.follow(round.ball.pos)
        camera.update(dt / max(1.0, deps.config.speed))
        fx.update(dt)
        tickTimers(realDt)
        refreshHud(canAim)
    }

    private fun tickTimers(dt: Double) {
        if (bannerLeft > 0) {
            bannerLeft -= dt
            if (bannerLeft <= 0) hideBanner()
        }
        if (toastLeft > 0) {
            toastLeft -= dt
            if (toastLeft <= 0) _ui.update { it.copy(toast = null) }
        }
    }

    private fun onSimEvent(e: SimEvent) {
        val f = deps.feedback
        val pal = Palettes[round.hole.world]
        when (e) {
            is SimEvent.Wall -> {
                f.wall(e.force)
                if (e.force > WALL_BURST) fx.burst(e.at, Palettes.PAPER, WALL_DOTS, WALL_SPEED * e.force)
            }
            is SimEvent.BumperHit -> {
                f.bumper()
                fx.ring(e.at, pal.bumperTop, BUMPER_RING)
                val i = round.hole.bumpers.indexOfFirst { dist(it.c, e.at) < 1 }
                if (i >= 0) bumperHits[i] = 0.0
            }
            is SimEvent.PortalJump -> {
                f.portal()
                fx.ring(e.from, PORTAL_GLOW, PORTAL_RING)
                fx.ring(e.to, PORTAL_GLOW, PORTAL_RING)
            }
            is SimEvent.Star -> {
                f.star()
                fx.stars(e.at)
            }
            is SimEvent.Sink -> {
                f.sink()
                fx.confetti(e.at, CONFETTI, if (round.card.strokes == 1) ACE_CONFETTI else CONFETTI_COUNT)
            }
            is SimEvent.Water -> {
                f.water()
                fx.splash(e.at)
            }
            is SimEvent.Lip -> f.lip()
        }
    }

    // ---- Actions ----

    private fun shoot(a: AimInput) {
        if (_ui.value.paused || round.phase != Phase.AIM || !aim.enabled) return
        if (round.shoot(a.angle, a.power)) {
            deps.feedback.putt(a.power)
            camera.overview = false
            _ui.update { it.copy(overview = false) }
            refreshHud(false)
        }
    }

    private fun caddieShot() {
        if (caddieBusy || _ui.value.paused || round.phase != Phase.AIM || _ui.value.holeEnd != null) return
        caddieBusy = true
        hideBanner()
        val def = round.hole
        val start = round.ballNow()
        viewModelScope.launch {
            val plan =
                withContext(deps.caddieDispatcher) {
                    caddies.getOrPut(def.id) { Caddie(Round.compiledHole(def)) }.plan(start, CADDIE_EFFORT)
                }
            caddieBusy = false
            if (round.hole.id == def.id && round.phase == Phase.AIM) {
                intro = 0.0
                aim.enabled = true
                shoot(AimInput(plan.angle, plan.power))
            }
            poke()
        }
    }

    private fun toggleOverview() {
        camera.overview = !camera.overview
        _ui.update { it.copy(overview = camera.overview) }
    }

    private fun pause() {
        if (_ui.value.paused || finished) return
        aim.cancel()
        _ui.update { it.copy(paused = true, canAim = false) }
    }

    private fun resume() {
        _ui.update { it.copy(paused = false) }
        // La boucle peut rester endormie (mode rapide, balle au repos) : la visée se rouvre ici.
        refreshHud(aimable())
    }

    private fun aimable() = round.phase == Phase.AIM && intro <= INTRO_AIM && _ui.value.holeEnd == null && !finished

    private fun quit() {
        // La partie reste mise de côté au dernier coup joué : « Reprendre » au titre.
        _ui.update { it.copy(paused = false) }
        deps.feedback.music(null)
        deps.navigator.home()
    }

    private fun beginHole() {
        val def = round.hole
        camera.setHole(def.size.w, def.size.h)
        camera.overview = false
        sink = 0.0
        holeEndShown = false
        bumperHits = DoubleArray(def.bumpers.size) { HIT_IDLE }
        deps.feedback.music(def.world)
        // Survol : on part du trou, on redescend vers le départ.
        camera.follow(def.cup, snap = true)
        camera.follow(round.ball.pos)
        val calm = settings.calm
        intro = if (calm) CALM_INTRO else INTRO
        bannerLeft =
            if (deps.config.fast) {
                FAST_BANNER
            } else if (calm) {
                CALM_BANNER
            } else {
                BANNER
            }
        val multi = round.config.players.size > 1
        val banner = BannerUi(def.num, def.par, def.name, def.tip, round.player.name.takeIf { multi }, round.player.color)
        _ui.update { it.copy(banner = banner, overview = false, holeEnd = null) }
        refreshHud(false)
    }

    private fun holeEnd() {
        val def = round.hole
        val card = round.card
        val out = deps.recordHole(def.id, card)
        if (out.holeInOne) deps.feedback.cheer()
        deps.keepRound(round.snapshotAfterHole())
        val next =
            when {
                !round.holeFinishedByAll -> NextStep.Player(round.config.players[round.nextPlayerIndex()].name)
                round.isLastHole -> NextStep.Card
                else -> NextStep.Hole
            }
        val score = if (card.pickedUp) null else Scoring.scoreName(card.strokes, def.par)
        val over = if (score == ScoreName.OVER) card.strokes - def.par else 0
        val end = HoleEndUi(score, over, card.strokes, def.par, out.newBest, out.newStar, next)
        _ui.update { it.copy(holeEnd = end) }
    }

    private fun next() {
        if (_ui.value.holeEnd == null || finished) return
        _ui.update { it.copy(holeEnd = null) }
        if (round.advance() == Advance.OVER) {
            finished = true
            val record = deps.finishRound(round)
            val summary = RoundSummary(round.config, round.cards(), round.totals(), round.ranking(), record)
            deps.navigator.replace(Route.Results(summary))
        } else {
            beginHole()
        }
    }

    private fun hideBanner() {
        bannerLeft = 0.0
        if (_ui.value.banner != null) _ui.update { it.copy(banner = null) }
    }

    private fun toast(kind: ToastKind) {
        toastLeft = TOAST
        _ui.update { it.copy(toast = kind) }
    }

    private fun refreshHud(canAim: Boolean) {
        val def = round.hole
        val card = round.card
        val p = round.player
        _ui.update {
            it.copy(
                holeNum = def.num,
                holeName = def.name,
                par = def.par,
                holeIndex = round.holeIndex,
                holeCount = round.config.holeIds.size,
                multi = round.config.players.size > 1,
                playerName = p.name,
                playerColor = p.color,
                strokes = card.strokes,
                starOn = card.star || round.ball.starTaken,
                canAim = canAim,
            )
        }
    }

    private fun poke() {
        _wake.value++
    }

    override fun onCleared() {
        deps.feedback.music(null)
    }

    private companion object {
        const val MAX_DT = 0.05
        const val INTRO = 1.1
        const val CALM_INTRO = 0.2
        const val INTRO_AIM = 0.5
        const val BANNER = 3.2
        const val CALM_BANNER = 1.6
        const val FAST_BANNER = 0.3
        const val TOAST = 1.6
        const val SINK_RATE = 2.2
        const val HIT_IDLE = 9.0
        const val LONG_GUIDE = 1.1
        const val SHORT_GUIDE = 0.3
        const val KEY_SCALE = 1000.0
        const val CADDIE_EFFORT = 0.6
        const val WALL_BURST = 0.3
        const val WALL_DOTS = 5
        const val WALL_SPEED = 50.0
        const val BUMPER_RING = 22.0
        const val PORTAL_RING = 20.0
        const val PORTAL_GLOW = 0xFF9FE8FFL
        const val CONFETTI_COUNT = 36
        const val ACE_CONFETTI = 90
        val CONFETTI = listOf(0xFFE5604FL, 0xFFF2B544L, 0xFF6FA94FL, 0xFF8FD3FFL, 0xFFFFF8ECL)
    }
}
