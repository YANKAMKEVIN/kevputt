package dev.kevin.kevputt.data

import dev.kevin.kevputt.data.repository.CurrentRoundRepositoryImpl
import dev.kevin.kevputt.data.repository.ROUND_KEY
import dev.kevin.kevputt.data.repository.SAVE_KEY
import dev.kevin.kevputt.data.repository.SaveRepositoryImpl
import dev.kevin.kevputt.data.save.RoundSnapshotFormat
import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.game.PlayerSetup
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.RoundConfig
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.domain.playShortShot
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.SaveSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SaveRepositoriesTest {
    @Test
    fun sauvegardePrincipaleEcriteEtRelue() {
        val store = MemoryStore()
        var now = 1000L
        val repo = SaveRepositoryImpl(store) { now }
        assertEquals(SaveSource.FRESH, repo.source)
        now = 2000L
        assertTrue(repo.update { it.copy(tutorialSeen = true) })
        assertEquals(2000L, repo.data.value.updatedAt)
        assertTrue(store.read(SAVE_KEY)!!.startsWith("{\"v\":2,"))
        val again = SaveRepositoryImpl(store) { now }
        assertEquals(SaveSource.MAIN, again.source)
        assertTrue(again.data.value.tutorialSeen)
        again.reset()
        assertEquals(false, again.data.value.tutorialSeen)
        assertNull(store.read(SAVE_KEY))
    }

    private fun snapshot(): dev.kevin.kevputt.domain.game.RoundSnapshot {
        val ids = Course.holes.take(3).map { it.id }
        val r =
            Round(
                RoundConfig(
                    RoundMode.ILE,
                    ids,
                    listOf(PlayerSetup("Kev", Round.PLAYER_COLORS[0]), PlayerSetup("Awa", Round.PLAYER_COLORS[1])),
                ),
            )
        r.playShortShot()
        return assertNotNull(r.snapshot())
    }

    @Test
    fun partieEnCoursAllerRetour() {
        val store = MemoryStore()
        val repo = CurrentRoundRepositoryImpl(store)
        assertNull(repo.load())
        assertEquals(false, repo.hasSaved.value)
        val snap = snapshot()
        repo.save(snap)
        assertEquals(true, repo.hasSaved.value)
        assertEquals(true, CurrentRoundRepositoryImpl(store).hasSaved.value)
        assertEquals(snap, CurrentRoundRepositoryImpl(store).load())
        repo.clear()
        assertNull(repo.load())
        assertNull(store.read(ROUND_KEY))
    }

    private fun mutate(
        snap: dev.kevin.kevputt.domain.game.RoundSnapshot,
        key: String,
        value: kotlinx.serialization.json.JsonElement?,
    ): dev.kevin.kevputt.domain.game.RoundSnapshot? {
        val raw = Json.parseToJsonElement(RoundSnapshotFormat.encode(snap)).jsonObject
        val changed = if (value == null) JsonObject(raw - key) else JsonObject(raw + (key to value))
        return RoundSnapshotFormat.sanitize(changed)
    }

    @Test
    fun photoIncoherenteIgnoree() {
        val snap = snapshot()
        assertEquals("{}", RoundSnapshotFormat.encode(null))
        assertNull(RoundSnapshotFormat.default())
        assertEquals(snap, RoundSnapshotFormat.sanitize(Json.parseToJsonElement(RoundSnapshotFormat.encode(snap)).jsonObject))
        assertNull(mutate(snap, "mode", JsonPrimitive("golf")))
        assertNull(mutate(snap, "holeIds", null))
        assertNull(mutate(snap, "holeIds", Json.parseToJsonElement("[]")))
        assertNull(mutate(snap, "holeIds", Json.parseToJsonElement("[\"x\"]")))
        assertNull(mutate(snap, "holeIds", Json.parseToJsonElement("[3]")))
        assertNull(mutate(snap, "players", Json.parseToJsonElement("[]")))
        assertNull(mutate(snap, "players", Json.parseToJsonElement("[1]")))
        assertNull(mutate(snap, "players", Json.parseToJsonElement("[{\"name\":\" \"}]")))
        assertNull(mutate(snap, "players", null))
        assertNull(mutate(snap, "cards", null))
        assertNull(mutate(snap, "cards", Json.parseToJsonElement("[1]")))
        assertNull(mutate(snap, "cards", Json.parseToJsonElement("[[{\"strokes\":99}]]")))
        assertNull(mutate(snap, "cards", Json.parseToJsonElement("[[3]]")))
        assertNull(mutate(snap, "holeIndex", null))
        assertNull(mutate(snap, "playerIndex", null))
        assertNull(mutate(snap, "ball", null))
        assertNull(mutate(snap, "ball", Json.parseToJsonElement("{\"x\":1}")))
        assertNull(mutate(snap, "ball", Json.parseToJsonElement("{\"y\":1}")))
        assertNull(mutate(snap, "origin", null))
        assertNull(mutate(snap, "holeT", JsonPrimitive(-1)))
        assertNull(mutate(snap, "holeIndex", JsonPrimitive(9)))
        val long = mutate(snap, "players", Json.parseToJsonElement("[{\"name\":\"Un nom beaucoup trop long\"},{\"name\":\"B\"}]"))
        assertEquals(
            "Un nom beauc",
            long
                ?.config
                ?.players
                ?.first()
                ?.name,
        )
    }
}
