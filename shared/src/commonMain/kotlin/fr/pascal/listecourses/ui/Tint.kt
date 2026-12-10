package fr.pascal.listecourses.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.pascal.listecourses.data.Colors
import fr.pascal.listecourses.data.Item
import fr.pascal.listecourses.data.ListState
import fr.pascal.listecourses.data.Repo

/*
 * Couleurs des éléments (2.6.8, choix de Pascal) : bord foncé à gauche + intérieur pâle,
 * palette de 24, couleur locale (ce téléphone et ses PC), jamais transmise aux autres.
 */

/** Intérieur pâle d'une couleur choisie. */
internal fun pale(c: Color): Color = lerp(Color.White, c, 0.16f)

/** Bande foncée de 6 dp à gauche (le conteneur coupe les coins arrondis). */
internal fun Modifier.tintBar(c: Color?): Modifier =
    if (c == null) this else drawBehind { drawRect(c, size = Size(6.dp.toPx(), size.height)) }

@Composable
internal fun rememberColors(): State<Map<String, Colors.Pick>> = Colors.all.collectAsState()

/** Couleur d'une liste ou d'une note sur l'écran Listes : la sienne, sinon celle de son groupe. */
internal fun listTint(l: ListState, group: String?, m: Map<String, Colors.Pick>): Color? =
    (Colors.of(Colors.listKey(l.id), m) ?: group?.let { Colors.of(Colors.groupKey(it), m) })?.let { Color(it) }

/** Couleur d'un produit ou d'une tâche : la sienne, sinon celle de sa catégorie (Shopping list). */
internal fun itemTint(l: ListState, x: Item, m: Map<String, Colors.Pick>): Color? =
    (Colors.of(Colors.itemKey(l.id, x.id), m) ?: if (l.isTodo) null else Colors.of(Colors.catKey(Repo.categoryOf(x)), m))?.let { Color(it) }

private val Rainbow = Brush.sweepGradient(listOf(Color(0xFFE03131), Color(0xFFFAB005), Color(0xFF2F9E44), Color(0xFF1C7ED6), Color(0xFF9C36B5), Color(0xFFE03131)))

/** Bouton rond des fiches, en haut à gauche : montre la couleur actuelle, ouvre la palette. */
@Composable
internal fun ColorButton(current: Long?, onClick: () -> Unit) {
    Box(
        Modifier.size(RowBtn).clip(RowBtnShape).border(1.5.dp, CartBlue, RowBtnShape).clickable(onClickLabel = "Couleur", onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(RowIcon).clip(CircleShape).then(if (current != null) Modifier.background(Color(current)) else Modifier.background(Rainbow)))
    }
}

/** Palette : « aucune » puis les 24 couleurs. */
@Composable
internal fun ColorDialog(title: String, current: Long?, onPick: (Long?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                CloseX(onDismiss)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                (listOf<Long?>(null) + Colors.PALETTE).chunked(5).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { c ->
                            val on = c == current
                            Box(
                                Modifier.weight(1f).aspectRatio(1f)
                                    .then(if (on) Modifier.border(2.5.dp, CartBlue, CircleShape) else Modifier)
                                    .clip(CircleShape).clickable { onPick(c) }
                                    .semantics { contentDescription = if (c == null) "Aucune couleur" else "Couleur" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(if (on) 0.78f else 1f).aspectRatio(1f).clip(CircleShape)
                                        .then(if (c == null) Modifier.background(Color.White).border(1.5.dp, Color(0xFFC9CFDC), CircleShape) else Modifier.background(Color(c))),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (c == null) Text("∅", color = Color(0xFF9AA1B3))
                                    else if (on) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        repeat(5 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = {},
    )
}
