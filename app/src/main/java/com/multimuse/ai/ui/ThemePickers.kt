package com.multimuse.ai.ui

// v1.9.128: tema + warna pil sejajar dua kolom berdampingan, dot kecil
// (@Paduka koreksi: "Tema dan Warna pil sejajar").
// v1.9.143: tiga kolom sejajar Tema | Warna pil | Card style, pilihan
// warna lebih ringkas; Card style diklik keluar pilihan 2x2
// (Card 2 = tampilan kartu yang sekarang).

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun SmallColorDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .background(if (selected) Color.Transparent else Color.White.copy(alpha = 0.08f))
            .border(
                width = if (selected) 2.dp else 0.dp,
                color = if (selected) color else Color.Transparent,
                shape = CircleShape
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

@Composable
private fun PickerLabel(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = MuseColors.Ink,
        maxLines = 1
    )
}

/**
 * Tiga kolom sejajar: Tema (16 dot), Warna pil (pil "Ikut tema" +
 * 8 dot), Card style (pil; klik keluar pilihan Card 1-4 bentuk 2x2).
 * Ketuk dot pil = tema ikut warna itu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePillRow(
    onThemeSelect: (MuseTheme) -> Unit,
    onFollowTheme: () -> Unit,
    onPillDotClick: (MuseTheme, Color) -> Unit,
    onCardStyleSelect: (CardStyle) -> Unit
) {
    // State di-hoist ke atas, sebelum blok kondisional pilihan card.
    var showCardStyles by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                PickerLabel("Tema")
                FlowRow(
                    modifier = Modifier.padding(top = 6.dp),
                    maxItemsInEachRow = 4,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MuseTheme.entries.forEach { theme ->
                        SmallColorDot(
                            color = theme.accent,
                            selected = ThemeState.current == theme,
                            onClick = { onThemeSelect(theme) }
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                PickerLabel("Warna pil")
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .border(
                            width = 1.dp,
                            color = if (PillState.override == null) MuseColors.Teal else MuseColors.BorderSubtle,
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { onFollowTheme() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (PillState.override == null) "Ikut tema ✓" else "Ikut tema",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MuseColors.Ink,
                        maxLines = 1
                    )
                }
                FlowRow(
                    modifier = Modifier.padding(top = 6.dp),
                    maxItemsInEachRow = 4,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PillThemePairs.forEach { (theme, color) ->
                        SmallColorDot(
                            color = color,
                            selected = PillState.override == color,
                            onClick = { onPillDotClick(theme, color) }
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                PickerLabel("Card style")
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .border(
                            width = 1.dp,
                            color = MuseColors.Teal,
                            shape = RoundedCornerShape(50)
                        )
                        .clickable { showCardStyles = !showCardStyles }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${CardStyleState.current.label} ▾",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MuseColors.Ink,
                        maxLines = 1
                    )
                }
            }
        }
        if (showCardStyles) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    listOf(CardStyle.CARD1, CardStyle.CARD2),
                    listOf(CardStyle.CARD3, CardStyle.CARD4)
                ).forEach { rowStyles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        rowStyles.forEach { style ->
                            CardStyleOption(
                                style = style,
                                selected = CardStyleState.current == style,
                                modifier = Modifier.weight(1f),
                                onClick = { onCardStyleSelect(style) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardStyleOption(
    style: CardStyle,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val radius = when (style) {
        CardStyle.CARD1 -> 6.dp
        CardStyle.CARD2 -> 12.dp
        CardStyle.CARD3 -> 18.dp
        CardStyle.CARD4 -> 9.dp
    }
    val previewColor = when (style) {
        CardStyle.CARD1 -> MuseColors.SurfaceSand
        CardStyle.CARD3 -> MuseColors.TealBg
        else -> MuseColors.SurfaceWhite
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MuseColors.Teal else MuseColors.BorderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(radius))
                .background(previewColor)
                .border(
                    width = 1.dp,
                    color = MuseColors.Teal,
                    shape = RoundedCornerShape(radius)
                )
        )
        Text(
            text = if (selected) "${style.label} ✓" else style.label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = MuseColors.Ink,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
