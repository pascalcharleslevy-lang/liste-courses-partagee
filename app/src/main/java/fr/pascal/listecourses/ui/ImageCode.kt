package fr.pascal.listecourses.ui

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import fr.pascal.listecourses.data.Cards
import fr.pascal.listecourses.data.OcrBox
import fr.pascal.listecourses.data.Receipt
import fr.pascal.listecourses.data.Stores

/**
 * Lecture de l'image d'une carte (photo, capture d'écran), entièrement sur le téléphone :
 * code-barres ou QR code par ZXing (plusieurs tailles, deux méthodes de seuillage, deux orientations, ZXing lit déjà à l'envers),
 * puis texte écrit par ML Kit (modèle latin intégré à l'appli) pour le numéro et l'enseigne.
 */
internal object ImageCode {
    private val formats = listOf(
        BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E, BarcodeFormat.CODE_128,
        BarcodeFormat.CODE_39, BarcodeFormat.CODE_93, BarcodeFormat.ITF, BarcodeFormat.CODABAR, BarcodeFormat.QR_CODE,
        BarcodeFormat.PDF_417, BarcodeFormat.AZTEC, BarcodeFormat.DATA_MATRIX,
    )

    /** Code-barres (ZXing), puis texte écrit (ML Kit, modèle dans l'appli, sur le téléphone) : numéro et enseigne. */
    fun readCard(cr: ContentResolver, uri: Uri): CardRead? {
        val bmp = load(cr, uri) ?: return null
        val bar = runCatching { read(bmp) }.getOrNull()
        val text = runCatching { ocr(bmp) }.getOrDefault("")
        val store = Stores.findIn(text)?.name ?: ""
        val number = if (bar == null) numberIn(text) else null
        return when {
            bar != null -> CardRead(bar.text, bar.barcodeFormat.name, true, store)
            number != null -> CardRead(number, Cards.guessFormat(number), false, store)
            store.isNotEmpty() -> CardRead("", "CODE_128", false, store)
            else -> null
        }
    }

    private fun ocr(bmp: Bitmap): String {
        val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            Tasks.await(rec.process(InputImage.fromBitmap(bmp, 0))).text
        } finally {
            rec.close()
        }
    }

    /**
     * Ticket de caisse (2.7.4, revu 2.7.5) : texte lu par ML Kit (modèle intégré, sur le téléphone), ligne par ligne avec sa place.
     * 2.7.5 : l'image est lue en grand (jusqu'à 4000 px : à 1000 px les lettres d'un long ticket ne faisaient plus que 5 px)
     * et un PDF est lu page par page (3 pages au plus), les pages mises bout à bout.
     * La photo peut être de travers : on essaie aussi tournée d'un quart de tour, et on garde le sens où l'on lit le plus d'articles.
     */
    fun readText(path: String, pdf: Boolean = false): List<OcrBox>? {
        val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            if (pdf) {
                val all = ArrayList<OcrBox>()
                var y = 0
                val ok = pdfPages(path) { bmp ->
                    val t = Tasks.await(rec.process(InputImage.fromBitmap(bmp, 0)))
                    t.textBlocks.flatMap { it.lines }.forEach { l ->
                        val b = l.boundingBox ?: return@forEach
                        all += OcrBox(l.text, b.left, b.top + y, b.right, b.bottom + y)
                    }
                    y += bmp.height
                }
                return if (ok) all else null
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 4000) sample *= 2
            val bmp = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
            var best: List<OcrBox>? = null
            var bestN = -1
            for (rot in listOf(0, 90, 270)) {
                val t = Tasks.await(rec.process(InputImage.fromBitmap(bmp, rot)))
                val boxes = t.textBlocks.flatMap { it.lines }.mapNotNull { l ->
                    val b = l.boundingBox ?: return@mapNotNull null
                    OcrBox(l.text, b.left, b.top, b.right, b.bottom)
                }
                val n = Receipt.parse(Receipt.rows(boxes)).lines.size
                if (n > bestN) { best = boxes; bestN = n }
                if (n >= 3) break
            }
            return best
        } finally {
            rec.close()
        }
    }

    /** Pages d'un PDF en images (côté le plus long ≈ 2400 px, fond blanc), 3 pages au plus, une à la fois. */
    private fun pdfPages(path: String, each: (Bitmap) -> Unit): Boolean = runCatching {
        android.os.ParcelFileDescriptor.open(java.io.File(path), android.os.ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            android.graphics.pdf.PdfRenderer(fd).use { r ->
                for (i in 0 until minOf(r.pageCount, 3)) {
                    r.openPage(i).use { pg ->
                        val k = (2400f / maxOf(pg.width, pg.height)).coerceIn(1f, 8f)
                        val bmp = Bitmap.createBitmap((pg.width * k).toInt().coerceIn(1, 2400), (pg.height * k).toInt().coerceIn(1, 2400), Bitmap.Config.ARGB_8888)
                        try {
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            pg.render(bmp, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            each(bmp)
                        } finally { bmp.recycle() }
                    }
                }
            }
        }
        true
    }.getOrDefault(false)

    /** Plus long numéro écrit (8 à 24 chiffres, espaces et tirets permis entre les chiffres). */
    internal fun numberIn(text: String): String? =
        Regex("\\d[\\d \\-]{6,}\\d").findAll(text)
            .map { m -> m.value.filter { it.isDigit() } }
            .filter { it.length in 8..24 }
            .maxByOrNull { it.length }

    private fun load(cr: ContentResolver, uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // Lecture des dimensions seules : decodeStream renvoie alors toujours null (ne pas s'en servir comme échec).
        (cr.openInputStream(uri) ?: return null).use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2400) sample *= 2
        return cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
    }

    fun read(src: Bitmap): Result? {
        val big = maxOf(src.width, src.height)
        val sizes = listOf(big, 1600, 1000, 640).filter { it <= big }.distinct()
        for (rot in listOf(0, 90)) {
            for (size in sizes) {
                val b = transform(src, rot, size.toFloat() / big)
                decode(b)?.let { return it }
            }
        }
        return null
    }

    private fun transform(src: Bitmap, rot: Int, scale: Float): Bitmap {
        if (rot == 0 && scale == 1f) return src
        val m = Matrix().apply { postScale(scale, scale); postRotate(rot.toFloat()) }
        return Bitmap.createBitmap(src, 0, 0, src.width, src.height, m, true)
    }

    private fun decode(b: Bitmap): Result? {
        val px = IntArray(b.width * b.height)
        b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
        val lum = RGBLuminanceSource(b.width, b.height, px)
        val reader = MultiFormatReader()
        val hints = mapOf(DecodeHintType.POSSIBLE_FORMATS to formats, DecodeHintType.TRY_HARDER to true)
        for (bin in listOf(HybridBinarizer(lum), GlobalHistogramBinarizer(lum))) {
            try {
                return reader.decode(BinaryBitmap(bin), hints)
            } catch (_: Exception) {
            } finally {
                reader.reset()
            }
        }
        // Image très propre (capture d'un code seul) : lecture directe.
        return try {
            reader.decode(BinaryBitmap(HybridBinarizer(lum)), hints + (DecodeHintType.PURE_BARCODE to true))
        } catch (_: Exception) {
            null
        }
    }
}
