package fr.pascal.listecourses.ui

import android.Manifest
import android.app.Activity
import android.view.WindowManager
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import fr.pascal.listecourses.BuildConfig
import fr.pascal.listecourses.data.Repo
import fr.pascal.listecourses.data.Ticket
import fr.pascal.listecourses.data.UpdateCheck
import fr.pascal.listecourses.sync.Sync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.StateFlow
import java.io.ByteArrayOutputStream
import java.io.File

/** Photo ou document choisi sur le téléphone (adresse Android). */
private class UriPicked(val uri: Uri) : Picked

/** Les écrans communs, branchés sur Android (mêmes gestes et mêmes écrans système qu'avant). */
class AndroidPlatform(private val ctx: Context) : AppPlatform {
    private val app = ctx.applicationContext

    override val version: String = BuildConfig.VERSION_NAME
    override val newVersion: StateFlow<String?> = UpdateCheck.newVersion
    override val updateProgress: StateFlow<Float?> = UpdateCheck.progress
    override suspend fun checkUpdate() { UpdateCheck.check() }
    override fun installUpdate(scope: CoroutineScope) = UpdateCheck.install(ctx, scope)

    override fun listsChanged() = Sync.listsChanged()

    // menu de partage d'Android : mail, WhatsApp, SMS…
    override fun shareInvite(text: String) {
        val any = Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Partager la liste avec…")
        runCatching { ctx.startActivity(any.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    override fun openDocument(t: Ticket) {
        val file = Repo.ticketFile(t.id) ?: return
        val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file.file)
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(u, t.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { ctx.startActivity(i) }
    }

    override fun thumbnail(t: Ticket): ImageBitmap? = runCatching {
        val file = Repo.ticketFile(t.id) ?: return null
        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = 4 })?.asImageBitmap()
    }.getOrNull()

    @Composable
    override fun rememberAttach(multiple: Boolean, onPicked: (List<Picked>, String) -> Unit): Attach {
        val c = LocalContext.current
        var camUri by rememberSaveable { mutableStateOf<Uri?>(null) }
        val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
            val u = camUri
            if (ok && u != null) onPicked(listOf(UriPicked(u)), "camera")
        }
        val pickImages = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(6)) { us ->
            if (us.isNotEmpty()) onPicked(us.map { UriPicked(it) }, "gallery")
        }
        val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u ->
            if (u != null) onPicked(listOf(UriPicked(u)), "gallery")
        }
        val pickDocs = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { us ->
            if (us.isNotEmpty()) onPicked(us.map { UriPicked(it) }, "file")
        }
        val pickDoc = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
            if (u != null) onPicked(listOf(UriPicked(u)), "file")
        }
        return Attach(
            takePhoto = {
                val dir = File(c.cacheDir, "camera").apply { mkdirs() }
                val u = FileProvider.getUriForFile(c, c.packageName + ".files", File(dir, "photo-${System.currentTimeMillis()}.jpg"))
                camUri = u
                takePicture.launch(u)
            },
            pickImages = {
                val req = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                if (multiple) pickImages.launch(req) else pickImage.launch(req)
            },
            pickDocs = { if (multiple) pickDocs.launch(arrayOf("*/*")) else pickDoc.launch(arrayOf("*/*")) },
        )
    }

    @Composable
    override fun PickedThumb(p: Picked, modifier: Modifier) {
        val u = (p as UriPicked).uri
        val c = LocalContext.current
        val bmp = remember(u) {
            runCatching {
                c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 8 }) }?.asImageBitmap()
            }.getOrNull()
        }
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFFE4E9FA)), contentAlignment = Alignment.Center) {
            if (bmp != null) Image(bmp, "Nouvelle photo", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            else Icon(Icons.Filled.Description, "Document", tint = Color(0xFF2A4BC8))
        }
    }

    /**
     * Image réduite pour que son plus grand côté fasse au plus [max] px (taille exacte, pas seulement par moitiés),
     * et tournée selon l'orientation EXIF de la photo (sinon un ticket pris en portrait arrive couché).
     */
    private fun loadUpright(u: android.net.Uri, max: Int): Bitmap? {
        val cr = app.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= max) sample *= 2
        val src = cr.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
        val deg = runCatching {
            cr.openInputStream(u)!!.use {
                when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }
        }.getOrDefault(0f)
        val k = minOf(1f, max.toFloat() / maxOf(src.width, src.height))
        if (deg == 0f && k == 1f) return src
        val m = android.graphics.Matrix().apply { postScale(k, k); postRotate(deg) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true).also { if (it !== src) src.recycle() }
    }

    /** Copie l'image (réduite) ou le document dans l'appli et l'ajoute à la liste (liée à [item] s'il est donné). */
    override fun importPicked(listId: String, p: Picked, source: String, item: String): String? = runCatching {
        val u = (p as UriPicked).uri
        val cr = app.contentResolver
        val mime = cr.getType(u) ?: if (source == "file") "application/octet-stream" else "image/jpeg"
        val image = mime.startsWith("image/") && mime != "image/gif" && mime != "image/svg+xml"
        var fileName = if (image) "Photo" else "Document"
        if (source == "file" || !image) cr.query(u, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) fileName = c.getString(0) ?: fileName
        }
        if (!image) {
            val bytes = cr.openInputStream(u)!!.use { it.readBytes() }
            if (bytes.size > 10_000_000) return "Document trop gros (10 Mo maximum)."
            Repo.addTicket(listId, source, mime, fileName, bytes, item)
        } else {
            // 2.7.5 : photo de la liste (ticket de caisse…) gardée en grand (3200 px) pour pouvoir la lire ;
            // photo d'un produit : 1600 px. Toujours remise dans le bon sens (orientation EXIF de l'appareil photo).
            val bmp = loadUpright(u, if (item.isEmpty()) 3200 else 1600) ?: return "Image illisible."
            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, if (item.isEmpty()) 85 else 75, out)
            Repo.addTicket(listId, source, "image/jpeg", if (source == "file") fileName.substringBeforeLast('.') else fileName, out.toByteArray(), item)
        }
        null
    }.getOrElse { "Import impossible : ${it.message}" }

    @Composable
    override fun rememberCameraPermission(): CameraPermission {
        val c = LocalContext.current
        val state = remember {
            object : CameraPermission {
                var g by mutableStateOf(ContextCompat.checkSelfPermission(c, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
                var r by mutableStateOf(false)
                var launch: () -> Unit = {}
                override val granted get() = g
                override val refused get() = r
                override fun ask() = launch()
            }
        }
        val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> state.g = ok; state.r = !ok }
        state.launch = { ask.launch(Manifest.permission.CAMERA) }
        return state
    }

    @Composable
    override fun BarcodeCamera(active: Boolean, onCode: (String) -> Unit) = CameraView(active, onCode)

    @Composable
    override fun QrCamera(active: Boolean, onCode: (String) -> Unit) = CameraView(active, onCode, qr = true)

    override fun shareText(text: String) {
        val i = Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Partager avec…")
        runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    override fun toggleTorch() = Torch.toggle()

    @Composable
    override fun CardCamera(active: Boolean, onCode: (String, String) -> Unit) =
        CameraView(active, qr = false, all = true) { onCode(it.text, it.barcodeFormat.name) }

    override fun barcode(code: String, format: String): BarcodeBits? = runCatching {
        val f = BarcodeFormat.valueOf(format)
        val hints = mapOf(EncodeHintType.MARGIN to 0, EncodeHintType.CHARACTER_SET to "UTF-8")
        val m = MultiFormatWriter().encode(code, f, 0, 0, hints)
        val w = m.width
        // codes 1D : une seule ligne suffit
        val oneD = f !in setOf(BarcodeFormat.QR_CODE, BarcodeFormat.AZTEC, BarcodeFormat.DATA_MATRIX, BarcodeFormat.PDF_417)
        val h = if (oneD) 1 else m.height
        BarcodeBits(w, h, BooleanArray(w * h) { m[it % w, if (oneD) 0 else it / w] })
    }.getOrNull()

    override fun fullBrightness(on: Boolean) {
        val a = ctx as? Activity ?: return
        val lp = a.window.attributes
        lp.screenBrightness = if (on) 1f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        a.window.attributes = lp
        if (on) a.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else a.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun savePhoto(p: Picked, path: String): Boolean = runCatching {
        val u = (p as UriPicked).uri
        val cr = app.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
        val bmp = cr.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?: return false
        File(path).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        true
    }.getOrDefault(false)

    override fun readText(path: String, pdf: Boolean): List<fr.pascal.listecourses.data.OcrBox>? =
        runCatching { ImageCode.readText(path, pdf) }.getOrNull()

    override fun readCard(p: Picked): CardRead? =
        runCatching { ImageCode.readCard(app.contentResolver, (p as UriPicked).uri) }.getOrNull()

    override fun fetchLogo(domain: String, path: String): Boolean {
        val urls = listOf(
            "https://www.$domain/apple-touch-icon.png",
            "https://$domain/apple-touch-icon.png",
            "https://icons.duckduckgo.com/ip3/$domain.ico",
        )
        for (u in urls) {
            val bmp = runCatching {
                val c = java.net.URL(u).openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 8000; c.readTimeout = 8000; c.instanceFollowRedirects = true
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) ListUp")
                try {
                    if (c.responseCode != 200) null
                    else c.inputStream.use { BitmapFactory.decodeStream(it) }
                } finally { c.disconnect() }
            }.getOrNull() ?: continue
            if (bmp.width < 32 || bmp.height < 32) continue
            return runCatching { File(path).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }; true }.getOrDefault(false)
        }
        return false
    }

    override fun fetchHome(domain: String): String? {
        for (u in listOf("https://www.$domain/", "https://$domain/")) {
            val html = runCatching {
                val c = java.net.URL(u).openConnection() as java.net.HttpURLConnection
                c.connectTimeout = 8000; c.readTimeout = 8000; c.instanceFollowRedirects = true
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) ListUp")
                try {
                    if (c.responseCode !in 200..299) null
                    else c.inputStream.use { ins ->
                        val buf = java.io.ByteArrayOutputStream(); val b = ByteArray(8192); var n: Int
                        while (buf.size() < 300_000) { n = ins.read(b); if (n < 0) break; buf.write(b, 0, n) }
                        buf.toString("UTF-8")
                    }
                } finally { c.disconnect() }
            }.getOrNull()
            if (html != null) return html
        }
        return null
    }

    override fun imageMainColor(path: String): Long? = runCatching {
        val bmp = BitmapFactory.decodeFile(path) ?: return null
        val sm = Bitmap.createScaledBitmap(bmp, 48, 48, true)
        val count = HashMap<Int, Int>(); val sum = HashMap<Int, LongArray>()
        var opaque = 0
        for (y in 0 until sm.height) for (x in 0 until sm.width) {
            val p = sm.getPixel(x, y)
            if ((p ushr 24) < 200) continue
            opaque++
            val argb = 0xFF000000L or (p.toLong() and 0xFFFFFF)
            if (!fr.pascal.listecourses.data.Brand.usable(argb)) continue
            val key = ((p shr 20) and 0xF shl 8) or ((p shr 12) and 0xF shl 4) or ((p shr 4) and 0xF)
            count[key] = (count[key] ?: 0) + 1
            val s = sum.getOrPut(key) { LongArray(3) }
            s[0] += ((p shr 16) and 0xFF).toLong(); s[1] += ((p shr 8) and 0xFF).toLong(); s[2] += (p and 0xFF).toLong()
        }
        val best = count.maxByOrNull { it.value } ?: return null
        if (opaque == 0 || best.value * 100 < opaque * 4) return null
        val s = sum[best.key]!!; val n = best.value
        0xFF000000L or ((s[0] / n) shl 16) or ((s[1] / n) shl 8) or (s[2] / n)
    }.getOrNull()

    override fun loadImage(path: String): ImageBitmap? = runCatching { BitmapFactory.decodeFile(path)?.asImageBitmap() }.getOrNull()

    // ---------- Sauvegarde : Exporter vers Drive / Importer de Drive ----------
    // ListUp ne se connecte pas au compte Google : il passe par les fenêtres d'Android et de l'appli Drive,
    // et ne voit que le fichier enregistré ou choisi.

    override fun exportBackup(path: String) {
        val f = File(path)
        val u = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).setType("application/octet-stream")
            .putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_TITLE, f.name).putExtra(Intent.EXTRA_SUBJECT, f.name)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = android.content.ClipData.newRawUri(f.name, u)
        // directement la fenêtre « Enregistrer dans Drive » ; sans l'appli Drive, le menu de partage
        val drive = Intent(send).setPackage("com.google.android.apps.docs")
        runCatching { ctx.startActivity(drive) }.onFailure {
            runCatching { ctx.startActivity(Intent.createChooser(send, "Exporter la sauvegarde").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    @Composable
    override fun rememberImportBackup(dest: String, onReady: () -> Unit): () -> Unit {
        val c = LocalContext.current
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
            if (u != null) scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        c.contentResolver.openInputStream(u)!!.use { i -> File(dest).outputStream().use { o -> i.copyTo(o, 1 shl 16) } }
                    }.isSuccess
                }
                if (ok) onReady()
            }
        }
        return { runCatching { pick.launch(arrayOf("*/*")) } }
    }
}
