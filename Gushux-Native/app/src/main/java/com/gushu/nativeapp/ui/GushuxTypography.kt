package com.gushu.nativeapp.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.gushu.nativeapp.R

/**
 * The website's actual Instrument font families, packaged into the APK by
 * the downloadGushuxFonts Gradle task. No runtime font/network dependency.
 */
object GushuxFonts {
    val Sans = FontFamily(
        Font(R.font.instrument_sans, FontWeight.Normal),
        Font(R.font.instrument_sans, FontWeight.Medium),
        Font(R.font.instrument_sans, FontWeight.SemiBold),
        Font(R.font.instrument_sans, FontWeight.Bold)
    )
    val Display = FontFamily(Font(R.font.instrument_serif, FontWeight.Normal))
}

private val baseTypography = Typography()

val GushuxTypography = Typography(
    defaultFontFamily = GushuxFonts.Sans,
    displayLarge = baseTypography.displayLarge.copy(fontFamily = GushuxFonts.Display),
    displayMedium = baseTypography.displayMedium.copy(fontFamily = GushuxFonts.Display),
    displaySmall = baseTypography.displaySmall.copy(fontFamily = GushuxFonts.Display),
    headlineLarge = baseTypography.headlineLarge.copy(fontFamily = GushuxFonts.Display),
    headlineMedium = baseTypography.headlineMedium.copy(fontFamily = GushuxFonts.Display),
    headlineSmall = baseTypography.headlineSmall.copy(fontFamily = GushuxFonts.Display),
    titleLarge = baseTypography.titleLarge.copy(fontFamily = GushuxFonts.Display, fontSize = 24.sp),
    titleMedium = baseTypography.titleMedium.copy(fontFamily = GushuxFonts.Sans),
    titleSmall = baseTypography.titleSmall.copy(fontFamily = GushuxFonts.Sans),
    bodyLarge = baseTypography.bodyLarge.copy(fontFamily = GushuxFonts.Sans),
    bodyMedium = baseTypography.bodyMedium.copy(fontFamily = GushuxFonts.Sans),
    bodySmall = baseTypography.bodySmall.copy(fontFamily = GushuxFonts.Sans),
    labelLarge = baseTypography.labelLarge.copy(fontFamily = GushuxFonts.Sans),
    labelMedium = baseTypography.labelMedium.copy(fontFamily = GushuxFonts.Sans),
    labelSmall = baseTypography.labelSmall.copy(fontFamily = GushuxFonts.Sans)
)
