package com.example.model

import androidx.annotation.StringRes
import com.example.R
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

enum class QrComplexityOption(
    val errorCorrectionLevel: ErrorCorrectionLevel,
    val recoveryPercent: Int,
    val fileTag: String,
    @StringRes val labelRes: Int,
    @StringRes val subtitleRes: Int,
    @StringRes val hintRes: Int
) {
    LOW(
        errorCorrectionLevel = ErrorCorrectionLevel.L,
        recoveryPercent = 7,
        fileTag = "Simpel",
        labelRes = R.string.complexity_low,
        subtitleRes = R.string.complexity_low_subtitle,
        hintRes = R.string.complexity_low_hint
    ),
    MEDIUM(
        errorCorrectionLevel = ErrorCorrectionLevel.M,
        recoveryPercent = 15,
        fileTag = "Seimbang",
        labelRes = R.string.complexity_medium,
        subtitleRes = R.string.complexity_medium_subtitle,
        hintRes = R.string.complexity_medium_hint
    ),
    HIGH(
        errorCorrectionLevel = ErrorCorrectionLevel.H,
        recoveryPercent = 30,
        fileTag = "TahanRusak",
        labelRes = R.string.complexity_high,
        subtitleRes = R.string.complexity_high_subtitle,
        hintRes = R.string.complexity_high_hint
    )
}

enum class QrResolutionOption(
    val pixels: Int,
    @StringRes val labelRes: Int
) {
    LOW(
        pixels = 512,
        labelRes = R.string.resolution_low
    ),
    MEDIUM(
        pixels = 1024,
        labelRes = R.string.resolution_medium
    ),
    HIGH(
        pixels = 2048,
        labelRes = R.string.resolution_high
    )
}
