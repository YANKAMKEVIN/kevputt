package dev.kevin.kevputt.domain.course.holes

import dev.kevin.kevputt.domain.course.Bumper
import dev.kevin.kevputt.domain.course.Portal
import dev.kevin.kevputt.domain.course.Shapes.bar
import dev.kevin.kevputt.domain.course.Shapes.circle
import dev.kevin.kevputt.domain.course.Shapes.ellipse
import dev.kevin.kevputt.domain.course.Shapes.p
import dev.kevin.kevputt.domain.course.Shapes.rect
import dev.kevin.kevputt.domain.course.Shapes.roundRect
import dev.kevin.kevputt.domain.course.Spinner
import dev.kevin.kevputt.domain.course.SurfaceKind
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.course.Zone
import dev.kevin.kevputt.domain.course.hole

/** Île 3 — La Baie des Lanternes : nuit, méduses rebondissantes, pontons, portails. */
val BAIE =
    listOf(
        hole(
            WorldId.BAIE,
            num = 10,
            name = "Les Méduses",
            tip = "Les méduses renvoient la balle plus fort qu’elle n’arrive.",
            par = 3,
            h = 640,
            green = roundRect(40, 40, 280, 560, 64),
            tee = p(180, 540),
            cup = p(180, 92),
            star = p(64, 300),
            bumpers =
                listOf(
                    Bumper(p(120, 224), 16.0),
                    Bumper(p(240, 224), 16.0),
                    Bumper(p(180, 300), 16.0),
                    Bumper(p(120, 380), 16.0),
                    Bumper(p(240, 380), 16.0),
                    Bumper(p(180, 156), 13.0),
                ),
        ),
        hole(
            WorldId.BAIE,
            num = 11,
            name = "Le Phare",
            tip = "Le faisceau du phare balaie le goulet. Passe entre deux tours.",
            par = 3,
            h = 620,
            green = roundRect(60, 40, 240, 540, 44),
            tee = p(180, 520),
            cup = p(180, 100),
            star = p(180, 196),
            blocks =
                listOf(
                    listOf(p(60, 276), p(138, 320), p(60, 364)),
                    listOf(p(300, 276), p(222, 320), p(300, 364)),
                ),
            spinners = listOf(Spinner(p(180, 320), len = 48.0, arms = 2, speed = 1.6, phase = 0.0, half = 5.0)),
            zones = listOf(Zone(SurfaceKind.SAND, ellipse(120, 150, 30, 18))),
        ),
        hole(
            WorldId.BAIE,
            num = 12,
            name = "Passe-Lanterne",
            tip = "Le portail lumineux mène de l’autre côté de l’eau.",
            par = 3,
            h = 620,
            green = roundRect(40, 40, 280, 540, 50),
            tee = p(120, 520),
            cup = p(262, 112),
            star = p(110, 168),
            portals = listOf(Portal(p(286, 470), p(72, 220), 14.0)),
            zones =
                listOf(
                    Zone(
                        SurfaceKind.WATER,
                        listOf(p(20, 276), p(120, 290), p(240, 270), p(340, 288), p(340, 396), p(240, 380), p(120, 400), p(20, 386)),
                    ),
                ),
            blocks = listOf(circle(200, 470, 16), circle(176, 176, 22)),
            bumpers = listOf(Bumper(p(270, 196), 12.0)),
        ),
        hole(
            WorldId.BAIE,
            num = 13,
            name = "Les Pontons",
            tip = "Reste sur les planches. Ici, le dosage compte plus que la force.",
            par = 5,
            h = 700,
            green = roundRect(30, 40, 300, 620, 40),
            tee = p(70, 616),
            cup = p(150, 108),
            star = p(290, 330),
            blocks = listOf(bar(p(30, 368), p(236, 368), 3), bar(p(254, 176), p(330, 176), 3), bar(p(102, 184), p(102, 240), 3)),
            zones =
                listOf(
                    Zone(SurfaceKind.WATER, rect(20, 30, 320, 640)),
                    Zone(SurfaceKind.DECK, rect(20, 372, 92, 300)),
                    Zone(SurfaceKind.DECK, rect(20, 372, 320, 68)),
                    Zone(SurfaceKind.DECK, rect(248, 180, 92, 260)),
                    Zone(SurfaceKind.DECK, rect(106, 180, 234, 64)),
                    Zone(SurfaceKind.DECK, rect(112, 136, 76, 108)),
                    Zone(SurfaceKind.DECK, circle(150, 108, 50, 20)),
                ),
        ),
        hole(
            WorldId.BAIE,
            num = 14,
            name = "Le Moulin de la baie",
            tip = "Le moulin garde l’entrée. Compte ses ailes.",
            par = 3,
            h = 600,
            green = roundRect(60, 40, 240, 520, 50),
            tee = p(180, 500),
            cup = p(180, 110),
            star = p(92, 150),
            blocks = listOf(rect(60, 214, 92, 40), rect(208, 214, 92, 40)),
            spinners = listOf(Spinner(p(180, 290), len = 44.0, arms = 4, speed = 1.15, phase = 0.4, half = 4.0)),
            bumpers = listOf(Bumper(p(262, 420), 13.0)),
        ),
    )
