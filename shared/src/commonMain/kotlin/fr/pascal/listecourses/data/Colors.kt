package fr.pascal.listecourses.data

import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.Synchronized
import fr.pascal.listecourses.platform.nowMs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Couleurs choisies par l'utilisateur (2.6.8) : propres à ce téléphone et à ses PC reliés. Envoyées aux autres participants seulement
 * à l'invitation (op « colors ») et avec « Diffuser mon organisation » (2.7.3) ; ensuite chaque changement reste local.
 * Clés : « i:liste:élément », « l:liste » (liste ou note), « g:groupe », « c:catégorie », « k:section ». Valeur 0 = aucune couleur.
 * Chaque choix garde sa date : entre le téléphone et un PC, le plus récent gagne.
 */
object Colors {
    /** Palette commune (24 couleurs, d'après Open Color), aussi celle des cartes de fidélité. */
    val PALETTE: List<Long> = listOf(
        0xFFE03131, 0xFFA51D1D, 0xFFC2255C, 0xFFF06595, 0xFF9C36B5,
        0xFF7048E8, 0xFF2A4BC8, 0xFF1C7ED6, 0xFF1864AB, 0xFF4DABF7,
        0xFF1098AD, 0xFF0CA678, 0xFF087F5B, 0xFF2F9E44, 0xFF74B816, 0xFFC9C400,
        0xFFFAB005, 0xFFE67700, 0xFFF76707, 0xFF8D5524, 0xFF868E96, 0xFF212529,
    )

    /** Blanc (2.7.2) : un rond de la grille comme les autres depuis 2.7.5 (22 couleurs + blanc + « pas de couleur » = 24 ; 46 + 2 = 48 pour les cartes) ; bord gris clair. */
    const val WHITE: Long = 0xFFFFFFFF

    /** Palette des cartes de fidélité (2.7.2, choix de Pascal) : 48 couleurs rangées par teinte, gris à la fin. */
    val PALETTE48: List<Long> = listOf(
        0xFFFF8787, 0xFFFF6B6B, 0xFFE03131, 0xFFA51D1D, 0xFF7A1F2B, 0xFFC4552B, 0xFFFFA94D, 0xFFF76707,
        0xFFE67700, 0xFF8D5524, 0xFF5C3A1E, 0xFFC29A5B, 0xFFFAB005, 0xFFD4A017, 0xFFC9C400, 0xFF7D7A3A,
        0xFF94D82D, 0xFF74B816, 0xFF5C7A1F, 0xFF2F9E44, 0xFF38D9A9, 0xFF12B886, 0xFF0CA678, 0xFF087F5B,
        0xFF22B8CF, 0xFF1098AD, 0xFF0B7285, 0xFF4DABF7, 0xFF1C7ED6, 0xFF4A6FA5, 0xFF1864AB, 0xFF748FFC,
        0xFF2A4BC8, 0xFF1B2A6B, 0xFFB197FC, 0xFF7048E8, 0xFFCC5DE8, 0xFF9C36B5,
        0xFF5A1F5C, 0xFFFAA2C1, 0xFFF06595, 0xFFD6336C, 0xFFC2255C, 0xFF868E96, 0xFF6C7A91, 0xFF212529,
    )

    /** Couleur claire (blanc, pastels) : texte foncé par-dessus. */
    fun light(c: Long): Boolean {
        val r = (c shr 16) and 0xFF; val g = (c shr 8) and 0xFF; val b = c and 0xFF
        return 0.299 * r + 0.587 * g + 0.114 * b > 200
    }

    data class Pick(val c: Long, val at: Long)

    private var file: PFile? = null
    private val _all = MutableStateFlow<Map<String, Pick>>(emptyMap())
    val all: StateFlow<Map<String, Pick>> = _all

    fun init(f: PFile) {
        file = f
        runCatching { _all.value = parse(JSONObject(f.readText())) }
    }

    private fun parse(o: JSONObject): Map<String, Pick> = o.keys().asSequence().mapNotNull { k ->
        val v = o.optJSONObject(k) ?: return@mapNotNull null
        k to Pick(v.optLong("c"), v.optLong("at"))
    }.toMap()

    fun itemKey(listId: String, itemId: String) = "i:$listId:$itemId"
    fun listKey(listId: String) = "l:$listId"
    fun groupKey(g: String) = "g:$g"
    fun catKey(c: String) = "c:$c"
    /** Section de l'écran Listes (2.7.2) : « shop », « todo », « action » ou « note ». */
    fun sectionKey(k: String) = "k:$k"

    /** Couleur choisie pour [key] (null : aucune). */
    fun of(key: String, m: Map<String, Pick> = _all.value): Long? = m[key]?.c?.takeIf { it != 0L }

    @Synchronized
    fun set(key: String, color: Long?) {
        val cur = _all.value[key]
        if ((cur?.c ?: 0L).takeIf { it != 0L } == color) return
        _all.value = _all.value + (key to Pick(color ?: 0L, maxOf(nowMs(), (cur?.at ?: 0L) + 1)))
        save()
    }

    /** Groupe ou catégorie renommés : la couleur suit le nouveau nom. */
    fun rename(oldKey: String, newKey: String) {
        val c = of(oldKey) ?: return
        set(newKey, c); set(oldKey, null)
    }

    /** Couleurs du moment d'une liste (2.7.3) : la liste, ses éléments et les catégories données ; seulement celles choisies. */
    fun forList(listId: String, itemIds: Collection<String>, cats: Collection<String>): JSONObject {
        val o = JSONObject()
        val m = _all.value
        (listOf(listKey(listId)) + itemIds.map { itemKey(listId, it) } + cats.map { catKey(it) }).forEach { k -> of(k, m)?.let { o.put(k, it) } }
        return o
    }

    /** Couleurs d'une organisation acceptée (2.7.3) : celles de l'expéditeur remplacent les miennes pour [keys] (sans couleur chez lui = sans couleur). */
    fun adopt(col: JSONObject, keys: Collection<String>) {
        (keys + col.keys().asSequence()).toSet().forEach { k -> set(k, col.optLong(k).takeIf { it != 0L }) }
    }

    /** Couleurs reçues avec une invitation (2.7.3) : prises seulement là où je n'ai encore rien choisi. */
    fun fillMissing(col: JSONObject) {
        col.keys().asSequence().toList().forEach { k -> if (_all.value[k] == null) col.optLong(k).takeIf { it != 0L }?.let { set(k, it) } }
    }

    fun json(): JSONObject {
        val o = JSONObject()
        _all.value.forEach { (k, p) -> o.put(k, JSONObject().put("c", p.c).put("at", p.at)) }
        return o
    }

    /** Couleurs reçues d'un PC relié ou d'une sauvegarde : le choix le plus récent gagne, clé par clé. */
    @Synchronized
    fun merge(o: JSONObject) {
        val inc = parse(o)
        var ch = false
        val m = _all.value.toMutableMap()
        inc.forEach { (k, p) -> if (p.at > (m[k]?.at ?: -1L)) { m[k] = p; ch = true } }
        if (ch) { _all.value = m; save() }
    }

    private fun save() { runCatching { file?.writeText(json().toString()) } }
}
