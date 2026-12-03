package com.example.milipercent.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.example.milipercent.R

val PrimaryBlue = Color(0xFF0CEFD3)
val PrimaryDark = Color(0xFF006B5D)
val PrimarySoft = Color(0xFFE7F0EC)
val Navy = Color(0xFF181A1C)
val Canvas = Color(0xFFF2FBF8)
val Muted = Color(0xFF697875)
val Line = Color(0xFFDFE7E3)
val Success = Color(0xFF2F9E66)
val Warning = Color(0xFFD58B13)
val Danger = Color(0xFFD65353)

private val AppColors = lightColorScheme(
    primary = PrimaryDark,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlue,
    onPrimaryContainer = PrimaryDark,
    secondary = Navy,
    onSecondary = Color.White,
    background = Canvas,
    onBackground = Navy,
    surface = Color.White,
    onSurface = Navy,
    outline = Line,
    error = Danger,
)

val WantedSans = FontFamily(
    Font(R.font.wanted_sans_regular, FontWeight.Normal),
    Font(R.font.wanted_sans_medium, FontWeight.Medium),
    Font(R.font.wanted_sans_semibold, FontWeight.SemiBold),
    Font(R.font.wanted_sans_bold, FontWeight.Bold),
    Font(R.font.wanted_sans_extrabold, FontWeight.ExtraBold),
)

private val DefaultTypography = Typography()
private val AppTypography = with(DefaultTypography) {
    copy(
        displayLarge = displayLarge.copy(fontFamily = WantedSans),
        displayMedium = displayMedium.copy(fontFamily = WantedSans),
        displaySmall = displaySmall.copy(fontFamily = WantedSans),
        headlineLarge = headlineLarge.copy(fontFamily = WantedSans),
        headlineMedium = headlineMedium.copy(fontFamily = WantedSans),
        headlineSmall = headlineSmall.copy(fontFamily = WantedSans),
        titleLarge = titleLarge.copy(fontFamily = WantedSans),
        titleMedium = titleMedium.copy(fontFamily = WantedSans),
        titleSmall = titleSmall.copy(fontFamily = WantedSans),
        bodyLarge = bodyLarge.copy(fontFamily = WantedSans),
        bodyMedium = bodyMedium.copy(fontFamily = WantedSans),
        bodySmall = bodySmall.copy(fontFamily = WantedSans),
        labelLarge = labelLarge.copy(fontFamily = WantedSans),
        labelMedium = labelMedium.copy(fontFamily = WantedSans),
        labelSmall = labelSmall.copy(fontFamily = WantedSans),
    )
}

@Composable
fun MilitaryBenefitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = AppColors, typography = AppTypography, content = content)
}
