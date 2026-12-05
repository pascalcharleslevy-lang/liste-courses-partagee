package fr.pascal.listecourses.data

import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.Synchronized
import fr.pascal.listecourses.platform.locked
import fr.pascal.listecourses.platform.nowMs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * PC reliés à ce téléphone (ListUp dans le navigateur, docs/pc/ sur la page GitHub).
 *
 * Un PC relié n'est pas un participant de plus : il agit sous l'identité de ce téléphone (même « dev »,
 * même prénom) et a toutes ses listes. Pour la synchro il a son propre identifiant de transport
 * (« zzpc… ») et parle par les relais, comme un téléphone joignable seulement par Internet.
 *
 * Liaison : le PC affiche un QR code « listup-pc:<pid>.<clé> », le téléphone le scanne. Un canal personnel
 * chiffré avec cette clé relie alors les deux (sujet = Nostr.topic("self:<pid>", clé)) :
 *   PC → téléphone   {k:"hi", tid, ver, ua, lists:[{id,key,name}], gone:[{id,at}]}   toutes les 20 s
 *   téléphone → PC   {k:"id", dev, name, lists:[…], gone:[…], org:{cats,prod}}   en réponse
 *   l'un ou l'autre  {k:"bye"}                                                    PC délié
 * Les listes créées ou rejointes d'un côté apparaissent de l'autre ; une liste supprimée d'un côté
 * l'est aussi de l'autre (liste « gone » gardée 30 jours).
 */
object PcLink {
    const val PAGE = "pascalcharleslevy-lang.github.io/liste-courses-partagee/pc"

    data class Pc(
        val pid: String, val key: String, val at: Long,
        val tid: String = "", val ua: String = "", val ver: String = "", val last: Long = 0L,
    )

    private lateinit var file: PFile
    private val _pcs = MutableStateFlow<List<Pc>>(emptyList())
    val pcs: StateFlow<List<Pc>> = _pcs
    /** PC déliés : on leur redit « bye » s'ils se manifestent encore. */
    private val revoked = LinkedHashMap<String, String>()
    /** Listes supprimées de ce téléphone (id → date), pour que les PC les suppriment aussi. */
    private val gone = LinkedHashMap<String, Long>()

    /** Envoi sur le canal personnel (branché par la synchro Internet). */
    var send: (channelId: String, key: String, payload: JSONObject) -> Unit = { _, _, _ -> }
    /** Listes ajoutées ou supprimées par un PC : prévenir la synchro. */
    var onListsChanged: () -> Unit = {}
    /** Un PC vient d'être relié (affiche un message). */
    val linked = MutableStateFlow<String?>(null)

    private const val KEEP_GONE = 30L * 24 * 3600 * 1000

    @Synchronized
    fun init(f: PFile) {
        file = f
        runCatching {
            val o = JSONObject(f.readText())
            val a = o.optJSONArray("pcs") ?: JSONArray()
            _pcs.value = List(a.length()) { i ->
                val p = a.getJSONObject(i)
                Pc(p.optString("pid"), p.optString("key"), p.optLong("at"), p.optString("tid"), p.optString("ua"), p.optString("ver"), p.optLong("last"))
            }
            o.optJSONObject("revoked")?.let { r -> r.keys().forEach { revoked[it] = r.optString(it) } }
            o.optJSONObject("gone")?.let { g -> g.keys().forEach { gone[it] = g.optLong(it) } }
        }
        val now = nowMs()
        gone.entries.removeAll { now - it.value > KEEP_GONE }
    }

    private fun save() = runCatching {
        if (!::file.isInitialized) return@runCatching
        val a = JSONArray()
        _pcs.value.forEach { p ->
            a.put(JSONObject().put("pid", p.pid).put("key", p.key).put("at", p.at).put("tid", p.tid).put("ua", p.ua).put("ver", p.ver).put("last", p.last))
        }
        val r = JSONObject(); revoked.forEach { (k, v) -> r.put(k, v) }
        val g = JSONObject(); gone.forEach { (k, v) -> g.put(k, v) }
        file.writeText(JSONObject().put("pcs", a).put("revoked", r).put("gone", g).toString())
    }

    fun channelId(pid: String) = "self:$pid"

    /** Canaux à écouter : PC reliés et PC déliés (pour leur redire « bye »). */
    @Synchronized
    fun channels(): List<Pair<String, String>> = _pcs.value.map { channelId(it.pid) to it.key } + revoked.map { channelId(it.key) to it.value }

    /** Contenu du QR code d'un PC, ou null si ce n'en est pas un. */
    fun parse(text: String): Pair<String, String>? {
        val m = Regex("^listup-pc:([a-z0-9]{6,40})\\.([a-z0-9]{12,64})$").find(text.trim()) ?: return null
        return m.groupValues[1] to m.groupValues[2]
    }

    /** Relie le PC dont on vient de scanner le QR code. */
    fun link(qr: String): Boolean {
        val (pid, key) = parse(qr) ?: return false
        locked(this) {
            revoked.remove(pid)
            if (_pcs.value.none { it.pid == pid }) _pcs.value = _pcs.value + Pc(pid, key, nowMs())
            save()
        }
        onListsChanged() // s'abonner tout de suite au canal du PC
        sendIdentity(pid, key)
        return true
    }

    fun unlink(pid: String) {
        val p = locked(this) {
            val p = _pcs.value.firstOrNull { it.pid == pid } ?: return
            _pcs.value = _pcs.value - p
            revoked[pid] = p.key
            save()
            p
        }
        repeat(3) { send(channelId(pid), p.key, JSONObject().put("k", "bye")) }
    }

    @Synchronized
    fun noteGone(listId: String) { gone[listId] = nowMs(); save() }

    @Synchronized
    fun unGone(listId: String) { if (gone.remove(listId) != null) save() }

    private fun identity(): JSONObject {
        val lists = JSONArray()
        Repo.listIds().forEach { id ->
            val d = Repo.doc(id) ?: return@forEach
            val st = d.state()
            if (st.members.any { it.dev == Repo.deviceId && !it.active }) return@forEach
            lists.put(JSONObject().put("id", id).put("key", d.key).put("name", Repo.displayName(st)))
        }
        val prod = JSONObject(); Repo.productCategories.value.forEach { (k, v) -> prod.put(k, v) }
        val org = JSONObject().put("cats", JSONArray(Repo.categories.value)).put("prod", prod)
        return JSONObject().put("k", "id").put("dev", Repo.deviceId).put("name", Repo.name.value)
            .put("lists", lists).put("gone", JSONArray(locked(this) { gone.keys.toList() })).put("org", org)
    }

    private fun sendIdentity(pid: String, key: String) = send(channelId(pid), key, identity())

    /** Message reçu sur le canal personnel d'un PC. */
    fun onMessage(pid: String, m: JSONObject) {
        val revokedKey = locked(this) { revoked[pid] }
        if (revokedKey != null) { send(channelId(pid), revokedKey, JSONObject().put("k", "bye")); return }
        val pc = locked(this) { _pcs.value.firstOrNull { it.pid == pid } } ?: return
        when (m.optString("k")) {
            "bye" -> locked(this) {
                _pcs.value = _pcs.value.filter { it.pid != pid }
                revoked[pid] = pc.key
                save()
            }
            "hi" -> {
                val first = pc.tid.isEmpty()
                locked(this) {
                    _pcs.value = _pcs.value.map {
                        if (it.pid == pid) it.copy(tid = m.optString("tid"), ua = m.optString("ua"), ver = m.optString("ver"), last = nowMs()) else it
                    }
                    save()
                }
                if (first) linked.value = m.optString("ua").ifEmpty { "PC" }
                var changed = false
                // listes supprimées sur le PC
                // (sauf si on l'a rejointe depuis : invitation reçue après la suppression)
                m.optJSONArray("gone")?.let { g ->
                    for (i in 0 until g.length()) {
                        val o = g.optJSONObject(i) ?: continue
                        val id = o.optString("id")
                        if (Repo.doc(id) != null && o.optLong("at") > Repo.joinedAt(id)) { Repo.deleteLocal(id); changed = true }
                    }
                }
                // listes créées sur le PC
                m.optJSONArray("lists")?.let { a ->
                    for (i in 0 until a.length()) {
                        val o = a.getJSONObject(i)
                        val id = o.optString("id"); val key = o.optString("key")
                        if (id.isEmpty() || key.isEmpty() || Repo.doc(id) != null) continue
                        if (locked(this) { id in gone }) continue
                        Repo.addKnown(id, key, o.optString("name"))
                        changed = true
                    }
                }
                if (changed) onListsChanged()
                sendIdentity(pid, pc.key)
            }
        }
    }
}
