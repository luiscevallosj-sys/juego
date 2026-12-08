package com.example.game.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AshMuted
import com.example.ui.theme.AshText
import com.example.ui.theme.DragonCrimson
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmeraldFlame
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant

@Composable
fun TitleScreen(
    bestScore: Int,
    onStartLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A0D0C), ObsidianBg, Color(0xFF0E080A))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Hero Artwork Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .border(1.5.dp, EmberOrange.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_dragon_hero),
                        contentDescription = "Arte principal de Draco Ignis",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xCC120B0A))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "DRACO IGNIS",
                            style = MaterialTheme.typography.displayLarge,
                            color = MoltenGold
                        )
                        Text(
                            text = "Aventura 3D de Fuego, Saltos y Acero",
                            style = MaterialTheme.typography.titleMedium,
                            color = AshText
                        )
                    }
                    if (bestScore > 0) {
                        Surface(
                            color = ObsidianBg.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .border(1.dp, MoltenGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        ) {
                            Text(
                                text = "RÉCORD: $bestScore",
                                style = MaterialTheme.typography.labelLarge,
                                color = MoltenGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Primary Play CTA
                Button(
                    onClick = { onStartLevel(1) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("start_adventure_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmberOrange,
                        contentColor = ObsidianBg
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "INICIAR AVENTURA",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                // 3 Levels Selection
                Text(
                    text = "SELECCIONAR NIVEL",
                    style = MaterialTheme.typography.labelLarge,
                    color = MoltenGold
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LevelCard(
                        number = 1,
                        title = "Bosque de Ceniza",
                        desc = "Goblins tiradores, gólems saltarines y diablillos ígneos.",
                        accent = EmeraldFlame,
                        tag = "level_1_card",
                        onClick = { onStartLevel(1) }
                    )
                    LevelCard(
                        number = 2,
                        title = "Ruinas de Obsidiana",
                        desc = "Puentes sobre magma y salamandras de fuego.",
                        accent = EmberOrange,
                        tag = "level_2_card",
                        onClick = { onStartLevel(2) }
                    )
                    LevelCard(
                        number = 3,
                        title = "Ciudadela del Abismo (Jefe)",
                        desc = "Enfréntate a Malakor: salta, aplasta, dispara y lanza fuego.",
                        accent = DragonCrimson,
                        tag = "level_3_card",
                        onClick = { onStartLevel(3) }
                    )
                }

                // Dragon Abilities Guide
                Surface(
                    color = ObsidianSurface,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ObsidianSurfaceVariant, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PODERES DEL DRAGÓN",
                            style = MaterialTheme.typography.labelLarge,
                            color = AshText
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            AbilityChip(Icons.Filled.ArrowUpward, "Doble Salto", EmeraldFlame)
                            AbilityChip(Icons.Filled.ArrowDownward, "Aplastar", MoltenGold)
                            AbilityChip(Icons.Filled.Whatshot, "Bola de Fuego", EmberOrange)
                            AbilityChip(Icons.Filled.LocalFireDepartment, "Llamarada", DragonCrimson)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = AshMuted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Cada enemigo tiene su propia barra de vida y ataques únicos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AshMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelCard(
    number: Int,
    title: String,
    desc: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$number",
                    style = MaterialTheme.typography.headlineMedium,
                    color = accent
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = AshText)
                Text(text = desc, style = MaterialTheme.typography.bodyMedium, color = AshMuted)
            }
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "Jugar $title",
                tint = accent
            )
        }
    }
}

@Composable
private fun AbilityChip(
    icon: ImageVector,
    label: String,
    color: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(color.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        }
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = AshMuted)
    }
}
