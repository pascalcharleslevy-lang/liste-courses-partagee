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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.pascal.listecourses.data.PcLink
import fr.pascal.listecourses.sync.SyncHub
import kotlinx.coroutines.delay

private val Blue = Color(0xFF2A4BC8)
private val Muted = Color(0xFF5D6680)

/** Dégradé bleu de la maquette ListUp sur PC, repris sur les gros boutons de l'appli. */
val BlueGradient = Brush.linearGradient(listOf(Color(0xFF5B9BFF), Color(0xFF2A4BC8), Color(0xFF0B1F6E)))

/**
 * Écran « Relier un PC » (bouton PC de l'écran Listes) : la marche à suivre, l'appareil photo pour scanner
 * le QR code affiché par ListUp sur le PC, et la liste des PC déjà reliés (« Délier »).
 */
@Composable
fun PcScreen(onClose: () -> Unit) {
    val platform = LocalPlatform.current
    val perm = platform.rememberCameraPermission()
    val pcs by PcLink.pcs.collectAsState()
    val peers by SyncHub.connected.collectAsState()
    var done by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<PcLink.Pc?>(null) }
    LaunchedEffect(Unit) { if (!perm.granted) perm.ask() }
    LaunchedEffect(wrong) { if (wrong) { delay(2500); wrong = false } }

    Surface(Modifier.fillMaxSize(), color = Color(0xFFEEF1F8)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().background(Color.White).height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Filled.ArrowBack, "Retour", tint = Blue) }
                Text("Relier un PC", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. l'adresse à ouvrir sur le PC
                Step(1, "Sur le PC, ouvrez cette adresse dans le navigateur :")
                SelectionContainer {
                    Text(
                        PcLink.PAGE, color = Blue, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(12.dp),
                    )
                }
                OutlinedButton(
                    onClick = { platform.shareText("https://" + PcLink.PAGE) }, modifier = Modifier.fillMaxWidth().height(46.dp),
                    border = BorderStroke(1.5.dp, Blue), shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(Icons.Filled.Send, null, tint = Blue, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text("Envoyer l’adresse (mail, message…)", color = Blue, fontWeight = FontWeight.SemiBold)
                }
                // 2. scanner le QR code
                Step(2, "Un QR code s’affiche sur le PC. Visez-le :")
                Box(
                    Modifier.fillMaxWidth().height(300.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFF1A2238)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (perm.granted && !done) platform.QrCamera(active = !done) { code ->
                        if (PcLink.link(code)) done = true else wrong = true
                    }
                    Box(Modifier.size(200.dp).border(3.dp, if (done) Color(0xFF5BE08A) else Color(0xFF5B9BFF), RoundedCornerShape(16.dp)))
                    Column(Modifier.align(Alignment.BottomCenter).padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        when {
                            done -> Text("PC relié : vos listes y arrivent.", color = Color.White, fontWeight = FontWeight.SemiBold)
                            wrong -> Text("Ce n’est pas un code ListUp.", color = Color.White)
                            !perm.granted -> TextButton(onClick = { perm.ask() }) { Text("Autoriser l’appareil photo", color = Color(0xFF5BE08A)) }
                            else -> Text("Visez le code affiché sur le PC", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
                if (done) TextButton(onClick = { done = false }, modifier = Modifier.fillMaxWidth()) { Text("Relier un autre PC", color = Blue) }

                if (pcs.isNotEmpty()) {
                    Text("PC RELIÉS", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Blue, modifier = Modifier.padding(top = 8.dp))
                    pcs.forEach { pc ->
                        val online = pc.tid.isNotEmpty() && peers.any { it.dev == pc.tid }
                        Row(
                            Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.Computer, null, tint = Color(0xFF5B6276))
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text("PC" + if (pc.ua.isNotEmpty()) " · ${pc.ua}" else "", fontWeight = FontWeight.SemiBold)
                                Text(
                                    "relié le " + formatDate(pc.at, "d MMMM", utc = false) + " · " + when {
                                        pc.tid.isEmpty() -> "en attente du PC"
                                        online -> "Internet"
                                        else -> "Hors ligne"
                                    },
                                    fontSize = 13.sp, color = Muted,
                                )
                            }
                            OutlinedButton(onClick = { confirm = pc }, shape = RoundedCornerShape(12.dp)) { Text("Délier", color = Color(0xFFB42318)) }
                        }
                    }
                }
            }
        }
    }
    confirm?.let { pc ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Délier ce PC ?") },
            text = { Text("Il n’aura plus accès à vos listes. Ses données y sont effacées dès qu’il est en ligne.") },
            confirmButton = {
                Button(onClick = { PcLink.unlink(pc.pid); confirm = null }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB42318))) { Text("Délier") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun Step(n: Int, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).background(BlueGradient, CircleShape), contentAlignment = Alignment.Center) {
            Text("$n", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 16.sp)
    }
}
