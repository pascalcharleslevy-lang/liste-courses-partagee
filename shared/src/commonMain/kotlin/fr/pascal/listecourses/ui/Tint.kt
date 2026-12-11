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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.sp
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

/** Bord gris clair du blanc (2.7.2). */
internal val WhiteEdge = Color(0xFFD5DAE5)

/** Bande foncée de 6 dp à gauche (le conteneur coupe les coins arrondis) ; blanc : bande gris clair. */
internal fun Modifier.tintBar(c: Color?): Modifier =
    if (c == null) this else { val bar = if (c == Color.White) WhiteEdge else c; drawBehind { drawRect(bar, size = Size(6.dp.toPx(), size.height)) } }

@Composable
internal fun rememberColors(): State<Map<String, Colors.Pick>> = Colors.all.collectAsState()

/** Couleur d'une liste ou d'une note sur l'écran Listes : la sienne, sinon celle de son groupe, sinon celle de sa section (2.7.2). */
internal fun listTint(l: ListState, group: String?, m: Map<String, Colors.Pick>): Color? =
    // 2.7.4 : la couleur de l'étiquette Notes ne colore que l'étiquette, pas les notes
    (Colors.of(Colors.listKey(l.id), m) ?: group?.let { Colors.of(Colors.groupKey(it), m) } ?: if (l.isNote) null else Colors.of(Colors.sectionKey(l.kindKey), m))?.let { Color(it) }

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
        Box(Modifier.size(RowIcon).clip(CircleShape).then(if (current == Colors.WHITE) Modifier.background(Color.White).border(1.5.dp, WhiteEdge, CircleShape) else if (current != null) Modifier.background(Color(current)) else Modifier.background(Rainbow)))
    }
}

/**
 * Palette (2.7.2, choix de Pascal) : « Aucune » (retour à l'affichage par défaut) et « Blanc » en haut,
 * puis [palette] (24 couleurs partout, 48 pour les cartes de fidélité) sur [cols] colonnes.
 */
@Composable
internal fun ColorDialog(
    title: String, current: Long?, palette: List<Long> = Colors.PALETTE, cols: Int = 6,
    onPick: (Long?) -> Unit, onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                CloseX(onDismiss)
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(if (cols > 6) 7.dp else 10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
                    listOf<Long?>(null, Colors.WHITE).forEach { c ->
                        val on = c == current
                        Row(
                            Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp))
                                .border(if (on) 2.5.dp else 1.5.dp, if (on) CartBlue else Color(0xFFC9CFDC), RoundedCornerShape(12.dp))
                                .background(Color.White).clickable { onPick(c) },
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(18.dp).clip(CircleShape).background(Color.White).border(1.5.dp, Color(0xFFC9CFDC), CircleShape), contentAlignment = Alignment.Center) {
                                if (c == null) Text("∅", fontSize = 11.sp, color = Color(0xFF9AA1B3))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(if (c == null) "Aucune" else "Blanc", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color(0xFF3D4459))
                        }
                    }
                }
                palette.chunked(cols).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(if (cols > 6) 7.dp else 10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { c ->
                            val on = c == current
                            Box(
                                Modifier.weight(1f).aspectRatio(1f)
                                    .then(if (on) Modifier.border(2.5.dp, CartBlue, CircleShape) else Modifier)
                                    .clip(CircleShape).clickable { onPick(c) }
                                    .semantics { contentDescription = "Couleur" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(if (on) 0.78f else 1f).aspectRatio(1f).clip(CircleShape).background(Color(c)),
                                    contentAlignment = Alignment.Center,
                                ) { if (on) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(if (cols > 6) 14.dp else 20.dp)) }
                            }
                        }
                        repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = {},
    )
}
