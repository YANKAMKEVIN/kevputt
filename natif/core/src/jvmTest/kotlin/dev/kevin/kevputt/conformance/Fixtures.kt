package dev.kevin.kevputt.conformance

import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.physics.BallState
import dev.kevin.kevputt.domain.physics.BallStatus
import dev.kevin.kevputt.domain.physics.SimEvent
import dev.kevin.kit.math.JsMath
import dev.kevin.kit.save.fnv1aBase36
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import java.io.File
import kotlin.test.assertEquals

/** Lecture des fixtures de conformité produites par le jeu web (natif/spec). */
object Fixtures {
    private val dir = File(System.getProperty("kev.spec") ?: "../spec")

    fun load(name: String): JsonElement = Json.parseToJsonElement(File(dir, "$name.json").readText())
}

val JsonElement.obj: JsonObject get() = jsonObject
val JsonElement.arr: JsonArray get() = jsonArray
val JsonElement.i: Int get() = jsonPrimitive.int
val JsonElement.l: Long get() = jsonPrimitive.long
val JsonElement.d: Double get() = jsonPrimitive.double
val JsonElement.b: Boolean get() = jsonPrimitive.boolean
val JsonElement.s: String get() = jsonPrimitive.content
val JsonElement?.isNull: Boolean get() = this == null || this is JsonNull

operator fun JsonElement.get(key: String): JsonElement = obj[key] ?: JsonNull

operator fun JsonElement.get(index: Int): JsonElement = arr[index]

fun JsonElement.vec(): Vec = Vec(this[0].d, this[1].d)

fun JsonElement.vecs(): List<Vec> = arr.map { it.vec() }

/** Égalité au bit près (0.1 + 0.2 ≠ 0.3, et -0 ≠ 0 n'a pas d'importance ici). */
fun assertBits(
    expected: Double,
    actual: Double,
    what: String,
) {
    if (expected == actual && !(expected == 0.0 && actual == 0.0 && expected.toRawBits() != actual.toRawBits())) return
    if (expected == 0.0 && actual == 0.0) return
    assertEquals(expected.toRawBits(), actual.toRawBits(), "$what : attendu $expected, obtenu $actual")
}

fun assertVec(
    expected: JsonElement,
    actual: Vec,
    what: String,
) {
    assertBits(expected[0].d, actual.x, "$what.x")
    assertBits(expected[1].d, actual.y, "$what.y")
}

fun assertVecs(
    expected: JsonElement,
    actual: List<Vec>,
    what: String,
) {
    assertEquals(expected.arr.size, actual.size, "$what : nombre de points")
    actual.forEachIndexed { k, v -> assertVec(expected[k], v, "$what[$k]") }
}

fun BallStatus.code(): String = name.lowercase()

fun assertBall(
    e: JsonElement,
    b: BallState,
    what: String,
) {
    assertVec(e["pos"], b.pos, "$what.pos")
    assertVec(e["vel"], b.vel, "$what.vel")
    assertBits(e["t"].d, b.t, "$what.t")
    assertBits(e["shotT"].d, b.shotT, "$what.shotT")
    assertEquals(e["status"].s, b.status.code(), "$what.status")
    assertEquals(e["starTaken"].b, b.starTaken, "$what.starTaken")
    assertBits(e["portalCooldown"].d, b.portalCooldown, "$what.portalCooldown")
}

fun assertEvents(
    e: JsonElement,
    events: List<SimEvent>,
    what: String,
) {
    assertEquals(e.arr.size, events.size, "$what : nombre d'événements")
    events.forEachIndexed { k, ev ->
        val x = e[k]
        val w = "$what[$k]"
        when (ev) {
            is SimEvent.Wall -> {
                assertEquals("wall", x[0].s, w)
                assertBits(x[1].d, ev.force, "$w.force")
                assertBits(x[2].d, ev.at.x, w)
                assertBits(x[3].d, ev.at.y, w)
            }
            is SimEvent.PortalJump -> {
                assertEquals("portal", x[0].s, w)
                assertBits(x[1].d, ev.from.x, w)
                assertBits(x[4].d, ev.to.y, w)
            }
            else -> {
                val (kind, at) =
                    when (ev) {
                        is SimEvent.BumperHit -> "bumper" to ev.at
                        is SimEvent.Star -> "star" to ev.at
                        is SimEvent.Sink -> "sink" to ev.at
                        is SimEvent.Water -> "water" to ev.at
                        is SimEvent.Lip -> "lip" to ev.at
                        else -> error("inattendu")
                    }
                assertEquals(kind, x[0].s, w)
                assertBits(x[1].d, at.x, "$w.x")
                assertBits(x[2].d, at.y, "$w.y")
            }
        }
    }
}

/** Même empreinte que `digest()` de outils/fixtures.ts. */
fun digest(values: Iterable<Double>): String =
    fnv1aBase36(values.joinToString(",") { v -> if (v.isFinite()) JsMath.round(v * 1000).toLong().toString() else "x" })
