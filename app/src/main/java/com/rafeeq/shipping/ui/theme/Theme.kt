package com.rafeeq.shipping.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Rafeeq Stitch Design System + Apple HIG Clarity Palette
val EmeraldPrimary = Color(0xFF047857)
val EmeraldBright = Color(0xFF059669)
val EmeraldSoft = Color(0xFFD1FAE5)
val EmeraldDarkText = Color(0xFF065F46)

val TerracottaAccent = Color(0xFFEA580C)
val TerracottaDeep = Color(0xFFC2410C)
val TerracottaSoft = Color(0xFFFFEDD5)
val TerracottaDarkText = Color(0xFF7C2D12)

val WarningBg = Color(0xFFFEF3C7)
val WarningText = Color(0xFF78350F)

val SurfaceBg = Color(0xFFF8FAFC)
val CardWhite = Color(0xFFFFFFFF)
val PillInputBg = Color(0xFFF1F5F9)
val HairlineBorder = Color(0xFFE2E8F0)
val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val TextMuted = Color(0xFF64748B)
val ErrorRed = Color(0xFFDC2626)
val ErrorSoft = Color(0xFFFEE2E2)

private val RafeeqLightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDarkText,
    secondary = TerracottaDeep,
    onSecondary = Color.White,
    secondaryContainer = TerracottaSoft,
    onSecondaryContainer = TerracottaDarkText,
    background = SurfaceBg,
    onBackground = TextPrimary,
    surface = CardWhite,
    onSurface = TextPrimary,
    surfaceVariant = PillInputBg,
    onSurfaceVariant = TextSecondary,
    outline = HairlineBorder,
    error = ErrorRed,
    onError = Color.White,
)

@Composable
fun RafeeqTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RafeeqLightColors,
        content = content
    )
}
