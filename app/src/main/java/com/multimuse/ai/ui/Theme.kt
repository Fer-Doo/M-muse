package com.multimuse.ai.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.multimuse.ai.R

/**
 * Palet gelap Stack (v1.8.1): tema yang sama dengan Stack v1.1.3+ —
 * navy gelap (#0E1821), kartu #16222E, aksen teal terang #10E0C0.
 * Menggantikan palet terang Neo-Bento (Canvas Cream) sebelumnya.
 */
object MuseColors {
    val CanvasBg = Color(0xFF0E1821)
    val SurfaceWhite = Color(0xFF16222E)
    val SurfaceSand = Color(0xFF1A2835)
    val Ink = Color(0xFFEDF4F5)

    val TextPrimary = Color(0xFFEAF2F4)
    val TextSecondary = Color(0xFF9DB4BE)
    val TextMuted = Color(0xFF7C93A0)

    val Teal = Color(0xFF10E0C0)
    val TealDeep = Color(0xFF0CC7AB)
    val TealSoft = Color(0xFF123F3A)
    val TealBg = Color(0xFF0F2E2A)
    val TealInk = Color(0xFF7DF0DD)
    /** Teks gelap di atas permukaan teal terang (chip terpilih, tombol). */
    val OnTeal = Color(0xFF052723)
    /** Teks gelap di atas permukaan kuning (chip terpilih, tombol). */
    val OnYellow = Color(0xFF3A2A00)

    val Yellow = Color(0xFFF6B531)
    val YellowSoft = Color(0xFF4A3A10)
    val YellowBg = Color(0xFF2A2410)
    val YellowInk = Color(0xFFFFD97A)

    val Pink = Color(0xFFF4768B)
    val PinkSoft = Color(0xFF3D1E28)
    val PinkBg = Color(0xFF2A1620)
    val PinkDeep = Color(0xFFFF8FA3)

    val Lavender = Color(0xFFAFAAF5)
    val LavenderSoft = Color(0xFF26264A)
    val LavenderBg = Color(0xFF1D1D33)
    val LavenderDeep = Color(0xFFC9C6FF)

    val Orange = Color(0xFFF59A5B)
    val OrangeSoft = Color(0xFF3D2A18)
    val OrangeBg = Color(0xFF2E2113)
    val OrangeInk = Color(0xFFFFC79B)

    val BorderSubtle = Color(0xFF21303F)
    val BorderStrong = Color(0xFF2E4256)

    // Dark workspace tokens for WebView screen (muse.ai)
    val ObsidianBg = Color(0xFF060A07)
    val SurfaceGlass = Color(0xEB1B1B1F)
    val SurfaceElevated = Color(0xFF141816)
    val MintPrimary = Color(0xFF7BF1A8)
    val MintBright = Color(0xFFA3F7BE)
    val InkOnMint = Color(0xFF06110A)
    val WorkspaceTextPrimary = Color(0xFFF7F7F5)
    val WorkspaceTextSecondary = Color(0xFFB7C0B9)
    val WorkspaceTextMuted = Color(0xFF8A948D)
    val WorkspaceBorder = Color(0x33FFFFFF)

    val StatusActive = Teal
    val StatusNew = Yellow
    val DangerRed = Color(0xFFE5506A)
    val DangerInk = Color(0xFFFF8FA3)
}

private val MuseDarkColorScheme = darkColorScheme(
    primary = MuseColors.Teal,
    onPrimary = MuseColors.OnTeal,
    primaryContainer = MuseColors.TealBg,
    onPrimaryContainer = MuseColors.TealInk,
    secondary = MuseColors.Yellow,
    onSecondary = MuseColors.OnYellow,
    background = MuseColors.CanvasBg,
    onBackground = MuseColors.TextPrimary,
    surface = MuseColors.SurfaceWhite,
    onSurface = MuseColors.TextPrimary,
    surfaceVariant = MuseColors.SurfaceSand,
    onSurfaceVariant = MuseColors.TextSecondary,
    outline = MuseColors.BorderSubtle,
    error = MuseColors.DangerRed,
    onError = Color.White
)

// v1.9.44: font default Neue Einstellung — keluarga lengkap 9 bobot
// (file dari Yagi), jadi tiap gaya teks pakai bobot yang semestinya.
val NeueEinstellung = FontFamily(
    Font(R.font.neue_einstellung_thin, FontWeight.Thin),
    Font(R.font.neue_einstellung_extralight, FontWeight.ExtraLight),
    Font(R.font.neue_einstellung_light, FontWeight.Light),
    Font(R.font.neue_einstellung_regular, FontWeight.Normal),
    Font(R.font.neue_einstellung_medium, FontWeight.Medium),
    Font(R.font.neue_einstellung_semibold, FontWeight.SemiBold),
    Font(R.font.neue_einstellung_bold, FontWeight.Bold),
    Font(R.font.neue_einstellung_extrabold, FontWeight.ExtraBold),
    Font(R.font.neue_einstellung_black, FontWeight.Black)
)

val MuseTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.4).sp
    ),
    titleMedium = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = "tnum"
    ),
    titleSmall = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    ),
    // v1.9.43: gaya yang sebelumnya memakai default Material3 ikut
    // memakai Neue Einstellung supaya font default berlaku di semua teks.
    displayLarge = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Normal,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp
    ),
    displayMedium = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Normal,
        fontSize = 45.sp,
        lineHeight = 52.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Normal,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    titleLarge = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Normal,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    labelSmall = TextStyle(
        fontFamily = NeueEinstellung,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun MuseVaultTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MuseDarkColorScheme,
        typography = MuseTypography,
        content = content
    )
}

@Composable
fun MonitorCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MuseColors.CanvasBg),
        content = content
    )
}

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerColor: Color = MuseColors.SurfaceWhite,
    borderColor: Color = MuseColors.BorderSubtle,
    borderWidth: Dp = 1.dp,
    shadowElevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = shadowElevation,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = shadowElevation,
            content = content
        )
    }
}
