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
import androidx.compose.ui.geometry.Offset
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

/**
 * Bouton couleur : le disque multicolore (ou la couleur actuelle). 2.7.9 (Pascal) : même cadre que les boutons
 * appareil photo / galerie / trombone (fond blanc, contour bleu fin, 46 dp), et le même disque partout où l'on choisit une couleur.
 */
@Composable
internal fun ColorButton(current: Long?, onClick: () -> Unit) {
    androidx.compose.material3.Surface(
        onClick = onClick, shape = RowBtnShape, color = Color.White,
        border = androidx.compose.foundation.BorderStroke(1.dp, CartBlue), modifier = Modifier.size(RowBtn),
    ) {
        Box(contentAlignment = Alignment.Center) { ColorDot(current, RowIcon) }
    }
}

/** Disque de couleur : la couleur [current], sinon multicolore (« Couleur » des menus, 2.7.9). */
@Composable
internal fun ColorDot(current: Long? = null, size: androidx.compose.ui.unit.Dp = 22.dp) {
    Box(Modifier.size(size).clip(CircleShape).then(if (current == Colors.WHITE) Modifier.background(Color.White).border(1.5.dp, WhiteEdge, CircleShape) else if (current != null) Modifier.background(Color(current)) else Modifier.background(Rainbow)))
}

/**
 * Palette (2.7.5) : « pas de couleur » (rond barré, retour à l’affichage par défaut) et blanc en tête de la grille,
 * puis [palette] (22 couleurs partout, 46 pour les cartes : 24 et 48 ronds en tout) sur [cols] colonnes.
 */
@Composable
internal fun ColorDialog(
    title: String, current: Long?, palette: List<Long> = Colors.PALETTE, cols: Int = 6,
    onPick: (Long?) -> Unit, onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { DialogHead(title, onDismiss, null) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(if (cols > 6) 7.dp else 10.dp)) {
                // 2.7.5 (Pascal) : « pas de couleur » (rond barré) et blanc sont deux ronds de la grille, en tête
                (listOf<Long?>(null, Colors.WHITE) + palette).chunked(cols).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(if (cols > 6) 7.dp else 10.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { c ->
                            val on = c == current
                            val pale = c == null || c == Colors.WHITE
                            Box(
                                Modifier.weight(1f).aspectRatio(1f)
                                    .then(if (on) Modifier.border(2.5.dp, CartBlue, CircleShape) else Modifier)
                                    .clip(CircleShape).clickable { onPick(c) }
                                    .semantics { contentDescription = when (c) { null -> "Pas de couleur"; Colors.WHITE -> "Blanc"; else -> "Couleur" } },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.fillMaxWidth(if (on) 0.78f else 1f).aspectRatio(1f).clip(CircleShape).background(Color(c ?: Colors.WHITE))
                                        .then(if (pale) Modifier.border(1.5.dp, Color(0xFFC9CFDC), CircleShape) else Modifier)
                                        .then(if (c == null) Modifier.drawBehind {
                                            // rond barré : trait en diagonale
                                            drawLine(Color(0xFFD93025), Offset(size.width * 0.2f, size.height * 0.8f), Offset(size.width * 0.8f, size.height * 0.2f), strokeWidth = 2.dp.toPx())
                                        } else Modifier),
                                    contentAlignment = Alignment.Center,
                                ) { if (on) Icon(Icons.Filled.Check, null, tint = if (pale) CartBlue else Color.White, modifier = Modifier.size(if (cols > 6) 14.dp else 20.dp)) }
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
