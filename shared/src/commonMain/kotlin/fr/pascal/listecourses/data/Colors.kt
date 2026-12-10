package fr.pascal.listecourses.data

import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.Synchronized
import fr.pascal.listecourses.platform.nowMs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Couleurs choisies par l'utilisateur (2.6.8) : propres à ce téléphone et à ses PC reliés, jamais envoyées aux autres participants.
 * Clés : « i:liste:élément », « l:liste » (liste ou note), « g:groupe », « c:catégorie ». Valeur 0 = aucune couleur.
 * Chaque choix garde sa date : entre le téléphone et un PC, le plus récent gagne.
 */
object Colors {
    /** Palette commune (24 couleurs, d'après Open Color), aussi celle des cartes de fidélité. */
    val PALETTE: List<Long> = listOf(
        0xFFE03131, 0xFFA51D1D, 0xFFC2255C, 0xFFF06595, 0xFF862E9C, 0xFF9C36B5,
        0xFF7048E8, 0xFF3B4BC0, 0xFF2A4BC8, 0xFF1C7ED6, 0xFF1864AB, 0xFF4DABF7,
        0xFF1098AD, 0xFF0CA678, 0xFF087F5B, 0xFF2F9E44, 0xFF74B816, 0xFFC9C400,
        0xFFFAB005, 0xFFE67700, 0xFFF76707, 0xFF8D5524, 0xFF868E96, 0xFF212529,
    )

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
