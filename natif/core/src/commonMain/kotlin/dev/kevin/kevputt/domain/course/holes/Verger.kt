package dev.kevin.kevputt.domain.course.holes

import dev.kevin.kevputt.domain.course.Shapes.bar
import dev.kevin.kevputt.domain.course.Shapes.circle
import dev.kevin.kevputt.domain.course.Shapes.dir
import dev.kevin.kevputt.domain.course.Shapes.ellipse
import dev.kevin.kevputt.domain.course.Shapes.p
import dev.kevin.kevputt.domain.course.Shapes.rect
import dev.kevin.kevputt.domain.course.Shapes.roundRect
import dev.kevin.kevputt.domain.course.Shapes.rounded
import dev.kevin.kevputt.domain.course.SurfaceKind
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.course.Zone
import dev.kevin.kevputt.domain.course.hole

/** Île 1 — Le Verger suspendu : herbe tendre, bacs à sable, premier ruisseau. */
val VERGER =
    listOf(
        hole(
            WorldId.VERGER,
            num = 1,
            name = "Premier pas",
            tip = "Glisse vers l’arrière pour viser, relâche pour frapper.",
            par = 2,
            h = 480,
            green = roundRect(110, 40, 140, 400, 50),
            tee = p(180, 400),
            cup = p(180, 100),
            star = p(228, 250),
            blocks = listOf(circle(140, 250, 12, 12)),
        ),
        hole(
            WorldId.VERGER,
            num = 2,
            name = "Le Coude du pommier",
            tip = "Un rebond bien placé contre la bordure fait gagner un coup.",
            par = 3,
            h = 560,
            green = rounded(listOf(p(50, 40), p(320, 40), p(320, 170), p(175, 170), p(175, 520), p(50, 520)), 40, 5),
            tee = p(112, 480),
            cup = p(282, 104),
            star = p(78, 66),
            blocks = listOf(circle(120, 112, 22, 16)),
            zones = listOf(Zone(SurfaceKind.MOSS, ellipse(112, 300, 40, 26))),
        ),
        hole(
            WorldId.VERGER,
            num = 3,
            name = "Les Trois Pommes",
            tip = "Le sable freine fort : contourne-le ou frappe plus dur.",
            par = 3,
            h = 600,
            green = roundRect(40, 40, 280, 520, 80),
            tee = p(180, 510),
            cup = p(180, 92),
            star = p(76, 200),
            blocks = listOf(circle(124, 312, 26), circle(236, 312, 26), circle(180, 236, 26), circle(180, 400, 20)),
            zones = listOf(Zone(SurfaceKind.SAND, ellipse(180, 152, 96, 22))),
        ),
        hole(
            WorldId.VERGER,
            num = 4,
            name = "Le Ruisseau",
            tip = "Passe par le petit pont. Une balle à l’eau coûte un coup.",
            par = 3,
            h = 600,
            green = roundRect(40, 40, 280, 520, 56),
            tee = p(110, 500),
            cup = p(110, 108),
            star = p(290, 150),
            blocks = listOf(bar(p(214, 262), p(214, 338), 4), bar(p(276, 262), p(276, 338), 4)),
            zones =
                listOf(
                    Zone(
                        SurfaceKind.WATER,
                        listOf(p(20, 268), p(80, 260), p(150, 276), p(210, 266), p(210, 334), p(150, 344), p(80, 330), p(20, 338)),
                    ),
                    Zone(SurfaceKind.WATER, listOf(p(280, 266), p(340, 262), p(340, 336), p(280, 334))),
                    Zone(SurfaceKind.SAND, ellipse(200, 140, 34, 20)),
                ),
        ),
        hole(
            WorldId.VERGER,
            num = 5,
            name = "La Pente aux cerises",
            tip = "La colline pousse vers la droite. Vise plus haut que le trou.",
            par = 3,
            h = 620,
            green = roundRect(40, 40, 280, 540, 64),
            tee = p(180, 530),
            cup = p(98, 104),
            star = p(72, 330),
            blocks = listOf(circle(236, 124, 20), bar(p(40, 186), p(172, 186), 8)),
            zones =
                listOf(
                    Zone(SurfaceKind.SLOPE, rect(40, 200, 280, 240), dir(1, 0.15), 170.0),
                    Zone(SurfaceKind.SAND, rounded(rect(266, 220, 54, 240), 20)),
                ),
        ),
    )
