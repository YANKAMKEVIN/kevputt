package dev.kevin.kevputt.presentation.navigation

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.domain.usecase.LoadRoundUseCase

/** Lance les parties (Grand Parcours, une île, un trou) en passant par le garde-fou de la partie en cours. */
class RoundStarter(
    private val loadRound: LoadRoundUseCase,
    navigator: AppNavigator,
) {
    val guard: GameStartGuard =
        GameStartGuard(
            hasSavedRound = loadRound::exists,
            start = { navigator.open(Route.Play(it)) },
        )

    fun grand() = guard.request(PlayLaunch.New(RoundMode.GRAND, Course.allHoleIds()))

    fun island(id: WorldId) = guard.request(PlayLaunch.New(RoundMode.ILE, Course.world(id).holes.map { it.id }))

    fun hole(id: String) = guard.request(PlayLaunch.New(RoundMode.TROU, listOf(Course.hole(id).id)))

    /** Reprend la partie mise de côté ; une partie devenue illisible est oubliée sans quitter le titre. */
    fun resume() {
        if (loadRound() != null) guard.request(PlayLaunch.Resume)
    }
}
