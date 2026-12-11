package fr.pascal.listecourses.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/*
 * 2.6.1 — mêmes éléments partout (choix de Pascal sur la maquette d'harmonisation) :
 *  - bouton qui valide une fenêtre = dégradé bleu du logo (rouge pour supprimer) ;
 *  - bouton à contour = contour bleu épais 1,5, coins 12, hauteur 46 ;
 *  - fermer une fenêtre sans rien changer = croix en haut à droite (46, dessin 24) ;
 *  - supprimer = toujours une confirmation.
 */

internal val DangerRed = Color(0xFFB42318)
private val Disabled = Brush.linearGradient(listOf(Color(0xFFC9D0E3), Color(0xFFC9D0E3)))

/** Bouton qui valide une fenêtre (Enregistrer, Créer, OK…) : dégradé bleu, ou rouge pour supprimer. */
@Composable
internal fun OkButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, red: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    val bg = when {
        !enabled -> Disabled
        red -> Brush.linearGradient(listOf(DangerRed, DangerRed))
        else -> BlueGradient
    }
    Box(
        modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(12.dp)).background(bg)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(
            LocalContentColor provides Color.White,
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
        ) { Row(verticalAlignment = Alignment.CenterVertically, content = content) }
    }
}

/** Bouton à contour : contour bleu épais, coins 12, hauteur 46 (rouge pour Se désinscrire / Délier). */
@Composable
internal fun LineButton(
    onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, color: Color = CartBlue,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, modifier = modifier.height(RowBtn),
        border = BorderStroke(1.5.dp, if (enabled) color else Color(0xFFC9D0E3)), shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        ) { content() }
    }
}

/** Croix de fermeture, toujours la même : carré 46, dessin 24. */
@Composable
internal fun CloseX(onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = Color(0xFF4A5370), label: String = "Fermer") {
    Box(modifier.size(RowBtn).clip(RowBtnShape).clickable(onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Close, label, tint = tint, modifier = Modifier.size(RowIcon))
    }
}

/** Corbeille rouge, en haut à droite des fiches et des titres. */
@Composable
internal fun TrashButton(label: String, modifier: Modifier = Modifier, tint: Color = DangerRed, onClick: () -> Unit) {
    Box(modifier.size(RowBtn).clip(RowBtnShape).clickable(onClickLabel = label, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(Icons.Filled.Delete, label, tint = tint, modifier = Modifier.size(RowIcon))
    }
}

/** Confirmation avant toute suppression (choix de Pascal : toujours confirmer). */
@Composable
internal fun ConfirmDelete(title: String, text: String? = null, yes: String = "Supprimer", onYes: () -> Unit, onNo: () -> Unit) {
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text(title) },
        text = if (text != null) { { Text(text) } } else null,
        confirmButton = { OkButton(onClick = onYes, red = true) { Text(yes) } },
        dismissButton = { TextButton(onClick = onNo) { Text("Annuler") } },
    )
}


/**
 * 2.7.7 (Pascal) : suppression d'une ligne de séparation (catégorie, groupe) : deux choix, le premier
 * (garder les éléments) coché d'office. [onYes] reçoit true si les éléments en dessous sont supprimés aussi.
 * Sans [keep] (étiquette, titre de tri, « Autre ») : simple confirmation, onYes(true).
 */
@Composable
internal fun ConfirmSeparatorDelete(
    title: String, keep: Pair<String, String>?, all: Pair<String, String>, yes: String = "Supprimer",
    onYes: (Boolean) -> Unit, onNo: () -> Unit,
) {
    var withItems by remember { mutableStateOf(keep == null) }
    AlertDialog(
        onDismissRequest = onNo,
        title = { Text(title) },
        text = {
            if (keep == null) Text(all.second)
            else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SepChoice(!withItems, keep, false) { withItems = false }
                SepChoice(withItems, all, true) { withItems = true }
            }
        },
        confirmButton = { OkButton(onClick = { onYes(withItems) }, red = true) { Text(yes) } },
        dismissButton = { TextButton(onClick = onNo) { Text("Annuler") } },
    )
}

@Composable
private fun SepChoice(on: Boolean, text: Pair<String, String>, danger: Boolean, onClick: () -> Unit) {
    val edge = if (!on) Color(0xFFE1E5EE) else if (danger) DangerRed else CartBlue
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(if (!on) Color.Transparent else if (danger) Color(0xFFFDF1F0) else Color(0xFFF3F6FE))
            .border(1.5.dp, edge, RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = on, onClick = onClick, modifier = Modifier.size(24.dp),
            colors = RadioButtonDefaults.colors(selectedColor = if (danger) DangerRed else CartBlue))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(text.first, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            if (text.second.isNotEmpty()) Text(text.second, fontSize = 13.sp, color = Color(0xFF5D6680))
        }
    }
}

/** 2.7.5 (choix B de Pascal) : coche « Valider », toujours en haut à droite des fenêtres ; 2.7.7 : bleu roi, sans fond. */
internal val OkGreen = Color(0xFF2F9E44)

@Composable
internal fun CheckButton(onClick: () -> Unit, enabled: Boolean = true, red: Boolean = false, label: String = "Valider") {
    Box(
        Modifier.size(RowBtn).clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Filled.Check, label, tint = if (!enabled) Color(0xFFC9D0E3) else if (red) DangerRed else CartBlue, modifier = Modifier.size(32.dp)) }
}

/**
 * Haut d'une fenêtre de saisie (2.7.5, choix B) : croix « Annuler » tout à gauche, titre,
 * éléments en plus (couleur, corbeille…), puis la coche verte tout à droite, bien à l'écart.
 * Plus de ligne Annuler / Enregistrer en bas.
 */
@Composable
internal fun DialogHead(
    title: String, onCancel: () -> Unit, onOk: (() -> Unit)?, okEnabled: Boolean = true, okRed: Boolean = false,
    okLabel: String = "Valider", lead: @Composable RowScope.() -> Unit = {}, extra: @Composable RowScope.() -> Unit = {},
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CloseX(onCancel, label = "Annuler")
        lead()
        Spacer(Modifier.width(6.dp))
        Text(title, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        extra()
        if (onOk != null) {
            Spacer(Modifier.width(14.dp))
            CheckButton(onOk, okEnabled, okRed, okLabel)
        }
    }
}
