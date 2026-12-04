package dev.kevin.kevputt.domain.course

import dev.kevin.kevputt.domain.course.holes.BAIE
import dev.kevin.kevputt.domain.course.holes.DUNES
import dev.kevin.kevputt.domain.course.holes.GLACIER
import dev.kevin.kevputt.domain.course.holes.VERGER

/** Les 18 trous des 4 îles, dans l'ordre du Grand Parcours. */
object Course {
    val worlds: List<WorldDef> =
        listOf(
            WorldDef(WorldId.VERGER, "Le Verger suspendu", "Herbe tendre et pommiers", VERGER),
            WorldDef(WorldId.DUNES, "Les Dunes de cuivre", "Sable, tapis et portes de grès", DUNES),
            WorldDef(WorldId.BAIE, "La Baie des Lanternes", "Méduses, pontons et portails", BAIE),
            WorldDef(WorldId.GLACIER, "Le Glacier aux échos", "Glace vive et grand final", GLACIER),
        )

    val holes: List<HoleDef> = worlds.flatMap { it.holes }

    val totalPar: Int = holes.sumOf { it.par }

    private val byId = holes.associateBy { it.id }

    fun holeOrNull(id: String): HoleDef? = byId[id]

    fun hole(id: String): HoleDef = byId[id] ?: throw IllegalArgumentException("Trou inconnu : $id")

    fun world(id: WorldId): WorldDef = worlds.first { it.id == id }

    fun allHoleIds(): List<String> = holes.map { it.id }
}
