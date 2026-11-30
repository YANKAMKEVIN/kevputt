package dev.kevin.kevputt

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevputt.di.appModules
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.repository.CurrentRoundRepository
import dev.kevin.kevputt.domain.repository.SaveRepository
import dev.kevin.kevputt.presentation.AppConfig
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau) : menus, trou joué à deux par le caddie jusqu'à la
 * carte de score, puis Grand Parcours quitté en route et repris. Mode rapide.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.gone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

    private fun ComposeUiTest.terrain() = onNodeWithTag("terrain").fetchSemanticsNode().config

    /** Le caddie ne joue que balle au repos : son action n'existe qu'alors. */
    private fun ComposeUiTest.canAim() = SemanticsActions.CustomActions in terrain()

    private fun ComposeUiTest.strokes() = terrain().getOrElseNullable(SemanticsProperties.StateDescription) { null }

    /** Coups du caddie jusqu'à la fenêtre de fin de trou. */
    private fun ComposeUiTest.caddieHole() {
        var shots = 0
        while (!exists("fin-de-trou") && shots < MAX_SHOTS) {
            waitUntil(timeoutMillis = TIMEOUT) { exists("fin-de-trou") || canAim() }
            if (exists("fin-de-trou")) break
            val before = strokes()
            onNodeWithTag("terrain").performSemanticsAction(SemanticsActions.CustomActions) { it.first().action() }
            shots++
            waitUntil(timeoutMillis = TIMEOUT) { exists("fin-de-trou") || (canAim() && strokes() != before) }
        }
        waitTag("fin-de-trou")
    }

    private inline fun <reified T : Any> koin(): T = GlobalContext.get().get()

    @Test
    fun `menus, puis un trou a deux jusqu'a la carte de score`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { TestHost { App() } }
            waitTag("ecran-titre")

            onNodeWithTag("carnet").performClick()
            waitTag("ecran-carnet")
            onNodeWithTag("retour").performClick()
            waitTag("grand-parcours")
            onNodeWithTag("reglages").performClick()
            waitTag("ecran-reglages")
            onNodeWithTag("interrupteur-calme").performScrollTo().performClick()
            assertTrue(
                koin<SaveRepository>()
                    .data.value.settings.calm,
            )
            onNodeWithTag("retour").performClick()
            waitTag("grand-parcours")

            onNodeWithTag("joueurs").performClick()
            waitTag("ecran-joueurs")
            onNodeWithTag("nombre-1").performClick()
            waitTag("nom-1")
            onNodeWithTag("nom-1").performTextReplacement("Awa")
            onNodeWithTag("joueurs-ok").performScrollTo().performClick()
            waitTag("grand-parcours")
            assertEquals("Awa", koin<SaveRepository>().data.value.names[1])

            // Seule la première île est ouverte : on y joue le premier trou.
            onNodeWithTag("iles").performClick()
            waitTag("trou-1")
            onNodeWithTag("trou-1").performScrollTo().performClick()
            waitTag("terrain")
            caddieHole()
            onNodeWithTag("suivant").performClick()
            gone("fin-de-trou")
            caddieHole()
            onNodeWithTag("suivant").performClick()
            waitTag("ecran-resultats")
            assertTrue(exists("carte-score"))
            assertEquals(
                1L,
                koin<SaveRepository>()
                    .data.value.records.rounds,
            )
            assertTrue(
                Course.holes.first().id in
                    koin<SaveRepository>()
                        .data.value.records.best,
            )
            onNodeWithTag("menu").performScrollTo().performClick()
            waitTag("ecran-titre")
            assertFalse(exists("reprendre"))
        }

    @Test
    fun `un grand parcours quitte en route se reprend sans etre ecrase`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { TestHost { App() } }
            waitTag("grand-parcours")
            onNodeWithTag("grand-parcours").performClick()
            waitTag("terrain")
            waitUntil(timeoutMillis = TIMEOUT) { canAim() }
            onNodeWithTag("terrain").performSemanticsAction(SemanticsActions.CustomActions) { it.first().action() }
            waitUntil(timeoutMillis = TIMEOUT) { exists("fin-de-trou") || (canAim() && strokes() != null) }

            onNodeWithTag("pause").performClick()
            waitTag("menu-pause")
            onNodeWithTag("reprendre-jeu").performClick()
            gone("menu-pause")
            onNodeWithTag("pause").performClick()
            waitTag("quitter")
            onNodeWithTag("quitter").performClick()
            waitTag("reprendre")
            val saved = assertNotNull(koin<CurrentRoundRepository>().load())
            assertEquals(Course.allHoleIds(), saved.config.holeIds)

            // Une nouvelle partie demande avant d'effacer celle en cours.
            onNodeWithTag("grand-parcours").performClick()
            waitTag("confirmer-nouvelle-partie")
            onNodeWithTag("garder-partie").performClick()
            gone("confirmer-nouvelle-partie")
            assertTrue(exists("ecran-titre"))

            onNodeWithTag("reprendre").performClick()
            waitTag("terrain")
            assertTrue(exists("hud"))
        }

    private companion object {
        const val TIMEOUT = 30_000L
        const val MAX_SHOTS = 12
        val TEST_TIMEOUT = 5.minutes
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

@Composable
private fun TestHost(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, content = content)
}
