package dev.kevin.kevputt.domain.course.holes

import dev.kevin.kevputt.domain.course.Shapes.bar
import dev.kevin.kevputt.domain.course.Shapes.circle
import dev.kevin.kevputt.domain.course.Shapes.dir
import dev.kevin.kevputt.domain.course.Shapes.ellipse
import dev.kevin.kevputt.domain.course.Shapes.p
import dev.kevin.kevputt.domain.course.Shapes.rect
import dev.kevin.kevputt.domain.course.Shapes.roundRect
import dev.kevin.kevputt.domain.course.Shapes.rounded
import dev.kevin.kevputt.domain.course.Slider
import dev.kevin.kevputt.domain.course.SurfaceKind
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.course.Zone
import dev.kevin.kevputt.domain.course.hole
import kotlin.math.PI

/** Île 2 — Les Dunes de cuivre : dunes qui roulent, tapis volants, portes de grès. */
val DUNES =
    listOf(
        hole(
            WorldId.DUNES,
            num = 6,
            name = "Dune bleue",
            tip = "Les dunes font dériver la balle. Laisse-les travailler pour toi.",
            par = 3,
            h = 640,
            green = roundRect(40, 40, 280, 560, 44),
            tee = p(92, 552),
            cup = p(262, 112),
            star = p(292, 330),
            blocks = listOf(bar(p(40, 424), p(232, 424), 10), bar(p(128, 240), p(320, 240), 10)),
            zones =
                listOf(
                    Zone(SurfaceKind.SLOPE, rect(40, 256, 280, 156), dir(-1, 0), 80.0),
                    Zone(SurfaceKind.SAND, ellipse(200, 520, 40, 22)),
                    Zone(SurfaceKind.SAND, ellipse(150, 120, 40, 26)),
                ),
        ),
        hole(
            WorldId.DUNES,
            num = 7,
            name = "Le Tapis du marchand",
            tip = "Le tapis volant accélère tout ce qui passe dessus.",
            par = 2,
            h = 700,
            green =
                rounded(
                    listOf(
                        p(100, 560),
                        p(150, 560),
                        p(150, 180),
                        p(80, 180),
                        p(80, 40),
                        p(280, 40),
                        p(280, 180),
                        p(210, 180),
                        p(210, 560),
                        p(260, 560),
                        p(260, 670),
                        p(100, 670),
                    ),
                    22,
                    5,
                ),
            tee = p(180, 620),
            cup = p(180, 98),
            star = p(104, 64),
            zones =
                listOf(
                    Zone(SurfaceKind.BOOST, rect(150, 300, 60, 130), dir(0, -1), 900.0),
                    Zone(SurfaceKind.SAND, ellipse(240, 140, 30, 22)),
                    Zone(SurfaceKind.SAND, ellipse(120, 140, 30, 22)),
                ),
            blocks = listOf(circle(180, 150, 9, 10)),
        ),
        hole(
            WorldId.DUNES,
            num = 8,
            name = "Les Portes coulissantes",
            tip = "Attends que la porte s’ouvre. Le tempo compte.",
            par = 3,
            h = 640,
            green = roundRect(80, 40, 200, 560, 44),
            tee = p(180, 552),
            cup = p(180, 100),
            star = p(112, 172),
            sliders =
                listOf(
                    Slider(rect(130, 384, 100, 24), p(50, 0), 3.0, 0.0),
                    Slider(rect(130, 240, 100, 24), p(50, 0), 2.4, PI),
                ),
            zones = listOf(Zone(SurfaceKind.SAND, ellipse(240, 470, 30, 20))),
        ),
        hole(
            WorldId.DUNES,
            num = 9,
            name = "L’Oasis",
            tip = "Fais le tour de l’oasis. Le tapis de gauche est un raccourci.",
            par = 3,
            h = 700,
            green = roundRect(30, 40, 300, 620, 84),
            tee = p(180, 612),
            cup = p(180, 96),
            star = p(300, 232),
            blocks = listOf(bar(p(108, 172), p(252, 172), 8), circle(200, 330, 14)),
            zones =
                listOf(
                    Zone(SurfaceKind.WATER, ellipse(180, 360, 88, 128, 26)),
                    Zone(SurfaceKind.BOOST, rect(40, 300, 44, 110), dir(0, -1), 520.0),
                    Zone(SurfaceKind.SAND, ellipse(296, 380, 26, 70)),
                    Zone(SurfaceKind.SLOPE, rect(30, 520, 300, 50), dir(0, 1), 60.0),
                ),
        ),
    )
