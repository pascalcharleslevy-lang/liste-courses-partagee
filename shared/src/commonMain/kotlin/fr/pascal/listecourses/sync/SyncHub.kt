package fr.pascal.listecourses.sync

import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.locked
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.io.encoding.Base64
import fr.pascal.listecourses.platform.Synchronized

/**
 * Protocole commun à tous les canaux (Nearby à proximité, WebRTC par Internet).
 * Un canal ne fait que transporter des messages texte (JSON) entre deux téléphones.
 *
 * Messages :
 *   hello   {lists:[ids], reply}           listes que j'ai
 *   ops     {l, part, of, ops:[...]}       mon journal complet d'une liste (en morceaux)
 *   op      {l, op}                        un mouvement en direct
 *   getfile {l, id}                        demande d'un fichier (ticket)
 *   file    {l, id, part, of, data}        fichier en morceaux (base64)
 */
object SyncHub {
    private const val CHUNK_OPS = 50
    private const val CHUNK_FILE = 9000

    class Peer(val key: String, val dev: String, val name: String, val via: String, val send: (String) -> kotlin.Unit) {
        val common = HashSet<String>()
    }

    private val peers = LinkedHashMap<String, Peer>()
    private val pendingOps = HashMap<String, HashMap<Int, Pair<Int, JSONArray>>>()
    private val pendingFiles = HashMap<String, Array<String?>>()

    data class PeerInfo(val name: String, val via: String, val dev: String = "")

    private val _connected = MutableStateFlow<List<PeerInfo>>(emptyList())
    val connected: StateFlow<List<PeerInfo>> = _connected

    /** PC reliés vus sur les relais (ListUp dans le navigateur) : transport -> (téléphone de la personne, version). */
    private val _pcOwners = MutableStateFlow<Map<String, Pair<String, String>>>(emptyMap())
    val pcOwners: StateFlow<Map<String, Pair<String, String>>> = _pcOwners

    fun notePc(tid: String, of: String, ver: String) {
        val v = of to ver
        if (_pcOwners.value[tid] != v) _pcOwners.value = _pcOwners.value + (tid to v)
    }

    fun init() {
        Repo.onLocalOp = { listId, op -> broadcast(listId, JSONObject().put("t", "op").put("l", listId).put("op", op)) }
    }

    @Synchronized
    fun isConnected(dev: String) = peers.values.any { it.dev == dev }

    @Synchronized
    fun isConnectedVia(dev: String, via: String) = peers.values.any { it.dev == dev && it.via == via }

    @Synchronized
    fun onConnected(key: String, dev: String, name: String, via: String, send: (String) -> kotlin.Unit) {
        peers[key] = Peer(key, dev, name, via, send)
        refresh()
        send(hello(false).toString())
    }

    @Synchronized
    fun onDisconnected(key: String) {
        peers.remove(key)
        refresh()
    }

    private fun refresh() {
        _connected.value = peers.values.distinctBy { it.dev + it.via }.map { PeerInfo(it.name, it.via, it.dev) }
        fr.pascal.listecourses.data.ConnLog.update(_connected.value.map { Triple(it.dev, it.name, it.via) })
    }

    private fun hello(reply: Boolean) = JSONObject().put("t", "hello").put("reply", reply).put("lists", JSONArray(Repo.listIds()))

    /** À appeler quand on crée ou rejoint une liste. */
    @Synchronized
    fun sayHello() {
        peers.values.forEach { it.send(hello(false).toString()) }
    }

    private fun removedFrom(listId: String, dev: String): Boolean {
        val doc = Repo.doc(listId) ?: return true
        return doc.state().members.any { it.dev == dev && !it.active }
    }

    @Synchronized
    fun onMessage(key: String, text: String) {
        val p = peers[key] ?: return
        val msg = runCatching { JSONObject(text) }.getOrNull() ?: return
        val listId = msg.optString("l")
        when (msg.optString("t")) {
            "hello" -> {
                val arr = msg.optJSONArray("lists") ?: JSONArray()
                val common = (0 until arr.length()).map { arr.getString(it) }.filter { Repo.doc(it) != null && !removedFrom(it, p.dev) }
                p.common.clear(); p.common.addAll(common)
                if (!msg.optBoolean("reply")) p.send(hello(true).toString())
                common.forEach { sendFull(p, it) }
            }
            "ops" -> {
                if (removedFrom(listId, p.dev)) return
                // on n'applique le journal qu'une fois TOUS les morceaux reçus (dans n'importe quel ordre)
                val of = msg.optInt("of"); val part = msg.optInt("part")
                if (of !in 1..10_000 || part !in 0 until of) return
                val parts = pendingOps.getOrPut(key + listId) { HashMap() }
                if (parts.isNotEmpty() && parts.values.first().first != of) parts.clear()
                parts[part] = of to (msg.optJSONArray("ops") ?: JSONArray())
                if (parts.size == of) {
                    pendingOps.remove(key + listId)
                    val buf = mutableListOf<JSONObject>()
                    for (i in 0 until of) { val arr = parts[i]!!.second; for (j in 0 until arr.length()) buf.add(arr.getJSONObject(j)) }
                    Repo.receiveFull(listId, buf)
                    p.common.add(listId)
                    askMissingFiles(p, listId)
                }
            }
            "op" -> {
                if (Repo.doc(listId) == null || removedFrom(listId, p.dev)) return
                val op = msg.optJSONObject("op") ?: return
                Repo.receiveOne(listId, op)
                if (op.optString("t") == "ticket") askMissingFiles(p, listId)
            }
            "getfile" -> {
                if (Repo.doc(listId) == null || removedFrom(listId, p.dev)) return
                val bytes = Repo.ticketBytes(msg.optString("id")) ?: return
                val parts = (bytes.indices step CHUNK_FILE).map { bytes.copyOfRange(it, minOf(it + CHUNK_FILE, bytes.size)) }.ifEmpty { listOf(ByteArray(0)) }
                parts.forEachIndexed { i, part ->
                    p.send(
                        JSONObject().put("t", "file").put("l", listId).put("id", msg.optString("id"))
                            .put("part", i).put("of", parts.size)
                            .put("data", Base64.encode(part)).toString()
                    )
                }
            }
            "file" -> {
                val id = msg.optString("id")
                val of = msg.optInt("of")
                if (of <= 0 || of > 2000) return
                val buf = pendingFiles.getOrPut(id) { arrayOfNulls(of) }
                val part = msg.optInt("part")
                if (part !in buf.indices) return
                buf[part] = msg.optString("data")
                if (buf.all { it != null }) {
                    pendingFiles.remove(id)
                    val chunks = runCatching { buf.map { Base64.decode(it!!) } }.getOrNull() ?: return
                    val out = ByteArray(chunks.sumOf { it.size })
                    var at = 0
                    chunks.forEach { it.copyInto(out, at); at += it.size }
                    Repo.saveTicketFile(id, out)
                }
            }
        }
    }

    private fun sendFull(p: Peer, listId: String) {
        val doc = Repo.doc(listId) ?: return
        val ops = locked(Repo) { doc.ops.toList() }
        val parts = ops.chunked(CHUNK_OPS).ifEmpty { listOf(emptyList()) }
        parts.forEachIndexed { i, part ->
            p.send(JSONObject().put("t", "ops").put("l", listId).put("part", i).put("of", parts.size).put("ops", JSONArray(part)).toString())
        }
    }

    private fun askMissingFiles(p: Peer, listId: String) {
        Repo.missingTickets(listId).forEach { id ->
            if (id !in pendingFiles) p.send(JSONObject().put("t", "getfile").put("l", listId).put("id", id).toString())
        }
    }

    @Synchronized
    fun broadcast(listId: String, msg: JSONObject) {
        val text = msg.toString()
        peers.values.filter { listId in it.common && !removedFrom(listId, it.dev) }.forEach { it.send(text) }
    }
}
