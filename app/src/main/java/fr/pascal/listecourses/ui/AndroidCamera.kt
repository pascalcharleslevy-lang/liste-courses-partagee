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
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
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
import android.util.Size
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.HybridBinarizer
import fr.pascal.listecourses.data.Product
import fr.pascal.listecourses.data.ProductLookup
import fr.pascal.listecourses.data.formatQty
import kotlinx.coroutines.delay
import java.util.concurrent.Executors

/** Lampe de l'appareil photo ouvert. */
internal object Torch {
    var camera: Camera? = null
    private var on = false
    fun toggle() { on = !on; camera?.cameraControl?.enableTorch(on) }
    fun reset() { on = false; camera = null }
}

@Composable
internal fun CameraView(active: Boolean, onCode: (String) -> Unit, qr: Boolean = false) =
    CameraView(active, qr = qr, all = false) {
        // 2.7.11 : un UPC-E (8 chiffres compressés) est déplié en UPC-A, la forme que connaissent les bases
        onCode(if (it.barcodeFormat == BarcodeFormat.UPC_E) ProductLookup.upcEtoA(it.text) ?: it.text else it.text)
    }

/** [all] : tous les formats (cartes de fidélité : EAN, Code 128, Code 39, ITF, QR, PDF417, Aztec, DataMatrix…). */
@Composable
internal fun CameraView(active: Boolean, qr: Boolean, all: Boolean, onResult: (Result) -> Unit) {
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val reader = remember {
        MultiFormatReader().apply {
            setHints(
                mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to when {
                        all -> listOf(
                            BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E, BarcodeFormat.CODE_128,
                            BarcodeFormat.CODE_39, BarcodeFormat.CODE_93, BarcodeFormat.ITF, BarcodeFormat.CODABAR, BarcodeFormat.QR_CODE,
                            BarcodeFormat.PDF_417, BarcodeFormat.AZTEC, BarcodeFormat.DATA_MATRIX,
                        )
                        qr -> listOf(BarcodeFormat.QR_CODE)
                        else -> listOf(BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E)
                    },
                    DecodeHintType.TRY_HARDER to true,
                ),
            )
        }
    }
    // 2.7.11 : produits (EAN/UPC) : on ne garde un code qu'après 2 lectures identiques (évite un mauvais numéro)
    val product = !all && !qr
    val last = remember { Ref<Pair<String, Long>?>(null) }
    val currentActive = rememberUpdated(active)
    val currentOnCode = rememberUpdated(onResult)
    val previewView = remember { PreviewView(ctx).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    DisposableEffect(Unit) {
        val future = ProcessCameraProvider.getInstance(ctx)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            // 2.7.11 : image analysée en 1280×720 (640×480 par défaut) : les barres fines se lisent mieux
            val analysis = ImageAnalysis.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder().setResolutionStrategy(
                        ResolutionStrategy(Size(1280, 720), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER),
                    ).build(),
                )
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            analysis.setAnalyzer(executor) { img ->
                var c = if (currentActive.value) decode(reader, img, centre = product) else null
                img.close()
                if (c != null && product) {
                    val now = System.currentTimeMillis()
                    val prev = last.value
                    if (prev == null || prev.first != c.text || now - prev.second > 1500) { last.value = c.text to now; c = null }
                    else last.value = null
                }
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
private fun decode(reader: MultiFormatReader, img: ImageProxy, centre: Boolean = false): Result? {
    val plane = img.planes[0]
    val stride = plane.rowStride
    // 2.7.11 : pour les produits, seulement le carré central (il contient le cadre de visée) : lecture plus rapide
    val (x0, y0, w, h) = if (centre && img.width > img.height) listOf((img.width - img.height) / 2, 0, img.height, img.height)
        else if (centre && img.height > img.width) listOf(0, (img.height - img.width) / 2, img.width, img.width)
        else listOf(0, 0, img.width, img.height)
    val buf = plane.buffer
    buf.rewind()
    val data = ByteArray(w * h)
    for (y in 0 until h) {
        buf.position((y + y0) * stride + x0)
        buf.get(data, y * w, w)
    }
    fun tryDecode(bytes: ByteArray, bw: Int, bh: Int): Result? = try {
        reader.decodeWithState(BinaryBitmap(HybridBinarizer(PlanarYUVLuminanceSource(bytes, bw, bh, 0, 0, bw, bh, false))))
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
