package com.nexa.multibrowser.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NexaNavy = Color(0xFF080F22)
val NexaCard = Color(0xFF111D35)
val NexaCardLight = Color(0xFF172642)
val NexaCyan = Color(0xFF22D3EE)
val NexaBlue = Color(0xFF4F8CFF)
val NexaPurple = Color(0xFFB678FF)
val NexaPink = Color(0xFFFF6EBD)
val NexaGreen = Color(0xFF4ADE80)
val NexaMuted = Color(0xFF91A4C6)

private val NexaColors = darkColorScheme(
    primary = NexaCyan,
    onPrimary = NexaNavy,
    secondary = NexaPurple,
    onSecondary = NexaNavy,
    tertiary = NexaPink,
    background = NexaNavy,
    onBackground = Color(0xFFF2F7FF),
    surface = NexaCard,
    onSurface = Color(0xFFF2F7FF),
    surfaceVariant = NexaCardLight,
    onSurfaceVariant = NexaMuted,
    outline = Color(0xFF34466A),
    error = Color(0xFFFF7A90)
)

private val NexaTypography = Typography(
    headlineSmall = Typography().headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleMedium = Typography().titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
    bodyMedium = Typography().bodyMedium.copy(fontSize = 13.sp, lineHeight = 19.sp),
    labelSmall = Typography().labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.4.sp)
).let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = FontFamily.Default),
        headlineLarge = base.headlineLarge.copy(fontFamily = FontFamily.Default),
        headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Default),
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Default),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Default),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Default),
        titleSmall = base.titleSmall.copy(fontFamily = FontFamily.Default),
        bodyLarge = base.bodyLarge.copy(fontFamily = FontFamily.Default),
        bodyMedium = base.bodyMedium.copy(fontFamily = FontFamily.Default),
        bodySmall = base.bodySmall.copy(fontFamily = FontFamily.Default),
        labelLarge = base.labelLarge.copy(fontFamily = FontFamily.Default),
        labelMedium = base.labelMedium.copy(fontFamily = FontFamily.Default),
        labelSmall = base.labelSmall.copy(fontFamily = FontFamily.Default)
    )
}

@Composable
fun NexaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NexaColors,
        typography = NexaTypography,
        content = content
    )
}
