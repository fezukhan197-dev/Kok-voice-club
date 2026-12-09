package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Nocturnal Royal Purple, Dark Blue & Golden Palette for KOK VOICE CHAT
val KokObsidian = Color(0xFF070919)
val KokDeepNavy = Color(0xFF0B1029)
val KokDeepPurple = Color(0xFF140D33)
val KokRoyalPurple = Color(0xFF3E1C7A)
val KokVelvetIndigo = Color(0xFF1E174A)

val KokSurfaceCard = Color(0xFF14183B)
val KokSurfaceElevated = Color(0xFF1E2252)
val KokSurfaceBorder = Color(0xFF323C7A)

val KokRoyalBlue = Color(0xFF4F7CFF)
val KokElectricViolet = Color(0xFF935EFF)
val KokNeonCyan = Color(0xFF00E5FF)
val KokVividMagenta = Color(0xFFD946EF)

val KokGold = Color(0xFFFFD54F)
val KokGoldLight = Color(0xFFFFF3B0)
val KokGoldDeep = Color(0xFFD98A00)
val KokGoldBorder = Color(0x99FFD54F)

val KokTextPrimary = Color(0xFFF6F7FF)
val KokTextSecondary = Color(0xFFAAB8E6)
val KokTextMuted = Color(0xFF7281B5)

val KokSuccessEmerald = Color(0xFF10B981)
val KokWarningAmber = Color(0xFFF59E0B)
val KokErrorCoral = Color(0xFFF43F5E)

object KokGradients {
    val background = Brush.verticalGradient(
        colors = listOf(KokObsidian, KokDeepNavy, KokDeepPurple)
    )
    val primaryBrand = Brush.horizontalGradient(
        colors = listOf(KokRoyalBlue, KokElectricViolet)
    )
    val royalPurpleGold = Brush.linearGradient(
        colors = listOf(Color(0xFF231352), Color(0xFF141B4B), Color(0xFF3A1A6E))
    )
    val goldShimmer = Brush.horizontalGradient(
        colors = listOf(KokGoldDeep, KokGold, KokGoldLight, KokGold)
    )
    val treasureGlow = Brush.linearGradient(
        colors = listOf(Color(0xFF4C248A), Color(0xFF1E296B), Color(0xFF6B3E07))
    )
    val accentCyanPurple = Brush.linearGradient(
        colors = listOf(KokNeonCyan, KokRoyalBlue, KokElectricViolet)
    )
    val cardGlow = Brush.linearGradient(
        colors = listOf(Color(0xFF1A2256), Color(0xFF23164B))
    )
    val spotlightCard = Brush.linearGradient(
        colors = listOf(Color(0xFF25327E), Color(0xFF471E82))
    )
}
