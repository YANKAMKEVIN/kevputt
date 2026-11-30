package dev.kevin.kevputt.conformance

import dev.kevin.kevputt.domain.course.Course
import dev.kevin.kevputt.domain.course.hashString
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.physics.CompiledHole
import dev.kevin.kit.save.fnv1aBase36
import kotlin.test.Test
import kotlin.test.assertEquals

/** Les 18 trous construits en Kotlin sont ceux du jeu web, au bit près. */
class GeometryConformanceTest {
    private val spec = Fixtures.load("geometrie")

    @Test
    fun `empreintes des identifiants de trou`() {
        spec["hashes"].arr.forEach { assertEquals(it[1].l, hashString(it[0].s), it[0].s) }
    }

    @Test
    fun `iles et ordre des trous`() {
        val worlds = spec["worlds"].arr
        assertEquals(worlds.size, Course.worlds.size)
        worlds.forEachIndexed { i, w ->
            val k = Course.worlds[i]
            assertEquals(w["id"].s, k.id.code)
            assertEquals(w["name"].s, k.name)
            assertEquals(w["holes"].arr.map { it.s }, k.holes.map { it.id })
        }
    }

    @Test
    fun `chaque trou a la meme geometrie et les memes grilles de simulation`() {
        val holes = spec["holes"].arr
        assertEquals(18, holes.size)
        holes.forEach { e ->
            val def = Course.hole(e["id"].s)
            val id = def.id
            assertEquals(e["num"].i, def.num, id)
            assertEquals(e["name"].s, def.name, id)
            assertEquals(e["tip"].s, def.tip, id)
            assertEquals(e["par"].i, def.par, id)
            assertEquals(e["seed"].l, def.seed, id)
            assertBits(e["size"][1].d, def.size.h, "$id.size")
            assertVec(e["tee"], def.tee, "$id.tee")
            assertVec(e["cup"], def.cup, "$id.cup")
            assertVec(e["star"], def.star, "$id.star")
            assertVecs(e["green"], def.green, "$id.green")
            assertEquals(e["blocks"].arr.size, def.blocks.size, "$id.blocks")
            def.blocks.forEachIndexed { k, b -> assertVecs(e["blocks"][k], b, "$id.blocks[$k]") }
            val h = CompiledHole(def)
            assertEquals(e["zones"].arr.size, h.zones.size, "$id.zones")
            h.zones.forEachIndexed { k, z ->
                val ez = e["zones"][k]
                assertEquals(ez["kind"].s, z.kind.code, "$id.zones[$k]")
                assertVecs(ez["poly"], z.poly, "$id.zones[$k].poly")
                if (ez["dir"].isNull) assertEquals(null, z.dir) else assertVec(ez["dir"], z.dir!!, "$id.zones[$k].dir")
                if (ez["strength"].isNull) assertEquals(null, z.strength) else assertBits(ez["strength"].d, z.strength!!, id)
            }
            assertEquals(e["bumpers"].arr.size, def.bumpers.size)
            def.bumpers.forEachIndexed { k, b -> assertEquals(listOf(b.c.x, b.c.y, b.r), e["bumpers"][k].arr.map { it.d }) }
            def.spinners.forEachIndexed { k, s ->
                assertEquals(listOf(s.c.x, s.c.y, s.len, s.arms.toDouble(), s.speed, s.phase, s.half), e["spinners"][k].arr.map { it.d })
            }
            assertEquals(e["spinners"].arr.size, def.spinners.size)
            assertEquals(e["sliders"].arr.size, def.sliders.size)
            def.sliders.forEachIndexed { k, s ->
                val es = e["sliders"][k]
                assertVecs(es["poly"], s.poly, "$id.sliders[$k]")
                assertVec(es["amp"], s.amp, "$id.amp")
                assertBits(es["period"].d, s.period, id)
                assertBits(es["phase"].d, s.phase, id)
            }
            assertEquals(e["portals"].arr.size, def.portals.size)
            def.portals.forEachIndexed { k, p -> assertEquals(listOf(p.a.x, p.a.y, p.b.x, p.b.y, p.r), e["portals"][k].arr.map { it.d }) }
            assertEquals(e["segs"].i, h.segs.size, "$id.segs")
            assertEquals(e["grid"][0].i, h.cols)
            assertEquals(e["grid"][1].i, h.rows)
            val cells = h.segGrid.map { c -> fnv1aBase36(c.joinToString(".")).toLong(36).toDouble() }
            assertEquals(e["grid"][2].s, digest(cells), "$id.segGrid")
            assertEquals(e["zoneGrid"][0].i, h.zoneCols)
            assertEquals(e["zoneGrid"][1].i, h.zoneRows)
            assertEquals(e["zoneGrid"][2].s, digest(h.zoneGrid.map { it.toDouble() }), "$id.zoneGrid")
            e["probes"].arr.forEach { pr ->
                val p = Vec(pr[0].d, pr[1].d)
                val kind = h.zoneAt(p)?.kind?.code
                if (pr[2].isNull) assertEquals(null, kind, "$id zone $p") else assertEquals(pr[2].s, kind, "$id zone $p")
                assertEquals(pr[3].b, h.isPlayable(p), "$id jouable $p")
            }
        }
    }
}
