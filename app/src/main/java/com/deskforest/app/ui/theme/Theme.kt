package com.deskforest.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// 马卡龙护眼配色
val Mint = Color(0xFFA8D8C9)
val SoftGreen = Color(0xFFB8E0B8)
val SkyBlue = Color(0xFFBDE3F0)
val CreamYellow = Color(0xFFFFF3D6)
val PeachPink = Color(0xFFF9C6D0)
val Lavender = Color(0xFFD9CCF1)
val WarmWhite = Color(0xFFFFFBF2)
val TextBrown = Color(0xFF5D4E42)
val TextSoft = Color(0xFF8A7A6D)
val EyeCareBg = Color(0xFFC7B9A0)  // 护眼豆沙底
val EyeCarePaper = Color(0xFFD6C9AE)

private val LightColors = lightColorScheme(
    primary = Color(0xFF7FBFA0),
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = TextBrown,
    secondary = Color(0xFFF3A9B8),
    onSecondary = Color.White,
    secondaryContainer = PeachPink,
    tertiary = Color(0xFF9BB7E8),
    background = WarmWhite,
    onBackground = TextBrown,
    surface = WarmWhite,
    onSurface = TextBrown,
    surfaceVariant = Color(0xFFEDF5EC),
    onSurfaceVariant = TextSoft,
    outline = Color(0xFFCFC3B4)
)

val DeskForestTypography = Typography(
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, color = TextBrown),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextBrown),
    bodyLarge = TextStyle(fontSize = 15.sp, color = TextBrown, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.sp, color = TextSoft, lineHeight = 19.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextBrown)
)

@Composable
fun DeskForestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = DeskForestTypography,
        content = content
    )
}
