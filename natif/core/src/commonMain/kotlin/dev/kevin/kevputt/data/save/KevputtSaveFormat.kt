package dev.kevin.kevputt.data.save

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.model.GuideLength
import dev.kevin.kevputt.domain.model.Quality
import dev.kevin.kevputt.domain.model.Records
import dev.kevin.kevputt.domain.model.SaveData
import dev.kevin.kevputt.domain.model.Settings
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonObjectBuilder
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import kotlin.math.floor

/**
 * Format de sauvegarde de KevPutt, octet pour octet celui du jeu web (version 2, mêmes champs,
 * même ordre, enveloppe `{"v","sum","data"}`) : une sauvegarde web se relit telle quelle, et inversement.
 *
 * [clock] date une sauvegarde neuve (millisecondes depuis 1970).
 */
class KevputtSaveFormat(
    private val clock: () -> Long,
) : SaveFormat<SaveData> {
    override val version = SaveData.SAVE_VERSION

    override val migrations: Map<Int, (JsonObject) -> JsonObject> = mapOf(1 to ::fromV1)

    override fun default(): SaveData = fresh(clock())

    /** v1 → v2 : le guide de visée devient une longueur (et non plus oui/non) ; compteur de coups ajouté. */
    private fun fromV1(d: JsonObject): JsonObject {
        val settings = LinkedHashMap((d["settings"] as? JsonObject) ?: emptyMap())
        val off = (settings["guide"] as? JsonPrimitive)?.let { !it.isString && it.content == "false" } == true
        settings["guide"] = JsonPrimitive(if (off) GuideLength.AUCUN.code else GuideLength.LONG.code)
        val records = LinkedHashMap<String, JsonElement>()
        records["shots"] = JsonPrimitive(0)
        (d["records"] as? JsonObject)?.let { records.putAll(it) }
        return JsonObject(d + mapOf("settings" to JsonObject(settings), "records" to JsonObject(records)))
    }

    /** Valide et répare ce qui peut l'être (valeurs hors bornes, trous inconnus), comme `sanitize` du web. */
    override fun sanitize(raw: JsonObject): SaveData {
        val createdAt = Lenient.number(raw["createdAt"])?.toLong() ?: clock()
        val recordsEl = raw["records"]
        require(recordsEl == null || recordsEl is JsonObject || recordsEl is JsonArray || recordsEl is JsonNull) { "Records corrompus" }
        val r = recordsEl as? JsonObject
        val best = LinkedHashMap<String, Int>()
        (r?.get("best") as? JsonObject)?.forEach { (k, v) ->
            val n = Lenient.integer(v)
            if (Course.holeOrNull(k) != null && n != null && n in 1..MAX_HOLE_SCORE) best[k] = n.toInt()
        }
        val stars = LinkedHashSet<String>()
        (r?.get("stars") as? JsonObject)?.forEach { (k, v) -> if (Course.holeOrNull(k) != null && Lenient.isTrue(v)) stars.add(k) }
        val bestRound = LinkedHashMap<String, Int>()
        (r?.get("bestRound") as? JsonObject)?.forEach { (k, v) ->
            val n = Lenient.integer(v)
            if (n != null && n > 0 && n <= Int.MAX_VALUE) bestRound[k] = n.toInt()
        }
        val base = fresh(createdAt)
        return SaveData(
            version = version,
            createdAt = createdAt,
            updatedAt = Lenient.number(raw["updatedAt"])?.toLong() ?: base.updatedAt,
            records =
                Records(
                    best = best,
                    stars = stars,
                    bestRound = bestRound,
                    rounds = counter(r?.get("rounds")),
                    holesInOne = counter(r?.get("holesInOne")),
                    shots = counter(r?.get("shots")),
                ),
            settings = settings(raw["settings"] as? JsonObject),
            names = names(raw["names"]),
            tutorialSeen = Lenient.isTrue(raw["tutorialSeen"]),
        )
    }

    private fun settings(s: JsonObject?): Settings {
        val d = Settings()

        fun vol(
            key: String,
            dflt: Double,
        ): Double = Lenient.number(s?.get(key))?.takeIf { it in 0.0..1.0 } ?: dflt
        val vib = s?.get("vibration")
        return Settings(
            master = vol("master", d.master),
            music = vol("music", d.music),
            sfx = vol("sfx", d.sfx),
            guide = GuideLength.fromCode(Lenient.string(s?.get("guide"))) ?: GuideLength.LONG,
            vibration = !(vib is JsonPrimitive && !vib.isString && vib.content == "false"),
            quality = Quality.fromCode(Lenient.string(s?.get("quality"))) ?: Quality.AUTO,
            calm = Lenient.isTrue(s?.get("calm")),
        )
    }

    private fun names(e: JsonElement?): List<String> {
        val base = SaveData.DEFAULT_NAMES
        val arr = e as? JsonArray ?: return base
        val names =
            arr
                .mapIndexed { i, n ->
                    val s = Lenient.string(n)
                    if (s != null && s.trim().isNotEmpty()) s.take(SaveData.NAME_MAX) else base.getOrNull(i)
                }.take(NAME_COUNT)
                .toMutableList()
        while (names.size < NAME_COUNT) names.add(base[names.size])
        return names.mapIndexed { i, n -> n ?: base[i] }
    }

    private fun counter(e: JsonElement?): Long = Lenient.number(e)?.takeIf { it >= 0 }?.let { floor(it).toLong() } ?: 0

    override fun encode(data: SaveData): String = toJson(data).toString()

    /** Même ordre de champs que `JSON.stringify` du web ; entiers sans « .0 ». */
    fun toJson(d: SaveData): JsonObject =
        buildJsonObject {
            put("version", d.version)
            put("createdAt", d.createdAt)
            put("updatedAt", d.updatedAt)
            putJsonObject("records") {
                putJsonObject("best") { d.records.best.forEach { (k, v) -> put(k, v) } }
                putJsonObject("stars") { d.records.stars.forEach { put(it, true) } }
                putJsonObject("bestRound") { d.records.bestRound.forEach { (k, v) -> put(k, v) } }
                put("rounds", d.records.rounds)
                put("holesInOne", d.records.holesInOne)
                put("shots", d.records.shots)
            }
            putJsonObject("settings") {
                num("master", d.settings.master)
                num("music", d.settings.music)
                num("sfx", d.settings.sfx)
                put("guide", d.settings.guide.code)
                put("vibration", d.settings.vibration)
                put("quality", d.settings.quality.code)
                put("calm", d.settings.calm)
            }
            putJsonArray("names") { d.names.forEach { add(it) } }
            put("tutorialSeen", d.tutorialSeen)
        }

    private fun JsonObjectBuilder.num(
        key: String,
        v: Double,
    ) {
        if (v == floor(v) && v in -1e15..1e15) put(key, v.toLong()) else put(key, v)
    }

    companion object {
        private const val MAX_HOLE_SCORE = 20L
        private const val NAME_COUNT = 4

        /** Sauvegarde neuve, datée de [now]. */
        fun fresh(now: Long): SaveData = SaveData(createdAt = now, updatedAt = now)
    }
}
