package com.vahanbook.app.ui.theme

import androidx.compose.ui.graphics.Color

// Light Palette — Deep Slate / Indigo primary
val PrimaryLight = Color(0xFF283593)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFDEE3FF)
val OnPrimaryContainerLight = Color(0xFF0E1B5E)

val SecondaryLight = Color(0xFF334155)
val OnSecondaryLight = Color(0xFFFFFFFF)
val SecondaryContainerLight = Color(0xFFE2E8F0)
val OnSecondaryContainerLight = Color(0xFF1E293B)

val TertiaryLight = Color(0xFF0F766E)
val OnTertiaryLight = Color(0xFFFFFFFF)
val TertiaryContainerLight = Color(0xFFCCFBF1)
val OnTertiaryContainerLight = Color(0xFF0B4F4A)

val BackgroundLight = Color(0xFFF8FAFC)
val OnBackgroundLight = Color(0xFF0F172A)
val SurfaceLight = Color(0xFFFFFFFF)
val OnSurfaceLight = Color(0xFF0F172A)
val SurfaceVariantLight = Color(0xFFF1F5F9)
val OnSurfaceVariantLight = Color(0xFF475569)
val OutlineLight = Color(0xFFCBD5E1)
val OutlineVariantLight = Color(0xFFE2E8F0)

val ErrorLight = Color(0xFFC62828)
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = Color(0xFFFDEAEA)
val OnErrorContainerLight = Color(0xFF7F1D1D)

// Dark Palette
val PrimaryDark = Color(0xFFA9C7FF)
val OnPrimaryDark = Color(0xFF0B2361)
val PrimaryContainerDark = Color(0xFF1E3A8A)
val OnPrimaryContainerDark = Color(0xFFDBEAFE)

val SecondaryDark = Color(0xFF94A3B8)
val OnSecondaryDark = Color(0xFF0F172A)
val SecondaryContainerDark = Color(0xFF334155)
val OnSecondaryContainerDark = Color(0xFFE2E8F0)

val TertiaryDark = Color(0xFF5EEAD4)
val OnTertiaryDark = Color(0xFF063A35)
val TertiaryContainerDark = Color(0xFF115E59)
val OnTertiaryContainerDark = Color(0xFFCCFBF1)

val BackgroundDark = Color(0xFF0B1120)
val OnBackgroundDark = Color(0xFFF1F5F9)
val SurfaceDark = Color(0xFF131C31)
val OnSurfaceDark = Color(0xFFF1F5F9)
val SurfaceVariantDark = Color(0xFF1E293B)
val OnSurfaceVariantDark = Color(0xFF94A3B8)
val OutlineDark = Color(0xFF475569)
val OutlineVariantDark = Color(0xFF334155)

val ErrorDark = Color(0xFFFCA5A5)
val OnErrorDark = Color(0xFF7F1D1D)
val ErrorContainerDark = Color(0xFF7F1D1D)
val OnErrorContainerDark = Color(0xFFFEE2E2)

object VahanBookColors {
    val ProfitGreen = Color(0xFF1B8A5A)
    val LossRed = Color(0xFFC62828)
    val WarningAmber = Color(0xFFD97706)

    val StatusRepairBlue = Color(0xFF1D4ED8)
    val StatusStockTeal = Color(0xFF0F766E)
    val StatusSoldGreen = Color(0xFF1B8A5A)

    fun badgeBackground(foreground: Color): Color = foreground.copy(alpha = 0.14f)
}
