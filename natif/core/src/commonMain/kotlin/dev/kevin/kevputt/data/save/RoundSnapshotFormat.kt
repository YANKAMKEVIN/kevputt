package dev.kevin.kevputt.data.save

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.game.HoleCard
import dev.kevin.kevputt.domain.game.PlayerSetup
import dev.kevin.kevputt.domain.game.Round
import dev.kevin.kevputt.domain.game.RoundConfig
import dev.kevin.kevputt.domain.game.RoundMode
import dev.kevin.kevputt.domain.game.RoundSnapshot
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.model.SaveData
import dev.kevin.kit.save.Lenient
import dev.kevin.kit.save.SaveFormat
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * Partie en cours (propre à l'appli native : le jeu web ne la garde pas), sous une clé à part
 * pour laisser la sauvegarde principale identique au web. Une photo incohérente est ignorée.
 */
object RoundSnapshotFormat : SaveFormat<RoundSnapshot?> {
    override val version = 1
    override val migrations: Map<Int, (JsonObject) -> JsonObject> = emptyMap()

    override fun default(): RoundSnapshot? = null

    @Suppress("ReturnCount")
    override fun sanitize(raw: JsonObject): RoundSnapshot? {
        val mode = RoundMode.fromCode(Lenient.string(raw["mode"])) ?: return null
        val holeIds = (raw["holeIds"] as? JsonArray)?.map { Lenient.string(it) ?: return null } ?: return null
        if (holeIds.isEmpty() || holeIds.any { Course.holeOrNull(it) == null }) return null
        val players = players(raw["players"]) ?: return null
        val cards = cards(raw["cards"]) ?: return null
        val snap =
            RoundSnapshot(
                config = RoundConfig(mode, holeIds, players),
                holeIndex = Lenient.integer(raw["holeIndex"])?.toInt() ?: return null,
                playerIndex = Lenient.integer(raw["playerIndex"])?.toInt() ?: return null,
                cards = cards,
                ball = vec(raw["ball"]) ?: return null,
                starTaken = Lenient.isTrue(raw["starTaken"]),
                origin = vec(raw["origin"]) ?: return null,
                holeT = Lenient.number(raw["holeT"])?.takeIf { it >= 0 } ?: return null,
            )
        return snap.takeIf { Round.restore(it) != null }
    }

    private fun players(e: JsonElement?): List<PlayerSetup>? {
        val list =
            (e as? JsonArray)?.mapIndexed { i, p ->
                val o = p as? JsonObject ?: return null
                val name = Lenient.string(o["name"])?.take(SaveData.NAME_MAX)?.takeIf { it.isNotBlank() } ?: return null
                PlayerSetup(name, Round.PLAYER_COLORS.getOrElse(i) { Round.PLAYER_COLORS[0] })
            } ?: return null
        return list.takeIf { it.size in 1..Round.MAX_PLAYERS }
    }

    private fun cards(e: JsonElement?): List<List<HoleCard>>? =
        (e as? JsonArray)?.map { row ->
            (row as? JsonArray)?.map { card(it) ?: return null } ?: return null
        }

    private fun card(e: JsonElement): HoleCard? {
        val o = e as? JsonObject ?: return null
        val strokes = Lenient.integer(o["strokes"])?.takeIf { it in 0..MAX_STROKES }?.toInt() ?: return null
        return HoleCard(strokes, Lenient.isTrue(o["star"]), Lenient.isTrue(o["pickedUp"]), Lenient.isTrue(o["done"]))
    }

    private fun vec(e: JsonElement?): Vec? {
        val o = e as? JsonObject ?: return null
        val x = Lenient.number(o["x"]) ?: return null
        val y = Lenient.number(o["y"]) ?: return null
        return Vec(x, y)
    }

    override fun encode(data: RoundSnapshot?): String {
        val s = data ?: return "{}"
        return buildJsonObject {
            put("version", version)
            put("mode", s.config.mode.code)
            putJsonArray("holeIds") { s.config.holeIds.forEach { add(it) } }
            putJsonArray("players") { s.config.players.forEach { p -> addJsonObject { put("name", p.name) } } }
            put("holeIndex", s.holeIndex)
            put("playerIndex", s.playerIndex)
            putJsonArray("cards") {
                s.cards.forEach { row ->
                    addJsonArray {
                        row.forEach { c ->
                            addJsonObject {
                                put("strokes", c.strokes)
                                put("star", c.star)
                                put("pickedUp", c.pickedUp)
                                put("done", c.done)
                            }
                        }
                    }
                }
            }
            putJsonObject("ball") {
                put("x", s.ball.x)
                put("y", s.ball.y)
            }
            put("starTaken", s.starTaken)
            putJsonObject("origin") {
                put("x", s.origin.x)
                put("y", s.origin.y)
            }
            put("holeT", JsonPrimitive(s.holeT))
        }.toString()
    }

    private const val MAX_STROKES = 40L
}
