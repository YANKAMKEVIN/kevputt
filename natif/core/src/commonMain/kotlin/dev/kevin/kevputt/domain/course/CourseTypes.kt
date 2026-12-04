package dev.kevin.kevputt.domain.course

import dev.kevin.kevputt.domain.geometry.Vec

/** Les quatre îles, dans l'ordre du Grand Parcours. */
enum class WorldId(
    val code: String,
) {
    VERGER("verger"),
    DUNES("dunes"),
    BAIE("baie"),
    GLACIER("glacier"),
    ;

    companion object {
        fun fromCode(code: String?): WorldId? = entries.firstOrNull { it.code == code }
    }
}

/** Revêtements : chacun change la façon dont la balle roule. */
enum class SurfaceKind(
    val code: String,
    /** Ordre de priorité quand plusieurs zones se chevauchent : la dernière gagne. */
    val priority: Int,
) {
    MOSS("moss", 0),
    SAND("sand", 1),
    ICE("ice", 1),
    SLOPE("slope", 2),
    BOOST("boost", 3),
    WATER("water", 4),
    DECK("deck", 5),
}

/** Zone de revêtement ; [dir] est normalisée au chargement, [strength] en unités/s². */
data class Zone(
    val kind: SurfaceKind,
    val poly: List<Vec>,
    val dir: Vec? = null,
    val strength: Double? = null,
)

/** Champignon (ou méduse) rebondissant. */
data class Bumper(
    val c: Vec,
    val r: Double,
)

/** Moulin : pales qui tournent autour d'un axe. */
data class Spinner(
    val c: Vec,
    /** Longueur d'une pale depuis l'axe. */
    val len: Double,
    /** Nombre de pales réparties (1 à 4). */
    val arms: Int,
    /** Vitesse angulaire (rad/s), signe = sens. */
    val speed: Double,
    val phase: Double,
    /** Demi-épaisseur de la pale. */
    val half: Double,
)

/** Bloc qui coulisse d'avant en arrière. */
data class Slider(
    /** Polygone au repos (position moyenne). */
    val poly: List<Vec>,
    /** Amplitude du déplacement. */
    val amp: Vec,
    val period: Double,
    val phase: Double,
)

/** Paire de portails : la balle entre par [a] et ressort par [b] avec la même vitesse. */
data class Portal(
    val a: Vec,
    val b: Vec,
    val r: Double,
)

data class HoleSize(
    val w: Double,
    val h: Double,
)

/** Un trou, décrit en données (identique au jeu web). */
data class HoleDef(
    val id: String,
    val num: Int,
    val world: WorldId,
    val name: String,
    /** Une phrase d'ambiance affichée au départ. */
    val tip: String,
    val par: Int,
    val size: HoleSize,
    val tee: Vec,
    val cup: Vec,
    val star: Vec,
    /** Contour du green : la balle reste à l'intérieur. */
    val green: List<Vec>,
    /** Obstacles fixes : la balle reste à l'extérieur. */
    val blocks: List<List<Vec>>,
    val zones: List<Zone>,
    val bumpers: List<Bumper>,
    val spinners: List<Spinner>,
    val sliders: List<Slider>,
    val portals: List<Portal>,
    val seed: Long,
)

data class WorldDef(
    val id: WorldId,
    val name: String,
    val subtitle: String,
    val holes: List<HoleDef>,
)
