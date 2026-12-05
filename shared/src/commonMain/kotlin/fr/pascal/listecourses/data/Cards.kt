package fr.pascal.listecourses.data

import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.child
import fr.pascal.listecourses.platform.randomUuid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Carte de fidélité gardée sur ce téléphone seulement (jamais synchronisée). */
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
)

/**
 * Cartes de fidélité : fichier local cards.json (et cards/ pour les photos), conservé aux mises à jour.
 * Rien n'est envoyé en ligne : ni aux participants (seul le magasin de la liste est partagé),
 * ni dans la sauvegarde Google (exclus dans res/xml/backup_rules.xml et data_extraction_rules.xml).
 */
object Cards {
    /** Couleurs proposées pour une carte. */
    val COLORS = listOf(0xFF1F6FD1, 0xFFC0262D, 0xFFE0A100, 0xFF0E8A6A, 0xFF6A4BC8, 0xFFE8730C, 0xFF333A4D)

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
            List(a.length()) { i ->
                val o = a.getJSONObject(i)
                LoyaltyCard(
                    o.getString("id"), o.optString("store"), o.optString("code"), o.optString("format", "CODE_128"),
                    o.optLong("color", COLORS[0]), o.optBoolean("photo"), o.optString("pay"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun save() = runCatching {
        file.writeText(JSONArray(_cards.value.map {
            JSONObject().put("id", it.id).put("store", it.store).put("code", it.code).put("format", it.format)
                .put("color", it.color).put("photo", it.photo).put("pay", it.payCode)
        }).toString())
    }

    fun newId() = randomUuid().take(12)

    /** Ajoute ou remplace la carte (même id). */
    fun put(c: LoyaltyCard) {
        val l = _cards.value.toMutableList()
        val i = l.indexOfFirst { it.id == c.id }
        if (i >= 0) l[i] = c else l.add(c)
        _cards.value = l
        save()
    }

    fun delete(id: String) {
        _cards.value = _cards.value.filter { it.id != id }
        runCatching { photoFile(id).delete() }
        save()
    }

    fun photoFile(id: String): PFile = photoDir.child("$id.jpg")

    /** Logo d'une enseigne, récupéré une fois sur son site (fichier logos/<domaine>.png). */
    fun logoFile(domain: String): PFile = logoDir.child(domain.replace(Regex("[^a-z0-9.-]"), "_") + ".png")

    /** Échec récent de récupération du logo (on réessaie le lendemain). */
    fun logoFailFile(domain: String): PFile = logoDir.child(domain.replace(Regex("[^a-z0-9.-]"), "_") + ".fail")

    private fun norm(s: String) = Categories.normalize(s).replace(Regex("[^a-z0-9]"), "")

    fun sameStore(a: String, b: String) = a.isNotBlank() && norm(a) == norm(b)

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
