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
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.aspectRatio
import kotlinx.coroutines.CoroutineScope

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

private enum class Tab(val key: String, val icon: ImageVector) {
    LISTS("lists", Icons.Filled.Folder),
    SHARE("share", Icons.Filled.PersonAdd),
    SHOP("shop", Icons.Filled.Checklist),
    LATER("later", Icons.Filled.Schedule),
    CART("cart", Icons.Filled.DoneAll),
    TICKET("ticket", Icons.Filled.PhotoCamera);

    /** Nom de l'onglet (lu par TalkBack et affiché sous le nom de la liste ; la barre n'a que des icônes). */
    fun label(todo: Boolean) = when (this) {
        LISTS -> "Listes"
        SHARE -> "Partager"
        SHOP -> if (todo) "À faire" else "Courses"
        LATER -> "Reportés"
        CART -> if (todo) "Faits" else "Pris"
        TICKET -> "Photos"
    }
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
    val notice by Repo.notice.collectAsState()
    val incoming by Incoming.text.collectAsState()

    var currentId by rememberSaveable { mutableStateOf<String?>(null) }
    var tabKey by rememberSaveable { mutableStateOf(Tab.LISTS.key) }
    var chatOpen by rememberSaveable { mutableStateOf(false) }
    var chatItem by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val list = lists.firstOrNull { it.id == currentId }
    val tab = Tab.entries.firstOrNull { it.key == tabKey } ?: Tab.SHOP
    fun open(id: String) { currentId = id; tabKey = Tab.SHOP.key; chatOpen = false }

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

    val todo = list?.isTodo == true
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    Image(
                        androidx.compose.ui.res.painterResource(fr.pascal.listecourses.R.drawable.logo_synclist), "SyncList",
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp).size(34.dp).clip(RoundedCornerShape(9.dp)),
                    )
                },
                title = {
                    val home = tab == Tab.LISTS || list == null
                    Column {
                        Text(if (home) "SyncList" else Repo.displayName(list!!), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            if (home) "Version ${fr.pascal.listecourses.BuildConfig.VERSION_NAME}"
                            else tab.label(todo) + " · " + if (todo) "To do list" else "Shopping list",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                        )
                    }
                },
                actions = {
                    val seenNow by Repo.seen.collectAsState()
                    if (tab != Tab.LISTS && list != null) IconButton(onClick = { chatItem = null; chatOpen = true }) {
                        val unreadN = Repo.unread(list, seenNow).size
                        BadgedBox(badge = { if (unreadN > 0) Badge(containerColor = Color(0xFFD93025)) { Text("$unreadN", color = Color.White) } }) {
                            Icon(Icons.Filled.QuestionAnswer, "Messages", tint = CartBlue)
                        }
                    } else if (lists.isNotEmpty()) Box {
                        // page Listes : messages non lus de toutes les listes, puis choix de la liste
                        var pick by remember { mutableStateOf(false) }
                        val unread = lists.associate { it.id to Repo.unread(it, seenNow).size }
                        val total = unread.values.sum()
                        IconButton(onClick = { pick = true }) {
                            BadgedBox(badge = { if (total > 0) Badge(containerColor = Color(0xFFD93025)) { Text("$total", color = Color.White) } }) {
                                Icon(Icons.Filled.QuestionAnswer, "Messages de toutes les listes", tint = CartBlue)
                            }
                        }
                        DropdownMenu(expanded = pick, onDismissRequest = { pick = false }) {
                            val withMsg = lists.filter { it.questions.isNotEmpty() }
                                .sortedWith(compareByDescending<ListState> { unread[it.id] ?: 0 }.thenByDescending { l -> l.questions.maxOfOrNull { it.at } ?: 0L })
                            if (withMsg.isEmpty()) DropdownMenuItem(text = { Text("Aucun message pour l’instant") }, onClick = { pick = false }, enabled = false)
                            withMsg.forEach { l ->
                                val n = unread[l.id] ?: 0
                                DropdownMenuItem(
                                    text = { Text(Repo.displayName(l) + if (n > 0) "  ·  $n non lu" + (if (n > 1) "s" else "") else "", fontWeight = if (n > 0) FontWeight.Bold else FontWeight.Normal) },
                                    leadingIcon = { Icon(if (l.isTodo) Icons.Filled.Checklist else Icons.Filled.ShoppingCart, null, tint = CartBlue) },
                                    onClick = { pick = false; currentId = l.id; chatItem = null; chatOpen = true },
                                )
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            // Barre fine : à peine plus haute que les icônes.
            Column(Modifier.background(Color(0xFFF4F6FB))) {
                HorizontalDivider(color = Color(0xFFE1E5EE))
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Tab.entries.forEach { t ->
                        val enabled = t == Tab.LISTS || list != null
                        val on = t == tab
                        val count = when (t) {
                            Tab.SHOP -> list?.todo?.size
                            Tab.LATER -> list?.later?.size
                            Tab.CART -> list?.cart?.size
                            else -> null
                        }
                        Box(
                            Modifier.weight(1f).fillMaxSize().clickable(enabled = enabled, onClickLabel = t.label(todo)) { tabKey = t.key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.size(width = 46.dp, height = 32.dp).background(if (on) Color(0xFFE4E9FA) else Color.Transparent, RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    t.icon, t.label(todo), modifier = Modifier.size(24.dp),
                                    tint = when { on -> CartBlue; enabled -> Color(0xFF5B6276); else -> Color(0xFFC4C8D0) },
                                )
                            }
                            if ((count ?: 0) > 0) Text(
                                "$count", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                                modifier = Modifier.align(Alignment.TopCenter).padding(start = 26.dp, top = 1.dp)
                                    .background(CartBlue, RoundedCornerShape(8.dp)).padding(horizontal = 4.dp),
                            )
                        }
                    }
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
                Tab.SHARE -> ShareScreen(list)
                Tab.SHOP -> if (todo) TodoScreen(list, Status.TODO, listConflicts, ask) else ShopScreen(list, listConflicts, ask) { tabKey = Tab.CART.key }
                Tab.LATER -> if (todo) TodoScreen(list, Status.LATER, listConflicts, ask) else SubList(list, list.later, Status.LATER, listConflicts, ask)
                Tab.CART -> if (todo) TodoScreen(list, Status.CART, listConflicts, ask) else SubList(list, list.cart, Status.CART, listConflicts, ask)
                else -> PhotosScreen(list)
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
            Image(
                androidx.compose.ui.res.painterResource(fr.pascal.listecourses.R.drawable.logo_synclist), "Logo SyncList",
                modifier = Modifier.size(120.dp).clip(RoundedCornerShape(28.dp)),
            )
            Text("SyncList", fontSize = 26.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(n, { n = cap(it) }, label = { Text("Votre prénom") }, singleLine = true, keyboardOptions = CapKb, modifier = Modifier.fillMaxWidth())
            Button(onClick = { Repo.setName(n) }, enabled = n.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Continuer") }
        }
    }
}
// ---------------------------------------------------------------- 1 Listes

@Composable
private fun ListsScreen(lists: List<ListState>, current: ListState?, onOpen: (String) -> kotlin.Unit) {
    val ctx = LocalContext.current
    val layout by Repo.listsLayout.collectAsState()
    var creating by rememberSaveable { mutableStateOf(false) }
    var grouping by rememberSaveable { mutableStateOf(false) }
    val drag = rememberDragState()
    val gdrag = rememberDragState()
    val gap = with(LocalDensity.current) { 8.dp.toPx() }
    val arranged = Repo.arrangeLists(lists, layout)
    val all by rememberUpdatedState(lists)

    Column(Modifier.fillMaxSize()) {
    // Les deux premières lignes restent toujours visibles ; seules les listes défilent.
    Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AddButton("Nouvelle liste") { creating = true }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = { grouping = true }, enabled = lists.isNotEmpty(), modifier = Modifier.weight(1f).height(44.dp),
                border = BorderStroke(1.5.dp, CartBlue), shape = RoundedCornerShape(12.dp),
            ) { Text("+ Groupe", color = CartBlue, fontWeight = FontWeight.Bold) }
            Row(Modifier.weight(1.3f).height(44.dp).background(Color(0xFFE4E9FA), RoundedCornerShape(12.dp)).padding(3.dp)) {
                listOf(false to "Shopping", true to "To do").forEach { (t, l) ->
                    val on = layout.todoFirst == t
                    Box(
                        Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(9.dp)).background(if (on) CartBlue else Color.Transparent)
                            .clickable { Repo.setTodoFirst(t) },
                        contentAlignment = Alignment.Center,
                    ) { Text(l, color = if (on) Color.White else CartBlue, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                }
            }
        }
    }
    HorizontalDivider(color = Color(0xFFE1E5EE))
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (kind in if (layout.todoFirst) listOf("todo", "shop") else listOf("shop", "todo")) {
            val ofKind = arranged.filter { (if (it.isTodo) "todo" else "shop") == kind }
            if (ofKind.isEmpty()) continue
            item(key = "sec:$kind") {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (kind == "todo") Icons.Filled.Checklist else Icons.Filled.ShoppingCart, null, tint = CartBlue, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (kind == "todo") "TO DO" else "SHOPPING", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CartBlue)
                }
            }
            val loose = ofKind.filter { layout.groupOf[it.id] !in layout.groups }
            val looseIds = loose.map { it.id }
            items(loose, key = { it.id }) { l ->
                ListRow(l, l.id == current?.id, drag, gap, layout, onOpen) { d -> Repo.moveList(all, looseIds, l.id, d) }
            }
            val groupsHere = layout.groups.filter { g -> ofKind.any { layout.groupOf[it.id] == g } }
            groupsHere.forEach { g ->
                val inside = ofKind.filter { layout.groupOf[it.id] == g }
                val ids = inside.map { it.id }
                val gk = "$kind:$g"
                item(key = "grp:$gk") {
                    Column(
                        Modifier.fillMaxWidth().dragRow(gdrag, gk).background(Color(0xFFEEF2FC), RoundedCornerShape(14.dp)).padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val shut = g in layout.closed
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DragHandle(gdrag, gk, "le groupe $g", gap, step = { d ->
                                val j = groupsHere.indexOf(g) + d
                                (groupsHere.getOrNull(j)?.let { gdrag.heights["$kind:$it"] } ?: 150) + gap
                            }) { d -> Repo.moveGroup(g, groupsHere, d) }
                            Row(
                                Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { Repo.toggleGroup(g) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Folder, null, tint = CartBlue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("$g · ${inside.size}", fontWeight = FontWeight.Bold, color = CartBlue, modifier = Modifier.weight(1f))
                                Icon(
                                    if (shut) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown,
                                    if (shut) "Déplier $g" else "Replier $g", tint = CartBlue,
                                )
                            }
                        }
                        if (!shut) inside.forEach { l -> key(l.id) {
                            ListRow(l, l.id == current?.id, drag, gap, layout, onOpen) { d -> Repo.moveList(all, ids, l.id, d) }
                        } }
                    }
                }
            }
        }
        if (lists.isEmpty()) item { Text("Aucune liste.", modifier = Modifier.padding(8.dp)) }
    }
    }
    if (creating) NewListDialog(lists, onDone = { creating = false }, onOpen = onOpen)
    if (grouping) GroupDialog(arranged) { grouping = false }
}

@Composable
private fun ListRow(
    l: ListState, on: Boolean, drag: DragState, gap: Float, layout: Repo.ListsLayout,
    onOpen: (String) -> kotlin.Unit, move: (Int) -> Boolean,
) {
    var menu by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) } // rename / group / delete
    var text by remember { mutableStateOf("") }
    val nm = Repo.displayName(l)
    val group = layout.groupOf[l.id]?.takeIf { it in layout.groups }
    Card(
        colors = CardDefaults.cardColors(containerColor = if (on) Color(0xFFE4E9FA) else MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth().dragRow(drag, l.id),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DragHandle(drag, l.id, nm, gap, move = move)
            Box(Modifier.size(36.dp).background(Color(0xFFDCE3F8), RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
                Icon(if (l.isTodo) Icons.Filled.Checklist else Icons.Filled.ShoppingCart, null, tint = CartBlue, modifier = Modifier.size(20.dp))
            }
            Column(Modifier.weight(1f).clickable { onOpen(l.id) }.padding(horizontal = 10.dp, vertical = 12.dp)) {
                Text(nm, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${l.todo.size} " + (if (l.isTodo) "à faire" else "à prendre") + " · " + l.members.filter { it.active }.joinToString(", ") { it.name },
                    fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Gérer $nm") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Renommer") }, leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { menu = false; text = l.name; dialog = "rename" },
                    )
                    layout.groups.filter { it != group }.forEach { g ->
                        DropdownMenuItem(
                            text = { Text("Ranger dans « $g »") }, leadingIcon = { Icon(Icons.Filled.Folder, null) },
                            onClick = { menu = false; Repo.setListGroup(l.id, g) },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Nouveau groupe…") }, leadingIcon = { Icon(Icons.Filled.Add, null) },
                        onClick = { menu = false; text = ""; dialog = "group" },
                    )
                    if (group != null) DropdownMenuItem(
                        text = { Text("Sortir de « $group »") }, leadingIcon = { Icon(Icons.Filled.NorthEast, null) },
                        onClick = { menu = false; Repo.setListGroup(l.id, null) },
                    )
                    DropdownMenuItem(
                        text = { Text("Supprimer", color = Color(0xFFB42318)) }, leadingIcon = { Icon(Icons.Filled.Delete, null, tint = Color(0xFFB42318)) },
                        onClick = { menu = false; dialog = "delete" },
                    )
                }
            }
        }
    }
    when (dialog) {
        "rename", "group" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(if (dialog == "rename") "Renommer la liste" else "Nouveau groupe") },
            text = {
                OutlinedTextField(text, { text = cap(it) }, singleLine = true, keyboardOptions = CapKb, placeholder = { if (dialog == "group") Text("Vacances") })
            },
            confirmButton = {
                Button(enabled = text.isNotBlank(), onClick = {
                    if (dialog == "rename") Repo.rename(l.id, text.trim()) else Repo.setListGroup(l.id, text.trim())
                    dialog = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { dialog = null }) { Text("Annuler") } },
        )
        "delete" -> {
            val shared = l.members.count { it.active } > 1
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Supprimer « $nm » ?") },
                text = { Text(if (shared) "Elle disparaît de ce téléphone ; les autres participants la gardent." else "Elle sera effacée définitivement.") },
                confirmButton = {
                    Button(
                        onClick = { dialog = null; Repo.deleteList(l.id); Sync.listsChanged() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB42318)),
                    ) { Text("Supprimer") }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text("Annuler") } },
            )
        }
    }
}

/** Nouvelle liste : nom, type (Shopping list ou To do list), et éventuellement repartir d'une liste du même type. */
@Composable
private fun NewListDialog(lists: List<ListState>, onDone: () -> kotlin.Unit, onOpen: (String) -> kotlin.Unit) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf<String?>(null) }
    var from by remember { mutableStateOf<String?>(null) }
    var onlyLater by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Nouvelle liste") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = cap(it) }, label = { Text("Nom") }, singleLine = true, keyboardOptions = CapKb, modifier = Modifier.fillMaxWidth())
                TypeChoice("shop", kind == "shop") { kind = "shop"; from = null }
                TypeChoice("todo", kind == "todo") { kind = "todo"; from = null }
                val same = lists.filter { (if (it.isTodo) "todo" else "shop") == kind }
                if (kind != null && same.isNotEmpty()) {
                    Text("Repartir d’une liste (facultatif)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        same.forEach { l ->
                            FilterChip(selected = from == l.id, onClick = { from = if (from == l.id) null else l.id }, label = { Text("${Repo.displayName(l)} (${l.items.size})") })
                        }
                    }
                    same.firstOrNull { it.id == from }?.let { src ->
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = !onlyLater, onClick = { onlyLater = false }, label = { Text("Tous (${src.items.size})") })
                            FilterChip(selected = onlyLater, onClick = { onlyLater = true }, label = { Text("Seulement reportés (${src.later.size})") })
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = kind != null, onClick = {
                val k = kind ?: "shop"
                val id = Repo.createList(name.ifBlank { if (k == "todo") "À faire" else "Courses" }.trim(), from, onlyLater, k)
                Sync.listsChanged()
                onDone()
                onOpen(id)
            }) { Text("Créer") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Annuler") } },
    )
}

@Composable
private fun TypeChoice(kind: String, selected: Boolean, onClick: () -> kotlin.Unit) {
    val todo = kind == "todo"
    Surface(
        onClick = onClick, shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CartBlue else Color(0xFFD5DAE5)),
        color = if (selected) Color(0xFFE4E9FA) else MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(CartBlue, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                Icon(if (todo) Icons.Filled.Checklist else Icons.Filled.ShoppingCart, null, tint = Color.White)
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(if (todo) "To do list" else "Shopping list", fontWeight = FontWeight.Bold)
                Text(
                    if (todo) "Tâches, personne, priorité, date d’objectif." else "Produits, quantités, catégories, code-barres.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** « + Groupe » : un nom, et les listes à y ranger (un groupe sans liste disparaît de lui-même). */
@Composable
private fun GroupDialog(lists: List<ListState>, onDone: () -> kotlin.Unit) {
    var name by remember { mutableStateOf("") }
    var pick by remember { mutableStateOf(setOf<String>()) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Nouveau groupe") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = cap(it) }, label = { Text("Nom du groupe") }, keyboardOptions = CapKb, placeholder = { Text("Vacances") }, singleLine = true)
                Text("Listes à y ranger", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    lists.forEach { l ->
                        FilterChip(selected = l.id in pick, onClick = { pick = if (l.id in pick) pick - l.id else pick + l.id }, label = { Text(Repo.displayName(l)) })
                    }
                }
            }
        },
        confirmButton = {
            Button(enabled = name.isNotBlank() && pick.isNotEmpty(), onClick = { pick.forEach { Repo.setListGroup(it, name.trim()) }; onDone() }) { Text("Créer") }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("Annuler") } },
    )
}

private val NewBg = Color(0xFFFFF3C4)

@Composable
private fun NewTag(by: String) {
    Text(
        "Nouveau" + if (by.isNotBlank() && by != Repo.name.value) " · $by" else "",
        fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF8A6A00),
        // une seule ligne, largeur bornée : sinon, à court de place, l'étiquette s'écrit lettre par lettre en hauteur
        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 6.dp).widthIn(max = 110.dp).background(Color(0xFFFFE58A), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp),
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
                    OutlinedTextField(free, { free = cap(it) }, keyboardOptions = CapKb, placeholder = { Text("Autre nom") }, singleLine = true, modifier = Modifier.weight(1f))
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

/** Gros bouton bleu « Ajouter » / « Nouvelle liste ». */
@Composable
private fun AddButton(label: String, onClick: () -> kotlin.Unit) {
    Button(
        onClick = onClick, modifier = Modifier.fillMaxWidth().height(52.dp),
        colors = ButtonDefaults.buttonColors(containerColor = CartBlue),
    ) {
        Icon(Icons.Filled.Add, null); Spacer(Modifier.width(8.dp)); Text(label, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}
@Composable
private fun UnitPicker(unit: QtyUnit, onPick: (QtyUnit) -> kotlin.Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        QtyUnit.entries.forEach { u -> FilterChip(selected = unit == u, onClick = { onPick(u) }, label = { Text(u.label) }) }
    }
}

private fun detail(x: Item) = formatQty(x.qty, x.unit) + if (x.brand.isNotBlank()) " · " + x.brand.lineSequence().first() else ""

/** Première lettre en majuscule dans les champs à remplir. */
private fun cap(s: String) = s.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.FRANCE) else it.toString() }
private val CapKb = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

@Composable
private fun FieldLabel(t: String) = Text(t, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Fenêtre « Ajouter » (ou « Modifier ») : produit d'une Shopping list ou item d'une To do list, avec photos. */
@Composable
private fun EditDialog(list: ListState, item: Item?, onDone: () -> kotlin.Unit) {
    val listId = list.id
    val todoMode = list.isTodo
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(item?.name ?: "") }
    var brand by remember { mutableStateOf(item?.brand ?: "") }
    var qty by remember { mutableStateOf(item?.let { formatQty(it.qty, it.unit).substringBefore(' ') } ?: "") }
    var unit by remember { mutableStateOf(item?.unit ?: QtyUnit.PIECE) }
    var code by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("") }
    var ray by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    // Shopping list : catégorie choisie (null = automatique)
    var cat by remember { mutableStateOf(item?.let { Repo.categoryOf(it) }) }
    var picking by remember { mutableStateOf(false) }
    val cats by Repo.categories.collectAsState()
    // To do list : personne, priorité, date d'objectif
    val active = list.members.filter { it.active }
    var who by remember { mutableStateOf(item?.assignee?.ifEmpty { null } ?: list.creator.ifEmpty { Repo.deviceId }) }
    var prio by remember { mutableStateOf(item?.prio ?: 2) }
    var due by remember { mutableStateOf(item?.due ?: 0L) }
    var datePick by remember { mutableStateOf(false) }
    // photos ajoutées dans cette fenêtre : enregistrées avec le produit
    val pending = remember { mutableStateListOf<Uri>() }
    var camUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = camUri
        if (ok && u != null) pending.add(u)
    }
    val pickImages = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { us -> pending.addAll(us) }
    val pickDocs = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { us -> pending.addAll(us) }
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
    if (picking) CategoryDialog("Catégorie", cat, cats, onPick = { c -> cat = c; picking = false }) { picking = false }
    if (datePick) {
        val st = rememberDatePickerState(initialSelectedDateMillis = due.takeIf { it > 0 } ?: todayUtc())
        DatePickerDialog(
            onDismissRequest = { datePick = false },
            confirmButton = { TextButton(onClick = { st.selectedDateMillis?.let { due = it }; datePick = false }) { Text("OK") } },
            dismissButton = { TextButton(onClick = { datePick = false }) { Text("Annuler") } },
        ) { DatePicker(st) }
    }
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(if (item == null) "Ajouter" else "Modifier") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = cap(it); query = it }, keyboardOptions = CapKb, label = { Text(if (todoMode) "Item" else "Produit") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    brand, { brand = cap(it); query = it }, keyboardOptions = CapKb, label = { Text("Description") },
                    minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth(),
                )
                // produits déjà utilisés : un appui remplit tout (modifiable ensuite)
                if (item == null && !todoMode) {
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
                                    p.name + (if (p.brand.isNotBlank()) " · ${p.brand.lineSequence().first()}" else ""),
                                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(formatQty(p.qty, p.unit), fontSize = 12.sp, color = Color.Gray)
                            }
                        }
                    }
                }
                if (todoMode) {
                    FieldLabel("Pour")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        active.forEach { m ->
                            FilterChip(
                                selected = who == m.dev, onClick = { who = m.dev }, label = { Text(m.name) },
                                leadingIcon = { Avatar(m.name, memberColor(list, m.dev), 20.dp) },
                            )
                        }
                    }
                    FieldLabel("Priorité")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(3, 2, 1).forEach { p ->
                            val c = prioColor(p); val on = prio == p
                            Surface(
                                onClick = { prio = p }, shape = RoundedCornerShape(10.dp),
                                color = if (on) c else MaterialTheme.colorScheme.surface, border = BorderStroke(1.5.dp, c),
                                modifier = Modifier.weight(1f).height(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(prioName(p), color = if (on) Color.White else c, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    FieldLabel("Date d’objectif")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { datePick = true }) {
                            Icon(Icons.Filled.Event, null); Spacer(Modifier.width(6.dp))
                            Text(if (due == 0L) "Choisir" else dayFmt(due, "dd/MM/yyyy"))
                        }
                        if (due != 0L) TextButton(onClick = { due = 0L }) { Text("Aucune") }
                    }
                } else {
                    OutlinedTextField(qty, { qty = it }, label = { Text("Quantité") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    UnitPicker(unit) { unit = it }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FieldLabel("Catégorie"); Spacer(Modifier.width(8.dp))
                        CategoryChip(cat ?: "Automatique") { picking = true }
                    }
                }
                FieldLabel("Photos et documents")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item?.let { list.photosOf(it.id) }.orEmpty().forEach { t -> PhotoThumb(t, Modifier.size(56.dp)) }
                    pending.forEach { u -> UriThumb(u) }
                    Surface(
                        onClick = {
                            val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
                            val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", File(dir, "photo-${System.currentTimeMillis()}.jpg"))
                            camUri = u
                            takePicture.launch(u)
                        },
                        shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, CartBlue), modifier = Modifier.size(56.dp),
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.PhotoCamera, "Prendre une photo", tint = CartBlue) } }
                    Surface(
                        onClick = { pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, CartBlue), modifier = Modifier.size(56.dp),
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.PhotoLibrary, "Choisir dans la galerie", tint = CartBlue) } }
                    Surface(
                        onClick = { pickDocs.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, CartBlue), modifier = Modifier.size(56.dp),
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.AttachFile, "Joindre un document", tint = CartBlue) } }
                }
                if (item == null && !todoMode) {
                    OutlinedButton(onClick = { scanning = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.QrCodeScanner, null); Spacer(Modifier.width(8.dp)); Text("Scanner un code-barres")
                    }
                    (msg ?: if (source.isNotEmpty()) "Code $code · $source" else null)?.let { Text(it, fontSize = 12.sp) }
                }
                if (item != null) TextButton(onClick = { Repo.deleteItem(listId, item.id); onDone() }) {
                    Text("Supprimer", color = Color(0xFFB42318))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val q = qty.replace(',', '.').toDoubleOrNull() ?: 1.0
                val n = name.trim(); val d = brand.trim()
                if (n.isNotEmpty()) {
                    val info = if (todoMode) Repo.TodoInfo(who, prio, due) else null
                    val id = if (item == null) {
                        if (todoMode) Repo.addItem(listId, n, 1.0, QtyUnit.PIECE, d, todo = info)
                        else Repo.addItem(listId, n, q, unit, d, code, ray).also {
                            if (code.isNotEmpty()) Repo.rememberProduct(listId, Product(code, n, d, q, unit, source.ifEmpty { "saisie" }))
                        }
                    } else {
                        if (todoMode) Repo.editItem(listId, item.id, n, item.qty, item.unit, d, info)
                        else Repo.editItem(listId, item.id, n, q, unit, d)
                        item.id
                    }
                    val c = cat
                    if (!todoMode && c != null && (item == null || c != Repo.categoryOf(item) || n != item.name)) Repo.setCategory(n, c)
                    if (pending.isNotEmpty()) {
                        val us = pending.toList(); val app = ctx.applicationContext
                        CoroutineScope(Dispatchers.IO).launch { us.forEach { importTicket(app, listId, it, "photo", id) } }
                    }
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

/** Coche dans l'esprit du logo SyncList : carré dégradé bleu, coche blanche (à droite de la ligne). */
@Composable
private fun CheckButton(desc: String, onClick: () -> kotlin.Unit) {
    Box(
        Modifier.size(50.dp).clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF5B9BFF), Color(0xFF2A4BC8), Color(0xFF0B1F6E))))
            .clickable(onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.Check, desc, tint = Color.White, modifier = Modifier.size(30.dp)) }
}

/** Bouton « reporter », toujours tout à gauche. */
@Composable
private fun LaterButton(desc: String, onClick: () -> kotlin.Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(14.dp), color = LaterBg, modifier = Modifier.size(50.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Schedule, desc, tint = LaterOrange) }
    }
}

/** Vignette de la première photo liée au produit, s'il y en a une. */
@Composable
private fun PhotoBadge(list: ListState, x: Item) {
    val t = list.photosOf(x.id).lastOrNull() ?: return
    PhotoThumb(t, Modifier.padding(start = 4.dp).size(38.dp))
}

@Composable
private fun ShopScreen(list: ListState, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit, goCart: () -> kotlin.Unit) {
    var editing by remember { mutableStateOf<Item?>(null) }
    var adding by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    val cats by Repo.categories.collectAsState()
    CatList(
        list, "shop", list.todo,
        header = {
            item { AddButton("Ajouter") { adding = true } }
            if (list.todo.isEmpty() && list.cart.isNotEmpty()) item {
                Card {
                    Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tout est pris.", color = CartBlue, fontWeight = FontWeight.Bold)
                        TextButton(onClick = goCart) { Text("Voir les produits pris") }
                    }
                }
            }
        },
        footer = {
            item { OutlinedButton(onClick = { creating = true }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("+ Nouvelle catégorie") } }
        },
    ) { x, handle, isNew ->
        Card(
            colors = CardDefaults.cardColors(containerColor = if (isNew) NewBg else MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, if (isNew) Color(0xFFF2C200) else Color(0xFFE3E6DF)),
        ) {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                // Reporter tout à gauche, coche tout à droite : jamais côte à côte.
                handle()
                LaterButton("Reporter ${x.name}") { Repo.setStatus(list.id, x.id, Status.LATER) }
                PhotoBadge(list, x)
                Column(Modifier.weight(1f).clickable { editing = x }.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(x.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f, fill = false))
                        if (isNew && x.id != Repo.returned.value?.first) NewTag(x.addedBy)
                    }
                    Text(detail(x), fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                WarnButton(x, conflicts, list)
                AskButton(x, list) { ask(x) }
                Spacer(Modifier.width(12.dp))
                CheckButton("Cocher ${x.name} (pris)") { Repo.setStatus(list.id, x.id, Status.CART) }
            }
        }
    }
    editing?.let { EditDialog(list, it) { editing = null } }
    if (adding) EditDialog(list, null) { adding = false }
    if (creating) CategoryDialog("Nouvelle catégorie", null, cats, onlyNew = true, onPick = { c -> Repo.addCategory(c); creating = false }) { creating = false }
}

// ---------------------------------------------------------------- 5 Reportés / 6 Pris

@Composable
private fun SubList(list: ListState, rows: List<Item>, kind: Status, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit) {
    val color = if (kind == Status.CART) CartBlue else LaterOrange
    var editing by remember { mutableStateOf<Item?>(null) }
    CatList(
        list, if (kind == Status.CART) "cart" else "later", rows,
        header = { if (rows.isEmpty()) item { Text(if (kind == Status.CART) "Rien de pris pour l’instant." else "Aucun produit reporté.") } },
    ) { x, handle, _ ->
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, Color(0xFFE3E6DF)),
        ) {
            Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                handle()
                PhotoBadge(list, x)
                Column(Modifier.weight(1f).clickable { editing = x }.padding(horizontal = 6.dp)) {
                    Text(x.name, fontWeight = FontWeight.SemiBold)
                    Text(detail(x), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val by = if (x.statusBy == Repo.name.value) "vous" else x.statusBy
                    Text((if (kind == Status.CART) "Pris par " else "Reporté par ") + by + " · " + hour(x.statusAt), fontSize = 12.sp, color = color)
                }
                WarnButton(x, conflicts, list)
                AskButton(x, list) { ask(x) }
                IconButton(onClick = { Repo.setStatus(list.id, x.id, Status.TODO) }) {
                    Icon(UTurnRight, (if (kind == Status.CART) "Décocher " else "Remettre à prendre ") + x.name, tint = color)
                }
            }
        }
    }
    editing?.let { EditDialog(list, it) { editing = null } }
}

// ---------------------------------------------------------------- To do list : À faire / Reportés / Faits

private val AvatarColors = listOf(CartBlue, Color(0xFFE8730C), Color(0xFF1F9A4A), AskViolet, Color(0xFFB42318), Color(0xFF0E7C86))

private fun memberColor(list: ListState, dev: String) =
    AvatarColors[list.members.indexOfFirst { it.dev == dev }.coerceAtLeast(0) % AvatarColors.size]

private fun assigneeOf(list: ListState, x: Item) = x.assignee.ifEmpty { list.creator }

private fun memberName(list: ListState, dev: String) = list.members.firstOrNull { it.dev == dev }?.name ?: "?"

@Composable
private fun Avatar(name: String, color: Color, size: Dp = 28.dp) {
    Box(Modifier.size(size).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.48f).sp, style = Centered)
    }
}

/** Texte centré au pixel près dans sa bulle (sans la marge de police d'Android). */
private val Centered = androidx.compose.ui.text.TextStyle(
    platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
        androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
    ),
)

/** Personne chargée de l'item : son nom entier, centré dans une bulle de sa couleur. */
@Composable
private fun NamePill(name: String, color: Color) {
    Box(Modifier.height(22.dp).background(color, RoundedCornerShape(11.dp)).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
        Text(name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Centered)
    }
}

/**
 * Regroupement intelligent des dates d'objectif : en retard, puis un groupe par jour pour les 7 jours à venir,
 * puis par semaine (5 semaines), par mois (un an), par année. En retard et sans date restent en tête. Renvoie (ordre, titre).
 */
private fun dueBucket(due: Long, today: Long, lateMatters: Boolean): Pair<Long, String> {
    if (due <= 0) return (Long.MIN_VALUE + 2) to "Sans date"
    val day = 24L * 3600 * 1000
    val utc = java.util.TimeZone.getTimeZone("UTC")
    fun fmt(p: String, t: Long) = java.text.SimpleDateFormat(p, java.util.Locale.FRANCE).apply { timeZone = utc }.format(java.util.Date(t))
        .replaceFirstChar { it.titlecase(java.util.Locale.FRANCE) }
    val d = Math.floorDiv(due - today, day)
    if (d < 0) return if (lateMatters) Long.MIN_VALUE to "En retard" else (Long.MIN_VALUE + 1) to "Date passée"
    if (d == 0L) return due to "Aujourd’hui"
    if (d == 1L) return due to "Demain"
    if (d < 7) return due to fmt("EEEE d MMMM", due)
    val cal = java.util.Calendar.getInstance(utc, java.util.Locale.FRANCE).apply { timeInMillis = due }
    if (d < 35) {
        cal.firstDayOfWeek = java.util.Calendar.MONDAY
        cal.set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.MONDAY)
        val monday = maxOf(cal.timeInMillis, today + 7 * day)
        return monday to "Semaine du " + fmt("d MMMM", cal.timeInMillis).replaceFirstChar { it.lowercase() }
    }
    if (d < 365) {
        cal.set(java.util.Calendar.DAY_OF_MONTH, 1)
        val sameYear = fmt("yyyy", due) == fmt("yyyy", today)
        return cal.timeInMillis to fmt(if (sameYear) "MMMM" else "MMMM yyyy", due)
    }
    cal.set(java.util.Calendar.DAY_OF_YEAR, 1)
    return cal.timeInMillis to fmt("yyyy", due)
}

/** Date d'objectif : jour choisi, gardé à minuit UTC (comme le calendrier le donne). */
private fun dayFmt(t: Long, pattern: String = "dd/MM") =
    java.text.SimpleDateFormat(pattern, java.util.Locale.FRANCE).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date(t))

private fun todayUtc(): Long {
    val c = java.util.Calendar.getInstance()
    val u = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
    u.clear(); u.set(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH))
    return u.timeInMillis
}

private fun localDay(t: Long) = java.text.SimpleDateFormat("dd/MM", java.util.Locale.FRANCE).format(java.util.Date(t))

/** Priorité : Haute en rouge, Normale en orange, Basse en vert. */
private fun prioColor(p: Int) = when (p) { 3 -> Color(0xFFD92D20); 1 -> Color(0xFF1F9A4A); else -> Color(0xFFE8730C) }
private fun prioName(p: Int) = when (p) { 3 -> "Haute"; 1 -> "Basse"; else -> "Normale" }

@Composable
private fun PrioTag(p: Int) {
    Box(Modifier.height(22.dp).background(prioColor(p), RoundedCornerShape(6.dp)).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
        Text(prioName(p), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, style = Centered)
    }
}

@Composable
private fun TodoScreen(list: ListState, status: Status, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit) {
    val rows = list.items.filter { it.status == status }
    var sort by rememberSaveable(status) { mutableStateOf("person") }
    var asc by rememberSaveable(status) { mutableStateOf(true) } // 2e appui sur le même tri : sens inverse
    var editing by remember { mutableStateOf<Item?>(null) }
    var adding by remember { mutableStateOf(false) }
    val ord by Repo.order.collectAsState()
    val arr by Repo.arrivals.collectAsState()
    val hl = Repo.highlighted(arr, rememberNow())
    val drag = rememberDragState()
    val gap = with(LocalDensity.current) { 6.dp.toPx() }
    val today = todayUtc()
    val cur by rememberUpdatedState(list)
    val mine = Repo.mine(list.id, rows, ord)
    val sorted: List<Pair<String, List<Item>>> = when (sort) {
        "date" -> mine.sortedBy { if (it.due > 0) it.due else Long.MAX_VALUE }
            .groupBy { dueBucket(it.due, today, status != Status.CART) }.entries
            .sortedBy { it.key.first }.map { it.key.second to it.value }
        "prio" -> listOf(3 to "Haute", 2 to "Normale", 1 to "Basse").map { (p, l) -> l to mine.filter { it.prio.coerceIn(1, 3) == p } }.filter { it.second.isNotEmpty() }
        else -> mine.groupBy { assigneeOf(list, it) }.entries
            .map { (dev, xs) -> memberName(list, dev) to xs }
            .sortedBy { it.first.lowercase(java.util.Locale.FRANCE) }
    }
    val groups = when {
        asc -> sorted
        // sens inversé par date : « En retard » et « Sans date » restent en tête, puis années, mois, semaines, jours
        sort == "date" -> {
            val head = setOf("En retard", "Date passée", "Sans date")
            sorted.filter { it.first in head } + sorted.filter { it.first !in head }.reversed().map { (t, xs) -> t to xs.reversed() }
        }
        else -> sorted.reversed()
    }
    val canMove = sort != "date" // en tri par date, l'ordre est celui des dates
    LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            val num = SpanStyle(color = CartBlue, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)
            val n = rows.size
            Text(
                buildAnnotatedString {
                    withStyle(num) { append("$n") }
                    append(when (status) { Status.TODO -> " à faire"; Status.LATER -> if (n > 1) " reportés" else " reporté"; else -> if (n > 1) " faits" else " fait" })
                },
                fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
            )
        }
        if (status == Status.TODO) item { AddButton("Ajouter") { adding = true } }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("person" to "Responsable", "date" to "Date", "prio" to "Priorité").forEach { (k, l) ->
                    FilterChip(
                        selected = sort == k,
                        onClick = { if (sort == k) asc = !asc else { sort = k; asc = true } },
                        label = { Text(if (sort == k) l + if (asc) " ↓" else " ↑" else l) },
                    )
                }
            }
        }
        if (rows.isEmpty()) item {
            Text(when (status) { Status.TODO -> "Rien à faire."; Status.LATER -> "Rien de reporté."; else -> "Rien de fait pour l’instant." }, modifier = Modifier.padding(8.dp))
        }
        groups.forEach { (title, xs) ->
            item(key = "h:$title") {
                Text(title.uppercase() + " · " + xs.size, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CartBlue, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
            }
            items(xs, key = { it.id }) { x ->
                val isNew = x.id in hl
                Card(
                    modifier = Modifier.dragRow(drag, x.id),
                    colors = CardDefaults.cardColors(containerColor = if (isNew) NewBg else MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, if (isNew) Color(0xFFF2C200) else Color(0xFFE3E6DF)),
                ) {
                    Row(Modifier.padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        // poignée tout à gauche, puis « reporter »
                        if (canMove) DragHandle(drag, x.id, x.name, gap) { d -> val l = cur; Repo.move(l.id, l.items, xs, x.id, d) }
                        else Spacer(Modifier.width(8.dp))
                        if (status == Status.TODO) LaterButton("Reporter ${x.name}") { Repo.setStatus(list.id, x.id, Status.LATER) }
                        PhotoBadge(list, x)
                        Column(Modifier.weight(1f).clickable { editing = x }.padding(horizontal = 6.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(x.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f, fill = false))
                                if (isNew) NewTag(x.addedBy)
                            }
                            if (x.brand.isNotBlank()) Text(x.brand, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                val dev = assigneeOf(list, x)
                                NamePill(memberName(list, dev), memberColor(list, dev))
                                PrioTag(x.prio)
                                if (x.due > 0) {
                                    val late = status != Status.CART && x.due < today
                                    Text(
                                        if (late) "en retard · ${dayFmt(x.due)}" else "avant le ${dayFmt(x.due)}", fontSize = 12.sp,
                                        color = if (late) Color(0xFFB42318) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (late) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                                if (status != Status.TODO) {
                                    val by = if (x.statusBy == Repo.name.value) "vous" else x.statusBy
                                    Text((if (status == Status.CART) "fait par " else "reporté par ") + by + " le " + localDay(x.statusAt), fontSize = 12.sp,
                                        color = if (status == Status.CART) CartBlue else LaterOrange)
                                }
                            }
                        }
                        WarnButton(x, conflicts, list)
                        AskButton(x, list) { ask(x) }
                        Spacer(Modifier.width(8.dp))
                        if (status == Status.TODO) CheckButton("Marquer ${x.name} comme fait") { Repo.setStatus(list.id, x.id, Status.CART) }
                        else IconButton(onClick = { Repo.setStatus(list.id, x.id, Status.TODO) }) {
                            Icon(UTurnRight, "Remettre ${x.name} à faire", tint = if (status == Status.CART) CartBlue else LaterOrange)
                        }
                    }
                }
            }
        }
    }
    editing?.let { EditDialog(list, it) { editing = null } }
    if (adding) EditDialog(list, null) { adding = false }
}

private fun hour(t: Long) = java.text.SimpleDateFormat("HH:mm", java.util.Locale.FRANCE).format(java.util.Date(t))

// ---------------------------------------------------------------- 7 Photos

@Composable
private fun PhotosScreen(list: ListState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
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

    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            AddButton("Prendre une photo") {
                val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
                val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", File(dir, "photo-${System.currentTimeMillis()}.jpg"))
                camUri = u
                takePicture.launch(u)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.PhotoLibrary, null); Spacer(Modifier.width(6.dp)); Text("Galerie")
                }
                OutlinedButton(onClick = { openDoc.launch(arrayOf("*/*")) }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.AttachFile, null); Spacer(Modifier.width(6.dp)); Text("Document")
                }
            }
        }
        error?.let { e -> item { Text(e, color = LaterOrange, fontSize = 12.sp) } }
        if (list.tickets.isEmpty()) item { Text("Aucune photo.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(list.tickets.reversed().chunked(3), key = { it.first().id }) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { t ->
                    Column(Modifier.weight(1f)) {
                        PhotoThumb(t, Modifier.fillMaxWidth().aspectRatio(1f))
                        val about = list.item(t.item.ifEmpty { null })?.name
                        Text(
                            (about ?: t.fileName.ifBlank { "Photo" }) + " · " + localDay(t.at),
                            fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            fontWeight = if (about != null) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Vignette d'une photo (ou d'un PDF) de la liste ; un appui l'ouvre en grand. */
@Composable
private fun PhotoThumb(t: Ticket, modifier: Modifier) {
    val ctx = LocalContext.current
    val tick by Repo.ticketFiles.collectAsState()
    val file = remember(t.id, tick) { Repo.ticketFile(t.id) }
    val thumb = remember(t.id, tick) {
        if (file == null || !t.mime.startsWith("image")) null else runCatching {
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
        }.getOrNull()
    }
    Box(
        modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFE4E9FA)).clickable(enabled = file != null) {
            val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file!!)
            val i = Intent(Intent.ACTION_VIEW).setDataAndType(u, t.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            runCatching { ctx.startActivity(i) }
        },
        contentAlignment = Alignment.Center,
    ) {
        if (thumb != null) Image(thumb, "Photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else if (!t.mime.startsWith("image")) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Description, null, tint = CartBlue)
            Text(docExt(t.fileName, t.mime), color = CartBlue, fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1)
        }
        else Text("…", color = CartBlue, fontWeight = FontWeight.Bold)
    }
}

/** Vignette d'une photo pas encore enregistrée (fenêtre Ajouter). */
@Composable
private fun UriThumb(u: Uri) {
    val ctx = LocalContext.current
    val bmp = remember(u) {
        runCatching {
            ctx.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 8 }) }?.asImageBitmap()
        }.getOrNull()
    }
    Box(Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFE4E9FA)), contentAlignment = Alignment.Center) {
        if (bmp != null) Image(bmp, "Nouvelle photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else Icon(Icons.Filled.Description, "Document", tint = CartBlue)
    }
}

/** Petite étiquette du type de document (PDF, DOCX…). */
private fun docExt(name: String, mime: String) =
    name.substringAfterLast('.', "").takeIf { it.length in 1..5 }?.uppercase() ?: if (mime == "application/pdf") "PDF" else "DOC"

/** Copie l'image (réduite) ou le PDF dans l'appli et l'ajoute à la liste (liée à [item] s'il est donné). Renvoie un message d'erreur, ou null. */
private fun importTicket(ctx: Context, listId: String, u: Uri, source: String, item: String = ""): String? = runCatching {
    val cr = ctx.contentResolver
    val mime = cr.getType(u) ?: if (source == "file") "application/octet-stream" else "image/jpeg"
    val image = mime.startsWith("image/") && mime != "image/gif" && mime != "image/svg+xml"
    var fileName = if (image) "Photo" else "Document"
    if (source == "file" || !image) cr.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) fileName = c.getString(0) ?: fileName
    }
    if (!image) {
        val bytes = cr.openInputStream(u)!!.use { it.readBytes() }
        if (bytes.size > 10_000_000) return "Document trop gros (10 Mo maximum)."
        Repo.addTicket(listId, source, mime, fileName, bytes, item)
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
        val bmp = cr.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?: return "Image illisible."
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 75, out)
        Repo.addTicket(listId, source, "image/jpeg", if (source == "file") fileName.substringBeforeLast('.') else fileName, out.toByteArray(), item)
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
            onClick = onClick, shape = CircleShape, border = BorderStroke(1.5.dp, Color(0xFFC9D3F2)),
            color = if (any) Color(0xFFE4E9FA) else MaterialTheme.colorScheme.surface, modifier = Modifier.size(36.dp),
        ) { Box(contentAlignment = Alignment.Center) { Text("?", color = CartBlue, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp) } }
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

/** Rappel du produit ou de l'item en tête d'une question : selon le type de liste. */
private fun aboutLine(list: ListState, x: Item): String =
    if (list.isTodo) "À propos de « ${x.name} » · " + memberName(list, assigneeOf(list, x)) + (if (x.due > 0) " · avant le ${dayFmt(x.due)}" else "")
    else "Pour ${x.name} · ${formatQty(x.qty, x.unit)}"

@Composable
private fun ChatScreen(list: ListState, itemId: String?, onClose: () -> kotlin.Unit) {
    val item = list.item(itemId)
    val prefix = item?.let { aboutLine(list, it) + " : " } ?: ""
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
                    Text("Messages", fontWeight = FontWeight.Bold)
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
                        border = if (fresh || (q.itemId != null && q.itemId == itemId)) BorderStroke(1.5.dp, CartBlue) else null,
                        colors = if (fresh) CardDefaults.cardColors(containerColor = Color(0xFFE4E9FA)) else CardDefaults.cardColors(),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (about != null) aboutLine(list, about) else "Question générale",
                                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (about != null) CartBlue else Color.Gray,
                            )
                            Text("${if (q.who == Repo.name.value) "Vous" else q.who} · ${hour(q.at)}", fontSize = 12.sp)
                            Text(q.text, fontWeight = FontWeight.SemiBold)
                            q.answers.forEach { a ->
                                Text("↳ ${if (a.who == Repo.name.value) "Vous" else a.who} : ${a.text}", fontSize = 14.sp, modifier = Modifier.padding(start = 10.dp))
                            }
                            if (replyTo == q.id) Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(reply, { reply = cap(it) }, keyboardOptions = CapKb, placeholder = { Text("Votre réponse") }, modifier = Modifier.weight(1f))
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
                OutlinedTextField(text, { text = it.copy(text = cap(it.text)) }, keyboardOptions = CapKb, placeholder = { Text("Votre question à tous") }, modifier = Modifier.weight(1f))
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
