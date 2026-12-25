package az.pekstudios.pekseries.core.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Material = Typography()

/** Material's sizes, with bold titles. */
val Typography = Typography(
    headlineLarge = Material.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = Material.headlineMedium.copy(fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = Material.titleMedium.copy(fontWeight = FontWeight.Bold),
    titleSmall = Material.titleSmall.copy(fontWeight = FontWeight.Bold),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp,
    ),
)
