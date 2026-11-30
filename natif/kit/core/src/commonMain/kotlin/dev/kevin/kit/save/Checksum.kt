package dev.kevin.kit.save

/** Empreinte FNV-1a 32 bits sur les unités UTF-16 (identique à `Math.imul` des jeux web). */
fun fnv1a32(text: String): UInt {
    var h = 0x811c9dc5.toInt()
    for (c in text) {
        h = h xor c.code
        h *= 0x01000193
    }
    return h.toUInt()
}

/** Empreinte FNV-1a en hexadécimal sur 8 chiffres (format de KevAwalé). */
fun fnv1a(text: String): String = fnv1a32(text).toString(16).padStart(8, '0')

/** Empreinte FNV-1a en base 36, comme `(h >>> 0).toString(36)` (format de KevPutt). */
fun fnv1aBase36(text: String): String = fnv1a32(text).toString(36)
