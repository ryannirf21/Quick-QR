package com.example.qr

import android.graphics.Bitmap
import android.graphics.Color
import com.example.model.QrComplexityOption
import com.example.model.QrResolutionOption
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Arrays

data class GeneratedQrPreview(
    val bitmap: Bitmap,
    val matrixModules: Int
)

object QrGenerator {

    private const val PREVIEW_RENDER_PX = 512
    private const val STANDARD_QUIET_ZONE_MODULES = 2

    suspend fun generatePreview(
        content: String,
        complexityOption: QrComplexityOption,
        dispatcher: CoroutineDispatcher = Dispatchers.Default
    ): GeneratedQrPreview = withContext(dispatcher) {
        val (bitmap, moduleCount) = encodeToBitmap(
            content = content,
            targetSizePx = PREVIEW_RENDER_PX,
            errorCorrectionLevel = complexityOption.errorCorrectionLevel
        )
        GeneratedQrPreview(
            bitmap = bitmap,
            matrixModules = moduleCount
        )
    }

    suspend fun generateExportBitmap(
        content: String,
        complexityOption: QrComplexityOption,
        resolutionOption: QrResolutionOption,
        dispatcher: CoroutineDispatcher = Dispatchers.Default
    ): Bitmap = withContext(dispatcher) {
        encodeToBitmap(
            content = content,
            targetSizePx = resolutionOption.pixels,
            errorCorrectionLevel = complexityOption.errorCorrectionLevel
        ).first
    }

    private fun encodeToBitmap(
        content: String,
        targetSizePx: Int,
        errorCorrectionLevel: ErrorCorrectionLevel
    ): Pair<Bitmap, Int> {
        val hints = mapOf(
            EncodeHintType.CHARACTER_SET to "UTF-8",
            EncodeHintType.ERROR_CORRECTION to errorCorrectionLevel,
            EncodeHintType.MARGIN to 0
        )
        val rawMatrix = QRCodeWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            0,
            0,
            hints
        )

        val matrixWidth = rawMatrix.width
        val matrixHeight = rawMatrix.height
        val totalWidthModules = matrixWidth + (STANDARD_QUIET_ZONE_MODULES * 2)
        val totalHeightModules = matrixHeight + (STANDARD_QUIET_ZONE_MODULES * 2)

        val moduleSizePx = (targetSizePx / maxOf(totalWidthModules, totalHeightModules)).coerceAtLeast(1)
        val outputWidth = maxOf(targetSizePx, totalWidthModules * moduleSizePx)
        val outputHeight = maxOf(targetSizePx, totalHeightModules * moduleSizePx)

        val drawnWidth = totalWidthModules * moduleSizePx
        val drawnHeight = totalHeightModules * moduleSizePx
        val leftPadding = (outputWidth - drawnWidth) / 2
        val topPadding = (outputHeight - drawnHeight) / 2

        val pixels = IntArray(outputWidth * outputHeight)
        Arrays.fill(pixels, Color.WHITE)

        for (my in 0 until matrixHeight) {
            val startY = topPadding + (my + STANDARD_QUIET_ZONE_MODULES) * moduleSizePx
            for (mx in 0 until matrixWidth) {
                if (rawMatrix.get(mx, my)) {
                    val startX = leftPadding + (mx + STANDARD_QUIET_ZONE_MODULES) * moduleSizePx
                    for (py in startY until (startY + moduleSizePx)) {
                        val rowOffset = py * outputWidth
                        Arrays.fill(pixels, rowOffset + startX, rowOffset + startX + moduleSizePx, Color.BLACK)
                    }
                }
            }
        }

        val bitmap = Bitmap.createBitmap(outputWidth, heightOrWidth(outputHeight), Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, outputWidth, 0, 0, outputWidth, outputHeight)
        return bitmap to matrixWidth
    }

    private fun heightOrWidth(value: Int): Int = value
}
