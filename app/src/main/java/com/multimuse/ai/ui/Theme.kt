package com.multimuse.ai.ui

import android.content.Context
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

// v1.9.52: tema aplikasi — pil tema di pengaturan (panel gir grup).
// v1.9.56: 8 warna (urutan referensi BEUI color-selector Yagi: Biru,
// Ungu, Pink, Merah, Oranye, Amber, Hijau, Tosca). Border profil
// (ring warna tiap akun) bukan bagian tema dan tidak ikut berubah
// (Yagi: "Border profil jangan di hitung").
enum class MuseTheme(val label: String) {
    BIRU("Biru"),
    UNGU("Ungu"),
    PINK("Pink"),
    MERAH("Merah"),
    ORANYE("Oranye"),
    AMBER("Amber"),
    HIJAU("Hijau"),
    TOSCA("Tosca");

    // v1.9.53: warna aksen tema ini — untuk pil tema di pengaturan,
    // supaya tiap pil menampilkan warnanya sendiri.
    val accent: Color get() = ThemePalettes[this]?.teal ?: Color(0xFF10E0C0)
    val onAccent: Color get() = ThemePalettes[this]?.onTeal ?: Color(0xFF052723)
}

// Warna yang ikut tema: latar + permukaan + keluarga aksen + warna pil
// yang dipilih. Kuning (sebagai warna aksen umum), pink, lavender,
// oranye, teks, dan border tetap di semua tema.
private data class ThemePalette(
    val canvasBg: Color,
    val surfaceWhite: Color,
    val surfaceSand: Color,
    val teal: Color,
    val tealDeep: Color,
    val tealSoft: Color,
    val tealBg: Color,
    val tealInk: Color,
    val onTeal: Color,
    // v1.9.57: pil yang dipilih ikut tema (Tosca tetap kuning;
    // Merah pakai pink muda supaya beda dari Pink).
    val pill: Color,
    val onPill: Color
)

private val ThemePalettes = mapOf(
    MuseTheme.BIRU to ThemePalette(
        canvasBg = Color(0xFF0D1524),
        surfaceWhite = Color(0xFF131E30),
        surfaceSand = Color(0xFF182740),
        teal = Color(0xFF64A6FF),
        tealDeep = Color(0xFF3E7FE0),
        tealSoft = Color(0xFF16273D),
        tealBg = Color(0xFF12233A),
        tealInk = Color(0xFFBFD9FF),
        onTeal = Color(0xFF0A1F33),
        pill = Color(0xFFBFD9FF),
        onPill = Color(0xFF0A1F33)
    ),
    MuseTheme.UNGU to ThemePalette(
        canvasBg = Color(0xFF131022),
        surfaceWhite = Color(0xFF1B1830),
        surfaceSand = Color(0xFF221E3D),
        teal = Color(0xFFAFAAF5),
        tealDeep = Color(0xFF8B85E8),
        tealSoft = Color(0xFF26264A),
        tealBg = Color(0xFF1D1D33),
        tealInk = Color(0xFFC9C6FF),
        onTeal = Color(0xFF1D1D33),
        pill = Color(0xFFC9C6FF),
        onPill = Color(0xFF1D1D33)
    ),
    MuseTheme.PINK to ThemePalette(
        canvasBg = Color(0xFF1A1017),
        surfaceWhite = Color(0xFF241722),
        surfaceSand = Color(0xFF2E1D29),
        teal = Color(0xFFF4768B),
        tealDeep = Color(0xFFD14D68),
        tealSoft = Color(0xFF3D1E28),
        tealBg = Color(0xFF2A1620),
        tealInk = Color(0xFFFF8FA3),
        onTeal = Color(0xFF2A1620),
        pill = Color(0xFFFF8FA3),
        onPill = Color(0xFF2A1620)
    ),
    MuseTheme.MERAH to ThemePalette(
        canvasBg = Color(0xFF1A0F10),
        surfaceWhite = Color(0xFF251619),
        surfaceSand = Color(0xFF2F1C1F),
        teal = Color(0xFFFF6B6B),
        tealDeep = Color(0xFFE5506A),
        tealSoft = Color(0xFF3D1E24),
        tealBg = Color(0xFF2A1619),
        tealInk = Color(0xFFFF8FA3),
        onTeal = Color(0xFF2A1619),
        pill = Color(0xFFFFB3C7),
        onPill = Color(0xFF2A1619)
    ),
    MuseTheme.ORANYE to ThemePalette(
        canvasBg = Color(0xFF171208),
        surfaceWhite = Color(0xFF211A10),
        surfaceSand = Color(0xFF2B2214),
        teal = Color(0xFFF59A5B),
        tealDeep = Color(0xFFD97E3F),
        tealSoft = Color(0xFF3D2A18),
        tealBg = Color(0xFF2E2113),
        tealInk = Color(0xFFFFC79B),
        onTeal = Color(0xFF2E2113),
        pill = Color(0xFFFFC79B),
        onPill = Color(0xFF2E2113)
    ),
    MuseTheme.AMBER to ThemePalette(
        canvasBg = Color(0xFF141109),
        surfaceWhite = Color(0xFF1D1810),
        surfaceSand = Color(0xFF26200F),
        teal = Color(0xFFF6B531),
        tealDeep = Color(0xFFD99A1F),
        tealSoft = Color(0xFF4A3A10),
        tealBg = Color(0xFF2A2410),
        tealInk = Color(0xFFFFD97A),
        onTeal = Color(0xFF3A2A00),
        pill = Color(0xFFFFD97A),
        onPill = Color(0xFF3A2A00)
    ),
    MuseTheme.HIJAU to ThemePalette(
        canvasBg = Color(0xFF0B1410),
        surfaceWhite = Color(0xFF121E16),
        surfaceSand = Color(0xFF16241B),
        teal = Color(0xFF7BF1A8),
        tealDeep = Color(0xFF4ADE80),
        tealSoft = Color(0xFF123F2A),
        tealBg = Color(0xFF0F2E1E),
        tealInk = Color(0xFFA3F7BE),
        onTeal = Color(0xFF06110A),
        pill = Color(0xFFA3F7BE),
        onPill = Color(0xFF06110A)
    ),
    MuseTheme.TOSCA to ThemePalette(
        canvasBg = Color(0xFF0E1821),
        surfaceWhite = Color(0xFF16222E),
        surfaceSand = Color(0xFF1A2835),
        teal = Color(0xFF10E0C0),
        tealDeep = Color(0xFF0CC7AB),
        tealSoft = Color(0xFF123F3A),
        tealBg = Color(0xFF0F2E2A),
        tealInk = Color(0xFF7DF0DD),
        onTeal = Color(0xFF052723),
        pill = Color(0xFFF6B531),
        onPill = Color(0xFF052723)
    )
)

/**
 * Palet gelap Stack (v1.8.1): tema yang sama dengan Stack v1.1.3+ —
 * navy gelap (#0E1821), kartu #16222E, aksen teal terang #10E0C0.
 * Menggantikan palet terang Neo-Bento (Canvas Cream) sebelumnya.
 */
object MuseColors {
    // v1.9.52: 9 warna ini ikut tema — state supaya seluruh UI ikut
    // berubah saat tema diganti; sisanya tetap di semua tema.
    var CanvasBg by mutableStateOf(Color(0xFF0E1821))
    var SurfaceWhite by mutableStateOf(Color(0xFF16222E))
    var SurfaceSand by mutableStateOf(Color(0xFF1A2835))
    val Ink = Color(0xFFEDF4F5)

    val TextPrimary = Color(0xFFEAF2F4)
    val TextSecondary = Color(0xFF9DB4BE)
    val TextMuted = Color(0xFF7C93A0)

    var Teal by mutableStateOf(Color(0xFF10E0C0))
    var TealDeep by mutableStateOf(Color(0xFF0CC7AB))
    var TealSoft by mutableStateOf(Color(0xFF123F3A))
    var TealBg by mutableStateOf(Color(0xFF0F2E2A))
    var TealInk by mutableStateOf(Color(0xFF7DF0DD))
    /** Teks gelap di atas permukaan teal terang (chip terpilih, tombol). */
    var OnTeal by mutableStateOf(Color(0xFF052723))
    // v1.9.57: warna pil yang dipilih ikut tema (Tosca tetap kuning).
    var Pill by mutableStateOf(Color(0xFFF6B531))
    var OnPill by mutableStateOf(Color(0xFF052723))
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

    /** Terapkan palet tema ke 9 warna dinamis di atas. */
    fun applyTheme(theme: MuseTheme) {
        val p = ThemePalettes[theme] ?: return
        CanvasBg = p.canvasBg
        SurfaceWhite = p.surfaceWhite
        SurfaceSand = p.surfaceSand
        Teal = p.teal
        TealDeep = p.tealDeep
        TealSoft = p.tealSoft
        TealBg = p.tealBg
        TealInk = p.tealInk
        OnTeal = p.onTeal
        Pill = p.pill
        OnPill = p.onPill
    }
}

// v1.9.52: tema aktif + penyimpanan pilihan (SharedPreferences).
object ThemeState {
    private const val PREFS_NAME = "muse_multi_settings"
    private const val KEY_THEME = "theme"
    var current by mutableStateOf(MuseTheme.TOSCA)
        private set

    fun loadAndApply(context: Context) {
        val name = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_THEME, null)
        val theme = runCatching { MuseTheme.valueOf(name ?: "") }
            .getOrDefault(MuseTheme.TOSCA)
        current = theme
        MuseColors.applyTheme(theme)
    }

    fun select(context: Context, theme: MuseTheme) {
        current = theme
        MuseColors.applyTheme(theme)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_THEME, theme.name).apply()
    }
}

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
    // v1.9.52: skema warna dihitung dari MuseColors saat ini supaya ikut
    // tema yang dipilih (baca state = ikut recompose saat tema berubah).
    val colorScheme = darkColorScheme(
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
    MaterialTheme(
        colorScheme = colorScheme,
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
