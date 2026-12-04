package dev.kevin.kevputt.domain.course

import dev.kevin.kevputt.domain.geometry.Vec

/** Empreinte FNV-1a 32 bits d'une chaîne (unités UTF-16), non signée : graine du décor d'un trou. */
fun hashString(str: String): Long {
    var h = 2166136261L.toInt()
    for (c in str) {
        h = h xor c.code
        h *= 16777619
    }
    return h.toLong() and 0xffffffffL
}

/** Construit un trou avec les valeurs par défaut du jeu web (largeur fixe 360, portrait). */
@Suppress("LongParameterList")
fun hole(
    world: WorldId,
    num: Int,
    name: String,
    tip: String,
    par: Int,
    h: Int,
    green: List<Vec>,
    tee: Vec,
    cup: Vec,
    star: Vec,
    blocks: List<List<Vec>> = emptyList(),
    zones: List<Zone> = emptyList(),
    bumpers: List<Bumper> = emptyList(),
    spinners: List<Spinner> = emptyList(),
    sliders: List<Slider> = emptyList(),
    portals: List<Portal> = emptyList(),
): HoleDef {
    val id = "${world.code}-$num"
    return HoleDef(
        id = id,
        num = num,
        world = world,
        name = name,
        tip = tip,
        par = par,
        size = HoleSize(360.0, h.toDouble()),
        tee = tee,
        cup = cup,
        star = star,
        green = green,
        blocks = blocks,
        zones = zones,
        bumpers = bumpers,
        spinners = spinners,
        sliders = sliders,
        portals = portals,
        seed = hashString(id),
    )
}
