package fr.pascal.listecourses.data

/**
 * Style « comme la vraie carte » : site, logo et couleur de l'enseigne d'une carte de fidélité.
 * Seule l'adresse du site de l'enseigne part en ligne, jamais le numéro ni le code de la carte.
 */
object Brand {
    /** Sites à essayer pour ce magasin : celui de la liste [Stores], sinon nom.fr puis nom.com. */
    fun candidates(store: String, dom: String = ""): List<String> {
        if (dom.isNotEmpty()) return listOf(dom)
        Stores.find(store)?.domain?.takeIf { it.isNotEmpty() }?.let { return listOf(it) }
        val n = Categories.normalize(store).replace(Regex("[^a-z0-9]"), "")
        if (n.length < 2) return emptyList()
        return listOf("$n.fr", "$n.com")
    }

    /** Couleur annoncée par le site (`<meta name="theme-color">`), si elle est nette (ni blanc, ni noir, ni gris). */
    fun themeColor(html: String): Long? {
        val tag = Regex("<meta[^>]*theme-color[^>]*>", RegexOption.IGNORE_CASE).find(html)?.value ?: return null
        val hex = Regex("content\\s*=\\s*[\"']?\\s*#([0-9a-fA-F]{6}|[0-9a-fA-F]{3})\\b").find(tag)?.groupValues?.get(1) ?: return null
        val full = if (hex.length == 3) hex.map { "$it$it" }.joinToString("") else hex
        return (0xFF000000L or full.toLong(16)).takeIf { usable(it) }
    }

    /** Couleur assez vive pour un fond de carte avec texte blanc. */
    fun usable(argb: Long): Boolean {
        val r = ((argb shr 16) and 0xFF).toInt(); val g = ((argb shr 8) and 0xFF).toInt(); val b = (argb and 0xFF).toInt()
        val mx = maxOf(r, g, b); val mn = minOf(r, g, b)
        val light = (mx + mn) / 2
        val sat = if (mx == 0) 0.0 else (mx - mn).toDouble() / mx
        return light in 25..225 && sat > 0.25
    }
}
