package dev.kevin.kevputt.presentation

import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.presentation.feedback.Sounds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FeedbackTest {
    @Test
    fun `les bruitages suivent les volumes et la puissance`() {
        val env = TestEnv()
        env.updateSettings { it.copy(master = 0.5, sfx = 0.5) }
        env.feedback.putt(1.0)
        env.feedback.putt(0.0)
        env.feedback.wall(0.01)
        val (name, v) = env.sounds.played[0]
        assertEquals(Sounds.PUTT, name)
        assertEquals(0.25f, v, 1e-6f)
        assertEquals(0.1f, env.sounds.played[1].second, 1e-6f)
        assertTrue(
            env.sounds.played[2]
                .first
                .startsWith("mur_"),
        )
        assertEquals(0.25f * 0.15f, env.sounds.played[2].second, 1e-6f)
        assertEquals(listOf("tick", "tick"), env.haptics.calls)
    }

    @Test
    fun `chaque evenement a son son, et les vibrations se coupent`() {
        val env = TestEnv()
        val f = env.feedback
        f.bumper()
        f.lip()
        f.sink()
        f.water()
        f.star()
        f.portal()
        f.cheer()
        f.ui()
        assertEquals(
            listOf(Sounds.BUMPER, Sounds.LIP, Sounds.SINK, Sounds.WATER, Sounds.STAR, Sounds.PORTAL, Sounds.CHEER, Sounds.CLICK),
            env.sounds.names,
        )
        assertEquals(listOf("click", "success"), env.haptics.calls)
        env.updateSettings { it.copy(vibration = false) }
        f.bumper()
        f.cheer()
        f.putt(0.5)
        assertEquals(2, env.haptics.calls.size)
    }

    @Test
    fun `la musique change d'ile et se tait sur les menus`() {
        val env = TestEnv()
        env.feedback.music(WorldId.GLACIER)
        assertEquals("musique_glacier", env.sounds.looping?.first)
        assertEquals((0.8 * 0.45 * 0.5).toFloat(), env.sounds.looping?.second ?: 0f, 1e-6f)
        env.updateSettings { it.copy(music = 0.0) }
        env.feedback.refreshMusic()
        assertNull(env.sounds.looping)
        env.updateSettings { it.copy(music = 1.0) }
        env.feedback.refreshMusic()
        assertEquals("musique_glacier", env.sounds.looping?.first)
        env.feedback.music(null)
        assertNull(env.sounds.looping)
        env.feedback.suspend(true)
        assertTrue(env.sounds.suspended)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `le controleur charge les sons et suit le volume de la musique`() =
        runTest(UnconfinedTestDispatcher()) {
            val env = TestEnv()
            val c = AppController(env.observe, env.feedback, env.sounds)
            assertFalse(c.isLoaded)
            c.loadSounds { path ->
                if ("eau" in path) error("absent")
                path.encodeToByteArray()
            }
            assertTrue(c.isLoaded)
            assertEquals(Sounds.ALL.size - 1, env.sounds.loaded.size)
            assertEquals("files/sons/putt.wav", env.sounds.loaded[Sounds.PUTT]?.decodeToString())

            env.feedback.music(WorldId.BAIE)
            val job = launch { c.followMusic() }
            env.updateSettings { it.copy(master = 1.0, music = 1.0) }
            assertEquals(0.5f, env.sounds.looping?.second ?: 0f, 1e-6f)
            job.cancel()

            c.onBackground(true)
            assertTrue(env.sounds.suspended)
            c.onBackground(false)
            assertFalse(env.sounds.suspended)
            c.uiTap()
            assertEquals(Sounds.CLICK, env.sounds.names.last())
        }
}
