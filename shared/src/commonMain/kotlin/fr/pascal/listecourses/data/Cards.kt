package fr.pascal.listecourses.data

import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.child
import fr.pascal.listecourses.platform.nowMs
import fr.pascal.listecourses.platform.randomUuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Carte de fidélité : sur ce téléphone et les PC reliés (canal personnel chiffré), jamais ailleurs sauf partage. */
data class LoyaltyCard(
    val id: String,
    /** Magasin : relie la carte aux listes qui ont le même magasin (majuscules et accents ignorés). */
    val store: String,
    /** Numéro lu ou saisi ; vide pour une carte en photo seulement. */
    val code: String,
    /** Format du code-barres (nom ZXing : EAN_13, CODE_128, QR_CODE…). */
    val format: String,
    /** Couleur choisie (ARGB). */
    val color: Long,
    /** Photo de la carte (fichier cards/<id>.jpg). */
    val photo: Boolean = false,
    /** Code de paiement facultatif (chiffres), montré caché en caisse. */
    val payCode: String = "",
    /** Dernière modification (ms) : la plus récente gagne entre le téléphone et ses PC. */
    val up: Long = 0L,
    /** Moments (ms) où la carte a été montrée en caisse, 60 derniers jours ; comptés sur ce téléphone et ses PC seulement. */
    val uses: List<Long> = emptyList(),
    /** Style « comme la vraie carte » : grand logo de l'enseigne au centre, sur sa couleur. */
    val brand: Boolean = false,
    /** Site de l'enseigne trouvé pour un magasin hors de la liste [Stores] (ex. « monmagasin.fr »). */
    val dom: String = "",
    /**
     * Épingle (2.7.9, Pascal) : > 0 = épinglée à cette date (toujours dans « Utilisées régulièrement ») ;
     * < 0 = désépinglée à la date -pin (descend ; ne remonte seule qu'après 2 passages en caisse faits depuis) ; 0 = automatique.
     */
    val pin: Long = 0L,
)

/**
 * Cartes de fidélité : fichier local cards.json (et cards/ pour les photos), conservé aux mises à jour.
 * Rien n'est envoyé en ligne : ni aux participants (seul le magasin de la liste est partagé),
 * ni dans la sauvegarde Google (exclus dans res/xml/backup_rules.xml et data_extraction_rules.xml).
 */
object Cards {
    /** Couleurs proposées pour une carte : la palette de 48 (2.7.2). */
    val COLORS get() = Colors.PALETTE48

    private lateinit var file: PFile
    private lateinit var photoDir: PFile
    private lateinit var logoDir: PFile
    private val _cards = MutableStateFlow<List<LoyaltyCard>>(emptyList())
    val cards: StateFlow<List<LoyaltyCard>> = _cards

    fun init(f: PFile, dir: PFile, logos: PFile) {
        file = f
        photoDir = dir
        logoDir = logos
        _cards.value = runCatching {
            val a = JSONArray(f.readText())
            List(a.length()) { i -> fromJson(a.getJSONObject(i)) }.filter { it.id.isNotEmpty() }
        }.getOrDefault(emptyList())
        runCatching {
            val o = JSONObject(delFile().readText())
            o.keys().forEach { deleted[it] = o.optLong(it) }
        }
    }

    /** Cartes supprimées (id → date), pour que le PC relié les supprime aussi. */
    private val deleted = LinkedHashMap<String, Long>()
    private fun delFile(): PFile = photoDir.child("deleted.json")
    private fun saveDeleted() = runCatching {
        val o = JSONObject(); deleted.forEach { (k, v) -> o.put(k, v) }
        delFile().writeText(o.toString())
    }

    fun toJson(c: LoyaltyCard): JSONObject = JSONObject().put("id", c.id).put("store", c.store).put("code", c.code).put("format", c.format)
        .put("color", c.color).put("photo", c.photo).put("pay", c.payCode).put("up", c.up)
        .put("uses", JSONArray(c.uses)).put("brand", c.brand).put("dom", c.dom).put("pin", c.pin)

    private fun fromJson(o: JSONObject) = LoyaltyCard(
        o.optString("id"), o.optString("store"), o.optString("code"), o.optString("format", "CODE_128"),
        o.optLong("color", 0xFF1F6FD1), o.optBoolean("photo"), o.optString("pay"), o.optLong("up"),
        o.optJSONArray("uses")?.let { a -> List(a.length()) { a.optLong(it) }.filter { it > 0 } } ?: emptyList(),
        o.optBoolean("brand"), o.optString("dom"), o.optLong("pin"),
    )

    // ---------- Tri par usage : « Utilisées régulièrement » puis « Autres » ----------

    private const val DAY = 24 * 3600_000L
    /** Fenêtre de comptage et seuil : montrée en caisse 2 fois en 60 jours. */
    const val USE_DAYS = 60
    const val USE_MIN = 2

    /** Passages en caisse comptés : 60 derniers jours, et seulement ceux faits après un désépinglage. */
    private fun recent(c: LoyaltyCard, now: Long) = c.uses.count { now - it < USE_DAYS * DAY && (c.pin >= 0 || it > -c.pin) }

    /** La carte est dans « Utilisées régulièrement » : épinglée, ou montrée 2 fois en 60 jours. */
    fun regular(c: LoyaltyCard, now: Long = nowMs()) = c.pin > 0 || recent(c, now) >= USE_MIN

    /** Épingler (monter) ou désépingler (descendre) : enregistré comme une modification de la carte. */
    fun setPinned(id: String, on: Boolean) {
        val c = _cards.value.firstOrNull { it.id == id } ?: return
        put(c.copy(pin = if (on) nowMs() else -nowMs()))
    }

    /** Fusion de deux relevés d'usage : union, 60 derniers jours, 50 au plus. */
    fun mergeUses(a: List<Long>, b: List<Long>, now: Long = nowMs()): List<Long> =
        (a + b).filter { now - it < USE_DAYS * DAY }.distinct().sorted().takeLast(50)

    /** La carte vient d'être montrée en caisse (compté ici, jamais envoyé en ligne). */
    fun used(id: String) {
        val now = nowMs()
        val l = _cards.value.toMutableList()
        val i = l.indexOfFirst { it.id == id }
        if (i < 0) return
        if (l[i].uses.lastOrNull()?.let { now - it < 60_000L } == true) return // même passage en caisse
        l[i] = l[i].copy(uses = mergeUses(l[i].uses, listOf(now), now))
        _cards.value = l
        save()
    }

    /** (Utilisées régulièrement, Autres) : la plus utilisée d'abord, puis les autres par ordre alphabétique. */
    fun sections(all: List<LoyaltyCard>, now: Long = nowMs()): Pair<List<LoyaltyCard>, List<LoyaltyCard>> {
        val byName = compareBy<LoyaltyCard> { Categories.normalize(it.store) }
        val (reg, other) = all.partition { regular(it, now) }
        return reg.sortedWith(compareByDescending<LoyaltyCard> { recent(it, now) }.then(byName)) to other.sortedWith(byName)
    }

    /** Site de l'enseigne de la carte (liste [Stores], sinon celui trouvé), ou "". */
    fun domainOf(c: LoyaltyCard): String = c.dom.ifEmpty { Stores.find(c.store)?.domain ?: "" }

    /** Toutes les cartes et les suppressions, pour le PC relié. */
    fun syncJson(): JSONObject {
        val d = JSONObject(); deleted.forEach { (k, v) -> d.put(k, v) }
        return JSONObject().put("list", JSONArray(_cards.value.map { toJson(it) })).put("del", d)
    }

    /**
     * Cartes reçues du PC relié : la modification la plus récente gagne, une suppression plus récente
     * qu'une modification l'emporte. Renvoie les cartes dont la photo manque ici.
     */
    fun merge(o: JSONObject): List<String> {
        var changed = false
        val l = _cards.value.toMutableList()
        o.optJSONObject("del")?.let { d ->
            d.keys().forEach { id ->
                val t = d.optLong(id)
                if (t > (deleted[id] ?: 0L)) { deleted[id] = t; changed = true }
                val i = l.indexOfFirst { it.id == id }
                if (i >= 0 && l[i].up <= t) { l.removeAt(i); runCatching { photoFile(id).delete() }; changed = true }
            }
        }
        o.optJSONArray("list")?.let { a ->
            for (k in 0 until a.length()) {
                val r = fromJson(a.optJSONObject(k) ?: continue)
                if (r.id.isEmpty() || (deleted[r.id] ?: -1L) >= r.up) continue
                val i = l.indexOfFirst { it.id == r.id }
                if (i < 0) { l.add(r); changed = true } else {
                    // la modification la plus récente gagne ; les passages en caisse s'additionnent
                    val base = if (r.up > l[i].up) r else l[i]
                    val m = base.copy(uses = mergeUses(l[i].uses, r.uses))
                    if (m != l[i]) { l[i] = m; changed = true }
                }
            }
        }
        if (changed) { _cards.value = l; save(); saveDeleted() }
        return l.filter { it.photo && !runCatching { photoFile(it.id).exists() }.getOrDefault(false) }.map { it.id }
    }

    /** Une photo vient d'arriver : rafraîchir l'affichage. */
    fun touch() { _cards.value = _cards.value.toList() }

    /** Cartes sans photo ici alors qu'elles en ont une. */
    fun missingPhotos(): List<String> = _cards.value.filter { it.photo && !runCatching { photoFile(it.id).exists() }.getOrDefault(false) }.map { it.id }

    private fun save() = runCatching {
        file.writeText(JSONArray(_cards.value.map {
            toJson(it)
        }).toString())
    }

    fun newId() = randomUuid().take(12)

    /** Ajoute ou remplace la carte (même id). */
    fun put(card: LoyaltyCard) {
        val l = _cards.value.toMutableList()
        val i = l.indexOfFirst { it.id == card.id }
        val c = card.copy(up = maxOf(nowMs(), card.up + 1), uses = if (i >= 0) mergeUses(l[i].uses, card.uses) else card.uses)
        if (i >= 0) l[i] = c else l.add(c)
        _cards.value = l
        save()
    }

    fun delete(id: String) {
        _cards.value = _cards.value.filter { it.id != id }
        runCatching { photoFile(id).delete() }
        deleted[id] = nowMs()
        save(); saveDeleted()
    }

    // ---------- Partage par WhatsApp, mail… : texte lisible + lien qui ajoute les cartes dans ListUp ----------

    const val LINK_BASE = "https://pascalcharleslevy-lang.github.io/liste-courses-partagee/carte"

    /** Texte à partager pour ces cartes ; le code de paiement seulement si [withPay]. */
    fun shareText(cs: List<LoyaltyCard>, withPay: Boolean): String {
        val text = cs.joinToString("\n\n") { c ->
            buildString {
                append("💳 Carte de fidélité ").append(c.store)
                if (c.code.isNotEmpty()) append("\nNuméro : ").append(c.code).append("\nCode-barres : ").append(c.format.replace('_', '-'))
                if (withPay && c.payCode.isNotEmpty()) append("\nCode de paiement : ").append(c.payCode)
            }
        }
        val withCode = cs.filter { it.code.isNotEmpty() }
        if (withCode.isEmpty()) return text
        val a = JSONArray(withCode.map { c ->
            // aspect de la carte transmis avec elle (2.7.2) : couleur, style de l'enseigne, site trouvé (le logo est repris sur ce site)
            JSONObject().put("s", c.store).put("n", c.code).put("f", c.format).put("c", c.color)
                .also { if (withPay && c.payCode.isNotEmpty()) it.put("p", c.payCode) }
                .also { if (c.brand) it.put("b", 1) }
                .also { if (c.dom.isNotEmpty()) it.put("d", c.dom) }
        })
        return text + "\n\n" + (if (withCode.size > 1) "Ajouter ces cartes à ListUp : " else "Ajouter la carte à ListUp : ") +
            LINK_BASE + "#" + b64url(a.toString().encodeToByteArray())
    }

    /** Cartes contenues dans un lien de partage (« …/carte#… »), ou null. */
    fun parseLink(text: String): List<LoyaltyCard>? {
        val frag = Regex("carte#([A-Za-z0-9_-]+)").find(text)?.groupValues?.get(1) ?: return null
        return runCatching {
            val a = JSONArray(unb64url(frag).decodeToString())
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                LoyaltyCard(newId(), o.optString("s").take(60), o.optString("n").take(80), o.optString("f", "CODE_128").take(20),
                    o.optLong("c", COLORS[i % COLORS.size]), false, o.optString("p").filter { it.isDigit() }.take(12),
                    brand = o.optInt("b") == 1, dom = o.optString("d").filter { it.isLetterOrDigit() || it == '.' || it == '-' }.take(60))
            }.filter { it.code.isNotEmpty() }
        }.getOrNull()?.takeIf { it.isNotEmpty() }
    }

    private fun sameAspect(a: LoyaltyCard, b: LoyaltyCard) = a.color == b.color && a.brand == b.brand && a.dom == b.dom

    /** Rien de nouveau dans ces cartes : toutes déjà là (même magasin, même numéro) avec le même aspect. */
    fun allKnown(cs: List<LoyaltyCard>) = cs.all { c -> _cards.value.any { it.code == c.code && sameStore(it.store, c.store) && sameAspect(it, c) } }

    /**
     * Tri des cartes reçues (2.7.2) : (carte déjà là, carte reçue) quand seul l'aspect change (même magasin, même numéro),
     * puis les cartes à ajouter (numéro absent d'ici). Les cartes déjà là à l'identique sont écartées.
     */
    fun classify(cs: List<LoyaltyCard>): Pair<List<Pair<LoyaltyCard, LoyaltyCard>>, List<LoyaltyCard>> {
        val aspect = mutableListOf<Pair<LoyaltyCard, LoyaltyCard>>()
        val add = mutableListOf<LoyaltyCard>()
        cs.forEach { c ->
            val mine = _cards.value.firstOrNull { it.code == c.code && sameStore(it.store, c.store) }
            if (mine == null) add += c else if (!sameAspect(mine, c)) aspect += mine to c
        }
        return aspect to add
    }

    /** Reprend l'aspect (couleur, style de l'enseigne) de la carte reçue [from] sur la carte [mine] déjà là. */
    fun takeAspect(mine: LoyaltyCard, from: LoyaltyCard) {
        val cur = _cards.value.firstOrNull { it.id == mine.id } ?: return
        put(cur.copy(color = from.color, brand = from.brand, dom = from.dom))
    }

    /** Ajoute les cartes reçues, sauf celles déjà présentes (même magasin et même numéro). Renvoie le nombre ajouté. */
    fun addReceived(cs: List<LoyaltyCard>): Int {
        var n = 0
        cs.forEach { c ->
            if (_cards.value.any { it.code == c.code && sameStore(it.store, c.store) }) return@forEach
            put(c); n++
        }
        return n
    }

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun b64url(b: ByteArray) = kotlin.io.encoding.Base64.UrlSafe.encode(b).trimEnd('=')

    @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
    private fun unb64url(s: String): ByteArray {
        var t = s; while (t.length % 4 != 0) t += "="
        return kotlin.io.encoding.Base64.UrlSafe.decode(t)
    }

    fun photoFile(id: String): PFile = photoDir.child("$id.jpg")

    /** Logo d'une enseigne, récupéré une fois sur son site (fichier logos/<domaine>.png). */
    fun logoFile(domain: String): PFile = logoDir.child(domain.replace(Regex("[^a-z0-9.-]"), "_") + ".png")

    /** Échec récent de récupération du logo (on réessaie le lendemain). */
    fun logoFailFile(domain: String): PFile = logoDir.child(domain.replace(Regex("[^a-z0-9.-]"), "_") + ".fail")

    private fun norm(s: String) = Categories.normalize(s).replace(Regex("[^a-z0-9]"), "")

    fun sameStore(a: String, b: String) = a.isNotBlank() && norm(a) == norm(b)

    /**
     * Recherche dans Mes cartes (Pascal 2026-12-12) : le magasin contient le texte (majuscules et accents ignorés)
     * ou le numéro le contient (espaces ignorés). Le code de paiement n'est jamais cherché. Texte vide = toutes.
     */
    fun matches(c: LoyaltyCard, query: String): Boolean {
        val q = Categories.normalize(query)
        if (q.isEmpty()) return true
        if (Categories.normalize(c.store).contains(q)) return true
        val qd = q.filterNot { it.isWhitespace() }
        return qd.isNotEmpty() && c.code.filterNot { it.isWhitespace() }.lowercase().contains(qd)
    }

    /** Cartes de ce téléphone pour ce magasin. */
    fun forStore(store: String, all: List<LoyaltyCard> = _cards.value): List<LoyaltyCard> =
        if (store.isBlank()) emptyList() else all.filter { sameStore(it.store, store) }

    /** Couleur d'un magasin : celle de sa carte, ou null. */
    fun colorOf(store: String, all: List<LoyaltyCard> = _cards.value): Long? = forStore(store, all).firstOrNull()?.color

    /** Magasins déjà utilisés (listes et cartes), le plus fréquent d'abord. */
    fun knownStores(lists: List<ListState>, all: List<LoyaltyCard> = _cards.value): List<String> {
        val names = lists.mapNotNull { it.store.ifBlank { null } } + all.map { it.store }.filter { it.isNotBlank() }
        val byKey = LinkedHashMap<String, MutableList<String>>()
        names.forEach { byKey.getOrPut(norm(it)) { mutableListOf() }.add(it) }
        return byKey.values.sortedByDescending { it.size }.map { it.first() }
    }

    /** Format le plus probable d'un numéro saisi à la main. */
    fun guessFormat(code: String): String {
        val c = code.filter { !it.isWhitespace() }
        if (c.all { it.isDigit() }) {
            if (c.length == 13 && eanOk(c)) return "EAN_13"
            if (c.length == 8 && eanOk(c)) return "EAN_8"
            if (c.length == 12 && eanOk(c)) return "UPC_A"
        }
        return "CODE_128"
    }

    private fun eanOk(c: String): Boolean {
        val d = c.map { it - '0' }
        val body = d.dropLast(1)
        var s = 0
        body.reversed().forEachIndexed { i, v -> s += if (i % 2 == 0) v * 3 else v }
        return (10 - s % 10) % 10 == d.last()
    }

    /** Numéro lisible : groupes séparés par des espaces (EAN-13 : 1 6 6). */
    fun pretty(code: String, format: String): String = when {
        format == "EAN_13" && code.length == 13 -> code[0] + " " + code.substring(1, 7) + " " + code.substring(7)
        format == "EAN_8" && code.length == 8 -> code.substring(0, 4) + " " + code.substring(4)
        code.length > 8 && code.all { it.isDigit() } -> code.chunked(4).joinToString(" ")
        else -> code
    }
}
