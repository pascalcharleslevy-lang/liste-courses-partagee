package fr.pascal.listecourses.data

/** Morceau de texte lu sur une photo, avec sa place dans l'image (pixels). */
data class OcrBox(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int)

/**
 * Lecture d'un ticket de caisse (2.7.4) : le texte est reconnu sur le téléphone (ML Kit), puis ici, sans réseau,
 * remis en lignes, découpé en articles avec leur prix et rapproché des produits pris de la liste.
 * Même logique sur le PC : docs/pc/ui.js (receiptRows / receiptParse / receiptPropose).
 */
object Receipt {
    /** Un article lu : nom tel qu'écrit sur le ticket, prix payé (total de la ligne), ligne brute. */
    data class Line(val name: String, val price: Double, val raw: String)

    /** Articles lus et date du ticket (jj/mm/aaaa), si elle a pu être lue. */
    data class Read(val lines: List<Line>, val date: String?)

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
            if (" total " in all && " sous total " !in all && " s total " !in all) break
            val ws = all.trim().split(' ')
            if (ws.any { it.startsWith("tot") } && ws.any { "rtic" in it }) break // « Tots! 53 érticlgs » mal lu
            if (price <= 0.0) continue
            // ligne de quantité seule (« 2 x 1,25  2,50 ») sous l'article : c'est le prix de l'article du dessus
            if (letters(name) < 3) {
                val p = pending
                // 2.7.5 : « 4 K 3,97€ 15,88 » mal lu (sans « x ») sous un nom sans prix : c'est quand même son prix
                if (p != null) out.add(Line(p, price, "$p / $raw"))
                else if (q != null && out.isNotEmpty()) out[out.size - 1] = out.last().copy(price = price, raw = out.last().raw + " / " + raw)
                pending = null
                continue
            }
            pending = null
            val f = " " + w.joinToString(" ") + " "
            if (notItem.any { f.contains(" $it ") }) continue
            out.add(Line(name, price, raw))
        }
        return Read(out, date)
    }

    /** Nom propre pour un nouveau produit : « LAIT DEMI ECR » → « Lait demi ecr ». */
    fun niceName(s: String): String {
        val t = s.lowercase().replace(Regex("\\s{2,}"), " ").trim()
        return t.replaceFirstChar { it.uppercase() }
    }

    /** Note de prix ajoutée à la Description : « Prix au 11/12/2026 : 3,50 € ». */
    fun priceNote(price: Double, date: String): String {
        val cents = kotlin.math.round(price * 100).toLong()
        return "Prix au $date : ${cents / 100},${(cents % 100).toString().padStart(2, '0')} €"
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
        val odd = name.count { !it.isLetterOrDigit() && it != ' ' && it != '\'' && it != '-' && it != '.' && it != '/' && it != '%' }
        return l >= 4 && l >= name.length * 0.6 && odd <= 1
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
            else Proposal(l, null, niceName(l.name), clean(l.name))
        }
    }
}
