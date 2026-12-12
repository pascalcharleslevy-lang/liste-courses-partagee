package fr.pascal.listecourses.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin as PushPinOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.pascal.listecourses.data.Brand
import fr.pascal.listecourses.data.Categories
import fr.pascal.listecourses.data.Cards
import fr.pascal.listecourses.data.Colors
import fr.pascal.listecourses.data.ListState
import fr.pascal.listecourses.data.LoyaltyCard
import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.data.Stores
import fr.pascal.listecourses.platform.nowMs
import androidx.compose.ui.unit.Dp
import fr.pascal.listecourses.platform.IoDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Magasin des Shopping lists et portefeuille de cartes de fidélité.
 * Les cartes restent sur ce téléphone (voir data/Cards.kt) : rien n'est envoyé en ligne.
 */

private val Muted = Color(0xFF5D6680)
private val Pale = Color(0xFFEEF2FD)

private fun cardColor(c: LoyaltyCard) = Color(c.color)

/** Texte sur la carte : foncé sur une carte claire (blanc, pastels ; 2.7.2), sinon blanc. */
private fun cardInk(c: LoyaltyCard) = if (Colors.light(c.color)) Color(0xFF1B1F2A) else Color.White
private fun Modifier.cardEdge(c: LoyaltyCard, shape: androidx.compose.ui.graphics.Shape) =
    if (Colors.light(c.color)) border(1.dp, WhiteEdge, shape) else this

/** Couleur par défaut d'une carte (« Aucune ») : celle de l'enseigne, sinon le bleu des cartes. */
private fun defaultCardColor(store: String): Long = Stores.find(store)?.color ?: 0xFF1F6FD1

/** Logos d'enseignes : version qui change à chaque logo récupéré, et récupérations en cours. */
private object Logos {
    val version = kotlinx.coroutines.flow.MutableStateFlow(0)
    val pending = HashSet<String>()
}

/**
 * Logo de l'enseigne [store] (base [Stores]) dans un carré de [size] : le vrai logo s'il a été récupéré,
 * sinon ses initiales sur sa couleur. Magasin inconnu : [fallback].
 */
@Composable
fun StoreLogo(store: String, size: Dp, fallback: @Composable () -> Unit) {
    val chain = Stores.find(store)
    if (chain == null) { fallback(); return }
    val platform = LocalPlatform.current
    val ver by Logos.version.collectAsState()
    val domain = chain.domain
    val img = remember(domain, ver) {
        if (domain.isEmpty()) null else Cards.logoFile(domain).takeIf { it.exists() }?.let { platform.loadImage(it.path) }
    }
    LaunchedEffect(domain) {
        if (domain.isEmpty() || Cards.logoFile(domain).exists()) return@LaunchedEffect
        val fail = Cards.logoFailFile(domain)
        val last = if (fail.exists()) fail.readText().toLongOrNull() ?: 0L else 0L
        if (nowMs() - last < 24 * 3600_000L || !Logos.pending.add(domain)) return@LaunchedEffect
        val ok = withContext(IoDispatcher) { runCatching { platform.fetchLogo(domain, Cards.logoFile(domain).path) }.getOrDefault(false) }
        Logos.pending.remove(domain)
        if (ok) Logos.version.value++ else runCatching { fail.writeText(nowMs().toString()) }
    }
    if (img != null) Image(img, chain.name, contentScale = ContentScale.Fit, modifier = Modifier.size(size).clip(RoundedCornerShape(size / 5)))
    else Box(Modifier.size(size).background(Color(chain.color), RoundedCornerShape(size / 5)), contentAlignment = Alignment.Center) {
        Text(Stores.initials(chain.name), color = Color.White, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.34f).sp, maxLines = 1)
    }
}

/** Pastille du magasin sous le nom de la liste (couleur de sa carte, sinon bleu roi). */
@Composable
fun StorePill(store: String) {
    val cards by Cards.cards.collectAsState()
    val raw = Cards.colorOf(store, cards)
    val col = raw?.let { Color(it) } ?: CartBlue
    val ink = if (raw != null && Colors.light(raw)) Color(0xFF1B1F2A) else Color.White
    Row(
        Modifier.background(col, RoundedCornerShape(999.dp)).then(if (raw != null && Colors.light(raw)) Modifier.border(1.dp, WhiteEdge, RoundedCornerShape(999.dp)) else Modifier)
            .padding(start = 6.dp, end = 8.dp, top = 1.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Storefront, null, tint = ink, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text(store, color = ink, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, style = MaterialTheme.typography.bodySmall.copy(platformStyle = NoFontPadding))
    }
}

/** Champ « Magasin » : enseignes connues proposées dès les premières lettres, magasins déjà utilisés en puces. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreField(value: String, onChange: (String) -> Unit) {
    val lists by Repo.lists.collectAsState()
    val cards by Cards.cards.collectAsState()
    val known = Cards.knownStores(lists, cards).take(6)
    var typed by remember { mutableStateOf(false) }
    val sugg = if (typed) Stores.suggest(value) else emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value, { onChange(cap(it)); typed = true }, label = { Text("Magasin") }, singleLine = true, keyboardOptions = CapKb,
            leadingIcon = {
                if (Stores.find(value) != null) StoreLogo(value, 24.dp) {} else Icon(Icons.Filled.Storefront, null, tint = CartBlue)
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (sugg.isNotEmpty()) Column(
            Modifier.fillMaxWidth().border(1.dp, Color(0xFFD5DAE5), RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)),
        ) {
            sugg.forEach { c ->
                Row(
                    Modifier.fillMaxWidth().clickable { onChange(c.name); typed = false }.padding(horizontal = 8.dp, vertical = 4.dp).height(38.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StoreLogo(c.name, 30.dp) {}
                    Spacer(Modifier.width(10.dp))
                    Text(c.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(c.kind, fontSize = 11.sp, color = Muted)
                }
            }
        }
        else if (known.isNotEmpty() && value.isBlank()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            known.forEach { s ->
                FilterChip(selected = false, onClick = { onChange(s) }, label = { Text(s) })
            }
        }
    }
}

/** Carte de ce téléphone reliée au magasin (petit rappel dans la fenêtre Nouvelle liste / Magasin). */
@Composable
fun LinkedCardHint(store: String) {
    val cards by Cards.cards.collectAsState()
    val c = Cards.forStore(store, cards).firstOrNull() ?: return
    Row(
        Modifier.fillMaxWidth().background(Color(0xFFF7F8FC), RoundedCornerShape(12.dp)).border(1.dp, Color(0xFFE3E6DF), RoundedCornerShape(12.dp)).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 46.dp, height = 30.dp).background(cardColor(c), RoundedCornerShape(6.dp)))
        Spacer(Modifier.width(8.dp))
        Text("Carte ${c.store} reliée", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
    }
}

/** Menu ⋮ d'une liste → « Magasin… ». */
@Composable
fun StoreDialog(list: ListState, onDone: () -> Unit) {
    var s by remember { mutableStateOf(list.store) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { DialogHead("Magasin", onDone, { Repo.setStore(list.id, s); onDone() }) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) { StoreField(s) { s = it }; LinkedCardHint(s) } },
        confirmButton = {},
    )
}

/** Bouton carte en haut de Courses / Reportés / Pris (seulement si une carte existe pour le magasin de la liste). */
@Composable
fun StoreCardButton(list: ListState, onShow: (String) -> Unit) {
    val cards by Cards.cards.collectAsState()
    val mine = Cards.forStore(list.store, cards)
    if (list.isTodo || mine.isEmpty()) return
    var pick by remember { mutableStateOf(false) }
    Box {
        Box(
            Modifier.padding(horizontal = 4.dp).size(RowBtn).clip(RowBtnShape).background(cardColor(mine.first())).cardEdge(mine.first(), RowBtnShape)
                .clickable(onClickLabel = "Carte ${list.store}") { if (mine.size == 1) onShow(mine.first().id) else pick = true },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.CreditCard, "Carte ${list.store}", tint = cardInk(mine.first()), modifier = Modifier.size(RowIcon)) }
        DropdownMenu(expanded = pick, onDismissRequest = { pick = false }) {
            mine.forEach { c ->
                DropdownMenuItem(
                    text = { Text(c.store + if (c.code.isNotEmpty()) " · …" + c.code.takeLast(4) else "") },
                    leadingIcon = { Box(Modifier.size(width = 30.dp, height = 20.dp).background(cardColor(c), RoundedCornerShape(4.dp))) },
                    onClick = { pick = false; onShow(c.id) },
                )
            }
        }
    }
}

/** Le code-barres redessiné (net même si la carte est abîmée). */
@Composable
fun BarcodeView(c: LoyaltyCard, modifier: Modifier = Modifier) {
    val platform = LocalPlatform.current
    val bits = remember(c.code, c.format) { if (c.code.isEmpty()) null else platform.barcode(c.code, c.format) }
    if (bits == null) return
    val twoD = bits.height > 1
    Canvas(modifier.then(if (twoD) Modifier.aspectRatio(bits.width.toFloat() / bits.height) else Modifier)) {
        val mw = size.width / bits.width
        val mh = if (twoD) size.height / bits.height else size.height
        for (y in 0 until bits.height) {
            var x = 0
            while (x < bits.width) {
                if (bits[x, y]) {
                    var e = x
                    while (e < bits.width && bits[e, y]) e++
                    drawRect(Color.Black, Offset(x * mw, y * mh), Size((e - x) * mw + 0.5f, mh + if (twoD) 0.5f else 0f))
                    x = e
                } else x++
            }
        }
    }
}

/** Code de paiement caché par des points ; l'œil l'affiche, [copy] le copie. */
@Composable
private fun PayCodeRow(code: String, copy: Boolean, big: Boolean = false) {
    var shown by remember { mutableStateOf(false) }
    val clip = LocalClipboardManager.current
    Row(
        Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).border(1.dp, Color(0xFFE3E6DF), RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text("Code de paiement", fontSize = 13.sp, color = Muted)
            Text(
                if (shown) code else "•".repeat(code.length), fontSize = if (big) 20.sp else 16.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = if (big) 6.sp else 3.sp, fontFamily = FontFamily.Monospace,
            )
        }
        Box(
            Modifier.size(RowBtn).clip(RowBtnShape).background(Pale).clickable { shown = !shown },
            contentAlignment = Alignment.Center,
        ) { Icon(if (shown) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (shown) "Cacher le code" else "Afficher le code", tint = CartBlue, modifier = Modifier.size(RowIcon)) }
        if (copy) Box(
            Modifier.size(RowBtn).clip(RowBtnShape).background(Pale).clickable { clip.setText(AnnotatedString(code)) },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.ContentCopy, "Copier le code", tint = CartBlue, modifier = Modifier.size(RowIcon)) }
    }
}

/** La carte en plein écran pour la caisse : fond blanc, luminosité au maximum ; toucher ailleurs pour revenir. */
@Composable
fun CardShowScreen(cardId: String, onClose: () -> Unit) {
    val platform = LocalPlatform.current
    val cards by Cards.cards.collectAsState()
    val c = cards.firstOrNull { it.id == cardId }
    LaunchedEffect(c == null) { if (c == null) onClose() }
    if (c == null) return
    LaunchedEffect(cardId) { Cards.used(cardId) } // tri par usage : compté ici seulement
    DisposableEffect(Unit) { platform.fullBrightness(true); onDispose { platform.fullBrightness(false) } }
    val photo = remember(c.id, c.photo) { if (c.photo) platform.loadImage(Cards.photoFile(c.id).path) else null }
    val noRipple = remember { MutableInteractionSource() }
    Surface(Modifier.fillMaxSize().clickable(interactionSource = noRipple, indication = null, onClickLabel = "Revenir", onClick = onClose), color = Color.White) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().background(cardColor(c), RoundedCornerShape(18.dp)).cardEdge(c, RoundedCornerShape(18.dp)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.CreditCard, null, tint = cardInk(c), modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(10.dp))
                Text(c.store.ifEmpty { "Carte" }, color = cardInk(c), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (c.code.isNotEmpty()) {
                val twoD = platform.barcode(c.code, c.format)?.let { it.height > 1 } == true
                BarcodeView(c, if (twoD) Modifier.fillMaxWidth(0.8f) else Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(170.dp))
                Text(Cards.pretty(c.code, c.format), fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace, letterSpacing = 2.sp, textAlign = TextAlign.Center)
            }
            if (photo != null) Image(photo, "Photo de la carte", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)))
            if (c.payCode.isNotEmpty()) PayCodeRow(c.payCode, copy = false, big = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.WbSunny, null, tint = Color(0xFFE8A20C), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Luminosité au maximum", fontSize = 13.sp, color = Muted)
            }
        }
    }
}

/**
 * Portefeuille « Mes cartes » : page de l'écran principal (2.7.11), avec le haut commun [top] (on lui passe les boutons
 * de droite) et la barre du bas [bottom] ; la fiche d'une carte et le scanner restent des pages plein écran.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardsScreen(onShow: (String) -> Unit, top: @Composable (@Composable RowScope.() -> Unit) -> Unit, bottom: @Composable () -> Unit) {
    val platform = LocalPlatform.current
    val cards by Cards.cards.collectAsState()
    var editing by remember { mutableStateOf<Pair<LoyaltyCard, Boolean>?>(null) } // (carte, nouvelle)
    var imported by remember { mutableStateOf<CardRead?>(null) } // ce qui a été lu sur l'image importée
    var reading by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }
    // partage : choix des cartes (null = pas en mode partage)
    var picking by remember { mutableStateOf<Set<String>?>(null) }
    var withPay by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // style « comme la vraie carte » : propositions trouvées (carte, enseigne), recherche en cours, message
    var found by remember { mutableStateOf<List<Pair<LoyaltyCard, BrandFound>>?>(null) }
    var searching by remember { mutableStateOf(false) }
    var searchMsg by remember { mutableStateOf<String?>(null) }
    var othersClosed by remember { mutableStateOf(false) }
    // recherche (Pascal 2026-12-12, option B) : la loupe du haut ouvre le champ, à la place du titre
    var searchOpen by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    // auto : la carte avait déjà le style de son enseigne et son magasin a changé → le nouveau logo est mis directement (2.7.2)
    fun propose(cs: List<LoyaltyCard>, all: Boolean, auto: Boolean = false) {
        if (searching) return
        searching = true; searchMsg = null
        scope.launch {
            val r = cs.filter { it.store.isNotBlank() }.mapNotNull { c -> findBrand(platform, c)?.takeIf { it.differs(c) }?.let { c to it } }
            searching = false
            if (auto) r.forEach { (c, b) -> applyBrand(c, b) }
            else if (r.isNotEmpty()) found = r else if (all) searchMsg = "Rien de nouveau trouvé."
        }
    }
    val onSaved: (LoyaltyCard, Boolean, Boolean) -> Unit = { c, storeChanged, auto -> if (storeChanged) propose(listOf(c), false, auto) }
    fun blank(code: String = "", format: String = "CODE_128", photo: Boolean = false, id: String = Cards.newId()) =
        LoyaltyCard(id, "", code, format, Cards.COLORS[cards.size % Cards.COLORS.size], photo)
    val attach = platform.rememberAttach(multiple = false) { picked, _ ->
        val p = picked.firstOrNull() ?: return@rememberAttach
        val id = Cards.newId()
        scope.launch {
            val ok = withContext(IoDispatcher) { platform.savePhoto(p, Cards.photoFile(id).path) }
            if (ok) { imported = null; editing = blank(photo = true, id = id) to true }
        }
    }
    val importer = platform.rememberAttach(multiple = false) { picked, _ ->
        val p = picked.firstOrNull() ?: return@rememberAttach
        val id = Cards.newId()
        reading = true
        scope.launch {
            val (ok, read) = withContext(IoDispatcher) { platform.savePhoto(p, Cards.photoFile(id).path) to platform.readCard(p) }
            reading = false
            if (!ok && read == null) return@launch
            imported = read ?: CardRead("", "CODE_128", false, "")
            editing = blank(read?.code ?: "", read?.format ?: "CODE_128", photo = ok, id = id).copy(store = read?.store ?: "") to true
        }
    }

    if (scanning) {
        SystemBack { scanning = false }
        CardScanScreen(onCancel = { scanning = false }) { code, format -> scanning = false; imported = null; editing = blank(code, format) to true }
        return
    }
    detail?.let { id ->
        val c = cards.firstOrNull { it.id == id }
        if (c != null) { SystemBack { detail = null }; CardDetailScreen(c, onBack = { detail = null }, onEdit = { imported = null; editing = c to false }, onShow = { onShow(c.id) }); editing?.let { (e, n) -> CardEditDialog(e, n, onSaved = onSaved) { editing = null } }; found?.let { BrandDialog(it) { found = null } }; return }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFFEEF1F8)) {
        val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        Column(Modifier.fillMaxSize().imePadding()) {
            val sel = picking
            val closeSearch = { searchOpen = false; query = "" }
            if (searchOpen) SystemBack(onBack = closeSearch)
            if (sel != null) {
                SystemBack(enabled = !searchOpen) { picking = null }
                Box(Modifier.background(Color.White).windowInsetsPadding(WindowInsets.statusBars)) {
                    if (searchOpen) SearchTop(query, { query = it }, closeSearch)
                    else ScreenTop("Cartes à partager", { picking = null }, close = true) {
                        if (cards.isNotEmpty()) SearchButton { searchOpen = true }
                    }
                }
            } else if (searchOpen) Box(Modifier.background(Color.White).windowInsetsPadding(WindowInsets.statusBars)) {
                SearchTop(query, { query = it }, closeSearch)
            }
            else top {
                if (cards.isNotEmpty()) {
                    SearchButton { searchOpen = true }
                    IconButton(onClick = { picking = emptySet(); withPay = false }, modifier = Modifier.size(RowBtn)) {
                        Icon(Icons.Filled.Share, "Partager des cartes", tint = CartBlue)
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (cards.isEmpty()) Text("Aucune carte.", fontSize = 13.sp, color = Muted)
                val (regular, others) = remember(cards) { Cards.sections(cards) }
                val tap: (LoyaltyCard) -> Unit = { c -> if (sel != null) picking = if (c.id in sel) sel - c.id else sel + c.id else onShow(c.id) }
                val q = query.trim()
                val grid: @Composable (List<LoyaltyCard>) -> Unit = { cs -> CardGrid(cs, sel, tap, q) { detail = it.id } }
                if (q.isNotEmpty()) {
                    // pendant une recherche : une seule grille, sections et « Ajouter une carte » masqués
                    val hits = (regular + others).filter { Cards.matches(it, q) }
                    if (hits.isEmpty()) Text("Aucune carte ne contient « $q ».", fontSize = 16.sp, color = Muted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp))
                    else {
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(color = CartBlue, fontWeight = FontWeight.Bold)) { append("${hits.size}") }
                                append(if (hits.size > 1) " cartes contiennent « $q »" else " carte contient « $q »")
                            },
                            fontSize = 13.sp, color = Muted,
                        )
                        grid(hits)
                    }
                } else if (regular.isNotEmpty()) {
                    SectionHead("Utilisées régulièrement", regular.size, null)
                    grid(regular)
                    if (others.isNotEmpty()) SectionHead("Autres", others.size, othersClosed.takeIf { sel == null }) { othersClosed = !othersClosed }
                    if (!othersClosed || sel != null) grid(others)
                } else grid(others)
                if (sel == null && q.isEmpty()) {
                Text("AJOUTER UNE CARTE", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue, modifier = Modifier.padding(top = 8.dp))
                GradientButton(onClick = { scanning = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Filled.QrCodeScanner, null, tint = Color.White); Spacer(Modifier.width(8.dp))
                    Text("Scanner la carte", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
                OutlineAction(Icons.Filled.Image, if (reading) "Lecture de l’image…" else "Importer une carte", Modifier.fillMaxWidth()) { if (!reading) importer.pickImages() }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineAction(Icons.Filled.Keyboard, "Saisir le numéro", Modifier.weight(1f)) { editing = blank() to true }
                    OutlineAction(Icons.Filled.PhotoCamera, "Photo de la carte", Modifier.weight(1f)) { attach.takePhoto() }
                }
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, null, tint = Muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sur ce téléphone et vos PC reliés. Envoyées ailleurs seulement si vous les partagez.", fontSize = 13.sp, color = Muted)
                }
                // lien discret : logos et couleurs des enseignes (rien d'automatique pour les cartes déjà là)
                if (cards.isNotEmpty()) Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = !searching) { propose(cards, true) }.padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Refresh, null, tint = CartBlue, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (searching) "Recherche des logos et couleurs…" else searchMsg ?: "Mettre à jour logos et couleurs", fontSize = 13.sp, color = CartBlue)
                }
                }
            }
            if (sel != null) Column(
                Modifier.fillMaxWidth().background(Color.White).padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val n = sel.size
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (n == 0) "Aucune carte cochée" else "$n carte" + (if (n > 1) "s cochées" else " cochée"), fontSize = 13.sp, color = Muted, modifier = Modifier.weight(1f))
                    TextButton(onClick = { picking = if (n == cards.size) emptySet() else cards.map { it.id }.toSet() }) {
                        Text(if (n == cards.size) "Tout décocher" else "Tout cocher", color = CartBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (cards.any { it.id in sel && it.payCode.isNotEmpty() }) Row(Modifier.fillMaxWidth().clickable { withPay = !withPay }, verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = withPay, onCheckedChange = { withPay = it })
                    Text("Avec les codes de paiement", fontSize = 16.sp)
                }
                GradientButton(onClick = {
                    platform.shareText(Cards.shareText(cards.filter { it.id in sel }, withPay))
                    picking = null
                }, modifier = Modifier.fillMaxWidth().height(52.dp), enabled = n > 0) {
                    Text(if (n == 0) "Partager" else "Partager $n carte" + if (n > 1) "s" else "", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }
            if (!imeOpen) bottom()
        }
    }
    editing?.let { (c, n) -> CardEditDialog(c, n, imported.takeIf { n }, onSaved = onSaved) { editing = null; imported = null } }
    found?.let { BrandDialog(it) { found = null } }
}

@Composable
private fun ScreenTop(title: String, onBack: () -> Unit, close: Boolean = false, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().background(Color.White).height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(RowBtn)) {
            if (close) Icon(Icons.Filled.Close, "Annuler", tint = Muted) else Icon(Icons.Filled.ArrowBack, "Retour", tint = CartBlue)
        }
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        action?.invoke()
    }
}

@Composable
private fun OutlineAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.height(RowBtn), border = BorderStroke(1.5.dp, CartBlue), shape = RoundedCornerShape(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
    ) {
        Icon(icon, null, tint = CartBlue, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp))
        Text(label, color = CartBlue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
    }
}

/** Détail d'une carte : code-barres, code de paiement (caché), modifier, montrer en caisse. */
@Composable
private fun CardDetailScreen(c: LoyaltyCard, onBack: () -> Unit, onEdit: () -> Unit, onShow: () -> Unit) {
    val platform = LocalPlatform.current
    val photo = remember(c.id, c.photo) { if (c.photo) platform.loadImage(Cards.photoFile(c.id).path) else null }
    Surface(Modifier.fillMaxSize(), color = Color(0xFFEEF1F8)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            // 2.7.10 (Pascal) : l'épingle directement sur la page de la carte, en haut à droite
            ScreenTop("Carte " + c.store, onBack) {
                val pinned = Cards.regular(c)
                IconButton(onClick = { Cards.setPinned(c.id, !pinned) }, modifier = Modifier.size(RowBtn)) {
                    Icon(
                        if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPinOutline,
                        if (pinned) "Désépingler (descendre dans Autres)" else "Épingler dans Utilisées régulièrement", tint = CartBlue,
                    )
                }
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().background(cardColor(c), RoundedCornerShape(18.dp)).cardEdge(c, RoundedCornerShape(18.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CreditCard, null, tint = cardInk(c), modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(c.store.ifEmpty { "Carte" }, color = cardInk(c), fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                }
                if (c.code.isNotEmpty()) Column(
                    Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val twoD = platform.barcode(c.code, c.format)?.let { it.height > 1 } == true
                    BarcodeView(c, if (twoD) Modifier.fillMaxWidth(0.6f) else Modifier.fillMaxWidth().height(90.dp))
                    Spacer(Modifier.height(4.dp))
                    Text(Cards.pretty(c.code, c.format), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)
                }
                if (photo != null) Image(photo, "Photo de la carte", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)))
                if (c.payCode.isNotEmpty()) PayCodeRow(c.payCode, copy = true)
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, null, tint = Muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sur ce téléphone et vos PC reliés. Envoyée ailleurs seulement si vous la partagez.", fontSize = 13.sp, color = Muted)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlineAction(Icons.Filled.Edit, "Modifier", Modifier.weight(1f), onEdit)
                    GradientButton(onClick = onShow, modifier = Modifier.weight(1f).height(RowBtn)) {
                        Text("Montrer en caisse", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
                var sharing by remember { mutableStateOf(false) }
                OutlineAction(Icons.Filled.Share, "Partager la carte", Modifier.fillMaxWidth()) { sharing = true }
                if (sharing) ShareCardDialog(c) { sharing = false }
            }
        }
    }
}

/** Partager la fiche d'une carte par le menu de partage ; le code de paiement seulement si la case est cochée. */
@Composable
private fun ShareCardDialog(c: LoyaltyCard, onDone: () -> Unit) {
    val platform = LocalPlatform.current
    var withPay by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDone,
        title = { DialogHead("Partager la carte " + c.store, onDone, { platform.shareText(Cards.shareText(listOf(c), withPay)); onDone() }, okLabel = "Partager") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.code.isNotEmpty()) Text("Numéro : " + Cards.pretty(c.code, c.format), fontSize = 16.sp)
                if (c.payCode.isNotEmpty()) {
                    Text("Code de paiement : " + c.payCode, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth().clickable { withPay = !withPay }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = withPay, onCheckedChange = { withPay = it })
                        Text("Partager aussi le code de paiement", fontSize = 16.sp)
                    }
                }
            }
        },
        confirmButton = {},
    )
}

/** Fiche de la carte : magasin, numéro, code de paiement facultatif, couleur. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardEditDialog(initial: LoyaltyCard, isNew: Boolean, imported: CardRead? = null, onSaved: (LoyaltyCard, Boolean, Boolean) -> Unit = { _, _, _ -> }, onDone: () -> Unit) {
    val platform = LocalPlatform.current
    val importedImage = remember(initial.id) { if (imported != null && initial.photo) platform.loadImage(Cards.photoFile(initial.id).path) else null }
    var store by remember { mutableStateOf(initial.store) }
    var code by remember { mutableStateOf(initial.code) }
    var pay by remember { mutableStateOf(initial.payCode) }
    var payShown by remember { mutableStateOf(false) }
    var color by remember { mutableStateOf(initial.color) }
    var colorPicked by remember { mutableStateOf(false) }
    var colorDlg by remember { mutableStateOf(false) }
    // épingle (2.7.9) : épinglée = « Utilisées régulièrement » ; enregistrée avec la carte
    var pin by remember { mutableStateOf(initial.pin) }
    val pinned = Cards.regular(initial.copy(pin = pin))
    // magasin changé (ou carte nouvelle) et couleur pas encore choisie ici : la couleur suit la nouvelle enseigne (2.7.2)
    LaunchedEffect(store) { if (!colorPicked && (isNew || !Cards.sameStore(store, initial.store))) Stores.find(store)?.let { color = it.color } }
    if (colorDlg) ColorDialog(
        "Couleur de la carte", color.takeIf { it != defaultCardColor(store) }, palette = Colors.PALETTE48, cols = 8,
        onPick = { color = it ?: defaultCardColor(store); colorPicked = true; colorDlg = false },
    ) { colorDlg = false }
    var confirmDel by remember { mutableStateOf(false) }
    val cancel = { if (isNew && initial.photo) Cards.photoFile(initial.id).delete(); onDone() }
    val save: () -> Unit = {
        val fmt = if (code == initial.code && initial.code.isNotEmpty()) initial.format else Cards.guessFormat(code)
        // Code lu dans l'image importée : la carte s'affiche avec son code-barres, l'image n'est pas gardée.
        val dropImage = imported?.barcode == true && initial.photo && code.isNotBlank()
        if (dropImage) Cards.photoFile(initial.id).delete()
        // magasin changé : l'ancien style d'enseigne ne vaut plus, une nouvelle recherche est proposée
        val storeChanged = isNew || !Cards.sameStore(store, initial.store)
        val saved = initial.copy(
            store = store.trim(), code = code.filter { !it.isWhitespace() }, format = fmt, color = color, payCode = pay, photo = initial.photo && !dropImage,
            brand = initial.brand && !storeChanged, dom = if (storeChanged) "" else initial.dom, pin = pin,
        )
        Cards.put(saved)
        onDone()
        onSaved(saved, storeChanged, initial.brand && storeChanged && !isNew)
    }
    AlertDialog(
        onDismissRequest = cancel,
        title = {
            // 2.7.5 (choix B) : croix à gauche, corbeille, coche verte à droite
            DialogHead(
                "Carte de fidélité", cancel, save, store.isNotBlank() && (code.isNotBlank() || initial.photo),
                extra = {
                    // épingler = monter dans « Utilisées régulièrement », désépingler = descendre (2.7.9, Pascal)
                    IconButton(onClick = { pin = if (pinned) -nowMs() else nowMs() }) {
                        Icon(
                            if (pinned) Icons.Filled.PushPin else Icons.Outlined.PushPinOutline,
                            if (pinned) "Désépingler (descendre dans Autres)" else "Épingler dans Utilisées régulièrement", tint = CartBlue,
                        )
                    }
                    if (!isNew) TrashButton("Supprimer la carte") { confirmDel = true }
                },
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (imported != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    if (importedImage != null) {
                        Image(importedImage, "Image importée", contentScale = ContentScale.Crop, modifier = Modifier.width(84.dp).height(54.dp).clip(RoundedCornerShape(8.dp)))
                        Spacer(Modifier.width(10.dp))
                    }
                    Column(Modifier.weight(1f)) {
                        val found = listOfNotNull(
                            "code-barres".takeIf { imported.barcode }, "numéro".takeIf { !imported.barcode && imported.code.isNotEmpty() },
                            "magasin".takeIf { imported.store.isNotEmpty() },
                        )
                        if (found.isNotEmpty()) {
                            Text("Lu sur l’image : " + found.joinToString(", ") + ".", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1C7C3A))
                            Text(if (imported.code.isEmpty()) "Saisissez le numéro, ou gardez l’image pour la caisse." else "Vérifiez avant d’enregistrer.", fontSize = 13.sp, color = Muted)
                        } else {
                            Text("Rien de lu sur l’image.", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB54708))
                            Text(if (initial.photo) "Saisissez le numéro, ou gardez l’image : elle sera montrée en caisse." else "Saisissez le numéro.", fontSize = 13.sp, color = Muted)
                        }
                    }
                }
                StoreField(store) { store = it }
                OutlinedTextField(
                    code, { code = it.trim() }, label = { Text("Numéro") }, singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    pay, { v -> pay = v.filter { it.isDigit() }.take(12) }, label = { Text("Code de paiement (facultatif)") }, singleLine = true,
                    placeholder = { Text("Chiffres seulement") },
                    visualTransformation = if (payShown) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    trailingIcon = {
                        IconButton(onClick = { payShown = !payShown }) {
                            Icon(if (payShown) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (payShown) "Cacher" else "Afficher", tint = CartBlue)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                // couleur : palette de 48 + Blanc + Aucune (2.7.2)
                // 2.7.9 : même bouton couleur (disque) que dans les fiches
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Couleur", fontSize = 13.sp, color = Muted, modifier = Modifier.weight(1f))
                    ColorButton(color) { colorDlg = true }
                }
            }
        },
        confirmButton = {},
    )
    if (confirmDel) AlertDialog(
        onDismissRequest = { confirmDel = false },
        title = { Text("Supprimer la carte ${initial.store} ?") },
        confirmButton = {
            OkButton(onClick = { Cards.delete(initial.id); confirmDel = false; onDone() }, red = true) { Text("Supprimer") }
        },
        dismissButton = { TextButton(onClick = { confirmDel = false }) { Text("Annuler") } },
    )
}

/** Scanner intégré (tous les formats de code-barres) ; le résultat est ensuite à confirmer dans la fiche. */
@Composable
private fun CardScanScreen(onCancel: () -> Unit, onCode: (String, String) -> Unit) {
    val platform = LocalPlatform.current
    val perm = platform.rememberCameraPermission()
    LaunchedEffect(Unit) { if (!perm.granted) perm.ask() }
    var got by remember { mutableStateOf(false) }
    Surface(Modifier.fillMaxSize(), color = Color(0xFF20232B)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCancel, modifier = Modifier.size(RowBtn)) { Icon(Icons.Filled.ArrowBack, "Retour", tint = Color.White) }
                Text("Scanner la carte", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.weight(1f))
                if (perm.granted) IconButton(onClick = { platform.toggleTorch() }, modifier = Modifier.size(RowBtn)) {
                    Icon(Icons.Filled.FlashlightOn, "Lampe", tint = Color.White)
                }
            }
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (perm.granted) platform.CardCamera(active = !got) { code, format -> if (!got) { got = true; onCode(code, format) } }
                Box(Modifier.fillMaxWidth(0.8f).height(170.dp).border(3.dp, Color.White, RoundedCornerShape(16.dp)))
                Column(Modifier.align(Alignment.BottomCenter).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!perm.granted) TextButton(onClick = { perm.ask() }) { Text("Autoriser l’appareil photo", color = Color(0xFF8FB4FF)) }
                    else Text("Visez le code-barres de la carte", color = Color.White, fontSize = 13.sp)
                }
            }
        }
    }
}



// ---------- Tuiles de Mes cartes : tri par usage et style « comme la vraie carte » ----------

@Composable
private fun CardGrid(cs: List<LoyaltyCard>, sel: Set<String>?, onClick: (LoyaltyCard) -> Unit, query: String = "", onDetail: (LoyaltyCard) -> Unit) {
    cs.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { c -> CardTile(c, sel, Modifier.weight(1f), { onClick(c) }, { onDetail(c) }, query) }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

/** Loupe du haut de Mes cartes : ouvre le champ de recherche. */
@Composable
private fun SearchButton(onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(RowBtn)) { Icon(Icons.Filled.Search, "Chercher une carte", tint = CartBlue) }
}

/** Haut de Mes cartes pendant une recherche : flèche retour (ferme la recherche), champ à la place du titre, croix pour effacer. */
@Composable
private fun SearchTop(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(Modifier.fillMaxWidth().background(Color.White).height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose, modifier = Modifier.size(RowBtn)) { Icon(Icons.Filled.ArrowBack, "Fermer la recherche", tint = CartBlue) }
        OutlinedTextField(
            query, onQuery, singleLine = true, modifier = Modifier.weight(1f).padding(end = 8.dp).focusRequester(focus),
            placeholder = { Text("Magasin ou numéro") },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = CartBlue) },
            trailingIcon = { if (query.isNotEmpty()) IconButton(onClick = { onQuery("") }) { Icon(Icons.Filled.Close, "Effacer la recherche", tint = Muted) } },
            shape = RoundedCornerShape(12.dp),
        )
    }
}

/** Texte avec le passage cherché surligné (majuscules et accents ignorés ; pour un numéro, espaces ignorés). */
private fun hitText(text: String, query: String): AnnotatedString {
    val q = Categories.normalize(query)
    if (q.isEmpty()) return AnnotatedString(text)
    val n = text.map { Categories.normalize(it.toString()).firstOrNull() ?: it }.joinToString("")
    var start = n.indexOf(q)
    var end = start + q.length
    if (start < 0) {
        // numéro : on cherche sans les espaces puis on revient aux positions du texte
        val idx = text.indices.filter { !text[it].isWhitespace() }
        val compact = idx.map { n[it] }.joinToString("")
        val qd = q.filterNot { it.isWhitespace() }
        val k = if (qd.isEmpty()) -1 else compact.indexOf(qd)
        if (k < 0) return AnnotatedString(text)
        start = idx[k]; end = idx[k + qd.length - 1] + 1
    }
    return buildAnnotatedString {
        append(text.substring(0, start))
        withStyle(SpanStyle(background = Color(0xFFFFE58A), color = Color(0xFF1B1F2A))) { append(text.substring(start, end)) }
        append(text.substring(end))
    }
}

/** Titre de section (« Utilisées régulièrement », « Autres ») ; [closed] non null = repliable d'une touche. */
@Composable
private fun SectionHead(title: String, n: Int, closed: Boolean?, onToggle: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).then(if (closed != null) Modifier.clickable(onClick = onToggle) else Modifier).padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue)
        Spacer(Modifier.width(6.dp))
        Text(n.toString(), fontSize = 13.sp, color = Muted, modifier = Modifier.weight(1f))
        if (closed != null) Icon(if (closed) Icons.Filled.KeyboardArrowRight else Icons.Filled.KeyboardArrowDown, if (closed) "Déplier" else "Replier", tint = CartBlue, modifier = Modifier.size(20.dp))
    }
}

/** Logo d'enseigne déjà gardé sur l'appareil pour cette carte (style vraie carte), ou null. */
@Composable
private fun brandLogo(c: LoyaltyCard): androidx.compose.ui.graphics.ImageBitmap? {
    if (!c.brand) return null
    val platform = LocalPlatform.current
    val ver by Logos.version.collectAsState()
    val d = Cards.domainOf(c)
    return remember(d, ver) { if (d.isEmpty()) null else Cards.logoFile(d).takeIf { it.exists() }?.let { platform.loadImage(it.path) } }
}

@Composable
private fun CardTile(c: LoyaltyCard, sel: Set<String>?, modifier: Modifier, onClick: () -> Unit, onDetail: () -> Unit, query: String = "") {
    val on = sel?.contains(c.id) ?: true
    val logo = brandLogo(c)
    val ink = cardInk(c)
    Box(
        modifier.height(92.dp).clip(RoundedCornerShape(14.dp)).background(cardColor(c).copy(alpha = if (on) 1f else 0.5f)).cardEdge(c, RoundedCornerShape(14.dp))
            .clickable(onClickLabel = if (sel != null) "Cocher la carte ${c.store}" else "Montrer la carte ${c.store}", onClick = onClick).padding(10.dp),
    ) {
        // recherche par numéro : le numéro entier est montré (le passage trouvé surligné), sinon les 4 derniers chiffres
        val byCode = query.isNotBlank() && c.code.isNotEmpty() && !Categories.normalize(c.store).contains(Categories.normalize(query))
        val sub = when { byCode -> hitText(c.code, query); c.code.isNotEmpty() -> AnnotatedString("…" + c.code.takeLast(4)); c.photo -> AnnotatedString("Photo"); else -> AnnotatedString("") }
        val name = hitText(c.store.ifEmpty { "Carte" }, query)
        if (logo != null) {
            // comme la vraie carte : grand logo au centre, nom du magasin en petit en haut à gauche (2.7.2), numéro en petit en bas
            Text(name, color = ink.copy(alpha = 0.9f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.TopStart).padding(end = 34.dp))
            Image(logo, c.store, contentScale = ContentScale.Fit, modifier = Modifier.align(Alignment.Center).padding(top = 8.dp).size(48.dp).clip(RoundedCornerShape(10.dp)))
            Text(sub, color = ink.copy(alpha = 0.85f), fontSize = 11.sp, modifier = Modifier.align(Alignment.BottomStart))
        } else Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.Top) {
                if (Stores.find(c.store) != null) { StoreLogo(c.store, 26.dp) {}; Spacer(Modifier.width(6.dp)) }
                Text(name, color = ink, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(30.dp))
            }
            Text(sub, color = ink.copy(alpha = 0.85f), fontSize = 11.sp)
        }
        if (sel != null) Box(
            Modifier.align(Alignment.TopEnd).size(26.dp).clip(CircleShape).background(if (on) Color.White else ink.copy(alpha = 0.22f)).border(2.dp, if (ink == Color.White) Color.White else WhiteEdge, CircleShape),
            contentAlignment = Alignment.Center,
        ) { if (on) Icon(Icons.Filled.Check, null, tint = CartBlue, modifier = Modifier.size(16.dp)) }
        else Box(
            Modifier.align(Alignment.TopEnd).size(30.dp).clip(CircleShape).background(ink.copy(alpha = 0.16f)).clickable(onClick = onDetail),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.Edit, "Détail de la carte ${c.store}", tint = ink, modifier = Modifier.size(16.dp)) }
    }
}

/** Enseigne trouvée en ligne pour une carte : son site et sa couleur (le logo est gardé dans logos/). */
private data class BrandFound(val domain: String, val color: Long) {
    /** Vrai si la carte n'a pas déjà exactement ce style. */
    fun differs(c: LoyaltyCard) = !c.brand || c.color != color || Cards.domainOf(c) != domain
}

/**
 * Cherche logo et couleur de l'enseigne de [c] : seule l'adresse du site part en ligne.
 * Couleur : celle annoncée par le site, sinon la couleur principale du logo (calculée ici), sinon celle de la liste d'enseignes.
 */
private suspend fun findBrand(platform: AppPlatform, c: LoyaltyCard): BrandFound? = withContext(IoDispatcher) {
    val chain = Stores.find(c.store)
    for (d in Brand.candidates(c.store, c.dom)) {
        val known = d == c.dom || d == chain?.domain
        val html = runCatching { platform.fetchHome(d) }.getOrNull()
        if (!known && html == null) continue
        val f = Cards.logoFile(d)
        val had = f.exists()
        if (!had && !runCatching { platform.fetchLogo(d, f.path) }.getOrDefault(false)) continue
        if (!had) Logos.version.value++
        val col = html?.let { Brand.themeColor(it) } ?: platform.imageMainColor(f.path) ?: chain?.color ?: continue
        return@withContext BrandFound(d, col)
    }
    null
}

private fun applyBrand(c: LoyaltyCard, b: BrandFound) {
    val cur = Cards.cards.value.firstOrNull { it.id == c.id } ?: return
    Cards.put(cur.copy(brand = true, color = b.color, dom = if (b.domain == Stores.find(cur.store)?.domain) "" else b.domain))
}

/** Aperçu d'une carte, en petit : avant (pastille et nom) ou après (grand logo). */
@Composable
private fun MiniCard(c: LoyaltyCard, modifier: Modifier) {
    val logo = brandLogo(c)
    Box(modifier.height(46.dp).clip(RoundedCornerShape(9.dp)).background(cardColor(c)).cardEdge(c, RoundedCornerShape(9.dp)).padding(5.dp), contentAlignment = Alignment.Center) {
        if (logo != null) {
            Text(c.store, color = cardInk(c), fontSize = 8.sp, maxLines = 1, modifier = Modifier.align(Alignment.TopStart))
            Image(logo, null, contentScale = ContentScale.Fit, modifier = Modifier.padding(top = 6.dp).size(28.dp).clip(RoundedCornerShape(6.dp)))
        }
        else Text(c.store.ifEmpty { "Carte" }, color = cardInk(c), fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.TopStart))
    }
}

/** Proposition : avant / après ; une carte = Garder / Mettre à jour, plusieurs = cases à cocher. */
@Composable
private fun BrandDialog(found: List<Pair<LoyaltyCard, BrandFound>>, onDone: () -> Unit) {
    var keep by remember(found) { mutableStateOf(found.map { it.first.id }.toSet()) }
    val one = found.size == 1
    AlertDialog(
        onDismissRequest = onDone,
        title = {
            DialogHead(
                if (one) "Style ${found[0].first.store} trouvé" else "${found.size} cartes au style de leur enseigne ?", onDone,
                { found.filter { one || it.first.id in keep }.forEach { (c, b) -> applyBrand(c, b) }; onDone() },
                one || keep.isNotEmpty(), okLabel = "Mettre à jour",
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (one) "Logo et couleur pris sur ${found[0].second.domain}" else "Logos et couleurs trouvés sur les sites des enseignes", fontSize = 13.sp, color = Muted)
                found.forEach { (c, b) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!one) Checkbox(checked = c.id in keep, onCheckedChange = { keep = if (it) keep + c.id else keep - c.id })
                        MiniCard(c.copy(brand = false), Modifier.weight(1f))
                        Icon(Icons.Filled.ArrowForward, null, tint = Muted, modifier = Modifier.padding(horizontal = 6.dp).size(18.dp))
                        MiniCard(c.copy(brand = true, color = b.color, dom = b.domain), Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {},
    )
}

/**
 * Cartes reçues par un lien de partage (2.7.2, demande de Pascal) : deux sections à cocher,
 * « Même numéro : aspect à reprendre » (carte déjà là, couleur ou style différents) et « Cartes à ajouter » (numéro absent d'ici).
 * Chaque section se coche d'un coup, ou carte par carte.
 */
@Composable
fun ReceivedCardsDialog(cs: List<LoyaltyCard>, onDone: (String?) -> Unit) {
    val (aspect, add) = remember(cs) { Cards.classify(cs) }
    val cards by Cards.cards.collectAsState()
    var keepA by remember(cs) { mutableStateOf(aspect.map { it.second.id }.toSet()) }
    var keepB by remember(cs) { mutableStateOf(add.map { it.id }.toSet()) }
    if (aspect.isEmpty() && add.isEmpty()) {
        LaunchedEffect(cs) { onDone("Déjà dans Mes cartes.") }
        return
    }
    @Composable
    fun head(title: String, ids: List<String>, keep: Set<String>, set: (Set<String>) -> Unit) {
        val state = when { keep.containsAll(ids) -> androidx.compose.ui.state.ToggleableState.On; keep.isEmpty() -> androidx.compose.ui.state.ToggleableState.Off; else -> androidx.compose.ui.state.ToggleableState.Indeterminate }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { set(if (state == androidx.compose.ui.state.ToggleableState.On) emptySet() else ids.toSet()) }, verticalAlignment = Alignment.CenterVertically) {
            TriStateCheckbox(state = state, onClick = { set(if (state == androidx.compose.ui.state.ToggleableState.On) emptySet() else ids.toSet()) })
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue, modifier = Modifier.weight(1f))
            Text("${keep.size}/${ids.size}", fontSize = 13.sp, color = Muted)
        }
    }
    AlertDialog(
        onDismissRequest = { onDone(null) },
        title = {
            DialogHead(if (cs.size > 1) "${cs.size} cartes reçues" else "Carte reçue", { onDone(null) }, {
                aspect.filter { it.second.id in keepA }.forEach { (mine, r) -> Cards.takeAspect(mine, r) }
                add.filter { it.id in keepB }.forEach { Cards.put(it) }
                val a = keepA.size; val b = keepB.size
                onDone(listOfNotNull(
                    (if (b == 1) "1 carte ajoutée" else "$b cartes ajoutées").takeIf { b > 0 },
                    (if (a == 1) "1 carte mise à jour" else "$a cartes mises à jour").takeIf { a > 0 },
                ).joinToString(", ") + ".")
            }, keepA.size + keepB.size > 0, okLabel = "Intégrer")
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (aspect.isNotEmpty()) {
                    head("Même numéro : aspect à reprendre", aspect.map { it.second.id }, keepA) { keepA = it }
                    aspect.forEach { (mine, r) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = r.id in keepA, onCheckedChange = { keepA = if (it) keepA + r.id else keepA - r.id })
                            MiniCard(mine, Modifier.weight(1f))
                            Icon(Icons.Filled.ArrowForward, null, tint = Muted, modifier = Modifier.padding(horizontal = 4.dp).size(16.dp))
                            MiniCard(r, Modifier.weight(1f))
                        }
                    }
                }
                if (add.isNotEmpty()) {
                    head("Cartes à ajouter", add.map { it.id }, keepB) { keepB = it }
                    add.forEach { r ->
                        val other = Cards.forStore(r.store, cards).isNotEmpty()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = r.id in keepB, onCheckedChange = { keepB = if (it) keepB + r.id else keepB - r.id })
                            MiniCard(r, Modifier.width(96.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(r.store.ifBlank { "Carte" } + " · …" + r.code.takeLast(4), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val sub = listOfNotNull("autre numéro que la vôtre".takeIf { other }, "avec code de paiement".takeIf { r.payCode.isNotEmpty() })
                                if (sub.isNotEmpty()) Text(sub.joinToString(" · "), fontSize = 11.sp, color = Muted)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
    )
}
