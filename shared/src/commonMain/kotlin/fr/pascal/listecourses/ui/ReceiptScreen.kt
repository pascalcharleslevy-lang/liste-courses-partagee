package fr.pascal.listecourses.ui

import androidx.compose.foundation.Image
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

/**
 * Bouton « Reconnaître les produits » de l'onglet Joindre des documents d'une Shopping list (2.7.4) :
 * choix de la photo ou du PDF du ticket (toujours, 2.7.5), lecture sur le téléphone, puis complète les produits pris.
 * Tout est sûr : appliqué directement. Sinon : page de confirmation, ligne par ligne, avec « Tout accepter ».
 */
/** Ticket lu à confirmer (2.7.6) : montré en vraie page de l'appli (retour anticipé dans App), plus en fenêtre plein écran. */
internal data class ReceiptReq(val listId: String, val read: Receipt.Read, val date: String, val ps: List<Receipt.Proposal>)
internal val ReceiptReview = mutableStateOf<ReceiptReq?>(null)

/** Euros à la française : 12,30 € (−0,50 € pour une remise). */
internal fun eur(d: Double): String {
    val c = kotlin.math.round(kotlin.math.abs(d) * 100).toLong()
    return (if (d < 0 && c > 0) "−" else "") + "${c / 100},${(c % 100).toString().padStart(2, '0')} €"
}

/** Écart entre les articles présentés et le total (ou le nombre d'articles) imprimé sur le ticket. */
private fun mismatch(r: Receipt.Read, lines: List<Receipt.Line>): Boolean {
    val sum = lines.sumOf { it.price }
    val n = lines.sumOf { it.qty }
    return (r.total != null && kotlin.math.abs(r.total - sum) >= 0.01) || (r.count != null && r.count != n)
}

@Composable
internal fun ReceiptButton(list: ListState, onMessage: (String) -> Unit) {
    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()
    // 2.7.5 (Pascal) : toujours le choix parmi les photos et les PDF joints à la liste
    val photos = list.tickets.filter { it.mime.startsWith("image") || isPdf(it) }.reversed()
    var picking by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    fun read(t: Ticket) {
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
            // 2.7.6 (choix de Pascal) : un article sans produit pris est ajouté, coché d'office ;
            // « à vérifier » seulement si la lecture est douteuse ou s'il ressemble à moitié à un produit pris
            val ps = Receipt.propose(r, cur.cart)
            if (ps.all { it.sure } && !mismatch(r, r.lines)) onMessage(summary(Repo.applyReceipt(list.id, ps, date)) + totalNote(r))
            else ReceiptReview.value = ReceiptReq(list.id, r, date, ps)
        }
    }
    LineButton(onClick = { picking = true }, enabled = photos.isNotEmpty() && !busy, modifier = Modifier.fillMaxWidth()) {
        if (busy) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)); Text("Lecture du ticket…") }
        else { Icon(Icons.Filled.DocumentScanner, null); Spacer(Modifier.width(6.dp)); Text("Reconnaître les produits") }
    }
    if (picking) PhotoPick(photos, onPick = { picking = false; read(it) }) { picking = false }
}

private fun totalNote(r: Receipt.Read): String =
    if (r.total == null) "" else " Total du ticket retrouvé : ${eur(r.total)}."

private fun summary(r: Pair<Int, Int>): String {
    val (done, added) = r
    val a = if (done > 0) "$done produit" + (if (done > 1) "s" else "") + " complété" + (if (done > 1) "s" else "") else ""
    val b = if (added > 0) "$added ajouté" + (if (added > 1) "s" else "") + " aux produits pris" else ""
    return "Ticket lu : " + listOf(a, b).filter { it.isNotEmpty() }.joinToString(", ").ifEmpty { "rien à changer" } + "."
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

/** Une ligne de la page de confirmation : ce qui sera fait si elle est cochée. */
private data class Choice(val p: Receipt.Proposal, val on: Boolean)

/**
 * Page « Ticket lu » (2.7.6 : vraie page, le bas reste au-dessus de la barre du téléphone) : une ligne par article lu,
 * les lignes sûres cochées, les autres « à vérifier » ; en tête, articles présentés et total du ticket ;
 * en cas d'écart, « Non pris en compte » : lignes avec prix écartées (ajoutables) et montant non retrouvé.
 */
@Composable
internal fun ReceiptPage(req: ReceiptReq, onClose: () -> Unit) {
    val (listId, r, date, ps) = req
    val rows = remember(req) { mutableStateListOf(*ps.map { Choice(it, it.sure) }.toTypedArray()) }
    val skipped = remember(req) { mutableStateListOf(*r.skipped.toTypedArray()) }
    var editing by remember { mutableStateOf<Int?>(null) }
    val lists by Repo.lists.collectAsState()
    val cart = lists.firstOrNull { it.id == listId }?.cart ?: emptyList()
    fun done(res: Pair<Int, Int>) { Repo.notice.value = summary(res); onClose() }
    val shown = rows.map { it.p.line }
    val sum = shown.sumOf { it.price }
    val n = shown.sumOf { it.qty }
    val gap = mismatch(r, shown)
    val lost = r.total?.let { it - sum - skipped.sumOf { s -> s.price } }
    Column(Modifier.fillMaxSize().background(Color(0xFFEEF1F8)).windowInsetsPadding(WindowInsets.systemBars).imePadding()) {
        // 2.7.5 (choix B) : croix à gauche, coche verte « Valider les lignes cochées » à droite
        Row(Modifier.fillMaxWidth().background(Color.White).padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            CloseX(onClose, label = "Annuler")
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text("Ticket lu", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Text("Prix au $date · ${rows.count { !it.p.sure }} à vérifier · ${rows.count { it.on }} cochées", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(14.dp))
            CheckButton({ done(Repo.applyReceipt(listId, rows.filter { it.on }.map { it.p }, date)) }, rows.any { it.on }, label = "Valider les lignes cochées")
        }
        // totaux : articles présentés / ticket
        Column(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 6.dp)) {
            Row { Text("Articles présentés", fontSize = 13.sp, modifier = Modifier.weight(1f)); Text("$n · ${eur(sum)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
            if (r.total != null || r.count != null) Row {
                Text("Ticket", fontSize = 13.sp, modifier = Modifier.weight(1f))
                Text(listOfNotNull(r.count?.let { "$it" }, r.total?.let { eur(it) }).joinToString(" · "), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (gap) Warn else Color(0xFF2F9E44))
            }
            else Text("Total du ticket non lu", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(color = Color(0xFFE1E5EE))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(rows) { i, c ->
                val x = c.p.itemId?.let { id -> cart.firstOrNull { it.id == id } }
                Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(Modifier.fillMaxWidth().padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(c.on, { rows[i] = c.copy(on = it) })
                        Column(Modifier.weight(1f).clickable { rows[i] = c.copy(on = !c.on) }.padding(vertical = 8.dp)) {
                            Text("${c.p.line.name}  ·  " + (if (c.p.line.qty > 1) "${c.p.line.qty} × " else "") + eur(c.p.line.price), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (x != null) "${x.name} · produit pris" else "Nouveau : ${c.p.name}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (!c.p.sure) Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, null, tint = Warn, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp))
                                Text("À vérifier", fontSize = 13.sp, color = Warn, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        IconButton(onClick = { editing = i }) { Icon(Icons.Filled.Edit, "Corriger", tint = CartBlue) }
                    }
                }
            }
            if (gap) {
                item { Text("Non pris en compte", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Warn, modifier = Modifier.padding(top = 8.dp)) }
                itemsIndexed(skipped) { j, l ->
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text(l.raw.ifBlank { l.name }, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(eur(l.price) + if (l.price < 0) " · remise" else "", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (l.price > 0) TextButton(onClick = {
                                skipped.removeAt(j)
                                val name = Receipt.niceName(l.name).ifBlank { "Article" }
                                rows.add(Choice(Receipt.Proposal(l, null, name, false), true))
                            }) { Text("Ajouter") }
                        }
                    }
                }
                if (lost != null && kotlin.math.abs(lost) >= 0.01) item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text("Montant non retrouvé sur le ticket", fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(eur(lost), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Warn)
                        }
                    }
                }
                if (r.count != null && r.count != n) item {
                    Text("Le ticket compte ${r.count} articles, ${n} sont présentés.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth().background(Color.White).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GradientButton(onClick = { done(Repo.applyReceipt(listId, rows.map { it.p }, date)) }, modifier = Modifier.weight(1f).height(RowBtn)) {
                Text("Tout accepter", color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
    editing?.let { i ->
        FixDialog(rows[i].p, cart, onOk = { p -> rows[i] = Choice(p, true); editing = null }) { editing = null }
    }
}

/** Corriger une ligne : à quel produit pris elle correspond, ou nom du nouveau produit. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FixDialog(p: Receipt.Proposal, cart: List<Item>, onOk: (Receipt.Proposal) -> Unit, onNo: () -> Unit) {
    var target by remember { mutableStateOf(p.itemId) }
    var name by remember { mutableStateOf(if (p.itemId == null) p.name else Receipt.niceName(p.line.name)) }
    AlertDialog(
        onDismissRequest = onNo,
        title = {
            DialogHead(p.line.name, onNo, {
                val x = cart.firstOrNull { it.id == target }
                onOk(p.copy(itemId = x?.id, name = x?.name ?: name.trim(), sure = true))
            }, target != null || name.isNotBlank())
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Produit pris correspondant", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cart.forEach { x -> FilterChip(selected = target == x.id, onClick = { target = x.id }, label = { Text(x.name) }) }
                    FilterChip(selected = target == null, onClick = { target = null }, label = { Text("Nouveau produit") })
                }
                if (target == null) OutlinedTextField(name, { name = cap(it) }, label = { Text("Nom du nouveau produit") }, singleLine = true, keyboardOptions = CapKb, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {},
    )
}
