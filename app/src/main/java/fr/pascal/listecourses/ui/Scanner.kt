package fr.pascal.listecourses.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import fr.pascal.listecourses.data.Product
import fr.pascal.listecourses.data.ProductLookup
import fr.pascal.listecourses.data.formatQty
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

private val ScanBlue = Color(0xFF2A4BC8)
private val FoundGreen = Color(0xFF5BE08A)

private enum class Phase { CAMERA, FOUND, BASES, CHOICE, NONE }

/**
 * Scan dans l'appli : 1) l'appareil photo s'ouvre ici, 2) le téléphone reconnaît le code (ZXing, sans Internet),
 * 3) le numéro part vers toutes les bases gratuites, 4) on choisit si les réponses diffèrent.
 * [onResult] reçoit le code et le produit choisi (null : à saisir à la main).
 */
@Composable
fun ScanFlow(onResult: (code: String, Product?) -> Unit, onCancel: () -> Unit) {
    val ctx = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var refused by remember { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> granted = ok; refused = !ok }
    LaunchedEffect(Unit) { if (!granted) ask.launch(Manifest.permission.CAMERA) }

    var phase by remember { mutableStateOf(Phase.CAMERA) }
    var code by remember { mutableStateOf("") }
    val status = remember { mutableStateMapOf<String, Product?>() }
    var results by remember { mutableStateOf<List<Product>>(emptyList()) }

    // Clé = le code lu, et non la phase : changer de phase ne doit pas annuler la recherche en cours.
    LaunchedEffect(code) {
        if (code.isNotEmpty()) {
            delay(700)
            phase = Phase.BASES
            val found = ProductLookup.lookupAll(code) { base, p -> status[base] = p }
            delay(500)
            // Toujours une confirmation, même avec une seule réponse.
            if (found.isEmpty()) phase = Phase.NONE else { results = found; phase = Phase.CHOICE }
        }
    }

    Dialog(onDismissRequest = onCancel, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        // Fondu entre les écrans (la caméra garde le même écran pendant « code reconnu »).
        androidx.compose.animation.Crossfade(
            targetState = if (phase <= Phase.FOUND) Phase.CAMERA else phase,
            animationSpec = androidx.compose.animation.core.tween(350), label = "scan",
        ) { screen ->
        Surface(Modifier.fillMaxSize(), color = if (screen == Phase.CAMERA) Color.Black else MaterialTheme.colorScheme.background) {
            when (screen) {
                Phase.CAMERA, Phase.FOUND -> Box(Modifier.fillMaxSize()) {
                    if (granted) CameraView(active = phase == Phase.CAMERA) { c -> if (phase == Phase.CAMERA) { code = c; phase = Phase.FOUND } }
                    // Cadre de visée
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.fillMaxWidth(0.8f).aspectRatio(1.6f)
                                .border(3.dp, if (phase == Phase.FOUND) FoundGreen else Color.White, RoundedCornerShape(14.dp)),
                        )
                    }
                    Column(
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp, start = 16.dp, end = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        when {
                            refused -> {
                                Text("Autorisez l’appareil photo pour scanner.", color = Color.White)
                                TextButton(onClick = { ask.launch(Manifest.permission.CAMERA) }) { Text("Autoriser", color = FoundGreen) }
                            }
                            phase == Phase.FOUND -> {
                                Text("Code reconnu", color = Color.White)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    code, color = Color(0xFF0B2914), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp,
                                    modifier = Modifier.background(FoundGreen, RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                            else -> Text("Visez le code-barres", color = Color.White, fontSize = 16.sp)
                        }
                    }
                    IconButton(
                        onClick = onCancel, modifier = Modifier.padding(12.dp).align(Alignment.TopStart),
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x66000000)),
                    ) { Icon(Icons.Filled.Close, "Fermer", tint = Color.White) }
                    if (granted) IconButton(
                        onClick = { Torch.toggle() }, modifier = Modifier.padding(12.dp).align(Alignment.TopEnd),
                        colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0x66000000)),
                    ) { Icon(Icons.Filled.FlashlightOn, "Lampe", tint = Color.White) }
                }
                Phase.NONE -> Column(Modifier.fillMaxSize()) {
                    Header("Code $code")
                    Column(
                        Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("Aucune base ne connaît ce produit.", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text("Saisissez-le : il sera retenu pour les prochains scans.", fontSize = 13.sp, color = Color(0xFF586055))
                        Button(onClick = { onResult(code, null) }, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Saisir à la main") }
                        TextButton(onClick = { status.clear(); code = ""; phase = Phase.CAMERA }) { Text("Scanner un autre code") }
                    }
                }
                Phase.BASES -> Column(Modifier.fillMaxSize()) {
                    Header("Recherche du code $code")
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ProductLookup.BASES.forEach { b ->
                            val done = status.containsKey(b)
                            val p = status[b]
                            Row(
                                Modifier.fillMaxWidth().border(1.dp, Color(0xFFE3E6DF), RoundedCornerShape(10.dp)).padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    if (!done) "…" else if (p != null) "✓" else "–", modifier = Modifier.width(24.dp), fontWeight = FontWeight.ExtraBold,
                                    color = if (!done) ScanBlue else if (p != null) Color(0xFF1F7A3A) else Color(0xFF9AA19A),
                                )
                                Text(b, modifier = Modifier.weight(1f))
                                Text(if (!done) "en cours" else if (p != null) "trouvé" else "rien", fontSize = 12.sp, color = Color(0xFF586055))
                            }
                        }
                        TextButton(onClick = { onResult(code, null) }, modifier = Modifier.fillMaxWidth()) { Text("Retour à la saisie manuelle") }
                    }
                }
                Phase.CHOICE -> Column(Modifier.fillMaxSize()) {
                    Header(if (results.size > 1) "Quel produit ?" else "Est-ce ce produit ?")
                    Column(Modifier.padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        results.forEach { p ->
                            Card(Modifier.fillMaxWidth().clickable { onResult(code, p) }, border = BorderStroke(1.5.dp, Color(0xFFE3E6DF))) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(p.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        listOf(p.brand, formatQty(p.qty, p.unit), p.source).filter { it.isNotBlank() }.joinToString(" · "),
                                        fontSize = 12.sp, color = Color(0xFF586055),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        androidx.compose.material3.OutlinedButton(onClick = { onResult(code, null) }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                            Text(if (results.size > 1) "Aucun : retour à la saisie manuelle" else "Non : retour à la saisie manuelle")
                        }
                    }
                }
                else -> {}
            }
        }
        }
    }
}

@Composable
private fun Header(title: String) {
    Box(Modifier.fillMaxWidth().background(ScanBlue).padding(horizontal = 16.dp, vertical = 16.dp)) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
    }
}

/** Lampe de l'appareil photo ouvert. */
private object Torch {
    var camera: Camera? = null
    private var on = false
    fun toggle() { on = !on; camera?.cameraControl?.enableTorch(on) }
    fun reset() { on = false; camera = null }
}

@Composable
private fun CameraView(active: Boolean, onCode: (String) -> Unit) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E),
                    DecodeHintType.TRY_HARDER to true,
                ),
            )
        }
    }
    val currentActive = rememberUpdated(active)
    val currentOnCode = rememberUpdated(onCode)
    val previewView = remember { PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    DisposableEffect(Unit) {
        val future = ProcessCameraProvider.getInstance(ctx)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            analysis.setAnalyzer(executor) { img ->
                val c = if (currentActive.value) decode(reader, img) else null
                img.close()
                if (c != null) previewView.post { if (currentActive.value) currentOnCode.value(c) }
            }
            runCatching {
                provider.unbindAll()
                Torch.camera = provider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
            }
        }, ContextCompat.getMainExecutor(ctx))
        onDispose {
            runCatching { future.get().unbindAll() }
            Torch.reset()
            executor.shutdown()
        }
    }
    AndroidView({ previewView }, Modifier.fillMaxSize())
}

private class Ref<T>(var value: T)

@Composable
private fun <T> rememberUpdated(v: T): Ref<T> = remember { Ref(v) }.also { it.value = v }

/** Lecture du code dans l'image (plan de luminance), à l'endroit puis tourné d'un quart de tour. */
private fun decode(reader: MultiFormatReader, img: ImageProxy): String? {
    val plane = img.planes[0]
    val w = img.width
    val h = img.height
    val stride = plane.rowStride
    val buf = plane.buffer
    buf.rewind()
    val data = ByteArray(w * h)
    for (y in 0 until h) {
        buf.position(y * stride)
        buf.get(data, y * w, w)
    }
    fun tryDecode(bytes: ByteArray, bw: Int, bh: Int): String? = try {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(PlanarYUVLuminanceSource(bytes, bw, bh, 0, 0, bw, bh, false)))).text
    } catch (_: Exception) {
        null
    } finally {
        reader.reset()
    }
    tryDecode(data, w, h)?.let { return it }
    val rot = ByteArray(w * h)
    for (y in 0 until h) for (x in 0 until w) rot[x * h + (h - 1 - y)] = data[y * w + x]
    return tryDecode(rot, h, w)
}
