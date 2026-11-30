package dev.kevin.kevputt.domain.model

/** Longueur du guide de visée. */
enum class GuideLength(
    val code: String,
) {
    LONG("long"),
    COURT("court"),
    AUCUN("aucun"),
    ;

    companion object {
        fun fromCode(code: String?): GuideLength? = entries.firstOrNull { it.code == code }
    }
}

/** Qualité d'image (« Économe » = résolution plafonnée). */
enum class Quality(
    val code: String,
) {
    AUTO("auto"),
    BASSE("basse"),
    HAUTE("haute"),
    ;

    companion object {
        fun fromCode(code: String?): Quality? = entries.firstOrNull { it.code == code }
    }
}

data class Settings(
    val master: Double = 0.8,
    val music: Double = 0.45,
    val sfx: Double = 0.85,
    val guide: GuideLength = GuideLength.LONG,
    val vibration: Boolean = true,
    val quality: Quality = Quality.AUTO,
    /** Animations réduites (accessibilité). */
    val calm: Boolean = false,
)

/** Le carnet de l'appareil : records par trou, étoiles, meilleures cartes, compteurs. */
data class Records(
    /** Meilleur score par trou (ordre d'insertion conservé, comme l'objet JavaScript). */
    val best: Map<String, Int> = emptyMap(),
    /** Étoiles ramassées. */
    val stars: Set<String> = emptySet(),
    /** Meilleure carte par parcours (« grand » ou id d'île). */
    val bestRound: Map<String, Int> = emptyMap(),
    val rounds: Long = 0,
    val holesInOne: Long = 0,
    val shots: Long = 0,
) {
    val starCount: Int get() = stars.size
}

data class SaveData(
    val version: Int = SAVE_VERSION,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    val records: Records = Records(),
    val settings: Settings = Settings(),
    /** Noms des joueurs mémorisés pour la partie à plusieurs. */
    val names: List<String> = DEFAULT_NAMES,
    /** A vu l'explication du premier trou. */
    val tutorialSeen: Boolean = false,
) {
    companion object {
        const val SAVE_VERSION = 2
        val DEFAULT_NAMES = listOf("Kev", "Joueur 2", "Joueur 3", "Joueur 4")
        const val NAME_MAX = 12
    }
}
