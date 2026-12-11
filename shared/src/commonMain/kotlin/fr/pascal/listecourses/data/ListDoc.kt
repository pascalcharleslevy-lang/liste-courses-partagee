package fr.pascal.listecourses.data

import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.decimalFr

/*
 * Moteur de fusion sans serveur.
 *
 * Chaque liste est un journal d'opérations (op). Chaque téléphone garde toutes les ops de la liste.
 * Fusionner deux téléphones = faire l'union de leurs ops. L'état de la liste se recalcule en
 * rejouant les ops dans un ordre que tous les téléphones partagent (horloge de Lamport, puis
 * identifiant du téléphone, puis identifiant de l'op) : tout le monde arrive au même résultat,
 * et pour un même champ, le changement le plus récent gagne.
 *
 * Format d'une op (JSON) :
 *   id   identifiant unique
 *   c    horloge de Lamport
 *   dev  identifiant du téléphone auteur
 *   who  prénom de l'auteur
 *   t    type : name | kind | store | text | add | edit | del | status | member | ask | answer | ticket | product | match
 *   born (add) date de création d'origine (ms) quand l'élément est recopié d'une autre liste
 *   i    produit ou question concerné (selon le type)
 *   ...  champs propres au type
 */

enum class QtyUnit(val code: String, val label: String) {
    PIECE("piece", "Pièces"), KG("kg", "Kg"), L("l", "L");

    companion object {
        fun of(code: String?) = entries.firstOrNull { it.code == code } ?: when (code) { "g" -> KG; "ml" -> L; else -> PIECE }

        /** Quantité et unité lues dans une op ; les anciennes ops en g / ml sont converties en kg / L. */
        fun read(op: JSONObject, q: Double, u: QtyUnit): Pair<Double, QtyUnit> {
            val code = op.optString("unit", u.code)
            val n = op.optDouble("qty", q)
            return if (code == "g" || code == "ml") n / 1000 to of(code) else n to of(code)
        }
    }
}

enum class Status(val code: String) {
    TODO("todo"), CART("cart"), LATER("later");

    companion object {
        fun of(code: String?) = entries.firstOrNull { it.code == code } ?: TODO
    }
}

data class Item(
    val id: String,
    val name: String,
    val brand: String,
    val qty: Double,
    val unit: QtyUnit,
    val status: Status,
    val statusBy: String,
    val statusAt: Long,
    val order: Long,
    /** Qui l'a ajouté (prénom, téléphone) et catégorie proposée par une base (scan), ou vide. */
    val addedBy: String = "",
    val addedDev: String = "",
    val ray: String = "",
    /** To do list : personne chargée (téléphone ; nom libre dans une Action liste), priorité 1 basse / 2 normale / 3 haute, date d'objectif (ms, 0 = aucune). */
    val assignee: String = "",
    val prio: Int = 2,
    val due: Long = 0L,
    /** To do / Action liste : demandeur (nom libre, vide = non renseigné). */
    val requester: String = "",
    /** Moment de l'ajout (ms) ; Action liste : date de demande choisie (jour UTC, 0 = date de l'ajout). */
    val addedAt: Long = 0L,
    val asked: Long = 0L,
)

data class Member(val dev: String, val name: String, val active: Boolean, val ver: String = "")

data class Answer(val who: String, val at: Long, val text: String)

data class Question(
    val id: String,
    val who: String,
    val at: Long,
    val text: String,
    val itemId: String?,
    val answers: List<Answer>,
)

/** Ticket de caisse : le fichier lui-même circule à part (voir SyncHub, getfile/file). */
data class Ticket(
    val id: String, val who: String, val at: Long, val source: String, val mime: String, val fileName: String, val item: String = "",
    /** Téléphone qui l'a ajouté ; empreinte et serveurs de la copie chiffrée déposée par Internet (Blossom). */
    val dev: String = "", val blob: String = "", val servers: List<String> = emptyList(),
)

/** Produit déjà scanné par un participant : cache partagé, consulté avant les bases en ligne. */
data class Product(val code: String, val name: String, val brand: String, val qty: Double, val unit: QtyUnit, val source: String, val ray: String = "")

data class ListState(
    val id: String,
    val name: String,
    val items: List<Item>,
    val members: List<Member>,
    val questions: List<Question>,
    val tickets: List<Ticket> = emptyList(),
    val products: Map<String, Product> = emptyMap(),
    /** « shop » (Shopping list), « todo » (To do list) ou « action » (Action liste : To do dont le responsable est un nom libre). */
    val kind: String = "shop",
    /** Téléphone qui a créé la liste (responsable par défaut des items d'une To do list). */
    val creator: String = "",
    /** Magasin de la Shopping list (vide si aucun). */
    val store: String = "",
    /** Note (2.6.4) : son texte (op « text », le plus récent gagne). */
    val text: String = "",
    /** Vraie date de création (heure du téléphone qui l'a créée, op « name » d'origine) et prénom de son auteur. */
    val createdAt: Long = 0L,
    val createdBy: String = "",
    /** Note : dernier changement du titre ou du texte, par téléphone (horloge de Lamport) — sert au gras « pas encore lue ». */
    val noteEdits: Map<String, Long> = emptyMap(),
    /** Correspondances ma liste ↔ ticket (2.7.8), par photo ou document de ticket (op « match », la plus récente gagne). */
    val matches: Map<String, Receipt.Match> = emptyMap(),
) {
    /** Note (2.6.4) : une liste à elle seule, un titre (le nom) et un texte. */
    val isNote get() = kind == "note"
    /** To do list ou Action liste : mêmes écrans (personne, priorité, date). */
    val isTodo get() = kind == "todo" || kind == "action"
    /** Action liste : le responsable de chaque item est un nom saisi librement (champ "to"), pas un téléphone. */
    val isAction get() = kind == "action"
    /** Type pour l'écran Listes : shop, todo, action ou note (un type inconnu est rangé avec les Shopping lists). */
    val kindKey get() = if (kind == "todo" || kind == "action" || kind == "note") kind else "shop"
    fun photosOf(itemId: String) = tickets.filter { it.item == itemId }
    /** To do / Action liste (depuis 2.5.2) : plus d'onglet Reportés, les éléments encore « reportés » restent à faire. */
    val todo get() = items.filter { it.status == Status.TODO || (isTodo && it.status == Status.LATER) }
    val cart get() = items.filter { it.status == Status.CART }
    val later get() = if (isTodo) emptyList() else items.filter { it.status == Status.LATER }
    fun item(id: String?) = items.firstOrNull { it.id == id }
}

/** Un produit changé par plusieurs personnes pendant une coupure. */
data class Conflict(val listId: String, val itemId: String, val itemName: String, val text: String, val restore: Boolean = false)

class ListDoc(val id: String, var key: String, val ops: MutableList<JSONObject> = mutableListOf()) {

    private val ids = HashSet<String>().apply { ops.forEach { add(it.getString("id")) } }

    fun has(opId: String) = opId in ids

    fun nextClock(): Long = (ops.maxOfOrNull { it.optLong("c") } ?: 0L) + 1

    fun add(op: JSONObject): Boolean {
        val oid = op.getString("id")
        if (oid in ids) return false
        ids.add(oid)
        ops.add(op)
        return true
    }

    fun opIds(): Set<String> = ids

    private fun sorted() = ops.sortedWith(
        compareBy<JSONObject>({ it.optLong("c") }, { it.optString("dev") }, { it.optString("id") })
    )

    /**
     * 2.7.7 (batterie) : l'état n'est recalculé que si le journal a changé (le journal ne fait que grandir :
     * son nombre d'ops suffit à savoir s'il a bougé). Sans cela, chaque changement d'une liste rejouait
     * toutes les listes, et la boucle des photos les rejouait toutes les 20 s.
     */
    private var cache: Triple<Int, String, ListState>? = null

    fun state(fallbackName: String = "Liste"): ListState {
        val n = ops.size
        cache?.let { (size, fb, st) -> if (size == n && fb == fallbackName) return st }
        return compute(fallbackName).also { cache = Triple(n, fallbackName, it) }
    }

    private fun compute(fallbackName: String): ListState {
        var name = fallbackName
        var kind = "shop"
        var creator = ""
        var store = ""
        var text = ""
        var createdAt = 0L
        var createdBy = ""
        val edits = HashMap<String, Long>()
        val items = LinkedHashMap<String, Item>()
        val deleted = HashSet<String>()
        val members = LinkedHashMap<String, Member>()
        val questions = LinkedHashMap<String, Question>()
        val tickets = LinkedHashMap<String, Ticket>()
        val goneTickets = HashSet<String>()
        val products = HashMap<String, Product>()
        val removed = HashMap<String, Item>()
        val vers = HashMap<String, String>()
        val matches = LinkedHashMap<String, Receipt.Match>()
        for (op in sorted()) {
            op.optString("ver").takeIf { it.isNotEmpty() }?.let { vers[op.optString("dev")] = it }
            val i = op.optString("i")
            val who = op.optString("who")
            val at = op.optLong("at")
            when (op.optString("t")) {
                "name" -> {
                    name = op.optString("name", name)
                    if (creator.isEmpty()) { creator = op.optString("dev"); createdAt = at; createdBy = who }
                    edits[op.optString("dev")] = maxOf(edits[op.optString("dev")] ?: 0L, op.optLong("c"))
                }
                "text" -> {
                    text = op.optString("text")
                    edits[op.optString("dev")] = maxOf(edits[op.optString("dev")] ?: 0L, op.optLong("c"))
                }
                "kind" -> kind = op.optString("kind", kind)
                "store" -> store = op.optString("store").trim()
                "add" -> if (i !in items && i !in deleted) {
                    val (q, u) = QtyUnit.read(op, 1.0, QtyUnit.PIECE)
                    items[i] = Item(
                        id = i, name = op.optString("name"), brand = op.optString("brand"), qty = q, unit = u,
                        status = Status.of(op.optString("s")), statusBy = who, statusAt = at, order = op.optLong("c"),
                        addedBy = who, addedDev = op.optString("dev"), ray = op.optString("ray"),
                        assignee = op.optString("to"), prio = op.optInt("prio", 2), due = op.optLong("due"),
                        requester = op.optString("req"), addedAt = op.optLong("born").takeIf { it > 0 } ?: at, asked = op.optLong("asked"),
                    )
                }
                "edit" -> items[i]?.let {
                    val (q, u) = if (op.has("unit")) QtyUnit.read(op, it.qty, it.unit) else op.optDouble("qty", it.qty) to it.unit
                    items[i] = it.copy(
                        name = op.optString("name", it.name), brand = op.optString("brand", it.brand), qty = q, unit = u,
                        assignee = op.optString("to", it.assignee), prio = op.optInt("prio", it.prio), due = op.optLong("due", it.due),
                        requester = op.optString("req", it.requester), asked = op.optLong("asked", it.asked),
                    )
                }
                "del" -> { items.remove(i)?.let { removed[i] = it }; deleted.add(i) }
                // supprimé par l'un pendant que l'autre le mettait au caddie : le produit revient
                "restore" -> removed[i]?.let {
                    if (i !in items) {
                        items[i] = it.copy(status = Status.of(op.optString("s", it.status.code)), statusBy = who, statusAt = at)
                        deleted.remove(i)
                    }
                }
                "status" -> items[i]?.let {
                    items[i] = it.copy(status = Status.of(op.optString("s")), statusBy = who, statusAt = at)
                }
                "member" -> {
                    val dev = op.optString("target")
                    members[dev] = Member(dev, op.optString("name"), op.optString("state") != "removed")
                }
                "ask" -> if (i !in questions) questions[i] = Question(
                    i, who, at, op.optString("text"), op.optString("item").ifEmpty { null }, emptyList(),
                )
                "ticket" -> if (i !in tickets && i !in goneTickets) tickets[i] = Ticket(
                    i, who, at, op.optString("src"), op.optString("mime"), op.optString("file"), op.optString("item"),
                    op.optString("dev"),
                )
                // 2.7.5 : photo ou document supprimé (pour tous les participants)
                "unticket" -> { tickets.remove(i); goneTickets.add(i) }
                "match" -> op.optJSONObject("m")?.let { matches[i] = Receipt.matchOf(i, it) }
                "blob" -> tickets[i]?.let { t ->
                    val a = op.optJSONArray("srv")
                    tickets[i] = t.copy(blob = op.optString("x"), servers = if (a == null) emptyList() else List(a.length()) { a.getString(it) })
                }
                "product" -> {
                    val (q, u) = QtyUnit.read(op, 1.0, QtyUnit.PIECE)
                    products[i] = Product(i, op.optString("name"), op.optString("brand"), q, u, op.optString("source"))
                }
                "answer" -> questions[i]?.let {
                    questions[i] = it.copy(answers = it.answers + Answer(who, at, op.optString("text")))
                }
            }
        }
        return ListState(
            id, name, items.values.sortedBy { it.order }, members.values.map { it.copy(ver = vers[it.dev].orEmpty()) }, questions.values.toList(),
            tickets.values.toList(), products, kind, creator, store, text, createdAt, createdBy, edits, matches,
        )
    }

    /**
     * Fusionne les ops d'un autre téléphone, qui nous envoie TOUT son journal.
     * Conflit : un produit touché à la fois par des ops qu'on ne connaissait pas
     * et par nos propres ops que l'autre ne connaissait pas (changements faits en parallèle).
     */
    fun mergeFull(incoming: List<JSONObject>, myDev: String): Pair<Boolean, List<Conflict>> {
        val theirIds = incoming.map { it.getString("id") }.toSet()
        val mineUnknown = ops.filter { it.getString("id") !in theirIds && it.optString("dev") == myDev && isItemChange(it) }
        val newOps = incoming.filter { !has(it.getString("id")) }
        newOps.forEach { add(it) }
        if (newOps.isEmpty()) return false to emptyList()
        val theirsNew = newOps.filter { isItemChange(it) }
        val conflicts = mutableListOf<Conflict>()
        val st = state()
        for (itemId in mineUnknown.map { it.optString("i") }.toSet()) {
            val theirs = theirsNew.filter { it.optString("i") == itemId }
            if (theirs.isEmpty()) continue
            val mine = mineUnknown.filter { it.optString("i") == itemId }
            val a = mine.maxBy { it.optLong("c") }
            val b = theirs.maxBy { it.optLong("c") }
            val ta = a.optString("t"); val tb = b.optString("t")
            // même geste des deux côtés (ex. tous les deux au caddie) : pas un conflit
            if (ta == tb && (ta == "del" || (ta == "status" && a.optString("s") == b.optString("s")))) continue
            val delVsCart = (ta == "del" && tb == "status" && b.optString("s") == "cart") ||
                (tb == "del" && ta == "status" && a.optString("s") == "cart")
            if (!delVsCart && (ta == "del" || tb == "del")) continue // resté supprimé : rien à montrer
            val nm = st.item(itemId)?.name
                ?: ops.firstOrNull { it.optString("t") == "add" && it.optString("i") == itemId }?.optString("name") ?: "Produit"
            val text = "${a.optString("who")} ${verb(a)}, ${b.optString("who")} ${verb(b)} pendant la coupure."
            conflicts.add(Conflict(id, itemId, nm, text, restore = delVsCart))
        }
        return true to conflicts
    }

    private fun compareOps(a: JSONObject, b: JSONObject): Int {
        val c = a.optLong("c").compareTo(b.optLong("c"))
        if (c != 0) return c
        val d = a.optString("dev").compareTo(b.optString("dev"))
        if (d != 0) return d
        return a.optString("id").compareTo(b.optString("id"))
    }

    private fun isItemChange(op: JSONObject) = op.optString("t") in setOf("status", "edit", "del")

    private fun verb(op: JSONObject) = when (op.optString("t")) {
        "status" -> when (op.optString("s")) {
            "cart" -> "l’a coché"
            "later" -> "l’a reporté"
            else -> "l’a remis à prendre"
        }
        "edit" -> "l’a modifié"
        else -> "l’a supprimé"
    }

    fun toJson(): JSONObject = JSONObject().put("id", id).put("key", key).put("ops", JSONArray(ops))

    companion object {
        fun fromJson(o: JSONObject): ListDoc {
            val arr = o.optJSONArray("ops") ?: JSONArray()
            val ops = MutableList(arr.length()) { arr.getJSONObject(it) }
            return ListDoc(o.getString("id"), o.optString("key"), ops)
        }
    }
}

fun formatQty(q: Double, unit: QtyUnit): String {
    fun n(x: Double) = if (x == kotlin.math.floor(x)) x.toLong().toString() else decimalFr(x, 3)
    return when (unit) {
        QtyUnit.PIECE -> "${n(q)} ${if (q > 1) "pièces" else "pièce"}"
        QtyUnit.KG -> "${n(q)} kg"
        QtyUnit.L -> "${n(q)} L"
    }
}
