package com.multimuse.ai.ui

// v1.9.128: tema + warna pil sejajar dua kolom berdampingan, dot kecil
// (@Paduka koreksi: "Tema dan Warna pil sejajar").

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
            .size(28.dp)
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
                .size(14.dp)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Dua kolom sejajar: Tema (kiri, 16 dot) dan Warna pil (kanan,
 * pil "Ikut tema" + 8 dot). Ketuk dot pil = tema ikut warna itu.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemePillRow(
    onThemeSelect: (MuseTheme) -> Unit,
    onFollowTheme: () -> Unit,
    onPillDotClick: (MuseTheme, Color) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Tema",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MuseColors.Ink
            )
            FlowRow(
                modifier = Modifier.padding(top = 6.dp),
                maxItemsInEachRow = 4,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
            Text(
                text = "Warna pil",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MuseColors.Ink
            )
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
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (PillState.override == null) "Ikut tema ✓" else "Ikut tema",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MuseColors.Ink
                )
            }
            FlowRow(
                modifier = Modifier.padding(top = 6.dp),
                maxItemsInEachRow = 4,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
    }
}
