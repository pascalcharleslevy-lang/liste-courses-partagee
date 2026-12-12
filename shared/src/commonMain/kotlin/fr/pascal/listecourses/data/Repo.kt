package fr.pascal.listecourses.data

import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.child
import fr.pascal.listecourses.platform.locked
import fr.pascal.listecourses.platform.nowMs
import fr.pascal.listecourses.platform.randomUuid
import fr.pascal.listecourses.platform.secureRandomBytes
import fr.pascal.listecourses.platform.todayUtcMs
import fr.pascal.listecourses.platform.uriDecode
import fr.pascal.listecourses.platform.uriEncode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import fr.pascal.listecourses.platform.Synchronized

/**
 * Toutes les listes de ce téléphone, enregistrées dans des fichiers locaux.
 * Aucun serveur : les autres téléphones reçoivent les ops par [onLocalOp] (voir NearbySync).
 */
object Repo {
    const val DOWNLOAD_PAGE = "https://pascalcharleslevy-lang.github.io/liste-courses-partagee/"
    const val INVITE_BASE = "https://pascalcharleslevy-lang.github.io/liste-courses-partagee/rejoindre"

    private lateinit var dir: PFile
    private lateinit var prefsFile: PFile
    private lateinit var ticketDir: PFile
    private lateinit var orderFile: PFile
    private lateinit var layoutFile: PFile
    private lateinit var seenFile: PFile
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

    /** Version de l'appli installée (annoncée aux autres participants). */
    var version: String = ""
        private set

    /** [baseDir] : dossier privé de l'appli (le même qu'avant sur Android : rien n'est déplacé). */
    fun init(baseDir: String, appVersion: String) {
        if (::dir.isInitialized) return
        version = appVersion
        val base = PFile(baseDir)
        dir = base.child("lists").apply { mkdirs() }
        prefsFile = base.child("profile.json")
        ticketDir = base.child("tickets").apply { mkdirs() }
        layoutFile = base.child("categories.json")
        shopFile = base.child("shop-order.json")
        ConnLog.init(base.child("connlog.json"))
        PcLink.init(base.child("pc.json"))
        Cards.init(base.child("cards.json"), base.child("cards").apply { mkdirs() }, base.child("logos").apply { mkdirs() })
        loadListsLayout(base.child("listes.json"))
        Colors.init(base.child("couleurs.json"))
        runCatching {
            val o = JSONObject(shopFile.readText())
            val c = o.optJSONArray("cats")?.let { a -> List(a.length()) { a.getString(it) } }
            val od = o.optJSONObject("order") ?: JSONObject()
            val ko = o.optJSONObject("kept") ?: JSONObject()
            _shop.value = ShopLayout(c, od.keys().asSequence().associateWith { l ->
                val m = od.getJSONObject(l)
                m.keys().asSequence().associateWith { k -> val a = m.getJSONArray(k); List(a.length()) { a.getString(it) } }
            }, ko.keys().asSequence().associateWith { l -> val a = ko.getJSONArray(l); List(a.length()) { a.getString(it) }.toSet() })
        }
        seenFile = base.child("seen.json")
        notesReadFile = base.child("notes-lues.json")
        runCatching {
            val o = JSONObject(notesReadFile.readText())
            _notesRead.value = o.keys().asSequence().associateWith { o.getLong(it) }
        }
        runCatching {
            val o = JSONObject(layoutFile.readText())
            val a = o.getJSONArray("cats")
            _cats.value = List(a.length()) { a.getString(it) }
            val pc = o.getJSONObject("prod")
            _prodCat.value = pc.keys().asSequence().associateWith { pc.getString(it) }
            val cl = o.optJSONArray("closed")
            if (cl != null) _closed.value = List(cl.length()) { cl.getString(it) }.toSet()
        }
        addFreshAisle()
        runCatching {
            val o = JSONObject(seenFile.readText())
            _seen.value = o.keys().asSequence().associateWith { k -> val a = o.getJSONArray(k); List(a.length()) { a.getString(it) }.toSet() }
        }
        orderFile = base.child("order.json")
        runCatching {
            val o = JSONObject(orderFile.readText())
            _order.value = o.keys().asSequence().associateWith { k ->
                val a = o.getJSONArray(k); List(a.length()) { a.getString(it) }
            }
        }
        val prefs = if (prefsFile.exists()) JSONObject(prefsFile.readText()) else JSONObject()
        deviceId = prefs.optString("dev").ifEmpty { randomUuid().take(12) }
        _name.value = prefs.optString("name")
        nostrPriv = prefs.optString("nostr")
        examplesDone = prefs.optBoolean("examples")
        examples2Done = prefs.optBoolean("examples2")
        savePrefs()
        dir.listFiles()?.filter { it.name.endsWith(".json") }?.forEach { f ->
            runCatching { ListDoc.fromJson(JSONObject(f.readText())) }.getOrNull()?.let { docs[it.id] = it }
        }
        publish()
        // première version avec les drapeaux : les messages déjà présents sont considérés comme lus
        if (!seenFile.exists()) _lists.value.forEach { markSeen(it) }
        alertsFile = base.child("alertes.json")
        runCatching { val a = JSONArray(alertsFile.readText()); _okAlerts.value = List(a.length()) { a.getString(it) }.toSet() }
        layoutsFile = base.child("organisations.json")
        runCatching { val a = JSONArray(layoutsFile.readText()); handledLayouts.addAll(List(a.length()) { a.getString(it) }) }
        docs.keys.toList().forEach { checkLayouts(it) }
        inviteColFile = base.child("couleurs-invitation.json")
        runCatching { val o = JSONObject(inviteColFile.readText()); o.keys().forEach { inviteCol[it] = o.optLong(it) } }
        addExamples()
        // après une mise à jour, on annonce sa nouvelle version aux autres participants
        val ver = version
        _lists.value.forEach { st ->
            if (st.members.any { it.dev == deviceId && it.active && it.ver != ver }) op(st.id, "ver")
        }
        Backup.init(baseDir)
    }

    private fun savePrefs() {
        prefsFile.writeText(JSONObject().put("dev", deviceId).put("name", _name.value).put("nostr", nostrPriv).put("examples", examplesDone).put("examples2", examples2Done).toString())
    }

    /** Clé privée Nostr de ce téléphone (sert seulement à signer les messages de rendez-vous). */
    fun nostrKey(): String {
        if (nostrPriv.isEmpty()) { nostrPriv = newNostrKey(); savePrefs() }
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
            _order.value.forEach { (k, ids) -> o.put(k, JSONArray(ids)) }
            orderFile.writeText(o.toString())
        }
        return true
    }

    // ---------- Catégories (réglage de ce téléphone, gardé lors des mises à jour) ----------

    private val _cats = MutableStateFlow(Categories.DEFAULTS)
    val categories: StateFlow<List<String>> = _cats
    private val _prodCat = MutableStateFlow<Map<String, String>>(emptyMap())
    val productCategories: StateFlow<Map<String, String>> = _prodCat
    private val _closed = MutableStateFlow<Set<String>>(emptySet())
    /** Catégories repliées dans l'onglet Ajout (réglage de ce téléphone). */
    val closedCategories: StateFlow<Set<String>> = _closed

    /** Replie (close = true) ou déplie toutes les catégories données (clés de [closedCategories]). */
    fun setClosed(keys: Collection<String>, close: Boolean) {
        _closed.value = if (close) _closed.value + keys else _closed.value - keys.toSet()
        saveLayout()
    }

    fun toggleCategory(cat: String) {
        _closed.value = if (cat in _closed.value) _closed.value - cat else _closed.value + cat
        saveLayout()
    }

    fun categoryOf(x: Item, pc: Map<String, String> = _prodCat.value, cats: List<String> = _cats.value): String {
        val g = Categories.guess(x.name)
        // produit scanné rangé « Crèmerie » avant la 2.6.9 : le lait et les œufs vont au rayon Frais
        val ray = x.ray.ifEmpty { null }?.let { if (it == "Crèmerie" && g == Categories.FRESH) g else it }
        val c = pc[Categories.normalize(x.name)] ?: ray ?: g ?: Categories.OTHER
        return if (c in cats) c else Categories.OTHER
    }

    /** Range un produit dans une catégorie ; retenu pour ce nom de produit, dans toutes les listes. */
    fun setCategory(productName: String, cat: String) {
        // nom exact de la catégorie (« bio » saisi alors que « Bio » existe : c'est « Bio »)
        val c = addCategory(cat) ?: return
        _prodCat.value = _prodCat.value + (Categories.normalize(productName) to c)
        saveLayout()
        pruneCategories()
    }

    /** Ajoute une catégorie (avant « Autre ») ; renvoie son nom tel qu'enregistré, ou null si le nom est vide. */
    fun addCategory(cat: String): String? {
        val c = cat.trim()
        if (c.isEmpty()) return null
        _cats.value.firstOrNull { it.equals(c, ignoreCase = true) }?.let { return it }
        val l = _cats.value.toMutableList()
        val i = l.indexOf(Categories.OTHER).let { if (it < 0) l.size else it }
        l.add(i, c)
        _cats.value = l
        saveLayout()
        return c
    }

    /** Catégorie créée sur ce téléphone (pas une de départ) : affichée même vide, et supprimable quand elle est vide. */
    fun isOwnCategory(cat: String) = cat !in Categories.DEFAULTS

    /** Supprime une catégorie créée ; les produits qui y étaient rangés retournent à leur catégorie automatique. */
    fun removeCategory(cat: String) {
        if (!isOwnCategory(cat)) return
        _cats.value = _cats.value - cat
        _prodCat.value = _prodCat.value.filterValues { it != cat }
        _closed.value = _closed.value.filterNot { it.substringAfter('|') == cat }.toSet()
        saveLayout()
        _shop.value.cats?.let { if (cat in it) { _shop.value = _shop.value.copy(cats = it - cat); saveShop() } }
    }

    /**
     * 2.7.7 (Pascal) : supprime une catégorie depuis son menu ⋯. Ses produits (dans toutes les listes) passent dans
     * « Autre » et y restent (même s'ils reviennent de Pris ou Reportés). [deleteIds] : produits de [listId]
     * affichés sous la catégorie, à supprimer aussi (pour tous les participants). « Autre » elle-même ne se supprime pas.
     */
    fun deleteCategory(cat: String, listId: String, deleteIds: List<String>) {
        deleteIds.forEach { deleteItem(listId, it) }
        if (cat == Categories.OTHER) return
        val names = docs.values.flatMap { d -> d.state().items.filter { categoryOf(it) == cat }.map { Categories.normalize(it.name) } }
        _prodCat.value = _prodCat.value.mapValues { (_, c) -> if (c == cat) Categories.OTHER else c } + names.associateWith { Categories.OTHER }
        _cats.value = _cats.value - cat
        _closed.value = _closed.value.filterNot { it.substringAfter('|') == cat }.toSet()
        saveLayout()
        _shop.value.cats?.let { if (cat in it) { _shop.value = _shop.value.copy(cats = it - cat); saveShop() } }
    }

    /** Fait monter (-1) ou descendre (+1) une catégorie parmi celles affichées. */
    fun moveCategory(cat: String, visible: List<String>, delta: Int): Boolean {
        val i = visible.indexOf(cat)
        val j = i + delta
        if (i < 0 || j !in visible.indices) return false
        val l = _cats.value.toMutableList()
        val a = l.indexOf(visible[i]); val b = l.indexOf(visible[j])
        if (a < 0 || b < 0) return false
        l[a] = visible[j]; l[b] = visible[i]
        _cats.value = l
        saveLayout()
        if (_shop.value.cats != null) { _shop.value = _shop.value.copy(cats = null); saveShop() }
        return true
    }

    fun catIndex(cat: String, cats: List<String> = _cats.value): Int =
        cats.indexOf(cat).takeIf { it >= 0 } ?: cats.indexOf(Categories.OTHER).takeIf { it >= 0 } ?: cats.size

    /** Ordre d'affichage : les catégories dans l'ordre choisi, puis l'ordre personnel à l'intérieur. */
    fun arrange(
        listId: String, items: List<Item>, cats: List<String> = _cats.value,
        pc: Map<String, String> = _prodCat.value, ord: Map<String, List<String>> = _order.value,
    ): List<Item> {
        val pos = mine(listId, items, ord).withIndex().associate { it.value.id to it.index }
        return items.sortedWith(compareBy({ catIndex(categoryOf(it, pc, cats), cats) }, { pos[it.id] ?: 0 }))
    }

    // ---------- Ordre de Courses / Reportés / Caddie : suit Ajout, sauf les déplacements faits dans ces onglets ----------

    /** [kept] : par liste, catégories vidées par un déplacement, gardées affichées (vides, avec corbeille). */
    data class ShopLayout(
        val cats: List<String>? = null, val order: Map<String, Map<String, List<String>>> = emptyMap(),
        val kept: Map<String, Set<String>> = emptyMap(),
    )
    private lateinit var shopFile: PFile
    private val _shop = MutableStateFlow(ShopLayout())
    val shopLayout: StateFlow<ShopLayout> = _shop

    fun shopCats(cats: List<String> = _cats.value, sl: ShopLayout = _shop.value): List<String> {
        val s = sl.cats ?: return cats
        val k = s.filter { it in cats }.toMutableList()
        for (c in cats) if (c !in k) {
            val i = k.indexOf(Categories.OTHER)
            if (i < 0) k.add(c) else k.add(i, c)
        }
        return k
    }

    fun arrangeShop(
        listId: String, items: List<Item>, cats: List<String> = _cats.value, pc: Map<String, String> = _prodCat.value,
        ord: Map<String, List<String>> = _order.value, sl: ShopLayout = _shop.value,
    ): List<Item> {
        val sc = shopCats(cats, sl)
        val basePos = arrange(listId, items, cats, pc, ord).withIndex().associate { it.value.id to it.index }
        val own = sl.order[listId].orEmpty()
        return items.groupBy { categoryOf(it, pc, cats) }.entries.sortedBy { catIndex(it.key, sc) }.flatMap { (cat, xs) ->
            val p = own[cat]?.withIndex()?.associate { it.value to it.index }
            if (p == null) xs.sortedBy { basePos[it.id] ?: 0 }
            else xs.sortedWith(compareBy({ p[it.id] ?: Int.MAX_VALUE }, { basePos[it.id] ?: 0 }))
        }
    }

    /** Déplacement dans Courses / Reportés / Caddie : ne change pas l'onglet Ajout. */
    fun moveShop(listId: String, all: List<Item>, visible: List<Item>, itemId: String, delta: Int): Boolean {
        val x = all.firstOrNull { it.id == itemId } ?: return false
        val cat = categoryOf(x)
        val v = arrangeShop(listId, visible).map { it.id }
        val i = v.indexOf(itemId); val j = i + delta
        if (i < 0 || j !in v.indices) return false
        val full = arrangeShop(listId, all.filter { categoryOf(it) == cat }).map { it.id }.toMutableList()
        val a = full.indexOf(v[i]); val b = full.indexOf(v[j])
        if (a < 0 || b < 0) return false
        full[a] = v[j]; full[b] = v[i]
        val sl = _shop.value
        _shop.value = sl.copy(order = sl.order + (listId to (sl.order[listId].orEmpty() + (cat to full))))
        saveShop()
        return true
    }

    /**
     * Le produit glissé passe le bord de sa catégorie : il entre dans la catégorie voisine [target],
     * en tête (en descendant) ou en dernier (en montant), et cette catégorie se déplie dans l'onglet [tab].
     */
    fun moveShopToCategory(listId: String, all: List<Item>, itemId: String, target: String, atStart: Boolean, tab: String): Boolean {
        val x = all.firstOrNull { it.id == itemId } ?: return false
        if (categoryOf(x) == target) return false
        setCategory(x.name, target)
        val t = categoryOf(x)
        val full = arrangeShop(listId, all.filter { it.id != itemId && categoryOf(it) == t }).map { it.id }.toMutableList()
        if (atStart) full.add(0, itemId) else full.add(itemId)
        val sl = _shop.value
        _shop.value = sl.copy(order = sl.order + (listId to (sl.order[listId].orEmpty() + (t to full))))
        saveShop()
        if ("$tab|$t" in _closed.value) { _closed.value = _closed.value - "$tab|$t"; saveLayout() }
        return true
    }

    fun moveShopCategory(cat: String, visible: List<String>, delta: Int): Boolean {
        val i = visible.indexOf(cat); val j = i + delta
        if (i < 0 || j !in visible.indices) return false
        val l = shopCats().toMutableList()
        val a = l.indexOf(visible[i]); val b = l.indexOf(visible[j])
        if (a < 0 || b < 0) return false
        l[a] = visible[j]; l[b] = visible[i]
        _shop.value = _shop.value.copy(cats = l)
        saveShop()
        return true
    }

    /**
     * 2.7.4 (Pascal) : une catégorie vidée par un déplacement ou par la validation d'un produit disparaît ; elle n'est plus
     * jamais affichée vide. Une catégorie créée sur ce téléphone qui n'a plus aucun produit rangé dedans (dans aucune liste)
     * est retirée. Un produit pris ou reporté garde sa catégorie : s'il revient, elle revient avec lui.
     */
    fun pruneCategories() {
        val used = _prodCat.value.values.toSet() + docs.values.flatMap { d -> d.state().items.map { it.ray } }.filter { it.isNotEmpty() }
        val gone = _cats.value.filter { isOwnCategory(it) && it != Categories.OTHER && it !in used }
        if (gone.isEmpty()) return
        _cats.value = _cats.value - gone.toSet()
        _closed.value = _closed.value.filterNot { it.substringAfter('|') in gone }.toSet()
        saveLayout()
        _shop.value.cats?.let { cs -> if (cs.any { it in gone }) { _shop.value = _shop.value.copy(cats = cs - gone.toSet()); saveShop() } }
    }

    /** Ne garde plus de catégorie vide affichée (avant 2.7.4 : catégorie créée ou vidée par un déplacement). */
    @Suppress("UNUSED_PARAMETER")
    fun showsEmpty(listId: String, cat: String, sl: ShopLayout = _shop.value) = false

    /** Produit qui revient (décoché de Pris, remis depuis Reportés) : sa catégorie revient avec lui, recréée si besoin. */
    private fun restoreCategory(x: Item) {
        val c = _prodCat.value[Categories.normalize(x.name)] ?: x.ray.ifEmpty { null } ?: return
        if (c !in _cats.value) addCategory(c)
    }

    /** Un déplacement de produit dans Ajout s'impose aux autres onglets pour sa catégorie. */
    fun clearShopOrder(listId: String, cat: String) {
        val sl = _shop.value
        val m = sl.order[listId] ?: return
        if (cat !in m) return
        _shop.value = sl.copy(order = sl.order + (listId to (m - cat)))
        saveShop()
    }

    private fun saveShop() = runCatching {
        val o = JSONObject()
        _shop.value.cats?.let { o.put("cats", JSONArray(it)) }
        val od = JSONObject()
        _shop.value.order.forEach { (l, m) ->
            val mo = JSONObject(); m.forEach { (c, ids) -> mo.put(c, JSONArray(ids)) }; od.put(l, mo)
        }
        val ko = JSONObject()
        _shop.value.kept.forEach { (l, cs) -> if (cs.isNotEmpty()) ko.put(l, JSONArray(cs.toList())) }
        shopFile.writeText(o.put("order", od).put("kept", ko).toString())
    }

    /** Produit remis à prendre depuis le Caddie ou les Reportés (surligné quelques secondes à sa place). */
    val returned = MutableStateFlow<Pair<String, Long>?>(null)

    // ---------- Produits déjà utilisés (propositions pendant la saisie) ----------

    /** Produits déjà utilisés dans toutes les listes de ce téléphone dont le nom ou la marque contient [query]. */
    fun suggestions(query: String, max: Int = 5): List<Product> {
        val q = Categories.normalize(query)
        if (q.length < 2) return emptyList()
        val seen = HashSet<String>()
        // 2.7.8 : un nom remplacé par celui d'un ticket n'est plus proposé (on propose le nom bien formulé)
        val (gone, now) = Receipt.replacedNames(_lists.value.flatMap { it.matches.values })
        val all = _lists.value.flatMap { st ->
            st.items.map { it to it.statusAt } + st.products.values.map { p ->
                Item(p.code, p.name, p.brand, p.qty, p.unit, Status.TODO, "", 0L, 0L) to 0L
            }
        }.sortedByDescending { it.second }.map { it.first }
        val out = mutableListOf<Pair<Int, Product>>()
        for (x in all) {
            val n = Categories.normalize(x.name); val b = Categories.normalize(x.brand)
            if (n in gone && n !in now) continue
            if (!seen.add("$n|$b")) continue
            val rank = when {
                n.startsWith(q) -> 0
                n.split(' ').any { it.startsWith(q) } -> 1
                b.startsWith(q) -> 2
                q in n || q in b -> 3
                else -> continue
            }
            out.add(rank to Product("", x.name, x.brand, x.qty, x.unit, "", x.ray))
        }
        return out.sortedBy { it.first }.take(max).map { it.second }
    }

    // ---------- Alertes discrètes (doublons, conflits) ----------

    private lateinit var alertsFile: PFile
    private val _okAlerts = MutableStateFlow<Set<String>>(emptySet())
    /** Produits dont l'alerte « en double » a été écartée (« Garder »), sur ce téléphone. */
    val okAlerts: StateFlow<Set<String>> = _okAlerts

    fun keepAlert(ids: Collection<String>) {
        ids.forEach { dismissConflict(it) }
        _okAlerts.value = _okAlerts.value + ids
        runCatching { alertsFile.writeText(JSONArray(_okAlerts.value.toList()).toString()) }
    }

    /** Autres produits de la liste portant le même nom (doublons), hors ceux déjà acceptés. */
    fun duplicates(x: Item, st: ListState, ok: Set<String> = _okAlerts.value): List<Item> {
        if (x.id in ok) return emptyList()
        val n = Categories.normalize(x.name)
        return st.items.filter { it.id != x.id && it.id !in ok && Categories.normalize(it.name) == n }
    }

    // ---------- Diffuser son organisation (catégories, ordre) : chacun accepte ou refuse ----------

    private lateinit var layoutsFile: PFile
    private val handledLayouts = HashSet<String>()
    /** Organisation reçue d'un autre participant, en attente de réponse : (liste, op). */
    val pendingLayout = MutableStateFlow<Pair<String, JSONObject>?>(null)

    fun broadcastLayout(listId: String) {
        val st = docs[listId]?.state() ?: return
        val prod = JSONObject()
        st.items.forEach { prod.put(Categories.normalize(it.name), categoryOf(it)) }
        val o = op(listId, "layout") {
            // l'ordre affiché (Courses, depuis la 2.0.0 où Ajout est fusionné dans Courses)
            put("cats", JSONArray(shopCats()))
            put("prod", prod)
            put("order", JSONArray(arrangeShop(listId, st.items).map { it.id }))
            // couleurs du moment (2.7.3) : chacun choisit à l'arrivée de les prendre ou non
            val cc = if (st.isTodo) emptyList() else st.items.map { categoryOf(it) }.distinct()
            put("col", Colors.forList(listId, st.items.map { it.id }, cc))
            put("colk", JSONArray(listOf(Colors.listKey(listId)) + st.items.map { Colors.itemKey(listId, it.id) } + cc.map { Colors.catKey(it) }))
        } ?: return
        handledLayouts.add(o.getString("id")); saveHandled()
        notice.value = "Organisation envoyée"
    }

    @Synchronized
    fun checkLayouts(listId: String) {
        if (!::layoutsFile.isInitialized || pendingLayout.value != null) return
        val doc = docs[listId] ?: return
        val l = doc.ops.filter { it.optString("t") == "layout" && it.optString("dev") != deviceId && it.optString("id") !in handledLayouts }
            .maxByOrNull { it.optLong("c") } ?: return
        pendingLayout.value = listId to l
    }

    /** Réponse à une organisation reçue : [org] = catégories et ordre, [colors] = couleurs (cases à cocher, 2.7.3). */
    fun answerLayout(accept: Boolean, org: Boolean = true, colors: Boolean = true) {
        val (listId, o) = pendingLayout.value ?: return
        docs[listId]?.ops?.filter { it.optString("t") == "layout" }?.forEach { handledLayouts.add(it.optString("id")) }
        saveHandled()
        if (accept && colors) o.optJSONObject("col")?.let { col ->
            val ka = o.optJSONArray("colk") ?: JSONArray()
            val mine = docs[listId]?.state()?.items?.map { Colors.itemKey(listId, it.id) }.orEmpty()
            Colors.adopt(col, List(ka.length()) { ka.getString(it) } + mine)
        }
        if (accept && org) {
            val ca = o.optJSONArray("cats") ?: JSONArray()
            val got = List(ca.length()) { ca.getString(it) }
            val merged = got.toMutableList()
            for (c in _cats.value) if (c !in merged) {
                val i = merged.indexOf(Categories.OTHER)
                if (i < 0) merged.add(c) else merged.add(i, c)
            }
            _cats.value = merged
            val pr = o.optJSONObject("prod") ?: JSONObject()
            _prodCat.value = _prodCat.value + pr.keys().asSequence().associateWith { pr.getString(it) }
            saveLayout()
            val oa = o.optJSONArray("order") ?: JSONArray()
            _order.value = _order.value + (listId to List(oa.length()) { oa.getString(it) })
            runCatching {
                val oo = JSONObject()
                _order.value.forEach { (k, ids) -> oo.put(k, JSONArray(ids)) }
                orderFile.writeText(oo.toString())
            }
            _shop.value = _shop.value.copy(cats = null, order = _shop.value.order - listId)
            saveShop()
        }
        pendingLayout.value = null
        docs.keys.toList().forEach { checkLayouts(it) }
    }

    private fun saveHandled() = runCatching { layoutsFile.writeText(JSONArray(handledLayouts.toList()).toString()) }

    /**
     * Une seule fois (2.6.9) : ajoute le rayon Frais juste avant Crèmerie sur un téléphone qui avait déjà ses catégories,
     * et rend au rayon Frais le lait et les œufs que l'ancienne version avait notés « Crèmerie » (organisation diffusée).
     * Un produit rangé ailleurs à la main n'est pas touché.
     */
    private fun addFreshAisle() {
        if (!layoutFile.exists() || runCatching { JSONObject(layoutFile.readText()).optBoolean("frais") }.getOrDefault(false)) return
        fun withFresh(l: List<String>): List<String> {
            if (Categories.FRESH in l) return l
            val m = l.toMutableList()
            val i = m.indexOf("Crèmerie").takeIf { it >= 0 } ?: m.indexOf(Categories.OTHER).takeIf { it >= 0 } ?: m.size
            m.add(i, Categories.FRESH)
            return m
        }
        _cats.value = withFresh(_cats.value)
        _prodCat.value = _prodCat.value.filterNot { (k, v) -> v == "Crèmerie" && Categories.guess(k) == Categories.FRESH }
        _shop.value.cats?.let { _shop.value = _shop.value.copy(cats = withFresh(it)); saveShop() }
        saveLayout()
    }

    private fun saveLayout() = runCatching {
        val pc = JSONObject()
        _prodCat.value.forEach { (k, v) -> pc.put(k, v) }
        layoutFile.writeText(JSONObject().put("cats", JSONArray(_cats.value)).put("prod", pc)
            .put("closed", JSONArray(_closed.value.toList())).put("frais", true).toString())
    }

    // ---------- Nouveaux produits reçus (surlignés 5 minutes, ou jusqu'au prochain arrivage) ----------

    private val _arrivals = MutableStateFlow<Map<String, Long>>(emptyMap())
    val arrivals: StateFlow<Map<String, Long>> = _arrivals

    private fun noteArrivals(ids: Collection<String>) {
        if (ids.isEmpty()) return
        val t = nowMs()
        _arrivals.value = _arrivals.value + ids.associateWith { t }
    }

    fun highlighted(arr: Map<String, Long>, now: Long): Set<String> {
        val last = arr.values.maxOrNull() ?: return emptySet()
        if (now - last > 5 * 60_000) return emptySet()
        return arr.filter { last - it.value < 15_000 }.keys
    }

    // ---------- Messages lus (drapeaux) ----------

    private val _seen = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val seen: StateFlow<Map<String, Set<String>>> = _seen

    /** Chaque question et chaque réponse : (clé, produit concerné, écrite par moi). */
    private fun messageKeys(st: ListState): List<Triple<String, String?, Boolean>> = st.questions.flatMap { q ->
        listOf(Triple(q.id, q.itemId, q.who == _name.value)) +
            q.answers.map { a -> Triple(answerKey(q.id, a), q.itemId, a.who == _name.value) }
    }

    fun answerKey(qid: String, a: Answer) = "$qid/${a.who}/${a.at}"

    /** Messages pas encore vus : (clé, produit concerné ou null). */
    fun unread(st: ListState, seen: Map<String, Set<String>> = _seen.value): List<Pair<String, String?>> {
        val s = seen[st.id] ?: emptySet()
        return messageKeys(st).filter { !it.third && it.first !in s }.map { it.first to it.second }
    }

    fun markSeen(st: ListState) {
        val keys = messageKeys(st).map { it.first }.toSet()
        if (_seen.value[st.id] == keys) return
        _seen.value = _seen.value + (st.id to keys)
        runCatching {
            val o = JSONObject()
            _seen.value.forEach { (k, v) -> o.put(k, JSONArray(v.toList())) }
            seenFile.writeText(o.toString())
        }
    }

    // ---------- Notes (2.6.4) : lue / pas lue, propre à ce téléphone (jamais synchronisé) ----------

    private lateinit var notesReadFile: PFile
    private val _notesRead = MutableStateFlow<Map<String, Long>>(emptyMap())
    val notesRead: StateFlow<Map<String, Long>> = _notesRead

    /** Dernier changement du titre ou du texte fait par quelqu'un d'autre (0 : aucun, la note est à moi). */
    private fun othersEdit(st: ListState) = st.noteEdits.filterKeys { it != deviceId }.values.maxOrNull() ?: 0L

    /** Note pas encore lue : créée ou modifiée par quelqu'un d'autre depuis la dernière ouverture sur ce téléphone,
     *  ou remise « non lue » à la main (valeur -1, 2.6.7). */
    fun noteUnread(st: ListState, read: Map<String, Long> = _notesRead.value): Boolean {
        if (!st.isNote) return false
        val r = read[st.id]
        return r == -1L || othersEdit(st) > (r ?: 0L)
    }

    fun markNoteRead(st: ListState) {
        val c = othersEdit(st)
        val r = _notesRead.value[st.id]
        if (r != -1L && (c == 0L || (r ?: 0L) >= c)) return
        saveNotesRead(_notesRead.value + (st.id to c))
    }

    /** Menu ⋮ d'une note : la remettre « non lue » sur ce téléphone (2.6.7). */
    fun markNoteUnread(st: ListState) = saveNotesRead(_notesRead.value + (st.id to -1L))

    private fun saveNotesRead(m: Map<String, Long>) {
        _notesRead.value = m
        runCatching {
            val o = JSONObject()
            m.forEach { (k, v) -> o.put(k, v) }
            notesReadFile.writeText(o.toString())
        }
    }

    /** Nouvelle note : une liste de type « note » (titre = nom de la liste) et son texte. */
    fun createNote(title: String, text: String): String {
        val id = createList(title, kind = "note")
        if (text.isNotEmpty()) setNoteText(id, text)
        return id
    }

    fun setNoteText(listId: String, text: String) {
        if (docs[listId]?.state()?.text == text) return
        op(listId, "text") { put("text", text) }
    }

    fun setName(n: String) {
        _name.value = n.trim()
        savePrefs()
        addExamples()
    }

    private var examplesDone = false
    /** 2.7.11 : les 4 exemples « mode d'emploi » (aussi ajoutés une fois aux téléphones déjà installés). */
    private var examples2Done = false

    /** Les exemples « 📘 » de chaque type, créés une seule fois sur ce téléphone (supprimables comme les autres), en bleu roi. */
    private fun addExamples() {
        if (examples2Done || _name.value.isBlank()) return
        examplesDone = true
        examples2Done = true
        savePrefs()
        val blue = 0xFF2A4BC8
        val me = deviceId
        val day = 24L * 3600 * 1000
        val today = todayUtcMs()
        val party = today + 14 * day
        fun shop(l: String, n: String, q: Double, u: QtyUnit, d: String = "") = addItem(l, n, q, u, d)
        fun task(l: String, n: String, d: String, to: String, prio: Int, due: Long, req: String? = null) =
            addItem(l, n, 1.0, QtyUnit.PIECE, d, todo = TodoInfo(to, prio, due, req))

        // Note : mode d'emploi
        val n = createNote("📘 Bienvenue dans ListUp", EXAMPLE_NOTE)
        Colors.set(Colors.listKey(n), blue)

        // To do : soirée festive (responsable = moi)
        val t = createList("📘 Préparer la soirée festive", kind = "todo")
        Colors.set(Colors.listKey(t), blue)
        val inv = task(t, "Envoyer les invitations", "12 personnes, réponse demandée avant J-7", me, 3, party - 7 * day)
        setStatus(t, inv, Status.CART)
        task(t, "Choisir le menu", "Apéritif, plat, dessert ; penser aux végétariens", me, 3, party - 10 * day)
        task(t, "Emprunter tables et chaises", "2 tables et 8 chaises chez les voisins", me, 2, party - 7 * day)
        task(t, "Commander le gâteau", "Boulangerie du quartier, pour 12", me, 2, party - 4 * day)
        task(t, "Acheter les décorations", "Guirlandes lumineuses, nappe dorée", me, 2, party - 5 * day)
        task(t, "Préparer la playlist", "", me, 1, party - 3 * day)
        task(t, "Faire les courses chez Carrefour", "Voir la liste « 📘 Courses soirée festive »", me, 3, party - day)
        task(t, "Mettre les boissons au frais", "Champagne au frais 3 h avant", me, 2, party)
        task(t, "Ranger et nettoyer", "", me, 1, party + day)

        // Action liste : projet logiciel avec IA (responsables libres)
        val a = createList("📘 Projet logiciel avec IA", kind = "action")
        Colors.set(Colors.listKey(a), blue)
        val kick = task(a, "Réunion de lancement", "Assistant de rédaction de courriers", "Sophie", 3, today, "Direction")
        setStatus(a, kick, Status.CART)
        task(a, "Rédiger le besoin et les cas d’usage", "10 exemples de courriers types", "Sophie", 3, today + 3 * day, "Client")
        task(a, "Choisir le modèle d’IA", "Comparer qualité, coût et délai de réponse", "Karim", 3, today + 7 * day, "Direction")
        task(a, "Constituer les données de test", "100 demandes réelles anonymisées", "Julie", 3, today + 10 * day, "Sophie")
        task(a, "Écrire et tester les instructions (prompts)", "", "Karim", 2, today + 14 * day, "Sophie")
        task(a, "Vérifier la confidentialité (RGPD)", "Aucune donnée personnelle envoyée sans accord", "Marc", 3, today + 14 * day, "Direction")
        task(a, "Mettre en place l’évaluation automatique", "Note de qualité sur les 100 tests", "Julie", 2, today + 21 * day, "Karim")
        task(a, "Démonstration au client", "", "Sophie", 2, today + 30 * day, "Client")
        task(a, "Suivre le coût de l’IA chaque mois", "", "Marc", 1, 0L, "Direction")

        // Shopping list : courses de la soirée chez Carrefour
        val s = createList("📘 Courses soirée festive", store = "Carrefour")
        Colors.set(Colors.listKey(s), blue)
        shop(s, "Champagne", 3.0, QtyUnit.PIECE, "Brut")
        shop(s, "Jus de fruits", 2.0, QtyUnit.L, "Orange et pomme")
        shop(s, "Eau pétillante", 6.0, QtyUnit.L)
        shop(s, "Chips", 3.0, QtyUnit.PIECE)
        shop(s, "Cacahuètes", 2.0, QtyUnit.PIECE)
        shop(s, "Saumon fumé", 0.4, QtyUnit.KG)
        shop(s, "Blinis", 2.0, QtyUnit.PIECE, "Paquets de 16")
        shop(s, "Fromages assortis", 0.8, QtyUnit.KG, "Comté, brie, chèvre")
        shop(s, "Baguettes", 4.0, QtyUnit.PIECE)
        shop(s, "Tomates cerises", 0.5, QtyUnit.KG)
        shop(s, "Clémentines", 1.5, QtyUnit.KG)
        shop(s, "Bûche glacée", 1.0, QtyUnit.PIECE, "Pour 12")
        shop(s, "Serviettes festives", 1.0, QtyUnit.PIECE)
        shop(s, "Bougies", 1.0, QtyUnit.PIECE)
        val ice = shop(s, "Glaçons", 2.0, QtyUnit.PIECE, "À prendre le jour même")
        setStatus(s, ice, Status.LATER)
    }

    @Synchronized
    private fun save(doc: ListDoc) {
        dir.child("${doc.id}.json").writeText(doc.toJson().toString())
    }

    @Synchronized
    private fun publish() {
        _lists.value = docs.values.map { it.state() }.filter { st ->
            // une liste dont on a été retiré disparaît
            st.members.none { it.dev == deviceId && !it.active }
        }
    }

    fun doc(id: String): ListDoc? = docs[id]

    // ---------- Sauvegarde et restauration (voir Backup) ----------

    /** Contenu de chaque liste, lu d'un coup (pour la sauvegarde). */
    fun snapshotLists(): List<Pair<String, String>> = locked(this) { docs.values.map { it.id to it.toJson().toString() } }

    /** Au moins une liste partagée avec une autre personne (ou un autre appareil). */
    fun isShared(): Boolean = docs.values.any { d -> d.state().members.any { it.active && it.dev != deviceId } }

    /** Restauration : liste absente ajoutée telle quelle ; liste connue complétée (union des journaux, rien n'est effacé). */
    fun restoreList(doc: ListDoc) {
        if (docs[doc.id] == null) {
            locked(this) { docs[doc.id] = doc }
            save(doc)
            PcLink.unGone(doc.id)
            publish()
        } else receiveFull(doc.id, doc.ops)
    }

    /** Téléphone neuf : il reprend l'identité de la sauvegarde (même personne, mêmes listes, même PC relié). */
    fun adoptIdentity(dev: String, name: String, nostr: String) {
        if (dev.isEmpty()) return
        locked(this) {
            deviceId = dev
            if (name.isNotBlank()) _name.value = name
            if (nostr.isNotEmpty()) nostrPriv = nostr
            examplesDone = true
            examples2Done = true
            savePrefs()
        }
        // listes déjà sur ce téléphone (exemples…) : le « nouveau » téléphone en reste membre
        docs.keys.toList().forEach { id ->
            val st = docs[id]?.state() ?: return@forEach
            if (st.members.none { it.dev == dev && it.active }) op(id, "member") { put("target", dev); put("name", _name.value); put("state", "active") }
        }
    }

    fun listIds(): List<String> = docs.keys.toList()

    @Synchronized
    private fun op(listId: String, type: String, item: String? = null, fill: JSONObject.() -> kotlin.Unit = {}): JSONObject? {
        val doc = docs[listId] ?: return null
        val o = JSONObject()
            .put("id", randomUuid().take(16))
            .put("c", doc.nextClock())
            .put("dev", deviceId)
            .put("who", _name.value)
            .put("at", nowMs())
            .put("t", type)
            .put("ver", version)
        if (item != null) o.put("i", item)
        o.fill()
        doc.add(o)
        save(doc)
        publish()
        onLocalOp(listId, o)
        return o
    }

    private fun newId() = randomUuid().take(12)

    // ---------- Listes ----------

    fun createList(name: String, from: String? = null, onlyLater: Boolean = false, kind: String = "shop", store: String = ""): String {
        val id = newId()
        val doc = ListDoc(id, randomUuid().replace("-", "").take(24))
        locked(this) { docs[id] = doc }
        op(id, "name") { put("name", name) }
        op(id, "kind") { put("kind", kind) }
        op(id, "member") { put("target", deviceId); put("name", _name.value); put("state", "active") }
        val src = from?.let { docs[it]?.state() }
        val st = store.trim().ifEmpty { src?.store.orEmpty() }
        if (kind == "shop" && st.isNotEmpty()) op(id, "store") { put("store", st) }
        src?.items?.filter { !onlyLater || it.status == Status.LATER }?.forEach {
            // date de création d'origine gardée (pas le jour de la copie)
            addItem(id, it.name, it.qty, it.unit, it.brand, todo = TodoInfo(it.assignee, it.prio, it.due, it.requester.ifEmpty { null }, it.asked.takeIf { a -> a != 0L }).takeIf { kind != "shop" }, born = it.addedAt)
        }
        return id
    }

    fun rename(listId: String, name: String) { op(listId, "name") { put("name", name) } }

    /** Magasin de la liste (synchronisé avec les participants) ; vide = aucun. */
    fun setStore(listId: String, store: String) {
        if (docs[listId]?.state()?.store == store.trim()) return
        op(listId, "store") { put("store", store.trim()) }
    }

    fun deleteLocal(listId: String) {
        locked(this) {
            docs.remove(listId)
            dir.child("$listId.json").delete()
        }
        PcLink.noteGone(listId)
        publish()
    }

    /** Liste créée ou rejointe sur un PC relié : on l'ajoute vide, son contenu arrive par la synchro. */
    fun addKnown(id: String, key: String, name: String) {
        if (docs[id] != null) return
        val doc = ListDoc(id, key)
        locked(this) { docs[id] = doc }
        save(doc)
        if (name.isNotBlank()) pendingNames[id] = name
        publish()
        awaitInviteColors(id)
    }

    /** Quand ce téléphone a rejoint (ou créé) la liste : dernière op « member » active le concernant. */
    fun joinedAt(listId: String): Long = locked(this) {
        docs[listId]?.ops?.filter { it.optString("t") == "member" && it.optString("target") == deviceId && it.optString("state") == "active" }
            ?.maxOfOrNull { it.optLong("at") } ?: 0L
    }

    /** Supprime la liste de ce téléphone : se désinscrit si d'autres la partagent, sinon l'efface. */
    fun deleteList(listId: String) {
        val st = docs[listId]?.state() ?: return
        if (st.members.count { it.active } > 1 && st.members.any { it.dev == deviceId && it.active }) removeMember(listId, deviceId, _name.value)
        else deleteLocal(listId)
        val l = _listsLayout.value
        _listsLayout.value = l.copy(order = l.order - listId, groupOf = l.groupOf - listId)
        saveListsLayout()
    }

    // ---------- Onglet Listes : ordre et groupes, propres à ce téléphone et à ses PC reliés (jamais aux autres) ----------

    data class ListsLayout(
        val order: List<String> = emptyList(),
        val groups: List<String> = emptyList(),
        val groupOf: Map<String, String> = emptyMap(),
        val closed: Set<String> = emptySet(),
        /** Page Listes : les To do lists avant les Shopping lists. */
        /** Type de listes affiché en premier sur l'écran Listes : shop, todo ou action. */
        val first: String = "shop",
    )
    private lateinit var listsFile: PFile
    private val _listsLayout = MutableStateFlow(ListsLayout())
    val listsLayout: StateFlow<ListsLayout> = _listsLayout

    private fun loadListsLayout(f: PFile) {
        listsFile = f
        runCatching {
            val o = JSONObject(f.readText())
            fun arr(k: String) = o.optJSONArray(k)?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList()
            val g = o.optJSONObject("groupOf") ?: JSONObject()
            _listsLayout.value = layoutFrom(o)
            layoutAt = o.optLong("at")
        }
    }

    private fun layoutFrom(o: JSONObject): ListsLayout {
        fun arr(k: String) = o.optJSONArray(k)?.let { a -> List(a.length()) { a.getString(it) } } ?: emptyList()
        val g = o.optJSONObject("groupOf") ?: JSONObject()
        return ListsLayout(arr("order"), arr("groups"), g.keys().asSequence().associateWith { g.getString(it) }, arr("closed").toSet(),
            o.optString("first", "").ifEmpty { if (o.optBoolean("todoFirst")) "todo" else "shop" })
    }

    /** Date de la dernière modification de l'écran Listes (la plus récente gagne entre le téléphone et ses PC). */
    private var layoutAt = 0L

    fun listsLayoutJson(): JSONObject {
        val l = _listsLayout.value
        val g = JSONObject(); l.groupOf.forEach { (k, v) -> g.put(k, v) }
        return JSONObject().put("order", JSONArray(l.order)).put("groups", JSONArray(l.groups))
            .put("groupOf", g).put("closed", JSONArray(l.closed.toList())).put("first", l.first).put("todoFirst", l.first == "todo").put("at", layoutAt)
    }

    /** Organisation de l'écran Listes reçue d'un PC relié : gardée si elle est plus récente. */
    fun applyListsLayout(o: JSONObject) {
        val at = o.optLong("at")
        if (at <= layoutAt) return
        _listsLayout.value = layoutFrom(o)
        layoutAt = at
        runCatching { listsFile.writeText(listsLayoutJson().toString()) }
    }

    private fun saveListsLayout() = runCatching {
        layoutAt = maxOf(nowMs(), layoutAt + 1)
        listsFile.writeText(listsLayoutJson().toString())
    }

    /** Les listes dans l'ordre choisi sur ce téléphone (les nouvelles en fin). */
    fun arrangeLists(ls: List<ListState>, l: ListsLayout = _listsLayout.value): List<ListState> {
        val pos = l.order.withIndex().associate { it.value to it.index }
        return ls.withIndex().sortedBy { (i, x) -> pos[x.id] ?: (pos.size + i) }.map { it.value }
    }

    /** Fait monter (-1) ou descendre (+1) une liste parmi ses voisines [visible]. */
    fun moveList(all: List<ListState>, visible: List<String>, id: String, delta: Int): Boolean {
        val i = visible.indexOf(id); val j = i + delta
        if (i < 0 || j !in visible.indices) return false
        val full = arrangeLists(all).map { it.id }.toMutableList()
        val a = full.indexOf(visible[i]); val b = full.indexOf(visible[j])
        if (a < 0 || b < 0) return false
        full[a] = visible[j]; full[b] = visible[i]
        _listsLayout.value = _listsLayout.value.copy(order = full)
        saveListsLayout()
        return true
    }

    /** Range une liste dans un groupe (créé au besoin), ou l'en sort (group = null). */
    fun setListGroup(listId: String, group: String?) {
        val l = _listsLayout.value
        val g = group?.trim()?.takeIf { it.isNotEmpty() }
        _listsLayout.value = l.copy(
            groupOf = if (g == null) l.groupOf - listId else l.groupOf + (listId to g),
            groups = if (g == null || g in l.groups) l.groups else l.groups + g,
        )
        saveListsLayout()
    }

    fun moveGroup(group: String, visible: List<String>, delta: Int): Boolean {
        val i = visible.indexOf(group); val j = i + delta
        if (i < 0 || j !in visible.indices) return false
        val l = _listsLayout.value.groups.toMutableList()
        val a = l.indexOf(visible[i]); val b = l.indexOf(visible[j])
        if (a < 0 || b < 0) return false
        l[a] = visible[j]; l[b] = visible[i]
        _listsLayout.value = _listsLayout.value.copy(groups = l)
        saveListsLayout()
        return true
    }

    /** 2.7.7 : supprime un groupe et ses listes (chaque liste comme « Supprimer » : partagée = désinscription). */
    fun deleteGroupWithLists(group: String) {
        _listsLayout.value.groupOf.filterValues { it == group }.keys.toList().forEach { deleteList(it) }
        deleteGroup(group)
    }

    /** Supprime un groupe (vide ou non) : ses listes sont gardées et en sortent. Renvoie leurs ids. */
    fun deleteGroup(group: String): List<String> {
        val l = _listsLayout.value
        val freed = l.groupOf.filterValues { it == group }.keys.toList()
        _listsLayout.value = l.copy(groups = l.groups - group, groupOf = l.groupOf - freed.toSet(), closed = l.closed - group)
        saveListsLayout()
        return freed
    }

    /** Renomme un groupe (ses listes suivent). Refusé si le nom est vide ou déjà pris. */
    fun renameGroup(old: String, new: String): Boolean {
        val n = new.trim()
        val l = _listsLayout.value
        if (n.isEmpty() || n == old || n in l.groups || old !in l.groups) return false
        _listsLayout.value = l.copy(
            groups = l.groups.map { if (it == old) n else it },
            groupOf = l.groupOf.mapValues { (_, g) -> if (g == old) n else g },
            closed = if (old in l.closed) l.closed - old + n else l.closed,
        )
        saveListsLayout()
        Colors.rename(Colors.groupKey(old), Colors.groupKey(n))
        return true
    }

    fun setFirstKind(k: String) {
        _listsLayout.value = _listsLayout.value.copy(first = k)
        saveListsLayout()
    }

    fun toggleGroup(group: String) {
        val l = _listsLayout.value
        _listsLayout.value = l.copy(closed = if (group in l.closed) l.closed - group else l.closed + group)
        saveListsLayout()
    }

    // ---------- Produits ----------

    /** Champs propres à une To do list. */
    data class TodoInfo(val assignee: String, val prio: Int, val due: Long, val requester: String? = null, val asked: Long? = null)

    /** Ajoute un produit (ou un item de To do list) ; renvoie son identifiant. */
    fun addItem(
        listId: String, name: String, qty: Double, unit: QtyUnit, brand: String = "", barcode: String = "", ray: String = "",
        todo: TodoInfo? = null, born: Long = 0L,
    ): String {
        val id = newId()
        op(listId, "add", id) {
            if (born > 0) put("born", born)
            put("name", name); put("qty", qty); put("unit", unit.code); put("brand", brand); put("s", "todo")
            if (barcode.isNotEmpty()) put("code", barcode)
            if (ray.isNotEmpty()) put("ray", ray)
            if (todo != null) { put("to", todo.assignee); put("prio", todo.prio); put("due", todo.due); todo.requester?.let { put("req", it) }; todo.asked?.let { put("asked", it) } }
        }
        return id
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

    /** Photo ou ticket de la liste ; [item] la lie à un produit / item. */
    fun addTicket(listId: String, source: String, mime: String, fileName: String, bytes: ByteArray, item: String = "") {
        val id = newId()
        ticketDir.child(id).writeBytes(bytes)
        ticketFiles.value = ticketFiles.value + 1
        op(listId, "ticket", id) { put("src", source); put("mime", mime); put("file", fileName); if (item.isNotEmpty()) put("item", item) }
    }

    /** Copie chiffrée déposée sur des serveurs Blossom : les autres participants pourront la télécharger. */
    fun blobUploaded(listId: String, ticketId: String, hash: String, servers: List<String>) {
        op(listId, "blob", ticketId) { put("x", hash); put("srv", JSONArray(servers)) }
    }

    /** 2.7.5 : supprime une photo ou un document de la liste, chez tous les participants. */
    fun deleteTicket(listId: String, ticketId: String) {
        op(listId, "unticket", ticketId)
        runCatching { ticketDir.child(ticketId).delete() }
        ticketFiles.value = ticketFiles.value + 1
    }

    fun ticketFile(id: String): PFile? = ticketDir.child(id).takeIf { it.exists() }

    fun ticketBytes(id: String): ByteArray? = ticketFile(id)?.readBytes()

    fun saveTicketFile(id: String, bytes: ByteArray) {
        ticketDir.child(id).writeBytes(bytes)
        ticketFiles.value = ticketFiles.value + 1
    }

    fun missingTickets(listId: String): List<String> =
        docs[listId]?.state()?.tickets?.filter { ticketFile(it.id) == null }?.map { it.id } ?: emptyList()

    fun editItem(listId: String, itemId: String, name: String, qty: Double, unit: QtyUnit, brand: String, todo: TodoInfo? = null) {
        op(listId, "edit", itemId) {
            put("name", name); put("qty", qty); put("unit", unit.code); put("brand", brand)
            if (todo != null) { put("to", todo.assignee); put("prio", todo.prio); put("due", todo.due); todo.requester?.let { put("req", it) }; todo.asked?.let { put("asked", it) } }
        }
    }

    fun deleteItem(listId: String, itemId: String) { op(listId, "del", itemId) }

    /**
     * Ticket lu (2.7.4) : chaque produit pris rapproché reçoit, AJOUTÉ à sa Description, « Prix au jj/mm/aaaa : 3,50 € »
     * (une seule fois) et une catégorie s'il n'en avait pas ; les articles sans produit sont ajoutés, déjà pris.
     * Renvoie (produits complétés, produits ajoutés).
     */
    /**
     * Enregistre les correspondances d'un ticket (2.7.8) et les applique à la liste :
     * ligne cochée non encore validée → le nom du ticket (corrigé) remplace celui de mon produit et la ligne de prix
     * (date, magasin) s'ajoute à sa Description ; article seul coché → nouveau produit pris ; validée décochée → annulée
     * (ancien nom, ligne de prix retirée, produit créé par le ticket supprimé). Rend (validées, ajoutées, annulées).
     */
    fun saveMatch(listId: String, m: Receipt.Match): Triple<Int, Int, Int> {
        val st = docs[listId]?.state() ?: return Triple(0, 0, 0)
        var done = 0; var added = 0; var undone = 0
        fun withNote(brand: String, note: String) =
            if (brand.contains(note)) brand else (listOf(brand.trimEnd()).filter { it.isNotEmpty() } + note).joinToString("\n")
        fun withoutNote(brand: String, note: String) =
            if (note.isEmpty()) brand else brand.lines().filter { it.trim() != note }.joinToString("\n").trimEnd()
        val rows = m.rows.map { r0 ->
            var r = r0
            val x = st.item(r.item)
            if (r.v && !r.on) { // annuler
                if (x != null) {
                    if (r.fresh) deleteItem(listId, x.id)
                    else editItem(listId, x.id, r.old.ifBlank { x.name }, x.qty, x.unit, withoutNote(x.brand, r.note))
                }
                undone++
                r = if (r.fresh) r.copy(item = null, fresh = false, v = false, old = "", applied = "", note = "")
                else r.copy(left = r.old.ifBlank { r.left }, v = false, old = "", applied = "", note = "")
            } else if (r.on && !r.v && r.line != null) { // valider (2.7.11 : nom du côté coché ; prix et magasin toujours du ticket)
                val name = cap(r.kept.trim()).ifEmpty { cap(r.name.trim()) }.ifEmpty { r.line.name }
                val note = Receipt.priceNote(r.line.price, m.date, m.store)
                if (r.item != null && x != null) {
                    editItem(listId, x.id, name, x.qty, x.unit, withNote(x.brand, note))
                    if (categoryOf(x) == Categories.OTHER) Categories.guess(r.line.name)?.let { setCategory(name, it) }
                    r = r.copy(v = true, old = x.name, applied = name, note = note); done++
                } else {
                    val id = addItem(listId, name, r.line.qty.toDouble(), QtyUnit.PIECE, note)
                    setStatus(listId, id, Status.CART)
                    r = r.copy(item = id, fresh = true, name = name, v = true, applied = name, note = note); added++
                }
            } else if (r.on && r.v && x != null && r.kept.trim().isNotEmpty() && r.kept.trim() != r.applied) { // validée, nom corrigé ou autre côté coché ensuite
                val name = cap(r.kept.trim())
                editItem(listId, x.id, name, x.qty, x.unit, x.brand)
                r = r.copy(applied = name)
            } else if (r.leftOnly && x != null && r.left.trim().isNotEmpty() && r.left.trim() != x.name) { // mon produit seul, renommé
                editItem(listId, x.id, cap(r.left.trim()), x.qty, x.unit, x.brand)
            }
            r
        }
        op(listId, "match", m.ticket) { put("m", Receipt.matchJson(m.copy(rows = rows))) }
        return Triple(done, added, undone)
    }

    private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }

    fun setStatus(listId: String, itemId: String, s: Status) {
        op(listId, "status", itemId) { put("s", s.code) }
        if (s == Status.TODO) {
            returned.value = itemId to nowMs()
            docs[listId]?.state()?.item(itemId)?.let { restoreCategory(it) }
            docs[listId]?.state()?.item(itemId)?.let { x -> _closed.value = _closed.value - ("shop|" + categoryOf(x)); saveLayout() }
        }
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
        shareColors(listId, st)
        val link = "$INVITE_BASE#" + listOf(doc.id, doc.key, uriEncode(st.name)).joinToString(".")
        // lien de la liste seulement (la page du lien propose l'appli à qui ne l'a pas)
        return "📋 Liste « ${st.name} » sur ListUp\n${_name.value} vous invite :\n$link"
    }

    /**
     * Partage d'une liste (2.7.3) : ses couleurs du moment (liste, éléments, catégories) partent avec elle (op « colors »),
     * que le nouveau participant prend là où il n'a rien choisi. Les changements de couleur suivants restent locaux.
     */
    private fun shareColors(listId: String, st: ListState) {
        val cc = if (st.isTodo) emptyList() else st.items.map { categoryOf(it) }.distinct()
        val col = Colors.forList(listId, st.items.map { it.id }, cc)
        val last = docs[listId]?.ops?.lastOrNull { it.optString("t") == "colors" && it.optString("dev") == deviceId }?.optJSONObject("col")
        if (last?.toString() == col.toString() || (last == null && col.length() == 0)) return
        op(listId, "colors") { put("col", col) }
    }

    // listes rejointes : on attend leurs couleurs d'invitation (liste → heure d'arrivée), 3 jours au plus
    private lateinit var inviteColFile: PFile
    private val inviteCol = HashMap<String, Long>()

    private fun awaitInviteColors(listId: String) {
        if (!::inviteColFile.isInitialized) return
        locked(inviteCol) { inviteCol[listId] = nowMs() }
        saveInviteCol()
        checkInviteColors(listId)
    }

    private fun checkInviteColors(listId: String) {
        val t = locked(inviteCol) { inviteCol[listId] } ?: return
        if (nowMs() - t > 3 * 86_400_000L) { locked(inviteCol) { inviteCol.remove(listId) }; saveInviteCol(); return }
        val o = docs[listId]?.ops?.filter { it.optString("t") == "colors" && it.optString("dev") != deviceId }?.maxByOrNull { it.optLong("at") } ?: return
        o.optJSONObject("col")?.let { Colors.fillMissing(it) }
        locked(inviteCol) { inviteCol.remove(listId) }
        saveInviteCol()
    }

    private fun saveInviteCol() = runCatching {
        val o = JSONObject()
        locked(inviteCol) { inviteCol.forEach { (k, v) -> o.put(k, v) } }
        inviteColFile.writeText(o.toString())
    }

    /** Rejoint une liste à partir du texte d'invitation. Renvoie l'id de la liste, ou null. */
    fun joinFromText(text: String): String? {
        val frag = Regex("rejoindre#([A-Za-z0-9-]+)\\.([A-Za-z0-9]+)\\.?(\\S*)").find(text) ?: return null
        val (id, key, enc) = frag.destructured
        PcLink.unGone(id)
        if (docs[id] == null) {
            val doc = ListDoc(id, key)
            locked(this) { docs[id] = doc }
            save(doc)
            awaitInviteColors(id)
        }
        // entrée automatique : on s'ajoute soi-même comme membre
        op(id, "member") { put("target", deviceId); put("name", _name.value); put("state", "active") }
        if (docs[id]?.state()?.name == "Liste") pendingNames[id] = uriDecode(enc)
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
        val before = doc.state().items.map { it.id }.toSet()
        val (changed, conflicts) = locked(this) { doc.mergeFull(ops, deviceId) }
        if (!changed) return
        noteArrivals(doc.state().items.filter { it.id !in before && it.addedDev != deviceId }.map { it.id })
        save(doc)
        if (conflicts.isNotEmpty()) {
            _conflicts.value = _conflicts.value.filter { c -> conflicts.none { it.itemId == c.itemId } } + conflicts
        }
        publish()
        conflicts.filter { it.restore }.forEach { c -> op(listId, "restore", c.itemId) { put("s", Status.CART.code) } }
        checkLayouts(listId)
        checkInviteColors(listId)
    }

    /** Une op reçue en direct. */
    fun receiveOne(listId: String, o: JSONObject) {
        val doc = docs[listId] ?: return
        val added = locked(this) { doc.add(o) }
        if (!added) return
        if (o.optString("t") == "add" && o.optString("dev") != deviceId) noteArrivals(listOf(o.optString("i")))
        // To do list : un item qu'un autre vient de vous confier est signalé comme nouveau
        if (o.optString("t") == "edit" && o.optString("dev") != deviceId && o.optString("to") == deviceId) noteArrivals(listOf(o.optString("i")))
        if (o.optString("t") == "layout") checkLayouts(listId)
        if (o.optString("t") == "colors") checkInviteColors(listId)
        save(doc)
        publish()
        val st = doc.state()
        val who = o.optString("who")
        val item = st.item(o.optString("i"))?.name
        notice.value = when (o.optString("t")) {
            "status" -> when (o.optString("s")) {
                "cart" -> if (st.isTodo) "$who a fait « $item »" else "$who a pris « $item »"
                "later" -> "$who a reporté « $item »"
                else -> "$who a remis « $item » à prendre"
            }
            "add" -> "$who a ajouté « ${o.optString("name")} »"
            "ask" -> "Question de $who"
            "ticket" -> "$who a ajouté une photo"
            "unticket" -> "$who a supprimé une photo"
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

    /** Clé privée secp256k1 au hasard (32 octets, entre 1 et l'ordre de la courbe), en hexadécimal. */
    private fun newNostrKey(): String {
        val n = "fffffffffffffffffffffffffffffffebaaedce6af48a03bbfd25e8cd0364141"
        while (true) {
            val h = secureRandomBytes(32).joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
            if (h != "0".repeat(64) && h < n) return h
        }
    }
}

/** Texte de la note d'exemple « 📘 Bienvenue dans ListUp » (Markdown léger des notes, 2.7.9). */
internal const val EXAMPLE_NOTE = """# Les 4 types de listes
- **Shopping list** : les courses, rangées par rayon, avec le magasin et son logo.
- **To do list** : les tâches entre participants, avec responsable, priorité et échéance.
- **Action liste** : le suivi d’un projet, le responsable peut être n’importe qui.
- **Notes** : des textes mis en forme, verrouillables par un code.
# Créer et partager
- Choisis le type en bas de l’écran Listes, puis « + Nouvelle… ».
- ⋮ d’une liste → **Partager** : l’invitation part par WhatsApp.
- Les téléphones se synchronisent entre eux, **sans serveur**, à proximité ou par Internet.
# Faire ses courses
- ✓ met le produit dans le caddie, la flèche le **reporte** à la prochaine fois.
- La poignée ≡ change l’ordre, une touche sur un rayon le replie.
- **Scanner un code-barres** remplit la fiche tout seul.
- Photographie ton ticket puis « Reconnaître les produits » : les prix vont dans les fiches.
# Et aussi
- **Mes cartes** : tes cartes de fidélité, à montrer en caisse.
- La messagerie pour discuter de chaque élément.
- Une couleur pour chaque liste, groupe ou produit (bouton couleur ou appui long).
- ListUp sur ton PC, et la sauvegarde complète (touche sur le logo).
# À essayer
- [ ] Ajouter un produit à la liste de courses
- [ ] Partager une liste avec un proche
- [ ] Changer la couleur d’une liste"""
