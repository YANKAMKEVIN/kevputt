package dev.kevin.kevputt.conformance

import dev.kevin.kevputt.data.repository.SAVE_KEY
import dev.kevin.kevputt.data.save.KevputtSaveFormat
import dev.kevin.kevputt.domain.model.GuideLength
import dev.kevin.kevputt.domain.model.Quality
import dev.kevin.kevputt.domain.model.Records
import dev.kevin.kevputt.domain.model.SaveData
import dev.kevin.kevputt.domain.model.Settings
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.save.SaveEnvelope
import dev.kevin.kit.save.SaveSource
import dev.kevin.kit.save.VersionedSave
import dev.kevin.kit.save.fnv1aBase36
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Une sauvegarde native se relit dans le jeu web, et inversement, octet pour octet. */
class SaveConformanceTest {
    private val spec = Fixtures.load("sauvegarde")
    private val format = KevputtSaveFormat { 1L }
    private val store = MemoryStore()
    private val save = VersionedSave(store, format, SAVE_KEY, SaveEnvelope.VersionedBase36)

    private val played =
        SaveData(
            createdAt = 1_764_400_000_000,
            updatedAt = 1_764_500_123_456,
            records =
                Records(
                    best = linkedMapOf("verger-3" to 2, "verger-1" to 1, "dunes-7" to 4),
                    stars = linkedSetOf("verger-1", "baie-13"),
                    bestRound = linkedMapOf("verger" to 14, "grand" to 61),
                    rounds = 7,
                    holesInOne = 1,
                    shots = 213,
                ),
            settings = Settings(0.35, 0.0, 1.0, GuideLength.COURT, false, Quality.BASSE, true),
            names = listOf("Kévin", "Zoé \"Z\"", "Joueur 3", "Ana\\Lu"),
            tutorialSeen = true,
        )

    @Test
    fun `sommes de controle FNV-1a en base 36`() {
        spec["checksums"].arr.forEach { assertEquals(it[1].s, fnv1aBase36(it[0].s), it[0].s) }
    }

    @Test
    fun `sauvegarde neuve et sauvegarde jouee ecrites comme le web`() {
        val fresh = KevputtSaveFormat.fresh(1_764_500_000_000)
        assertEquals(spec["fresh"]["data"].s, format.encode(fresh))
        assertEquals(spec["fresh"]["envelope"].s, SaveEnvelope.VersionedBase36.wrap(format.encode(fresh), 2))
        assertEquals(spec["played"]["data"].s, format.encode(played))
        assertEquals(spec["played"]["envelope"].s, SaveEnvelope.VersionedBase36.wrap(format.encode(played), 2))
    }

    @Test
    fun `une sauvegarde web se relit a l'identique`() {
        assertEquals(played, save.decode(spec["played"]["envelope"].s))
    }

    @Test
    fun `migrations et nettoyage identiques au web`() {
        spec["raws"].obj.forEach { (name, raw) ->
            val sanitized = format.sanitize(save.migrate(raw as JsonObject))
            assertEquals(spec["sanitized"][name].s, format.encode(sanitized), name)
        }
    }

    @Test
    fun `sauvegardes refusees`() {
        spec["refused"].arr.forEach { c -> assertNull(save.decode(c["text"].s), c["case"].s) }
    }

    @Test
    fun `copie de secours recopiee sur la principale abimee`() {
        store.write("$SAVE_KEY.bak", spec["played"]["envelope"].s)
        store.write(SAVE_KEY, "abîmé")
        val loaded = save.load()
        assertEquals(SaveSource.BACKUP, loaded.source)
        assertEquals(spec["backup"]["source"].s, "secours")
        assertEquals(spec["backup"]["main"].s, store.read(SAVE_KEY))
        assertEquals(played, loaded.data)
        assertEquals(Json.parseToJsonElement(spec["played"]["data"].s), Json.parseToJsonElement(format.encode(loaded.data)))
    }
}
