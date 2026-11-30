package dev.kevin.kevputt.domain.course.holes

import dev.kevin.kevputt.domain.course.Bumper
import dev.kevin.kevputt.domain.course.Shapes.bar
import dev.kevin.kevputt.domain.course.Shapes.circle
import dev.kevin.kevputt.domain.course.Shapes.dir
import dev.kevin.kevputt.domain.course.Shapes.ellipse
import dev.kevin.kevputt.domain.course.Shapes.p
import dev.kevin.kevputt.domain.course.Shapes.rect
import dev.kevin.kevputt.domain.course.Shapes.roundRect
import dev.kevin.kevputt.domain.course.Slider
import dev.kevin.kevputt.domain.course.Spinner
import dev.kevin.kevputt.domain.course.SurfaceKind
import dev.kevin.kevputt.domain.course.WorldId
import dev.kevin.kevputt.domain.course.Zone
import dev.kevin.kevputt.domain.course.hole

/** Île 4 — Le Glacier aux échos : glace vive, mousse qui freine, grand final. */
val GLACIER =
    listOf(
        hole(
            WorldId.GLACIER,
            num = 15,
            name = "Patinoire",
            tip = "Sur la glace, la balle ne s’arrête presque plus. Frappe doucement.",
            par = 2,
            h = 640,
            green = roundRect(70, 40, 220, 560, 96),
            tee = p(180, 540),
            cup = p(180, 120),
            star = p(104, 224),
            blocks = listOf(circle(132, 336, 18), circle(232, 404, 18)),
            zones =
                listOf(
                    Zone(SurfaceKind.ICE, rect(60, 30, 240, 580)),
                    Zone(SurfaceKind.MOSS, ellipse(180, 128, 64, 44)),
                ),
        ),
        hole(
            WorldId.GLACIER,
            num = 16,
            name = "Les Stalactites",
            tip = "Les couloirs gelés renvoient tout. Utilise les rebonds.",
            par = 4,
            h = 680,
            green = roundRect(40, 40, 280, 600, 40),
            tee = p(90, 592),
            cup = p(272, 100),
            star = p(62, 410),
            blocks =
                listOf(
                    bar(p(40, 482), p(240, 482), 9),
                    bar(p(120, 342), p(320, 342), 9),
                    bar(p(40, 202), p(240, 202), 9),
                    circle(180, 412, 10),
                    circle(180, 272, 10),
                ),
            zones =
                listOf(
                    Zone(SurfaceKind.ICE, rect(40, 352, 280, 120)),
                    Zone(SurfaceKind.ICE, rect(40, 212, 280, 120)),
                    Zone(SurfaceKind.MOSS, ellipse(272, 104, 40, 30)),
                ),
        ),
        hole(
            WorldId.GLACIER,
            num = 17,
            name = "Le Toboggan",
            tip = "Le toboggan propulse vers le haut. Les champignons de givre amortissent.",
            par = 3,
            h = 700,
            green = roundRect(40, 40, 280, 620, 56),
            tee = p(270, 610),
            cup = p(180, 122),
            star = p(64, 470),
            blocks = listOf(bar(p(110, 520), p(320, 520), 9)),
            zones =
                listOf(
                    Zone(SurfaceKind.SLOPE, rect(40, 300, 280, 130), dir(0, -1), 190.0),
                    Zone(SurfaceKind.ICE, rect(40, 50, 280, 240)),
                    Zone(SurfaceKind.MOSS, ellipse(180, 128, 46, 30)),
                    Zone(SurfaceKind.SAND, ellipse(180, 470, 46, 24)),
                ),
            bumpers = listOf(Bumper(p(76, 80), 14.0), Bumper(p(284, 80), 14.0)),
        ),
        hole(
            WorldId.GLACIER,
            num = 18,
            name = "Le Grand Écho",
            tip = "Le final : porte, glace, moulin et sable. Garde ton calme.",
            par = 5,
            h = 900,
            green = roundRect(30, 40, 300, 820, 60),
            tee = p(180, 812),
            cup = p(110, 110),
            star = p(300, 84),
            blocks = listOf(bar(p(30, 600), p(250, 600), 9), bar(p(110, 400), p(330, 400), 9), bar(p(30, 190), p(250, 190), 9)),
            sliders = listOf(Slider(rect(130, 676, 100, 22), p(70, 0), 3.2, 0.0)),
            spinners = listOf(Spinner(p(180, 296), len = 52.0, arms = 3, speed = 1.3, phase = 0.0, half = 4.0)),
            bumpers = listOf(Bumper(p(110, 500), 15.0), Bumper(p(214, 520), 15.0)),
            zones =
                listOf(
                    Zone(SurfaceKind.ICE, rect(30, 410, 300, 180)),
                    Zone(SurfaceKind.SAND, ellipse(176, 120, 40, 20)),
                    Zone(SurfaceKind.MOSS, ellipse(110, 110, 34, 24)),
                ),
        ),
    )
