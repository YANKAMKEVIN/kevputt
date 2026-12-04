package dev.kevin.kevputt.android

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : titre, îles, premier trou joué par le caddie (action
 * d'accessibilité), retour système (pause) et reprise, fin de trou, carte de score, retour au titre.
 * Captures d'écran à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevputt", 0)
            .edit()
            .clear()
            .commit()
        val intent = Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true)
        scenario = ActivityScenario.launch(intent)
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    @Test
    fun premierTrou() {
        rule.waitTag("ecran-titre")
        capture("01-titre")
        rule.onNodeWithTag("iles").performClick()
        rule.waitTag("trou-1")
        capture("02-iles")
        rule.onNodeWithTag("trou-1").performScrollTo().performClick()
        rule.waitTag("terrain")
        capture("03-trou")

        // Retour système : la pause s'ouvre, « Reprendre » la referme.
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("menu-pause")
        capture("04-pause")
        rule.onNodeWithTag("reprendre-jeu").performClick()
        rule.waitUntil(TIMEOUT) { !rule.exists("menu-pause") }

        var shots = 0
        while (!rule.exists("fin-de-trou") && shots < MAX_SHOTS) {
            rule.waitUntil(TIMEOUT) { rule.exists("fin-de-trou") || canAim() }
            if (rule.exists("fin-de-trou")) break
            val before = strokes()
            caddie()
            shots++
            rule.waitUntil(TIMEOUT) { rule.exists("fin-de-trou") || (canAim() && strokes() != before) }
            if (shots == 1) capture("05-apres-un-coup")
        }
        rule.waitTag("fin-de-trou")
        capture("06-fin-de-trou")
        rule.onNodeWithTag("suivant").performClick()
        rule.waitTag("ecran-resultats")
        capture("07-carte-de-score")
        rule.onNodeWithTag("menu").performScrollTo().performClick()
        rule.waitTag("ecran-titre")
        capture("08-retour-titre")
    }

    /** Joue l'action d'accessibilité « Coup du caddie » du terrain. */
    private fun caddie() {
        val action = terrain()[SemanticsActions.CustomActions].first()
        rule.runOnIdle { action.action() }
    }

    private fun terrain() = rule.onNodeWithTag("terrain").fetchSemanticsNode().config

    /** Le caddie ne peut jouer que balle au repos : son action n'existe qu'alors. */
    private fun canAim() = SemanticsActions.CustomActions in terrain()

    private fun strokes() = terrain().getOrElseNullable(SemanticsProperties.StateDescription) { null }

    private companion object {
        const val TIMEOUT = 30_000L
        const val MAX_SHOTS = 12
        const val PNG_QUALITY = 100
    }
}
