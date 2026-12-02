package fr.pascal.listecourses.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.nowMs
import fr.pascal.listecourses.platform.Synchronized

/**
 * Journal des connexions avec les autres participants, tenu par ce téléphone seul (jamais synchronisé).
 * Une entrée par connexion : qui, par où (« à proximité » / « par Internet »), début et fin. 30 jours gardés.
 */
object ConnLog {
    data class Entry(val dev: String, val name: String, val via: String, val start: Long, val end: Long, val open: Boolean)

    private const val KEEP = 30L * 24 * 3600 * 1000
    private lateinit var file: PFile
    private val _entries = MutableStateFlow<List<Entry>>(emptyList())
    val entries: StateFlow<List<Entry>> = _entries

    @Synchronized
    fun init(f: PFile) {
        file = f
        val now = nowMs()
        val list = runCatching {
            val a = JSONArray(f.readText())
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                // une connexion restée ouverte à l'arrêt de l'appli se termine à sa dernière trace
                Entry(o.optString("dev"), o.optString("name"), o.optString("via"), o.optLong("start"), o.optLong("end"), false)
            }
        }.getOrDefault(emptyList())
        _entries.value = list.filter { now - it.end < KEEP }
        save()
    }

    /** Appelé à chaque changement des connexions (dev, nom, voie). */
    @Synchronized
    fun update(now: List<Triple<String, String, String>>) {
        if (!::file.isInitialized) return
        val t = nowMs()
        val live = now.map { it.first to it.third }.toSet()
        var l = _entries.value.map { e ->
            when {
                e.open && (e.dev to e.via) !in live -> e.copy(end = t, open = false)
                e.open -> e.copy(end = t)
                else -> e
            }
        }
        val opened = l.filter { it.open }.map { it.dev to it.via }.toSet()
        for ((dev, name, via) in now) if ((dev to via) !in opened) l = l + Entry(dev, name, via, t, t, true)
        _entries.value = l
        save()
    }

    /** Garde l'heure de fin à jour tant qu'une connexion dure (appelé régulièrement). */
    @Synchronized
    fun tick() {
        if (!::file.isInitialized || _entries.value.none { it.open }) return
        val t = nowMs()
        _entries.value = _entries.value.map { if (it.open) it.copy(end = t) else it }
        save()
    }

    private fun save() = runCatching {
        val a = JSONArray()
        _entries.value.forEach {
            a.put(JSONObject().put("dev", it.dev).put("name", it.name).put("via", it.via).put("start", it.start).put("end", it.end))
        }
        file.writeText(a.toString())
    }
}
