@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package fr.pascal.listecourses.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.pascal.listecourses.data.Conflict
import fr.pascal.listecourses.data.Item
import fr.pascal.listecourses.data.ListState
import fr.pascal.listecourses.data.QtyUnit
import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.data.Status
import fr.pascal.listecourses.data.formatQty
import fr.pascal.listecourses.sync.Sync
import fr.pascal.listecourses.sync.SyncHub
import fr.pascal.listecourses.data.Product
import fr.pascal.listecourses.data.ProductLookup
import fr.pascal.listecourses.data.Ticket
import fr.pascal.listecourses.data.UpdateCheck
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow

/** Texte d'invitation reçu par « Partager » depuis WhatsApp. */
object Incoming {
    val text = MutableStateFlow<String?>(null)
}

private val CartGreen = Color(0xFF2E6B3A)
private val LaterOrange = Color(0xFFA4510B)
private val LaterBg = Color(0xFFFDF1E4)
private val AskBlue = Color(0xFF1F5FA8)
private val WarnBg = Color(0xFFFFF4D6)
private val WarnInk = Color(0xFF8A5A00)

private enum class Tab(val key: String, val label: String, val title: String, val icon: ImageVector) {
    LISTS("lists", "Listes", "Choisir ou créer une liste", Icons.Filled.Folder),
    FILL("fill", "Compléter", "Compléter la liste", Icons.Filled.AddCircle),
    SHARE("share", "Partager", "Partager la liste", Icons.Filled.PersonAdd),
    SHOP("shop", "Courses", "On fait les courses", Icons.Filled.CheckCircle),
    LATER("later", "Reportés", "Produits reportés", Icons.Filled.Schedule),
    CART("cart", "Caddie", "Dans le caddie", Icons.Filled.ShoppingCart),
    TICKET("ticket", "Ticket", "Ticket de caisse", Icons.Filled.Receipt),
}

@Composable
fun App() {
    val name by Repo.name.collectAsState()
    if (name.isBlank()) {
        NameScreen()
        return
    }
    val lists by Repo.lists.collectAsState()
    val conflicts by Repo.conflicts.collectAsState()
    val peers by SyncHub.connected.collectAsState()
    val notice by Repo.notice.collectAsState()
    val incoming by Incoming.text.collectAsState()

    var currentId by rememberSaveable { mutableStateOf<String?>(null) }
    var tabKey by rememberSaveable { mutableStateOf(Tab.LISTS.key) }
    var chatOpen by rememberSaveable { mutableStateOf(false) }
    var chatItem by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val list = lists.firstOrNull { it.id == currentId }
    val tab = Tab.entries.first { it.key == tabKey }
    fun open(id: String) { currentId = id; tabKey = Tab.FILL.key; chatOpen = false }

    LaunchedEffect(list == null, currentId) {
        if (currentId != null && list == null) { currentId = null; tabKey = Tab.LISTS.key }
    }
    val update by UpdateCheck.newVersion.collectAsState()
    LaunchedEffect(Unit) { UpdateCheck.check() }
    LaunchedEffect(notice) {
        notice?.let { snackbar.showSnackbar(it); Repo.notice.value = null }
    }
    LaunchedEffect(incoming) {
        val t = incoming ?: return@LaunchedEffect
        Incoming.text.value = null
        val id = Repo.joinFromText(t)
        if (id != null) {
            Sync.listsChanged()
            open(id)
            snackbar.showSnackbar("Vous avez rejoint la liste. Son contenu arrive dès qu’un participant est à proximité.")
        } else snackbar.showSnackbar("Ce message ne contient pas d’invitation.")
    }

    if (chatOpen && list != null) {
        ChatScreen(list, chatItem, onClose = { chatOpen = false; chatItem = null })
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tab.title, fontWeight = FontWeight.Bold)
                        val sub = (list?.let { Repo.displayName(it) } ?: "Aucune liste choisie") + " · " +
                            if (peers.isEmpty()) "en attente des autres" else "relié à " + peers.joinToString(", ") { it.name + " (" + it.via + ")" }
                        Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    if (list != null) IconButton(onClick = { chatItem = null; chatOpen = true }) {
                        BadgedBox(badge = { if (list.questions.isNotEmpty()) Badge { Text("${list.questions.size}") } }) {
                            Icon(Icons.Filled.QuestionAnswer, "Questions à tous", tint = AskBlue)
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    val enabled = t == Tab.LISTS || list != null
                    val count = when (t) {
                        Tab.SHOP -> list?.todo?.size
                        Tab.LATER -> list?.later?.size
                        Tab.CART -> list?.cart?.size
                        else -> null
                    }
                    NavigationBarItem(
                        selected = t == tab,
                        enabled = enabled,
                        onClick = { tabKey = t.key },
                        icon = {
                            BadgedBox(badge = { if ((count ?: 0) > 0) Badge { Text("$count") } }) { Icon(t.icon, null) }
                        },
                        label = { Text(t.label, fontSize = 9.sp, maxLines = 1) },
                        alwaysShowLabel = true,
                    )
                }
            }
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding()) {
            update?.let { v ->
                val ctx = LocalContext.current
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF1FA)),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp).fillMaxWidth(),
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Nouvelle version $v disponible", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Button(onClick = {
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdateCheck.downloadUrl))) }
                        }) { Text("Télécharger") }
                    }
                }
            }
            val listConflicts = conflicts.filter { it.listId == list?.id }
            if (list != null && tab in setOf(Tab.FILL, Tab.SHOP, Tab.LATER, Tab.CART) && listConflicts.isNotEmpty()) {
                ConflictBox(listConflicts) { Repo.dismissConflicts(list.id) }
            }
            val ask: (Item) -> kotlin.Unit = { chatItem = it.id; chatOpen = true }
            if (tab == Tab.LISTS || list == null) ListsScreen(lists, list, onOpen = { open(it) })
            else when (tab) {
                Tab.FILL -> FillScreen(list, listConflicts, ask) { tabKey = Tab.SHARE.key }
                Tab.SHARE -> ShareScreen(list)
                Tab.SHOP -> ShopScreen(list, listConflicts, ask) { tabKey = Tab.CART.key }
                Tab.LATER -> SubList(list, list.later, Status.LATER, listConflicts, ask)
                Tab.CART -> SubList(list, list.cart, Status.CART, listConflicts, ask)
                else -> TicketScreen(list)
            }
        }
    }
}

// ---------------------------------------------------------------- Prénom

@Composable
private fun NameScreen() {
    var n by remember { mutableStateOf("") }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Spacer(Modifier.height(40.dp))
            Box(Modifier.size(120.dp).background(Color(0xFF2E6B3A), CircleShape), contentAlignment = Alignment.Center) {
                Image(androidx.compose.ui.res.painterResource(fr.pascal.listecourses.R.drawable.ic_launcher_foreground), "Logo", modifier = Modifier.size(120.dp))
            }
            Text("Un caddie pour deux", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text("La liste de courses partagée en temps réel, sans serveur.")
            Text("Votre prénom sera affiché aux autres participants (« pris par … »).")
            OutlinedTextField(n, { n = it }, label = { Text("Votre prénom") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Button(onClick = { Repo.setName(n) }, enabled = n.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Continuer") }
        }
    }
}

// ---------------------------------------------------------------- 1 Listes

@Composable
private fun ListsScreen(lists: List<ListState>, current: ListState?, onOpen: (String) -> kotlin.Unit) {
    val ctx = LocalContext.current
    var panel by rememberSaveable { mutableStateOf<String?>(null) }
    var newName by rememberSaveable { mutableStateOf("") }
    var reuseFrom by rememberSaveable { mutableStateOf<String?>(null) }
    var onlyLater by rememberSaveable { mutableStateOf(false) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var renameText by rememberSaveable { mutableStateOf("") }
    var pasteError by remember { mutableStateOf(false) }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (current != null) item {
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Liste choisie", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (renaming) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(renameText, { renameText = it }, singleLine = true, modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                if (renameText.isNotBlank()) Repo.rename(current.id, renameText.trim())
                                renaming = false
                            }) { Text("OK") }
                        }
                    } else Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Repo.displayName(current), fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { renameText = current.name; renaming = true }) { Text("Renommer") }
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { panel = if (panel == "create") null else "create" }, modifier = Modifier.weight(1f)) { Text("Créer une liste") }
                OutlinedButton(onClick = { panel = if (panel == "reuse") null else "reuse" }, modifier = Modifier.weight(1f)) { Text("Repartir d’une liste") }
            }
        }
        if (panel == "create") item {
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(newName, { newName = it }, label = { Text("Nom de la nouvelle liste") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        val id = Repo.createList(newName.ifBlank { "Courses" }.trim())
                        newName = ""; panel = null
                        Sync.listsChanged()
                        onOpen(id)
                    }, modifier = Modifier.fillMaxWidth()) { Text("Créer la liste vide") }
                }
            }
        }
        if (panel == "reuse") item {
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Repartir de…", fontWeight = FontWeight.SemiBold)
                    if (lists.isEmpty()) Text("Aucune liste existante.")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        lists.forEach { l ->
                            FilterChip(selected = reuseFrom == l.id, onClick = { reuseFrom = l.id }, label = { Text("${Repo.displayName(l)} (${l.items.size})") })
                        }
                    }
                    val src = lists.firstOrNull { it.id == reuseFrom }
                    if (src != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = !onlyLater, onClick = { onlyLater = false }, label = { Text("Tous (${src.items.size})") })
                            FilterChip(selected = onlyLater, onClick = { onlyLater = true }, label = { Text("Seulement reportés (${src.later.size})") })
                        }
                        OutlinedTextField(newName, { newName = it }, label = { Text("Nom de la nouvelle liste") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Button(onClick = {
                            val id = Repo.createList(newName.ifBlank { "Courses" }.trim(), src.id, onlyLater)
                            newName = ""; panel = null
                            Sync.listsChanged()
                            onOpen(id)
                        }, modifier = Modifier.fillMaxWidth()) { Text("Créer et modifier") }
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = {
                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val txt = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
                if (txt != null && txt.contains("rejoindre#")) { pasteError = false; Incoming.text.value = txt } else pasteError = true
            }, modifier = Modifier.fillMaxWidth()) { Text("Coller une invitation WhatsApp") }
            if (pasteError) Text(
                "Aucune invitation dans le presse-papiers. Dans WhatsApp, appuyez longuement sur le message d’invitation, puis « Copier ».",
                fontSize = 12.sp, color = LaterOrange,
            )
        }
        item { Text("MES LISTES · ${lists.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (lists.isEmpty()) item { Text("Aucune liste. Créez-en une, ou collez une invitation.") }
        items(lists, key = { it.id }) { l ->
            val on = l.id == current?.id
            Card(
                colors = CardDefaults.cardColors(containerColor = if (on) Color(0xFFE6F0E7) else MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth().clickable { onOpen(l.id) },
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(Repo.displayName(l) + if (on) " · choisie" else "", fontWeight = FontWeight.SemiBold)
                        Text("${l.items.size} produits · " + l.members.filter { it.active }.joinToString(", ") { it.name }, fontSize = 12.sp)
                    }
                    if (!on) TextButton(onClick = { onOpen(l.id) }) { Text("Ouvrir") }
                }
            }
        }
    }
}

// ---------------------------------------------------------------- 2 Compléter

@Composable
private fun FillScreen(list: ListState, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit, goShare: () -> kotlin.Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var qty by rememberSaveable { mutableStateOf("") }
    var unit by rememberSaveable { mutableStateOf(QtyUnit.PIECE) }
    var editing by remember { mutableStateOf<Item?>(null) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var scanned by remember { mutableStateOf<Product?>(null) }
    var scanMsg by remember { mutableStateOf<String?>(null) }
    fun scan() {
        val opts = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8, Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E)
            .build()
        GmsBarcodeScanning.getClient(ctx, opts).startScan()
            .addOnSuccessListener { b ->
                val code = b.rawValue ?: return@addOnSuccessListener
                scanMsg = "Recherche du code $code…"
                scope.launch {
                    val found = ProductLookup.lookup(code)
                    scanMsg = null
                    scanned = found ?: Product(code, "", "", 1.0, QtyUnit.PIECE, "")
                }
            }
            .addOnFailureListener { scanMsg = "Scan impossible : ${it.message}" }
    }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Button(
                onClick = { scan() }, modifier = Modifier.fillMaxWidth().height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B1F1A)),
            ) { Text("Scanner un code-barres") }
            scanMsg?.let { Text(it, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
        }
        item {
            Card {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Produit") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            qty, { qty = it }, label = { Text("Qté") }, singleLine = true, modifier = Modifier.width(80.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        )
                        UnitPicker(unit) { unit = it }
                    }
                    Button(onClick = {
                        if (name.isNotBlank()) {
                            Repo.addItem(list.id, name.trim(), qty.replace(',', '.').toDoubleOrNull() ?: 1.0, unit)
                            name = ""; qty = ""
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text("Ajouter à la liste") }
                }
            }
        }
        item { Text("DANS LA LISTE · ${list.items.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        items(list.items, key = { it.id }) { x ->
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { editing = x }.padding(6.dp)) {
                    Text(x.name, fontWeight = FontWeight.SemiBold)
                    Text(detail(x), fontSize = 12.sp)
                }
                WarnButton(x, conflicts)
                AskButton(x, list) { ask(x) }
                TextButton(onClick = { editing = x }) { Text("Modifier") }
            }
            HorizontalDivider()
        }
        item { OutlinedButton(onClick = goShare, modifier = Modifier.fillMaxWidth()) { Text("Partager la liste") } }
    }
    editing?.let { EditDialog(list.id, it) { editing = null } }
    scanned?.let { ScanDialog(list.id, it) { scanned = null } }
}

@Composable
private fun ScanDialog(listId: String, p: Product, onDone: () -> kotlin.Unit) {
    var name by remember { mutableStateOf(p.name) }
    var brand by remember { mutableStateOf(p.brand) }
    var qty by remember { mutableStateOf(formatQty(p.qty, QtyUnit.PIECE).substringBefore(' ')) }
    var unit by remember { mutableStateOf(p.unit) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(if (p.source.isEmpty()) "Produit inconnu" else "Produit trouvé") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Code ${p.code} · " + if (p.source.isEmpty()) "absent des bases ouvertes : saisissez-le, il sera retenu pour la liste."
                    else "source : ${p.source}" + if (p.source.startsWith("Open")) " (licence ODbL)" else "",
                    fontSize = 12.sp,
                )
                OutlinedTextField(name, { name = it }, label = { Text("Produit") }, singleLine = true)
                OutlinedTextField(brand, { brand = it }, label = { Text("Marque") }, singleLine = true)
                OutlinedTextField(qty, { qty = it }, label = { Text("Quantité") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                UnitPicker(unit) { unit = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qty.replace(',', '.').toDoubleOrNull() ?: 1.0
                if (name.isNotBlank()) {
                    Repo.addItem(listId, name.trim(), q, unit, brand.trim(), p.code)
                    Repo.rememberProduct(listId, Product(p.code, name.trim(), brand.trim(), q, unit, p.source.substringBefore(" (").ifEmpty { "saisie" }))
                }
                onDone()
            }) { Text("Ajouter") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Annuler") } },
    )
}

@Composable
private fun UnitPicker(unit: QtyUnit, onPick: (QtyUnit) -> kotlin.Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        QtyUnit.entries.forEach { u -> FilterChip(selected = unit == u, onClick = { onPick(u) }, label = { Text(u.label) }) }
    }
}

private fun detail(x: Item) = (if (x.brand.isNotBlank()) x.brand + " · " else "") + formatQty(x.qty, x.unit)

@Composable
private fun EditDialog(listId: String, item: Item?, onDone: () -> kotlin.Unit) {
    var name by remember { mutableStateOf(item?.name ?: "") }
    var brand by remember { mutableStateOf(item?.brand ?: "") }
    var qty by remember { mutableStateOf(item?.qty?.let { formatQty(it, QtyUnit.PIECE).substringBefore(' ') } ?: "") }
    var unit by remember { mutableStateOf(item?.unit ?: QtyUnit.PIECE) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(if (item == null) "Ajouter un produit" else "Modifier le produit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Produit") }, singleLine = true)
                OutlinedTextField(brand, { brand = it }, label = { Text("Marque (facultatif)") }, singleLine = true)
                OutlinedTextField(qty, { qty = it }, label = { Text("Quantité") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                UnitPicker(unit) { unit = it }
                if (item != null) TextButton(onClick = { Repo.deleteItem(listId, item.id); onDone() }) {
                    Text("Supprimer le produit", color = Color(0xFFB42318))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qty.replace(',', '.').toDoubleOrNull() ?: 1.0
                if (name.isNotBlank()) {
                    if (item == null) Repo.addItem(listId, name.trim(), q, unit, brand.trim())
                    else Repo.editItem(listId, item.id, name.trim(), q, unit, brand.trim())
                }
                onDone()
            }) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Annuler") } },
    )
}

// ---------------------------------------------------------------- 3 Partager

@Composable
private fun ShareScreen(list: ListState) {
    val ctx = LocalContext.current
    var confirm by remember { mutableStateOf<String?>(null) }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text(
                "Pas de propriétaire : chaque participant peut inviter ou retirer quelqu’un, sur cette liste uniquement. " +
                    "La personne invitée entre directement avec l’invitation.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(list.members.filter { it.active }, key = { it.dev }) { m ->
            val self = m.dev == Repo.deviceId
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).background(CartGreen, CircleShape), contentAlignment = Alignment.Center) {
                    Text(m.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Text(m.name + if (self) " (vous)" else "", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                if (confirm == m.dev) {
                    TextButton(onClick = { confirm = null }) { Text("Annuler") }
                    Button(onClick = { Repo.removeMember(list.id, m.dev, m.name); confirm = null },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB42318))) { Text(if (self) "Quitter" else "Retirer") }
                } else OutlinedButton(onClick = { confirm = m.dev }) { Text(if (self) "Quitter la liste" else "Retirer l’accès") }
            }
        }
        item {
            Button(onClick = {
                val text = Repo.inviteText(list.id)
                val wa = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text).setPackage("com.whatsapp")
                val any = Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Inviter avec…")
                runCatching { ctx.startActivity(wa) }.onFailure { ctx.startActivity(any) }
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E7A45))) {
                Text("Inviter par WhatsApp")
            }
        }
        item {
            Text(
                "Synchro sans serveur : à proximité, les téléphones se parlent directement (Bluetooth / Wi-Fi) ; " +
                    "à distance, ils se retrouvent par Internet (WebRTC). Il faut que l’appli soit ouverte des deux côtés. " +
                    "Certains réseaux mobiles bloquent la connexion directe à distance : la synchro se fera alors à proximité.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------------------------------------------------------- 4 Courses

@Composable
private fun ShopScreen(list: ListState, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit, goCart: () -> kotlin.Unit) {
    var editing by remember { mutableStateOf<Item?>(null) }
    var adding by remember { mutableStateOf(false) }
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text("${list.cart.size} au caddie · ${list.later.size} reporté(s) · ${list.todo.size} à prendre", fontSize = 12.sp)
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("← reporter", color = LaterOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                Text("nom : modifier · ? : question", fontSize = 11.sp)
                Text("caddie →", color = CartGreen, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (list.todo.isEmpty()) item {
            Card {
                Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Plus rien à prendre ici.", color = CartGreen, fontWeight = FontWeight.Bold)
                    TextButton(onClick = goCart) { Text("Voir le caddie") }
                }
            }
        }
        items(list.todo, key = { it.id }) { x ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, Color(0xFFE3E6DF))) {
                Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Reporter tout à gauche, caddie tout à droite : jamais côte à côte.
                    Surface(
                        onClick = { Repo.setStatus(list.id, x.id, Status.LATER) },
                        shape = RoundedCornerShape(12.dp), color = LaterBg, modifier = Modifier.size(52.dp),
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Schedule, "Reporter ${x.name}", tint = LaterOrange) } }
                    Column(Modifier.weight(1f).clickable { editing = x }.padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(x.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(detail(x), fontSize = 12.sp)
                    }
                    WarnButton(x, conflicts)
                    AskButton(x, list) { ask(x) }
                    Spacer(Modifier.width(14.dp))
                    Surface(
                        onClick = { Repo.setStatus(list.id, x.id, Status.CART) },
                        shape = RoundedCornerShape(12.dp), color = CartGreen, modifier = Modifier.size(52.dp),
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.AddShoppingCart, "Mettre ${x.name} dans le caddie", tint = Color.White) } }
                }
            }
        }
        item { OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Ajouter un produit") } }
    }
    editing?.let { EditDialog(list.id, it) { editing = null } }
    if (adding) EditDialog(list.id, null) { adding = false }
}

// ---------------------------------------------------------------- 5 Reportés / 6 Caddie

@Composable
private fun SubList(list: ListState, rows: List<Item>, kind: Status, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit) {
    val color = if (kind == Status.CART) CartGreen else LaterOrange
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (kind == Status.LATER) item {
            Text(
                "Pas trouvés dans ce magasin. Pour la prochaine fois : Listes, « Repartir d’une liste », « Seulement reportés ».",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (rows.isEmpty()) item { Text(if (kind == Status.CART) "Rien dans le caddie pour l’instant." else "Aucun produit reporté.") }
        items(rows, key = { it.id }) { x ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (kind == Status.CART) Icons.Filled.ShoppingCart else Icons.Filled.Schedule, null, tint = color)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text("${x.name} · ${detail(x)}", fontWeight = FontWeight.SemiBold)
                    val by = if (x.statusBy == Repo.name.value) "vous" else x.statusBy
                    Text((if (kind == Status.CART) "Pris par " else "Reporté par ") + by + " · " + hour(x.statusAt), fontSize = 12.sp, color = color)
                }
                WarnButton(x, conflicts)
                AskButton(x, list) { ask(x) }
                TextButton(onClick = { Repo.setStatus(list.id, x.id, Status.TODO) }) { Text(if (kind == Status.CART) "Ressortir" else "Remettre") }
            }
            HorizontalDivider()
        }
    }
}

private fun hour(t: Long) = java.text.SimpleDateFormat("HH:mm", java.util.Locale.FRANCE).format(java.util.Date(t))

// ---------------------------------------------------------------- 7 Ticket

@Composable
private fun TicketScreen(list: ListState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val filesTick by Repo.ticketFiles.collectAsState()
    var camUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    fun importUri(u: Uri, source: String) {
        scope.launch {
            val msg = withContext(Dispatchers.IO) { importTicket(ctx, list.id, u, source) }
            error = msg
        }
    }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = camUri
        if (ok && u != null) importUri(u, "camera")
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) importUri(u, "gallery") }
    val openDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) importUri(u, "file") }

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Text(
                "Ajoutez le ticket de caisse : il est partagé avec tous les participants de la liste. Son usage (dépenses, vérification…) sera décidé plus tard.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Button(onClick = {
                val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
                val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", File(dir, "ticket.jpg"))
                camUri = u
                takePicture.launch(u)
            }, modifier = Modifier.fillMaxWidth()) { Text("Appareil photo") }
        }
        item {
            OutlinedButton(onClick = {
                pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }, modifier = Modifier.fillMaxWidth()) { Text("Photo existante") }
        }
        item {
            OutlinedButton(onClick = { openDoc.launch(arrayOf("image/*", "application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
                Text("Importer une image ou un PDF")
            }
        }
        error?.let { e -> item { Text(e, color = LaterOrange, fontSize = 12.sp) } }
        item { Text("TICKETS · ${list.tickets.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        if (list.tickets.isEmpty()) item { Text("Aucun ticket pour cette liste.") }
        items(list.tickets.reversed(), key = { it.id }) { t -> TicketRow(t, filesTick) }
    }
}

@Composable
private fun TicketRow(t: Ticket, filesTick: Int) {
    val ctx = LocalContext.current
    val file = remember(t.id, filesTick) { Repo.ticketFile(t.id) }
    val thumb = remember(t.id, filesTick) {
        if (file == null || !t.mime.startsWith("image")) null else runCatching {
            val o = BitmapFactory.Options().apply { inSampleSize = 8 }
            BitmapFactory.decodeFile(file.path, o)?.asImageBitmap()
        }.getOrNull()
    }
    val srcLabel = when (t.source) { "camera" -> "Photo prise"; "gallery" -> "Photo de la galerie"; else -> "Fichier importé" }
    Card(Modifier.fillMaxWidth().clickable(enabled = file != null) {
        val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file!!)
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(u, t.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { ctx.startActivity(i) }
    }) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 44.dp, height = 56.dp).background(Color(0xFFF4F1E8), RoundedCornerShape(4.dp)), contentAlignment = Alignment.Center) {
                if (thumb != null) Image(thumb, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                else Text(if (t.mime == "application/pdf") "PDF" else "…", color = Color(0xFFB42318), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(t.fileName.ifBlank { "Ticket de caisse" }, fontWeight = FontWeight.SemiBold)
                val by = if (t.who == Repo.name.value) "vous" else t.who
                Text("$srcLabel par $by à ${hour(t.at)}" + if (file == null) " · réception en cours…" else "", fontSize = 12.sp)
            }
        }
    }
}

/** Copie l'image (réduite) ou le PDF dans l'appli et l'ajoute à la liste. Renvoie un message d'erreur, ou null. */
private fun importTicket(ctx: Context, listId: String, u: Uri, source: String): String? = runCatching {
    val cr = ctx.contentResolver
    val mime = cr.getType(u) ?: if (source == "file") "application/pdf" else "image/jpeg"
    var fileName = "ticket"
    cr.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) fileName = c.getString(0) ?: fileName
    }
    if (mime == "application/pdf") {
        val bytes = cr.openInputStream(u)!!.use { it.readBytes() }
        if (bytes.size > 5_000_000) return "PDF trop gros (5 Mo maximum)."
        Repo.addTicket(listId, source, mime, fileName, bytes)
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
        val bmp = cr.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?: return "Image illisible."
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 75, out)
        Repo.addTicket(listId, source, "image/jpeg", if (source == "file") fileName else "Ticket de caisse", out.toByteArray())
    }
    null
}.getOrElse { "Import impossible : ${it.message}" }

// ---------------------------------------------------------------- Questions et conflits

@Composable
private fun AskButton(x: Item, list: ListState, onClick: () -> kotlin.Unit) {
    val n = list.questions.count { it.itemId == x.id }
    Box(contentAlignment = Alignment.TopEnd) {
        Surface(
            onClick = onClick, shape = CircleShape, border = BorderStroke(1.5.dp, Color(0xFFBFD3EA)),
            color = if (n > 0) Color(0xFFEAF1FA) else MaterialTheme.colorScheme.surface, modifier = Modifier.size(36.dp),
        ) { Box(contentAlignment = Alignment.Center) { Text("?", color = AskBlue, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) } }
        if (n > 0) Badge(containerColor = AskBlue) { Text("$n", color = Color.White) }
    }
}

@Composable
private fun WarnButton(x: Item, conflicts: List<Conflict>) {
    val c = conflicts.firstOrNull { it.itemId == x.id } ?: return
    var show by remember { mutableStateOf(false) }
    Surface(onClick = { show = true }, shape = RoundedCornerShape(8.dp), color = WarnBg, modifier = Modifier.padding(end = 6.dp).size(32.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Warning, "Conflit", tint = Color(0xFFB45309), modifier = Modifier.size(18.dp)) }
    }
    if (show) AlertDialog(
        onDismissRequest = { show = false },
        icon = { Icon(Icons.Filled.Warning, null, tint = Color(0xFFB45309)) },
        title = { Text(c.itemName) },
        text = { Text(c.text) },
        confirmButton = { Button(onClick = { Repo.dismissConflict(c.itemId); show = false }) { Text("Compris") } },
    )
}

@Composable
private fun ConflictBox(conflicts: List<Conflict>, onOk: () -> kotlin.Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E6)),
        border = BorderStroke(1.dp, Color(0xFFF1C76B)),
        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp).fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, null, tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    (if (conflicts.size > 1) "${conflicts.size} produits modifiés" else "1 produit modifié") + " par plusieurs personnes",
                    color = WarnInk, fontWeight = FontWeight.Bold,
                )
            }
            conflicts.forEach { Text("${it.itemName} : ${it.text}", fontSize = 13.sp) }
            TextButton(onClick = onOk, modifier = Modifier.align(Alignment.End)) { Text("Compris") }
        }
    }
}

@Composable
private fun ChatScreen(list: ListState, itemId: String?, onClose: () -> kotlin.Unit) {
    val item = list.item(itemId)
    val prefix = item?.let { "Pour ${it.name}" + (if (it.brand.isNotBlank()) " (${it.brand})" else "") + " en quantité ${formatQty(it.qty, it.unit)} : " } ?: ""
    var text by remember(itemId) { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(prefix, androidx.compose.ui.text.TextRange(prefix.length))) }
    var replyTo by remember { mutableStateOf<String?>(null) }
    var reply by remember { mutableStateOf("") }
    Scaffold(topBar = {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, "Fermer") } },
            title = {
                Column {
                    Text("Questions à tous", fontWeight = FontWeight.Bold)
                    Text(if (item != null) "Nouvelle question sur « ${item.name} »" else "${Repo.displayName(list)} · questions générales", fontSize = 12.sp)
                }
            },
        )
    }) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().imePadding()) {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (list.questions.isEmpty()) item { Text("Aucune question. Tous les participants reçoivent la vôtre.") }
                items(list.questions.reversed(), key = { it.id }) { q ->
                    val about = list.item(q.itemId)
                    Card(border = if (q.itemId != null && q.itemId == itemId) BorderStroke(1.5.dp, AskBlue) else null) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (about != null) "À propos de : ${about.name} · ${formatQty(about.qty, about.unit)}" else "Question générale",
                                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (about != null) AskBlue else Color.Gray,
                            )
                            Text("${if (q.who == Repo.name.value) "Vous" else q.who} · ${hour(q.at)}", fontSize = 12.sp)
                            Text(q.text, fontWeight = FontWeight.SemiBold)
                            q.answers.forEach { a ->
                                Text("↳ ${if (a.who == Repo.name.value) "Vous" else a.who} : ${a.text}", fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
                            }
                            if (replyTo == q.id) Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(reply, { reply = it }, placeholder = { Text("Votre réponse") }, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    if (reply.isNotBlank()) Repo.answer(list.id, q.id, reply.trim())
                                    reply = ""; replyTo = null
                                }) { Text("Envoyer") }
                            } else TextButton(onClick = { replyTo = q.id }) { Text("Répondre") }
                        }
                    }
                }
            }
            HorizontalDivider()
            Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(text, { text = it }, placeholder = { Text("Votre question à tous") }, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                Button(onClick = {
                    if (text.text.isNotBlank() && text.text.trim() != prefix.trim()) {
                        Repo.ask(list.id, text.text.trim(), itemId)
                        onClose()
                    }
                }) { Text("Envoyer") }
            }
        }
    }
}
