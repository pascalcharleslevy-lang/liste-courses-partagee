package fr.pascal.listecourses.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.PlatformTextStyle
import fr.pascal.listecourses.data.Ticket
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/** Code-barres dessiné : [width] × [height] modules, [bits] ligne par ligne (true = noir). Codes 1D : height = 1. */
class BarcodeBits(val width: Int, val height: Int, val bits: BooleanArray) {
    operator fun get(x: Int, y: Int) = bits[y * width + x]
}

/** Ce qui a été reconnu sur l'image d'une carte : [barcode] vrai si le numéro vient du code-barres (sinon du texte écrit). */
data class CardRead(val code: String, val format: String, val barcode: Boolean, val store: String)

/** Fichier choisi sur le téléphone (photo ou document), pas encore ajouté à la liste. */
interface Picked

/** Boutons d'ajout : appareil photo, galerie, document. */
class Attach(val takePhoto: () -> Unit, val pickImages: () -> Unit, val pickDocs: () -> Unit)

/** Autorisation de l'appareil photo (scan du code-barres). */
interface CameraPermission {
    val granted: Boolean
    val refused: Boolean
    fun ask()
}

/**
 * Ce que les écrans communs demandent au système du téléphone (Android ou iPhone) :
 * partager, ouvrir un document, choisir des photos, filmer un code-barres, mettre l'appli à jour.
 */
interface AppPlatform {
    /** Version installée, affichée sous « ListUp ». */
    val version: String

    /** Nouvelle version disponible (Android : téléchargée depuis GitHub ; iPhone : jamais). */
    val newVersion: StateFlow<String?>
    val updateProgress: StateFlow<Float?>
    suspend fun checkUpdate()
    fun installUpdate(scope: CoroutineScope)

    /** Après avoir rejoint une liste : prévenir la synchro. */
    fun listsChanged()

    /** Envoie l'invitation par le menu de partage (mail, WhatsApp…). */
    fun shareInvite(text: String)

    /** Ouvre une photo ou un document de la liste en grand. */
    fun openDocument(t: Ticket)

    /** Vignette d'une photo de la liste (null si ce n'est pas une image ou si le fichier manque). */
    fun thumbnail(t: Ticket): ImageBitmap?

    /** [multiple] : plusieurs fichiers à la fois. [onPicked] reçoit les fichiers et leur source (camera, gallery, file). */
    @Composable
    fun rememberAttach(multiple: Boolean, onPicked: (List<Picked>, String) -> Unit): Attach

    /** Vignette d'un fichier choisi, pas encore enregistré. */
    @Composable
    fun PickedThumb(p: Picked, modifier: Modifier)

    /** Copie le fichier (image réduite) dans la liste. Long : à appeler hors du fil de l'interface. Renvoie une erreur, ou null. */
    fun importPicked(listId: String, p: Picked, source: String, item: String = ""): String?

    @Composable
    fun rememberCameraPermission(): CameraPermission

    /** Image de l'appareil photo ; [onCode] reçoit chaque code-barres lu tant que [active]. */
    @Composable
    fun BarcodeCamera(active: Boolean, onCode: (String) -> Unit)

    /** Image de l'appareil photo ; [onCode] reçoit chaque QR code lu tant que [active] (liaison d'un PC). */
    @Composable
    fun QrCamera(active: Boolean, onCode: (String) -> Unit)

    /** Partage un texte au choix de l'utilisateur (mail, message…). */
    fun shareText(text: String)

    fun toggleTorch()

    /** Image de l'appareil photo ; [onCode] reçoit (numéro, format) de chaque code lu, tous formats (carte de fidélité). */
    @Composable
    fun CardCamera(active: Boolean, onCode: (String, String) -> Unit)

    /** Code-barres à afficher (null si le numéro ne va pas avec le format). */
    fun barcode(code: String, format: String): BarcodeBits?

    /** Luminosité de l'écran au maximum (carte montrée en caisse), ou réglage normal. */
    fun fullBrightness(on: Boolean)

    /** Enregistre la photo choisie (réduite) dans le fichier [path]. */
    fun savePhoto(p: Picked, path: String): Boolean

    /**
     * Lit l'image d'une carte sur le téléphone (rien en ligne) : code-barres ou QR code, numéro écrit, enseigne.
     * null si rien n'est reconnu. Long : hors du fil de l'interface.
     */
    fun readCard(p: Picked): CardRead? = null

    /**
     * Texte d'une photo de la liste (ticket de caisse), lu sur le téléphone (rien en ligne), morceau par morceau avec sa place.
     * null si la lecture est impossible. Long : hors du fil de l'interface.
     */
    fun readText(path: String, pdf: Boolean = false): List<fr.pascal.listecourses.data.OcrBox>? = null

    /** Récupère le logo de l'enseigne sur son site et l'enregistre en PNG dans [path]. Bloquant (réseau). */
    fun fetchLogo(domain: String, path: String): Boolean

    /** Page d'accueil du site [domain] (début du HTML), ou null si le site ne répond pas. Rien d'autre n'est envoyé que l'adresse. */
    fun fetchHome(domain: String): String? = null

    /** Couleur principale (ARGB) de l'image [path], calculée sur l'appareil ; null si aucune nette. */
    fun imageMainColor(path: String): Long? = null

    /** Image d'un fichier local, ou null. */
    fun loadImage(path: String): ImageBitmap?

    /** Envoie la sauvegarde [path] vers Google Drive (fenêtre « Enregistrer dans Drive »), sans accès au compte. */
    fun exportBackup(path: String)

    /** Choix d'une sauvegarde (Google Drive…) : le fichier choisi est copié dans [dest], puis [onReady]. Renvoie l'action qui ouvre le choix. */
    @Composable
    fun rememberImportBackup(dest: String, onReady: () -> Unit): () -> Unit
}

val LocalPlatform = staticCompositionLocalOf<AppPlatform> { error("Pas de plateforme") }

/** Style de texte sans marge de police (Android) pour un centrage exact dans les bulles. */
expect val NoFontPadding: PlatformTextStyle?

/** Bouton retour du téléphone (barre Android) : fait comme la flèche retour de l'écran (rien sur iPhone). */
@androidx.compose.runtime.Composable
expect fun SystemBack(enabled: Boolean = true, onBack: () -> Unit)
