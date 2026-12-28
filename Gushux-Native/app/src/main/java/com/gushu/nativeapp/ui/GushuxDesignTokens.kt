package com.gushu.nativeapp.ui

import androidx.compose.ui.graphics.Color

/**
 * Native equivalents of the Gushux "Obsidian Monolith" CSS tokens.
 * AMOLED values match the website's dark override; surfaces stay distinct
 * enough for message cards, sheets and controls.
 */
object GushuxColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF050505)
    val SurfaceRaised = Color(0xFF0A0A0A)
    val SurfaceElevated = Color(0xFF101010)
    val TextPrimary = Color(0xFFF5F5F5)
    val TextSecondary = Color(0xFFA1A1AA)
    val Border = Color(0x17FFFFFF)
    val InputBorder = Color(0x1CFFFFFF)
    val Gold = Color(0xFFE7C66F)
    val Violet = Color(0xFFB18AFF)
    val Blue = Color(0xFF8CAEFF)
    val Danger = Color(0xFFE36D72)
    val Success = Color(0xFF67C99A)
}

object GushuxMotion {
    const val FastMillis = 150
    const val StandardMillis = 300
    const val PremiumMillis = 500
}
