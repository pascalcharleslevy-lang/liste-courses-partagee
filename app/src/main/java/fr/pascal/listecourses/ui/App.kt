@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package fr.pascal.listecourses.ui

import androidx.compose.material.icons.filled.History
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.runtime.key
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.filled.QrCodeScanner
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
import androidx.compose.runtime.DisposableEffect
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow

/** Texte d'invitation reçu par « Partager » depuis WhatsApp. */
object Incoming {
    val text = MutableStateFlow<String?>(null)
    /** Invitation trouvée dans le presse-papiers, proposée à l'ouverture de l'appli. */
    val offer = MutableStateFlow<String?>(null)
}

private val CartBlue = Color(0xFF2A4BC8) // bleu roi
private val LaterOrange = Color(0xFFA4510B)
private val LaterBg = Color(0xFFFDF1E4)
private val AskViolet = Color(0xFF7A3EB1)
private val WarnBg = Color(0xFFFFF4D6)
private val WarnInk = Color(0xFF8A5A00)

private enum class Tab(val key: String, val label: String, val title: String, val icon: ImageVector) {
    LISTS("lists", "Listes", "Choisir ou créer une liste", Icons.Filled.Folder),
    FILL("fill", "Ajout", "Ajout de produits", Icons.Filled.AddCircle),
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
    // Nouvelle version : vérifiée au lancement, à chaque retour dans l'appli et toutes les 30 minutes.
    LaunchedEffect(Unit) { while (true) { UpdateCheck.check(); kotlinx.coroutines.delay(30 * 60_000L) } }
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current.lifecycle
    val updScope = rememberCoroutineScope()
    val appCtx = LocalContext.current
    DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) { updScope.launch { UpdateCheck.check() }; UpdateCheck.resume(appCtx, updScope) }
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(60_000); fr.pascal.listecourses.data.ConnLog.tick() } }
    val pendingLayout by Repo.pendingLayout.collectAsState()
    pendingLayout?.let { (lid, o) ->
        val lname = lists.firstOrNull { it.id == lid }?.name ?: "la liste"
        AlertDialog(
            onDismissRequest = {},
            title = { Text("${o.optString("who")} diffuse son organisation de « $lname »") },
            text = { Text("Catégories, leur ordre et ordre des produits. Accepter remplace votre organisation pour cette liste.") },
            dismissButton = { TextButton(onClick = { Repo.answerLayout(false) }) { Text("Refuser") } },
            confirmButton = { Button(onClick = { Repo.answerLayout(true) }) { Text("Accepter") } },
        )
    }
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
            snackbar.showSnackbar("Liste rejointe.")
        } else snackbar.showSnackbar("Pas d’invitation dans ce message.")
    }

    val offer by Incoming.offer.collectAsState()
    offer?.let { t ->
        val nm = Regex("rejoindre#[A-Za-z0-9-]+\\.[A-Za-z0-9]+\\.?(\\S*)").find(t)?.groupValues?.get(1)
            ?.let { runCatching { Uri.decode(it) }.getOrNull() }?.takeIf { it.isNotBlank() }
        AlertDialog(
            onDismissRequest = { Incoming.offer.value = null },
            title = { Text("Invitation copiée") },
            text = { Text(if (nm != null) "Rejoindre la liste « $nm » ?" else "Rejoindre cette liste ?") },
            confirmButton = { Button(onClick = { Incoming.offer.value = null; Incoming.text.value = t }) { Text("Rejoindre") } },
            dismissButton = { TextButton(onClick = { Incoming.offer.value = null }) { Text("Non") } },
        )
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
                        val sub = list?.let { Repo.displayName(it) } ?: "Aucune liste choisie"
                        Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                },
                actions = {
                    if (list != null) IconButton(onClick = { chatItem = null; chatOpen = true }) {
                        val seenNow by Repo.seen.collectAsState()
                        val unreadN = Repo.unread(list, seenNow).size
                        BadgedBox(badge = { if (unreadN > 0) Badge(containerColor = Color(0xFFD93025)) { Text("$unreadN", color = Color.White) } }) {
                            Icon(Icons.Filled.QuestionAnswer, "Questions à tous", tint = AskViolet)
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
                    val prog by UpdateCheck.progress.collectAsState()
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Nouvelle version $v disponible", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        if (prog == null) Button(onClick = { UpdateCheck.install(ctx, updScope) }) { Text("Mettre à jour") }
                    }
                    prog?.let { p -> LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) }
                }
            }
            val listConflicts = conflicts.filter { it.listId == list?.id }
            val ask: (Item) -> kotlin.Unit = { chatItem = it.id; chatOpen = true }
            if (tab == Tab.LISTS || list == null) ListsScreen(lists, list, onOpen = { open(it) })
            else when (tab) {
                Tab.FILL -> FillScreen(list, listConflicts, ask)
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
            Box(Modifier.size(120.dp).background(CartBlue, CircleShape), contentAlignment = Alignment.Center) {
                Image(androidx.compose.ui.res.painterResource(fr.pascal.listecourses.R.drawable.ic_launcher_foreground), "Logo", modifier = Modifier.size(120.dp))
            }
            Text("Un caddie pour deux", fontSize = 26.sp, fontWeight = FontWeight.Bold)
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

    Column(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                "Aucune invitation copiée.",
                fontSize = 12.sp, color = LaterOrange,
            )
        }
        item { Text("MES LISTES · ${lists.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        if (lists.isEmpty()) item { Text("Aucune liste.") }
        items(lists, key = { it.id }) { l ->
            val on = l.id == current?.id
            Card(
                colors = CardDefaults.cardColors(containerColor = if (on) Color(0xFFE4E9FA) else MaterialTheme.colorScheme.surfaceVariant),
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
    Text(
        "Version ${fr.pascal.listecourses.BuildConfig.VERSION_NAME}", fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    )
    }
}

// ---------------------------------------------------------------- 2 Ajout

@Composable
private fun FillScreen(list: ListState, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit) {
    val order by Repo.order.collectAsState()
    val cats by Repo.categories.collectAsState()
    val pc by Repo.productCategories.collectAsState()
    val arr by Repo.arrivals.collectAsState()
    val hl = Repo.highlighted(arr, rememberNow())
    var editing by remember { mutableStateOf<Item?>(null) }
    var picking by remember { mutableStateOf<Item?>(null) }
    var creating by remember { mutableStateOf(false) }
    val cur by rememberUpdatedState(list)
    val drag = rememberDragState()
    val gap = with(LocalDensity.current) { 6.dp.toPx() }
    val groups = Repo.arrange(list.id, list.items, cats, pc, order).groupBy { Repo.categoryOf(it, pc, cats) }
    // catégories affichées : celles qui ont des produits, plus celles créées par l'utilisateur
    val shown = cats.filter { it in groups || it !in fr.pascal.listecourses.data.Categories.DEFAULTS }
    val catDrag = rememberDragState()
    val closed by Repo.closedCategories.collectAsState()
    val curShown by rememberUpdatedState(shown)
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { CountBar(list.items.size, groups.size, shown, shown) }
        item { AddProduct(list.id) }
        shown.forEach { cat ->
            val rows = groups[cat].orEmpty()
            // la catégorie entière (titre + produits) se déplace avec la poignée ≡ du titre
            item(key = "cat:$cat") {
                Column(
                    Modifier.fillMaxWidth().dragRow(catDrag, cat).background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp)),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        DragHandle(catDrag, cat, "la catégorie $cat", gap, step = { d ->
                            val sh = curShown; val j = sh.indexOf(cat) + d
                            (sh.getOrNull(j)?.let { catDrag.heights[it] } ?: 150) + gap
                        }) { d -> Repo.moveCategory(cat, curShown, d) }
                        val shut = cat in closed
                        val newInside = shut && rows.any { it.id in hl }
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                                .background(if (newInside) NewBg else Color.Transparent)
                                .clickable { Repo.toggleCategory(cat) }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(cat.uppercase() + " · " + rows.size, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CartBlue, modifier = Modifier.weight(1f))
                            Icon(
                                if (shut) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown,
                                if (shut) "Déplier $cat" else "Replier $cat", tint = CartBlue,
                            )
                        }
                    }
                    if (cat in closed) return@Column
                    if (rows.isEmpty()) Text("Vide : touchez la catégorie d’un produit pour l’y ranger.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    rows.forEach { x -> key(x.id) {
                        val isNew = x.id in hl
                        Row(
                            Modifier.fillMaxWidth().dragRow(drag, x.id)
                                .background(if (isNew) NewBg else MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DragHandle(drag, x.id, x.name, gap) { d ->
                                val l = cur
                                Repo.move(l.id, l.items, l.items.filter { Repo.categoryOf(it) == cat }, x.id, d).also { if (it) Repo.clearShopOrder(l.id, cat) }
                            }
                            Column(Modifier.weight(1f).clickable { editing = x }.padding(vertical = 6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(x.name, fontWeight = FontWeight.SemiBold)
                                    if (isNew) NewTag(x.addedBy)
                                }
                                Text(detail(x), fontSize = 12.sp)
                            }
                            CategoryChip(cat) { picking = x }
                            WarnButton(x, conflicts, list)
                            AskButton(x, list) { ask(x) }
                        }
                    } }
                }
            }
        }
        item { OutlinedButton(onClick = { creating = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("+ Nouvelle catégorie") } }
    }
    editing?.let { EditDialog(list.id, it) { editing = null } }
    picking?.let { x ->
        CategoryDialog("Catégorie de « ${x.name} »", Repo.categoryOf(x), cats, onPick = { c -> Repo.setCategory(x.name, c); picking = null }) { picking = null }
    }
    if (creating) CategoryDialog("Nouvelle catégorie", null, cats, onlyNew = true, onPick = { c -> Repo.addCategory(c); creating = false }) { creating = false }
}

private val NewBg = Color(0xFFFFF3C4)

@Composable
private fun NewTag(by: String) {
    Text(
        "Nouveau" + if (by.isNotBlank() && by != Repo.name.value) " · $by" else "",
        fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A6A00),
        modifier = Modifier.padding(start = 6.dp).background(Color(0xFFFFE58A), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp),
    )
}

@Composable
private fun CategoryChip(cat: String, onClick: () -> kotlin.Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Color(0xFFC9CFD9)), modifier = Modifier.padding(end = 6.dp)) {
        Text(cat, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 96.dp).padding(horizontal = 6.dp, vertical = 3.dp))
    }
}

/** Choisir une catégorie, ou en créer une (choix proposés ou saisie libre). */
@Composable
private fun CategoryDialog(
    title: String, current: String?, cats: List<String>, onlyNew: Boolean = false,
    onPick: (String) -> kotlin.Unit, onDismiss: () -> kotlin.Unit,
) {
    var free by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!onlyNew) FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cats.forEach { c -> FilterChip(selected = c == current, onClick = { onPick(c) }, label = { Text(c) }) }
                }
                Text("Nouvelle catégorie", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    fr.pascal.listecourses.data.Categories.SUGGESTIONS.filter { s -> cats.none { it.equals(s, true) } }.forEach { s ->
                        AssistChip(onClick = { onPick(s) }, label = { Text(s) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(free, { free = it }, placeholder = { Text("Autre nom") }, singleLine = true, modifier = Modifier.weight(1f))
                    TextButton(onClick = { if (free.isNotBlank()) onPick(free.trim()) }) { Text("Créer") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fermer") } },
    )
}

/** Heure courante, rafraîchie toutes les 10 secondes (fin du surlignage des nouveaux produits). */
@Composable
private fun rememberNow(): Long {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(10_000); now = System.currentTimeMillis() } }
    return now
}

/** Glisser une ligne par sa poignée ≡ (ordre propre à ce téléphone). */
private class DragState {
    var id by mutableStateOf<String?>(null)
    var y by mutableStateOf(0f)
    val heights = mutableMapOf<String, Int>()
}

@Composable
private fun rememberDragState() = remember { DragState() }

private fun Modifier.dragRow(d: DragState, id: String): Modifier = this
    .onSizeChanged { d.heights[id] = it.height }
    .zIndex(if (d.id == id) 1f else 0f)
    .graphicsLayer { translationY = if (d.id == id) d.y else 0f; shadowElevation = if (d.id == id) 12f else 0f }

@Composable
private fun DragHandle(d: DragState, id: String, name: String, gap: Float, step: ((Int) -> Float)? = null, move: (Int) -> Boolean) {
    val mv by rememberUpdatedState(move)
    val st by rememberUpdatedState(step)
    Box(
        Modifier.size(width = 32.dp, height = 48.dp).pointerInput(id) {
            detectDragGestures(
                onDragStart = { d.id = id; d.y = 0f },
                onDragEnd = { d.id = null; d.y = 0f },
                onDragCancel = { d.id = null; d.y = 0f },
            ) { change, amount ->
                change.consume()
                d.y += amount.y
                val down = st?.invoke(1) ?: ((d.heights[id] ?: 150) + gap)
                val up = st?.invoke(-1) ?: ((d.heights[id] ?: 150) + gap)
                if (d.y > down / 2 && mv(1)) d.y -= down
                else if (d.y < -up / 2 && mv(-1)) d.y += up
            }
        },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.DragHandle, "Déplacer $name", tint = Color(0xFF8A9286)) }
}

/** Un seul bouton : il ouvre la saisie, avec le scan du code-barres en dessous. */
@Composable
private fun AddProduct(listId: String) {
    var open by remember { mutableStateOf(false) }
    Button(onClick = { open = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        Icon(Icons.Filled.AddCircle, null); Spacer(Modifier.width(8.dp)); Text("Ajouter un produit")
    }
    if (open) EditDialog(listId, null) { open = false }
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
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(item?.name ?: "") }
    var brand by remember { mutableStateOf(item?.brand ?: "") }
    var qty by remember { mutableStateOf(item?.let { formatQty(it.qty, it.unit).substringBefore(' ') } ?: "") }
    var unit by remember { mutableStateOf(item?.unit ?: QtyUnit.PIECE) }
    var code by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var ray by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    fun fill(p: Product) {
        name = p.name; brand = p.brand; unit = p.unit
        qty = formatQty(p.qty, p.unit).substringBefore(' ')
        source = p.source.substringBefore(" (")
        ray = p.ray
        msg = null
    }
    var scanning by remember { mutableStateOf(false) }
    if (scanning) ScanFlow(
        onResult = { c, p ->
            scanning = false; code = c
            if (p != null) fill(p) else { source = ""; msg = "Code $c · inconnu des bases, à saisir" }
        },
        onCancel = { scanning = false },
    )
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(if (item == null) "Ajouter un produit" else "Modifier le produit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it; query = it }, label = { Text("Produit") }, singleLine = true)
                OutlinedTextField(brand, { brand = it; query = it }, label = { Text("Marque") }, singleLine = true)
                // produits déjà utilisés : un appui remplit tout (modifiable ensuite)
                if (item == null) {
                    val sugg = remember(query) { Repo.suggestions(query) }
                        .filterNot { it.name.equals(name.trim(), true) && it.brand.equals(brand.trim(), true) }
                    sugg.forEach { p ->
                        Surface(
                            onClick = { fill(p); source = ""; query = "" },
                            shape = RoundedCornerShape(10.dp), color = Color(0xFFE4E9FA), modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.History, null, tint = CartBlue, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    p.name + (if (p.brand.isNotBlank()) " · ${p.brand}" else ""),
                                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(formatQty(p.qty, p.unit), fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                }
                OutlinedTextField(qty, { qty = it }, label = { Text("Quantité") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                UnitPicker(unit) { unit = it }
                if (item == null) {
                    OutlinedButton(onClick = { scanning = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.QrCodeScanner, null); Spacer(Modifier.width(8.dp)); Text("Scanner un code-barres")
                    }
                    (msg ?: if (source.isNotEmpty()) "Code $code · $source" else null)?.let { Text(it, fontSize = 12.sp) }
                }
                if (item != null) TextButton(onClick = { Repo.deleteItem(listId, item.id); onDone() }) {
                    Text("Supprimer le produit", color = Color(0xFFB42318))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qty.replace(',', '.').toDoubleOrNull() ?: 1.0
                if (name.isNotBlank()) {
                    if (item == null) {
                        Repo.addItem(listId, name.trim(), q, unit, brand.trim(), code, ray)
                        if (code.isNotEmpty()) Repo.rememberProduct(listId, Product(code, name.trim(), brand.trim(), q, unit, source.ifEmpty { "saisie" }))
                    } else Repo.editItem(listId, item.id, name.trim(), q, unit, brand.trim())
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
    val peers by SyncHub.connected.collectAsState()
    var confirm by remember { mutableStateOf<String?>(null) }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val active = list.members.filter { it.active }
        items(active, key = { it.dev }) { m ->
            val self = m.dev == Repo.deviceId
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).background(CartBlue, CircleShape), contentAlignment = Alignment.Center) {
                    Text(m.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(10.dp))
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    Text(m.name + if (self) " (vous)" else "", fontWeight = FontWeight.SemiBold)
                    if (!self && m.ver.isNotEmpty()) Text("  v${m.ver}", fontSize = 11.sp, color = Color.Gray)
                }
                if (!self) { ConnBubble(peers.filter { it.dev == m.dev }.map { it.via }); Spacer(Modifier.width(8.dp)) }
                val alone = self && active.size <= 1 // un participant seul ne peut pas se désinscrire
                if (alone) Spacer(Modifier.width(0.dp))
                else if (confirm == m.dev) {
                    TextButton(onClick = { confirm = null }) { Text("Annuler") }
                    Button(onClick = { Repo.removeMember(list.id, m.dev, m.name); confirm = null },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB42318))) { Text(if (self) "Se désinscrire" else "Retirer") }
                } else OutlinedButton(onClick = { confirm = m.dev }) { Text(if (self) "Se désinscrire" else "Retirer") }
            }
        }
        item {
            Button(onClick = {
                val text = Repo.inviteText(list.id)
                val wa = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text).setPackage("com.whatsapp")
                val any = Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Inviter avec…")
                runCatching { ctx.startActivity(wa) }.onFailure { ctx.startActivity(any) }
            }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = CartBlue)) {
                Text("Inviter par WhatsApp")
            }
        }
        val others = active.filter { it.dev != Repo.deviceId }
        if (others.isNotEmpty()) item {
            var ask by remember { mutableStateOf(false) }
            OutlinedButton(onClick = { ask = true }, modifier = Modifier.fillMaxWidth(), border = BorderStroke(1.5.dp, CartBlue)) {
                Text("Diffuser mon organisation", color = CartBlue, fontWeight = FontWeight.Bold)
            }
            if (ask) AlertDialog(
                onDismissRequest = { ask = false },
                title = { Text("Diffuser votre organisation à ${others.joinToString(", ") { it.name }} ?") },
                text = { Text("Catégories et leur ordre, catégorie de chaque produit, ordre des produits. Chacun pourra accepter ou refuser.") },
                dismissButton = { TextButton(onClick = { ask = false }) { Text("Annuler") } },
                confirmButton = { Button(onClick = { Repo.broadcastLayout(list.id); ask = false }) { Text("Diffuser") } },
            )
        }
        item { ConnJournal(list) }
    }
}

/** Journal des connexions avec les participants de cette liste (tenu par ce téléphone), replié par défaut. */
@Composable
private fun ConnJournal(list: ListState) {
    val log by fr.pascal.listecourses.data.ConnLog.entries.collectAsState()
    var open by rememberSaveable { mutableStateOf(false) }
    val names = list.members.associate { it.dev to it.name }
    val rows = log.filter { it.dev in names && it.dev != Repo.deviceId }.sortedByDescending { it.start }
    val fmt = java.text.SimpleDateFormat("dd/MM 'à' HH'h'mm", java.util.Locale.FRANCE)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { open = !open }.padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("JOURNAL DES CONNEXIONS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.weight(1f))
            Icon(
                if (open) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowRight,
                if (open) "Replier le journal" else "Déplier le journal", tint = Color.Gray,
            )
        }
        if (open) {
            if (rows.isEmpty()) Text("Aucune connexion notée pour l’instant.", fontSize = 13.sp, color = Color.Gray, modifier = Modifier.padding(4.dp))
            rows.forEach { e ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(names[e.dev] ?: e.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Text(
                            if (e.open) "connecté depuis le ${fmt.format(java.util.Date(e.start))}"
                            else "du ${fmt.format(java.util.Date(e.start))} au ${fmt.format(java.util.Date(e.end))}",
                            fontSize = 13.sp,
                        )
                    }
                    val near = e.via == "à proximité"
                    Text(if (near) "Proximité" else "Internet", fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        color = if (near) Color(0xFFE8730C) else Color(0xFF1F9A4A))
                }
                HorizontalDivider()
            }
        }
    }
}

/** « N produits dans M catégories », et un bouton pour tout replier / tout déplier. */
@Composable
private fun CountBar(n: Int, m: Int, keys: List<String>, shown: List<String>) {
    val closed by Repo.closedCategories.collectAsState()
    val allShut = keys.isNotEmpty() && keys.all { it in closed }
    val num = SpanStyle(color = CartBlue, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            buildAnnotatedString {
                withStyle(num) { append("$n") }
                append(if (n > 1) " produits dans " else " produit dans ")
                withStyle(num) { append("$m") }
                append(if (m > 1) " catégories" else " catégorie")
            },
            fontSize = 18.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
        )
        if (shown.isNotEmpty()) Surface(
            onClick = { Repo.setClosed(keys, !allShut) },
            shape = RoundedCornerShape(10.dp), color = Color(0xFFE4E9FA), border = BorderStroke(1.5.dp, CartBlue),
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(if (allShut) Icons.Filled.UnfoldMore else Icons.Filled.UnfoldLess, if (allShut) "Tout déplier" else "Tout replier", tint = CartBlue)
            }
        }
    }
}

// ---------------------------------------------------------------- 4 Courses

/**
 * Liste rangée par catégorie pour Courses / Reportés / Caddie : ordre d'Ajout par défaut,
 * déplacements (poignée ≡) propres à ces onglets, catégories repliables séparément dans chaque onglet.
 */
@Composable
private fun CatList(
    list: ListState, tab: String, rows: List<Item>,
    header: LazyListScope.() -> kotlin.Unit = {}, footer: LazyListScope.() -> kotlin.Unit = {},
    row: @Composable (x: Item, handle: @Composable () -> kotlin.Unit, isNew: Boolean) -> kotlin.Unit,
) {
    val order by Repo.order.collectAsState()
    val cats by Repo.categories.collectAsState()
    val pc by Repo.productCategories.collectAsState()
    val shop by Repo.shopLayout.collectAsState()
    val closed by Repo.closedCategories.collectAsState()
    val arr by Repo.arrivals.collectAsState()
    val ret by Repo.returned.collectAsState()
    val now = rememberNow()
    val hl = Repo.highlighted(arr, now)
    val back = ret?.takeIf { System.currentTimeMillis() - it.second < 8_000 }?.first
    val groups = Repo.arrangeShop(list.id, rows, cats, pc, order, shop).groupBy { Repo.categoryOf(it, pc, cats) }
    val shown = groups.keys.toList()
    val curShown by rememberUpdatedState(shown)
    val cur by rememberUpdatedState(list)
    val curRows by rememberUpdatedState(rows)
    val drag = rememberDragState()
    val catDrag = rememberDragState()
    val gap = with(LocalDensity.current) { 6.dp.toPx() }
    LaunchedEffect(ret) { if (ret != null) { kotlinx.coroutines.delay(8_500); if (Repo.returned.value == ret) Repo.returned.value = null } }
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { CountBar(rows.size, shown.size, shown.map { "$tab|$it" }, shown) }
        header()
        shown.forEach { cat ->
            val xs = groups[cat].orEmpty()
            item(key = "cat:$cat") {
                Column(
                    Modifier.fillMaxWidth().dragRow(catDrag, cat).background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp)),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val shut = "$tab|$cat" in closed
                    val newInside = shut && xs.any { it.id in hl || it.id == back }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        DragHandle(catDrag, cat, "la catégorie $cat", gap, step = { d ->
                            val sh = curShown; val j = sh.indexOf(cat) + d
                            (sh.getOrNull(j)?.let { catDrag.heights[it] } ?: 150) + gap
                        }) { d -> Repo.moveShopCategory(cat, curShown, d) }
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                                .background(if (newInside) NewBg else Color.Transparent)
                                .clickable { Repo.toggleCategory("$tab|$cat") }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(cat.uppercase() + " · " + xs.size, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CartBlue, modifier = Modifier.weight(1f))
                            Icon(
                                if (shut) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown,
                                if (shut) "Déplier $cat" else "Replier $cat", tint = CartBlue,
                            )
                        }
                    }
                    if (!shut) xs.forEach { x -> key(x.id) {
                        Box(Modifier.fillMaxWidth().dragRow(drag, x.id)) {
                            row(x, {
                                DragHandle(drag, x.id, x.name, gap) { d ->
                                    val l = cur
                                    Repo.moveShop(l.id, l.items, curRows.filter { Repo.categoryOf(it) == cat }, x.id, d)
                                }
                            }, x.id in hl || x.id == back)
                        }
                    } }
                }
            }
        }
        footer()
    }
}

@Composable
private fun ShopScreen(list: ListState, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit, goCart: () -> kotlin.Unit) {
    var editing by remember { mutableStateOf<Item?>(null) }
    CatList(
        list, "shop", list.todo,
        header = {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("← reporter", color = LaterOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Text("caddie →", color = CartBlue, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (list.todo.isEmpty()) item {
                Card {
                    Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tout est pris.", color = CartBlue, fontWeight = FontWeight.Bold)
                        TextButton(onClick = goCart) { Text("Voir le caddie") }
                    }
                }
            }
        },
    ) { x, handle, isNew ->
        Card(
            colors = CardDefaults.cardColors(containerColor = if (isNew) NewBg else MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, if (isNew) Color(0xFFF2C200) else Color(0xFFE3E6DF)),
        ) {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                // Reporter tout à gauche, caddie tout à droite : jamais côte à côte.
                Surface(
                    onClick = { Repo.setStatus(list.id, x.id, Status.LATER) },
                    shape = RoundedCornerShape(12.dp), color = LaterBg, modifier = Modifier.size(52.dp),
                ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Schedule, "Reporter ${x.name}", tint = LaterOrange) } }
                Box(Modifier.padding(start = 4.dp)) { handle() }
                Column(Modifier.weight(1f).clickable { editing = x }.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(x.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        if (isNew && x.id != Repo.returned.value?.first) NewTag(x.addedBy)
                    }
                    Text(detail(x), fontSize = 12.sp)
                }
                WarnButton(x, conflicts, list)
                AskButton(x, list) { ask(x) }
                Spacer(Modifier.width(14.dp))
                Surface(
                    onClick = { Repo.setStatus(list.id, x.id, Status.CART) },
                    shape = RoundedCornerShape(12.dp), color = CartBlue, modifier = Modifier.size(52.dp),
                ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.AddShoppingCart, "Mettre ${x.name} dans le caddie", tint = Color.White) } }
            }
        }
    }
    editing?.let { EditDialog(list.id, it) { editing = null } }
}

// ---------------------------------------------------------------- 5 Reportés / 6 Caddie

@Composable
private fun SubList(list: ListState, rows: List<Item>, kind: Status, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit) {
    val color = if (kind == Status.CART) CartBlue else LaterOrange
    CatList(
        list, if (kind == Status.CART) "cart" else "later", rows,
        header = { if (rows.isEmpty()) item { Text(if (kind == Status.CART) "Caddie vide." else "Aucun produit reporté.") } },
    ) { x, handle, _ ->
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color(0xFFE3E6DF)),
        ) {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                handle()
                Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
                    Text("${x.name} · ${detail(x)}", fontWeight = FontWeight.SemiBold)
                    val by = if (x.statusBy == Repo.name.value) "vous" else x.statusBy
                    Text((if (kind == Status.CART) "Pris par " else "Reporté par ") + by + " · " + hour(x.statusAt), fontSize = 12.sp, color = color)
                }
                WarnButton(x, conflicts, list)
                AskButton(x, list) { ask(x) }
                IconButton(onClick = { Repo.setStatus(list.id, x.id, Status.TODO) }) {
                    if (kind == Status.CART) CartOutIcon("Ressortir ${x.name} du caddie")
                    else Icon(UTurnRight, "Remettre ${x.name} à prendre", tint = LaterOrange)
                }
            }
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
                Text("Image ou PDF")
            }
        }
        error?.let { e -> item { Text(e, color = LaterOrange, fontSize = 12.sp) } }
        item { Text("TICKETS · ${list.tickets.size}", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        if (list.tickets.isEmpty()) item { Text("Aucun ticket.") }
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
    val seenNow by Repo.seen.collectAsState()
    val any = list.questions.any { it.itemId == x.id }
    val n = Repo.unread(list, seenNow).count { it.second == x.id } // seulement les nouveaux messages
    Box(contentAlignment = Alignment.TopEnd) {
        Surface(
            onClick = onClick, shape = CircleShape, border = BorderStroke(1.5.dp, Color(0xFFD9C8EC)),
            color = if (any) Color(0xFFF3ECFA) else MaterialTheme.colorScheme.surface, modifier = Modifier.size(36.dp),
        ) { Box(contentAlignment = Alignment.Center) { Text("?", color = AskViolet, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) } }
        if (n > 0) Badge(containerColor = Color(0xFFD93025)) { Text("$n", color = Color.White) }
    }
}

/** Petit ⚠ sur la ligne d'un produit en double ou touché par deux personnes pendant une coupure : Garder ou Retirer. */
@Composable
private fun WarnButton(x: Item, conflicts: List<Conflict>, list: ListState) {
    val ok by Repo.okAlerts.collectAsState()
    val c = conflicts.firstOrNull { it.itemId == x.id }
    val dups = Repo.duplicates(x, list, ok)
    if (c == null && dups.isEmpty()) return
    val msg = c?.text ?: "En double : ${(listOf(x) + dups).map { it.addedBy.ifBlank { "?" } }.distinct().joinToString(" et ")} l’ont ajouté."
    var show by remember { mutableStateOf(false) }
    Box {
        Surface(onClick = { show = true }, shape = CircleShape, color = WarnBg, modifier = Modifier.padding(end = 4.dp).size(30.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Warning, "Alerte sur ${x.name}", tint = Color(0xFFC2410C), modifier = Modifier.size(16.dp)) }
        }
        DropdownMenu(expanded = show, onDismissRequest = { show = false }) {
            Column(Modifier.widthIn(max = 260.dp).padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(msg, fontSize = 13.sp)
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { Repo.keepAlert(listOf(x.id) + dups.map { it.id }); show = false }) { Text("Garder") }
                    Button(
                        onClick = {
                            Repo.deleteItem(list.id, x.id); Repo.dismissConflict(x.id)
                            if (dups.size == 1) Repo.keepAlert(dups.map { it.id }) // il n'en reste qu'un : plus de doublon
                            show = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB42318)),
                    ) { Text("Retirer") }
                }
            }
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
    // Ouvrir la messagerie = tout est lu ; on encadre ce qui était nouveau à l'ouverture.
    val wasUnread = remember { Repo.unread(list).map { it.first }.toSet() }
    LaunchedEffect(list) { Repo.markSeen(list) }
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
                if (list.questions.isEmpty()) item { Text("Aucune question.") }
                items(list.questions.reversed(), key = { it.id }) { q ->
                    val about = list.item(q.itemId)
                    val fresh = q.id in wasUnread || q.answers.any { Repo.answerKey(q.id, it) in wasUnread }
                    Card(
                        border = if (fresh || (q.itemId != null && q.itemId == itemId)) BorderStroke(1.5.dp, AskViolet) else null,
                        colors = if (fresh) CardDefaults.cardColors(containerColor = Color(0xFFF3ECFA)) else CardDefaults.cardColors(),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (about != null) "À propos de : ${about.name} · ${formatQty(about.qty, about.unit)}" else "Question générale",
                                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (about != null) AskViolet else Color.Gray,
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

// ---------------------------------------------------------------- Icônes maison

/** Flèche de demi-tour : part vers la droite en bas, tourne, revient vers la gauche en haut (U couché). */
private val UTurnRight: ImageVector by lazy {
    ImageVector.Builder("UTurnRight", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString(
                "M5,17.5 H14 A5,5 0 0 0 14,7.5 H5 M8.5,11 L5,7.5 L8.5,4",
            ).toNodes(),
            fill = null,
            stroke = androidx.compose.ui.graphics.SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
    }.build()
}

/** Caddie avec une flèche qui sort (« ressortir du caddie »). */
@Composable
private fun CartOutIcon(desc: String) {
    Box(Modifier.size(28.dp)) {
        Icon(Icons.Filled.ShoppingCart, desc, tint = CartBlue, modifier = Modifier.size(22.dp).align(Alignment.BottomStart))
        Icon(Icons.Filled.NorthEast, null, tint = LaterOrange, modifier = Modifier.size(14.dp).align(Alignment.TopEnd))
    }
}

/** Bulle d'état de connexion (onglet Partager) : même taille, seuls le texte et la couleur changent. */
@Composable
private fun ConnBubble(vias: List<String>) {
    val (txt, bg, fg) = when {
        "à proximité" in vias -> Triple("Proximité", Color(0xFFE8730C), Color.White)
        "par Internet" in vias -> Triple("Internet", Color(0xFF1F9A4A), Color.White)
        else -> Triple("Hors ligne", Color(0xFFEEF0EC), Color(0xFF6B7368))
    }
    Box(Modifier.width(88.dp).height(26.dp).background(bg, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
        Text(txt, color = fg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
