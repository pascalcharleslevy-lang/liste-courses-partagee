package fr.pascal.listecourses.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Toutes les listes de ce téléphone, enregistrées dans des fichiers locaux.
 * Aucun serveur : les autres téléphones reçoivent les ops par [onLocalOp] (voir NearbySync).
 */
object Repo {
    const val DOWNLOAD_PAGE = "https://pascalcharleslevy-lang.github.io/liste-courses-partagee/"
    const val INVITE_BASE = "https://pascalcharleslevy-lang.github.io/liste-courses-partagee/rejoindre"

    private lateinit var dir: File
    private lateinit var prefsFile: File
    private lateinit var ticketDir: File
    private lateinit var orderFile: File
    private var nostrPriv: String = ""

    /** Change à chaque fichier de ticket reçu, pour rafraîchir l'affichage. */
    val ticketFiles = MutableStateFlow(0)
    private val docs = LinkedHashMap<String, ListDoc>()

    var deviceId: String = ""
        private set

    private val _name = MutableStateFlow("")
    val name: StateFlow<String> = _name

    private val _lists = MutableStateFlow<List<ListState>>(emptyList())
    val lists: StateFlow<List<ListState>> = _lists

    private val _conflicts = MutableStateFlow<List<Conflict>>(emptyList())
    val conflicts: StateFlow<List<Conflict>> = _conflicts

    /** Ordre personnel des produits, par liste (réglage de ce téléphone, jamais synchronisé). */
    private val _order = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val order: StateFlow<Map<String, List<String>>> = _order

    /** Message court à afficher (ex. « Sophie a mis le lait au caddie »). */
    val notice = MutableStateFlow<String?>(null)

    /** Appelé à chaque op créée sur ce téléphone, pour l'envoyer aux autres. */
    var onLocalOp: (listId: String, op: JSONObject) -> kotlin.Unit = { _, _ -> }

    fun init(ctx: Context) {
        if (::dir.isInitialized) return
        dir = File(ctx.filesDir, "lists").apply { mkdirs() }
        prefsFile = File(ctx.filesDir, "profile.json")
        ticketDir = File(ctx.filesDir, "tickets").apply { mkdirs() }
        orderFile = File(ctx.filesDir, "order.json")
        runCatching {
            val o = JSONObject(orderFile.readText())
            _order.value = o.keys().asSequence().associateWith { k ->
                val a = o.getJSONArray(k); List(a.length()) { a.getString(it) }
            }
        }
        val prefs = if (prefsFile.exists()) JSONObject(prefsFile.readText()) else JSONObject()
        deviceId = prefs.optString("dev").ifEmpty { UUID.randomUUID().toString().take(12) }
        _name.value = prefs.optString("name")
        nostrPriv = prefs.optString("nostr")
        savePrefs()
        dir.listFiles()?.filter { it.name.endsWith(".json") }?.forEach { f ->
            runCatching { ListDoc.fromJson(JSONObject(f.readText())) }.getOrNull()?.let { docs[it.id] = it }
        }
        publish()
    }

    private fun savePrefs() {
        prefsFile.writeText(JSONObject().put("dev", deviceId).put("name", _name.value).put("nostr", nostrPriv).toString())
    }

    /** Clé privée Nostr de ce téléphone (sert seulement à signer les messages de rendez-vous). */
    fun nostrKey(): String {
        if (nostrPriv.isEmpty()) { nostrPriv = fr.pascal.listecourses.sync.Nostr.newPrivateKey(); savePrefs() }
        return nostrPriv
    }

    /** Les produits dans l'ordre choisi sur ce téléphone (les nouveaux restent à leur place par défaut, en fin). */
    fun mine(listId: String, items: List<Item>, ord: Map<String, List<String>> = _order.value): List<Item> {
        val pos = ord[listId]?.withIndex()?.associate { it.value to it.index } ?: return items
        return items.withIndex().sortedBy { (i, x) -> pos[x.id] ?: (pos.size + i) }.map { it.value }
    }

    /** Fait monter (delta = -1) ou descendre (+1) un produit parmi [visible], pour ce téléphone seulement. */
    fun move(listId: String, all: List<Item>, visible: List<Item>, itemId: String, delta: Int): Boolean {
        val v = mine(listId, visible).map { it.id }
        val i = v.indexOf(itemId)
        val j = i + delta
        if (i < 0 || j !in v.indices) return false
        val full = mine(listId, all).map { it.id }.toMutableList()
        val a = full.indexOf(v[i]); val b = full.indexOf(v[j])
        if (a < 0 || b < 0) return false
        full[a] = v[j]; full[b] = v[i]
        _order.value = _order.value + (listId to full)
        runCatching {
            val o = JSONObject()
            _order.value.forEach { (k, ids) -> o.put(k, org.json.JSONArray(ids)) }
            orderFile.writeText(o.toString())
        }
        return true
    }

    fun setName(n: String) {
        _name.value = n.trim()
        savePrefs()
    }

    @Synchronized
    private fun save(doc: ListDoc) {
        File(dir, "${doc.id}.json").writeText(doc.toJson().toString())
    }

    @Synchronized
    private fun publish() {
        _lists.value = docs.values.map { it.state() }.filter { st ->
            // une liste dont on a été retiré disparaît
            st.members.none { it.dev == deviceId && !it.active }
        }
    }

    fun doc(id: String): ListDoc? = docs[id]

    fun listIds(): List<String> = docs.keys.toList()

    @Synchronized
    private fun op(listId: String, type: String, item: String? = null, fill: JSONObject.() -> kotlin.Unit = {}): JSONObject? {
        val doc = docs[listId] ?: return null
        val o = JSONObject()
            .put("id", UUID.randomUUID().toString().take(16))
            .put("c", doc.nextClock())
            .put("dev", deviceId)
            .put("who", _name.value)
            .put("at", System.currentTimeMillis())
            .put("t", type)
        if (item != null) o.put("i", item)
        o.fill()
        doc.add(o)
        save(doc)
        publish()
        onLocalOp(listId, o)
        return o
    }

    private fun newId() = UUID.randomUUID().toString().take(12)

    // ---------- Listes ----------

    fun createList(name: String, from: String? = null, onlyLater: Boolean = false): String {
        val id = newId()
        val doc = ListDoc(id, UUID.randomUUID().toString().replace("-", "").take(24))
        synchronized(this) { docs[id] = doc }
        op(id, "name") { put("name", name) }
        op(id, "member") { put("target", deviceId); put("name", _name.value); put("state", "active") }
        val src = from?.let { docs[it]?.state() }
        src?.items?.filter { !onlyLater || it.status == Status.LATER }?.forEach { addItem(id, it.name, it.qty, it.unit, it.brand) }
        return id
    }

    fun rename(listId: String, name: String) { op(listId, "name") { put("name", name) } }

    fun deleteLocal(listId: String) {
        synchronized(this) {
            docs.remove(listId)
            File(dir, "$listId.json").delete()
        }
        publish()
    }

    // ---------- Produits ----------

    fun addItem(listId: String, name: String, qty: Double, unit: QtyUnit, brand: String = "", barcode: String = "") {
        op(listId, "add", newId()) {
            put("name", name); put("qty", qty); put("unit", unit.code); put("brand", brand); put("s", "todo")
            if (barcode.isNotEmpty()) put("code", barcode)
        }
    }

    /** Mémorise un produit scanné dans la liste : les autres participants n'auront plus à le chercher. */
    fun rememberProduct(listId: String, p: Product) {
        op(listId, "product", p.code) {
            put("name", p.name); put("brand", p.brand); put("qty", p.qty); put("unit", p.unit.code); put("source", p.source)
        }
    }

    /** Cache partagé : produits connus dans toutes mes listes. */
    fun knownProduct(code: String): Product? = docs.values.asSequence().mapNotNull { it.state().products[code] }.firstOrNull()

    // ---------- Tickets de caisse ----------

    fun addTicket(listId: String, source: String, mime: String, fileName: String, bytes: ByteArray) {
        val id = newId()
        File(ticketDir, id).writeBytes(bytes)
        op(listId, "ticket", id) { put("src", source); put("mime", mime); put("file", fileName) }
    }

    fun ticketFile(id: String): File? = File(ticketDir, id).takeIf { it.exists() }

    fun ticketBytes(id: String): ByteArray? = ticketFile(id)?.readBytes()

    fun saveTicketFile(id: String, bytes: ByteArray) {
        File(ticketDir, id).writeBytes(bytes)
        ticketFiles.value = ticketFiles.value + 1
    }

    fun missingTickets(listId: String): List<String> =
        docs[listId]?.state()?.tickets?.filter { ticketFile(it.id) == null }?.map { it.id } ?: emptyList()

    fun editItem(listId: String, itemId: String, name: String, qty: Double, unit: QtyUnit, brand: String) {
        op(listId, "edit", itemId) { put("name", name); put("qty", qty); put("unit", unit.code); put("brand", brand) }
    }

    fun deleteItem(listId: String, itemId: String) { op(listId, "del", itemId) }

    fun setStatus(listId: String, itemId: String, s: Status) {
        op(listId, "status", itemId) { put("s", s.code) }
        dismissConflict(itemId)
    }

    // ---------- Partage (pas de propriétaire) ----------

    fun removeMember(listId: String, dev: String, memberName: String) {
        val active = docs[listId]?.state()?.members?.count { it.active } ?: 0
        if (dev == deviceId && active <= 1) return // un participant seul ne peut pas se désinscrire
        op(listId, "member") { put("target", dev); put("name", memberName); put("state", "removed") }
        if (dev == deviceId) deleteLocal(listId)
    }

    fun inviteText(listId: String): String {
        val doc = docs[listId] ?: return ""
        val st = doc.state()
        val link = "$INVITE_BASE#" + listOf(doc.id, doc.key, Uri.encode(st.name)).joinToString(".")
        return "🛒 *Inscription à la liste « ${st.name} »*\n" +
            "${_name.value} vous invite. Touchez ce lien :\n$link\n\n" +
            "📲 *Téléchargement de l’application*\n" +
            "Si vous n’avez pas encore l’appli Un caddie pour deux (Android) :\n$DOWNLOAD_PAGE"
    }

    /** Rejoint une liste à partir du texte d'invitation. Renvoie l'id de la liste, ou null. */
    fun joinFromText(text: String): String? {
        val frag = Regex("rejoindre#([A-Za-z0-9-]+)\\.([A-Za-z0-9]+)\\.?(\\S*)").find(text) ?: return null
        val (id, key, enc) = frag.destructured
        if (docs[id] == null) {
            val doc = ListDoc(id, key)
            synchronized(this) { docs[id] = doc }
            save(doc)
        }
        // entrée automatique : on s'ajoute soi-même comme membre
        op(id, "member") { put("target", deviceId); put("name", _name.value); put("state", "active") }
        if (docs[id]?.state()?.name == "Liste") pendingNames[id] = Uri.decode(enc)
        publish()
        return id
    }

    /** Nom affiché d'une liste rejointe tant qu'on n'a pas encore reçu son contenu. */
    val pendingNames = HashMap<String, String>()

    fun displayName(st: ListState) = if (st.name == "Liste") pendingNames[st.id] ?: st.name else st.name

    // ---------- Messagerie ----------

    fun ask(listId: String, text: String, itemId: String?) {
        op(listId, "ask", newId()) { put("text", text); if (itemId != null) put("item", itemId) }
    }

    fun answer(listId: String, questionId: String, text: String) {
        op(listId, "answer", questionId) { put("text", text) }
    }

    // ---------- Réception depuis un autre téléphone ----------

    /** Journal complet reçu d'un autre téléphone (à la connexion). */
    fun receiveFull(listId: String, ops: List<JSONObject>) {
        val doc = docs[listId] ?: return
        val (changed, conflicts) = synchronized(this) { doc.mergeFull(ops, deviceId) }
        if (!changed) return
        save(doc)
        if (conflicts.isNotEmpty()) {
            _conflicts.value = _conflicts.value.filter { c -> conflicts.none { it.itemId == c.itemId } } + conflicts
        }
        publish()
    }

    /** Une op reçue en direct. */
    fun receiveOne(listId: String, o: JSONObject) {
        val doc = docs[listId] ?: return
        val added = synchronized(this) { doc.add(o) }
        if (!added) return
        save(doc)
        publish()
        val st = doc.state()
        val who = o.optString("who")
        val item = st.item(o.optString("i"))?.name
        notice.value = when (o.optString("t")) {
            "status" -> when (o.optString("s")) {
                "cart" -> "$who a mis « $item » au caddie"
                "later" -> "$who a reporté « $item »"
                else -> "$who a remis « $item » à prendre"
            }
            "add" -> "$who a ajouté « ${o.optString("name")} »"
            "ask" -> "Question de $who"
            "ticket" -> "$who a ajouté un ticket de caisse"
            "answer" -> "Réponse de $who"
            "member" -> if (o.optString("state") == "active") "${o.optString("name")} a rejoint la liste" else null
            else -> null
        }
        if (o.optString("t") == "member" && o.optString("target") == deviceId && o.optString("state") == "removed") {
            notice.value = "Vous n’avez plus accès à « ${st.name} »"
            deleteLocal(listId)
        }
    }

    fun dismissConflict(itemId: String) {
        _conflicts.value = _conflicts.value.filter { it.itemId != itemId }
    }

    fun dismissConflicts(listId: String) {
        _conflicts.value = _conflicts.value.filter { it.listId != listId }
    }
}
