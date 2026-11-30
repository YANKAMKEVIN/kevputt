package dev.kevin.kevputt.presentation

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.game.HoleCard
import dev.kevin.kevputt.domain.game.Medal
import dev.kevin.kevputt.domain.game.PlayerSetup
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.RoundConfig
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.domain.game.Totals
import dev.kevin.kevputt.domain.model.GuideLength
import dev.kevin.kevputt.domain.model.Quality
import dev.kevin.kevputt.domain.model.Records
import dev.kevin.kevputt.presentation.carnet.CarnetViewModel
import dev.kevin.kevputt.presentation.islands.IslandsEvent
import dev.kevin.kevputt.presentation.islands.IslandsViewModel
import dev.kevin.kevputt.presentation.navigation.PlayLaunch
import dev.kevin.kevputt.presentation.navigation.RoundSummary
import dev.kevin.kevputt.presentation.navigation.Route
import dev.kevin.kevputt.presentation.players.PlayersEvent
import dev.kevin.kevputt.presentation.players.PlayersViewModel
import dev.kevin.kevputt.presentation.results.ResultsEvent
import dev.kevin.kevputt.presentation.results.ResultsViewModel
import dev.kevin.kevputt.presentation.settings.SettingsEvent
import dev.kevin.kevputt.presentation.settings.SettingsViewModel
import dev.kevin.kevputt.presentation.settings.Volume
import dev.kevin.kevputt.presentation.title.TitleEvent
import dev.kevin.kevputt.presentation.title.TitleViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MenuViewModelsTest {
    private fun TestEnv.title() = TitleViewModel(observe, loadRound, session, navigator, starter, config)

    private fun TestEnv.saveRound() {
        val players = session.players(observe().value.names)
        keepRound(Round(RoundConfig(RoundMode.TROU, listOf(Course.holes.first().id), players)).snapshot())
    }

    @Test
    fun `le titre suit la partie en cours, les etoiles et le nombre de joueurs`() =
        withMain {
            val env = TestEnv()
            val vm = env.title()
            assertFalse(vm.state.value.canResume)
            assertEquals("test", vm.state.value.version)
            assertEquals(Course.holes.size, vm.state.value.totalHoles)

            env.saveRepo.update { it.copy(records = Records(stars = setOf("a", "b"), rounds = 3)) }
            env.session.setCount(3)
            env.saveRound()
            val s = vm.state.value
            assertTrue(s.canResume)
            assertEquals(2, s.stars)
            assertEquals(3L, s.rounds)
            assertEquals(3, s.playerCount)

            vm.onEvent(TitleEvent.ResumeClicked)
            assertEquals(Route.Play(PlayLaunch.Resume), env.navigator.current)
        }

    @Test
    fun `le titre demande avant d'ecraser la partie en cours`() =
        withMain {
            val env = TestEnv()
            env.saveRound()
            val vm = env.title()
            vm.onEvent(TitleEvent.GrandClicked)
            assertTrue(vm.state.value.isReplaceConfirmVisible)
            assertEquals(Route.Title, env.navigator.current)
            vm.onEvent(TitleEvent.ReplaceDismissed)
            assertFalse(vm.state.value.isReplaceConfirmVisible)
            vm.onEvent(TitleEvent.GrandClicked)
            vm.onEvent(TitleEvent.ReplaceConfirmed)
            assertEquals(Route.Play(PlayLaunch.New(RoundMode.GRAND, Course.allHoleIds())), env.navigator.current)
        }

    @Test
    fun `le titre ouvre chaque menu`() =
        withMain {
            val env = TestEnv()
            val vm = env.title()
            val cases =
                listOf(
                    TitleEvent.IslandsClicked to Route.Islands,
                    TitleEvent.PlayersClicked to Route.Players,
                    TitleEvent.CarnetClicked to Route.Carnet,
                    TitleEvent.SettingsClicked to Route.Settings,
                )
            for ((event, route) in cases) {
                vm.onEvent(event)
                assertEquals(route, env.navigator.current)
                env.navigator.back()
            }
        }

    @Test
    fun `les iles fermees ne se jouent pas, les ouvertes oui`() =
        withMain {
            val env = TestEnv()
            val vm = IslandsViewModel(env.observe, env.navigator, env.starter)
            val cards = vm.state.value.islands
            assertEquals(Course.worlds.size, cards.size)
            assertTrue(cards[0].open)
            assertNull(cards[0].previousName)
            assertFalse(cards[1].open)
            assertEquals(cards[0].name, cards[1].previousName)

            val dunesHole =
                Course
                    .world(WorldId.DUNES)
                    .holes
                    .first()
                    .id
            vm.onEvent(IslandsEvent.IslandClicked(WorldId.DUNES))
            vm.onEvent(IslandsEvent.HoleClicked(dunesHole))
            assertEquals(Route.Title, env.navigator.current)

            val first = Course.worlds[0].holes.first()
            vm.onEvent(IslandsEvent.HoleClicked(first.id))
            assertEquals(Route.Play(PlayLaunch.New(RoundMode.TROU, listOf(first.id))), env.navigator.current)
            env.navigator.back()
            vm.onEvent(IslandsEvent.IslandClicked(WorldId.VERGER))
            assertEquals(RoundMode.ILE, ((env.navigator.current as Route.Play).launch as PlayLaunch.New).mode)
            env.navigator.home(Route.Islands)
            vm.onEvent(IslandsEvent.BackClicked)
            assertEquals(Route.Title, env.navigator.current)
        }

    @Test
    fun `une ile terminee ouvre la suivante et montre medailles, etoiles et record`() =
        withMain {
            val env = TestEnv()
            val verger = Course.worlds[0]
            val best = verger.holes.associate { it.id to it.par }
            env.saveRepo.update {
                it.copy(
                    records =
                        Records(
                            best = best + (verger.holes[0].id to 1),
                            stars = setOf(verger.holes[1].id),
                            bestRound =
                                mapOf("verger" to 15),
                        ),
                )
            }
            val vm = IslandsViewModel(env.observe, env.navigator, env.starter)
            val card = vm.state.value.islands[0]
            assertTrue(
                vm.state.value.islands[1]
                    .open,
            )
            assertEquals(1, card.stars)
            assertEquals(15, card.bestRound)
            assertEquals(Medal.OR, card.holes[0].medal)
            assertTrue(card.holes[1].star)

            env.saveRound()
            vm.onEvent(IslandsEvent.IslandClicked(WorldId.DUNES))
            assertTrue(vm.state.value.isReplaceConfirmVisible)
            vm.onEvent(IslandsEvent.ReplaceConfirmed)
            assertEquals(RoundMode.ILE, ((env.navigator.current as Route.Play).launch as PlayLaunch.New).mode)
            env.navigator.back()
            vm.onEvent(IslandsEvent.HoleClicked(verger.holes[0].id))
            vm.onEvent(IslandsEvent.ReplaceDismissed)
            assertEquals(Route.Title, env.navigator.current)
        }

    @Test
    fun `les joueurs choisissent leur nombre et leurs noms`() =
        withMain {
            val env = TestEnv()
            env.navigator.open(Route.Players)
            val vm = PlayersViewModel(env.observe, env.rename, env.session, env.navigator)
            assertEquals(1, vm.state.value.count)
            vm.onEvent(PlayersEvent.CountSelected(4))
            assertEquals(4, vm.state.value.count)
            vm.onEvent(PlayersEvent.CountSelected(9))
            assertEquals(4, env.session.count.value)

            vm.onEvent(PlayersEvent.NameChanged(1, "Awa\nBella la très longue"))
            assertEquals("AwaBella la ", vm.state.value.names[1])
            assertEquals("AwaBella la ", env.observe().value.names[1])
            vm.onEvent(PlayersEvent.NameChanged(1, ""))
            assertEquals("", vm.state.value.names[1])
            assertEquals("Joueur 2", env.observe().value.names[1])
            assertEquals(listOf("Kev", "Joueur 2", "Joueur 3", "Joueur 4"), env.session.players(env.observe().value.names).map { it.name })

            vm.onEvent(PlayersEvent.DoneClicked)
            assertEquals(Route.Title, env.navigator.current)
        }

    @Test
    fun `le carnet resume les records`() =
        withMain {
            val env = TestEnv()
            val h = Course.holes
            env.saveRepo.update {
                it.copy(
                    records =
                        Records(
                            best = mapOf(h[0].id to 1, h[1].id to h[1].par + 2),
                            stars = setOf(h[0].id),
                            bestRound =
                                mapOf("grand" to 60),
                            rounds = 2,
                            holesInOne = 1,
                            shots = 40,
                        ),
                )
            }
            env.navigator.open(Route.Carnet)
            val vm = CarnetViewModel(env.observe, env.navigator)
            val s = vm.state.value
            assertEquals(1, s.stars)
            assertEquals(1L, s.holesInOne)
            assertEquals(60, s.bestGrand)
            assertEquals(1, s.golds)
            assertEquals(2L, s.rounds)
            assertEquals(40L, s.shots)
            assertEquals(Course.worlds.size, s.worlds.size)
            assertEquals(1, s.worlds[0].holes[0].best)
            assertNull(s.worlds[0].holes[2].best)
            vm.onBack()
            assertEquals(Route.Title, env.navigator.current)
        }

    @Test
    fun `les reglages s'enregistrent et l'effacement demande deux touchers`() =
        withMain {
            val env = TestEnv()
            env.navigator.open(Route.Settings)
            val vm = SettingsViewModel(env.observe, env.updateSettings, env.reset, env.navigator)
            vm.onEvent(SettingsEvent.VolumeChanged(Volume.MASTER, 0.333f))
            vm.onEvent(SettingsEvent.VolumeChanged(Volume.MUSIC, 2f))
            vm.onEvent(SettingsEvent.VolumeChanged(Volume.SFX, -1f))
            vm.onEvent(SettingsEvent.GuideSelected(GuideLength.AUCUN))
            vm.onEvent(SettingsEvent.QualitySelected(Quality.BASSE))
            vm.onEvent(SettingsEvent.VibrationToggled)
            vm.onEvent(SettingsEvent.CalmToggled)
            val saved = env.observe().value.settings
            assertEquals(0.35, saved.master, 1e-9)
            assertEquals(1.0, saved.music)
            assertEquals(0.0, saved.sfx)
            assertEquals(GuideLength.AUCUN, saved.guide)
            assertEquals(Quality.BASSE, saved.quality)
            assertFalse(saved.vibration)
            assertTrue(saved.calm)
            assertEquals(0.35f, vm.state.value.master, 1e-6f)

            env.saveRepo.update { it.copy(records = Records(rounds = 5)) }
            env.saveRound()
            vm.onEvent(SettingsEvent.WipeClicked)
            assertTrue(vm.state.value.isWipeArmed)
            assertEquals(
                5L,
                env
                    .observe()
                    .value.records.rounds,
            )
            vm.onEvent(SettingsEvent.WipeClicked)
            assertEquals(
                0L,
                env
                    .observe()
                    .value.records.rounds,
            )
            assertFalse(env.loadRound.exists())
            assertFalse(vm.state.value.isWipeArmed)
            assertEquals(Route.Title, env.navigator.current)

            env.navigator.open(Route.Settings)
            vm.onEvent(SettingsEvent.BackClicked)
            assertEquals(Route.Title, env.navigator.current)
        }

    private fun summary(
        players: List<PlayerSetup>,
        strokes: List<Int>,
        record: Boolean,
    ): RoundSummary {
        val holes = Course.worlds[0].holes
        val par = holes.sumOf { it.par }
        val config = RoundConfig(RoundMode.ILE, holes.map { it.id }, players)
        val cards =
            strokes.map { total ->
                holes.mapIndexed { i, _ ->
                    HoleCard(
                        strokes =
                            if (i ==
                                0
                            ) {
                                total - (holes.size - 1) * 2
                            } else {
                                2
                            },
                        done = true,
                    )
                }
            }
        val totals = strokes.map { Totals(it, par, 0) }
        val ranking = strokes.indices.sortedBy { strokes[it] }
        return RoundSummary(config, cards, totals, ranking, record)
    }

    @Test
    fun `la carte de score annonce le gagnant et relance le meme parcours`() =
        withMain {
            val env = TestEnv()
            val players = listOf(PlayerSetup("Kev", 1), PlayerSetup("Awa", 2))
            val s = summary(players, listOf(40, 30), record = false)
            env.navigator.open(Route.Results(s))
            val vm = ResultsViewModel(s, env.navigator, env.feedback)
            assertEquals("Awa", vm.state.winner)
            assertEquals(30, vm.state.strokes)
            assertEquals(2, vm.state.rows.size)
            assertEquals(40, vm.state.rows[0].total)
            assertFalse("bravo" in env.sounds.names)

            vm.onEvent(ResultsEvent.AgainClicked)
            assertEquals(Route.Play(PlayLaunch.New(RoundMode.ILE, s.config.holeIds)), env.navigator.current)
            vm.onEvent(ResultsEvent.MenuClicked)
            assertEquals(Route.Title, env.navigator.current)
        }

    @Test
    fun `seul sous le par, la carte applaudit`() =
        withMain {
            val env = TestEnv()
            val par = Course.worlds[0].holes.sumOf { it.par }
            val vm = ResultsViewModel(summary(listOf(PlayerSetup("Kev", 1)), listOf(par - 2), record = true), env.navigator, env.feedback)
            assertNull(vm.state.winner)
            assertTrue(vm.state.record)
            assertEquals("-2", vm.state.toPar)
            assertTrue("bravo" in env.sounds.names)
            assertNull(env.sounds.looping)
        }
}
