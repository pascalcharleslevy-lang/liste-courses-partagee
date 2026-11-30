package fr.pascal.listecourses.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Recherche d'un code-barres dans le cache partagé de la liste et dans toutes les bases gratuites :
 * Open Food Facts, Open Beauty Facts, Open Pet Food Facts, Open Products Facts, UPCitemdb (offre gratuite).
 * Les bases « Open … Facts » sont sous licence ODbL : la source est citée à l'écran.
 */
object ProductLookup {
    private const val UA = "UnCaddiePourDeux/1.1 (Android)"

    private val OPEN_FACTS = listOf(
        "Open Food Facts" to "https://world.openfoodfacts.org",
        "Open Beauty Facts" to "https://world.openbeautyfacts.org",
        "Open Pet Food Facts" to "https://world.openpetfoodfacts.org",
        "Open Products Facts" to "https://world.openproductsfacts.org",
    )

    /** Noms des bases interrogées, dans l'ordre d'affichage. */
    val BASES: List<String> = OPEN_FACTS.map { it.first } + "UPCitemdb"

    /**
     * Interroge toutes les bases gratuites en même temps. [onBase] est appelé (sur le fil principal)
     * dès qu'une base a répondu. Renvoie toutes les réponses trouvées, sans doublon de nom.
     */
    suspend fun lookupAll(code: String, onBase: (String, Product?) -> kotlin.Unit = { _, _ -> }): List<Product> = coroutineScope {
        val cached = Repo.knownProduct(code)?.let { it.copy(source = it.source + " (déjà scanné)") }
        val jobs = OPEN_FACTS.map { (label, base) ->
            async(Dispatchers.IO) { openFacts(label, base, code).also { r -> withContext(Dispatchers.Main) { onBase(label, r) } } }
        } + async(Dispatchers.IO) { upcItemDb(code).also { r -> withContext(Dispatchers.Main) { onBase("UPCitemdb", r) } } }
        val found = listOfNotNull(cached) + jobs.awaitAll().filterNotNull()
        found.distinctBy { (it.name.trim() + "|" + it.brand.trim()).lowercase() }
    }

    private fun openFacts(label: String, base: String, code: String): Product? {
        val json = get("$base/api/v2/product/$code.json?fields=product_name,product_name_fr,brands,quantity,categories_tags") ?: return null
        if (json.optInt("status") != 1) return null
        val p = json.optJSONObject("product") ?: return null
        val name = p.optString("product_name_fr").ifBlank { p.optString("product_name") }.trim()
        if (name.isBlank()) return null
        val (q, u) = parseQty(p.optString("quantity"))
        val tags = p.optJSONArray("categories_tags")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList()
        return Product(code, name, p.optString("brands").substringBefore(',').trim(), q, u, label, Categories.fromOpenFacts(tags, label) ?: "")
    }

    private fun upcItemDb(code: String): Product? {
        val it = get("https://api.upcitemdb.com/prod/trial/lookup?upc=$code")?.optJSONArray("items")?.optJSONObject(0) ?: return null
        val title = it.optString("title").trim()
        if (title.isBlank()) return null
        val (q, u) = parseQty(it.optString("size"))
        return Product(code, title, it.optString("brand").trim(), q, u, "UPCitemdb")
    }

    private fun get(url: String): JSONObject? = runCatching {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("User-Agent", UA)
        c.connectTimeout = 6000
        c.readTimeout = 8000
        try {
            if (c.responseCode != 200) null else JSONObject(c.inputStream.bufferedReader().readText())
        } finally {
            c.disconnect()
        }
    }.getOrNull()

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
