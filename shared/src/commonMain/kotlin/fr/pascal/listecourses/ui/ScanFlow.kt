package fr.pascal.listecourses.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import fr.pascal.listecourses.data.BaseAnswer
import fr.pascal.listecourses.data.Product
import fr.pascal.listecourses.data.ProductLookup
import fr.pascal.listecourses.data.formatQty
import kotlinx.coroutines.delay

private val ScanBlue = Color(0xFF2A4BC8)
private val FoundGreen = Color(0xFF5BE08A)

private enum class Phase { CAMERA, FOUND, BASES, CHOICE, NONE }

/**
 * Scan dans l'appli : 1) l'appareil photo s'ouvre ici, 2) le téléphone reconnaît le code (ZXing, sans Internet),
 * 3) le numéro part vers toutes les bases gratuites, 4) on choisit si les réponses diffèrent.
 * [onResult] reçoit le code et le produit choisi (null : à saisir à la main).
 */
@Composable
fun ScanFlow(onResult: (code: String, Product?) -> Unit, onCancel: () -> Unit) {
    val platform = LocalPlatform.current
    val perm = platform.rememberCameraPermission()
    val granted = perm.granted
    val refused = perm.refused
    LaunchedEffect(Unit) { if (!perm.granted) perm.ask() }

    var phase by remember { mutableStateOf(Phase.CAMERA) }
    var code by remember { mutableStateOf("") }
    val status = remember { mutableStateMapOf<String, BaseAnswer>() }
    var attempt by remember { mutableStateOf(0) }
    var results by remember { mutableStateOf<List<Product>>(emptyList()) }

    // Clé = le code lu, et non la phase : changer de phase ne doit pas annuler la recherche en cours.
    LaunchedEffect(code, attempt) {
        if (code.isNotEmpty()) {
            if (attempt == 0) delay(700)
            status.clear()
            phase = Phase.BASES
            val found = ProductLookup.lookupAll(code) { base, a, _ -> status[base] = a }
            delay(500)
            // Toujours une confirmation, même avec une seule réponse.
            if (found.isEmpty()) phase = Phase.NONE else { results = found; phase = Phase.CHOICE }
        }
    }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Fondu entre les écrans (la caméra garde le même écran pendant « code reconnu »).
        androidx.compose.animation.Crossfade(
            targetState = if (phase <= Phase.FOUND) Phase.CAMERA else phase,
            animationSpec = androidx.compose.animation.core.tween(350), label = "scan",
        ) { screen ->
        Surface(Modifier.fillMaxSize(), color = if (screen == Phase.CAMERA) Color.Black else MaterialTheme.colorScheme.background) {
            when (screen) {
                Phase.CAMERA, Phase.FOUND -> Box(Modifier.fillMaxSize()) {
                    if (granted) platform.BarcodeCamera(active = phase == Phase.CAMERA) { c -> if (phase == Phase.CAMERA) { code = c; phase = Phase.FOUND } }
                    // Cadre de visée
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.fillMaxWidth(0.8f).aspectRatio(1.6f)
                                .border(3.dp, if (phase == Phase.FOUND) FoundGreen else Color.White, RoundedCornerShape(14.dp)),
                        )
                    }
                    Column(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp, start = 16.dp, end = 16.dp), // 2.7.6 : au-dessus de la barre du téléphone
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when {
                            refused -> {
                                Text("Autorisez l’appareil photo pour scanner.", color = Color.White)
                                TextButton(onClick = { perm.ask() }) { Text("Autoriser", color = FoundGreen) }
                            }
                            phase == Phase.FOUND -> {
                                Text("Code reconnu", color = Color.White)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    code, color = Color(0xFF0B2914), fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                                    modifier = Modifier.background(FoundGreen, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                            else -> Text("Visez le code-barres", color = Color.White, fontSize = 16.sp)
                        }
                    }
                    IconButton(
                        onClick = onCancel, modifier = Modifier.padding(12.dp).align(Alignment.TopStart).size(RowBtn),
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x66000000)),
                    ) { Icon(Icons.Filled.Close, "Fermer", tint = Color.White) }
                    if (granted) IconButton(
                        onClick = { platform.toggleTorch() }, modifier = Modifier.padding(12.dp).align(Alignment.TopEnd).size(RowBtn),
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x66000000)),
                    ) { Icon(Icons.Filled.FlashlightOn, "Lampe", tint = Color.White) }
                }
                Phase.NONE -> Column(Modifier.fillMaxSize()) {
                    Header("Code $code")
                    Column(
                        Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // 2.7.11 : on distingue « inconnu » de « pas de réponse » (réseau, serveur saturé)
                        val noAnswer = status[ProductLookup.OFF]?.let { it == BaseAnswer.BUSY || it == BaseAnswer.OFFLINE || it == BaseAnswer.ERROR } == true
                        Text(
                            if (noAnswer) "Les bases n’ont pas pu répondre." else "Aucune base ne connaît ce produit.",
                            fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            if (noAnswer) "Open Food Facts : ${status[ProductLookup.OFF]?.label}. Réessayez dans un moment ou saisissez-le."
                            else "Saisissez-le : il sera retenu pour les prochains scans.",
                            fontSize = 13.sp, color = Color(0xFF586055),
                        )
                        OkButton(onClick = { onResult(code, null) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Saisir à la main") }
                        if (noAnswer) LineButton(onClick = { attempt++ }, modifier = Modifier.fillMaxWidth()) { Text("Réessayer") }
                        TextButton(onClick = { status.clear(); code = ""; phase = Phase.CAMERA }) { Text("Scanner un autre code") }
                    }
                }
                Phase.BASES -> Column(Modifier.fillMaxSize()) {
                    Header("Recherche du code $code")
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProductLookup.BASES.forEach { b ->
                            val a = status[b]
                            val done = a != null
                            val ok = a == BaseAnswer.FOUND
                            Row(
                                Modifier.fillMaxWidth().border(1.dp, Color(0xFFE3E6DF), RoundedCornerShape(10.dp)).padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (!done) "…" else if (ok) "✓" else "–", modifier = Modifier.width(24.dp), fontWeight = FontWeight.SemiBold,
                                    color = if (!done) ScanBlue else if (ok) Color(0xFF1F7A3A) else Color(0xFF9AA19A),
                                )
                                Text(ProductLookup.baseTitle(b), modifier = Modifier.weight(1f))
                                Text(a?.label ?: "en cours", fontSize = 13.sp, color = Color(0xFF586055))
                            }
                        }
                        TextButton(onClick = { onResult(code, null) }, modifier = Modifier.fillMaxWidth()) { Text("Retour à la saisie manuelle") }
                    }
                }
                Phase.CHOICE -> Column(Modifier.fillMaxSize()) {
                    Header(if (results.size > 1) "Quel produit ?" else "Est-ce ce produit ?")
                    Column(Modifier.padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        results.forEach { p ->
                            Card(Modifier.fillMaxWidth().clickable { onResult(code, p) }, border = BorderStroke(1.5.dp, Color(0xFFE3E6DF))) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(p.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        listOf(p.brand, formatQty(p.qty, p.unit), p.source).filter { it.isNotBlank() }.joinToString(" · "),
                                        fontSize = 13.sp, color = Color(0xFF586055),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        LineButton(onClick = { onResult(code, null) }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (results.size > 1) "Aucun : retour à la saisie manuelle" else "Non : retour à la saisie manuelle")
                        }
                    }
                }
                else -> {}
            }
        }
        }
    }
}

@Composable
private fun Header(title: String) {
    Box(Modifier.fillMaxWidth().background(ScanBlue).padding(horizontal = 16.dp, vertical = 16.dp)) {
        Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
    }
}
