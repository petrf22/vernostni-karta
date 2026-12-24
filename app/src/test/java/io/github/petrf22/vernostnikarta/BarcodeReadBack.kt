package io.github.petrf22.vernostnikarta

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import io.github.petrf22.vernostnikarta.barcode.BarcodeRenderer
import io.github.petrf22.vernostnikarta.barcode.CodeFormat
import io.github.petrf22.vernostnikarta.barcode.ScannedCode
import org.junit.Assert.assertNotNull

/** Draws the code and reads it the way the scanner does. */
internal fun readBack(text: String, format: CodeFormat): Pair<String, CodeFormat>? {
    val matrix = BarcodeRenderer.encode(text, format)
    assertNotNull("${format.name} must encode", matrix)
    val result = MultiFormatReader().decode(
        BinaryBitmap(HybridBinarizer(MatrixSource(matrix!!, scale = 4, margin = 40))),
        ScannedCode.DECODE_HINTS + (DecodeHintType.POSSIBLE_FORMATS to listOf(format.zxing)),
    )
    return ScannedCode.fromResult(result)
}

/** The matrix blown up the way the screen shows it: whole-pixel modules on a white field. */
private class MatrixSource(matrix: BitMatrix, scale: Int, margin: Int) : LuminanceSource(
    matrix.width * scale + 2 * margin,
    (if (matrix.height == 1) 60 else matrix.height * scale) + 2 * margin,
) {
    private val pixels = ByteArray(width * height) { 0xFF.toByte() }

    init {
        val bodyHeight = height - 2 * margin
        for (y in 0 until bodyHeight) {
            val row = if (matrix.height == 1) 0 else y / scale
            for (x in 0 until matrix.width * scale) {
                if (matrix[x / scale, row]) pixels[(y + margin) * width + x + margin] = 0
            }
        }
    }

    override fun getRow(y: Int, row: ByteArray?): ByteArray {
        val out = if (row != null && row.size >= width) row else ByteArray(width)
        System.arraycopy(pixels, y * width, out, 0, width)
        return out
    }

    override fun getMatrix(): ByteArray = pixels
}
