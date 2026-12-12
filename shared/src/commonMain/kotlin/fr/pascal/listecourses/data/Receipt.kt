package fr.pascal.listecourses.data

import fr.pascal.listecourses.json.JSONArray
import fr.pascal.listecourses.json.JSONObject

/** Morceau de texte lu sur une photo, avec sa place dans l'image (pixels). */
data class OcrBox(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int)

/**
 * Lecture d'un ticket de caisse (2.7.4) : le texte est reconnu sur le téléphone (ML Kit), puis ici, sans réseau,
 * remis en lignes, découpé en articles avec leur prix et rapproché des produits pris de la liste.
 * Même logique sur le PC : docs/pc/ui.js (receiptRows / receiptParse / receiptPropose).
 */
object Receipt {
    /** Un article lu : nom tel qu'écrit sur le ticket, prix payé (total de la ligne), ligne brute. */
    data class Line(val name: String, val price: Double, val raw: String, val qty: Int = 1)

    /**
     * Articles lus et date du ticket (jj/mm/aaaa), si elle a pu être lue.
     * 2.7.6 : [total] et [count] lus sur la ligne TOTAL (« Total 53 articles 216,88 ») ; [skipped] = lignes avec un prix,
     * avant le total, qui n'ont pas été prises pour des articles (remise, ligne mal lue…), pour expliquer un écart.
     */
    data class Read(val lines: List<Line>, val date: String?, val total: Double? = null, val count: Int? = null, val skipped: List<Line> = emptyList())

    /**
     * Ce qu'on propose pour un article lu : compléter le produit pris [itemId] ou, sinon, ajouter un nouveau produit pris
     * nommé [name]. [sure] faux : lecture ou rapprochement incertain, à confirmer.
     */
    data class Proposal(val line: Line, val itemId: String?, val name: String, val sure: Boolean)

    /** Remet les morceaux de texte en lignes du ticket : même hauteur dans l'image = même ligne, de gauche à droite. */
    fun rows(boxes: List<OcrBox>): List<String> {
        class Row(var center: Float, var h: Float, val parts: MutableList<OcrBox>)
        val rows = mutableListOf<Row>()
        for (b in boxes.filter { it.text.isNotBlank() }.sortedBy { (it.top + it.bottom) / 2 }) {
            val c = (b.top + b.bottom) / 2f
            val h = (b.bottom - b.top).coerceAtLeast(1).toFloat()
            val r = rows.lastOrNull { kotlin.math.abs(it.center - c) < minOf(it.h, h) * 0.55f }
            if (r == null) rows.add(Row(c, h, mutableListOf(b)))
            else { r.parts.add(b); r.center = (r.center * (r.parts.size - 1) + c) / r.parts.size; r.h = maxOf(r.h, h) }
        }
        return rows.map { r -> r.parts.sortedBy { it.left }.joinToString("  ") { it.text.trim() } }
    }

    // prix en fin de ligne, suivi parfois du code TVA (« A », lu aussi « À », ou collé : « 1.475 ») ; « % » ou « | » parasites (2.7.5)
    private val priceAtEnd = Regex("(-?\\d{1,4})\\s?[,.]\\s?(\\d{2})\\s*[%|]?\\s*(?:€|EUR|E)?\\s*(?:[\\p{L}0-9*]{1,2})?\\s*$", RegexOption.IGNORE_CASE)
    private val qtyTimes = Regex("(\\d{1,3})\\s*[xX*×kK]\\s*(\\d{1,4})\\s?[,.]\\s?(\\d{2})")
    private val dateRe = Regex("\\b(\\d{2})[/.-](\\d{2})[/.-](\\d{2}|\\d{4})\\b")
    /** Lignes qui ne sont pas des articles (totaux, paiement, fidélité, en-tête…). */
    private val notItem = listOf(
        "total", "sous total", "s total", "stotal", "tva", "cb", "carte", "especes", "espece", "rendu", "monnaie", "montant", "a payer",
        "net", "remise", "reduction", "fidelite", "avantage", "cagnotte", "ticket", "merci", "siret", "tel", "telephone", "articles",
        "article", "nombre", "solde", "paiement", "bancaire", "debit", "credit", "euros", "ht", "ttc", "taux", "base", "caisse",
        "magasin", "avoir", "economie", "economies", "points", "client", "visa", "mastercard", "sans contact", "transaction",
        "rcs", "naf", "ape", "www", "http", "horaires", "ouvert", "du lundi", "bienvenue", "a bientot", "date", "heure", "operation",
        "bon", "bons", "immediat", "reste",
    )
    private val stop = setOf("de", "du", "des", "la", "le", "les", "au", "aux", "et", "en", "a", "x", "pcs", "kg", "gr", "g", "cl", "ml", "l")

    private fun fold(s: String) = Categories.normalize(s)
    private fun words(s: String) = fold(s).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
    private fun letters(s: String) = s.count { it.isLetter() }

    /** Découpe les lignes du ticket en articles (nom, prix). */
    fun parse(rows: List<String>): Read {
        var date: String? = null
        val out = mutableListOf<Line>()
        val skipped = mutableListOf<Line>()
        var total: Double? = null
        var count: Int? = null
        // nom d'article écrit seul sur sa ligne (le prix est sur la ligne de quantité en dessous)
        var pending: String? = null
        for (raw0 in rows) {
            val raw = raw0.replace(' ', ' ').trim()
            if (date == null) dateRe.find(raw)?.let { m ->
                val (d, mo, y) = m.destructured
                val yy = if (y.length == 2) "20$y" else y
                if (d.toInt() in 1..31 && mo.toInt() in 1..12 && yy.toInt() in 2000..2100) date = "$d/$mo/$yy"
            }
            val m = priceAtEnd.find(raw)
            if (m == null) {
                val n = raw.trim(' ', '-', '*', ':', '.', '>', '»').replace(Regex("\\s{2,}"), " ")
                val f = " " + words(n).joinToString(" ") + " "
                pending = if (letters(n) >= 3 && notItem.none { f.contains(" $it ") } && dateRe.find(n) == null) n else null
                continue
            }
            val price = (m.groupValues[1] + "." + m.groupValues[2]).toDoubleOrNull() ?: continue
            var name = raw.substring(0, m.range.first).trim()
            // « 2 x 1,25 » : quantité, à retirer du nom (le prix gardé est celui de la ligne)
            val q = qtyTimes.find(name)
            if (q != null) name = name.removeRange(q.range).trim()
            name = name.trim(' ', '-', '*', ':', '.', '€').replace(Regex("\\s{2,}"), " ")
            val w = words(name)
            // 2.7.5 : après la ligne TOTAL, plus aucun article (paiement, TVA, bons de réduction…)
            val all = " " + words(raw.substring(0, m.range.first)).joinToString(" ") + " "
            val ws = all.trim().split(' ')
            if ((" total " in all && " sous total " !in all && " s total " !in all) ||
                (ws.any { it.startsWith("tot") } && ws.any { "rtic" in it }) // « Tots! 53 érticlgs » mal lu
            ) {
                total = price
                count = Regex("(\\d+)\\s*\\S*rtic").find(all)?.groupValues?.get(1)?.toIntOrNull()
                break
            }
            if (price <= 0.0) { skipped.add(Line(name.ifEmpty { raw }, -kotlin.math.abs(price), raw)); continue }
            // ligne de quantité seule (« 2 x 1,25  2,50 ») sous l'article : c'est le prix de l'article du dessus
            if (letters(name) < 3) {
                val p = pending
                // 2.7.5 : « 4 K 3,97€ 15,88 » mal lu (sans « x ») sous un nom sans prix : c'est quand même son prix
                val n = q?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 99) ?: 1
                if (p != null) out.add(Line(p, price, "$p / $raw", n))
                else if (q != null && out.isNotEmpty()) out[out.size - 1] = out.last().copy(price = price, raw = out.last().raw + " / " + raw, qty = n)
                else skipped.add(Line(raw, price, raw))
                pending = null
                continue
            }
            pending = null
            val f = " " + w.joinToString(" ") + " "
            if (notItem.any { f.contains(" $it ") }) { skipped.add(Line(name, price, raw)); continue }
            out.add(Line(name, price, raw, q?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(1, 99) ?: 1))
        }
        return Read(out, date, total, count, skipped)
    }

    /**
     * Nom propre pour un nouveau produit (2.7.6) : sans poids, contenances ni codes de lot, sans virgules.
     * « ALUS ULTRA AILET, LONG+ X26,1P » → « Alus ultra ailet long » ; « 20 OEUFS FR.SOL,1.26KG » → « 20 oeufs fr.sol ».
     */
    fun niceName(s: String): String {
        val toks = s.replace(Regex("[,;()|]"), " ").split(Regex("\\s+")).filter { it.isNotBlank() }
        val kept = toks.filterIndexed { i, t ->
            val bare = t.trim('.', '+', '-', '*', '/', '\'')
            when {
                bare.isEmpty() -> false
                i == 0 && bare.all { it.isDigit() } -> true // « 20 OEUFS » : le nombre en tête reste
                bare.any { it.isDigit() } -> false // 750G, 1KG, X26, 1P, 6X1.5L, 125ML, T.1000…
                else -> true
            }
        }.map { it.trim('+', '-', '*', '.', '\'') }.filter { it.isNotEmpty() }
        val t = (kept.ifEmpty { toks }).joinToString(" ").lowercase().trim()
        return t.replaceFirstChar { it.uppercase() }
    }

    /** Note de prix ajoutée à la Description : « Prix au 11/12/2026 : 3,50 € » (2.7.8 : « … chez Leclerc : 3,50 € »). */
    fun priceNote(price: Double, date: String, store: String = ""): String {
        val cents = kotlin.math.round(price * 100).toLong()
        val at = if (store.isBlank()) "" else " chez ${store.trim()}"
        return "Prix au $date$at : ${cents / 100},${(cents % 100).toString().padStart(2, '0')} €"
    }

    /** Ressemblance (0 à 1) entre le nom d'un produit de la liste et un nom de ticket souvent abrégé. */
    fun score(itemName: String, ticketName: String): Double {
        val a = words(itemName).filter { it !in stop && it.length >= 2 }
        val b = words(ticketName).filter { it !in stop && it.length >= 2 }
        if (a.isEmpty() || b.isEmpty()) return 0.0
        fun match(x: String, y: String) = x == y || (minOf(x.length, y.length) >= 3 && (x.startsWith(y) || y.startsWith(x))) ||
            (x.length >= 4 && y.length >= 4 && (x.endsWith("s") && x.dropLast(1) == y || y.endsWith("s") && y.dropLast(1) == x))
        val hit = a.count { x -> b.any { y -> match(x, y) } }
        return hit.toDouble() / a.size
    }

    /** Lecture du ticket « propre » : surtout des lettres, peu de signes bizarres. */
    private fun clean(name: String): Boolean {
        val l = letters(name)
        // 2.7.6 : virgules, « + » et parenthèses sont courants sur les tickets : ce ne sont pas des signes de mauvaise lecture
        val odd = name.count { !it.isLetterOrDigit() && it !in " '-./%,+()" }
        return l >= 3 && l >= name.replace(" ", "").length * 0.5 && odd <= 1
    }

    /**
     * Rapproche chaque article lu d'un produit pris [cart] (le plus ressemblant, chacun une seule fois) ;
     * sinon propose un nouveau produit pris. Sûr : tous les mots du produit retrouvés, ou nouveau produit bien lu.
     */
    fun propose(read: Read, cart: List<Item>): List<Proposal> {
        val pairs = read.lines.indices.flatMap { i -> cart.map { x -> Triple(i, x, score(x.name, read.lines[i].name)) } }
            .filter { it.third >= 0.5 }.sortedByDescending { it.third }
        val byLine = mutableMapOf<Int, Pair<Item, Double>>()
        val used = mutableSetOf<String>()
        for ((i, x, sc) in pairs) if (i !in byLine && x.id !in used) { byLine[i] = x to sc; used += x.id }
        return read.lines.mapIndexed { i, l ->
            val m = byLine[i]
            if (m != null) Proposal(l, m.first.id, m.first.name, m.second >= 0.999)
            else {
                // 2.7.6 : nouveau produit sûr s'il est bien lu, sauf s'il ressemble à moitié à un produit pris resté sans ticket
                val half = cart.any { x -> x.id !in used && score(x.name, l.name) >= 0.3 }
                Proposal(l, null, niceName(l.name), clean(l.name) && !half)
            }
        }
    }

    // ---------- Correspondances (2.7.8) : ma liste ↔ le ticket, gardées avec le ticket (op « match ») ----------

    /**
     * Une ligne de l'écran Correspondances. Gauche : produit [item] de ma liste, nommé [left]. Droite : article [line]
     * du ticket, nommé [name] (corrigé). [pr] : probabilité (0-100) que ce soit le même produit. [on] : case cochée.
     * [keep] : côté dont le nom est gardé (2.7.11). [v] : validée (appliquée à la liste) ; [fresh] : produit créé par ce ticket ; [old] : nom de mon produit avant
     * validation (pour annuler) ; [applied] et [note] : nom et ligne de prix posés à la validation.
     */
    data class MRow(
        val item: String? = null, val left: String = "", val line: Line? = null, val name: String = "",
        val pr: Int = 0, val on: Boolean = false, val v: Boolean = false, val fresh: Boolean = false,
        val old: String = "", val applied: String = "", val note: String = "",
        /** 2.7.11 : nom gardé pour une paire, « L » (le mien) ou « T » (celui du ticket, par défaut). */
        val keep: String = "T",
    ) {
        /** Nom à donner au produit à la validation : le côté coché. */
        val kept get() = if (pair && keep == "L") left else name
        val pair get() = item != null && !fresh && line != null
        val leftOnly get() = item != null && !fresh && line == null
        val rightOnly get() = line != null && (item == null || fresh)
    }

    /** Correspondances d'un ticket : date et magasin de la ligne de prix, totaux lus, lignes, lignes écartées. */
    data class Match(
        val ticket: String, val date: String, val store: String, val total: Double?, val count: Int?,
        val rows: List<MRow>, val skipped: List<Line> = emptyList(),
    )

    /** Ordre d'affichage : paires de la plus probable à la moins probable, puis mes produits seuls, puis les articles seuls. */
    fun rank(r: MRow): Int = when {
        r.pair -> 1000 - r.pr
        r.leftOnly -> 2000
        else -> 3000
    }

    /**
     * Premières correspondances d'un ticket lu : chaque article est rapproché du produit pris le plus ressemblant
     * (chacun une seule fois, ressemblance d'au moins 1/3) ; les plus probables (≥ 80 %) cochées d'office ;
     * un article seul bien lu est coché (il sera ajouté aux produits pris) ; mes produits pris restés seuls suivent.
     */
    fun matchRows(read: Read, cart: List<Item>): List<MRow> {
        val pairs = read.lines.indices.flatMap { i -> cart.map { x -> Triple(i, x, score(x.name, read.lines[i].name)) } }
            .filter { it.third >= 0.33 }.sortedByDescending { it.third }
        val byLine = mutableMapOf<Int, Pair<Item, Double>>()
        val used = mutableSetOf<String>()
        for ((i, x, sc) in pairs) if (i !in byLine && x.id !in used) { byLine[i] = x to sc; used += x.id }
        val out = read.lines.mapIndexed { i, l ->
            val m = byLine[i]
            val nice = niceName(l.name).ifBlank { "Article" }
            if (m != null) {
                val pr = kotlin.math.round(m.second * 100).toInt().coerceIn(1, 100)
                MRow(item = m.first.id, left = m.first.name, line = l, name = nice, pr = pr, on = pr >= 80)
            } else MRow(line = l, name = nice, on = clean(l.name))
        }
        return out + cart.filter { it.id !in used }.map { MRow(item = it.id, left = it.name) }
    }

    /** Ancien nom remplacé par celui du ticket : n'est plus proposé à la saisie (2.7.8). */
    fun replacedNames(ms: Collection<Match>): Pair<Set<String>, Set<String>> {
        val gone = HashSet<String>(); val now = HashSet<String>()
        for (m in ms) for (r in m.rows) if (r.v && !r.fresh && r.old.isNotBlank() && r.applied.isNotBlank()) {
            val o = Categories.normalize(r.old); val a = Categories.normalize(r.applied)
            if (o != a) { gone += o; now += a }
        }
        return gone to now
    }

    private fun lineJson(l: Line) = JSONObject().put("n", l.name).put("p", l.price).put("raw", l.raw).put("q", l.qty)
    private fun lineOf(o: JSONObject) = Line(o.optString("n"), o.optDouble("p", 0.0), o.optString("raw"), o.optInt("q", 1))

    fun matchJson(m: Match): JSONObject {
        val rows = JSONArray()
        m.rows.forEach { r ->
            val o = JSONObject().put("l", r.left).put("n", r.name).put("pr", r.pr).put("on", r.on).put("v", r.v)
            if (r.item != null) o.put("it", r.item)
            if (r.line != null) o.put("ln", lineJson(r.line))
            if (r.fresh) o.put("f", true)
            if (r.old.isNotEmpty()) o.put("o", r.old)
            if (r.applied.isNotEmpty()) o.put("a", r.applied)
            if (r.note.isNotEmpty()) o.put("no", r.note)
            if (r.keep == "L") o.put("k", "L")
            rows.put(o)
        }
        val sk = JSONArray(); m.skipped.forEach { sk.put(lineJson(it)) }
        return JSONObject().put("d", m.date).put("s", m.store).put("rows", rows).put("sk", sk).apply {
            if (m.total != null) put("tot", m.total)
            if (m.count != null) put("cnt", m.count)
        }
    }

    fun matchOf(ticket: String, o: JSONObject): Match {
        val a = o.optJSONArray("rows") ?: JSONArray()
        val rows = List(a.length()) { k ->
            val r = a.getJSONObject(k)
            MRow(
                item = r.optString("it").ifEmpty { null }, left = r.optString("l"), line = r.optJSONObject("ln")?.let { lineOf(it) },
                name = r.optString("n"), pr = r.optInt("pr"), on = r.optBoolean("on"), v = r.optBoolean("v"), fresh = r.optBoolean("f"),
                old = r.optString("o"), applied = r.optString("a"), note = r.optString("no"),
                keep = if (r.optString("k") == "L") "L" else "T",
            )
        }
        val sk = o.optJSONArray("sk") ?: JSONArray()
        return Match(
            ticket, o.optString("d"), o.optString("s"),
            if (o.has("tot")) o.optDouble("tot", 0.0) else null, if (o.has("cnt")) o.optInt("cnt") else null,
            rows, List(sk.length()) { lineOf(sk.getJSONObject(it)) },
        )
    }
}
