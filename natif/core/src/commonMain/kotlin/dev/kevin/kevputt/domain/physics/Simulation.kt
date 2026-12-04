package dev.kevin.kevputt.domain.physics

import dev.kevin.kevputt.domain.course.SurfaceKind
import dev.kevin.kevputt.domain.geometry.Vec
import dev.kevin.kevputt.domain.geometry.closestOnSegment
import dev.kevin.kevputt.domain.geometry.dist
import dev.kevin.kit.math.JsMath
import kotlin.math.max
import kotlin.math.min

enum class BallStatus { ROLLING, STOPPED, SUNK, WATER }

/** État de la balle, modifié en place pendant la simulation (comme le jeu web). */
class BallState(
    var pos: Vec,
    var vel: Vec = Vec.ZERO,
    /** Temps du trou (anime moulins et blocs, continue entre les coups). */
    var t: Double = 0.0,
    /** Temps écoulé depuis la frappe. */
    var shotT: Double = 0.0,
    var status: BallStatus = BallStatus.STOPPED,
    var starTaken: Boolean = false,
    /** Anti-rebond des portails. */
    var portalCooldown: Double = 0.0,
) {
    fun copy(
        pos: Vec = this.pos,
        t: Double = this.t,
    ): BallState = BallState(pos, vel, t, shotT, status, starTaken, portalCooldown)

    companion object {
        fun resting(
            pos: Vec,
            t: Double = 0.0,
            starTaken: Boolean = false,
        ): BallState = BallState(pos = pos, t = t, starTaken = starTaken)
    }
}

/** Ce qui arrive pendant un coup : sons, effets, compteurs. */
sealed interface SimEvent {
    data class Wall(
        val force: Double,
        val at: Vec,
    ) : SimEvent

    data class BumperHit(
        val at: Vec,
    ) : SimEvent

    data class PortalJump(
        val from: Vec,
        val to: Vec,
    ) : SimEvent

    data class Star(
        val at: Vec,
    ) : SimEvent

    data class Sink(
        val at: Vec,
    ) : SimEvent

    data class Water(
        val at: Vec,
    ) : SimEvent

    data class Lip(
        val at: Vec,
    ) : SimEvent
}

/** Résultat d'un coup simulé jusqu'à l'arrêt. */
class ShotResult(
    val final: BallState,
    val path: List<Vec>,
    val events: List<SimEvent>,
)

/** Simulation à pas fixe (240 Hz), identique bit pour bit à celle du jeu web. */
object Simulation {
    /** Frappe : angle (rad, repère écran) et puissance dans [0, 1]. */
    fun strike(
        b: BallState,
        angle: Double,
        power: Double,
    ): BallState {
        val p = max(0.0, min(1.0, power))
        return BallState(
            pos = b.pos,
            vel = Vec.fromAngle(angle, p * Physics.MAX_SHOT_SPEED),
            t = b.t,
            shotT = 0.0,
            status = BallStatus.ROLLING,
            starTaken = b.starTaken,
            portalCooldown = b.portalCooldown,
        )
    }

    private fun surfaceOf(kind: SurfaceKind?): SurfaceParams =
        when (kind) {
            SurfaceKind.SAND -> SurfaceParams.SAND
            SurfaceKind.ICE -> SurfaceParams.ICE
            SurfaceKind.MOSS -> SurfaceParams.MOSS
            SurfaceKind.DECK -> SurfaceParams.DECK
            else -> SurfaceParams.GRASS
        }

    /** Résout un contact balle/segment ; [vObs] = vitesse de l'obstacle au point de contact. */
    @Suppress("LongParameterList")
    private fun collideSegment(
        b: BallState,
        a: Vec,
        c: Vec,
        half: Double,
        vObs: Vec?,
        ev: MutableList<SimEvent>?,
    ) {
        val q = closestOnSegment(b.pos, a, c)
        val dx = b.pos.x - q.x
        val dy = b.pos.y - q.y
        val d = JsMath.hypot(dx, dy)
        val minD = Physics.BALL_R + half
        if (d >= minD || d < 1e-9) return
        val n = Vec(dx / d, dy / d)
        b.pos = q + n * (minD + 0.01)
        val rel = if (vObs != null) b.vel - vObs else b.vel
        val vn = rel dot n
        if (vn < 0) {
            val tan = rel - n * vn
            var nv = tan * Physics.WALL_TANGENT_KEEP + n * (-vn * Physics.WALL_RESTITUTION)
            if (vObs != null) nv += vObs
            b.vel = nv
            if (ev != null && -vn > 60) ev.add(SimEvent.Wall(min(1.0, -vn / 700), q))
        } else if (vObs != null) {
            // L'obstacle rattrape la balle : on lui transmet sa vitesse normale.
            val on = vObs dot n
            if (on > (b.vel dot n)) b.vel = b.vel + n * (on - (b.vel dot n))
        }
    }

    /** Avance la balle d'un pas fixe. Modifie [b] en place. */
    @Suppress("CyclomaticComplexMethod", "LongMethod", "ReturnCount")
    fun step(
        h: CompiledHole,
        b: BallState,
        ev: MutableList<SimEvent>? = null,
    ) {
        val def = h.def
        b.t += Physics.DT
        if (b.status != BallStatus.ROLLING) return
        b.shotT += Physics.DT
        if (b.portalCooldown > 0) b.portalCooldown -= Physics.DT

        val zone = h.zoneAt(b.pos)
        val kind = zone?.kind
        var ax = 0.0
        var ay = 0.0
        val zDir = zone?.dir
        val zStrength = zone?.strength
        val pushes = kind == SurfaceKind.SLOPE || kind == SurfaceKind.BOOST
        if (pushes && zDir != null && zStrength != null && zStrength != 0.0) {
            ax += zDir.x * zStrength
            ay += zDir.y * zStrength
        }
        b.vel = Vec(b.vel.x + ax * Physics.DT, b.vel.y + ay * Physics.DT)
        val surf = surfaceOf(kind)
        val sp = b.vel.length
        if (sp > 0) {
            val dec = (surf.mu + surf.drag * sp) * Physics.DT
            val ns = max(0.0, sp - dec)
            b.vel = b.vel * (ns / sp)
        }
        b.pos = Vec(b.pos.x + b.vel.x * Physics.DT, b.pos.y + b.vel.y * Physics.DT)

        // Murs fixes.
        for (i in h.segsNear(b.pos)) {
            val s = h.segs[i]
            collideSegment(b, s.a, s.b, 0.0, null, ev)
        }
        // Blocs coulissants.
        for (sl in def.sliders) {
            val poly = Movers.sliderPoly(sl, b.t)
            val vo = Movers.sliderVelocity(sl, b.t)
            var j = poly.size - 1
            for (i in poly.indices) {
                collideSegment(b, poly[j], poly[i], 0.0, vo, ev)
                j = i
            }
        }
        // Moulins.
        for (s in def.spinners) {
            if (dist(b.pos, s.c) > s.len + s.half + Physics.BALL_R + 2) continue
            for (bl in Movers.spinnerBlades(s, b.t)) {
                val q = closestOnSegment(b.pos, bl.a, bl.b)
                val r = q - s.c
                val vo = Vec(-r.y * s.speed, r.x * s.speed)
                collideSegment(b, bl.a, bl.b, s.half, vo, ev)
            }
        }
        // Champignons.
        for (bu in def.bumpers) {
            val d = dist(b.pos, bu.c)
            val minD = bu.r + Physics.BALL_R
            if (d < minD && d > 1e-9) {
                val n = (b.pos - bu.c) * (1 / d)
                b.pos = bu.c + n * (minD + 0.01)
                val vn = b.vel dot n
                if (vn < 0) {
                    val tan = b.vel - n * vn
                    val out = min(Physics.BUMPER_MAX, max(220.0, -vn * Physics.BUMPER_KICK))
                    b.vel = tan + n * out
                    ev?.add(SimEvent.BumperHit(bu.c))
                }
            }
        }
        // Portails.
        if (b.portalCooldown <= 0) {
            for (p in def.portals) {
                if (dist(b.pos, p.a) < p.r) {
                    ev?.add(SimEvent.PortalJump(p.a, p.b))
                    b.pos = p.b
                    b.portalCooldown = 0.6
                    break
                }
            }
        }
        // Étoile.
        if (!b.starTaken && dist(b.pos, def.star) < Physics.STAR_R) {
            b.starTaken = true
            ev?.add(SimEvent.Star(def.star))
        }
        // Trou.
        val dc = dist(b.pos, def.cup)
        val speed = b.vel.length
        if (dc < Physics.CUP_R - Physics.BALL_R * 0.35) {
            if (speed < Physics.CUP_CAPTURE_SPEED) {
                b.status = BallStatus.SUNK
                b.pos = def.cup
                b.vel = Vec.ZERO
                ev?.add(SimEvent.Sink(def.cup))
                return
            }
            // Trop vite : la balle « lèche » le trou et perd de la vitesse.
            b.vel = b.vel * 0.985
            if (ev != null && dc < 2) ev.add(SimEvent.Lip(def.cup))
        } else if (dc < Physics.CUP_R + 4 && speed < 120) {
            // Légère attraction autour des lèvres.
            val pull = (def.cup - b.pos) * ((1 / max(dc, 1.0)) * 140 * Physics.DT)
            b.vel = b.vel + pull
        }
        // Eau.
        if (kind == SurfaceKind.WATER) {
            b.status = BallStatus.WATER
            b.vel = Vec.ZERO
            ev?.add(SimEvent.Water(b.pos))
            return
        }
        // Arrêt.
        val slopeA = if (kind == SurfaceKind.SLOPE || kind == SurfaceKind.BOOST) zone?.strength ?: 0.0 else 0.0
        if ((b.vel.length < Physics.STOP_SPEED && slopeA < Physics.SLOPE_STATIC) || b.shotT > Physics.MAX_SHOT_TIME) {
            b.status = BallStatus.STOPPED
            b.vel = Vec.ZERO
        }
    }

    /** Simule un coup jusqu'à l'arrêt ; [sampleEvery] : un point de trajectoire tous les n pas (0 = aucun). */
    fun simulateShot(
        h: CompiledHole,
        start: BallState,
        angle: Double,
        power: Double,
        sampleEvery: Int = 0,
    ): ShotResult {
        val b = strike(start, angle, power)
        val path = ArrayList<Vec>()
        if (sampleEvery > 0) path.add(b.pos)
        val events = ArrayList<SimEvent>()
        var n = 0
        while (b.status == BallStatus.ROLLING) {
            step(h, b, events)
            if (sampleEvery > 0 && ++n % sampleEvery == 0) path.add(b.pos)
        }
        if (sampleEvery > 0) path.add(b.pos)
        return ShotResult(b, path, events)
    }

    /** Trajectoire courte pour le guide de visée (jusqu'au premier contact ou la durée donnée). */
    fun previewPath(
        h: CompiledHole,
        start: BallState,
        angle: Double,
        power: Double,
        maxT: Double,
        stopAtBounce: Boolean = true,
    ): List<Vec> {
        val b = strike(start, angle, power)
        val out = arrayListOf(b.pos)
        val ev = ArrayList<SimEvent>()
        var n = 0
        while (b.status == BallStatus.ROLLING && b.shotT < maxT) {
            step(h, b, ev)
            if (++n % 6 == 0) out.add(b.pos)
            if (stopAtBounce && ev.isNotEmpty() && ev.any { it !is SimEvent.Star }) break
        }
        out.add(b.pos)
        return out
    }
}
