package com.multimuse.ai.ui

// v1.9.74: pemilih warna tema + warna pil dipakai di dua tempat — panel
// pengaturan grup (GroupsPage) dan dialog Pengaturan global
// (AccountSwitcherScreen) — diekstrak ke sini biar tidak dobel.

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Grid dot warna tema (16 dot, 7 per baris) gaya BEUI color-selector.
 * Dot yang terpilih dikasih cincin warnanya sendiri.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeDotGrid(onSelect: (MuseTheme) -> Unit) {
    FlowRow(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        maxItemsInEachRow = 7,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MuseTheme.entries.forEach { theme ->
            val selected = ThemeState.current == theme
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) Color.Transparent
                        else Color.White.copy(alpha = 0.08f)
                    )
                    .border(
                        width = if (selected) 2.dp else 0.dp,
                        color = if (selected) theme.accent else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable { onSelect(theme) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(theme.accent)
                )
            }
        }
    }
}

/**
 * Pilihan warna pil: baris "Ikut tema" + grid 8 dot warna pil.
 * Ketuk dot pil = tema ikut warna itu + pil pakai warna itu
 * (Yagi: "warna ikut warna pil").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillDotGrid(
    onFollowTheme: () -> Unit,
    onPillDotClick: (MuseTheme, Color) -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onFollowTheme() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Ikut tema",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MuseColors.Ink
            )
            if (PillState.override == null) {
                Text(
                    text = "✓",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MuseColors.Teal
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MuseColors.BorderSubtle)
        )
        FlowRow(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            maxItemsInEachRow = 4,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PillThemePairs.forEach { (theme, color) ->
                val selected = PillState.override == color
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) Color.Transparent
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            width = if (selected) 2.dp else 0.dp,
                            color = if (selected) color else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable { onPillDotClick(theme, color) },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
        }
    }
}
