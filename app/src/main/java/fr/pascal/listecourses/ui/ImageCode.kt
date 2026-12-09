package fr.pascal.listecourses.ui

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer

/**
 * Lecture d'un code-barres ou QR code dans une image du téléphone (photo, capture d'écran),
 * entièrement sur le téléphone : plusieurs tailles, deux méthodes de seuillage, deux orientations (ZXing lit déjà à l'envers).
 */
internal object ImageCode {
    private val formats = listOf(
        BarcodeFormat.EAN_13, BarcodeFormat.EAN_8, BarcodeFormat.UPC_A, BarcodeFormat.UPC_E, BarcodeFormat.CODE_128,
        BarcodeFormat.CODE_39, BarcodeFormat.CODE_93, BarcodeFormat.ITF, BarcodeFormat.CODABAR, BarcodeFormat.QR_CODE,
        BarcodeFormat.PDF_417, BarcodeFormat.AZTEC, BarcodeFormat.DATA_MATRIX,
    )

    fun read(cr: ContentResolver, uri: Uri): Pair<String, String>? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2400) sample *= 2
        val bmp = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
            ?: return null
        return read(bmp)?.let { it.text to it.barcodeFormat.name }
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
