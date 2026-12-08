package fr.pascal.listecourses.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.pascal.listecourses.data.Backup
import fr.pascal.listecourses.platform.PFile
import fr.pascal.listecourses.platform.WrongPassword
import fr.pascal.listecourses.platform.decimalFr
import fr.pascal.listecourses.platform.nowMs
import kotlinx.coroutines.launch

private val BMuted = Color(0xFF5D6680)
private val Green = Color(0xFF1F9D55)
private val Red = Color(0xFFD93025)

/** Taille lisible : « 48 Mo », « 3,2 Mo », « 640 ko ». */
internal fun sizeLabel(b: Long): String = when {
    b >= 10L * 1024 * 1024 -> "${b / (1024 * 1024)} Mo"
    b >= 1024 * 1024 -> decimalFr(b / 1048576.0, 1) + " Mo"
    else -> "${maxOf(1, b / 1024)} ko"
}

/** « aujourd’hui », « hier », ou « lundi 7 décembre ». */
internal fun dayLabel(t: Long): String {
    val d = dateTime(t, false).date
    val today = dateTime(nowMs(), false).date
    return when (today.toEpochDays() - d.toEpochDays()) {
        0 -> "aujourd’hui"
        1 -> "hier"
        else -> formatDate(t, "EEEE d MMMM", false)
    }
}

/** Ligne « Sauvegarde » de la page À propos : date de la dernière, coche verte ou ⚠ rouge. */
@Composable
fun BackupAboutRow(onClick: () -> Unit) {
    val saved by Backup.saved.collectAsState()
    val failed by Backup.failed.collectAsState()
    val last = saved.firstOrNull()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White)
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(RowBtn).clip(RowBtnShape).background(Color(0xFFEEF2FD)), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.CloudUpload, null, tint = CartBlue)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text("Sauvegarde", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A2238))
            Row(verticalAlignment = Alignment.CenterVertically) {
                when {
                    failed -> { Icon(Icons.Filled.Warning, null, tint = Red, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
                    last != null -> { Icon(Icons.Filled.CheckCircle, null, tint = Green, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(4.dp)) }
                }
                Text(
                    when {
                        failed -> "Échec de la sauvegarde automatique"
                        last != null -> dayLabel(last.at) + " " + formatDate(last.at, "HH:mm", false)
                        else -> "Aucune"
                    },
                    fontSize = 13.sp, color = if (failed) Red else BMuted,
                )
            }
        }
        Text("›", fontSize = 20.sp, color = CartBlue, modifier = Modifier.padding(horizontal = 8.dp))
    }
}

/** Champ mot de passe avec l'œil pour l'afficher. */
@Composable
private fun PwField(label: String, value: String, onChange: (String) -> Unit, error: Boolean = false) {
    var show by remember { mutableStateOf(false) }
    OutlinedTextField(
        value, onChange, label = { Text(label) }, singleLine = true, isError = error,
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(onClick = { show = !show }) {
                Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, if (show) "Cacher" else "Afficher", tint = CartBlue)
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * Choisir (premier lancement, [first]) ou modifier ([change]) le mot de passe de sauvegarde.
 * Aucune contrainte sur le mot de passe ; pour le modifier, l'actuel est demandé.
 */
@Composable
fun BackupPasswordDialog(first: Boolean, change: Boolean, onDismiss: () -> Unit, onDone: () -> Unit) {
    var current by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var badCurrent by remember { mutableStateOf(false) }
    val mismatch = confirm.isNotEmpty() && confirm != pw
    AlertDialog(
        onDismissRequest = { if (!first) onDismiss() },
        title = { Text(if (change) "Modifier le mot de passe" else if (first) "Mot de passe de sauvegarde" else "Choisir un mot de passe") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (first) Text("ListUp sauvegarde tout sur ce téléphone chaque semaine.", fontSize = 13.sp, color = BMuted)
                if (change) {
                    PwField("Mot de passe actuel", current, { current = it; badCurrent = false }, badCurrent)
                    if (badCurrent) Text("Mot de passe incorrect", color = Red, fontSize = 13.sp)
                }
                PwField(if (change) "Nouveau" else "Mot de passe", pw, { pw = it })
                PwField("Confirmer", confirm, { confirm = it }, mismatch)
                if (mismatch) Text("Les deux saisies sont différentes", color = Red, fontSize = 13.sp)
                if (change) Text("Une sauvegarde est refaite tout de suite avec le nouveau. Les anciennes gardent l’ancien.", fontSize = 13.sp, color = BMuted)
                else Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color(0xFFFDF0E3)).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Warning, null, tint = Red, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text("Sans lui, la sauvegarde ne peut pas être ouverte. Note-le.", fontSize = 13.sp, color = BMuted)
                }
            }
        },
        confirmButton = {
            Button(enabled = pw.isNotEmpty() && pw == confirm && (!change || current.isNotEmpty()), onClick = {
                if (change && !Backup.checkPassword(current)) { badCurrent = true; return@Button }
                Backup.setPassword(pw)
                onDone()
            }) { Text(if (change) "Modifier" else "Valider") }
        },
        dismissButton = {
            TextButton(onClick = { if (first) Backup.askLater(); onDismiss() }) { Text(if (first) "Plus tard" else "Annuler") }
        },
    )
}

/** Écran Sauvegarde (depuis À propos). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupScreen(onClose: () -> Unit) {
    val platform = LocalPlatform.current
    val saved by Backup.saved.collectAsState()
    val hasPw by Backup.hasPassword.collectAsState()
    val weekly by Backup.weekly.collectAsState()
    val failed by Backup.failed.collectAsState()
    val progress by Backup.progress.collectAsState()
    val scope = rememberCoroutineScope()
    var pwDialog by remember { mutableStateOf<String?>(null) } // "set" puis action à faire : "save", "export", ou "change"
    var message by remember { mutableStateOf<String?>(null) }
    var askFile by remember { mutableStateOf<PFile?>(null) }
    var preview by remember { mutableStateOf<Backup.Preview?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun save(export: Boolean) = scope.launch {
        val s = Backup.backupNow()
        if (s == null) message = "Sauvegarde impossible. Vérifiez la place libre sur le téléphone."
        else if (export) platform.exportBackup(s.file.path)
    }
    fun need(action: String) { if (hasPw) save(action == "export") else pwDialog = action }
    val import = platform.rememberImportBackup(Backup.importFile().path) { askFile = Backup.importFile() }

    preview?.let { p ->
        RestorePreview(p, busy, onCancel = { Backup.cancel(p); preview = null }) {
            busy = true
            scope.launch { Backup.apply(p); Backup.restartApp() }
        }
        return
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFFEEF1F8)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().background(Color.White).height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose, modifier = Modifier.size(RowBtn)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = CartBlue) }
                Text("Sauvegarde", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val last = saved.firstOrNull()
                if (last == null) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Filled.CloudUpload, null, tint = CartBlue, modifier = Modifier.size(44.dp))
                        Text("Aucune sauvegarde", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text("sur ce téléphone", fontSize = 13.sp, color = BMuted)
                    }
                    GradientButton(onClick = { import() }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        Icon(Icons.Filled.CloudDownload, null, tint = Color.White); Spacer(Modifier.width(8.dp))
                        Text("Importer de Drive", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    }
                    OutlinedButton(
                        onClick = { need("save") }, modifier = Modifier.fillMaxWidth().height(RowBtn),
                        border = BorderStroke(1.5.dp, CartBlue), shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(Icons.Filled.CloudUpload, null, tint = CartBlue); Spacer(Modifier.width(8.dp))
                        Text("Sauvegarder maintenant", color = CartBlue, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    }
                } else {
                    Column(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Dernière sauvegarde", fontSize = 13.sp, color = BMuted)
                        Text(dayLabel(last.at) + " " + formatDate(last.at, "HH:mm", false), fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = CartBlue)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (failed) Icons.Filled.Warning else Icons.Filled.CheckCircle, null, tint = if (failed) Red else Green, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (failed) "La sauvegarde automatique a échoué" else sizeLabel(last.size) + " · sur ce téléphone",
                                fontSize = 13.sp, color = if (failed) Red else BMuted,
                            )
                        }
                    }
                    GradientButton(onClick = { need("save") }, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                        Icon(Icons.Filled.CloudUpload, null, tint = Color.White); Spacer(Modifier.width(8.dp))
                        Text("Sauvegarder maintenant", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    }
                }
                SettingRow(Icons.Filled.Key, "Mot de passe", if (hasPw) "••••••••" else "Aucun") {
                    IconButton(onClick = { pwDialog = if (hasPw) "change" else "set" }, modifier = Modifier.size(RowBtn)) {
                        Icon(Icons.Filled.Edit, "Modifier le mot de passe", tint = CartBlue)
                    }
                }
                val next = Backup.nextAuto()
                SettingRow(
                    Icons.Filled.DateRange, "Chaque semaine",
                    when {
                        !weekly -> "Désactivée"
                        !hasPw -> "Après le choix du mot de passe"
                        next == null || next <= nowMs() -> "Prochaine : bientôt"
                        else -> "Prochaine : " + formatDate(next, "EEEE d MMMM", false)
                    },
                ) { Switch(checked = weekly, onCheckedChange = { Backup.setWeekly(it) }, modifier = Modifier.padding(end = 8.dp)) }

                if (saved.isNotEmpty()) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp, start = 2.dp, end = 2.dp)) {
                        Text("GARDÉES", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue, modifier = Modifier.weight(1f))
                        Text(sizeLabel(saved.sumOf { it.size }) + " / 100 Mo", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue)
                    }
                    saved.forEach { s ->
                        Row(Modifier.fillMaxWidth().padding(start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(formatDate(s.at, "EEEE d MMMM HH:mm", false), fontSize = 13.sp, color = BMuted, modifier = Modifier.weight(1f))
                            Text(sizeLabel(s.size), fontSize = 13.sp, color = BMuted)
                            IconButton(onClick = { askFile = s.file }, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Filled.Restore, "Restaurer cette sauvegarde", tint = CartBlue, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                Text("NOUVEAU TÉLÉPHONE", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue, modifier = Modifier.padding(top = 8.dp, start = 2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DriveButton(Icons.Filled.CloudUpload, "Exporter vers Drive", Modifier.weight(1f)) { need("export") }
                    DriveButton(Icons.Filled.CloudDownload, "Importer de Drive", Modifier.weight(1f)) { import() }
                }
            }
        }
    }

    pwDialog?.let { action ->
        BackupPasswordDialog(first = false, change = action == "change", onDismiss = { pwDialog = null }) {
            pwDialog = null
            when (action) {
                "save", "change", "set" -> save(false)
                "export" -> save(true)
            }
        }
    }
    progress?.let { p ->
        AlertDialog(
            onDismissRequest = {},
            icon = { Icon(Icons.Filled.CloudUpload, null, tint = CartBlue, modifier = Modifier.size(40.dp)) },
            title = { Text("Sauvegarde en cours") },
            text = {
                Column {
                    LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
                    Text("On peut quitter cet écran, elle continue.", fontSize = 13.sp, color = BMuted)
                }
            },
            confirmButton = {},
        )
    }
    askFile?.let { f ->
        RestorePasswordDialog(f, onCancel = { askFile = null; Backup.cancel(null) }) { p -> askFile = null; preview = p }
    }
    message?.let { m ->
        AlertDialog(onDismissRequest = { message = null }, text = { Text(m) }, confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } })
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, sub: String, end: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(RowBtn).clip(RowBtnShape).background(Color(0xFFEEF2FD)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = CartBlue) }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, fontSize = 13.sp, color = BMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        end()
    }
}

@Composable
private fun DriveButton(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, modifier = modifier.height(RowBtn), border = BorderStroke(1.5.dp, CartBlue), shape = RoundedCornerShape(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
    ) {
        Icon(icon, null, tint = CartBlue, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(6.dp))
        Text(label, color = CartBlue, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
    }
}

/** Mot de passe du fichier à restaurer (peut être un ancien mot de passe). */
@Composable
private fun RestorePasswordDialog(file: PFile, onCancel: () -> Unit, onOpened: (Backup.Preview) -> Unit) {
    val scope = rememberCoroutineScope()
    var pw by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onCancel() },
        title = { Text("Mot de passe de ce fichier") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!file.name.startsWith("restauration")) Text(file.name, fontSize = 13.sp, color = BMuted)
                PwField("Mot de passe", pw, { pw = it; error = null }, error != null)
                error?.let { e ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, null, tint = Red, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                        Text(e, color = Red, fontSize = 13.sp)
                    }
                }
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(enabled = pw.isNotEmpty() && !busy, onClick = {
                busy = true
                scope.launch {
                    try { onOpened(Backup.open(file, pw)) }
                    catch (e: WrongPassword) { error = "Mot de passe incorrect" }
                    catch (e: Throwable) { error = e.message?.takeIf { it.isNotBlank() } ?: "Ce fichier ne peut pas être ouvert" }
                    busy = false
                }
            }) { Text("Ouvrir") }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onCancel) { Text("Annuler") } },
    )
}

/** Ce que la sauvegarde ajouterait, puis « Ajouter au téléphone ». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RestorePreview(p: Backup.Preview, busy: Boolean, onCancel: () -> Unit, onApply: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = Color(0xFFEEF1F8)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
            Row(Modifier.fillMaxWidth().background(Color.White).height(64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCancel, enabled = !busy, modifier = Modifier.size(RowBtn)) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = CartBlue) }
                Column {
                    Text("Restaurer", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                    if (p.at > 0) Text("Sauvegarde du " + formatDate(p.at, "EEEE d MMMM", false), fontSize = 13.sp, color = BMuted)
                }
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (p.empty) {
                    Text("Rien ne manque sur ce téléphone.", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 12.dp))
                } else {
                    Text("Ce qui manque sur ce téléphone", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), maxItemsInEachRow = 2) {
                        Tile(p.newLists.size, "listes", Modifier.weight(1f))
                        Tile(p.items, "produits et tâches", Modifier.weight(1f))
                        Tile(p.files, "photos et documents", Modifier.weight(1f))
                        Tile(p.cards, "cartes", Modifier.weight(1f))
                    }
                    if (p.newLists.isNotEmpty()) {
                        Text("LISTES AJOUTÉES", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CartBlue, modifier = Modifier.padding(top = 8.dp))
                        p.newLists.forEach { n ->
                            Text(n, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White).padding(12.dp))
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Filled.Lock, null, tint = BMuted, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                    Text("Rien n’est effacé ni remplacé : on ajoute seulement.", fontSize = 13.sp, color = BMuted)
                }
            }
            Box(Modifier.padding(12.dp)) {
                if (p.empty) OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(RowBtn)) { Text("Fermer") }
                else GradientButton(onClick = onApply, enabled = !busy, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    Icon(Icons.Filled.CloudDownload, null, tint = Color.White); Spacer(Modifier.width(8.dp))
                    Text(if (busy) "Ajout en cours…" else "Ajouter au téléphone", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun Tile(n: Int, label: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Color.White).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text("+$n", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = CartBlue)
        Text(label, fontSize = 13.sp, color = BMuted, textAlign = TextAlign.Start)
    }
}
