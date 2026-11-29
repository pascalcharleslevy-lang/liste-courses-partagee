package fr.pascal.listecourses.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Recherche d'un code-barres, dans l'ordre convenu :
 * cache partagé de la liste → Open Food Facts → Open Beauty Facts → Open Pet Food Facts
 * → Open Products Facts → UPCitemdb (offre gratuite) → saisie à la main.
 * Les bases « Open … Facts » sont sous licence ODbL : la source est citée à l'écran.
 */
object ProductLookup {
    private const val UA = "UnCaddiePourDeux/0.3 (Android)"

    private val OPEN_FACTS = listOf(
        "Open Food Facts" to "https://world.openfoodfacts.org",
        "Open Beauty Facts" to "https://world.openbeautyfacts.org",
        "Open Pet Food Facts" to "https://world.openpetfoodfacts.org",
        "Open Products Facts" to "https://world.openproductsfacts.org",
    )

    suspend fun lookup(code: String): Product? = withContext(Dispatchers.IO) {
        Repo.knownProduct(code)?.let { return@withContext it.copy(source = it.source + " (déjà scanné)") }
        for ((label, base) in OPEN_FACTS) {
            val json = get("$base/api/v2/product/$code.json?fields=product_name,product_name_fr,brands,quantity") ?: continue
            if (json.optInt("status") != 1) continue
            val p = json.optJSONObject("product") ?: continue
            val name = p.optString("product_name_fr").ifBlank { p.optString("product_name") }
            if (name.isBlank()) continue
            val (q, u) = parseQty(p.optString("quantity"))
            return@withContext Product(code, name, p.optString("brands").substringBefore(','), q, u, label)
        }
        get("https://api.upcitemdb.com/prod/trial/lookup?upc=$code")?.optJSONArray("items")?.optJSONObject(0)?.let { it ->
            val title = it.optString("title")
            if (title.isNotBlank()) {
                val (q, u) = parseQty(it.optString("size"))
                return@withContext Product(code, title, it.optString("brand"), q, u, "UPCitemdb")
            }
        }
        null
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
            "kg" -> n * 1000 to QtyUnit.GRAM
            "g" -> n to QtyUnit.GRAM
            "mg" -> n / 1000 to QtyUnit.GRAM
            "l" -> n * 1000 to QtyUnit.MILLILITER
            "dl" -> n * 100 to QtyUnit.MILLILITER
            "cl" -> n * 10 to QtyUnit.MILLILITER
            else -> n to QtyUnit.MILLILITER
        }
    }
}
