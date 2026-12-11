package com.multimuse.ai.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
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
// v1.9.62: +13 palet dari gambar Yagi (Warm, Cool, Soft, Powerful,
// Modern, Futuristic, Natural, Exclusive, Popular, Romantic,
// Vintage, Traditional, Dark) — total 21 tema. Aturan tiap palet:
// aksen = warna paling hidup, latar = warna paling gelap (digelapkan
// kalau swatch-nya terlalu terang), pil = warna paling terang.
enum class MuseTheme(val label: String) {
    // v1.9.202: Velix Lab Kaca — struktur terang Velix dengan material
    // kaca tembus cahaya, aksen hitam/lime, dan wallpaper yang bisa
    // diatur dari panel Lab Kaca di Pengaturan.
    VELIX_GLASS("Velix Glass"),
    BIRU("Biru"),
    UNGU("Ungu"),
    PINK("Pink"),
    MERAH("Merah"),
    ORANYE("Oranye"),
    AMBER("Amber"),
    HIJAU("Hijau"),
    TOSCA("Tosca"),
    SOFT("Soft"),
    MODERN("Modern"),
    FUTURISTIC("Futuristic"),
    NATURAL("Natural"),
    EXCLUSIVE("Exclusive"),
    POPULAR("Popular"),
    VINTAGE("Vintage"),
    DARK("Dark"),
    // v1.9.155: tema Telegram (@Paduka: "Buat UI Muse Multi gaya
    // Telegram") — palet Telegram dark; chat grup ikut gaya Telegram
    // hanya saat tema ini aktif (lihat GroupsPage).
    TELEGRAM("Telegram");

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
    val onPill: Color,
    // v1.9.202: tema terang Velix Glass membutuhkan teks, border, dan
    // permukaan status yang ikut berubah. Nilai default mempertahankan
    // seluruh tema gelap lama persis seperti sebelumnya.
    val ink: Color = Color(0xFFEDF4F5),
    val textPrimary: Color = Color(0xFFEAF2F4),
    val textSecondary: Color = Color(0xFF9DB4BE),
    val textMuted: Color = Color(0xFF7C93A0),
    val yellowSoft: Color = Color(0xFF4A3A10),
    val yellowBg: Color = Color(0xFF2A2410),
    val yellowInk: Color = Color(0xFFFFD97A),
    val pinkSoft: Color = Color(0xFF3D1E28),
    val pinkBg: Color = Color(0xFF2A1620),
    val pinkDeep: Color = Color(0xFFFF8FA3),
    val lavenderSoft: Color = Color(0xFF26264A),
    val lavenderBg: Color = Color(0xFF1D1D33),
    val lavenderDeep: Color = Color(0xFFC9C6FF),
    val orangeSoft: Color = Color(0xFF3D2A18),
    val orangeBg: Color = Color(0xFF2E2113),
    val orangeInk: Color = Color(0xFFFFC79B),
    val borderSubtle: Color = Color(0xFF21303F),
    val borderStrong: Color = Color(0xFF2E4256),
    val dangerRed: Color = Color(0xFFE5506A),
    val dangerInk: Color = Color(0xFFFF8FA3)
)

private val ThemePalettes = mapOf(
    MuseTheme.VELIX_GLASS to ThemePalette(
        canvasBg = Color(0xFFE9EBE4),
        surfaceWhite = Color(0x8CFFFFFF),
        surfaceSand = Color(0x66FFFFFF),
        teal = Color(0xFF14201A),
        tealDeep = Color(0xFF2E7D46),
        tealSoft = Color(0x40D8F26E),
        tealBg = Color(0x33FFFFFF),
        tealInk = Color(0xFF14201A),
        onTeal = Color(0xFFD8F26E),
        pill = Color(0xFF14201A),
        onPill = Color(0xFFD8F26E),
        ink = Color(0xFF14201A),
        textPrimary = Color(0xFF14201A),
        textSecondary = Color(0xFF52635A),
        textMuted = Color(0xFF728278),
        yellowSoft = Color(0x4DFFE9A8),
        yellowBg = Color(0x38FFF3C4),
        yellowInk = Color(0xFF7A5200),
        pinkSoft = Color(0x40FFD6E0),
        pinkBg = Color(0x33FFD6E0),
        pinkDeep = Color(0xFF9C2B4A),
        lavenderSoft = Color(0x40D9D2FF),
        lavenderBg = Color(0x33D9D2FF),
        lavenderDeep = Color(0xFF5142A8),
        orangeSoft = Color(0x40FFD9B8),
        orangeBg = Color(0x33FFD9B8),
        orangeInk = Color(0xFF8A4B12),
        borderSubtle = Color(0xB8FFFFFF),
        borderStrong = Color(0xFFC7D2C4),
        dangerRed = Color(0xFFC6284A),
        dangerInk = Color(0xFF8E1F3A)
    ),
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
    ),
    // v1.9.62: 13 palet dari gambar Yagi (masing-masing 4 swatch).
    // v1.9.72: 5 tema dihapus karena aksennya dobel dengan tema lama
    // (Yagi: "hapus ajh yg mirip") — Warm (≈Merah), Cool (≈Tosca),
    // Powerful (≈Amber), Romantic (≈Pink), Traditional (≈Oranye).
    // Tersisa 16 tema.
    MuseTheme.SOFT to ThemePalette(
        canvasBg = Color(0xFF23242F),
        surfaceWhite = Color(0xFF2E2F3D),
        surfaceSand = Color(0xFF383A4A),
        teal = Color(0xFFEEC089),
        tealDeep = Color(0xFFC9A05E),
        tealSoft = Color(0xFF3A3226),
        tealBg = Color(0xFF2E2820),
        tealInk = Color(0xFFD7D0B6),
        onTeal = Color(0xFF2E2820),
        pill = Color(0xFFEEC089),
        onPill = Color(0xFF2E2820)
    ),
    MuseTheme.MODERN to ThemePalette(
        canvasBg = Color(0xFF241812),
        surfaceWhite = Color(0xFF2E1F19),
        surfaceSand = Color(0xFF382720),
        teal = Color(0xFFE5B299),
        tealDeep = Color(0xFFC98F76),
        tealSoft = Color(0xFF3D2A22),
        tealBg = Color(0xFF2E201B),
        tealInk = Color(0xFFF5E8C7),
        onTeal = Color(0xFF2E201B),
        pill = Color(0xFFF5E8C7),
        onPill = Color(0xFF2E201B)
    ),
    MuseTheme.FUTURISTIC to ThemePalette(
        canvasBg = Color(0xFF11052C),
        surfaceWhite = Color(0xFF1A0B3D),
        surfaceSand = Color(0xFF22104A),
        teal = Color(0xFFF43B86),
        tealDeep = Color(0xFFC22A6C),
        tealSoft = Color(0xFF33122A),
        tealBg = Color(0xFF280E22),
        tealInk = Color(0xFFFFE459),
        onTeal = Color(0xFF280E22),
        pill = Color(0xFFFFE459),
        onPill = Color(0xFF280E22)
    ),
    MuseTheme.NATURAL to ThemePalette(
        canvasBg = Color(0xFF323232),
        surfaceWhite = Color(0xFF3D3D3D),
        surfaceSand = Color(0xFF474747),
        teal = Color(0xFF0B8457),
        tealDeep = Color(0xFF096C47),
        tealSoft = Color(0xFF123528),
        tealBg = Color(0xFF0E2A20),
        tealInk = Color(0xFFFFE4C2),
        onTeal = Color(0xFF0E2A20),
        pill = Color(0xFFFFE4C2),
        onPill = Color(0xFF0E2A20)
    ),
    MuseTheme.EXCLUSIVE to ThemePalette(
        canvasBg = Color(0xFF2D2424),
        surfaceWhite = Color(0xFF382E2B),
        surfaceSand = Color(0xFF453834),
        teal = Color(0xFFB85C38),
        tealDeep = Color(0xFF9A4A2C),
        tealSoft = Color(0xFF33241C),
        tealBg = Color(0xFF281C16),
        tealInk = Color(0xFFE0C097),
        onTeal = Color(0xFF281C16),
        pill = Color(0xFFE0C097),
        onPill = Color(0xFF281C16)
    ),
    MuseTheme.POPULAR to ThemePalette(
        canvasBg = Color(0xFF1E1E1E),
        surfaceWhite = Color(0xFF282828),
        surfaceSand = Color(0xFF323232),
        teal = Color(0xFF79B4B7),
        tealDeep = Color(0xFF5F9A9D),
        tealSoft = Color(0xFF223335),
        tealBg = Color(0xFF1B2A2B),
        tealInk = Color(0xFFFEFBF3),
        onTeal = Color(0xFF1B2A2B),
        pill = Color(0xFFFEFBF3),
        onPill = Color(0xFF1B2A2B)
    ),
    MuseTheme.VINTAGE to ThemePalette(
        canvasBg = Color(0xFF241D1D),
        surfaceWhite = Color(0xFF2E2626),
        surfaceSand = Color(0xFF382E2E),
        teal = Color(0xFF87A7B3),
        tealDeep = Color(0xFF6E8A96),
        tealSoft = Color(0xFF2A3436),
        tealBg = Color(0xFF222B2D),
        tealInk = Color(0xFFCAE4DB),
        onTeal = Color(0xFF222B2D),
        pill = Color(0xFFCAE4DB),
        onPill = Color(0xFF222B2D)
    ),
    MuseTheme.DARK to ThemePalette(
        canvasBg = Color(0xFF311D3F),
        surfaceWhite = Color(0xFF3D2547),
        surfaceSand = Color(0xFF4A2D55),
        teal = Color(0xFFCA3E47),
        tealDeep = Color(0xFFA93238),
        tealSoft = Color(0xFF331E2A),
        tealBg = Color(0xFF281724),
        tealInk = Color(0xFFF0B4B8),
        onTeal = Color(0xFF281724),
        pill = Color(0xFFF0B4B8),
        onPill = Color(0xFF281724)
    ),
    // v1.9.155: palet Telegram dark.
    MuseTheme.TELEGRAM to ThemePalette(
        canvasBg = Color(0xFF0E1621),
        surfaceWhite = Color(0xFF17212B),
        surfaceSand = Color(0xFF1C2A38),
        teal = Color(0xFF2AABEE),
        tealDeep = Color(0xFF5288C1),
        tealSoft = Color(0xFF182533),
        tealBg = Color(0xFF182533),
        tealInk = Color(0xFF7FB8E6),
        onTeal = Color(0xFFFFFFFF),
        pill = Color(0xFF2AABEE),
        onPill = Color(0xFFFFFFFF)
    )
)

/**
 * Palet gelap Stack (v1.8.1): tema yang sama dengan Stack v1.1.3+ —
 * navy gelap (#0E1821), kartu #16222E, aksen teal terang #10E0C0.
 * Menggantikan palet terang Neo-Bento (Canvas Cream) sebelumnya.
 */
object MuseColors {
    // v1.9.202: Velix Glass adalah tampilan awal baru; seluruh token
    // permukaan/teks menjadi state agar tema terang dan gelap sama-sama
    // terbaca tanpa mengubah komponen satu per satu.
    var CanvasBg by mutableStateOf(Color(0xFFE9EBE4))
    var SurfaceWhite by mutableStateOf(Color(0x8CFFFFFF))
    var SurfaceSand by mutableStateOf(Color(0x66FFFFFF))
    var Ink by mutableStateOf(Color(0xFF14201A))

    var TextPrimary by mutableStateOf(Color(0xFF14201A))
    var TextSecondary by mutableStateOf(Color(0xFF52635A))
    var TextMuted by mutableStateOf(Color(0xFF728278))

    var Teal by mutableStateOf(Color(0xFF14201A))
    var TealDeep by mutableStateOf(Color(0xFF2E7D46))
    var TealSoft by mutableStateOf(Color(0xFFE4F3C7))
    var TealBg by mutableStateOf(Color(0xFFEFF8DF))
    var TealInk by mutableStateOf(Color(0xFF14201A))
    /** Teks/ikon di atas permukaan aksen utama. */
    var OnTeal by mutableStateOf(Color(0xFFD8F26E))
    // v1.9.57: warna pil yang dipilih ikut tema (Tosca tetap kuning).
    var Pill by mutableStateOf(Color(0xFF14201A))
    var OnPill by mutableStateOf(Color(0xFFD8F26E))
    /** Teks gelap di atas permukaan kuning (chip terpilih, tombol). */
    val OnYellow = Color(0xFF3A2A00)

    val Yellow = Color(0xFFF6B531)
    var YellowSoft by mutableStateOf(Color(0xFFFFF0C2))
    var YellowBg by mutableStateOf(Color(0xFFFFF8E1))
    var YellowInk by mutableStateOf(Color(0xFF7A5200))

    val Pink = Color(0xFFF4768B)
    var PinkSoft by mutableStateOf(Color(0xFFFCE4EC))
    var PinkBg by mutableStateOf(Color(0xFFFFF1F5))
    var PinkDeep by mutableStateOf(Color(0xFF9C2B4A))

    val Lavender = Color(0xFFAFAAF5)
    var LavenderSoft by mutableStateOf(Color(0xFFE9E5FF))
    var LavenderBg by mutableStateOf(Color(0xFFF3F0FF))
    var LavenderDeep by mutableStateOf(Color(0xFF5142A8))

    val Orange = Color(0xFFF59A5B)
    var OrangeSoft by mutableStateOf(Color(0xFFFFE8D6))
    var OrangeBg by mutableStateOf(Color(0xFFFFF4EA))
    var OrangeInk by mutableStateOf(Color(0xFF8A4B12))

    var BorderSubtle by mutableStateOf(Color(0xB8FFFFFF))
    var BorderStrong by mutableStateOf(Color(0xFFC7D2C4))

    // Dark workspace tokens for WebView screen (muse.ai)
    // v1.9.202: header WebView seperti screenshot (Rio/REX) — bar gelap
    // #1E2126 dengan pill akun dan % kuota biru.
    val WebViewHeaderBg = Color(0xFF1E2126)
    val WebViewHeaderSurface = Color(0xFF26292E)
    val WebViewHeaderBorder = Color(0xFF2E3238)
    val QuotaBlue = Color(0xFF4A9EFF)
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

    val StatusActive: Color get() = TealDeep
    val StatusNew = Yellow
    var DangerRed by mutableStateOf(Color(0xFFC6284A))
    var DangerInk by mutableStateOf(Color(0xFF8E1F3A))

    /** Terapkan palet tema ke seluruh token dinamis di atas. */
    // v1.9.65: Pill/OnPill dari palet = warna pil saat "Ikut tema".
    // Kalau Yagi pilih warna pil sendiri, PillState.apply() dipanggil
    // sesudah ini dan menimpanya (lihat ThemeState.select).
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
        Ink = p.ink
        TextPrimary = p.textPrimary
        TextSecondary = p.textSecondary
        TextMuted = p.textMuted
        YellowSoft = p.yellowSoft
        YellowBg = p.yellowBg
        YellowInk = p.yellowInk
        PinkSoft = p.pinkSoft
        PinkBg = p.pinkBg
        PinkDeep = p.pinkDeep
        LavenderSoft = p.lavenderSoft
        LavenderBg = p.lavenderBg
        LavenderDeep = p.lavenderDeep
        OrangeSoft = p.orangeSoft
        OrangeBg = p.orangeBg
        OrangeInk = p.orangeInk
        BorderSubtle = p.borderSubtle
        BorderStrong = p.borderStrong
        DangerRed = p.dangerRed
        DangerInk = p.dangerInk
    }
}

// v1.9.202: Lab Kaca dari simulasi Velix. Wallpaper menentukan gradasi
// latar dan warna teks; slider mengatur blur lapisan dekoratif,
// kejernihan permukaan kaca, dan kilau tepinya. Nilai tersimpan lokal.
enum class GlassWallpaper(
    val label: String,
    val gradient: List<Color>,
    val ink: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val isDark: Boolean
) {
    MINT(
        "Mint",
        listOf(Color(0xFFEEF3E4), Color(0xFFCFE3C0), Color(0xFFE7F0DA)),
        Color(0xFF14201A), Color(0xFF52635A), Color(0xFF728278), false
    ),
    SAMUDRA(
        "Samudra",
        listOf(Color(0xFFBFE3EA), Color(0xFF7FB8CC), Color(0xFFDCEFE6)),
        Color(0xFF10262D), Color(0xFF3F5D66), Color(0xFF64818A), false
    ),
    SENJA(
        "Senja",
        listOf(Color(0xFFF6D9B8), Color(0xFFEDA48F), Color(0xFFD9C7E8)),
        Color(0xFF2B1D24), Color(0xFF6B4B55), Color(0xFF8A6A72), false
    ),
    MUSE(
        "Muse",
        listOf(Color(0xFFE3DDF5), Color(0xFFB9AEDE), Color(0xFFD8E6F2)),
        Color(0xFF211B36), Color(0xFF554D73), Color(0xFF77708F), false
    ),
    GELAP(
        "Gelap",
        listOf(Color(0xFF1C2733), Color(0xFF0E151D), Color(0xFF23303A)),
        Color(0xFFEEF3EE), Color(0xFFB9C8BE), Color(0xFF8FA398), true
    )
}

object GlassLabState {
    private const val KEY_WALLPAPER = "glass_wallpaper"
    private const val KEY_BLUR = "glass_blur_dp"
    private const val KEY_CLARITY = "glass_clarity"
    private const val KEY_SHINE = "glass_shine"
    private const val KEY_FOLLOW_SYSTEM = "glass_follow_system"

    var wallpaper by mutableStateOf(GlassWallpaper.MINT)
        private set
    var blurDp by mutableStateOf(18f)
        private set
    var clarity by mutableStateOf(0.55f)
        private set
    var shine by mutableStateOf(0.75f)
        private set
    // v1.9.213: gelap/terang + border ikut sistem (Material You).
    var followSystem by mutableStateOf(false)
        private set
    var systemDark by mutableStateOf(false)
    var systemAccent by mutableStateOf(Color.White)
    var systemOnSurface by mutableStateOf(Color.White)
    var systemOnSurfaceVariant by mutableStateOf(Color.Gray)

    val effectiveWallpaper: GlassWallpaper
        get() = if (followSystem) {
            if (systemDark) GlassWallpaper.GELAP else GlassWallpaper.MINT
        } else wallpaper

    fun loadAndApply(context: Context) {
        val prefs = context.getSharedPreferences(ThemeState.PREFS_NAME, Context.MODE_PRIVATE)
        wallpaper = runCatching {
            GlassWallpaper.valueOf(prefs.getString(KEY_WALLPAPER, null) ?: "")
        }.getOrDefault(GlassWallpaper.MINT)
        blurDp = prefs.getFloat(KEY_BLUR, 18f).coerceIn(0f, 36f)
        clarity = prefs.getFloat(KEY_CLARITY, 0.55f).coerceIn(0.15f, 0.90f)
        shine = prefs.getFloat(KEY_SHINE, 0.75f).coerceIn(0f, 1f)
        followSystem = prefs.getBoolean(KEY_FOLLOW_SYSTEM, false)
        apply()
    }

    fun selectWallpaper(context: Context, value: GlassWallpaper) {
        wallpaper = value
        apply()
        save(context)
    }

    fun setBlur(context: Context, value: Float) {
        blurDp = value.coerceIn(0f, 36f)
        save(context)
    }

    fun setClarity(context: Context, value: Float) {
        clarity = value.coerceIn(0.15f, 0.90f)
        apply()
        save(context)
    }

    fun setShine(context: Context, value: Float) {
        shine = value.coerceIn(0f, 1f)
        apply()
        save(context)
    }

    fun setFollowSystem(context: Context, value: Boolean) {
        followSystem = value
        apply()
        save(context)
    }

    private fun save(context: Context) {
        context.getSharedPreferences(ThemeState.PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_WALLPAPER, wallpaper.name)
            .putFloat(KEY_BLUR, blurDp)
            .putFloat(KEY_CLARITY, clarity)
            .putFloat(KEY_SHINE, shine)
            .putBoolean(KEY_FOLLOW_SYSTEM, followSystem)
            .apply()
    }

    /** Terapkan material kaca di atas palet Velix Glass. */
    fun apply() {
        if (ThemeState.current != MuseTheme.VELIX_GLASS) return
        val wp = effectiveWallpaper
        MuseColors.CanvasBg = wp.gradient[1]
        val glassBase = if (wp.isDark) Color(0xFF1E2A34) else Color.White
        // v1.9.212: kaca lebih tembus — wallpaper terlihat menembus kartu.
        MuseColors.SurfaceWhite = glassBase.copy(alpha = clarity * 0.58f)
        MuseColors.SurfaceSand = glassBase.copy(alpha = (clarity * 0.40f).coerceIn(0.05f, 0.45f))
        if (followSystem) {
            // v1.9.215: teks ikut warna Dynamic juga.
            MuseColors.Ink = systemOnSurface
            MuseColors.TextPrimary = systemOnSurface
            MuseColors.TextSecondary = systemOnSurfaceVariant
            MuseColors.TextMuted = systemOnSurfaceVariant.copy(alpha = 0.75f)
            MuseColors.TealInk = systemOnSurface
        } else {
            MuseColors.Ink = wp.ink
            MuseColors.TextPrimary = wp.ink
            MuseColors.TextSecondary = wp.textSecondary
            MuseColors.TextMuted = wp.textMuted
            MuseColors.TealInk = wp.ink
        }
        MuseColors.BorderSubtle = if (followSystem) {
            systemAccent.copy(alpha = 0.35f + shine * 0.55f)
        } else {
            Color.White.copy(
                alpha = if (wp.isDark) shine * 0.42f else shine * 0.90f
            )
        }
        // v1.9.205: seluruh token background lama (soft/bg) menjadi
        // tint kaca tembus cahaya di Velix Glass, bukan pastel solid.
        MuseColors.TealSoft = Color(0x40D8F26E)
        MuseColors.TealBg = glassBase.copy(alpha = 0.20f)
        MuseColors.YellowSoft = Color(0x4DFFE9A8)
        MuseColors.YellowBg = Color(0x38FFF3C4)
        MuseColors.PinkSoft = Color(0x40FFD6E0)
        MuseColors.PinkBg = Color(0x33FFD6E0)
        MuseColors.LavenderSoft = Color(0x40D9D2FF)
        MuseColors.LavenderBg = Color(0x33D9D2FF)
        MuseColors.OrangeSoft = Color(0x40FFD9B8)
        MuseColors.OrangeBg = Color(0x33FFD9B8)
        if (wp.isDark) {
            MuseColors.YellowInk = Color(0xFFFFD97A)
            MuseColors.PinkDeep = Color(0xFFFFB3C7)
            MuseColors.LavenderDeep = Color(0xFFD9D2FF)
            MuseColors.OrangeInk = Color(0xFFFFC79B)
            MuseColors.DangerInk = Color(0xFFFFB3C7)
        } else {
            MuseColors.YellowInk = Color(0xFF7A5200)
            MuseColors.PinkDeep = Color(0xFF9C2B4A)
            MuseColors.LavenderDeep = Color(0xFF5142A8)
            MuseColors.OrangeInk = Color(0xFF8A4B12)
            MuseColors.DangerInk = Color(0xFF8E1F3A)
        }
        MuseColors.BorderStrong = if (followSystem) {
            systemAccent.copy(alpha = 0.55f + shine * 0.45f)
        } else if (wp.isDark) {
            Color.White.copy(alpha = 0.24f + shine * 0.36f)
        } else {
            wp.ink.copy(alpha = 0.14f + shine * 0.16f)
        }
    }
}

// v1.9.52: tema aktif + penyimpanan pilihan (SharedPreferences).
object ThemeState {
    const val PREFS_NAME = "muse_multi_settings"
    private const val KEY_THEME = "theme"
    private const val KEY_VELIX_GLASS_MIGRATION = "velix_glass_migrated_v1"
    var current by mutableStateOf(MuseTheme.VELIX_GLASS)
        private set

    fun loadAndApply(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // v1.9.202: aktifkan Velix Glass sekali saat update ini pertama
        // dibuka. Setelah itu pilihan pengguna dihormati sepenuhnya,
        // termasuk bila ia kembali ke tema lama dari Pengaturan.
        val theme = if (!prefs.getBoolean(KEY_VELIX_GLASS_MIGRATION, false)) {
            prefs.edit()
                .putString(KEY_THEME, MuseTheme.VELIX_GLASS.name)
                .putBoolean(KEY_VELIX_GLASS_MIGRATION, true)
                .apply()
            MuseTheme.VELIX_GLASS
        } else {
            runCatching { MuseTheme.valueOf(prefs.getString(KEY_THEME, null) ?: "") }
                .getOrDefault(MuseTheme.VELIX_GLASS)
        }
        current = theme
        MuseColors.applyTheme(theme)
        GlassLabState.apply()
    }

    fun select(context: Context, theme: MuseTheme) {
        current = theme
        MuseColors.applyTheme(theme)
        GlassLabState.apply()
        // v1.9.65: ganti tema jangan menimpa warna pil pilihan Yagi.
        PillState.apply()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_THEME, theme.name)
            .putBoolean(KEY_VELIX_GLASS_MIGRATION, true)
            .apply()
    }
}

// v1.9.65: warna pil punya opsi sendiri (Yagi: "boleh ngikut tapi
// bisa diubah dengan ngasih opsi warna sendiri"). Default: ikut tema
// (override null). Kalau Yagi pilih warna, pil pakai warna itu di
// semua tema sampai diubah lagi atau dipilih "Ikut tema".
object PillState {
    private const val KEY_PILL = "pill_color"
    var override: Color? by mutableStateOf(null)
        private set

    fun loadAndApply(context: Context) {
        val hex = context.getSharedPreferences(ThemeState.PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PILL, null)
        override = hex?.let { runCatching { Color(it.toLong(16)) }.getOrNull() }
        apply()
    }

    fun select(context: Context, color: Color?) {
        override = color
        apply()
        context.getSharedPreferences(ThemeState.PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
            if (color == null) remove(KEY_PILL)
            else putString(KEY_PILL, "%08X".format(color.value.toLong() and 0xFFFFFFFFL))
        }.apply()
    }

    /** Terapkan warna pil: override kalau ada, kalau tidak ikut tema aktif. */
    fun apply() {
        val o = override
        if (o != null) {
            MuseColors.Pill = o
            MuseColors.OnPill = Color(0xFF052723)
        } else {
            val p = ThemePalettes[ThemeState.current]
            if (p != null) {
                MuseColors.Pill = p.pill
                MuseColors.OnPill = p.onPill
            }
        }
    }
}

// v1.9.144: Card style = TATA LETAK kotak kartu halaman utama
// (@Paduka koreksi v1.9.143: "card seting itu buat mengubah tata letak
// halaman utama berdasarkan kotak"). Card 1 = 1 kolom lebar penuh,
// Card 2 = grid 2 kolom yang sekarang, Card 3 = 3 kolom kecil ringkas.
// Bukan gaya visual kartu. v1.9.145: Card 4 dihapus (@Paduka: "Yg ke
// card 4 hapus ajh"); pilihan tersimpan CARD4 gagal valueOf lalu jatuh
// ke default Card 2 di loadAndApply.
enum class CardStyle(val label: String) {
    CARD1("Card 1"), CARD2("Card 2"), CARD3("Card 3")
}

object CardStyleState {
    private const val KEY_CARD_STYLE = "card_style"
    var current by mutableStateOf(CardStyle.CARD2)
        private set

    fun loadAndApply(context: Context) {
        val name = context.getSharedPreferences(ThemeState.PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CARD_STYLE, null)
        current = runCatching { CardStyle.valueOf(name ?: "") }
            .getOrDefault(CardStyle.CARD2)
    }

    fun select(context: Context, style: CardStyle) {
        current = style
        context.getSharedPreferences(ThemeState.PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_CARD_STYLE, style.name).apply()
    }
}

// v1.9.65: pilihan warna pil — 8 warna pil tema asli (Tosca = kuning).
// v1.9.70: tiap warna pil dipasangkan ke temanya (Yagi: "warna ikut
// warna pil") — ketuk warna pil di kapsul juga mengganti tema ke tema
// itu, jadi warna tema ngikut warna pil, bukan kebalikannya.
val PillThemePairs: List<Pair<MuseTheme, Color>> = listOf(
    MuseTheme.BIRU, MuseTheme.UNGU, MuseTheme.PINK, MuseTheme.MERAH,
    MuseTheme.ORANYE, MuseTheme.AMBER, MuseTheme.HIJAU, MuseTheme.TOSCA
).mapNotNull { theme -> ThemePalettes[theme]?.pill?.let { theme to it } }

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
    // v1.9.202: Velix Glass memakai skema terang, kecuali wallpaper
    // Gelap yang memang dirancang sebagai varian kaca gelap.
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    if (GlassLabState.followSystem &&
        (GlassLabState.systemDark != systemDark)
    ) {
        GlassLabState.systemDark = systemDark
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val dynamic = if (systemDark) {
                dynamicDarkColorScheme(context)
            } else {
                dynamicLightColorScheme(context)
            }
            GlassLabState.systemAccent = dynamic.primary
            GlassLabState.systemOnSurface = dynamic.onSurface
            GlassLabState.systemOnSurfaceVariant = dynamic.onSurfaceVariant
        }
        GlassLabState.apply()
    }
    val useLightScheme = ThemeState.current == MuseTheme.VELIX_GLASS &&
        !GlassLabState.effectiveWallpaper.isDark
    val colorScheme = if (useLightScheme) {
        lightColorScheme(
            primary = MuseColors.Teal,
            onPrimary = MuseColors.OnTeal,
            primaryContainer = MuseColors.TealBg,
            onPrimaryContainer = MuseColors.TealInk,
            secondary = MuseColors.Yellow,
            onSecondary = MuseColors.OnYellow,
            background = MuseColors.CanvasBg,
            onBackground = MuseColors.TextPrimary,
            surface = if (ThemeState.current == MuseTheme.VELIX_GLASS) MuseColors.SurfaceWhite.copy(alpha = 0.94f) else MuseColors.SurfaceWhite,
            onSurface = MuseColors.TextPrimary,
            surfaceVariant = MuseColors.SurfaceSand,
            onSurfaceVariant = MuseColors.TextSecondary,
            outline = MuseColors.BorderSubtle,
            error = MuseColors.DangerRed,
            onError = Color.White
        )
    } else {
        darkColorScheme(
            primary = MuseColors.Teal,
            onPrimary = MuseColors.OnTeal,
            primaryContainer = MuseColors.TealBg,
            onPrimaryContainer = MuseColors.TealInk,
            secondary = MuseColors.Yellow,
            onSecondary = MuseColors.OnYellow,
            background = MuseColors.CanvasBg,
            onBackground = MuseColors.TextPrimary,
            surface = if (ThemeState.current == MuseTheme.VELIX_GLASS) MuseColors.SurfaceWhite.copy(alpha = 0.94f) else MuseColors.SurfaceWhite,
            onSurface = MuseColors.TextPrimary,
            surfaceVariant = MuseColors.SurfaceSand,
            onSurfaceVariant = MuseColors.TextSecondary,
            outline = MuseColors.BorderSubtle,
            error = MuseColors.DangerRed,
            onError = Color.White
        )
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MuseTypography,
        content = content
    )
}


// v1.9.208: background Velix digambar sekali ke bitmap 270x540
// (gradasi wallpaper + cahaya lembut ber-blur mask), di-cache per
// wallpaper/blur. Slider Blur mengatur radius cahaya di bitmap ini.
private fun saltStyleBackground(
    wallpaper: GlassWallpaper,
    blurDp: Float
): androidx.compose.ui.graphics.ImageBitmap {
    val w = 270
    val h = 540
    val bitmap = android.graphics.Bitmap.createBitmap(
        w, h, android.graphics.Bitmap.Config.ARGB_8888
    )
    val canvas = android.graphics.Canvas(bitmap)
    val colors = wallpaper.gradient
    val gradientPaint = android.graphics.Paint().apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            colors.map { it.toArgb() }.toIntArray(), null,
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), gradientPaint)
    val glowRadius = (blurDp.coerceIn(0f, 36f) * 4f).coerceAtLeast(1f)
    val glowPaint = android.graphics.Paint().apply {
        color = android.graphics.Color.WHITE
        alpha = if (wallpaper.isDark) 56 else 92
        maskFilter = android.graphics.BlurMaskFilter(
            glowRadius, android.graphics.BlurMaskFilter.Blur.NORMAL
        )
    }
    canvas.drawCircle(w * 0.78f, h * 0.16f, w * 0.42f, glowPaint)
    canvas.drawCircle(w * 0.12f, h * 0.82f, w * 0.36f, glowPaint)
    return bitmap.asImageBitmap()
}

@Composable
fun MonitorCanvasBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isVelixGlass = ThemeState.current == MuseTheme.VELIX_GLASS
    val wallpaper = GlassLabState.effectiveWallpaper
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (isVelixGlass) {
                    Modifier.background(
                        Brush.linearGradient(colors = wallpaper.gradient)
                    )
                } else {
                    Modifier.background(MuseColors.CanvasBg)
                }
            ),
        content = {
            if (isVelixGlass) {
                // v1.9.208: bg gaya Salt Player — digambar sekali ke bitmap
                // kecil (Canvas 2D) lalu di-cache; tidak ada lagi blur
                // full-screen tiap frame yang bikin skipped frames + GC.
                val bgBitmap = remember(wallpaper, GlassLabState.blurDp) {
                    saltStyleBackground(wallpaper, GlassLabState.blurDp)
                }
                Image(
                    bitmap = bgBitmap,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // v1.9.79: motif di background utama, diputar berdiri
                // (gambar Yagi, putih transparan) — warna tema tetap keliatan.
                // v1.9.80: dibuat lebih transparan lagi (alpha 0.5) karena
                // Yagi bilang terlalu keliatan.
                Image(
                    painter = painterResource(R.drawable.header_motif_vertical),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().alpha(0.5f),
                    contentScale = ContentScale.Crop
                )
            }
            content()
        }
    )
}

@Composable
fun BentoCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    containerColor: Color = MuseColors.SurfaceWhite,
    borderColor: Color = MuseColors.BorderSubtle,
    borderWidth: Dp = 1.dp,
    shadowElevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val isVelixGlass = ThemeState.current == MuseTheme.VELIX_GLASS
    // v1.9.204: di Velix Glass semua kartu memakai material kaca yang
    // sama. Warna container lama (kuning/teal/pink solid) tidak lagi
    // menjadi background kotak besar di atas wallpaper; kartu gelap
    // aktivitas tetap gelap tembus cahaya agar teks putih terbaca.
    val effectiveShape = if (isVelixGlass) RoundedCornerShape(28.dp) else shape
    val effectiveContainer = when {
        isVelixGlass && containerColor == MuseColors.Teal -> Color(0xD914201A)
        isVelixGlass -> MuseColors.SurfaceWhite
        else -> containerColor
    }
    val effectiveBorder = if (isVelixGlass) {
        MuseColors.BorderSubtle
    } else {
        borderColor
    }
    // v1.9.206: tanpa shadow elevation di Velix Glass — bayangan
    // elevasi terlihat menembus permukaan tembus cahaya dan tampak
    // sebagai background kotak di dalam kartu.
    val effectiveShadow = if (isVelixGlass) 0.dp else shadowElevation
    val glassContent: @Composable () -> Unit = {
        Box(modifier = Modifier.clip(effectiveShape)) {
            content()
            if (isVelixGlass) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(0.92f)
                        .height(1.dp)
                        .background(
                            Color.White.copy(alpha = GlassLabState.shine * 0.82f)
                        )
                )
            }
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = effectiveShape,
            color = effectiveContainer,
            border = BorderStroke(borderWidth, effectiveBorder),
            shadowElevation = effectiveShadow,
            content = glassContent
        )
    } else {
        Surface(
            modifier = modifier,
            shape = effectiveShape,
            color = effectiveContainer,
            border = BorderStroke(borderWidth, effectiveBorder),
            shadowElevation = effectiveShadow,
            content = glassContent
        )
    }
}

/**
 * v1.9.207: bayangan elevasi Material menembus permukaan kaca Velix
 * dan terlihat sebagai kotak terang di dalam kartu/dialog, jadi di
 * Velix Glass elevasi selalu 0. Tema lama tidak berubah.
 */
fun velixShadow(elevation: Dp): Dp =
    if (ThemeState.current == MuseTheme.VELIX_GLASS) 0.dp else elevation

/**
 * v1.9.207: warna permukaan dialog/menu di Velix Glass dibuat pekat
 * (alpha 0,94) supaya kartu di belakangnya tidak tembus terlihat
 * sebagai kotak sisa. Tema lama memakai SurfaceWhite apa adanya.
 */
fun velixDialogColor(): Color =
    if (ThemeState.current == MuseTheme.VELIX_GLASS) {
        MuseColors.SurfaceWhite.copy(alpha = 0.94f)
    } else {
        MuseColors.SurfaceWhite
    }

/**
 * Permukaan kaca Velix untuk navigasi, header, filter, dan dialog.
 * Di tema lama ia berperilaku seperti Surface biasa dengan warna yang
 * diberikan pemanggil, sehingga tidak mengubah tampilan tema lain.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    fallbackColor: Color = MuseColors.SurfaceWhite,
    shadowElevation: Dp = 8.dp,
    velixAlpha: Float? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val isVelixGlass = ThemeState.current == MuseTheme.VELIX_GLASS
    val effectiveShape = if (isVelixGlass) RoundedCornerShape(28.dp) else shape
    val color = if (isVelixGlass) {
        if (velixAlpha != null) MuseColors.SurfaceWhite.copy(alpha = velixAlpha)
        else MuseColors.SurfaceWhite
    } else {
        fallbackColor
    }
    val border = if (isVelixGlass) {
        BorderStroke(1.dp, MuseColors.BorderSubtle)
    } else {
        null
    }
    val glassContent: @Composable () -> Unit = {
        Box(modifier = Modifier.clip(effectiveShape)) {
            content()
            if (isVelixGlass) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth(0.92f)
                        .height(1.dp)
                        .background(
                            Color.White.copy(alpha = GlassLabState.shine * 0.82f)
                        )
                )
            }
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = effectiveShape,
            color = color,
            border = border,
            shadowElevation = if (isVelixGlass) 0.dp else shadowElevation,
            content = glassContent
        )
    } else {
        Surface(
            modifier = modifier,
            shape = effectiveShape,
            color = color,
            border = border,
            shadowElevation = if (isVelixGlass) 0.dp else shadowElevation,
            content = glassContent
        )
    }
}
