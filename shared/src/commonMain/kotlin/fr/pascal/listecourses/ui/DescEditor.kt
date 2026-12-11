package fr.pascal.listecourses.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Champ Description des fiches (2.6.3, choix de Pascal) : dans la fiche, un aperçu ;
 * un appui ouvre une page plein écran, texte simple écrit au clavier du téléphone (aucune barre d'outils).
 * La croix en haut à droite (ou le retour du téléphone) revient à la fiche en gardant le texte.
 */
@Composable
internal fun DescriptionField(
    value: String, title: String, label: String = "Description", minLines: Int = 3, maxLines: Int = 6,
    fill: Boolean = false, modifier: Modifier = Modifier, big: Boolean = false, onChange: (String) -> Unit,
) {
    // 2.7.7 (Pascal) : la page plein écran est réservée aux notes ; ailleurs on écrit directement dans l'encart
    if (!big) {
        OutlinedTextField(
            value, onChange, label = { Text(label) }, minLines = minLines, maxLines = maxLines, keyboardOptions = CapKb,
            modifier = modifier.fillMaxWidth(),
        )
        return
    }
    var open by remember { mutableStateOf(false) }
    // fill : le champ prend toute la hauteur donnée (fiche Note, 2.6.5)
    Box(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value, {}, readOnly = true, label = { Text(label) },
            minLines = if (fill) 1 else minLines, maxLines = if (fill) Int.MAX_VALUE else maxLines,
            modifier = if (fill) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        )
        // couche transparente : tout appui sur le champ ouvre la page plein écran
        Box(
            Modifier.matchParentSize().padding(top = 8.dp)
                .clickable(remember { MutableInteractionSource() }, null, onClickLabel = "Ouvrir en grand") { open = true },
        )
        // double flèche d'agrandissement en bas à droite du champ (2.6.4, demande de Pascal)
        Box(
            Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 8.dp).size(32.dp)
                .background(Color(0xFFE4E9FA), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Filled.OpenInFull, null, tint = CartBlue, modifier = Modifier.size(20.dp)) }
    }
    if (open) DescriptionPage(value, title, onChange) { open = false }
}

@Composable
private fun DescriptionPage(value: String, title: String, onChange: (String) -> Unit, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val focus = remember { FocusRequester() }
        Column(Modifier.fillMaxSize().background(Color.White).systemBarsPadding().imePadding()) {
            Row(
                Modifier.fillMaxWidth().background(Color(0xFFEEF1F8)).padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                CloseX(onClose)
            }
            BasicTextField(
                value, onChange, keyboardOptions = CapKb,
                textStyle = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, color = Color(0xFF1B1F2A)),
                cursorBrush = SolidColor(CartBlue),
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp, vertical = 12.dp).focusRequester(focus),
            )
            Spacer(Modifier.height(4.dp))
        }
        // description vide : on ouvre directement le clavier ; sinon la page entière pour relire
        LaunchedEffect(Unit) { if (value.isBlank()) runCatching { focus.requestFocus() } }
    }
}
