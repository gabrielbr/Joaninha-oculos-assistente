package com.fersaiyan.cyanbridge.simple.bills

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer

/**
 * Reads the Pix QR code or the boleto bar code in a photo, on the phone. The codes are what the
 * bank uses, so when they can be read they are more trustworthy than reading the printed text.
 */
internal object BillCodes {
    data class Found(val qr: String?, val barcode: String?)

    fun read(photoPath: String): Found {
        val bitmap = load(photoPath) ?: return Found(null, null)
        var qr: String? = null
        var barcode: String? = null
        for (image in listOf(bitmap, rotate(bitmap))) {
            if (qr == null) qr = decode(image, BarcodeFormat.QR_CODE)
            if (barcode == null) barcode = decode(image, BarcodeFormat.ITF)?.takeIf { it.length == 44 && it.all(Char::isDigit) }
            if (qr != null && barcode != null) break
        }
        return Found(qr, barcode)
    }

    private fun decode(bitmap: Bitmap, format: BarcodeFormat): String? = runCatching {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
        MultiFormatReader().decode(
            BinaryBitmap(HybridBinarizer(source)),
            mapOf(DecodeHintType.POSSIBLE_FORMATS to listOf(format), DecodeHintType.TRY_HARDER to true),
        ).text
    }.getOrNull()

    private fun load(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 2400) sample *= 2
        return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun rotate(bitmap: Bitmap): Bitmap =
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(90f) }, true)
}
