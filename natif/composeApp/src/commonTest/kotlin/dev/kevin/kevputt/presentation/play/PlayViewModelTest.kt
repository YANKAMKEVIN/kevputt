package dev.kevin.kevputt.presentation.play

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.game.Phase
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.RoundConfig
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.domain.model.GuideLength
import dev.kevin.kevputt.presentation.AppConfig
import dev.kevin.kevputt.presentation.TestEnv
import dev.kevin.kevputt.presentation.navigation.PlayLaunch
import dev.kevin.kevputt.presentation.navigation.Route
import dev.kevin.kevputt.presentation.withMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlayViewModelTest {
    private val first = Course.holes.first()

    private fun TestEnv.hole(id: String = first.id): PlayViewModel =
        play(PlayLaunch.New(RoundMode.TROU, listOf(id))).also {
            navigator.open(Route.Play(PlayLaunch.New(RoundMode.TROU, listOf(id))))
            it.resize(SCREEN_W, SCREEN_H)
        }

    private fun PlayViewModel.run(seconds: Double) = repeat((seconds * FPS).toInt()) { frame(1.0 / FPS) }

    private fun PlayViewModel.until(cond: () -> Boolean): Boolean {
        repeat(MAX_FRAMES) {
            if (cond()) return true
            frame(1.0 / FPS)
        }
        return cond()
    }

    /** Coups du caddie jusqu'à la fin du trou pour le joueur courant. */
    private fun PlayViewModel.caddieUntilHoleEnd() {
        repeat(MAX_SHOTS) {
            assertTrue(until { ui.value.canAim || ui.value.holeEnd != null })
            if (ui.value.holeEnd != null) return
            onEvent(PlayEvent.CaddieShot)
            assertTrue(until { round.phase != Phase.ROLLING })
        }
        assertTrue(until { ui.value.holeEnd != null })
    }

    @Test
    fun `le trou commence par le bandeau, puis la visee s'ouvre`() =
        withMain {
            val env = TestEnv()
            val vm = env.hole()
            val ui = vm.ui.value
            assertEquals(first.num, ui.holeNum)
            assertEquals(first.name, ui.holeName)
            assertEquals(first.par, ui.par)
            assertFalse(ui.multi)
            assertNotNull(ui.banner).let {
                assertEquals(first.tip, it.tip)
                assertNull(it.player)
            }
            assertFalse(ui.canAim)
            assertEquals("musique_verger", env.sounds.looping?.first)
            assertTrue(env.loadRound.exists())

            vm.run(0.7)
            assertTrue(vm.ui.value.canAim)
            vm.run(3.0)
            assertNull(vm.ui.value.banner)
            assertTrue(vm.frame > 0)
        }

    @Test
    fun `viser au doigt montre le guide puis frappe la balle`() =
        withMain {
            val env = TestEnv()
            val vm = env.hole()
            vm.run(0.7)
            vm.aimDown(180.0, 300.0)
            assertNull(vm.ui.value.banner)
            vm.aimMove(180.0, 420.0)
            val aim = assertNotNull(vm.aimView())
            assertTrue(aim.power > 0.5)
            assertTrue(aim.preview.isNotEmpty())
            assertEquals(aim.preview, vm.aimView()?.preview)
            vm.aimUp(180.0, 420.0)
            assertEquals(Phase.ROLLING, vm.round.phase)
            assertEquals(1, vm.ui.value.strokes)
            assertTrue("putt" in env.sounds.names)
            assertTrue(vm.isAnimating)
            assertNull(vm.aimView())
        }

    @Test
    fun `le guide suit les reglages`() =
        withMain {
            val env = TestEnv()
            val vm = env.hole()
            vm.run(0.7)
            vm.aimDown(180.0, 300.0)
            vm.aimMove(180.0, 400.0)
            val long = assertNotNull(vm.aimView()).preview.size
            env.updateSettings { it.copy(guide = GuideLength.COURT) }
            vm.aimMove(181.0, 401.0)
            val short = assertNotNull(vm.aimView()).preview.size
            assertTrue(short < long)
            env.updateSettings { it.copy(guide = GuideLength.AUCUN) }
            assertTrue(assertNotNull(vm.aimView()).preview.isEmpty())
            vm.aimCancel()
            assertNull(vm.aimView())
            assertEquals(Phase.AIM, vm.round.phase)
        }

    @Test
    fun `pas de visee pendant l'arrivee sur le trou`() =
        withMain {
            val env = TestEnv()
            val vm = env.hole()
            vm.frame(1.0 / FPS)
            vm.aimDown(180.0, 300.0)
            vm.aimMove(180.0, 420.0)
            vm.aimUp(180.0, 420.0)
            assertEquals(Phase.AIM, vm.round.phase)
            assertEquals(0, vm.ui.value.strokes)
        }

    @Test
    fun `un trou joue par le caddie mene a la carte de score`() =
        withMain {
            val env = TestEnv()
            val vm = env.hole()
            vm.caddieUntilHoleEnd()
            val end = assertNotNull(vm.ui.value.holeEnd)
            assertEquals(NextStep.Card, end.next)
            assertEquals(vm.round.card.strokes, end.strokes)
            assertTrue(end.newBest)
            assertEquals(
                end.strokes,
                env
                    .observe()
                    .value.records.best[first.id],
            )
            assertTrue("trou" in env.sounds.names || vm.round.card.pickedUp)
            assertTrue(vm.until { !vm.isAnimating }) // confettis et message retombent, puis la boucle dort

            vm.onEvent(PlayEvent.NextClicked)
            val results = assertIs<Route.Results>(env.navigator.current)
            assertEquals(listOf(first.id), results.summary.config.holeIds)
            assertFalse(env.loadRound.exists())
            assertEquals(
                1L,
                env
                    .observe()
                    .value.records.rounds,
            )
            vm.onEvent(PlayEvent.NextClicked)
            assertIs<Route.Results>(env.navigator.current)
        }

    @Test
    fun `a deux, chacun joue le trou a son tour`() =
        withMain {
            val env = TestEnv()
            env.session.setCount(2)
            val vm = env.hole()
            assertTrue(vm.ui.value.multi)
            assertEquals(
                "Kev",
                vm.ui.value.banner
                    ?.player,
            )
            vm.caddieUntilHoleEnd()
            assertEquals(
                NextStep.Player("Joueur 2"),
                vm.ui.value.holeEnd
                    ?.next,
            )
            // La partie mise de côté reprend au joueur suivant, sans rejouer le trou fini.
            assertEquals(1, env.loadRound()?.playerIndex)

            vm.onEvent(PlayEvent.NextClicked)
            assertNull(vm.ui.value.holeEnd)
            assertEquals("Joueur 2", vm.ui.value.playerName)
            assertEquals(
                "Joueur 2",
                vm.ui.value.banner
                    ?.player,
            )
            assertEquals(Round.PLAYER_COLORS[1], vm.ui.value.playerColor)
        }

    @Test
    fun `un parcours passe au trou suivant`() =
        withMain {
            val env = TestEnv()
            val ids = Course.worlds[0].holes.map { it.id }
            val vm = env.play(PlayLaunch.New(RoundMode.ILE, ids))
            vm.resize(SCREEN_W, SCREEN_H)
            vm.caddieUntilHoleEnd()
            assertEquals(
                NextStep.Hole,
                vm.ui.value.holeEnd
                    ?.next,
            )
            vm.onEvent(PlayEvent.NextClicked)
            assertEquals(1, vm.ui.value.holeIndex)
            assertEquals(ids.size, vm.ui.value.holeCount)
            assertEquals(Course.hole(ids[1]).name, vm.ui.value.holeName)
            assertEquals(0, vm.ui.value.strokes)
        }

    @Test
    fun `la pause arrete le temps, le retour la ferme`() =
        withMain {
            val env = TestEnv()
            val vm = env.hole()
            vm.run(0.7)
            vm.onEvent(PlayEvent.BackPressed)
            assertTrue(vm.ui.value.paused)
            assertFalse(vm.isAnimating)
            val t = vm.round.holeT
            vm.run(1.0)
            assertEquals(t, vm.round.holeT)
            vm.aimDown(180.0, 300.0)
            vm.aimMove(180.0, 420.0)
            vm.aimUp(180.0, 420.0)
            assertEquals(0, vm.ui.value.strokes)
            vm.onEvent(PlayEvent.BackPressed)
            assertFalse(vm.ui.value.paused)
            vm.onEvent(PlayEvent.Backgrounded)
            assertTrue(vm.ui.value.paused)
            vm.onEvent(PlayEvent.PauseClicked)
            assertTrue(vm.ui.value.paused)
            vm.onEvent(PlayEvent.ResumeClicked)
            assertFalse(vm.ui.value.paused)
        }

    @Test
    fun `quitter garde la partie au dernier coup et coupe la musique`() =
        withMain {
            val env = TestEnv()
            val vm = env.hole()
            vm.run(0.7)
            vm.onEvent(PlayEvent.CaddieShot)
            assertTrue(vm.until { vm.round.phase != Phase.ROLLING })
            vm.onEvent(PlayEvent.PauseClicked)
            vm.onEvent(PlayEvent.SettingsClicked)
            assertEquals(Route.Settings, env.navigator.current)
            env.navigator.back()
            vm.onEvent(PlayEvent.QuitClicked)
            assertEquals(Route.Title, env.navigator.current)
            assertNull(env.sounds.looping)
            if (vm.round.phase == Phase.AIM) {
                assertEquals(1, env.loadRound()?.card?.strokes)
            }
        }

    @Test
    fun `reprendre rouvre la partie mise de cote`() =
        withMain {
            val env = TestEnv()
            val ids = Course.worlds[0].holes.map { it.id }
            val r = Round(RoundConfig(RoundMode.ILE, ids, env.session.players(env.observe().value.names)))
            env.keepRound(r.snapshot())
            val vm = env.play(PlayLaunch.Resume)
            assertEquals(RoundMode.ILE, vm.round.config.mode)
            assertEquals(ids, vm.round.config.holeIds)
        }

    @Test
    fun `une partie illisible renvoie au titre`() =
        withMain {
            val env = TestEnv()
            env.navigator.open(Route.Play(PlayLaunch.Resume))
            env.play(PlayLaunch.Resume)
            assertEquals(Route.Title, env.navigator.current)
        }

    @Test
    fun `la vue d'ensemble s'ouvre et se referme au tir`() =
        withMain {
            val env = TestEnv()
            val vm = env.hole()
            vm.onEvent(PlayEvent.OverviewToggled)
            assertTrue(vm.ui.value.overview)
            assertTrue(vm.camera.overview)
            vm.run(0.7)
            vm.onEvent(PlayEvent.CaddieShot)
            assertFalse(vm.ui.value.overview)
            vm.onEvent(PlayEvent.OverviewToggled)
            vm.onEvent(PlayEvent.OverviewToggled)
            assertFalse(vm.ui.value.overview)
        }

    @Test
    fun `en mode rapide la reprise rouvre la visee sans attendre une image`() =
        withMain {
            val env = TestEnv(config = AppConfig(fast = true))
            val vm = env.hole()
            vm.run(1.0)
            assertTrue(vm.until { !vm.isAnimating && vm.ui.value.canAim })
            vm.onEvent(PlayEvent.BackPressed)
            assertFalse(vm.ui.value.canAim)
            vm.onEvent(PlayEvent.BackPressed)
            assertFalse(vm.ui.value.paused)
            assertTrue(vm.ui.value.canAim)
            assertFalse(vm.isAnimating)
        }

    @Test
    fun `en mode rapide le bandeau est bref et la boucle s'endort`() =
        withMain {
            val env = TestEnv(config = AppConfig(fast = true))
            val vm = env.hole()
            val before = vm.wake.value
            vm.onEvent(PlayEvent.OverviewToggled)
            assertTrue(vm.wake.value > before)
            vm.run(1.0)
            assertNull(vm.ui.value.banner)
            assertTrue(vm.until { !vm.isAnimating })
            assertTrue(vm.ui.value.canAim)
        }

    private companion object {
        const val SCREEN_W = 360.0
        const val SCREEN_H = 720.0
        const val FPS = 60
        const val MAX_FRAMES = 60 * 120
        const val MAX_SHOTS = 12
    }
}
