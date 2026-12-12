package fr.pascal.listecourses.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import fr.pascal.listecourses.json.JSONObject
import fr.pascal.listecourses.platform.IoDispatcher
import fr.pascal.listecourses.platform.httpGet

/** Réponse d'une base pour un code : produit trouvé, ou la vraie raison de l'échec (2.7.11). */
enum class BaseAnswer(val label: String) {
    FOUND("trouvé"),
    UNKNOWN("inconnu"),
    EMPTY("fiche sans nom"),
    BUSY("serveur saturé"),
    LIMIT("limite du jour atteinte"),
    OFFLINE("pas de réseau"),
    ERROR("ne répond pas"),
    SKIPPED("pas nécessaire"),
}

/**
 * Recherche d'un code-barres dans le cache des listes du téléphone puis dans les bases gratuites.
 *
 * 2.7.11 : Open Food / Beauty / Pet Food / Products Facts forment UNE seule base (le serveur renvoie
 * vers la bonne). On ne fait donc plus qu'UNE demande par scan (API v3, product_type=all) au lieu de 4,
 * pour rester sous la limite de 15 lectures par minute et par adresse Internet ; un nouvel essai si le
 * serveur est saturé. UPCitemdb (100 demandes par jour, surtout des produits américains) n'est
 * interrogé que si Open Food Facts n'a rien. Les « Open … Facts » sont sous licence ODbL : la source est citée.
 */
object ProductLookup {
    // Format demandé par Open Food Facts : NomAppli/Version (contact)
    private const val UA = "ListUp/2.7 (https://github.com/pascalcharleslevy-lang/liste-courses-partagee)"
    const val OFF = "Open Food Facts"
    const val UPC = "UPCitemdb"
    private const val FIELDS = "product_type,product_name_fr,product_name,generic_name_fr,generic_name,product_name_en," +
        "abbreviated_product_name_fr,abbreviated_product_name,brands,quantity,categories_tags"

    /** Bases affichées pendant la recherche, dans l'ordre. */
    val BASES: List<String> = listOf(OFF, UPC)

    /** Libellé affiché pour une base (Open Food Facts couvre aussi beauté, animaux et objets). */
    fun baseTitle(b: String) = if (b == OFF) "Open Food Facts (aliments, beauté, animaux, objets)" else b

    /**
     * Interroge les bases ; [onBase] est appelé (sur le fil principal) dès qu'une base a répondu.
     * Renvoie toutes les réponses trouvées, sans doublon de nom.
     */
    suspend fun lookupAll(code0: String, onBase: (String, BaseAnswer, Product?) -> kotlin.Unit = { _, _, _ -> }): List<Product> {
        val code = normalize(code0)
        val cached = Repo.knownProduct(code)?.let { it.copy(source = it.source + " (déjà scanné)") }
        suspend fun report(b: String, a: BaseAnswer, p: Product?) = withContext(Dispatchers.Main) { onBase(b, a, p) }
        val (offAnswer, offProduct) = withContext(IoDispatcher) { openFacts(code) }
        report(OFF, offAnswer, offProduct)
        val upc = if (offProduct != null) {
            report(UPC, BaseAnswer.SKIPPED, null); null
        } else {
            val (a, p) = withContext(IoDispatcher) { upcItemDb(code) }
            report(UPC, a, p); p
        }
        return listOfNotNull(cached, offProduct, upc).distinctBy { (it.name.trim() + "|" + it.brand.trim()).lowercase() }
    }

    private suspend fun openFacts(code: String): Pair<BaseAnswer, Product?> {
        val url = "https://world.openfoodfacts.org/api/v3/product/$code?product_type=all&lc=fr&fields=$FIELDS"
        var r = httpGet(url, UA)
        if (r.code == 429 || r.code == 503) { delay(2500); r = httpGet(url, UA) } // saturé : un seul nouvel essai
        return when (r.code) {
            200 -> parseOpenFacts(code, r.body)?.let { BaseAnswer.FOUND to it } ?: (BaseAnswer.EMPTY to null)
            404 -> BaseAnswer.UNKNOWN to null
            429, 503 -> BaseAnswer.BUSY to null
            -1 -> BaseAnswer.OFFLINE to null
            else -> BaseAnswer.ERROR to null
        }
    }

    /** Fiche Open Food Facts (API v3) → produit ; null si la fiche n'a ni nom ni marque. */
    fun parseOpenFacts(code: String, body: String?): Product? {
        val json = runCatching { JSONObject(body ?: return null) }.getOrNull() ?: return null
        val p = json.optJSONObject("product") ?: return null
        val brand = p.optString("brands").substringBefore(',').trim()
        val name = listOf(
            "product_name_fr", "product_name", "generic_name_fr", "generic_name", "product_name_en",
            "abbreviated_product_name_fr", "abbreviated_product_name",
        ).map { p.optString(it).trim() }.firstOrNull { it.isNotBlank() } ?: brand // sans nom : la marque
        if (name.isBlank()) return null
        val label = when (p.optString("product_type")) {
            "beauty" -> "Open Beauty Facts"
            "petfood" -> "Open Pet Food Facts"
            "product" -> "Open Products Facts"
            else -> OFF
        }
        val (q, u) = parseQty(p.optString("quantity"))
        val tags = p.optJSONArray("categories_tags")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList()
        return Product(code, name, if (name == brand) "" else brand, q, u, label, Categories.fromOpenFacts(tags, label) ?: "")
    }

    private suspend fun upcItemDb(code: String): Pair<BaseAnswer, Product?> {
        val r = httpGet("https://api.upcitemdb.com/prod/trial/lookup?upc=$code", UA)
        return when (r.code) {
            200 -> parseUpc(code, r.body)?.let { BaseAnswer.FOUND to it } ?: (BaseAnswer.UNKNOWN to null)
            404, 400 -> BaseAnswer.UNKNOWN to null
            429 -> BaseAnswer.LIMIT to null
            503 -> BaseAnswer.BUSY to null
            -1 -> BaseAnswer.OFFLINE to null
            else -> BaseAnswer.ERROR to null
        }
    }

    fun parseUpc(code: String, body: String?): Product? {
        val it = runCatching { JSONObject(body ?: return null) }.getOrNull()?.optJSONArray("items")?.optJSONObject(0) ?: return null
        val title = it.optString("title").trim()
        if (title.isBlank()) return null
        val (q, u) = parseQty(it.optString("size"))
        return Product(code, title, it.optString("brand").trim(), q, u, UPC)
    }

    /** Code tel qu'on l'envoie aux bases (chiffres seuls). */
    fun normalize(code: String): String = code.trim().filter { it.isDigit() }.ifEmpty { code.trim() }

    /** Somme de contrôle GS1 (EAN-8, UPC-A, EAN-13). */
    fun eanOk(c: String): Boolean {
        if (c.length < 8 || !c.all { it.isDigit() }) return false
        val d = c.map { it - '0' }
        val s = d.dropLast(1).reversed().withIndex().sumOf { (i, v) -> if (i % 2 == 0) v * 3 else v }
        return (10 - s % 10) % 10 == d.last()
    }

    /** UPC-E (8 chiffres : système, 6 chiffres, contrôle) → UPC-A (12 chiffres) ; null si incohérent. */
    fun upcEtoA(e: String): String? {
        if (e.length != 8 || !e.all { it.isDigit() }) return null
        val s = e[0]
        val m = e.substring(1, 7)
        val body = when (m[5]) {
            '0', '1', '2' -> "${m[0]}${m[1]}${m[5]}0000${m[2]}${m[3]}${m[4]}"
            '3' -> "${m[0]}${m[1]}${m[2]}00000${m[3]}${m[4]}"
            '4' -> "${m[0]}${m[1]}${m[2]}${m[3]}00000${m[4]}"
            else -> "${m[0]}${m[1]}${m[2]}${m[3]}${m[4]}0000${m[5]}"
        }
        val a = "$s$body${e[7]}"
        return if (eanOk(a)) a else null
    }

    /** « 500 g », « 1,5 L », « 33 cl », « 6 x 1 L »… → quantité et unité de l'appli. */
    fun parseQty(s: String): Pair<Double, QtyUnit> {
        val m = Regex("""(\d+(?:[.,]\d+)?)\s*(kg|g|mg|l|cl|ml|dl)\b""", RegexOption.IGNORE_CASE).findAll(s).lastOrNull()
            ?: return 1.0 to QtyUnit.PIECE
        val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return 1.0 to QtyUnit.PIECE
        return when (m.groupValues[2].lowercase()) {
            "kg" -> n to QtyUnit.KG
            "g" -> n / 1000 to QtyUnit.KG
            "mg" -> n / 1_000_000 to QtyUnit.KG
            "l" -> n to QtyUnit.L
            "dl" -> n / 10 to QtyUnit.L
            "cl" -> n / 100 to QtyUnit.L
            else -> n / 1000 to QtyUnit.L
        }
    }
}
