package dev.kevin.kevputt.presentation

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.RoundConfig
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.presentation.navigation.AppNavigator
import dev.kevin.kevputt.presentation.navigation.GameStartGuard
import dev.kevin.kevputt.presentation.navigation.PlayLaunch
import dev.kevin.kevputt.presentation.navigation.Route
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigationTest {
    @Test
    fun `la pile ouvre, remplace, revient et repart du titre`() {
        val nav = AppNavigator()
        assertEquals(Route.Title, nav.current)
        assertFalse(nav.back())
        nav.open(Route.Islands)
        nav.open(Route.Settings)
        assertEquals(Route.Settings, nav.current)
        assertFalse(nav.lastWasPop)
        assertTrue(nav.back())
        assertTrue(nav.lastWasPop)
        assertEquals(Route.Islands, nav.current)
        nav.replace(Route.Carnet)
        assertEquals(listOf(Route.Title, Route.Carnet), nav.entries.value.map { it.route })
        nav.home(Route.Players)
        assertEquals(listOf(Route.Title, Route.Players), nav.entries.value.map { it.route })
        nav.home()
        assertEquals(listOf(Route.Title), nav.entries.value.map { it.route })
        val ids = nav.entries.value.map { it.id }
        assertEquals(ids.toSet().size, ids.size)
    }

    @Test
    fun `le garde-fou ne demande rien sans partie en cours`() {
        val started = mutableListOf<PlayLaunch>()
        var saved = false
        val guard = GameStartGuard({ saved }, { started += it })
        val grand = PlayLaunch.New(RoundMode.GRAND, Course.allHoleIds())
        guard.request(grand)
        assertEquals(listOf<PlayLaunch>(grand), started)
        assertNull(guard.pending.value)

        saved = true
        guard.request(grand)
        assertEquals(grand, guard.pending.value)
        guard.dismiss()
        assertNull(guard.pending.value)
        assertEquals(1, started.size)

        guard.request(grand)
        guard.confirm()
        assertEquals(2, started.size)
        guard.confirm()
        assertEquals(2, started.size)

        // Reprendre ne remplace rien : pas de question.
        guard.request(PlayLaunch.Resume)
        assertEquals(PlayLaunch.Resume, started.last())
    }

    @Test
    fun `le lanceur ouvre le bon parcours et ne reprend qu'une partie lisible`() {
        val env = TestEnv()
        env.starter.resume()
        assertEquals(Route.Title, env.navigator.current)

        env.starter.island(WorldId.DUNES)
        val ids = Course.world(WorldId.DUNES).holes.map { it.id }
        assertEquals(Route.Play(PlayLaunch.New(RoundMode.ILE, ids)), env.navigator.current)

        env.navigator.home()
        val hole = Course.holes[3].id
        env.starter.hole(hole)
        assertEquals(Route.Play(PlayLaunch.New(RoundMode.TROU, listOf(hole))), env.navigator.current)

        env.navigator.home()
        env.keepRound(Round(RoundConfig(RoundMode.TROU, listOf(hole), env.session.players(env.observe().value.names))).snapshot())
        env.starter.grand()
        assertEquals(Route.Title, env.navigator.current)
        assertTrue(env.starter.guard.pending.value is PlayLaunch.New)
        env.starter.guard.dismiss()
        env.starter.resume()
        assertEquals(Route.Play(PlayLaunch.Resume), env.navigator.current)
    }
}
