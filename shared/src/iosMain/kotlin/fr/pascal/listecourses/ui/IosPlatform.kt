@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package fr.pascal.listecourses.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.data.Ticket
import fr.pascal.listecourses.sync.SyncHub
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.jetbrains.skia.Image
import platform.Foundation.NSBundle
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication

/**
 * Les écrans communs, branchés sur iPhone.
 * Première version : listes, saisie, messages, tri. Photos, scan et synchro avec les autres téléphones viendront ensuite.
 */
class IosPlatform : AppPlatform {
    override val version: String =
        (NSBundle.mainBundle.infoDictionary?.get("CFBundleShortVersionString") as? String) ?: "iPhone"

    override val newVersion: StateFlow<String?> = MutableStateFlow(null)
    override val updateProgress: StateFlow<Float?> = MutableStateFlow(null)
    override suspend fun checkUpdate() {}
    override fun installUpdate(scope: CoroutineScope) {}

    override fun listsChanged() = SyncHub.sayHello()

    private fun present(items: List<Any>) {
        val root = UIApplication.sharedApplication.keyWindow?.rootViewController ?: return
        val vc = UIActivityViewController(activityItems = items, applicationActivities = null)
        root.presentViewController(vc, animated = true, completion = null)
    }

    override fun shareInvite(text: String) = present(listOf(text))

    override fun openDocument(t: Ticket) {
        val f = Repo.ticketFile(t.id) ?: return
        present(listOf(NSURL.fileURLWithPath(f.path)))
    }

    override fun thumbnail(t: Ticket): ImageBitmap? = runCatching {
        val bytes = Repo.ticketBytes(t.id) ?: return null
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
    }.getOrNull()

    @Composable
    override fun rememberAttach(multiple: Boolean, onPicked: (List<Picked>, String) -> Unit): Attach =
        remember { Attach(takePhoto = {}, pickImages = {}, pickDocs = {}) }

    @Composable
    override fun PickedThumb(p: Picked, modifier: Modifier) {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFE4E9FA)))
    }

    override fun importPicked(listId: String, p: Picked, source: String, item: String): String? =
        "Pas encore disponible sur iPhone."

    @Composable
    override fun rememberCameraPermission(): CameraPermission = remember {
        object : CameraPermission {
            override val granted = false
            override val refused = true
            override fun ask() {}
        }
    }

    @Composable
    override fun BarcodeCamera(active: Boolean, onCode: (String) -> Unit) {}

    @Composable
    override fun QrCamera(active: Boolean, onCode: (String) -> Unit) {}

    override fun shareText(text: String) = present(listOf(text))

    override fun toggleTorch() {}

    @Composable
    override fun CardCamera(active: Boolean, onCode: (String, String) -> Unit) {}

    override fun barcode(code: String, format: String): BarcodeBits? = null

    override fun fullBrightness(on: Boolean) {}

    override fun savePhoto(p: Picked, path: String): Boolean = false

    override fun fetchLogo(domain: String, path: String): Boolean = false

    override fun loadImage(path: String): ImageBitmap? = runCatching {
        Image.makeFromEncoded(fr.pascal.listecourses.platform.PFile(path).readBytes()).toComposeImageBitmap()
    }.getOrNull()

    // iPhone en pause : sauvegarde pas encore faite
    override fun exportBackup(path: String) {}

    @Composable
    override fun rememberImportBackup(dest: String, onReady: () -> Unit): () -> Unit = {}
}
