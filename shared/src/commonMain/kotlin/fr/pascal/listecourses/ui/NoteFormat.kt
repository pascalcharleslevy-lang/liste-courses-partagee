package fr.pascal.listecourses.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatClear
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions

/**
 * Mise en forme des notes (2.7.9, option A de Pascal) : Markdown léger rangé tel quel dans le texte de la note
 * (synchro inchangée ; les versions ≤ 2.7.8 voient les signes). Même logique que docs/pc/md.js (PC) : garder identiques.
 * **gras**  *italique*  __souligné__  ~~barré~~  ==surligné==  [texte](adresse) ;
 * en début de ligne : "# " titre, "- " puce, "1. " numéro, "- [ ] " / "- [x] " case à cocher.
 * À l'écran les signes restent dans le texte (positions inchangées) mais minuscules et transparents.
 */
internal object Md {
    private val INLINE = listOf("b" to "**", "u" to "__", "s" to "~~", "h" to "==", "i" to "*")
    private val MARK = INLINE.toMap()
    private val LINE = Regex("^(# |- \\[[ xX]\\] |[-*] |\\d{1,3}\\. )")
    private val LINK = Regex("\\[([^\\]\\n]+)\\]\\(([^)\\s]+)\\)")
    private val ITALIC = Regex("(^|[^*\\u0001])\\*(?=[^\\s*])([^*\\n]*?[^\\s*])\\*(?!\\*)")
    private val PAIRS = INLINE.filter { it.first != "i" }.associate { (k, m) ->
        val q = m.map { "\\" + it }.joinToString("")
        k to Regex("$q(?=\\S)(.*?\\S)$q")
    }

    data class Span(val k: String, val s: Int, val e: Int)
    data class Ln(val start: Int, val end: Int, val kind: String?, val len: Int)
    data class LinkAt(val s: Int, val e: Int, val url: String, val ms: Int, val me: Int)
    /** [empties] : paires vides (mise en forme en attente), cachées comme les signes mais sans passage. */
    data class Parsed(val spans: List<Span>, val marks: List<IntRange>, val lns: List<Ln>, val links: List<LinkAt>, val empties: List<IntRange> = emptyList())
    data class Edit(val t: String, val s: Int, val e: Int)

    /** Préfixe de ligne : genre (h, c, x, ul, ol) et longueur. */
    fun prefix(line: String): Pair<String, Int>? {
        val p = LINE.find(line)?.groupValues?.get(1) ?: return null
        val kind = when {
            p == "# " -> "h"
            p.startsWith("- [") -> if (p[3] == ' ') "c" else "x"
            p[0].isDigit() -> "ol"
            else -> "ul"
        }
        return kind to p.length
    }

    private fun lineRanges(t: String): List<IntRange> = buildList {
        var s = 0
        while (true) { val k = t.indexOf('\n', s); if (k < 0) { add(s until t.length); return@buildList }; add(s until k); s = k + 1 }
    }

    fun parse(t: String): Parsed {
        val spans = ArrayList<Span>(); val marks = ArrayList<IntRange>(); val lns = ArrayList<Ln>(); val links = ArrayList<LinkAt>(); val empties = ArrayList<IntRange>()
        for (r in lineRanges(t)) {
            val start = r.first; val end = r.last + 1
            val line = t.substring(start, end)
            val p = prefix(line)
            lns += Ln(start, end, p?.first, p?.second ?: 0)
            val off = start + (p?.second ?: 0)
            var m = line.substring(p?.second ?: 0)
            for (x in LINK.findAll(m).toList()) {
                val s = off + x.range.first; val e = off + x.range.last + 1; val te = s + 1 + x.groupValues[1].length
                spans += Span("a", s + 1, te); marks += s until s + 1; marks += te until e
                links += LinkAt(s + 1, te, x.groupValues[2], s, e)
                val i = x.range.first
                m = m.substring(0, i) + "\u0001" + x.groupValues[1] + "\u0001".repeat(e - te) + m.substring(x.range.last + 1)
            }
            for ((k, mk) in INLINE) {
                val n = mk.length
                var from = 0
                while (true) {
                    val x = (if (k == "i") ITALIC else PAIRS.getValue(k)).find(m, from) ?: break
                    val lead = if (k == "i") x.groupValues[1].length else 0
                    val inner = x.groupValues[if (k == "i") 2 else 1]
                    val st = x.range.first + lead
                    val s = off + st; val e = s + 2 * n + inner.length
                    spans += Span(k, s + n, e - n); marks += s until s + n; marks += e - n until e
                    m = m.substring(0, st) + "\u0001".repeat(n) + inner + "\u0001".repeat(n) + m.substring(st + 2 * n + inner.length)
                    from = st + 2 * n + inner.length
                    if (from > m.length) break
                }
            }
            // paires vides (mise en forme en attente, 2.7.10) : cachées aussi
            for ((_, mk) in INLINE) {
                val pair = mk + mk
                var i = m.indexOf(pair)
                while (i >= 0) {
                    if (!(mk == "*" && (m.getOrNull(i - 1) == '*' || m.getOrNull(i + 2) == '*'))) {
                        empties += (off + i) until (off + i + pair.length)
                        m = m.substring(0, i) + "\u0001".repeat(pair.length) + m.substring(i + pair.length)
                    }
                    i = m.indexOf(pair, i + pair.length)
                }
            }
        }
        return Parsed(spans, marks, lns, links, empties)
    }

    /** Texte sans les signes, pour les aperçus (puces et cases montrées). */
    fun plain(t: String): String {
        val p = parse(t)
        val hide = BooleanArray(t.length)
        (p.marks + p.empties).forEach { r -> for (i in r) hide[i] = true }
        return p.lns.joinToString("\n") { l ->
            buildString {
                var from = l.start
                if (l.kind != null) {
                    append(when (l.kind) { "h" -> ""; "ul" -> "• "; "c" -> "☐ "; "x" -> "☑ "; else -> t.substring(l.start, l.start + l.len) })
                    from = l.start + l.len
                }
                for (i in from until l.end) if (!hide[i]) append(t[i])
            }
        }
    }

    private fun isWord(c: Char?) = c != null && (c.isLetterOrDigit() || c == '\'' || c == '’' || c == '-')

    /** Gras, italique, souligné, barré, surligné : met ou retire. */
    fun toggleInline(t: String, s: Int, e: Int, k: String): Edit {
        val mk = MARK.getValue(k); val n = mk.length
        val sp = parse(t).spans.firstOrNull { it.k == k && it.s <= s && e <= it.e }
        if (sp != null && s == e) {
            if (s == sp.e) return Edit(t, sp.e + n, sp.e + n) // fin du passage : la suite n'est plus mise en forme
            if (s == sp.s) return Edit(t, sp.s - n, sp.s - n)
            // milieu : coupé en deux (italique : espace invisible entre « *a* » et « *b* », sinon « ** » serait lu comme du gras)
            val cut = if (k == "i") "*\u200B*" else mk + mk
            return Edit(t.substring(0, s) + cut + t.substring(s), s + n, s + n)
        }
        if (sp != null) {
            val t2 = t.substring(0, sp.s - n) + t.substring(sp.s, sp.e) + t.substring(sp.e + n)
            fun mp(o: Int) = when {
                o <= sp.s - n -> o; o <= sp.s -> sp.s - n; o <= sp.e -> o - n; o <= sp.e + n -> sp.e - n; else -> o - 2 * n
            }
            return Edit(t2, mp(s), mp(e))
        }
        if (s == e) { // curseur seul (2.7.10, comme Word) : agit sur ce qui sera tapé ensuite
            if (pend(t, s, mk)) return Edit(t.substring(0, s - n) + t.substring(s + n), s - n, s - n) // en attente : annulée
            return Edit(t.substring(0, s) + mk + mk + t.substring(s), s + n, s + n)
        }
        return wrap(t, s, e, mk)
    }

    private fun wrap(t: String, s: Int, e: Int, mk: String): Edit {
        val out = StringBuilder(); var last = 0; var first = -1; var end = -1
        for (l in parse(t).lns) {
            var a = maxOf(s, l.start + l.len); var b = minOf(e, l.end)
            while (a < b && t[a].isWhitespace()) a++
            while (b > a && t[b - 1].isWhitespace()) b--
            if (a >= b) continue
            out.append(t, last, a).append(mk)
            if (first < 0) first = out.length
            out.append(t, a, b); end = out.length; out.append(mk); last = b
        }
        if (first < 0) return Edit(t, s, e)
        out.append(t, last, t.length)
        return Edit(out.toString(), first, end)
    }

    private val PRE = mapOf("h" to "# ", "ul" to "- ", "c" to "- [ ] ", "ol" to "1. ")

    /** Titre, puces, numéros, cases à cocher : sur toutes les lignes de la sélection. */
    fun toggleLine(t: String, s: Int, e: Int, kind: String): Edit {
        val p = parse(t)
        val touched = p.lns.filter { it.end >= s && it.start <= e }.ifEmpty { listOf(p.lns.last()) }
        fun same(k: String?) = k == kind || (kind == "c" && k == "x")
        val off = touched.all { same(it.kind) }
        val out = StringBuilder(); var last = 0; var num = 1
        data class D(val at: Int, val old: Int, val d: Int, val nl: Int)
        val ds = ArrayList<D>()
        for (l in touched) {
            val np = if (off) "" else if (kind == "ol") "${num++}. " else PRE.getValue(kind)
            out.append(t, last, l.start).append(np); last = l.start + l.len
            ds += D(l.start, l.len, np.length - l.len, np.length)
        }
        out.append(t, last, t.length)
        fun mp(o: Int): Int { var r = o; for (d in ds) { if (o >= d.at + d.old) r += d.d else if (o >= d.at) r = r - (o - d.at) + d.nl }; return r }
        return Edit(out.toString(), mp(s), mp(e))
    }

    /** Effacer la mise en forme : signes des passages touchés et préfixes des lignes touchées. */
    fun clear(t: String, s: Int, e: Int): Edit {
        val p = parse(t)
        val kill = BooleanArray(t.length + 1)
        p.spans.forEachIndexed { i, x -> if (x.s <= maxOf(e, s) && x.e >= s) { for (r in listOf(p.marks[2 * i], p.marks[2 * i + 1])) for (j in r) kill[j] = true } }
        for (l in p.lns) if (l.kind != null && l.end >= s && l.start <= e) for (j in l.start until l.start + l.len) kill[j] = true
        fun mp(o: Int): Int { var r = o; for (j in 0 until o) if (kill[j]) r--; return r }
        val out = buildString { for (j in t.indices) if (!kill[j]) append(t[j]) }
        return Edit(out, mp(s), mp(e))
    }

    fun linkAt(t: String, s: Int, e: Int) = parse(t).links.firstOrNull { it.ms <= s && e <= it.me }

    /** Met, change (url) ou retire (url vide) un lien. */
    fun setLink(t: String, s: Int, e: Int, text: String, url: String): Edit {
        val l = linkAt(t, s, e)
        if (l != null) {
            val label = text.ifEmpty { t.substring(l.s, l.e) }
            val rep = if (url.isNotEmpty()) "[$label]($url)" else label
            return Edit(t.substring(0, l.ms) + rep + t.substring(l.me), l.ms + rep.length, l.ms + rep.length)
        }
        if (url.isEmpty()) return Edit(t, s, e)
        val label = text.ifEmpty { t.substring(s, e) }.ifEmpty { url }.replace('\n', ' ')
        val rep = "[$label]($url)"
        return Edit(t.substring(0, s) + rep + t.substring(e), s + rep.length, s + rep.length)
    }

    /** Entrée dans une liste : la ligne suivante reprend puce / numéro / case vide ; sur un élément vide, la liste s'arrête. */
    fun enter(t: String, s: Int, e: Int): Edit {
        val l = parse(t).lns.firstOrNull { it.start <= s && s <= it.end }
        fun ins(x: String, c: Int) = Edit(t.substring(0, s) + x + t.substring(e), s + c, s + c)
        if (l?.kind == null || l.kind == "h" || s < l.start + l.len) return ins("\n", 1)
        if (l.end == l.start + l.len && s == l.end) return Edit(t.substring(0, l.start) + t.substring(l.end), l.start, l.start)
        val np = when (l.kind) {
            "ol" -> "${(t.substring(l.start).takeWhile { it.isDigit() }.toIntOrNull() ?: 0) + 1}. "
            "ul" -> t.substring(l.start, l.start + 2)
            else -> "- [ ] "
        }
        return ins("\n" + np, 1 + np.length)
    }

    /** Curseur posé sur une case (avant le texte) : la coche ou la décoche (et la range comme Google Keep) ; null sinon. */
    fun tapCheck(t: String, s: Int): Edit? {
        val l = parse(t).lns.firstOrNull { it.start <= s && s <= it.end } ?: return null
        if ((l.kind != "c" && l.kind != "x") || s >= l.start + l.len) return null
        val (t2, at) = toggleCheck(t, l.start) ?: return null
        return Edit(t2, at + 6, at + 6)
    }

    /**
     * Coche ou décoche la case de la ligne qui commence en [ls]. Comme Google Keep (2.7.10, Pascal) : une case cochée
     * descend sous les cases non cochées de sa liste, une case décochée remonte à la fin des non cochées.
     * Rend le texte et le début de la ligne à sa nouvelle place.
     */
    fun toggleCheck(t: String, ls: Int): Pair<String, Int>? {
        val p = parse(t); val i = p.lns.indexOfFirst { it.start == ls }
        val l = p.lns.getOrNull(i) ?: return null
        if (l.kind != "c" && l.kind != "x") return null
        fun ck(x: Ln?) = x != null && (x.kind == "c" || x.kind == "x")
        var a = i; var b = i
        while (ck(p.lns.getOrNull(a - 1))) a--
        while (ck(p.lns.getOrNull(b + 1))) b++
        fun txt(x: Ln) = t.substring(x.start, x.end)
        val me = (if (l.kind == "c") "- [x] " else "- [ ] ") + t.substring(l.start + 6, l.end)
        val others = (a..b).filter { it != i }.map { p.lns[it] }
        val open = others.filter { it.kind == "c" }.map(::txt); val done = others.filter { it.kind == "x" }.map(::txt)
        val start = p.lns[a].start; val end = p.lns[b].end
        val at = start + open.sumOf { it.length + 1 }
        return (t.substring(0, start) + (open + me + done).joinToString("\n") + t.substring(end)) to at
    }

    /** Paire vide « mk|mk » autour du curseur : mise en forme en attente. */
    private fun pend(t: String, s: Int, mk: String): Boolean {
        val n = mk.length
        if (s - n < 0 || s + n > t.length || t.substring(s - n, s) != mk || t.substring(s, s + n) != mk) return false
        return mk != "*" || (t.getOrNull(s - 2) != '*' && t.getOrNull(s + 1) != '*')
    }

    /** Retire les paires vides (« **** », « ** »…) qui ne sont pas autour du curseur. */
    fun tidy(t0: String, s0: Int, e0: Int): Edit {
        var t = t0; var s = s0; var e = e0
        var again = true
        while (again) {
            again = false
            val p = parse(t); val marked = BooleanArray(t.length + 1)
            p.marks.forEach { r -> for (i in r) marked[i] = true }
            loop@ for ((_, mk) in INLINE) {
                val pair = mk + mk
                var i = t.indexOf(pair)
                while (i >= 0) {
                    val skip = (mk == "*" && (t.getOrNull(i - 1) == '*' || t.getOrNull(i + 2) == '*')) ||
                        (i until i + pair.length).any { marked[it] } || (s == e && s == i + mk.length)
                    if (!skip) {
                        t = t.removeRange(i, i + pair.length)
                        val ii = i
                        fun mp(o: Int) = if (o <= ii) o else if (o >= ii + pair.length) o - pair.length else ii
                        s = mp(s); e = mp(e); again = true; break@loop
                    }
                    i = t.indexOf(pair, i + 1)
                }
            }
        }
        return Edit(t, s, e)
    }

    /** Listes numérotées : 1, 2, 3… à la suite (le premier numéro d'une liste est gardé). */
    fun renumber(t: String, s: Int, e: Int): Edit {
        val p = parse(t); val out = StringBuilder(); var last = 0; var inList = false; var num = 0
        data class D(val at: Int, val old: Int, val d: Int, val nl: Int)
        val ds = ArrayList<D>()
        for (l in p.lns) {
            if (l.kind != "ol") { inList = false; continue }
            val cur = t.substring(l.start).takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            num = if (inList) num + 1 else cur; inList = true
            if (num == cur) continue
            val np = "$num. "
            out.append(t, last, l.start).append(np); last = l.start + l.len
            ds += D(l.start, l.len, np.length - l.len, np.length)
        }
        if (ds.isEmpty()) return Edit(t, s, e)
        out.append(t, last, t.length)
        fun mp(o: Int): Int { var r = o; for (d in ds) { if (o >= d.at + d.old) r += d.d else if (o >= d.at) r = r - (o - d.at) + d.nl }; return r }
        return Edit(out.toString(), mp(s), mp(e))
    }

    /** Après chaque changement : paires vides retirées, numéros refaits. */
    fun fix(t: String, s: Int, e: Int): Edit { val a = tidy(t, s, e); return renumber(a.t, a.s, a.e) }

    /** Retour arrière juste après une puce, un numéro, une case ou « # » : retire tout le préfixe. */
    fun backspace(t: String, s: Int): Edit? {
        val l = parse(t).lns.firstOrNull { it.start <= s && s <= it.end } ?: return null
        if (l.kind == null || s != l.start + l.len) return null
        return Edit(t.substring(0, l.start) + t.substring(l.start + l.len), l.start, l.start)
    }

    /** Caractères cachés (signes, préfixes sauf la case) : le curseur les saute. */
    fun hidden(t: String): BooleanArray {
        val p = parse(t); val h = BooleanArray(t.length)
        (p.marks + p.empties).forEach { r -> for (i in r) h[i] = true }
        for (l in p.lns) when (l.kind) {
            "h" -> { h[l.start] = true; h[l.start + 1] = true }
            "c", "x" -> { h[l.start] = true; h[l.start + 1] = true; h[l.start + 3] = true; h[l.start + 4] = true }
        }
        return h
    }

    /** Un pas du curseur (dir = 1 ou -1) d'un caractère visible, en sautant les caractères cachés. */
    fun step(t: String, s: Int, dir: Int): Int {
        val h = hidden(t); var p = s
        if (dir > 0) { while (p < t.length && h[p]) p++; if (p < t.length) p++ }
        else { while (p > 0 && h[p - 1]) p--; if (p > 0) p-- }
        return p
    }

    /** Boutons allumés : types actifs au curseur / sur la sélection. */
    fun active(t: String, s: Int, e: Int): Set<String> = buildSet {
        val p = parse(t)
        for (x in p.spans) if (x.s <= s && e <= x.e) add(if (x.k == "h") "hl" else x.k)
        if (s == e) for ((k, mk) in INLINE) if (pend(t, s, mk)) add(if (k == "h") "hl" else k)
        val l = p.lns.firstOrNull { it.start <= s && s <= it.end }
        when (l?.kind) { null -> {}; "x" -> add("c"); "h" -> add("title"); else -> add(l.kind) }
    }

    // ---------------------------------------------------------------- affichage

    private val Hidden = SpanStyle(fontSize = 1.sp, color = Color.Transparent, letterSpacing = 0.sp)
    private val Hl = Color(0xFFFFE58A)

    /**
     * Même texte, même longueur (positions inchangées) : signes cachés, styles posés, puces et cases dessinées.
     * Garde les styles déjà présents dans [src] (mots cherchés surlignés).
     */
    fun render(src: AnnotatedString, ink: Color = Color(0xFF1B1F2A)): AnnotatedString {
        val t = src.text
        if (t.isEmpty()) return src
        val p = parse(t)
        val chars = t.toCharArray()
        val styles = ArrayList<AnnotatedString.Range<SpanStyle>>(src.spanStyles)
        fun add(st: SpanStyle, s: Int, e: Int) { if (s < e) styles += AnnotatedString.Range(st, s, e) }
        for (l in p.lns) {
            when (l.kind) {
                "h" -> { add(Hidden, l.start, l.start + 2); add(SpanStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ink), l.start + 2, l.end) }
                "ul" -> { chars[l.start] = '•'; add(SpanStyle(color = CartBlue, fontWeight = FontWeight.Bold), l.start, l.start + 1) }
                "ol" -> add(SpanStyle(color = CartBlue, fontWeight = FontWeight.SemiBold), l.start, l.start + l.len)
                "c", "x" -> {
                    add(Hidden, l.start, l.start + 2); chars[l.start + 2] = if (l.kind == "c") '☐' else '☑'
                    add(SpanStyle(color = CartBlue, fontSize = 19.sp), l.start + 2, l.start + 3); add(Hidden, l.start + 3, l.start + 5)
                    if (l.kind == "x") add(SpanStyle(color = Color(0xFF8A92A8), textDecoration = TextDecoration.LineThrough), l.start + 6, l.end)
                }
            }
        }
        for (x in p.spans) add(
            when (x.k) {
                "b" -> SpanStyle(fontWeight = FontWeight.Bold)
                "i" -> SpanStyle(fontStyle = FontStyle.Italic)
                "u" -> SpanStyle(textDecoration = TextDecoration.Underline)
                "s" -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                "h" -> SpanStyle(background = Hl)
                else -> SpanStyle(color = CartBlue, textDecoration = TextDecoration.Underline)
            }, x.s, x.e,
        )
        for (r in p.marks + p.empties) add(Hidden, r.first, r.last + 1)
        return AnnotatedString(chars.concatToString(), styles, src.paragraphStyles)
    }
}

/** Applique une modification de la barre au champ. */
private fun TextFieldValue.with(ed: Md.Edit) = Md.renumber(ed.t, ed.s, ed.e).let { TextFieldValue(it.t, TextRange(it.s, it.e)) }

/**
 * Nouvelle valeur tapée dans le texte d'une note : Entrée continue les listes, une touche sur une case la coche.
 * [cap] : majuscule en début de texte (comme partout ailleurs).
 */
internal fun noteInput(old: TextFieldValue, new: TextFieldValue, cap: (String) -> String): TextFieldValue {
    val o = old.text; val n = new.text
    fun done(ed: Md.Edit): TextFieldValue { val f = Md.fix(cap(ed.t), ed.s, ed.e); return TextFieldValue(f.t, TextRange(f.s, f.e)) }
    // une seule fin de ligne tapée : la liste continue
    if (n.length == o.length + 1 && new.selection.collapsed) {
        val at = new.selection.start - 1
        if (at >= 0 && n[at] == '\n' && n.removeRange(at, at + 1) == o) return done(Md.enter(o, at, at))
    }
    // retour arrière juste après une puce, une case… : tout le préfixe part (2.7.10)
    if (n.length == o.length - 1 && new.selection.collapsed && old.selection.collapsed) {
        val at = new.selection.start
        if (at == old.selection.start - 1 && o.removeRange(at, at + 1) == n) Md.backspace(o, old.selection.start)?.let { return done(it) }
    }
    if (n == o && new.selection != old.selection) {
        // curseur posé sur une case : la coche ou la décoche
        if (new.selection.collapsed) Md.tapCheck(n, new.selection.start)?.let { return done(it) }
        // un pas à gauche ou à droite (flèches, glisser sur la barre d'espace) : les signes cachés sont sautés
        if (new.selection.collapsed && old.selection.collapsed) {
            val d = new.selection.start - old.selection.start
            if (d == 1 || d == -1) {
                val p = Md.step(n, old.selection.start, d)
                val f = Md.tidy(n, p, p)
                return TextFieldValue(f.t, TextRange(f.s, f.e))
            }
        }
        val f = Md.tidy(n, new.selection.min, new.selection.max)
        return if (f.t == n) new else TextFieldValue(f.t, TextRange(f.s, f.e))
    }
    if (n == o) return new
    // texte tapé : on garde la composition du clavier, seuls les numéros sont refaits
    val r = Md.renumber(cap(n), new.selection.min, new.selection.max)
    return if (r.t == n) new else TextFieldValue(r.t, TextRange(r.s, r.e))
}

/** Barre de mise en forme (option A) : une ligne fine au-dessus du clavier, qui défile au doigt. */
@Composable
internal fun NoteFormatBar(value: TextFieldValue, visible: Boolean = true, onValue: (TextFieldValue) -> Unit) {
    val s = value.selection.min; val e = value.selection.max
    val on = remember(value.text, s, e) { Md.active(value.text, s, e) }
    var link by remember { mutableStateOf<Pair<String, String>?>(null) } // texte, adresse
    val uri = LocalUriHandler.current
    fun inline(k: String) = onValue(value.with(Md.toggleInline(value.text, s, e, k)))
    fun line(k: String) = onValue(value.with(Md.toggleLine(value.text, s, e, k)))
    // cachée avec le clavier, mais la fenêtre Lien (qui ferme le clavier) reste ouverte
    if (visible) Column {
        HorizontalDivider(color = Color(0xFFE1E5EE))
        Row(
            Modifier.fillMaxWidth().height(40.dp).background(Color.White).horizontalScroll(rememberScrollState()).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            FmtBtn(Icons.Filled.FormatBold, "Gras", "b" in on) { inline("b") }
            FmtBtn(Icons.Filled.FormatItalic, "Italique", "i" in on) { inline("i") }
            FmtBtn(Icons.Filled.FormatUnderlined, "Souligné", "u" in on) { inline("u") }
            FmtBtn(Icons.Filled.FormatStrikethrough, "Barré", "s" in on) { inline("s") }
            FmtSep()
            FmtBtn(Icons.Filled.CheckBox, "Liste à cocher", "c" in on) { line("c") }
            FmtBtn(Icons.Filled.FormatListBulleted, "Liste à puces", "ul" in on) { line("ul") }
            FmtBtn(Icons.Filled.FormatListNumbered, "Liste numérotée", "ol" in on) { line("ol") }
            FmtBtn(Icons.Filled.Title, "Titre", "title" in on) { line("h") }
            FmtSep()
            FmtBtn(Icons.Filled.Highlight, "Surligner", "hl" in on) { inline("h") }
            FmtBtn(Icons.Filled.Link, "Lien", "a" in on) {
                val l = Md.linkAt(value.text, s, e)
                link = if (l != null) value.text.substring(l.s, l.e) to l.url else value.text.substring(s, e) to ""
            }
            FmtBtn(Icons.Filled.FormatClear, "Effacer la mise en forme", false) { onValue(value.with(Md.clear(value.text, s, e))) }
        }
    }
    link?.let { (txt0, url0) ->
        val existing = url0.isNotEmpty()
        var txt by remember { mutableStateOf(txt0) }
        var url by remember { mutableStateOf(url0) }
        fun fix(u: String) = u.trim().let { if (it.isEmpty() || "://" in it || it.startsWith("mailto:") || it.startsWith("tel:")) it else "https://$it" }
        AlertDialog(
            onDismissRequest = { link = null },
            title = { DialogHead("Lien", { link = null }, { onValue(value.with(Md.setLink(value.text, s, e, txt.trim(), fix(url)))); link = null }, url.isNotBlank()) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(txt, { txt = it.replace("\n", " ") }, label = { Text("Texte") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        url, { url = it.trim() }, label = { Text("Adresse") }, singleLine = true, placeholder = { Text("www.exemple.fr") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.fillMaxWidth(),
                    )
                    if (existing) Row {
                        TextButton(onClick = { runCatching { uri.openUri(fix(url)) } }) { Text("Ouvrir") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { onValue(value.with(Md.setLink(value.text, s, e, "", ""))); link = null }) { Text("Retirer le lien", color = Color(0xFFB42318)) }
                    }
                }
            },
            confirmButton = {},
        )
    }
}

@Composable
private fun FmtBtn(icon: ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(width = 32.dp, height = 34.dp).clip(RoundedCornerShape(8.dp)).background(if (on) Color(0xFFE4E9FA) else Color.Transparent)
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = CartBlue, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun FmtSep() {
    Box(Modifier.padding(horizontal = 3.dp).width(1.dp).height(22.dp).background(Color(0xFFD5DAE5)))
}
