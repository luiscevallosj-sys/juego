package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.LevelData
import com.example.game.model.BossElement
import com.example.game.model.LevelSummary
import com.example.ui.theme.AbyssPurple
import com.example.ui.theme.AshMuted
import com.example.ui.theme.AshText
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.EmeraldFlame
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant

@Composable
fun LevelSelectScreen(
    completedLevels: Set<Int>,
    bestScore: Int,
    onSelectLevel: (Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A0D0C), ObsidianBg, Color(0xFF0C070A))
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(48.dp)
                                .background(ObsidianSurface, CircleShape)
                                .border(1.dp, ObsidianSurfaceVariant, CircleShape)
                                .testTag("back_to_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver al menú principal",
                                tint = AshText
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "ELIGE TU BATALLA",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MoltenGold
                            )
                            Text(
                                text = "5 reinos • Cada puerta guarda un jefe único",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AshMuted
                            )
                        }
                    }

                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, MoltenGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Text(
                            text = "${completedLevels.size}/5",
                            style = MaterialTheme.typography.titleMedium,
                            color = MoltenGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 5 Square Boss Cards Grid
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(LevelData.allLevelSummaries, key = { it.levelNumber }) { summary ->
                        SquareBossLevelCard(
                            summary = summary,
                            completed = summary.levelNumber in completedLevels,
                            onClick = { onSelectLevel(summary.levelNumber) }
                        )
                    }

                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .border(1.dp, ObsidianSurfaceVariant, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val scoreLabel = if (bestScore > 0) "Récord actual: $bestScore PTS  •  " else ""
                                Text(
                                    text = "${scoreLabel}Dificultad progresiva (Nivel 1 al 5)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MoltenGold
                                )
                                Text(
                                    text = "Controles: Joystick 3D • Doble Salto • Aplastar desde el aire • Bola de Fuego • Llamarada",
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
}

@Composable
private fun SquareBossLevelCard(
    summary: LevelSummary,
    completed: Boolean,
    onClick: () -> Unit
) {
    val accent = bossAccentColor(summary.bossElement)
    val portraitRes = bossPortraitRes(summary.bossElement)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .border(1.5.dp, accent.copy(alpha = 0.78f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("level_${summary.levelNumber}_card")
    ) {
        // Boss Portrait Image
        Image(
            painter = painterResource(id = portraitRes),
            contentDescription = "Jefe ${summary.bossName} del nivel ${summary.levelNumber}",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Atmospheric Dark Scrim for crisp typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x990B0709),
                            Color(0x18000000),
                            Color(0xCC0C0708),
                            Color(0xF00B0607)
                        )
                    )
                )
        )

        // Top Badges: Level Number & Difficulty Stars / Completed Check
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = ObsidianBg.copy(alpha = 0.86f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.border(1.dp, accent, RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = "NIVEL ${summary.levelNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = accent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (completed) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Nivel completado",
                        tint = EmeraldFlame,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Surface(
                    color = ObsidianBg.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(summary.difficulty) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = MoltenGold,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom Info: World Name, Boss Name & Element
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = summary.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = AshText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Jefe: ${summary.bossName}",
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Surface(
                color = accent.copy(alpha = 0.22f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.border(0.8.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = summary.elementLabel.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = AshText,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

private fun bossAccentColor(element: BossElement): Color {
    return when (element) {
        BossElement.FOREST_LEAVES -> EmeraldFlame
        BossElement.SHADOW_DARKNESS -> AbyssPurple
        BossElement.FIRE_INFERNO -> EmberOrange
        BossElement.ICE_FROST -> Color(0xFF40E0FF)
        BossElement.STORM_LIGHTNING_WIND -> MoltenGold
    }
}

@DrawableRes
private fun bossPortraitRes(element: BossElement): Int {
    return when (element) {
        BossElement.FOREST_LEAVES -> R.drawable.img_boss_forest
        BossElement.SHADOW_DARKNESS -> R.drawable.img_boss_shadow
        BossElement.FIRE_INFERNO -> R.drawable.img_boss_fire
        BossElement.ICE_FROST -> R.drawable.img_boss_ice
        BossElement.STORM_LIGHTNING_WIND -> R.drawable.img_boss_storm
    }
}
