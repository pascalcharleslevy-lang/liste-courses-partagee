package fr.pascal.listecourses.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.heightIn
import fr.pascal.listecourses.data.Stores
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.pascal.listecourses.data.Item
import fr.pascal.listecourses.data.ListState
import fr.pascal.listecourses.data.Receipt
import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.data.Ticket
import fr.pascal.listecourses.platform.IoDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Warn = Color(0xFFC2410C)
private val Ok = Color(0xFF2F9E44)

/**
 * Tickets de caisse (2.7.4, écran Correspondances 2.7.8) : « Reconnaître les produits » lit la photo ou le PDF
 * du ticket sur le téléphone, puis ouvre l'écran Correspondances : à gauche mon produit, à droite l'article
 * du ticket supposé correspondant, du plus probable au moins probable. Les correspondances restent avec le ticket :
 * « Rééditer les correspondances » les rouvre quand on veut, sans relire la photo.
 */
internal data class ReceiptReq(val listId: String, val match: Receipt.Match, val again: Boolean)
internal val ReceiptReview = mutableStateOf<ReceiptReq?>(null)

/** Euros à la française : 12,30 € (−0,50 € pour une remise). */
internal fun eur(d: Double): String {
    val c = kotlin.math.round(kotlin.math.abs(d) * 100).toLong()
    return (if (d < 0 && c > 0) "−" else "") + "${c / 100},${(c % 100).toString().padStart(2, '0')} €"
}

@Composable
internal fun ReceiptButton(list: ListState, onMessage: (String) -> Unit) {
    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()
    // 2.7.5 (Pascal) : toujours le choix parmi les photos et les PDF joints à la liste
    val photos = list.tickets.filter { it.mime.startsWith("image") || isPdf(it) }.reversed()
    val done = photos.filter { it.id in list.matches }
    var picking by remember { mutableStateOf(false) }
    var again by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    fun open(t: Ticket) {
        val m = list.matches[t.id] ?: return
        ReceiptReview.value = ReceiptReq(list.id, m, true)
    }
    fun read(t: Ticket) {
        // ticket déjà rapproché : on reprend ses correspondances (pas de nouvelle lecture)
        if (t.id in list.matches) { open(t); return }
        val path = Repo.ticketFile(t.id)?.path
        if (path == null) { onMessage("Ce document n’est pas encore arrivé sur ce téléphone."); return }
        busy = true
        scope.launch {
            val boxes = withContext(IoDispatcher) { platform.readText(path, isPdf(t)) }
            busy = false
            if (boxes == null) { onMessage("Lecture impossible sur cet appareil."); return@launch }
            val r = Receipt.parse(Receipt.rows(boxes))
            if (r.lines.isEmpty()) { onMessage(if (isPdf(t)) "Aucun article avec un prix n’a été lu dans ce document." else "Aucun article avec un prix n’a été lu. Reprenez le ticket en photo, de près, bien à plat et éclairé."); return@launch }
            val cur = Repo.lists.value.firstOrNull { it.id == list.id } ?: list
            val date = r.date ?: formatDate(t.at, "dd/MM/yyyy", utc = false)
            val store = cur.store.ifBlank { Stores.findIn(boxes.joinToString(" ") { it.text })?.name.orEmpty() }
            // produits déjà rapprochés d'un autre ticket : pas proposés ici
            val taken = cur.matches.values.flatMap { m -> m.rows.filter { it.v }.mapNotNull { it.item } }.toSet()
            val rows = Receipt.matchRows(r, cur.cart.filter { it.id !in taken })
            ReceiptReview.value = ReceiptReq(list.id, Receipt.Match(t.id, date, store, r.total, r.count, rows, r.skipped), false)
        }
    }
    LineButton(onClick = { again = false; picking = true }, enabled = photos.isNotEmpty() && !busy, modifier = Modifier.fillMaxWidth()) {
        if (busy) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text("Lecture du ticket…") }
        else { Icon(Icons.Filled.DocumentScanner, null); Spacer(Modifier.width(6.dp)); Text("Reconnaître les produits") }
    }
    if (done.isNotEmpty()) LineButton(onClick = { if (done.size == 1) open(done[0]) else { again = true; picking = true } }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Filled.Link, null); Spacer(Modifier.width(6.dp)); Text("Rééditer les correspondances")
    }
    if (picking) PhotoPick(if (again) done else photos, onPick = { picking = false; if (again) open(it) else read(it) }) { picking = false }
}

private fun summary(r: Triple<Int, Int, Int>): String {
    val (done, added, undone) = r
    fun pl(k: Int) = if (k > 1) "s" else ""
    val parts = listOfNotNull(
        "$done validée${pl(done)}".takeIf { done > 0 },
        "$added produit${pl(added)} ajouté${pl(added)}".takeIf { added > 0 },
        "$undone annulée${pl(undone)}".takeIf { undone > 0 },
    )
    return "Correspondances : " + parts.joinToString(", ").ifEmpty { "enregistrées" } + "."
}

internal fun isPdf(t: Ticket) = t.mime == "application/pdf" || t.fileName.endsWith(".pdf", ignoreCase = true)

/** Choix de la photo ou du PDF du ticket parmi ceux de la liste (le plus récent en premier). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotoPick(photos: List<Ticket>, onPick: (Ticket) -> Unit, onNo: () -> Unit) {
    val platform = LocalPlatform.current
    AlertDialog(
        onDismissRequest = onNo,
        title = { DialogHead("Quel ticket lire ?", onNo, null) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                photos.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        row.forEach { t ->
                            val thumb = remember(t.id) { if (isPdf(t)) null else platform.thumbnail(t) }
                            Column(Modifier.weight(1f)) {
                                Box(
                                    Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(Color(0xFFE4E9FA)).clickable { onPick(t) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (thumb != null) Image(thumb, "Photo du ${formatDate(t.at, "dd/MM", utc = false)}", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                    else if (isPdf(t)) Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Filled.Description, null, tint = CartBlue)
                                        Text("PDF", color = CartBlue, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
                                    }
                                    else Text("…", color = CartBlue)
                                }
                                Text(formatDate(t.at, "dd/MM HH:mm", utc = false), fontSize = 11.sp, maxLines = 1)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = {},
    )
}

/**
 * Écran « Correspondances » (2.7.8, maquette validée par Pascal) : 2 colonnes, Ma liste | Ticket, une case au milieu
 * (cochée = même produit) avec la probabilité ; lignes du plus probable au moins probable, puis mes produits seuls,
 * puis les articles seuls ; les déjà validées en vert en bas (décocher = annuler). Textes modifiables ; une case vide
 * se touche pour choisir un élément resté seul ; décocher une paire non validée la sépare en 2 lignes.
 * ✓ enregistre : le nom du ticket corrigé remplace le mien, prix + magasin + date dans la Description.
 */
@Composable
internal fun ReceiptPage(req: ReceiptReq, onClose: () -> Unit) {
    val m = req.match
    val rows = remember(req) { mutableStateListOf(*m.rows.toTypedArray()) }
    val skipped = remember(req) { mutableStateListOf(*m.skipped.toTypedArray()) }
    var picking by remember { mutableStateOf<Pair<Int, Boolean>?>(null) } // (ligne, true = choisir l'article du ticket)
    val sum = rows.filter { it.on && it.line != null }.sumOf { it.line!!.price }
    val eq = m.total != null && kotlin.math.abs(m.total - sum) < 0.005
    val order = rows.indices.sortedBy { Receipt.rank(rows[it]) }
    val todo = order.filter { !rows[it].v }
    val valid = order.filter { rows[it].v }
    /** 2.7.11 (choix B) : coche dans la case du nom gardé, [side] « L » ou « T » ; les 2 s'excluent ; décocher = pas le même produit. */
    fun toggle(i: Int, side: String) {
        val r = rows[i]
        val mine = r.on && (!r.pair || r.keep == side)
        when {
            !mine -> rows[i] = r.copy(on = true, keep = side)
            r.v -> rows[i] = r.copy(on = false)
            r.pair -> { // séparer la paire : mon produit seul, l'article du ticket seul (non coché)
                rows[i] = r.copy(line = null, name = "", pr = 0, on = false, keep = "T")
                rows.add(Receipt.MRow(line = r.line, name = r.name, on = false))
            }
            else -> rows[i] = r.copy(on = false)
        }
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFEEF1F8)).windowInsetsPadding(WindowInsets.systemBars).imePadding()) {
        Row(Modifier.fillMaxWidth().background(Color.White).padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            CloseX(onClose, label = "Annuler")
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("Correspondances", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text(listOf(m.store, m.date).filter { it.isNotBlank() }.joinToString(" · ") + (if (req.again) " · reprise" else ""), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
            Spacer(Modifier.width(14.dp))
            CheckButton({
                Repo.notice.value = summary(Repo.saveMatch(req.listId, m.copy(rows = rows.toList(), skipped = skipped.toList())))
                onClose()
            }, true, label = "Valider les lignes cochées")
        }
        Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row { Text("Cochées", fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(eur(sum), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (eq) Ok else Color.Unspecified) }
            if (m.total != null) Row {
                Text("Ticket" + (m.count?.let { " ($it articles)" } ?: ""), fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(eur(m.total), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (eq) Ok else Warn)
            }
            else Text("Total du ticket non lu", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = Color(0xFFE1E5EE))
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 2.dp)) {
            Text("Ma liste", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CartBlue, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(MidW))
            Text("Ticket", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CartBlue, modifier = Modifier.weight(1f))
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (todo.isNotEmpty()) item { Sec("À valider · du plus probable au moins probable", CartBlue) }
            items(todo, key = { "t$it" }) { i -> MatchLine(rows[i], { rows[i] = it }, { side -> toggle(i, side) }) { right -> picking = i to right } }
            if (valid.isNotEmpty()) {
                item { Sec("Déjà validées (${valid.size}) · décocher = annuler", Ok) }
                items(valid, key = { "v$it" }) { i -> MatchLine(rows[i], { rows[i] = it }, { side -> toggle(i, side) }) { right -> picking = i to right } }
            }
            if (skipped.isNotEmpty() && !eq) {
                item { Sec("Non pris en compte", Warn) }
                itemsIndexed(skipped) { j, l ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text(l.raw.ifBlank { l.name }, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(eur(l.price) + if (l.price < 0) " · remise" else "", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (l.price > 0) TextButton(onClick = {
                                skipped.removeAt(j)
                                rows.add(Receipt.MRow(line = l, name = Receipt.niceName(l.name).ifBlank { "Article" }, on = true))
                            }) { Text("Ajouter") }
                        }
                    }
                }
            }
        }
    }
    picking?.let { (i, right) ->
        // candidats : éléments restés seuls de l'autre côté (non validés)
        val cand = rows.indices.filter { j -> j != i && !rows[j].v && if (right) rows[j].rightOnly else rows[j].leftOnly }
        AlertDialog(
            onDismissRequest = { picking = null },
            title = { DialogHead(if (right) "Quel article du ticket ?" else "Quel produit de ma liste ?", { picking = null }, null) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (cand.isEmpty()) Text("Aucun élément resté seul.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    cand.forEach { j ->
                        val c = rows[j]
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.dp, Color(0xFFDDE2EC), RoundedCornerShape(10.dp)).clickable {
                            val a = rows[i]
                            rows[i] = if (right) a.copy(line = c.line, name = c.name, pr = 100, on = true) else a.copy(item = c.item, left = c.left, pr = 100, on = true)
                            rows.removeAt(j)
                            picking = null
                        }.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text(if (right) "${c.name}  ·  ${eur(c.line!!.price)}" else c.left, fontSize = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {},
        )
    }
}

private val MidW = 40.dp

@Composable
private fun Sec(text: String, color: Color) =
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color, modifier = Modifier.padding(start = 2.dp, top = 6.dp))

/** Une ligne : mon produit | case + probabilité | article du ticket. */
@Composable
private fun MatchLine(r: Receipt.MRow, onEdit: (Receipt.MRow) -> Unit, onToggle: (String) -> Unit, onPick: (right: Boolean) -> Unit) {
    val dim = !r.on && !r.leftOnly
    val keepL = r.pair && r.on && r.keep == "L"
    val keepT = r.on && r.line != null && !keepL
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).fillMaxSize()) {
            if (r.item != null && !r.fresh) Cell(r.v, dim, keep = keepL, lose = r.pair && r.on && !keepL) {
                Row(verticalAlignment = Alignment.Top) {
                    if (r.pair) { CheckBox(keepL, "Garder mon nom") { onToggle("L") }; Spacer(Modifier.width(6.dp)) }
                    Box(Modifier.weight(1f)) { EditText(r.left, r.pair && r.on && !keepL) { onEdit(r.copy(left = cap(it))) } }
                }
            } else if (r.fresh) Cell(r.v, dim) { Text("Nouveau produit", fontSize = 13.sp, color = Color(0xFF7A839A)) }
            else EmptyCell("Nouveau produit\n(choisir…)") { onPick(false) }
        }
        Column(Modifier.width(MidW), horizontalAlignment = Alignment.CenterHorizontally) {
            if (r.pair) {
                val c = when { r.pr >= 80 -> Ok; r.pr >= 50 -> Color(0xFFE8890C); else -> Color(0xFF9AA3B8) }
                Text("${r.pr} %", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, softWrap = false, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(c).padding(horizontal = 4.dp))
            }
        }
        Box(Modifier.weight(1f).fillMaxSize()) {
            val l = r.line
            if (l != null) Cell(r.v, dim, keep = keepT && r.pair, lose = keepL) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        EditText(r.name, keepL) { onEdit(r.copy(name = cap(it))) }
                        Text((if (l.qty > 1) "${l.qty} × " else "") + eur(l.price), fontSize = 13.sp, color = Color(0xFF5D6680))
                        Text(l.raw, fontSize = 11.sp, color = Color(0xFF8A92A6), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(6.dp))
                    CheckBox(keepT, if (r.pair) "Garder le nom du ticket" else "Ajouter") { onToggle("T") }
                }
            } else EmptyCell("Pas sur le ticket\n(choisir…)") { onPick(true) }
        }
    }
}

@Composable
private fun CheckBox(on: Boolean, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(26.dp).clip(RoundedCornerShape(7.dp))
            .then(if (on) Modifier.background(Brush.linearGradient(listOf(Color(0xFF3D63E0), Color(0xFF1E3AA8)))) else Modifier.background(Color.White).border(2.dp, Color(0xFFAEB6C8), RoundedCornerShape(7.dp)))
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { if (on) Icon(Icons.Filled.Check, label, tint = Color.White, modifier = Modifier.size(18.dp)) }
}

@Composable
private fun Cell(valid: Boolean, dim: Boolean, keep: Boolean = false, lose: Boolean = false, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().heightIn(min = 56.dp).clip(RoundedCornerShape(10.dp))
            .background(if (valid) Color(0xFFF1F7F2) else if (keep) Color(0xFFF4F7FF) else Color.White)
            .border(if (keep) 2.dp else 1.dp, if (keep) CartBlue else if (valid) Color(0xFFCFE6D4) else Color(0xFFDDE2EC), RoundedCornerShape(10.dp))
            .alpha(if (dim) 0.55f else 1f).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center,
    ) { content() }
}

@Composable
private fun EditText(value: String, grey: Boolean = false, onChange: (String) -> Unit) {
    BasicTextField(
        value, onChange, textStyle = TextStyle(fontSize = 16.sp, fontWeight = if (grey) FontWeight.Normal else FontWeight.SemiBold, color = if (grey) Color(0xFF8A92A6) else Color(0xFF1B1F2A)),
        keyboardOptions = CapKb, modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun EmptyCell(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxSize().heightIn(min = 56.dp).clip(RoundedCornerShape(10.dp))
            .border(BorderStroke(1.5.dp, Color(0xFFC3CADB)), RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(6.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 13.sp, color = Color(0xFF7A839A), textAlign = TextAlign.Center) }
}
