@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewHeadline
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Menu
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AssistChip
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.pascal.listecourses.data.Categories
import fr.pascal.listecourses.data.Colors
import fr.pascal.listecourses.data.NoteLock
import fr.pascal.listecourses.data.Conflict
import fr.pascal.listecourses.data.Item
import fr.pascal.listecourses.data.ListState
import fr.pascal.listecourses.data.QtyUnit
import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.data.Stores
import fr.pascal.listecourses.data.Status
import fr.pascal.listecourses.data.formatQty
import fr.pascal.listecourses.sync.SyncHub
import fr.pascal.listecourses.data.Product
import fr.pascal.listecourses.data.ProductLookup
import fr.pascal.listecourses.data.Ticket
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.runtime.rememberCoroutineScope
import fr.pascal.listecourses.platform.IoDispatcher
import fr.pascal.listecourses.platform.nowMs
import fr.pascal.listecourses.platform.todayUtcMs
import fr.pascal.listecourses.platform.uriDecode
import fr.pascal.listecourses.resources.Res
import fr.pascal.listecourses.resources.logo_synclist
import org.jetbrains.compose.resources.painterResource
import kotlinx.coroutines.delay
import androidx.compose.ui.focus.focusRequester
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.plus
import kotlinx.datetime.isoDayNumber
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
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

internal val CartBlue = Color(0xFF2A4BC8) // bleu roi
private val LaterOrange = Color(0xFFA4510B)
private val LaterBg = Color(0xFFFDF1E4)
private val AskViolet = Color(0xFF7A3EB1)
private val WarnBg = Color(0xFFFFF4D6)
private val WarnInk = Color(0xFF8A5A00)

private enum class Tab(val key: String, val icon: ImageVector) {
    LISTS("lists", Icons.Filled.Folder),
    SHARE("share", Icons.Filled.PersonAdd),
    SHOP("shop", Icons.Filled.Checklist),
    CART("cart", Icons.Filled.DoneAll),
    LATER("later", Icons.Filled.Schedule),
    TICKET("ticket", Icons.Filled.PhotoCamera);

    /** Nom de l'onglet (lu par TalkBack et affiché sous le nom de la liste ; la barre n'a que des icônes). */
    fun label(todo: Boolean) = when (this) {
        LISTS -> "Listes"
        SHARE -> "Partager"
        SHOP -> if (todo) "À faire" else "Courses"
        LATER -> "Reportés"
        CART -> if (todo) "Faits" else "Pris"
        TICKET -> "Joindre des documents"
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
    // 2.7.11 (Pascal) : écran principal à 4 pages (Listes, Mes cartes, PC, Messagerie) qu'on change par la barre du bas,
    // comme des onglets ; conversation ouverte dans la page Messagerie
    var homeKey by rememberSaveable { mutableStateOf("lists") }
    var msgList by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    val list = lists.firstOrNull { it.id == currentId }
    val rawTab = (Tab.entries.firstOrNull { it.key == tabKey } ?: Tab.SHOP).let { if (it == Tab.LATER && list?.isTodo == true) Tab.SHOP else it }
    // Note (2.6.4) : pas d'onglets, la note s'ouvre en page sur l'écran Listes
    val noteOpen = list?.isNote == true && rawTab != Tab.LISTS
    val tab = if (noteOpen) Tab.LISTS else rawTab
    fun open(id: String) { currentId = id; tabKey = Tab.SHOP.key; chatOpen = false; homeKey = "lists" }

    LaunchedEffect(list == null, currentId) {
        if (currentId != null && list == null) { currentId = null; tabKey = Tab.LISTS.key }
    }
    // 2.7.5 (Pascal) : revenir sur l'écran Listes, c'est sortir de la liste, comme au démarrage
    // (barre du bas : onglets de liste grisés, plus de compteurs)
    LaunchedEffect(tabKey, chatOpen) {
        if (tabKey == Tab.LISTS.key && !chatOpen) currentId = null
    }
    val platform = LocalPlatform.current
    val update by platform.newVersion.collectAsState()
    // Nouvelle version : vérifiée au lancement et toutes les 30 minutes (et au retour dans l'appli, voir le système).
    LaunchedEffect(Unit) { while (true) { platform.checkUpdate(); kotlinx.coroutines.delay(30 * 60_000L) } }
    val updScope = rememberCoroutineScope()
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(60_000); fr.pascal.listecourses.data.ConnLog.tick() } }
    val pendingLayout by Repo.pendingLayout.collectAsState()
    pendingLayout?.let { (lid, o) ->
        val lname = lists.firstOrNull { it.id == lid }?.name ?: "la liste"
        // 2.7.3 : on choisit à l'arrivée de prendre l'organisation et/ou les couleurs (cases à cocher)
        val hasCol = o.has("col")
        var takeOrg by remember(o) { mutableStateOf(true) }
        var takeCol by remember(o) { mutableStateOf(hasCol) }
        AlertDialog(
            onDismissRequest = {},
            title = {
                DialogHead("${o.optString("who")} diffuse son organisation de « $lname »", { Repo.answerLayout(false) },
                    { Repo.answerLayout(true, takeOrg, takeCol) }, takeOrg || takeCol, okLabel = "Accepter")
            },
            text = {
                Column {
                    Row(Modifier.fillMaxWidth().clickable { takeOrg = !takeOrg }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(takeOrg, { takeOrg = it })
                        Column { Text("Organisation"); Text("Catégories, leur ordre, ordre des produits", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    if (hasCol) Row(Modifier.fillMaxWidth().clickable { takeCol = !takeCol }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(takeCol, { takeCol = it })
                        Column { Text("Couleurs"); Text("De la liste, des produits et des catégories", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            },
            confirmButton = {},
        )
    }
    LaunchedEffect(notice) {
        notice?.let { snackbar.showSnackbar(it); Repo.notice.value = null }
    }
    // cartes de fidélité reçues (lien « …/carte#… ») : à confirmer avant de les ajouter
    var receivedCards by remember { mutableStateOf<List<fr.pascal.listecourses.data.LoyaltyCard>?>(null) }
    LaunchedEffect(incoming) {
        val t = incoming ?: return@LaunchedEffect
        Incoming.text.value = null
        if (t.contains("carte#")) {
            val cs = fr.pascal.listecourses.data.Cards.parseLink(t)
            if (cs != null) receivedCards = cs else snackbar.showSnackbar("Pas de carte dans ce message.")
            return@LaunchedEffect
        }
        val id = Repo.joinFromText(t)
        if (id != null) {
            platform.listsChanged()
            open(id)
            snackbar.showSnackbar("Liste rejointe.")
        } else snackbar.showSnackbar("Pas d’invitation dans ce message.")
    }

    // cartes reçues : aspect à reprendre / cartes à ajouter, à cocher (2.7.2)
    receivedCards?.let { cs -> ReceivedCardsDialog(cs) { msg -> receivedCards = null; if (msg != null) Repo.notice.value = msg } }
    val offer by Incoming.offer.collectAsState()
    offer?.takeIf { it.contains("carte#") }?.let { t -> Incoming.offer.value = null; Incoming.text.value = t }
    offer?.takeIf { !it.contains("carte#") }?.let { t ->
        val nm = Regex("rejoindre#[A-Za-z0-9-]+\\.[A-Za-z0-9]+\\.?(\\S*)").find(t)?.groupValues?.get(1)
            ?.let { runCatching { uriDecode(it) }.getOrNull() }?.takeIf { it.isNotBlank() }
        AlertDialog(
            onDismissRequest = { Incoming.offer.value = null },
            title = { Text("Invitation copiée") },
            text = { Text(if (nm != null) "Rejoindre la liste « $nm » ?" else "Rejoindre cette liste ?") },
            confirmButton = { OkButton(onClick = { Incoming.offer.value = null; Incoming.text.value = t }) { Text("Rejoindre") } },
            dismissButton = { TextButton(onClick = { Incoming.offer.value = null }) { Text("Non") } },
        )
    }

    if (chatOpen && list != null) {
        SystemBack { chatOpen = false; chatItem = null }
        ChatScreen(list, chatItem, onClose = { chatOpen = false; chatItem = null })
        return
    }
    var aboutOpen by remember { mutableStateOf(false) }
    var backupOpen by remember { mutableStateOf(false) }
    if (backupOpen) {
        SystemBack { backupOpen = false }
        BackupScreen(onClose = { backupOpen = false })
        return
    }
    if (aboutOpen) {
        SystemBack { aboutOpen = false }
        AboutScreen(platform.version, onClose = { aboutOpen = false }, onBackup = { backupOpen = true })
        return
    }
    // mot de passe de sauvegarde : demandé une fois au lancement (« Plus tard » : redemandé une semaine après)
    var askBackupPw by remember { mutableStateOf(fr.pascal.listecourses.data.Backup.shouldAsk()) }
    if (askBackupPw) BackupPasswordDialog(first = true, change = false, onDismiss = { askBackupPw = false }) {
        askBackupPw = false
        updScope.launch { fr.pascal.listecourses.data.Backup.backupNow(auto = true) }
    }
    val pcLinked by fr.pascal.listecourses.data.PcLink.linked.collectAsState()
    LaunchedEffect(pcLinked) {
        pcLinked?.let { fr.pascal.listecourses.data.PcLink.linked.value = null; snackbar.showSnackbar("PC relié ($it).") }
    }
    // carte de fidélité en plein écran (caisse) et portefeuille « Mes cartes »
    var showCard by rememberSaveable { mutableStateOf<String?>(null) }
    showCard?.let { id ->
        SystemBack { showCard = null }
        CardShowScreen(id, onClose = { showCard = null })
        return
    }

    // fiche Note (2.6.4) : vraie page de l'appli comme Mes cartes, pas une fenêtre par-dessus,
    // pour que le bouton Valider reste au-dessus de la barre de navigation du téléphone (2.6.5)
    var newNoteOpen by NewNote
    if (newNoteOpen || noteOpen) {
        val closeNote = { if (newNoteOpen) newNoteOpen = false else tabKey = Tab.LISTS.key }
        SystemBack { closeNote() }
        NotePage(if (newNoteOpen) null else list, onClose = closeNote, onChat = { chatItem = null; chatOpen = true })
        return
    }
    // partage d'une note (menu ⋮ de la note, 2.6.6)
    var noteShare by NoteShare
    lists.firstOrNull { it.id == noteShare }?.let { l ->
        SystemBack { noteShare = null }
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.systemBars)) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CloseX({ noteShare = null })
                Spacer(Modifier.width(6.dp))
                Text("Partager « ${Repo.displayName(l)} »", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            ShareScreen(l)
        }
        return
    }
    // « Ticket lu » (2.7.6) : vraie page, pour que « Tout accepter » reste au-dessus de la barre du téléphone
    val receiptReq by ReceiptReview
    receiptReq?.let { rq ->
        SystemBack { ReceiptReview.value = null }
        ReceiptPage(rq) { ReceiptReview.value = null }
        return
    }
    // page Notes (2.6.6) : ouverte par la ligne « Notes : N » de l'écran Listes
    var notesOpen by NotesOpen
    if (notesOpen) {
        val closeNotes = { notesOpen = false; NoteCards.value = false }
        SystemBack { closeNotes() }
        val notesRead by Repo.notesRead.collectAsState()
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).windowInsetsPadding(WindowInsets.systemBars).imePadding()) {
            Row(Modifier.fillMaxWidth().background(Color.White).padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = closeNotes) { Icon(Icons.Filled.ArrowBack, "Retour aux listes", tint = CartBlue) }
                Text("Notes", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TopCounter(lists.count { it.isNote && Repo.noteUnread(it, notesRead) }, "à lire")
            }
            ListsScreen(lists, null, onOpen = { open(it) }, notesOnly = true)
        }
        return
    }

    // 2.7.11 : pages Mes cartes, PC et Messagerie de l'écran principal : même haut (« ListUp · page ») et même barre du bas
    // que Listes, sans fenêtre ni flèche ; le retour du téléphone ramène sur Listes (puis quitte l'appli)
    if ((tab == Tab.LISTS || list == null) && homeKey != "lists") {
        SystemBack { if (homeKey == "msg" && msgList != null) msgList = null else homeKey = "lists" }
        val bar: @Composable () -> kotlin.Unit = {
            HomeBar(homeKey, lists) { k -> if (k == "msg" && homeKey == "msg") msgList = null; homeKey = k }
        }
        val onLogo = { aboutOpen = true }
        when (homeKey) {
            "cards" -> CardsScreen(
                onShow = { showCard = it },
                top = { actions -> HomeTop("Mes cartes", onLogo, actions) },
                bottom = bar,
            )
            "pc" -> HomeFrame({ HomeTop("Relier un PC", onLogo) }, bar, snackbar) { PcScreen() }
            else -> HomeFrame({ HomeTop("Messagerie", onLogo) }, bar, snackbar) {
                val ml = lists.firstOrNull { it.id == msgList }
                if (ml != null) ChatScreen(ml, null, onClose = { msgList = null }, onAll = { msgList = null })
                else ConversationsPage(lists) { msgList = it }
            }
        }
        return
    }

    val todo = list?.isTodo == true
    // dans une liste, le retour du téléphone revient à l'écran Listes
    SystemBack(enabled = list != null && tab != Tab.LISTS) { tabKey = Tab.LISTS.key }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    val homeTab = tab == Tab.LISTS || list == null
                    Image(
                        painterResource(Res.drawable.logo_synclist), "ListUp",
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp).size(34.dp).clip(RoundedCornerShape(9.dp))
                            .then(if (homeTab) Modifier.clickable { aboutOpen = true } else Modifier),
                    )
                },
                title = {
                    val home = tab == Tab.LISTS || list == null
                    Column {
                        Text(if (home) "ListUp" else Repo.displayName(list!!), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        // écran Listes : plus de numéro de version sous « ListUp » (il reste dans À propos)
                        if (!home) Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!todo && list!!.store.isNotEmpty()) { StorePill(list.store); Spacer(Modifier.width(6.dp)) }
                            Text(
                                tab.label(todo),
                                fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1,
                            )
                        }
                    }
                },
                actions = {
                    val seenNow by Repo.seen.collectAsState()
                    if (list != null && tab in setOf(Tab.SHOP, Tab.LATER, Tab.CART)) StoreCardButton(list) { showCard = it }
                    // To do / Action liste (2.6.2, option B de Pascal) : compteur tout en haut à droite,
                    // chiffre au-dessus du mot ; la messagerie, s'il y en a une, reste encore plus à droite
                    if (list != null && todo && tab in setOf(Tab.SHOP, Tab.CART)) {
                        val n = if (tab == Tab.SHOP) list.todo.size else list.cart.size
                        TopCounter(n, if (tab == Tab.SHOP) "à faire" else if (n > 1) "faits" else "fait",
                            Modifier.padding(end = if (isShared(list)) 0.dp else 12.dp))
                    }
                    if (tab != Tab.LISTS && list != null) {
                        // messagerie seulement si la liste est partagée avec une autre personne
                        if (isShared(list)) IconButton(onClick = { chatItem = null; chatOpen = true }) {
                            val unreadN = Repo.unread(list, seenNow).size
                            BadgedBox(badge = { if (unreadN > 0) Badge(containerColor = Color(0xFFD93025)) { Text("$unreadN", color = Color.White) } }) {
                                Icon(Icons.Filled.QuestionAnswer, "Messages", tint = CartBlue)
                            }
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (tab == Tab.LISTS || list == null) HomeBar(homeKey, lists) { k -> msgList = null; homeKey = k }
            // Barre fine : à peine plus haute que les icônes.
            else Column(Modifier.background(Color(0xFFF4F6FB))) {
                HorizontalDivider(color = Color(0xFFE1E5EE))
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 2.7.7 (Pascal) : écran Listes = onglet Listes, puis Mes cartes, PC et Messagerie (plus d'onglets gris)
                    val home = tab == Tab.LISTS || list == null
                    // To do / Action liste : pas d'onglet Reportés (reporter = changer date et priorité)
                    Tab.entries.filter { !(todo && it == Tab.LATER) && (!home || it == Tab.LISTS) }.forEach { t ->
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
                                "$count", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF1FA)),
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp).fillMaxWidth(),
                ) {
                    val prog by platform.updateProgress.collectAsState()
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Nouvelle version $v disponible", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        if (prog == null) OkButton(onClick = { platform.installUpdate(updScope) }) { Text("Mettre à jour") }
                    }
                    prog?.let { p -> LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 10.dp)) }
                }
            }
            val listConflicts = conflicts.filter { it.listId == list?.id }
            val ask: (Item) -> kotlin.Unit = { chatItem = it.id; chatOpen = true }
            if (tab == Tab.LISTS || list == null) ListsScreen(lists, list, onOpen = { open(it) })
            if (tab != Tab.LISTS && list != null) when (tab) {
                Tab.SHARE -> ShareScreen(list)
                Tab.SHOP -> if (todo) TodoScreen(list, Status.TODO, listConflicts, ask) else ShopScreen(list, listConflicts, ask) { tabKey = Tab.CART.key }
                Tab.LATER -> if (todo) TodoScreen(list, Status.TODO, listConflicts, ask) else SubList(list, list.later, Status.LATER, listConflicts, ask)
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
                painterResource(Res.drawable.logo_synclist), "Logo ListUp",
                modifier = Modifier.size(120.dp).clip(RoundedCornerShape(28.dp)),
            )
            Text("ListUp", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(n, { n = cap(it) }, label = { Text("Votre prénom") }, singleLine = true, keyboardOptions = CapKb, modifier = Modifier.fillMaxWidth())
            GradientButton(onClick = { Repo.setName(n) }, enabled = n.isNotBlank(), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Continuer", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
// ---------------------------------------------------------------- 1 Listes

@Composable
private fun ListsScreen(lists: List<ListState>, current: ListState?, onOpen: (String) -> kotlin.Unit, notesOnly: Boolean = false) {
    val platform = LocalPlatform.current
    val layout by Repo.listsLayout.collectAsState()
    var creating by rememberSaveable { mutableStateOf(false) }
    // Notes : titres seuls par défaut, remis à chaque retour sur l'écran Listes ; recherche dans les notes
    var noteCards by NoteCards
    // la recherche est gardée quand on ouvre une note et qu'on revient
    var noteQuery by NoteQuery
    var noteSort by NoteSort
    var occIdx by NoteOcc
    val notesRead by Repo.notesRead.collectAsState()
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // bouton de type touché : remonter tout en haut, jusqu'à l'étiquette de la section (2.6.7)
    LaunchedEffect(layout.first) { if (!notesOnly) listState.scrollToItem(0) }
    val drag = rememberDragState()
    val gdrag = rememberDragState()
    val gap = with(LocalDensity.current) { 8.dp.toPx() }
    val arranged = Repo.arrangeLists(lists, layout).filter { !notesOnly || it.isNote }
    val all by rememberUpdatedState(lists)
    // listes qui viennent de sortir d'un groupe : surlignées quelques minutes
    var flash by remember { mutableStateOf(mapOf<String, Long>()) }
    LaunchedEffect(flash) { if (flash.isNotEmpty()) { delay(5 * 60_000L); flash = flash.filterValues { nowMs() - it < 5 * 60_000L } } }
    fun freed(ids: List<String>) { val t = nowMs(); flash = flash + ids.associateWith { t } }
    var groupMenu by remember { mutableStateOf<String?>(null) }
    var groupDialog by remember { mutableStateOf<Pair<String, String>?>(null) } // (action, groupe) : rename / delete
    var groupText by remember { mutableStateOf("") }
    // appui long sur l'étiquette d'une section (Shopping, To do, Action, Notes) : couleur de toutes ses listes (2.7.2)
    var sectionColor by remember { mutableStateOf<String?>(null) }
    var sectionDelete by remember { mutableStateOf<String?>(null) } // 2.7.7 : supprimer les listes d'une section
    // page Notes : notes dans l'ordre affiché (tri, sans groupe d'abord puis groupes), et leurs occurrences du mot cherché
    fun sortNotes(ns: List<ListState>) = when (noteSort) {
        "unread" -> ns.sortedBy { !Repo.noteUnread(it, notesRead) }
        "read" -> ns.sortedBy { Repo.noteUnread(it, notesRead) }
        else -> ns
    }
    val shownNotes = if (!notesOnly) emptyList() else {
        val hits = sortNotes(arranged.filter { noteHit(it, noteQuery) })
        hits.filter { layout.groupOf[it.id] !in layout.groups } +
            layout.groups.flatMap { g -> hits.filter { layout.groupOf[it.id] == g } }
    }
    val noteOccs = if (noteQuery.isBlank()) emptyList() else shownNotes.flatMap { occurrences(it, noteQuery) }
    val curOcc = noteOccs.getOrNull(occIdx.coerceIn(0, (noteOccs.size - 1).coerceAtLeast(0)))
    // occurrence suivante : la liste défile jusqu'à sa note (ou à son groupe)
    LaunchedEffect(curOcc) {
        val c = curOcc ?: return@LaunchedEffect
        val n = shownNotes.firstOrNull { it.id == c.note } ?: return@LaunchedEffect
        val loose = shownNotes.filter { layout.groupOf[it.id] !in layout.groups }
        val gs = layout.groups.filter { g -> shownNotes.any { layout.groupOf[it.id] == g } }
        val i = loose.indexOf(n).takeIf { it >= 0 } ?: (loose.size + gs.indexOf(layout.groupOf[n.id]))
        if (i >= 0) listState.animateScrollToItem(i)
    }

    Column(Modifier.fillMaxSize()) {
    // Les deux premières lignes restent toujours visibles ; seules les listes défilent.
    Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // 2.7.7 (Pascal) : le gros bouton dit ce qu'il crée, selon le type choisi juste en dessous
        if (notesOnly || layout.first == "note") AddButton("Note") { NewNote.value = true }
        else AddButton(when (layout.first) { "todo" -> "To do list"; "action" -> "Action list"; else -> "Shopping list" }) { creating = true }
        if (notesOnly) {
            NoteTools(noteQuery, { noteQuery = it; occIdx = 0 }, noteCards, { noteCards = it }, null)
            NoteSorts(noteSort) { noteSort = it }
            val inNotes = noteOccs.map { it.note }.distinct().size
            if (noteOccs.isNotEmpty()) OccBar(
                " · dans $inNotes note" + if (inNotes > 1) "s" else "",
                occIdx.coerceIn(0, noteOccs.size - 1), noteOccs.size, onMove = { d -> occIdx = (occIdx.coerceIn(0, noteOccs.size - 1) + d).mod(noteOccs.size) },
            )
        }
        // 2.7.4 : plus de bouton « + Groupe » (un groupe se crée par le menu ⋮ d'une liste : « Nouveau groupe… ») ;
        // les boutons de type prennent toute la largeur
        if (!notesOnly) Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).height(RowBtn).background(Color(0xFFE4E9FA), RoundedCornerShape(12.dp)).padding(3.dp)) {
                // type touché = section en tête ; les deux autres suivent
                KINDS.forEach { k ->
                    val on = layout.first == k
                    Box(
                        Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(9.dp)).background(if (on) CartBlue else Color.Transparent)
                            .clickable { Repo.setFirstKind(k) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(kindIcon(k), kindTitle(k) + " en premier", tint = if (on) Color.White else CartBlue, modifier = Modifier.size(RowIcon)) }
                }
            }
        }
    }
    HorizontalDivider(color = Color(0xFFE1E5EE))
    LazyColumn(Modifier.weight(1f), state = listState, contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val kinds = if (notesOnly) listOf("note") else listOf(layout.first) + KINDS.filter { it != layout.first }
        for (kind in kinds) {
            val allOfKind = arranged.filter { it.kindKey == kind }
            val isNotes = kind == "note"
            // écran Listes (2.6.6) : la section Notes n'est qu'une ligne « Notes : N », qui ouvre la page Notes
            if (isNotes && !notesOnly) {
                if (allOfKind.isEmpty() && layout.first != "note") continue
                item(key = "sec:note") { SectionLabel(kind, allOfKind.size, { sectionColor = it }, { sectionDelete = it }) }
                item(key = "notes:entry") { NotesEntry(allOfKind.size, allOfKind.count { Repo.noteUnread(it, notesRead) }, onColor = { sectionColor = "note" }) { NotesOpen.value = true } }
                continue
            }
            if (allOfKind.isEmpty()) continue
            val searching = isNotes && (noteQuery.isNotBlank() || noteSort != "mine")
            val ofKind = if (isNotes && notesOnly) shownNotes else allOfKind
            if (!notesOnly) item(key = "sec:$kind") {
                SectionLabel(kind, allOfKind.size, { sectionColor = it }, { sectionDelete = it }) {
                    if (isNotes) TopCounter(allOfKind.count { Repo.noteUnread(it, notesRead) }, "à lire")
                }
            }
            fun row(l: ListState, can: (Int) -> Boolean, move: (Int) -> Boolean): @Composable () -> kotlin.Unit = {
                if (isNotes) NoteRow(l, noteCards, noteQuery.trim(), Repo.noteUnread(l, notesRead), drag, gap, layout, onOpen, flash = l.id in flash, cur = curOcc?.takeIf { it.note == l.id }, can = can, move = move)
                else ListRow(l, l.id == current?.id, drag, gap, layout, onOpen, flash = l.id in flash, can = can, move = move)
            }
            val loose = ofKind.filter { layout.groupOf[it.id] !in layout.groups }
            val looseIds = loose.map { it.id }
            items(loose, key = { it.id }) { l ->
                val r = row(l, { d -> !searching && looseIds.indexOf(l.id) + d in looseIds.indices }) { d -> !searching && Repo.moveList(all, looseIds, l.id, d) }
                r()
            }
            val groupsHere = layout.groups.filter { g -> ofKind.any { layout.groupOf[it.id] == g } }
            groupsHere.forEach { g ->
                val inside = ofKind.filter { layout.groupOf[it.id] == g }
                val ids = inside.map { it.id }
                val gk = "$kind:$g"
                item(key = "grp:$gk") {
                    Column(
                        Modifier.fillMaxWidth().dragRow(gdrag, gk).background(Color(0xFFEEF2FC), RoundedCornerShape(14.dp)).padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val shut = g in layout.closed && !searching
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DragHandle(gdrag, gk, "le groupe $g", gap, step = { d ->
                                val j = groupsHere.indexOf(g) + d
                                (groupsHere.getOrNull(j)?.let { gdrag.heights["$kind:$it"] } ?: 150) + gap
                            }, can = { d -> groupsHere.indexOf(g) + d in groupsHere.indices }) { d -> Repo.moveGroup(g, groupsHere, d) }
                            Row(
                                Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable { Repo.toggleGroup(g) }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Filled.Folder, null, tint = CartBlue, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("$g · ${inside.size}", fontWeight = FontWeight.SemiBold, color = CartBlue, modifier = Modifier.weight(1f))
                                Icon(
                                    if (shut) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown,
                                    if (shut) "Déplier $g" else "Replier $g", tint = CartBlue,
                                )
                            }
                            Box {
                                IconButton(onClick = { groupMenu = g }, modifier = Modifier.size(RowBtn)) {
                                    Icon(Icons.Filled.MoreHoriz, "Gérer le groupe $g", tint = CartBlue, modifier = Modifier.size(RowIcon))
                                }
                                DropdownMenu(expanded = groupMenu == g, onDismissRequest = { groupMenu = null }) {
                                    DropdownMenuItem(
                                        text = { Text("Renommer") }, leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                        onClick = { groupMenu = null; groupText = g; groupDialog = "rename" to g },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Couleur") }, leadingIcon = { ColorDot() },
                                        onClick = { groupMenu = null; groupDialog = "color" to g },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Supprimer le groupe", color = Color(0xFFB42318)) },
                                        leadingIcon = { Icon(Icons.Filled.Delete, null, tint = Color(0xFFB42318)) },
                                        onClick = { groupMenu = null; groupDialog = "delete" to g },
                                    )
                                }
                            }
                        }
                        // listes du groupe décalées vers la droite ; glisser la première vers le haut
                        // ou la dernière vers le bas la sort du groupe
                        if (!shut) inside.forEach { l -> key(l.id) {
                            Box(Modifier.padding(start = 24.dp)) {
                                val r = row(l, { !searching }) { d ->
                                    !searching && (Repo.moveList(all, ids, l.id, d) || run { Repo.setListGroup(l.id, null); freed(listOf(l.id)); drag.id = null; drag.y = 0f; false })
                                }
                                r()
                            }
                        } }
                    }
                }
            }
        }
        if (arranged.isEmpty()) item { Text(if (notesOnly) "Aucune note." else "Aucune liste.", modifier = Modifier.padding(8.dp)) }
    }
    }
    if (creating) NewListDialog(lists, layout.first, onDone = { creating = false }, onOpen = onOpen)
    sectionColor?.let { k ->
        ColorDialog("Couleur · ${kindTitle(k)}", Colors.of(Colors.sectionKey(k)), onPick = { c ->
            // toutes les listes de la section la prennent : leurs couleurs propres sont retirées
            // (Notes, 2.7.4 : seule l'étiquette Notes prend la couleur, les notes gardent la leur)
            if (k != "note") lists.filter { it.kindKey == k }.forEach { Colors.set(Colors.listKey(it.id), null) }
            Colors.set(Colors.sectionKey(k), c)
            sectionColor = null
        }) { sectionColor = null }
    }
    sectionDelete?.let { k ->
        // 2.7.7 : l'étiquette ne se supprime jamais ; seulement toutes les listes de la section
        val xs = lists.filter { it.kindKey == k }
        val n = xs.size
        val word = if (k == "note") "note" else "liste"
        val what = if (n > 1) "les $n ${word}s" else "la $word"
        val shared = xs.filter { l -> l.members.count { it.active } > 1 }
        val alone = xs - shared.toSet()
        ConfirmSeparatorDelete(
            "Supprimer " + what + " " + kindTitle(k) + " ?", null,
            "" to listOfNotNull(
                "L’étiquette ${kindTitle(k)} reste.",
                shared.takeIf { it.isNotEmpty() }?.let { r -> r.joinToString(", ") { Repo.displayName(it) } + " : partagée" + (if (r.size > 1) "s" else "") + ", vous vous désinscrivez, les autres " + (if (r.size > 1) "les" else "la") + " gardent." },
                alone.takeIf { it.isNotEmpty() }?.let { r -> r.joinToString(", ") { Repo.displayName(it) } + " : effacée" + (if (r.size > 1) "s" else "") + " définitivement." },
            ).joinToString("\n"),
            yes = "Supprimer " + what,
            onYes = { sectionDelete = null; xs.forEach { Repo.deleteList(it.id) }; platform.listsChanged() },
            onNo = { sectionDelete = null },
        )
    }
    groupDialog?.let { (action, g) ->
        val inside = arranged.filter { layout.groupOf[it.id] == g }
        // couleur d'un groupe : toutes ses listes la prennent, pas le titre (2.6.8)
        if (action == "color") ColorDialog("Couleur du groupe « $g »", Colors.of(Colors.groupKey(g)), onPick = { Colors.set(Colors.groupKey(g), it); groupDialog = null }) { groupDialog = null }
        else if (action == "delete") {
            // 2.7.7 : seulement le groupe (listes gardées, hors groupe) ou le groupe et ses listes
            val n = inside.size
            val word = if (inside.all { it.isNote }) "note" else "liste"
            val names = inside.joinToString(", ") { Repo.displayName(it) }
            val shared = inside.filter { l -> l.members.count { it.active } > 1 }
            ConfirmSeparatorDelete(
                "Supprimer le groupe « $g » ?",
                if (n == 0) null else "Seulement le groupe" to "$names : " + (if (n > 1) "restent, hors groupe." else "reste, hors groupe."),
                if (n == 0) "" to "Ce groupe est vide."
                else ("Le groupe et " + (if (n > 1) "ses $n ${word}s" else "sa $word")) to
                    (if (shared.isEmpty()) "$names : effacée" + (if (n > 1) "s" else "") + " définitivement."
                    else shared.joinToString(", ") { Repo.displayName(it) } + " : partagée" + (if (shared.size > 1) "s" else "") +
                        ", vous vous désinscrivez, les autres la gardent." +
                        (inside - shared.toSet()).takeIf { it.isNotEmpty() }?.let { r -> " " + r.joinToString(", ") { Repo.displayName(it) } + " : effacée" + (if (r.size > 1) "s." else ".") }.orEmpty()),
                onYes = { all ->
                    groupDialog = null
                    if (all && n > 0) { Repo.deleteGroupWithLists(g); platform.listsChanged() } else freed(Repo.deleteGroup(g))
                },
                onNo = { groupDialog = null },
            )
        } else AlertDialog(
            onDismissRequest = { groupDialog = null },
            title = { DialogHead("Renommer le groupe", { groupDialog = null }, { Repo.renameGroup(g, groupText); groupDialog = null }, groupText.isNotBlank()) },
            text = { OutlinedTextField(groupText, { groupText = cap(it) }, singleLine = true, keyboardOptions = CapKb) },
            confirmButton = {},
        )
    }
}

@Composable
private fun ListRow(
    l: ListState, on: Boolean, drag: DragState, gap: Float, layout: Repo.ListsLayout,
    onOpen: (String) -> kotlin.Unit, flash: Boolean = false, can: (Int) -> Boolean = { true }, move: (Int) -> Boolean,
) {
    val platform = LocalPlatform.current
    var menu by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) } // rename / group / delete
    var text by remember { mutableStateOf("") }
    val nm = Repo.displayName(l)
    val group = layout.groupOf[l.id]?.takeIf { it in layout.groups }
    val colors by rememberColors()
    val tint = listTint(l, group, colors)
    Card(
        colors = CardDefaults.cardColors(containerColor = if (flash) NewBg else if (tint != null) pale(tint) else if (on) Color(0xFFE4E9FA) else MaterialTheme.colorScheme.surfaceVariant),
        border = if (flash) BorderStroke(1.dp, Color(0xFFF2C200)) else null,
        modifier = Modifier.fillMaxWidth().dragRow(drag, l.id),
    ) {
        Row(Modifier.tintBar(tint), verticalAlignment = Alignment.CenterVertically) {
            DragHandle(drag, l.id, nm, gap, can = can, move = move)
            val logo = !l.isTodo && Stores.find(l.store) != null
            Box(
                // 2.7.9 (Pascal) : icône de type posée sur la couleur de la ligne, sans carré ; les logos gardent le leur
                Modifier.size(RowBtn).background(if (logo) Color.White else Color.Transparent, RowBtnShape)
                    .then(if (logo) Modifier.border(1.dp, Color(0xFFE3E6DF), RowBtnShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                // logo du magasin à la place du caddie (Shopping list avec une enseigne connue)
                if (logo) StoreLogo(l.store, 34.dp) {}
                else Icon(kindIcon(l.kindKey), null, tint = CartBlue, modifier = Modifier.size(RowIcon))
            }
            Column(Modifier.weight(1f).clickable { onOpen(l.id) }.padding(horizontal = 10.dp, vertical = 12.dp)) {
                Text(nm, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!l.isTodo && l.store.isNotEmpty()) { StorePill(l.store); Spacer(Modifier.width(6.dp)) }
                    Text(
                        "${l.todo.size} " + (if (l.isTodo) "à faire" else "à prendre") + " · " + l.members.filter { it.active }.joinToString(", ") { it.name },
                        fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Gérer $nm") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Renommer") }, leadingIcon = { Icon(Icons.Filled.Edit, null) },
                        onClick = { menu = false; text = l.name; dialog = "rename" },
                    )
                    DropdownMenuItem(
                        text = { Text("Couleur") }, leadingIcon = { ColorDot() },
                        onClick = { menu = false; dialog = "color" },
                    )
                    if (!l.isTodo) DropdownMenuItem(
                        text = { Text("Magasin…") }, leadingIcon = { Icon(Icons.Filled.Storefront, null) },
                        onClick = { menu = false; dialog = "store" },
                    )
                    // 2.7.3 : partager la liste d'ici (invitation, avec ses couleurs du moment)
                    DropdownMenuItem(
                        text = { Text("Partager") }, leadingIcon = { Icon(Icons.Filled.Share, null) },
                        onClick = { menu = false; platform.shareInvite(Repo.inviteText(l.id)) },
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
        "store" -> StoreDialog(l) { dialog = null }
        "color" -> ColorDialog("Couleur de « $nm »", Colors.of(Colors.listKey(l.id), colors), onPick = { Colors.set(Colors.listKey(l.id), it); dialog = null }) { dialog = null }
        "rename", "group" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = {
                DialogHead(if (dialog == "rename") "Renommer la liste" else "Nouveau groupe", { dialog = null }, {
                    if (dialog == "rename") Repo.rename(l.id, text.trim()) else Repo.setListGroup(l.id, text.trim())
                    dialog = null
                }, text.isNotBlank())
            },
            text = {
                OutlinedTextField(text, { text = cap(it) }, singleLine = true, keyboardOptions = CapKb, placeholder = { if (dialog == "group") Text("Vacances") })
            },
            confirmButton = {},
        )
        "delete" -> {
            val shared = l.members.count { it.active } > 1
            AlertDialog(
                onDismissRequest = { dialog = null },
                title = { Text("Supprimer « $nm » ?") },
                text = { Text(if (shared) "Elle disparaît de ce téléphone ; les autres participants la gardent." else "Elle sera effacée définitivement.") },
                confirmButton = {
                    OkButton(
                        onClick = { dialog = null; Repo.deleteList(l.id); platform.listsChanged() },
                        red = true,
                    ) { Text("Supprimer") }
                },
                dismissButton = { TextButton(onClick = { dialog = null }) { Text("Annuler") } },
            )
        }
    }
}

/** Nouvelle liste du type choisi par les boutons Shopping / To do / Action de l'écran Listes : nom, et éventuellement repartir d'une liste du même type. */
@Composable
private fun NewListDialog(lists: List<ListState>, kind: String, onDone: () -> kotlin.Unit, onOpen: (String) -> kotlin.Unit) {
    val platform = LocalPlatform.current
    var name by remember { mutableStateOf("") }
    var from by remember { mutableStateOf<String?>(null) }
    var onlyLater by remember { mutableStateOf(false) }
    var store by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDone,
        title = {
            DialogHead(
                when (kind) { "todo" -> "Nouvelle To do list"; "action" -> "Nouvelle Action liste"; else -> "Nouvelle Shopping list" },
                onDone, {
                    val k = kind
                    val id = Repo.createList(name.ifBlank { when (k) { "todo" -> "À faire"; "action" -> "Actions"; else -> store.ifBlank { "Courses" } } }.trim(), from, onlyLater, k, if (k == "shop") store else "")
                    platform.listsChanged()
                    onDone()
                    onOpen(id)
                }, okLabel = "Créer",
                lead = { Spacer(Modifier.width(4.dp)); Icon(kindIcon(kind), null, tint = CartBlue) },
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = cap(it) }, label = { Text("Nom") }, singleLine = true, keyboardOptions = CapKb, modifier = Modifier.fillMaxWidth())
                if (kind == "shop") { StoreField(store) { store = it }; LinkedCardHint(store) }
                val same = lists.filter { it.kindKey == kind }
                if (same.isNotEmpty()) {
                    Text("Repartir d’une liste (facultatif)", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        same.forEach { l ->
                            FilterChip(selected = from == l.id, onClick = { from = if (from == l.id) null else l.id }, label = { Text("${Repo.displayName(l)} (${l.items.size})") })
                        }
                    }
                    same.firstOrNull { it.id == from }?.let { src ->
                        if (kind == "shop") FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = !onlyLater, onClick = { onlyLater = false }, label = { Text("Tous (${src.items.size})") })
                            FilterChip(selected = onlyLater, onClick = { onlyLater = true }, label = { Text("Seulement reportés (${src.later.size})") })
                        }
                    }
                }
            }
        },
        confirmButton = {},
    )
}

/** Largeur de la poignée ≡ (sert à aligner les lignes sans poignée, comme l'étiquette Notes). */
private val HandleW = 32.dp

private val NewBg = Color(0xFFFFF3C4)
/** Choix non sélectionné (personne, tri) : gris pâle, sans cadre. */
// 2.6.2 : choix non sélectionnés (tris, unités, personne, Aujourd’hui/Demain…) en bleu léger = liste sélectionnée
private val OffBg = Color(0xFFE4E9FA)
private val OffInk = Color(0xFF8A92A8)

@Composable
private fun NewTag(by: String, modifier: Modifier = Modifier) {
    Text(
        "Nouveau" + if (by.isNotBlank() && by != Repo.name.value) " · $by" else "",
        fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF8A6A00),
        // une seule ligne, largeur bornée : sinon, à court de place, l'étiquette s'écrit lettre par lettre en hauteur
        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
        modifier = modifier.widthIn(max = 160.dp).background(Color(0xFFFFE58A), RoundedCornerShape(6.dp)).padding(horizontal = 5.dp),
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
        title = { DialogHead(title, onDismiss, null) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!onlyNew) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    cats.forEach { c -> FilterChip(selected = c == current, onClick = { onPick(c) }, label = { Text(c) }) }
                }
                Text("Nouvelle catégorie", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
        confirmButton = {},
    )
}

/** Heure courante, rafraîchie toutes les 10 secondes (fin du surlignage des nouveaux produits). */
@Composable
private fun rememberNow(): Long {
    var now by remember { mutableStateOf(nowMs()) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(10_000); now = nowMs() } }
    return now
}

/** Glisser une ligne par sa poignée ≡ (ordre propre à ce téléphone). */
private class DragState {
    var id by mutableStateOf<String?>(null)
    var y by mutableStateOf(0f)
    val heights = mutableMapOf<String, Int>()
    /** sens refusé pendant ce glisser (1 = bas, -1 = haut, 0 = aucun) : la ligne ne bouge plus de ce côté */
    var blocked = 0
}

@Composable
private fun rememberDragState() = remember { DragState() }

private fun Modifier.dragRow(d: DragState, id: String): Modifier = this
    .onSizeChanged { d.heights[id] = it.height }
    .zIndex(if (d.id == id) 1f else 0f)
    .graphicsLayer { translationY = if (d.id == id) d.y else 0f; shadowElevation = if (d.id == id) 12f else 0f }

@Composable
private fun DragHandle(
    d: DragState, id: String, name: String, gap: Float, step: ((Int) -> Float)? = null,
    can: ((Int) -> Boolean)? = null, move: (Int) -> Boolean,
) {
    val mv by rememberUpdatedState(move)
    val st by rememberUpdatedState(step)
    val cn by rememberUpdatedState(can)
    // la ligne peut changer de place dans l'écran (produit passé dans une autre catégorie) : fin du glisser
    DisposableEffect(id) { onDispose { if (d.id == id) { d.id = null; d.y = 0f } } }
    Box(
        Modifier.size(width = 32.dp, height = 48.dp).pointerInput(id) {
            detectDragGestures(
                onDragStart = { d.id = id; d.y = 0f; d.blocked = 0 },
                onDragEnd = { d.id = null; d.y = 0f },
                onDragCancel = { d.id = null; d.y = 0f },
            ) { change, amount ->
                change.consume()
                d.y += amount.y
                val down = st?.invoke(1) ?: ((d.heights[id] ?: 150) + gap)
                val up = st?.invoke(-1) ?: ((d.heights[id] ?: 150) + gap)
                // 2.7.11 (Pascal) : première ligne = ne monte pas du tout, dernière = ne descend pas du tout (aucun décalage)
                if (d.y > 0f && (d.blocked == 1 || cn?.invoke(1) == false)) d.y = 0f
                if (d.y < 0f && (d.blocked == -1 || cn?.invoke(-1) == false)) d.y = 0f
                if (d.y > down / 2) { if (mv(1)) { d.y -= down; d.blocked = 0 } else if (d.id == id) { d.y = 0f; d.blocked = 1 } }
                else if (d.y < -up / 2) { if (mv(-1)) { d.y += up; d.blocked = 0 } else if (d.id == id) { d.y = 0f; d.blocked = -1 } }
            }
        },
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.Menu, "Déplacer $name", tint = Color(0xFF8A9286)) }
}

/** Gros bouton « Ajouter » / « Nouvelle liste », en dégradé bleu (comme ListUp sur PC). */
@Composable
private fun AddButton(label: String, onClick: () -> kotlin.Unit) {
    GradientButton(onClick, Modifier.fillMaxWidth().height(52.dp)) {
        Icon(Icons.Filled.Add, null, tint = Color.White); Spacer(Modifier.width(8.dp)); Text(label, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = Color.White)
    }
}

/** Bouton principal en dégradé bleu (pâle en haut à gauche, nuit en bas à droite). */
@Composable
internal fun GradientButton(onClick: () -> kotlin.Unit, modifier: Modifier, enabled: Boolean = true, content: @Composable () -> kotlin.Unit) {
    Box(
        modifier.clip(RoundedCornerShape(12.dp))
            .background(if (enabled) BlueGradient else Brush.linearGradient(listOf(Color(0xFFC9D0E3), Color(0xFFC9D0E3))))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Row(verticalAlignment = Alignment.CenterVertically) { content() } }
}
@Composable
private fun UnitPicker(unit: QtyUnit, modifier: Modifier = Modifier, onPick: (QtyUnit) -> kotlin.Unit) {
    // choisie remplie en bleu, les autres gris pâle sans cadre (règle des choix), en parts égales
    Row(modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        QtyUnit.entries.forEach { u ->
            val on = unit == u
            Surface(
                onClick = { onPick(u) }, shape = RoundedCornerShape(10.dp), color = if (on) CartBlue else OffBg,
                modifier = Modifier.weight(1f).height(RowBtn),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(u.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else OffInk, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

/** Bouton de date (calendrier) ; dès qu'une date est choisie, une croix à droite l'efface sans en mettre une autre. */
@Composable
private fun DateField(day: Long, onOpen: () -> kotlin.Unit, onClear: () -> kotlin.Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = onOpen, modifier = Modifier.weight(1f).height(RowBtn),
            border = BorderStroke(1.5.dp, CartBlue), shape = RoundedCornerShape(12.dp), contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            Icon(Icons.Filled.Event, null, tint = CartBlue); Spacer(Modifier.width(8.dp))
            Text(
                if (day == 0L) "Choisir une date" else longDay(day), color = CartBlue, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
        }
        if (day != 0L) Surface(
            onClick = onClear, shape = RowBtnShape, color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFC9CFD9)), modifier = Modifier.size(RowBtn),
        ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Close, "Effacer la date", tint = Color(0xFF4A5370)) } }
    }
}

private fun detail(x: Item) = formatQty(x.qty, x.unit) + if (x.brand.isNotBlank()) " · " + x.brand.lineSequence().first() else ""

/** Première lettre en majuscule dans les champs à remplir. */
internal fun cap(s: String) = s.replaceFirstChar { if (it.isLowerCase()) it.uppercase() else it.toString() }
internal val CapKb = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

@Composable
private fun FieldLabel(t: String) = Text(t, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

/** Nom saisi librement (Action liste : responsable, demandeur), avec les noms déjà utilisés filtrés par les premières lettres. */
@Composable
private fun FreeNameField(value: String, known: List<String>, placeholder: String, onChange: (String) -> kotlin.Unit) {
    OutlinedTextField(
        value, { onChange(cap(it)) }, keyboardOptions = CapKb, singleLine = true, modifier = Modifier.fillMaxWidth(),
        placeholder = { if (placeholder.isNotEmpty()) Text(placeholder) },
    )
    val typed = value.trim()
    val names = known
        .filter { n -> typed.isEmpty() || n.split(' ', '(', '-').any { it.startsWith(typed, true) } || n.startsWith(typed, true) }
        .filterNot { it.equals(typed, true) }.sortedBy { it.lowercase() }.take(6)
    if (names.isNotEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        names.forEach { n ->
            Surface(onClick = { onChange(n) }, shape = RoundedCornerShape(50), color = Color(0xFFE4E9FA)) {
                Row(Modifier.height(36.dp).padding(start = 10.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.History, null, tint = CartBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(n, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue, maxLines = 1)
                }
            }
        }
    }
}

/** Fenêtre « Ajouter » (ou « Modifier ») : produit d'une Shopping list ou item d'une To do list, avec photos. */
@Composable
private fun EditDialog(list: ListState, item: Item?, onDone: () -> kotlin.Unit) {
    val listId = list.id
    val todoMode = list.isTodo
    val platform = LocalPlatform.current
    // supprimer : toujours une confirmation (2.6.1)
    var askDel by remember { mutableStateOf(false) }
    if (askDel && item != null) ConfirmDelete("Supprimer « ${item.name} » ?", onYes = { askDel = false; Repo.deleteItem(listId, item.id); onDone() }, onNo = { askDel = false })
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
    // couleur de l'élément (2.6.8), propre à ce téléphone : enregistrée avec le reste
    var color by remember { mutableStateOf(item?.let { Colors.of(Colors.itemKey(listId, it.id)) }) }
    var colorPick by remember { mutableStateOf(false) }
    if (colorPick) ColorDialog("Couleur", color, onPick = { color = it; colorPick = false }) { colorPick = false }
    // To do list : personne, priorité, date d'objectif
    val active = list.members.filter { it.active }
    var who by remember { mutableStateOf(item?.assignee?.ifEmpty { null } ?: list.creator.ifEmpty { Repo.deviceId }) }
    // Action liste : responsable saisi librement (vide = créateur de la liste)
    var resp by remember { mutableStateOf(item?.assignee ?: "") }
    // To do / Action liste : demandeur, nom libre ; Action liste : date de demande (par défaut le jour de l'ajout)
    var req by remember { mutableStateOf(item?.requester ?: "") }
    // 0 = aucune date de demande (effacée par la croix)
    var asked by remember { mutableStateOf(item?.let { askedDay(it) } ?: todayUtc()) }
    var askPick by remember { mutableStateOf(false) }
    var prio by remember { mutableStateOf(item?.prio ?: 2) }
    var due by remember { mutableStateOf(item?.due ?: 0L) }
    var datePick by remember { mutableStateOf(false) }
    // photos ajoutées dans cette fenêtre : enregistrées avec le produit
    val pending = remember { mutableStateListOf<Picked>() }
    val attach = platform.rememberAttach(multiple = true) { ps, _ -> pending.addAll(ps) }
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
    if (datePick) MonthCalendarDialog(due, onPick = { due = it; datePick = false }) { datePick = false }
    if (askPick) MonthCalendarDialog(asked, onPick = { asked = it; askPick = false }) { askPick = false }
    val save: () -> kotlin.Unit = {
        val q = qty.replace(',', '.').toDoubleOrNull() ?: 1.0
        val n = name.trim(); val d = brand.trim()
        if (n.isNotEmpty()) {
            val info = if (todoMode) Repo.TodoInfo(
                if (list.isAction) resp.trim() else who, prio, due, req.trim(),
                if (list.isAction && (item == null || asked != askedDay(item) || item.asked != 0L)) (if (asked > 0) asked else -1L) else null,
            ) else null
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
            Colors.set(Colors.itemKey(listId, id), color)
            val c = cat
            // 2.7.4 : le seul produit de sa catégorie en change : la catégorie vide disparaît (Repo.pruneCategories)
            if (!todoMode && c != null && (item == null || c != Repo.categoryOf(item) || n != item.name)) Repo.setCategory(n, c)
            if (pending.isNotEmpty()) {
                val us = pending.toList()
                CoroutineScope(IoDispatcher).launch { us.forEach { platform.importPicked(listId, it, "photo", id) } }
            }
        }
        onDone()
    }
    AlertDialog(
        onDismissRequest = onDone,
        title = {
            // 2.7.5 (choix B) : croix à gauche, titre, corbeille, puis coche à droite ; 2.7.7 : couleur à côté du trombone
            DialogHead(
                if (item == null) "Ajouter" else "Modifier", onDone, save,
                extra = { if (item != null) TrashButton("Supprimer") { askDel = true } },
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    name, { name = cap(it); query = it }, keyboardOptions = CapKb, label = { Text(when { list.isAction -> "Action"; todoMode -> "À faire"; else -> "Produit" }) },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                )
                // Description : écrite directement dans l'encart (2.7.7 ; la page plein écran reste pour les notes)
                DescriptionField(brand, name.trim().ifEmpty { "Description" }) { brand = cap(it); query = it }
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
                                    fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f),
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                Text(formatQty(p.qty, p.unit), fontSize = 13.sp, color = Color.Gray)
                            }
                        }
                    }
                }
                if (todoMode) {
                    // noms déjà utilisés dans la liste (responsables d'Action liste, demandeurs) et participants
                    val known = (list.items.flatMap { listOf(if (list.isAction) it.assignee.trim() else "", it.requester.trim()) } + list.members.filter { it.active }.map { it.name })
                        .filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
                    FieldLabel("Demandeur")
                    FreeNameField(req, known, placeholder = "") { req = it }
                }
                if (list.isAction) {
                    val known = (list.items.flatMap { listOf(it.assignee.trim(), it.requester.trim()) } + list.members.filter { it.active }.map { it.name })
                        .filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
                    FieldLabel("Responsable")
                    FreeNameField(resp, known, placeholder = memberName(list, list.creator)) { resp = it }
                } else if (todoMode) {
                    FieldLabel("Pour")
                    // la personne choisie est remplie de sa couleur avec une coche ; les autres gris pâle, sans cadre
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        active.forEach { m ->
                            val on = who == m.dev
                            val c = memberColor(list, m.dev)
                            Surface(onClick = { who = m.dev }, shape = RoundedCornerShape(50), color = if (on) c else OffBg) {
                                Row(Modifier.height(36.dp).padding(start = 8.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    if (on) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    else Box(Modifier.graphicsLayer { alpha = 0.45f }) { Avatar(m.name, c, 20.dp) }
                                    Spacer(Modifier.width(6.dp))
                                    Text(m.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else OffInk, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                if (todoMode) {
                    FieldLabel("Priorité")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 2, 1).forEach { p ->
                            val c = prioColor(p); val on = prio == p
                            Surface(
                                onClick = { prio = p }, shape = RoundedCornerShape(10.dp),
                                color = if (on) c else MaterialTheme.colorScheme.surface, border = BorderStroke(1.5.dp, c),
                                modifier = Modifier.weight(1f).height(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(prioName(p), color = if (on) Color.White else c, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                    // Action liste : les deux dates l'une sur l'autre (choix de Pascal) ; chacune s'efface par sa croix
                    if (list.isAction) {
                        FieldLabel("Date de demande")
                        DateField(asked, { askPick = true }) { asked = 0L }
                    }
                    FieldLabel("Date d’objectif")
                    DateField(due, { datePick = true }) { due = 0L }
                } else {
                    // quantité et unité sur la même ligne
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            qty, { qty = it }, label = { Text("Quantité") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.width(96.dp),
                        )
                        UnitPicker(unit, Modifier.weight(1f)) { unit = it }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FieldLabel("Catégorie"); Spacer(Modifier.width(8.dp))
                        CategoryChip(cat ?: "Automatique") { picking = true }
                    }
                }
                FieldLabel("Photos et documents")
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item?.let { list.photosOf(it.id) }.orEmpty().forEach { t -> PhotoThumb(t, Modifier.size(RowBtn)) }
                    pending.forEach { u -> platform.PickedThumb(u, Modifier.size(RowBtn)) }
                    Surface(
                        onClick = { attach.takePhoto() },
                        shape = RowBtnShape, border = BorderStroke(1.dp, CartBlue), modifier = Modifier.size(RowBtn),
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.PhotoCamera, "Prendre une photo", tint = CartBlue) } }
                    Surface(
                        onClick = { attach.pickImages() },
                        shape = RowBtnShape, border = BorderStroke(1.dp, CartBlue), modifier = Modifier.size(RowBtn),
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.PhotoLibrary, "Choisir dans la galerie", tint = CartBlue) } }
                    Surface(
                        onClick = { attach.pickDocs() },
                        shape = RowBtnShape, border = BorderStroke(1.dp, CartBlue), modifier = Modifier.size(RowBtn),
                    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.AttachFile, "Joindre un document", tint = CartBlue) } }
                    ColorButton(color) { colorPick = true }
                }
                if (item == null && !todoMode) {
                    LineButton(onClick = { scanning = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.QrCodeScanner, null); Spacer(Modifier.width(8.dp)); Text("Scanner un code-barres")
                    }
                    (msg ?: if (source.isNotEmpty()) "Code $code · $source" else null)?.let { Text(it, fontSize = 13.sp) }
                }
            }
        },
        confirmButton = {},
    )
}

// ---------------------------------------------------------------- 3 Partager

@Composable
private fun ShareScreen(list: ListState) {
    val platform = LocalPlatform.current
    val peers by SyncHub.connected.collectAsState()
    val pcOwners by SyncHub.pcOwners.collectAsState()
    val myPcs by fr.pascal.listecourses.data.PcLink.pcs.collectAsState()
    var confirm by remember { mutableStateOf<String?>(null) }
    LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val active = list.members.filter { it.active }
        items(active, key = { it.dev }) { m ->
            val self = m.dev == Repo.deviceId
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(34.dp).background(CartBlue, CircleShape), contentAlignment = Alignment.Center) {
                    Text(m.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(10.dp))
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    Text(m.name + if (self) " (vous)" else "", fontWeight = FontWeight.SemiBold)
                }
                val alone = self && active.size <= 1 // un participant seul ne peut pas se désinscrire
                if (alone) Spacer(Modifier.width(0.dp))
                else if (confirm == m.dev) {
                    TextButton(onClick = { confirm = null }) { Text("Annuler") }
                    OkButton(onClick = { Repo.removeMember(list.id, m.dev, m.name); confirm = null },
                        red = true) { Text(if (self) "Se désinscrire" else "Retirer") }
                } else LineButton(onClick = { confirm = m.dev }) { Text(if (self) "Se désinscrire" else "Retirer") }
            }
            // une personne, ses appareils : son téléphone et ses PC reliés (ListUp dans le navigateur)
            if (self) {
                DeviceRow("Téléphone", { ConnBubble(emptyList(), self = true) }, platform.version)
                myPcs.forEach { pc -> DeviceRow("PC", { ConnBubble(peers.filter { it.dev == pc.tid }.map { it.via }) }, pc.ver) }
            } else {
                DeviceRow("Téléphone", { ConnBubble(peers.filter { it.dev == m.dev }.map { it.via }) }, m.ver)
                pcOwners.filter { it.value.first == m.dev }.forEach { (tid, v) ->
                    if (peers.any { it.dev == tid }) DeviceRow("PC", { ConnBubble(peers.filter { it.dev == tid }.map { it.via }) }, v.second)
                }
            }
            }
        }
        item {
            GradientButton(onClick = {
                platform.shareInvite(Repo.inviteText(list.id))
            }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Filled.Share, null, tint = Color.White); Spacer(Modifier.width(8.dp))
                Text("Partager la liste", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
        val others = active.filter { it.dev != Repo.deviceId }
        if (others.isNotEmpty()) item {
            var ask by remember { mutableStateOf(false) }
            LineButton(onClick = { ask = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Diffuser mon organisation de liste")
            }
            if (ask) AlertDialog(
                onDismissRequest = { ask = false },
                title = { Text("Diffuser votre organisation à ${others.joinToString(", ") { it.name }} ?") },
                text = { Text("Catégories et leur ordre, catégorie de chaque produit, ordre des produits, et couleurs. Chacun choisira de prendre l’organisation et/ou les couleurs.") },
                dismissButton = { TextButton(onClick = { ask = false }) { Text("Annuler") } },
                confirmButton = { OkButton(onClick = { Repo.broadcastLayout(list.id); ask = false }) { Text("Diffuser") } },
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
    fun fmt(t: Long) = formatDate(t, "dd/MM 'à' HH'h'mm", utc = false)
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { open = !open }.padding(vertical = 10.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("JOURNAL DES CONNEXIONS", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.Gray, modifier = Modifier.weight(1f))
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
                        Text(names[e.dev] ?: e.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(
                            if (e.open) "connecté depuis le ${fmt(e.start)}"
                            else "du ${fmt(e.start)} au ${fmt(e.end)}",
                            fontSize = 13.sp,
                        )
                    }
                    val near = e.via == "à proximité"
                    Text(if (near) "Proximité" else "Internet", fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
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
            fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f),
        )
        if (shown.isNotEmpty()) Surface(
            onClick = { Repo.setClosed(keys, !allShut) },
            shape = RoundedCornerShape(10.dp), color = Color(0xFFE4E9FA), border = BorderStroke(1.5.dp, CartBlue),
            modifier = Modifier.size(RowBtn),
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
    top: @Composable ColumnScope.() -> kotlin.Unit = {},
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
    val back = ret?.takeIf { nowMs() - it.second < 8_000 }?.first
    val groups = Repo.arrangeShop(list.id, rows, cats, pc, order, shop).groupBy { Repo.categoryOf(it, pc, cats) }
    // 2.7.4 : plus jamais de catégorie vide affichée (vidée par un déplacement ou par la validation d'un produit)
    val shown = if (tab == "shop") Repo.shopCats(cats, shop).filter { it in groups } else groups.keys.toList()
    val curShown by rememberUpdatedState(shown)
    val cur by rememberUpdatedState(list)
    val curRows by rememberUpdatedState(rows)
    val drag = rememberDragState()
    val catDrag = rememberDragState()
    val gap = with(LocalDensity.current) { 6.dp.toPx() }
    var catColor by remember { mutableStateOf<String?>(null) }
    catColor?.let { c -> ColorDialog("Couleur · $c", Colors.of(Colors.catKey(c)), onPick = { Colors.set(Colors.catKey(c), it); catColor = null }) { catColor = null } }
    // 2.7.7 : suppression d'une catégorie (seulement la catégorie, ou avec les produits affichés dessous, dans cet onglet)
    var catDelete by remember { mutableStateOf<String?>(null) }
    catDelete?.let { c ->
        val xs = groups[c].orEmpty()
        val n = xs.size
        val what = if (n > 1) "$n produits" else "le produit"
        val names = xs.take(4).joinToString(", ") { it.name } + if (n > 4) "…" else ""
        if (c == Categories.OTHER) ConfirmSeparatorDelete(
            "Supprimer les produits de « Autre » ?", null, "" to "$names : supprimé" + (if (n > 1) "s" else "") + " pour tous les participants.",
            yes = "Supprimer $what", onYes = { Repo.deleteCategory(c, list.id, xs.map { it.id }); catDelete = null }, onNo = { catDelete = null },
        ) else ConfirmSeparatorDelete(
            "Supprimer la catégorie « $c » ?",
            "Seulement la catégorie" to (if (n > 1) "Les $n produits restent et passent" else "Le produit reste et passe") + " dans « Autre ».",
            "La catégorie et $what" to "$names : supprimé" + (if (n > 1) "s" else "") + " pour tous les participants.",
            onYes = { all -> Repo.deleteCategory(c, list.id, if (all) xs.map { it.id } else emptyList()); catDelete = null },
            onNo = { catDelete = null },
        )
    }
    LaunchedEffect(ret) { if (ret != null) { kotlinx.coroutines.delay(8_500); if (Repo.returned.value == ret) Repo.returned.value = null } }
    // 2.7.4 : le haut (compteur, replier, « + Ajouter ») reste fixe ; seules les catégories défilent
    Column(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CountBar(rows.size, groups.size, shown.map { "$tab|$it" }, shown)
        top()
    }
    HorizontalDivider(color = Color(0xFFE1E5EE))
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        header()
        shown.forEach { cat ->
            val xs = groups[cat].orEmpty()
            item(key = "cat:$cat") {
                Column(
                    Modifier.fillMaxWidth().dragRow(catDrag, cat).background(MaterialTheme.colorScheme.background, RoundedCornerShape(10.dp)),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val shut = "$tab|$cat" in closed
                    val newInside = shut && xs.any { it.id in hl || it.id == back }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        DragHandle(catDrag, cat, "la catégorie $cat", gap, step = { d ->
                            val sh = curShown; val j = sh.indexOf(cat) + d
                            (sh.getOrNull(j)?.let { catDrag.heights[it] } ?: 150) + gap
                        }, can = { d -> curShown.indexOf(cat) + d in curShown.indices }) { d -> Repo.moveShopCategory(cat, curShown, d) }
                        Row(
                            Modifier.weight(1f).clip(RoundedCornerShape(8.dp))
                                .background(if (newInside) NewBg else Color.Transparent)
                                .clickable { Repo.toggleCategory("$tab|$cat") }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(cat.uppercase() + " · " + xs.size, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue, modifier = Modifier.weight(1f))
                            Icon(
                                if (shut) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown,
                                if (shut) "Déplier $cat" else "Replier $cat", tint = CartBlue,
                            )
                        }
                        // 2.7.4 : menu ⋯ à droite du titre (remplace l'appui long) : couleur de la catégorie, prise par tous ses produits
                        Box {
                            var catMenu by remember(cat) { mutableStateOf(false) }
                            IconButton(onClick = { catMenu = true }, modifier = Modifier.size(RowBtn)) {
                                Icon(Icons.Filled.MoreHoriz, "Gérer la catégorie $cat", tint = CartBlue, modifier = Modifier.size(RowIcon))
                            }
                            DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Couleur") }, leadingIcon = { ColorDot() },
                                    onClick = { catMenu = false; catColor = cat },
                                )
                                DropdownMenuItem(
                                    text = { Text(if (cat == Categories.OTHER) "Supprimer les produits" else "Supprimer la catégorie", color = DangerRed) },
                                    leadingIcon = { Icon(Icons.Filled.Delete, null, tint = DangerRed) },
                                    onClick = { catMenu = false; catDelete = cat },
                                )
                            }
                        }
                    }
                    if (!shut) xs.forEach { x -> key(x.id) {
                        Box(Modifier.fillMaxWidth().dragRow(drag, x.id)) {
                            row(x, {
                                DragHandle(drag, x.id, x.name, gap, can = { d ->
                                    // au bord de sa catégorie, le produit peut passer dans la voisine ; sinon tout en haut/bas : bloqué
                                    xs.indexOfFirst { it.id == x.id } + d in xs.indices || curShown.indexOf(cat) + d in curShown.indices
                                }) { d ->
                                    val l = cur
                                    Repo.moveShop(l.id, l.items, curRows.filter { Repo.categoryOf(it) == cat }, x.id, d) || run {
                                        // au bord de sa catégorie : le produit passe dans la catégorie voisine
                                        val sh = curShown
                                        val next = sh.getOrNull(sh.indexOf(Repo.categoryOf(x)) + d) ?: return@run false
                                        // la catégorie laissée vide disparaît (2.7.4)
                                        Repo.moveShopToCategory(l.id, l.items, x.id, next, atStart = d > 0, tab = tab)
                                    }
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
}

/** Taille commune de tous les boutons d'une ligne (messagerie, reporter, valider, remettre, alerte). */
internal val RowBtn = 46.dp
internal val RowBtnShape = RoundedCornerShape(13.dp)
internal val RowIcon = 24.dp
/** Boutons empilés à droite des lignes (onglets 3, 4, 5) : 26 dp pour voir 6 lignes à l'écran. */
private val StackBtn = 26.dp
private val StackShape = RoundedCornerShape(8.dp)
private val StackIcon = 18.dp
/** Hauteur commune de toutes les lignes des onglets 3, 4, 5. */
private val ItemH = 88.dp
private fun btnSize(small: Boolean) = if (small) StackBtn else RowBtn
private fun btnShape(small: Boolean) = if (small) StackShape else RowBtnShape
private fun btnIcon(small: Boolean) = if (small) StackIcon else RowIcon

/** Coche dans l'esprit du logo ListUp : carré dégradé bleu, coche blanche (à droite de la ligne). */
@Composable
private fun CheckButton(desc: String, small: Boolean = false, onClick: () -> kotlin.Unit) {
    Box(
        Modifier.size(btnSize(small)).clip(btnShape(small))
            .background(Brush.linearGradient(listOf(Color(0xFF5B9BFF), Color(0xFF2A4BC8), Color(0xFF0B1F6E))))
            .clickable(onClickLabel = desc, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.Check, desc, tint = Color.White, modifier = Modifier.size(btnIcon(small))) }
}

/** Bouton « reporter », juste avant la coche. */
@Composable
private fun LaterButton(desc: String, small: Boolean = false, onClick: () -> kotlin.Unit) {
    Surface(onClick = onClick, shape = btnShape(small), color = LaterBg, modifier = Modifier.size(btnSize(small))) {
        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Schedule, desc, tint = LaterOrange, modifier = Modifier.size(btnIcon(small))) }
    }
}

/** Bouton « remettre » (flèche demi-tour), même taille que les autres. */
@Composable
private fun BackButton(desc: String, color: Color, small: Boolean = false, onClick: () -> kotlin.Unit) {
    Surface(onClick = onClick, shape = btnShape(small), color = color.copy(alpha = 0.12f), modifier = Modifier.size(btnSize(small))) {
        Box(contentAlignment = Alignment.Center) { Icon(UTurnRight, desc, tint = color, modifier = Modifier.size(btnIcon(small))) }
    }
}

/**
 * Ligne des onglets 3, 4, 5 : toujours la même hauteur. À gauche la poignée (point rouge au-dessus si l'élément est
 * nouveau, sans changer la couleur de la ligne) ; au milieu le texte, qui défile au doigt s'il ne tient pas
 * (comme les nouveautés de la page À propos) ; à droite les boutons empilés.
 */
@Composable
private fun ItemCard(
    isNew: Boolean, handle: @Composable () -> kotlin.Unit, onOpen: () -> kotlin.Unit,
    modifier: Modifier = Modifier, lead: @Composable () -> kotlin.Unit = {},
    buttonsArrangement: Arrangement.Vertical = Arrangement.SpaceBetween,
    tint: Color? = null,
    text: @Composable ColumnScope.() -> kotlin.Unit, buttons: @Composable ColumnScope.() -> kotlin.Unit,
) {
    // couleur choisie (2.6.8) : intérieur pâle + bord foncé à gauche
    val bg = tint?.let { pale(it) } ?: MaterialTheme.colorScheme.surface
    Card(
        modifier = modifier.fillMaxWidth().height(ItemH),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, Color(0xFFE3E6DF)),
    ) {
        Row(Modifier.fillMaxSize().tintBar(tint), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (isNew) Box(Modifier.size(8.dp).background(Color(0xFFD93025), CircleShape))
                handle()
            }
            lead()
            Box(Modifier.weight(1f).fillMaxHeight()) {
                val st = rememberScrollState()
                Column(
                    Modifier.fillMaxSize().verticalScroll(st).clickable(onClick = onOpen).padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp), content = text,
                )
                // un léger dégradé en bas signale qu'il reste du texte à faire défiler
                if (st.value < st.maxValue) Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(18.dp)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, bg))),
                )
            }
            Column(
                Modifier.fillMaxHeight().padding(4.dp), verticalArrangement = buttonsArrangement,
                horizontalAlignment = Alignment.CenterHorizontally, content = buttons,
            )
        }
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
    val colors by rememberColors()
    var editing by remember { mutableStateOf<Item?>(null) }
    var adding by remember { mutableStateOf(false) }
    val cats by Repo.categories.collectAsState()
    CatList(
        list, "shop", list.todo,
        top = { AddButton("Ajouter") { adding = true } },
        header = {
            if (list.todo.isEmpty() && list.cart.isNotEmpty()) item {
                Card {
                    Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Tout est pris.", color = CartBlue, fontWeight = FontWeight.SemiBold)
                        TextButton(onClick = goCart) { Text("Voir les produits pris") }
                    }
                }
            }
        },
    ) { x, handle, isNew ->
        ItemCard(
            isNew && x.id != Repo.returned.value?.first, handle, onOpen = { editing = x }, tint = itemTint(list, x, colors),
            lead = { WarnButton(x, conflicts, list, small = true); PhotoBadge(list, x) },
            text = {
                Text(x.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(detail(x), fontSize = 13.sp)
            },
        ) {
            // de haut en bas : reporter, messagerie, valider
            LaterButton("Reporter ${x.name}", small = true) { Repo.setStatus(list.id, x.id, Status.LATER) }
            AskButton(x, list, small = true) { ask(x) }
            CheckButton("Cocher ${x.name} (pris)", small = true) { Repo.setStatus(list.id, x.id, Status.CART) }
        }
    }
    editing?.let { EditDialog(list, it) { editing = null } }
    if (adding) EditDialog(list, null) { adding = false }
}

// ---------------------------------------------------------------- 5 Reportés / 6 Pris

@Composable
private fun SubList(list: ListState, rows: List<Item>, kind: Status, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit) {
    val colors by rememberColors()
    val color = if (kind == Status.CART) CartBlue else LaterOrange
    var editing by remember { mutableStateOf<Item?>(null) }
    CatList(
        list, if (kind == Status.CART) "cart" else "later", rows,
        header = { if (rows.isEmpty()) item { Text(if (kind == Status.CART) "Rien de pris pour l’instant." else "Aucun produit reporté.") } },
    ) { x, handle, isNew ->
        ItemCard(
            isNew, handle, onOpen = { editing = x }, tint = itemTint(list, x, colors),
            lead = { WarnButton(x, conflicts, list, small = true); PhotoBadge(list, x) },
            buttonsArrangement = Arrangement.SpaceAround,
            text = {
                Text(x.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Text(detail(x), fontSize = 13.sp)
                val by = if (x.statusBy == Repo.name.value) "vous" else x.statusBy
                Text((if (kind == Status.CART) "Pris par " else "Reporté par ") + by + " · " + hour(x.statusAt), fontSize = 13.sp, color = color)
            },
        ) {
            AskButton(x, list, small = true) { ask(x) }
            BackButton((if (kind == Status.CART) "Décocher " else "Remettre à prendre ") + x.name, color, small = true) { Repo.setStatus(list.id, x.id, Status.TODO) }
        }
    }
    editing?.let { EditDialog(list, it) { editing = null } }
}

// ---------------------------------------------------------------- To do list : À faire / Reportés / Faits

private val AvatarColors = listOf(CartBlue, Color(0xFFE8730C), Color(0xFF1F9A4A), AskViolet, Color(0xFFB42318), Color(0xFF0E7C86))

private fun memberColor(list: ListState, dev: String) =
    AvatarColors[list.members.indexOfFirst { it.dev == dev }.coerceAtLeast(0) % AvatarColors.size]

private fun assigneeOf(list: ListState, x: Item) = x.assignee.ifEmpty { list.creator }

/** Nom du responsable : participant (To do list) ou nom libre (Action liste ; vide = créateur de la liste). */
private fun respName(list: ListState, x: Item): String =
    if (list.isAction) x.assignee.trim().ifEmpty { memberName(list, list.creator) } else memberName(list, assigneeOf(list, x))

/** Couleur du responsable : celle du participant de même nom, sinon une couleur fixe tirée du nom. */
private fun respColor(list: ListState, x: Item): Color =
    if (!list.isAction) memberColor(list, assigneeOf(list, x)) else nameColor(list, respName(list, x))

/** Couleur d'un nom libre (demandeur, responsable d'Action liste). */
private fun nameColor(list: ListState, n: String): Color {
    list.members.firstOrNull { it.active && it.name.equals(n, true) }?.let { return memberColor(list, it.dev) }
    return AvatarColors[(n.lowercase().hashCode() and 0x7fffffff) % AvatarColors.size]
}

private val Muted2 = Color(0xFF8A93A8)
private const val NoAsked = "Sans date de demande"

/** Date de demande d'une action (jour UTC) : celle choisie, sinon le jour de l'ajout. */
private fun askedDay(x: Item): Long {
    if (x.asked > 0) return x.asked
    if (x.asked < 0 || x.addedAt <= 0) return 0L // -1 : date de demande effacée
    val p = formatDate(x.addedAt, "yyyy-MM-dd", utc = false).split('-').map { it.toInt() }
    return kotlinx.datetime.LocalDate(p[0], p[1], p[2]).atStartOfDayIn(kotlinx.datetime.TimeZone.UTC).toEpochMilliseconds()
}

/** Icône de l'Action liste : un A dans un cercle (même trait que les autres icônes, teintée comme elles). */
private val CircleA: ImageVector by lazy {
    ImageVector.Builder("CircleA", 24.dp, 24.dp, 24f, 24f).apply {
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M12,2 A10,10 0 0 1 12,22 A10,10 0 0 1 12,2 Z").toNodes(),
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
        )
        addPath(
            pathData = androidx.compose.ui.graphics.vector.PathParser().parsePathString("M7.8,17 L12,6.6 L16.2,17 M9.4,13.2 H14.6").toNodes(),
            fill = null, stroke = SolidColor(Color.Black), strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
    }.build()
}

/** Liste partagée avec au moins une autre personne ayant l'appli (un PC relié ou le connecteur sont « moi »). */
private fun isShared(list: ListState) = list.members.any { it.active && it.dev != Repo.deviceId }

/** Les 3 types de listes, dans l'ordre par défaut de l'écran Listes. */
private val KINDS = listOf("shop", "todo", "action", "note")
private fun kindIcon(k: String) = when (k) { "todo" -> Icons.Filled.Checklist; "action" -> CircleA; "note" -> Icons.Filled.Description; else -> Icons.Filled.ShoppingCart }
/**
 * Étiquette d'une section de l'écran Listes (2.7.7) : menu ⋯ à droite (remplace l'appui long) avec Couleur et
 * « Supprimer les listes » ; l'étiquette elle-même ne se supprime jamais.
 */
@Composable
private fun SectionLabel(kind: String, count: Int, onColor: (String) -> kotlin.Unit, onDelete: (String) -> kotlin.Unit, extra: @Composable () -> kotlin.Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(kindIcon(kind), null, tint = CartBlue, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(kindTitle(kind).uppercase(), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue, modifier = Modifier.weight(1f))
        extra()
        Box {
            var m by remember(kind) { mutableStateOf(false) }
            IconButton(onClick = { m = true }, modifier = Modifier.size(RowBtn)) {
                Icon(Icons.Filled.MoreHoriz, "Gérer la section ${kindTitle(kind)}", tint = CartBlue, modifier = Modifier.size(RowIcon))
            }
            DropdownMenu(expanded = m, onDismissRequest = { m = false }) {
                DropdownMenuItem(text = { Text("Couleur") }, leadingIcon = { ColorDot() }, onClick = { m = false; onColor(kind) })
                if (count > 0) DropdownMenuItem(
                    text = { Text("Supprimer " + (if (count > 1) "les $count " else "la ") + (if (kind == "note") "note" else "liste") + (if (count > 1) "s " else " ") + kindTitle(kind), color = DangerRed) },
                    leadingIcon = { Icon(Icons.Filled.Delete, null, tint = DangerRed) },
                    onClick = { m = false; onDelete(kind) },
                )
            }
        }
    }
}

private fun kindTitle(k: String) = when (k) { "todo" -> "To do"; "action" -> "Action"; "note" -> "Notes"; else -> "Shopping" }

private fun memberName(list: ListState, dev: String) = list.members.firstOrNull { it.dev == dev }?.name ?: "?"

@Composable
private fun Avatar(name: String, color: Color, size: Dp = 28.dp) {
    Box(Modifier.size(size).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Text(name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = (size.value * 0.48f).sp, style = Centered)
    }
}

/** Texte centré au pixel près dans sa bulle (sans la marge de police d'Android). */
private val Centered = androidx.compose.ui.text.TextStyle(
    platformStyle = NoFontPadding,
    lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(
        androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.Both,
    ),
)

/** Personne chargée de l'item : son nom entier, centré dans une bulle de sa couleur. */
@Composable
private fun NamePill(name: String, color: Color) {
    Box(Modifier.height(22.dp).background(color, RoundedCornerShape(11.dp)).padding(horizontal = 9.dp), contentAlignment = Alignment.Center) {
        Text(name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Centered)
    }
}

/**
 * Regroupement intelligent des dates d'objectif : en retard, puis un groupe par jour pour les 7 jours à venir,
 * puis par semaine (5 semaines), par mois (un an), par année. En retard et sans date restent en tête. Renvoie (ordre, titre).
 */
private fun dueBucket(due: Long, today: Long, lateMatters: Boolean): Pair<Long, String> {
    if (due <= 0) return (Long.MIN_VALUE + 2) to "Sans date"
    val day = 24L * 3600 * 1000
    fun fmt(p: String, t: Long) = formatDate(t, p, utc = true).replaceFirstChar { it.uppercase() }
    val d = (due - today).floorDiv(day)
    if (d < 0) return if (lateMatters) Long.MIN_VALUE to "En retard" else (Long.MIN_VALUE + 1) to "Date passée"
    if (d == 0L) return due to "Aujourd’hui"
    if (d == 1L) return due to "Demain"
    if (d < 7) return due to fmt("EEEE d MMMM", due)
    // ensuite, groupes comptés à partir d'aujourd'hui : « Dans 1 semaine », « Dans 2 mois », « Dans 1 an »…
    if (d < 35) {
        val n = d / 7
        return (today + n * 7 * day) to "Dans $n semaine" + if (n > 1) "s" else ""
    }
    val t0 = dateTime(today, true).date
    fun after(p: kotlinx.datetime.DatePeriod) = t0.plus(p).atStartOfDayIn(kotlinx.datetime.TimeZone.UTC).toEpochMilliseconds()
    if (d < 365) {
        var n = 1
        while (n < 11 && after(kotlinx.datetime.DatePeriod(months = n + 1)) <= due) n++
        return after(kotlinx.datetime.DatePeriod(months = n)).coerceAtLeast(today + 35 * day) to "Dans $n mois"
    }
    var n = 1
    while (after(kotlinx.datetime.DatePeriod(years = n + 1)) <= due) n++
    return after(kotlinx.datetime.DatePeriod(years = n)).coerceAtLeast(today + 365 * day) to "Dans $n an" + if (n > 1) "s" else ""
}

/** Date d'objectif : jour choisi, gardé à minuit UTC (comme le calendrier le donne). */
private fun dayFmt(t: Long, pattern: String = "dd/MM") = formatDate(t, pattern, utc = true)

private fun todayUtc(): Long = todayUtcMs()

private fun localDay(t: Long) = formatDate(t, "dd/MM", utc = false)

/** Priorité : Haute en rouge, Normale en orange, Basse en vert. */
private fun prioColor(p: Int) = when (p) { 3 -> Color(0xFFD92D20); 1 -> Color(0xFF1F9A4A); else -> Color(0xFFE8730C) }
private fun prioName(p: Int) = when (p) { 3 -> "Haute"; 1 -> "Basse"; else -> "Normale" }

@Composable
private fun PrioTag(p: Int) {
    Box(Modifier.height(22.dp).background(prioColor(p), RoundedCornerShape(6.dp)).padding(horizontal = 7.dp), contentAlignment = Alignment.Center) {
        Text(prioName(p), color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, style = Centered)
    }
}

/** Compteur de la barre du haut (To do / Action) : gros chiffre bleu au-dessus du mot, en petit gris. */
@Composable
private fun TopCounter(n: Int, word: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$n", color = CartBlue, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, lineHeight = 26.sp, style = Centered)
        Text(word, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 12.sp, maxLines = 1, style = Centered)
    }
}

@Composable
private fun TodoScreen(list: ListState, status: Status, conflicts: List<Conflict>, ask: (Item) -> kotlin.Unit) {
    val colors by rememberColors()
    val rows = if (status == Status.TODO) list.todo else list.items.filter { it.status == status }
    var postponing by remember { mutableStateOf<Item?>(null) }
    var sort by rememberSaveable(status) { mutableStateOf("person") }
    var asc by rememberSaveable(status) { mutableStateOf(true) } // 2e appui sur le même tri : sens inverse
    var editing by remember { mutableStateOf<Item?>(null) }
    var adding by remember { mutableStateOf(false) }
    var headDelete by remember { mutableStateOf<Pair<String, List<Item>>?>(null) }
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
        "req" -> mine.groupBy { it.requester.trim().lowercase() }.values
            .map { xs -> xs.first().requester.trim().ifEmpty { "Sans demandeur" } to xs }
            .sortedWith(compareBy<Pair<String, List<Item>>> { it.second.first().requester.isBlank() }.thenBy { it.first.lowercase() })
        "asked" -> mine.sortedBy { askedDay(it) }.groupBy { askedDay(it) }.entries
            .sortedBy { it.key }.map { (d, xs) -> (if (d > 0) "Demandé " + longDay(d).replaceFirstChar { it.lowercase() } else NoAsked) to xs }
        else -> mine.groupBy { respName(list, it).lowercase() }.values
            .map { xs -> respName(list, xs.first()) to xs }
            .sortedBy { it.first.lowercase() }
    }
    val groups = when {
        asc -> sorted
        // sens inversé par date : « En retard » et « Sans date » restent en tête, puis années, mois, semaines, jours
        sort == "date" -> {
            val head = setOf("En retard", "Date passée", "Sans date")
            sorted.filter { it.first in head } + sorted.filter { it.first !in head }.reversed().map { (t, xs) -> t to xs.reversed() }
        }
        // sens inversé par demande : « Sans date de demande » reste en tête
        sort == "asked" -> sorted.filter { it.first == NoAsked } + sorted.filter { it.first != NoAsked }.reversed()
        else -> sorted.reversed()
    }
    // poignée dans tous les tris ; en tri par échéance, on déplace parmi les éléments de la même date
    // (l'ordre entre les dates reste celui des échéances ; sens inversé : le haut et le bas sont échangés)
    val flip = sort == "date" && !asc
    // 2.7.4 : le haut (« + Ajouter », tris) reste fixe ; seuls les éléments défilent
    Column(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // le compteur « N à faire / N faits » est dans la barre du haut, à droite (2.6.2)
        if (status == Status.TODO) AddButton("Ajouter") { adding = true }
        run {
            // un tri par champ (sauf Description) : le choisi rempli en bleu, les autres gris pâle sans cadre ;
            // la ligne défile au doigt s'il y en a trop pour la largeur
            val sorts = listOfNotNull(
                "req" to "Demandeur", ("asked" to "Demande").takeIf { list.isAction },
                "person" to "Responsable", "date" to "Échéance", "prio" to "Priorité",
            )
            // sur 2 lignes plutôt que de défiler (Action : 3 puis 2 ; To do : 2 puis 2), parts égales sur chaque ligne
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { sorts.chunked((sorts.size + 1) / 2).forEach { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                line.forEach { (k, l) ->
                    val on = sort == k
                    Surface(
                        onClick = { if (on) asc = !asc else { sort = k; asc = true } },
                        shape = RoundedCornerShape(12.dp), color = if (on) CartBlue else OffBg,
                        modifier = Modifier.weight(1f).height(RowBtn),
                    ) {
                        Box(Modifier.fillMaxSize().padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                            Text(
                                if (on) l + if (asc) " ↓" else " ↑" else l, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                color = if (on) Color.White else OffInk, maxLines = 1, softWrap = false,
                            )
                        }
                    }
                }
            }
            } }
        }
    }
    HorizontalDivider(color = Color(0xFFE1E5EE))
    headDelete?.let { (title, xs) ->
        val n = xs.size
        ConfirmSeparatorDelete(
            if (n > 1) "Supprimer les $n tâches « $title » ?" else "Supprimer la tâche « $title » ?", null,
            "" to xs.take(4).joinToString(", ") { it.name } + (if (n > 4) "…" else "") + " : supprimée" + (if (n > 1) "s" else "") + " pour tous les participants.",
            yes = if (n > 1) "Supprimer les $n tâches" else "Supprimer la tâche",
            onYes = { xs.forEach { Repo.deleteItem(list.id, it.id) }; headDelete = null }, onNo = { headDelete = null },
        )
    }
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rows.isEmpty()) item {
            Text(when (status) { Status.TODO -> "Rien à faire."; Status.LATER -> "Rien de reporté."; else -> "Rien de fait pour l’instant." }, modifier = Modifier.padding(8.dp))
        }
        groups.forEach { (title, xs) ->
            item(key = "h:$title") {
                // 2.7.7 : menu ⋯ à droite du titre de tri : seulement « Supprimer les tâches en dessous » (le titre dépend du tri)
                Row(Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title.uppercase() + " · " + xs.size, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue, modifier = Modifier.weight(1f))
                    Box {
                        var m by remember(title) { mutableStateOf(false) }
                        IconButton(onClick = { m = true }, modifier = Modifier.size(RowBtn)) {
                            Icon(Icons.Filled.MoreHoriz, "Gérer « $title »", tint = CartBlue, modifier = Modifier.size(RowIcon))
                        }
                        DropdownMenu(expanded = m, onDismissRequest = { m = false }) {
                            DropdownMenuItem(
                                text = { Text(if (xs.size > 1) "Supprimer les ${xs.size} tâches en dessous" else "Supprimer la tâche en dessous", color = DangerRed) },
                                leadingIcon = { Icon(Icons.Filled.Delete, null, tint = DangerRed) },
                                onClick = { m = false; headDelete = title to xs },
                            )
                        }
                    }
                }
            }
            items(xs, key = { it.id }) { x ->
                val isNew = x.id in hl
                ItemCard(
                    isNew, tint = itemTint(list, x, colors),
                    handle = {
                        DragHandle(drag, x.id, x.name, gap, can = { d ->
                            val v = (if (sort == "date") xs.filter { it.due == x.due } else xs).map { it.id }
                            v.indexOf(x.id) + (if (sort == "date" && flip) -d else d) in v.indices
                        }) { d ->
                            val l = cur
                            if (sort == "date") Repo.move(l.id, l.items, xs.filter { it.due == x.due }, x.id, if (flip) -d else d)
                            else Repo.move(l.id, l.items, xs, x.id, d)
                        }
                    },
                    onOpen = { editing = x }, modifier = Modifier.dragRow(drag, x.id),
                    lead = { WarnButton(x, conflicts, list, small = true); PhotoBadge(list, x) },
                    buttonsArrangement = if (status == Status.TODO) Arrangement.SpaceBetween else Arrangement.SpaceAround,
                    text = {
                        Text(x.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        if (x.brand.isNotBlank()) Text(x.brand, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            // Demandeur → Responsable (la flèche part du demandeur), puis priorité et échéance
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (x.requester.isNotBlank()) {
                                    NamePill(x.requester.trim(), nameColor(list, x.requester.trim()))
                                    Icon(Icons.Filled.ArrowForward, "demande à", tint = Muted2, modifier = Modifier.padding(horizontal = 2.dp).size(16.dp))
                                }
                                NamePill(respName(list, x), respColor(list, x))
                            }
                            PrioTag(x.prio)
                            if (x.due > 0) {
                                val late = status != Status.CART && x.due < today
                                Text(
                                    if (late) "en retard · ${dayFmt(x.due)}" else "avant le ${dayFmt(x.due)}", fontSize = 13.sp,
                                    color = if (late) Color(0xFFB42318) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (late) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                            if (status != Status.TODO) {
                                val by = if (x.statusBy == Repo.name.value) "vous" else x.statusBy
                                Text((if (status == Status.CART) "fait par " else "reporté par ") + by + " le " + localDay(x.statusAt), fontSize = 13.sp,
                                    color = if (status == Status.CART) CartBlue else LaterOrange)
                            }
                        }
                    },
                ) {
                    if (status == Status.TODO) {
                        // de haut en bas : reporter, messagerie, valider
                        LaterButton("Reporter ${x.name}", small = true) { postponing = x }
                        AskButton(x, list, small = true) { ask(x) }
                        CheckButton("Marquer ${x.name} comme fait", small = true) { Repo.setStatus(list.id, x.id, Status.CART) }
                    } else {
                        AskButton(x, list, small = true) { ask(x) }
                        BackButton("Remettre ${x.name} à faire", if (status == Status.CART) CartBlue else LaterOrange, small = true) { Repo.setStatus(list.id, x.id, Status.TODO) }
                    }
                }
            }
        }
    }
    }
    editing?.let { EditDialog(list, it) { editing = null } }
    if (adding) EditDialog(list, null) { adding = false }
    postponing?.let { PostponeDialog(list, it) { postponing = null } }
}

/** To do / Action liste : « reporter » = changer la date d'objectif et la priorité (l'élément reste à faire). */
@Composable
private fun PostponeDialog(list: ListState, x: Item, onDone: () -> kotlin.Unit) {
    var prio by remember { mutableStateOf(x.prio.coerceIn(1, 3)) }
    var due by remember { mutableStateOf(x.due) }
    var datePick by remember { mutableStateOf(false) }
    if (datePick) MonthCalendarDialog(due, onPick = { due = it; datePick = false }) { datePick = false }
    AlertDialog(
        onDismissRequest = onDone,
        title = {
            DialogHead("Reporter", onDone, {
                if (prio != x.prio || due != x.due) Repo.editItem(
                    list.id, x.id, x.name, x.qty, x.unit, x.brand,
                    Repo.TodoInfo(x.assignee, prio, due),
                )
                if (x.status == Status.LATER) Repo.setStatus(list.id, x.id, Status.TODO)
                onDone()
            })
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(x.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                FieldLabel("Date d’objectif")
                DateField(due, { datePick = true }) { due = 0L }
                FieldLabel("Priorité")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 2, 1).forEach { p ->
                        val c = prioColor(p); val on = prio == p
                        Surface(
                            onClick = { prio = p }, shape = RoundedCornerShape(10.dp),
                            color = if (on) c else MaterialTheme.colorScheme.surface, border = BorderStroke(1.5.dp, c),
                            modifier = Modifier.weight(1f).height(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(prioName(p), color = if (on) Color.White else c, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
    )
}

private fun hour(t: Long) = formatDate(t, "HH:mm", utc = false)

// ---------------------------------------------------------------- 7 Photos

@Composable
private fun PhotosScreen(list: ListState) {
    val platform = LocalPlatform.current
    val scope = rememberCoroutineScope()
    var error by remember { mutableStateOf<String?>(null) }
    val attach = platform.rememberAttach(multiple = false) { ps, source ->
        ps.forEach { u ->
            scope.launch {
                val msg = withContext(IoDispatcher) { platform.importPicked(list.id, u, source) }
                error = msg
            }
        }
    }

    // 2.7.4 : les boutons du haut restent fixes ; seules les photos défilent
    Column(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AddButton("Prendre une photo") { attach.takePhoto() }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LineButton(onClick = { attach.pickImages() }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.PhotoLibrary, null); Spacer(Modifier.width(6.dp)); Text("Galerie")
            }
            LineButton(onClick = { attach.pickDocs() }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.AttachFile, null); Spacer(Modifier.width(6.dp)); Text("Document")
            }
        }
        // Shopping list : lire le ticket de caisse pour compléter les produits pris (2.7.4)
        if (!list.isTodo && !list.isNote) ReceiptButton(list) { Repo.notice.value = it }
        error?.let { e -> Text(e, color = LaterOrange, fontSize = 13.sp) }
    }
    HorizontalDivider(color = Color(0xFFE1E5EE))
    var delTicket by remember { mutableStateOf<Ticket?>(null) }
    delTicket?.let { t ->
        ConfirmDelete(
            if (t.mime.startsWith("image")) "Supprimer cette photo ?" else "Supprimer ce document ?",
            if (isShared(list)) "Elle disparaît aussi chez les autres participants." else null,
            onYes = { Repo.deleteTicket(list.id, t.id); delTicket = null },
        ) { delTicket = null }
    }
    LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (list.tickets.isEmpty()) item { Text("Aucune photo.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        items(list.tickets.reversed().chunked(3), key = { it.first().id }) { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { t ->
                    Column(Modifier.weight(1f)) {
                        // 2.7.5 (Pascal) : petite croix en haut à droite de chaque photo pour la supprimer (avec confirmation)
                        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                            PhotoThumb(t, Modifier.fillMaxSize())
                            Box(
                                Modifier.align(Alignment.TopEnd).size(RowBtn).clickable(onClickLabel = "Supprimer") { delTicket = t },
                                contentAlignment = Alignment.TopEnd,
                            ) {
                                Box(
                                    Modifier.padding(4.dp).size(26.dp).clip(CircleShape).background(Color(0xCC1B1F2A)),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Filled.Close, "Supprimer", tint = Color.White, modifier = Modifier.size(16.dp)) }
                            }
                        }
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
}

/** Vignette d'une photo (ou d'un PDF) de la liste ; un appui l'ouvre en grand. */
@Composable
private fun PhotoThumb(t: Ticket, modifier: Modifier) {
    val platform = LocalPlatform.current
    val tick by Repo.ticketFiles.collectAsState()
    val file = remember(t.id, tick) { Repo.ticketFile(t.id) }
    val thumb = remember(t.id, tick) { if (file == null || !t.mime.startsWith("image")) null else platform.thumbnail(t) }
    Box(
        modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFE4E9FA)).clickable(enabled = file != null) {
            platform.openDocument(t)
        },
        contentAlignment = Alignment.Center,
    ) {
        if (thumb != null) Image(thumb, "Photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        else if (!t.mime.startsWith("image")) Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Filled.Description, null, tint = CartBlue)
            Text(docExt(t.fileName, t.mime), color = CartBlue, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1)
        }
        else Text("…", color = CartBlue, fontWeight = FontWeight.SemiBold)
    }
}

/** Petite étiquette du type de document (PDF, DOCX…). */
private fun docExt(name: String, mime: String) =
    name.substringAfterLast('.', "").takeIf { it.length in 1..5 }?.uppercase() ?: if (mime == "application/pdf") "PDF" else "DOC"

// ---------------------------------------------------------------- Questions et conflits

@Composable
private fun AskButton(x: Item, list: ListState, small: Boolean = false, onClick: () -> kotlin.Unit) {
    if (!isShared(list)) return // pas de messagerie sans autre personne (un PC relié ou le connecteur ne comptent pas)
    val seenNow by Repo.seen.collectAsState()
    val any = list.questions.any { it.itemId == x.id }
    val n = Repo.unread(list, seenNow).count { it.second == x.id } // seulement les nouveaux messages
    Box(contentAlignment = Alignment.TopEnd) {
        // même icône que la messagerie du haut ; fond plus soutenu s'il y a déjà des messages
        Surface(
            onClick = onClick, shape = btnShape(small),
            color = if (any) Color(0xFFD3DDFB) else Color(0xFFEEF2FD), modifier = Modifier.size(btnSize(small)),
        ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.QuestionAnswer, "Messages sur ${x.name}", tint = CartBlue, modifier = Modifier.size(btnIcon(small))) } }
        if (n > 0) Badge(containerColor = Color(0xFFD93025), modifier = Modifier.offset(x = 4.dp, y = (-4).dp)) { Text("$n", color = Color.White) }
    }
}

/** Petit ⚠ sur la ligne d'un produit en double ou touché par deux personnes pendant une coupure : Garder ou Retirer. */
@Composable
private fun WarnButton(x: Item, conflicts: List<Conflict>, list: ListState, small: Boolean = false) {
    val ok by Repo.okAlerts.collectAsState()
    val c = conflicts.firstOrNull { it.itemId == x.id }
    val dups = Repo.duplicates(x, list, ok)
    if (c == null && dups.isEmpty()) return
    val msg = c?.text ?: "En double : ${(listOf(x) + dups).map { it.addedBy.ifBlank { "?" } }.distinct().joinToString(" et ")} l’ont ajouté."
    var show by remember { mutableStateOf(false) }
    Box {
        Surface(onClick = { show = true }, shape = btnShape(small), color = WarnBg, modifier = Modifier.size(btnSize(small))) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.Warning, "Alerte sur ${x.name}", tint = Color(0xFFC2410C), modifier = Modifier.size(btnIcon(small))) }
        }
        DropdownMenu(expanded = show, onDismissRequest = { show = false }) {
            Column(Modifier.widthIn(max = 260.dp).padding(horizontal = 12.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(msg, fontSize = 13.sp)
                Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { Repo.keepAlert(listOf(x.id) + dups.map { it.id }); show = false }) { Text("Garder") }
                    OkButton(
                        onClick = {
                            Repo.deleteItem(list.id, x.id); Repo.dismissConflict(x.id)
                            if (dups.size == 1) Repo.keepAlert(dups.map { it.id }) // il n'en reste qu'un : plus de doublon
                            show = false
                        },
                        red = true,
                    ) { Text("Retirer") }
                }
            }
        }
    }
}

/** Rappel du produit ou de l'item en tête d'une question : selon le type de liste. */
private fun aboutLine(list: ListState, x: Item): String =
    if (list.isTodo) "À propos de « ${x.name} » · " + respName(list, x) + (if (x.due > 0) " · avant le ${dayFmt(x.due)}" else "")
    else "Pour ${x.name} · ${formatQty(x.qty, x.unit)}"

@Composable
private fun ChatScreen(list: ListState, itemId: String?, onClose: () -> kotlin.Unit, onAll: (() -> kotlin.Unit)? = null) {
    val item = list.item(itemId)
    val prefix = item?.let { aboutLine(list, it) + " : " } ?: ""
    var text by remember(itemId) { mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(prefix, androidx.compose.ui.text.TextRange(prefix.length))) }
    var replyTo by remember { mutableStateOf<String?>(null) }
    var reply by remember { mutableStateOf("") }
    // Ouvrir la messagerie = tout est lu ; on encadre ce qui était nouveau à l'ouverture.
    val wasUnread = remember { Repo.unread(list).map { it.first }.toSet() }
    LaunchedEffect(list) { Repo.markSeen(list) }
    // 2.7.11 : dans la page Messagerie de l'écran principal ([onAll] non nul), pas de barre du haut ni de flèche :
    // une puce « Toutes les conversations » et le nom de la liste
    val body: @Composable (PaddingValues) -> kotlin.Unit = { pad ->
        Column(Modifier.padding(pad).fillMaxSize().then(if (onAll == null) Modifier.imePadding() else Modifier)) {
            if (onAll != null) Column(Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onAll, shape = RoundedCornerShape(50), color = Color.White, border = BorderStroke(1.5.dp, CartBlue),
                ) {
                    Row(Modifier.padding(start = 10.dp, end = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.QuestionAnswer, null, tint = CartBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Toutes les conversations", color = CartBlue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
                Text(Repo.displayName(list), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (list.questions.isEmpty()) item { Text("Aucune question.") }
                items(list.questions.reversed(), key = { it.id }) { q ->
                    val about = list.item(q.itemId)
                    val fresh = q.id in wasUnread || q.answers.any { Repo.answerKey(q.id, it) in wasUnread }
                    Card(
                        border = if (fresh || (q.itemId != null && q.itemId == itemId)) BorderStroke(1.5.dp, CartBlue) else null,
                        colors = if (fresh) CardDefaults.cardColors(containerColor = Color(0xFFE4E9FA)) else CardDefaults.cardColors(),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (about != null) aboutLine(list, about) else "Question générale",
                                fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (about != null) CartBlue else Color.Gray,
                            )
                            Text("${if (q.who == Repo.name.value) "Vous" else q.who} · ${hour(q.at)}", fontSize = 13.sp)
                            Text(q.text, fontWeight = FontWeight.SemiBold)
                            q.answers.forEach { a ->
                                Text("↳ ${if (a.who == Repo.name.value) "Vous" else a.who} : ${a.text}", fontSize = 16.sp, modifier = Modifier.padding(start = 10.dp))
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
                OkButton(onClick = {
                    if (text.text.isNotBlank() && text.text.trim() != prefix.trim()) {
                        Repo.ask(list.id, text.text.trim(), itemId)
                        if (onAll == null) onClose() else text = androidx.compose.ui.text.input.TextFieldValue("")
                    }
                }) { Text("Envoyer") }
            }
        }
    }
    if (onAll != null) body(PaddingValues(0.dp))
    else Scaffold(topBar = {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onClose, modifier = Modifier.size(RowBtn)) { Icon(Icons.Filled.ArrowBack, "Retour", tint = CartBlue) } },
            title = {
                Column {
                    Text("Messages", fontWeight = FontWeight.SemiBold)
                    Text(if (item != null) "Nouvelle question sur « ${item.name} »" else "${Repo.displayName(list)} · questions générales", fontSize = 13.sp)
                }
            },
        )
    }) { pad -> body(pad) }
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

/** Un appareil d'un participant (onglet Partager) : « Téléphone » ou « PC », son état et sa version. */
@Composable
private fun DeviceRow(kind: String, bubble: @Composable () -> kotlin.Unit, ver: String) {
    Row(Modifier.padding(start = 44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(kind, fontSize = 13.sp, modifier = Modifier.width(90.dp))
        bubble()
        if (ver.isNotEmpty()) Text("  $ver", fontSize = 11.sp, color = Color.Gray)
    }
}

/** Bulle d'état de connexion (onglet Partager) : même taille, seuls le texte et la couleur changent. */
@Composable
private fun ConnBubble(vias: List<String>, self: Boolean = false) {
    val (txt, bg, fg) = when {
        self -> Triple("Celui-ci", Color(0xFF4169E1), Color.White)
        "à proximité" in vias -> Triple("Proximité", Color(0xFFE8730C), Color.White)
        "par Internet" in vias -> Triple("Internet", Color(0xFF1F9A4A), Color.White)
        else -> Triple("Hors ligne", Color(0xFFEEF0EC), Color(0xFF6B7368))
    }
    Box(Modifier.width(88.dp).height(26.dp).background(bg, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
        Text(txt, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ---------------------------------------------------------------- Calendrier par mois (dates d'objectif)

private val MOIS_CAL = listOf("Janvier", "Février", "Mars", "Avril", "Mai", "Juin", "Juillet", "Août", "Septembre", "Octobre", "Novembre", "Décembre")

/** « Vendredi 18 décembre » (année ajoutée si ce n'est pas l'année en cours). */
private fun longDay(t: Long): String {
    val s = dayFmt(t, if (dayFmt(t, "yyyy") == dayFmt(todayUtc(), "yyyy")) "EEEE d MMMM" else "EEEE d MMMM yyyy")
    return s.replaceFirstChar { it.uppercase() }
}

/**
 * Choix d'une date dans un calendrier d'un mois (lundi en premier), ‹ › pour changer de mois.
 * [initial] et la date rendue sont à minuit UTC ; 0 = aucune date.
 */
@Composable
private fun MonthCalendarDialog(initial: Long, onPick: (Long) -> kotlin.Unit, onDismiss: () -> kotlin.Unit) {
    val today = todayUtc()
    val day = 24L * 3600 * 1000
    var sel by remember { mutableStateOf(initial) }
    var month by remember { mutableStateOf(monthStartOf(if (initial > 0) initial else today)) }
    val d0 = dateTime(month, true)
    val y = d0.year; val m = d0.monthNumber
    val nextMonth = kotlinx.datetime.LocalDate(if (m == 12) y + 1 else y, if (m == 12) 1 else m + 1, 1)
        .atStartOfDayIn(kotlinx.datetime.TimeZone.UTC).toEpochMilliseconds()
    val days = ((nextMonth - month) / day).toInt()
    val offset = d0.dayOfWeek.isoDayNumber - 1
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { DialogHead("Date", onDismiss, { onPick(sel) }) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(onClick = { month = monthStartOf(month - day) }, shape = RowBtnShape, color = Color(0xFFEEF2FD), modifier = Modifier.size(RowBtn)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.ChevronLeft, "Mois précédent", tint = CartBlue, modifier = Modifier.size(RowIcon)) }
                    }
                    Text(
                        "${MOIS_CAL[m - 1]} $y", fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f),
                    )
                    Surface(onClick = { month = nextMonth }, shape = RowBtnShape, color = Color(0xFFEEF2FD), modifier = Modifier.size(RowBtn)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.ChevronRight, "Mois suivant", tint = CartBlue, modifier = Modifier.size(RowIcon)) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    listOf("L", "M", "M", "J", "V", "S", "D").forEach {
                        Text(it, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = OffInk, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                val cells = offset + days
                for (r in 0 until (cells + 6) / 7) {
                    Row(Modifier.fillMaxWidth()) {
                        for (c in 0 until 7) {
                            val n = r * 7 + c - offset + 1
                            Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                                if (n in 1..days) {
                                    val t = month + (n - 1) * day
                                    val isSel = t == sel
                                    val isToday = t == today
                                    Box(
                                        Modifier.size(38.dp).clip(CircleShape)
                                            .then(if (isSel) Modifier.background(BlueGradient) else Modifier)
                                            .then(if (isToday && !isSel) Modifier.border(1.5.dp, CartBlue, CircleShape) else Modifier)
                                            .clickable { sel = t },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            "$n", fontSize = 16.sp, style = Centered,
                                            fontWeight = if (isSel || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when { isSel -> Color.White; isToday -> CartBlue; t < today -> Color(0xFFB5BBC9); else -> MaterialTheme.colorScheme.onSurface },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Aujourd’hui" to today, "Demain" to today + day, "Aucune" to 0L).forEach { (l, t) ->
                        Surface(
                            onClick = { sel = t; if (t > 0) month = monthStartOf(t) }, shape = RoundedCornerShape(50),
                            color = if (sel == t) CartBlue else OffBg, modifier = Modifier.weight(1f).height(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(l, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (sel == t) Color.White else OffInk, maxLines = 1)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
    )
}

// ---------------------------------------------------------------- Notes (2.6.4)

/** Minuscules sans accents, caractère pour caractère (même longueur : sert aussi à surligner). */
private fun foldFr(s: String) = buildString(s.length) {
    for (c in s.lowercase()) append(
        when (c) {
            'à', 'â', 'ä', 'á', 'ã', 'å' -> 'a'; 'é', 'è', 'ê', 'ë' -> 'e'; 'î', 'ï', 'í', 'ì' -> 'i'
            'ô', 'ö', 'ó', 'ò', 'õ' -> 'o'; 'ù', 'û', 'ü', 'ú' -> 'u'; 'ç' -> 'c'; 'ÿ' -> 'y'; 'ñ' -> 'n'
            else -> c
        },
    )
}

/** La note contient le texte cherché (titre ou texte ; majuscules et accents ignorés). */
private fun noteHit(l: ListState, q: String): Boolean {
    val f = foldFr(q.trim())
    return f.isEmpty() || foldFr(Repo.displayName(l)).contains(f) || (!NoteLock.isLocked(l.id) && foldFr(l.text).contains(f))
}

/** Texte de la note, à partir d'un peu avant le mot cherché s'il est loin du début. */
private fun noteAround(text: String, q: String): String {
    if (q.isEmpty()) return text
    val k = foldFr(text).indexOf(foldFr(q))
    if (k <= 70) return text
    val start = text.lastIndexOf(' ', k - 30).let { if (it < 0) k - 30 else it + 1 }
    return "…" + text.substring(start.coerceIn(0, text.length))
}

private val MarkBg = Color(0xFFFFE58A)

private val CurBg = Color(0xFFFF8A00)

/** Le mot cherché surligné en jaune ; celui de la position [cur] (occurrence en cours, 2.6.7) en orange vif. */
private fun marked(s: String, q: String, cur: Int = -1) = buildAnnotatedString {
    val f = foldFr(q.trim())
    if (f.isEmpty()) { append(s); return@buildAnnotatedString }
    val all = foldFr(s)
    var i = 0
    while (true) {
        val k = all.indexOf(f, i)
        if (k < 0) break
        append(s.substring(i, k))
        withStyle(if (k == cur) SpanStyle(background = CurBg, color = Color.White) else SpanStyle(background = MarkBg)) { append(s.substring(k, k + f.length)) }
        i = k + f.length
    }
    append(s.substring(i))
}

/** Une occurrence du mot cherché dans une note : dans le titre ou dans le texte, à la position [at]. */
private data class Occ(val note: String, val title: Boolean, val at: Int)

/** Toutes les occurrences du mot cherché dans une note : celles du titre, puis celles du texte. */
private fun occurrences(l: ListState, q: String): List<Occ> {
    val f = foldFr(q.trim())
    if (f.isEmpty()) return emptyList()
    fun find(s: String, title: Boolean) = buildList {
        val all = foldFr(s); var i = all.indexOf(f)
        while (i >= 0) { add(Occ(l.id, title, i)); i = all.indexOf(f, i + f.length) }
    }
    // note verrouillée (2.7.4) : on ne cherche que dans son titre
    return find(Repo.displayName(l), true) + if (NoteLock.isLocked(l.id)) emptyList() else find(l.text, false)
}

/** Texte de la note à partir d'un peu avant la position [k] si elle est loin du début ; rend aussi le décalage. */
private fun aroundAt(text: String, k: Int): Pair<String, Int> {
    if (k <= 70) return text to 0
    val start = text.lastIndexOf(' ', k - 30).let { if (it < 0) k - 30 else it + 1 }.coerceIn(0, text.length)
    return ("…" + text.substring(start)) to (start - 1)
}

/** Barre « 2 / 7 ▲ ▼ » pour passer d'une occurrence à l'autre (2.6.7). */
@Composable
private fun OccBar(label: String, idx: Int, n: Int, onMove: (Int) -> kotlin.Unit, onClear: (() -> kotlin.Unit)? = null, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().height(44.dp).background(Color(0xFFFFF4D6), RoundedCornerShape(12.dp))
            .border(1.5.dp, Color(0xFFF0B429), RoundedCornerShape(12.dp)).padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            buildAnnotatedString { withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = CartBlue)) { append("${idx + 1}") }; append(" / $n$label") },
            fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
        )
        IconButton(onClick = { onMove(-1) }, modifier = Modifier.size(40.dp)) { Icon(Icons.Filled.KeyboardArrowUp, "Occurrence précédente", tint = CartBlue) }
        IconButton(onClick = { onMove(1) }, modifier = Modifier.size(40.dp)) { Icon(Icons.Filled.KeyboardArrowDown, "Occurrence suivante", tint = CartBlue) }
        if (onClear != null) CloseX(onClear, label = "Effacer la recherche")
    }
}

/** Tri de la page Notes (2.6.7, choix A de Pascal) : mon ordre, non lues en tête, lues en tête. */
@Composable
private fun NoteSorts(sort: String, onSort: (String) -> kotlin.Unit) {
    Row(Modifier.fillMaxWidth().height(40.dp).background(Color(0xFFE4E9FA), RoundedCornerShape(12.dp)).padding(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        listOf("mine" to "Mon ordre", "unread" to "Non lues", "read" to "Lues").forEach { (k, t) ->
            val on = sort == k
            Box(
                Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(9.dp)).background(if (on) CartBlue else Color.Transparent).clickable { onSort(k) },
                contentAlignment = Alignment.Center,
            ) { Text(t, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) Color.White else Color(0xFF5D6680)) }
        }
    }
}

/** En tête de la section Notes : recherche, puis choix de vue (cartes / titres seuls). */
@Composable
private fun NoteTools(query: String, onQuery: (String) -> kotlin.Unit, cards: Boolean, onCards: (Boolean) -> kotlin.Unit, found: Int?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                query, onQuery, singleLine = true, modifier = Modifier.weight(1f),
                placeholder = { Text("Chercher") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = CartBlue) },
                trailingIcon = { if (query.isNotEmpty()) CloseX({ onQuery("") }, label = "Effacer la recherche") },
                shape = RoundedCornerShape(12.dp),
            )
            Row(Modifier.width(96.dp).height(RowBtn).background(Color(0xFFE4E9FA), RoundedCornerShape(12.dp)).padding(3.dp)) {
                listOf(true to Icons.Filled.ViewAgenda, false to Icons.Filled.ViewHeadline).forEach { (c, ic) ->
                    val on = cards == c
                    Box(
                        Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(9.dp)).background(if (on) CartBlue else Color.Transparent)
                            .clickable { onCards(c) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(ic, if (c) "Notes en cartes" else "Titres seuls", tint = if (on) Color.White else CartBlue, modifier = Modifier.size(RowIcon)) }
                }
            }
        }
        if (found != null) Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = CartBlue, fontWeight = FontWeight.Bold)) { append("$found") }
                append(if (found > 1) " notes contiennent « ${query.trim()} »" else " note contient « ${query.trim()} »")
            },
            fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun noteBorn(l: ListState) =
    if (l.createdAt > 0) "Créée le ${formatDate(l.createdAt, "d MMMM yyyy", utc = false)}" + (if (l.createdBy.isNotBlank()) " par ${l.createdBy}" else "") else ""

/**
 * Une note sur l'écran Listes : en carte (hauteur de 2 lignes d'Action + l'intervalle, 184 dp) ou en titre seul (ligne fine).
 * Gras + point rouge : pas encore lue sur ce téléphone.
 */
@Composable
private fun NoteRow(
    l: ListState, cards: Boolean, query: String, unread: Boolean, drag: DragState, gap: Float, layout: Repo.ListsLayout,
    onOpen: (String) -> kotlin.Unit, flash: Boolean = false, cur: Occ? = null, can: (Int) -> Boolean = { true }, move: (Int) -> Boolean,
) {
    val platform = LocalPlatform.current
    var menu by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<String?>(null) } // group / delete
    var text by remember { mutableStateOf("") }
    val nm = Repo.displayName(l).ifBlank { "Sans titre" }
    val group = layout.groupOf[l.id]?.takeIf { it in layout.groups }
    val w = if (unread) FontWeight.ExtraBold else FontWeight.Normal
    val colors by rememberColors()
    val tint = listTint(l, group, colors)
    // note verrouillée (2.7.4) : cadenas devant le titre, texte caché, code demandé pour l'ouvrir
    val locked = NoteLock.isLocked(l.id, colors)
    Card(
        colors = CardDefaults.cardColors(containerColor = if (flash) NewBg else tint?.let { pale(it) } ?: MaterialTheme.colorScheme.surfaceVariant),
        border = if (cur != null) BorderStroke(2.dp, CurBg) else if (flash) BorderStroke(1.dp, Color(0xFFF2C200)) else null,
        modifier = Modifier.fillMaxWidth().dragRow(drag, l.id).then(if (cards) Modifier.height(184.dp) else Modifier),
    ) {
        Row(Modifier.tintBar(tint), verticalAlignment = if (cards) Alignment.Top else Alignment.CenterVertically) {
            Box(if (cards) Modifier.fillMaxHeight() else Modifier, contentAlignment = Alignment.Center) {
                DragHandle(drag, l.id, nm, gap, can = can, move = move)
            }
            Column(
                Modifier.weight(1f).then(if (cards) Modifier.fillMaxHeight() else Modifier).clickable { if (locked) dialog = "open" else onOpen(l.id) }
                    .padding(start = 4.dp, end = 4.dp, top = if (cards) 10.dp else 12.dp, bottom = if (cards) 10.dp else 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (locked) { Icon(Icons.Filled.Lock, "Note verrouillée", tint = CartBlue, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
                    Text(marked(nm, query, if (cur?.title == true) cur.at else -1), fontWeight = w, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // texte montré autour de l'occurrence en cours (sinon autour de la première)
                val (ex, shift) = if (cur != null && !cur.title) aroundAt(l.text, cur.at) else noteAround(l.text, query) to Int.MIN_VALUE
                val exCur = if (shift == Int.MIN_VALUE || cur == null) -1 else cur.at - shift
                if (cards && locked) {
                    Text(noteBorn(l), fontSize = 11.sp, color = Color(0xFF8A92A8), maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    Text("Note verrouillée", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else if (cards) {
                    Text(noteBorn(l), fontSize = 11.sp, color = Color(0xFF8A92A8), maxLines = 1)
                    Spacer(Modifier.height(4.dp))
                    // 2.7.10 : une case de l'aperçu se coche sans ouvrir la note (rangée comme Google Keep)
                    var lay by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
                    val canTick = query.isEmpty() && shift == Int.MIN_VALUE
                    Text(
                        Md.render(marked(ex, query, exCur)), fontSize = 13.sp, lineHeight = 18.sp, fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
                        color = if (unread) Color(0xFF1B1F2A) else Color(0xFF3D4459), overflow = TextOverflow.Ellipsis, onTextLayout = { lay = it },
                        modifier = Modifier.weight(1f).then(if (!canTick) Modifier else Modifier.pointerInput(l.id, l.text) {
                            detectTapGestures { pos ->
                                val at = lay?.getOffsetForPosition(pos) ?: -1
                                val ln = Md.parse(l.text).lns.firstOrNull { (it.kind == "c" || it.kind == "x") && at >= it.start && at <= it.start + 6 }
                                if (ln != null) Md.toggleCheck(l.text, ln.start)?.let { Repo.setNoteText(l.id, it.first) } else onOpen(l.id)
                            }
                        }),
                    )
                } else if (!locked && query.isNotEmpty() && !foldFr(nm).contains(foldFr(query))) {
                    // trouvé seulement dans le texte : un bout du texte autour du mot
                    Text(Md.render(marked(ex.lineSequence().first().take(80), query, exCur)), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Gérer $nm") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    // lu / non lu, sur ce téléphone seulement (2.6.7)
                    if (unread) DropdownMenuItem(
                        text = { Text("Marquer comme lue") }, leadingIcon = { Icon(Icons.Filled.Check, null) },
                        onClick = { menu = false; Repo.markNoteRead(l) },
                    ) else DropdownMenuItem(
                        text = { Text("Marquer comme non lue", fontWeight = FontWeight.ExtraBold) },
                        onClick = { menu = false; Repo.markNoteUnread(l) },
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
                    // couleur de la note : choisie ici, pas dans la note ouverte (2.7.2)
                    DropdownMenuItem(
                        text = { Text("Couleur") }, leadingIcon = { ColorDot() },
                        onClick = { menu = false; dialog = "color" },
                    )
                    // verrouiller par un code à 4 chiffres / déverrouiller (2.7.4)
                    if (locked) DropdownMenuItem(
                        text = { Text("Déverrouiller") }, leadingIcon = { Icon(Icons.Filled.LockOpen, null) },
                        onClick = { menu = false; dialog = "unlock" },
                    ) else DropdownMenuItem(
                        text = { Text("Verrouiller") }, leadingIcon = { Icon(Icons.Filled.Lock, null) },
                        onClick = { menu = false; dialog = "lock" },
                    )
                    DropdownMenuItem(
                        text = { Text("Partager") }, leadingIcon = { Icon(Icons.Filled.PersonAdd, null) },
                        // note verrouillée : alerte avant de la partager
                        onClick = { menu = false; if (locked) dialog = "share" else NoteShare.value = l.id },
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
        "color" -> ColorDialog("Couleur de « $nm »", Colors.of(Colors.listKey(l.id), colors), onPick = { Colors.set(Colors.listKey(l.id), it); dialog = null }) { dialog = null }
        "open" -> CodeDialog("Note verrouillée", "Code de « $nm »", "Ouvrir", check = { NoteLock.check(l.id, it) }, onOk = { dialog = null; onOpen(l.id) }) { dialog = null }
        "unlock" -> CodeDialog("Déverrouiller « $nm »", "Code actuel", "Déverrouiller", check = { NoteLock.check(l.id, it) }, onOk = { dialog = null; NoteLock.unlock(l.id) }) { dialog = null }
        "share" -> CodeDialog(
            "Note verrouillée", "Elle sera envoyée lisible, sans code, aux personnes avec qui vous la partagez. Code de la note pour la partager quand même :",
            "Partager quand même", red = true, check = { NoteLock.check(l.id, it) }, auto = false,
            onOk = { dialog = null; NoteShare.value = l.id },
        ) { dialog = null }
        "lock" -> LockDialog(nm, onOk = { c -> dialog = null; NoteLock.lock(l.id, c) }) { dialog = null }
        "group" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { DialogHead("Nouveau groupe", { dialog = null }, { Repo.setListGroup(l.id, text.trim()); dialog = null }, text.isNotBlank()) },
            text = { OutlinedTextField(text, { text = cap(it) }, singleLine = true, keyboardOptions = CapKb, placeholder = { Text("Famille") }) },
            confirmButton = {},
        )
        "delete" -> ConfirmDelete(
            "Supprimer la note « $nm » ?",
            if (l.members.count { it.active } > 1) "Elle disparaît de ce téléphone ; les autres participants la gardent." else null,
            onYes = { dialog = null; Repo.deleteList(l.id); platform.listsChanged() }, onNo = { dialog = null },
        )
    }
}

/** Champ de code à 4 chiffres (verrou des notes, 2.7.4). */
@Composable
private fun CodeField(value: String, label: String, error: Boolean, onChange: (String) -> kotlin.Unit) {
    var shown by remember { mutableStateOf(false) }
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    LaunchedEffect(Unit) { delay(150); runCatching { focus.requestFocus() } }
    OutlinedTextField(
        value, { v -> onChange(v.filter { it.isDigit() }.take(4)) }, label = { Text(label) }, singleLine = true, isError = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        visualTransformation = codeMask(shown),
        trailingIcon = { EyeButton(shown) { shown = !shown } },
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 22.sp, letterSpacing = 6.sp),
        supportingText = if (error) { { Text("Code incorrect", color = Color(0xFFB42318)) } } else null,
        modifier = Modifier.fillMaxWidth().focusRequester(focus),
    )
}

/** 2.7.7 (Pascal) : œil / œil barré pour afficher ou cacher un code. */
private fun codeMask(shown: Boolean) =
    if (shown) androidx.compose.ui.text.input.VisualTransformation.None else androidx.compose.ui.text.input.PasswordVisualTransformation()

@Composable
private fun EyeButton(shown: Boolean, onClick: () -> kotlin.Unit) {
    IconButton(onClick = onClick) {
        Icon(if (shown) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (shown) "Cacher le code" else "Afficher le code", tint = CartBlue)
    }
}

/** Demande le code d'une note verrouillée ; [auto] : valide dès que les 4 chiffres sont bons. */
@Composable
private fun CodeDialog(
    title: String, text: String, yes: String, red: Boolean = false, auto: Boolean = true,
    check: (String) -> Boolean, onOk: (String) -> kotlin.Unit, onNo: () -> kotlin.Unit,
) {
    var code by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onNo,
        title = {
            DialogHead(title, onNo, { if (check(code)) onOk(code) else wrong = true }, code.length == 4, red, yes,
                lead = { Spacer(Modifier.width(4.dp)); Icon(Icons.Filled.Lock, null, tint = CartBlue) })
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CodeField(code, "Code à 4 chiffres", wrong) { c ->
                    code = c; wrong = c.length == 4 && !check(c)
                    if (auto && c.length == 4 && !wrong) onOk(c)
                }
            }
        },
        confirmButton = {},
    )
}

/** Choisir le code à 4 chiffres d'une note (deux fois). */
@Composable
private fun LockDialog(name: String, onOk: (String) -> kotlin.Unit, onNo: () -> kotlin.Unit) {
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    val differ = b.length == 4 && a != b
    AlertDialog(
        onDismissRequest = onNo,
        title = {
            DialogHead("Verrouiller « $name »", onNo, { onOk(a) }, a.length == 4 && a == b, okLabel = "Verrouiller",
                lead = { Spacer(Modifier.width(4.dp)); Icon(Icons.Filled.Lock, null, tint = CartBlue) })
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Ce code sera demandé pour ouvrir la note sur ce téléphone et vos PC reliés. Gardez-le bien : sans lui, la note ne peut plus être ouverte ici.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                var shownB by remember { mutableStateOf(false) }
                CodeField(a, "Code à 4 chiffres", false) { a = it }
                OutlinedTextField(
                    b, { v -> b = v.filter { it.isDigit() }.take(4) }, label = { Text("Le même code, encore") }, singleLine = true, isError = differ,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = codeMask(shownB),
                    trailingIcon = { EyeButton(shownB) { shownB = !shownB } },
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 22.sp, letterSpacing = 6.sp),
                    supportingText = if (differ) { { Text("Les deux codes sont différents", color = Color(0xFFB42318)) } } else null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {},
    )
}

private val NewNote = mutableStateOf(false)
private val NoteQuery = mutableStateOf("")
private val NoteSort = mutableStateOf("mine")
private val NoteOcc = mutableStateOf(0)
private val NoteCards = mutableStateOf(false)
private val NotesOpen = mutableStateOf(false)
private val NoteShare = mutableStateOf<String?>(null)

/**
 * Étiquette Notes de l'écran Listes : un appui ouvre la page Notes. 2.7.4 : présentée comme les lignes des listes
 * (sans poignée, l'icône alignée sur celles des listes), menu ⋮ « Couleur » ; sa couleur ne colore que cette étiquette.
 */
@Composable
private fun NotesEntry(n: Int, unread: Int, onColor: () -> kotlin.Unit, onClick: () -> kotlin.Unit) {
    val colors by rememberColors()
    val tint = Colors.of(Colors.sectionKey("note"), colors)?.let { Color(it) }
    var menu by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = if (tint != null) pale(tint) else MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.tintBar(tint), verticalAlignment = Alignment.CenterVertically) {
            // place de la poignée des listes, pour aligner l'icône
            Spacer(Modifier.width(HandleW))
            Box(Modifier.size(RowBtn), contentAlignment = Alignment.Center) {
                Icon(kindIcon("note"), null, tint = CartBlue, modifier = Modifier.size(RowIcon))
            }
            Column(Modifier.weight(1f).clickable(onClickLabel = "Ouvrir les notes", onClick = onClick).padding(horizontal = 10.dp, vertical = 12.dp)) {
                Text("Notes", fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text("$n note" + (if (n > 1) "s" else "") + if (unread > 0) " · $unread à lire" else "", fontSize = 13.sp, maxLines = 1,
                    color = if (unread > 0) Color(0xFFD93025) else Color.Unspecified, fontWeight = if (unread > 0) FontWeight.SemiBold else FontWeight.Normal)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Gérer l’étiquette Notes") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Couleur") }, leadingIcon = { ColorDot() },
                        onClick = { menu = false; onColor() },
                    )
                }
            }
        }
    }
}

/**
 * Page d'écriture d'une note (2.6.6) : titre puis texte, directement modifiables, Valider en haut à droite ;
 * la croix (ou le retour du téléphone) annule. [list] null : nouvelle note, créée à « Valider » si elle n'est pas vide.
 */
@Composable
private fun NotePage(list: ListState?, onClose: () -> kotlin.Unit, onChat: () -> kotlin.Unit) {
    val platform = LocalPlatform.current
    var title by remember(list?.id) { mutableStateOf(list?.name ?: "") }
    // texte en Markdown léger (2.7.9) ; TextFieldValue pour que la barre de mise en forme connaisse la sélection
    var tv by remember(list?.id) { mutableStateOf(TextFieldValue(list?.text ?: "")) }
    val text = tv.text
    val seenNow by Repo.seen.collectAsState()
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    // ouverte = lue (et encore lue si quelqu'un la change pendant qu'elle est ouverte)
    LaunchedEffect(list?.id, list?.noteEdits) { list?.let { Repo.markNoteRead(it) } }
    // nouvelle note : clavier ouvert tout de suite dans le texte
    LaunchedEffect(Unit) { if (list == null) { delay(150); runCatching { focus.requestFocus() } } }
    fun save() {
        val t = title.trim()
        if (list == null) {
            if (t.isNotEmpty() || text.isNotBlank()) {
                Repo.createNote(t.ifEmpty { Md.plain(text.trim()).lineSequence().first().removePrefix("• ").removePrefix("☐ ").removePrefix("☑ ").take(40) }, text)
                platform.listsChanged()
            }
        } else {
            if (t.isNotEmpty() && t != list.name) Repo.rename(list.id, t)
            Repo.setNoteText(list.id, text)
        }
        onClose()
    }
    val ink = Color(0xFF1B1F2A)
    val hint = Color(0xFF9AA1B3)
    Column(Modifier.fillMaxSize().background(Color.White).windowInsetsPadding(WindowInsets.systemBars).imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            CloseX(onClose, label = "Annuler")
            Spacer(Modifier.width(10.dp))
            Text(if (list == null) "Nouvelle note" else "Note", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.weight(1f))
            if (list != null && isShared(list)) IconButton(onClick = onChat) {
                val n = Repo.unread(list, seenNow).size
                BadgedBox(badge = { if (n > 0) Badge(containerColor = Color(0xFFD93025)) { Text("$n", color = Color.White) } }) {
                    Icon(Icons.Filled.QuestionAnswer, "Messages", tint = CartBlue)
                }
            }
            Spacer(Modifier.width(14.dp))
            CheckButton({ save() })
        }
        HorizontalDivider(color = Color(0xFFE1E5EE))
        // recherche en cours (page Notes) : barre ▲ ▼ pour aller d'une occurrence à l'autre dans le texte (2.6.7)
        var q by NoteQuery
        val f = foldFr(q.trim())
        val hits = remember(text, f) {
            if (f.isEmpty()) emptyList() else buildList { val all = foldFr(text); var i = all.indexOf(f); while (i >= 0) { add(i); i = all.indexOf(f, i + f.length) } }
        }
        var hit by remember(list?.id, f) { mutableStateOf(0) }
        val curHit = hits.getOrNull(hit.coerceIn(0, (hits.size - 1).coerceAtLeast(0))) ?: -1
        val scroll = rememberScrollState()
        var textLayout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
        LaunchedEffect(curHit, textLayout) {
            val tl = textLayout ?: return@LaunchedEffect
            if (curHit < 0 || curHit > tl.layoutInput.text.length) return@LaunchedEffect
            scroll.animateScrollTo((tl.getBoundingBox(curHit).top - 120f).toInt().coerceAtLeast(0))
        }
        if (hits.isNotEmpty()) OccBar(
            " · « ${q.trim()} » dans cette note", hit.coerceIn(0, hits.size - 1), hits.size,
            onMove = { d -> hit = (hit.coerceIn(0, hits.size - 1) + d).mod(hits.size) },
            onClear = { q = "" }, modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 6.dp),
        )
        Column(Modifier.weight(1f).padding(start = 16.dp, end = 16.dp, top = 10.dp)) {
            Box {
                if (title.isEmpty()) Text("Titre", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = hint)
                // titre long : retour à la ligne, la zone grandit en hauteur (2.6.8) ; Entrée passe au texte
                androidx.compose.foundation.text.BasicTextField(
                    title, { v -> if ('\n' in v) { title = cap(v.replace("\n", "")); runCatching { focus.requestFocus() } } else title = cap(v) },
                    singleLine = false, keyboardOptions = CapKb,
                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = ink),
                    cursorBrush = SolidColor(CartBlue), modifier = Modifier.fillMaxWidth(),
                )
            }
            HorizontalDivider(color = Color(0xFFE1E5EE), modifier = Modifier.padding(vertical = 6.dp))
            // vraie date de création (celle du téléphone qui l'a créée, jamais celle de réception) : non modifiable
            Text(
                if (list != null) noteBorn(list) else "Créée le ${formatDate(nowMs(), "d MMMM yyyy", utc = false)} par ${Repo.name.value}",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val boxH = maxHeight
                Box(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    if (text.isEmpty()) Text("Écrire la note…", fontSize = 16.sp, color = hint)
                    // mots cherchés surlignés + mise en forme (signes cachés, mêmes positions)
                    val marks = remember(f, curHit) {
                        androidx.compose.ui.text.input.VisualTransformation { t ->
                            androidx.compose.ui.text.input.TransformedText(Md.render(marked(t.text, f, curHit), ink), androidx.compose.ui.text.input.OffsetMapping.Identity)
                        }
                    }
                    androidx.compose.foundation.text.BasicTextField(
                        tv, { tv = noteInput(tv, it, ::cap) }, keyboardOptions = CapKb,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 16.sp, lineHeight = 24.sp, color = ink),
                        cursorBrush = SolidColor(CartBlue), visualTransformation = marks, onTextLayout = { textLayout = it },
                        modifier = Modifier.fillMaxWidth().heightIn(min = boxH).focusRequester(focus),
                    )
                }
            }
        }
        // barre de mise en forme (2.7.9, option A) : toujours là, juste au-dessus du clavier
        // 2.7.10 (Pascal) : la barre n'est là que quand le clavier est ouvert
        val imeOpen = WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0
        NoteFormatBar(tv, visible = imeOpen) { tv = it; runCatching { focus.requestFocus() } }
    }
}

// ---------------------------------------------------------------- Écran principal : 4 pages (2.7.11)

/** Haut commun des pages de l'écran principal : logo (À propos), « ListUp », nom de la page en petit, boutons à droite. */
@Composable
internal fun HomeTop(page: String?, onLogo: () -> kotlin.Unit, actions: @Composable RowScope.() -> kotlin.Unit = {}) {
    TopAppBar(
        navigationIcon = {
            Image(
                painterResource(Res.drawable.logo_synclist), "ListUp",
                modifier = Modifier.padding(start = 12.dp, end = 4.dp).size(34.dp).clip(RoundedCornerShape(9.dp)).clickable { onLogo() },
            )
        },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ListUp", fontWeight = FontWeight.SemiBold, maxLines = 1)
                if (page != null) Text(
                    "  ·  $page", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        },
        actions = actions,
    )
}

/** Barre du bas de l'écran principal : Listes, Mes cartes, PC, Messagerie (pastille rouge = non lus de toutes les listes). */
@Composable
private fun HomeBar(page: String, lists: List<ListState>, onPage: (String) -> kotlin.Unit) {
    val seenNow by Repo.seen.collectAsState()
    val unread = lists.sumOf { Repo.unread(it, seenNow).size }
    Column(Modifier.background(Color(0xFFF4F6FB))) {
        HorizontalDivider(color = Color(0xFFE1E5EE))
        Row(Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).height(44.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(
                Triple("lists", Icons.Filled.Folder, "Listes"),
                Triple("cards", Icons.Filled.CreditCard, "Mes cartes de fidélité"),
                Triple("pc", Icons.Filled.Computer, "Relier un PC"),
                Triple("msg", Icons.Filled.QuestionAnswer, "Messagerie de toutes les listes"),
            ).forEach { (k, icon, label) ->
                val on = k == page
                Box(Modifier.weight(1f).fillMaxSize().clickable(onClickLabel = label) { onPage(k) }, contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(width = 46.dp, height = 32.dp).background(if (on) Color(0xFFE4E9FA) else Color.Transparent, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, label, modifier = Modifier.size(24.dp), tint = if (on) CartBlue else Color(0xFF5B6276))
                    }
                    if (k == "msg" && unread > 0) Text(
                        "$unread", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                        modifier = Modifier.align(Alignment.TopCenter).padding(start = 26.dp, top = 1.dp)
                            .background(Color(0xFFD93025), RoundedCornerShape(8.dp)).padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }
}

/** Cadre d'une page de l'écran principal : haut commun, contenu, barre du bas (cachée quand le clavier est ouvert). */
@Composable
private fun HomeFrame(top: @Composable () -> kotlin.Unit, bar: @Composable () -> kotlin.Unit, snackbar: SnackbarHostState, content: @Composable () -> kotlin.Unit) {
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Column(Modifier.fillMaxSize().background(Color(0xFFEEF1F8)).imePadding()) {
        top()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            content()
            SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
        }
        if (!imeOpen) bar()
    }
}

/** Page Messagerie : une ligne par liste (partagée ou avec des messages), non lues d'abord ; une touche ouvre la conversation. */
@Composable
private fun ConversationsPage(lists: List<ListState>, onOpen: (String) -> kotlin.Unit) {
    val seenNow by Repo.seen.collectAsState()
    val me = Repo.name.value
    fun who(w: String) = if (w == me) "Vous" else w
    val rows = lists.filter { it.questions.isNotEmpty() || isShared(it) }.map { l ->
        val msgs = l.questions.flatMap { q -> listOf(Triple(q.at, q.who, q.text)) + q.answers.map { Triple(it.at, it.who, it.text) } }
        val last = msgs.maxByOrNull { it.first }
        Triple(l, Repo.unread(l, seenNow).size, last)
    }.sortedWith(compareByDescending<Triple<ListState, Int, Triple<Long, String, String>?>> { it.second }.thenByDescending { it.third?.first ?: 0L })
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (rows.isEmpty()) item { Text("Aucune conversation. Les messages des listes partagées arrivent ici.", fontSize = 13.sp, color = Color(0xFF5D6680)) }
        items(rows, key = { it.first.id }) { (l, n, last) ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).clickable { onOpen(l.id) }
                    .heightIn(min = 52.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(kindIcon(l.kindKey), null, tint = CartBlue, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(Repo.displayName(l), fontSize = 16.sp, fontWeight = if (n > 0) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        last?.let { "${who(it.second)} : ${it.third}" } ?: "Aucun message",
                        fontSize = 13.sp, color = if (n > 0) Color(0xFF1B1F2A) else Color(0xFF5D6680),
                        fontWeight = if (n > 0) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
                if (n > 0) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "$n", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.background(Color(0xFFD93025), RoundedCornerShape(10.dp)).padding(horizontal = 7.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}
