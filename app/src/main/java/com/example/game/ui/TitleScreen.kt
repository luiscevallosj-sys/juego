package com.example.game.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AshText
import com.example.ui.theme.DragonCrimson
import com.example.ui.theme.EmberOrange
import com.example.ui.theme.MoltenGold
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianSurface

@Composable
fun TitleScreen(
    bestScore: Int,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onStartAdventure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "cover_motion")
    val coverScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "cover_scale"
    )

    Box(modifier = modifier.fillMaxSize().background(ObsidianBg)) {
        // Full-bleed illustrated cover art with subtle breathing motion on the GPU layer
        Image(
            painter = painterResource(id = R.drawable.img_menu_cover),
            contentDescription = "Portada de Draco Ignis",
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(horizontalBias = 0.28f, verticalBias = 0f),
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = coverScale
                    scaleY = coverScale
                }
        )

        // Subtle top & bottom gradient scrims so the center dragon & ruins remain crystal clear
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xBB0D0807),
                        0.26f to Color(0x300D0807),
                        0.68f to Color(0x180D0807),
                        1.0f to Color(0xE60D0807)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Best Score + Sound Toggle + Sculpted Title Emblem
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (bestScore > 0) {
                        Surface(
                            color = ObsidianSurface.copy(alpha = 0.84f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.border(1.dp, MoltenGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        ) {
                            Text(
                                text = "RÉCORD: $bestScore",
                                style = MaterialTheme.typography.labelLarge,
                                color = MoltenGold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }

                    IconButton(
                        onClick = onToggleSound,
                        modifier = Modifier
                            .size(48.dp)
                            .background(ObsidianSurface.copy(alpha = 0.84f), CircleShape)
                            .border(1.dp, EmberOrange.copy(alpha = 0.45f), CircleShape)
                            .testTag("intro_sound_toggle")
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (soundEnabled) "Silenciar sonido" else "Activar sonido",
                            tint = AshText
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Surface(
                    color = ObsidianSurface.copy(alpha = 0.68f),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.border(
                        width = 1.5.dp,
                        brush = Brush.horizontalGradient(listOf(DragonCrimson, MoltenGold, EmberOrange)),
                        shape = RoundedCornerShape(22.dp)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = EmberOrange,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = "DRACO IGNIS",
                                style = MaterialTheme.typography.displayLarge,
                                color = MoltenGold
                            )
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = EmberOrange,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Text(
                            text = "AVENTURA 3D • 5 REINOS ELEMENTALES",
                            style = MaterialTheme.typography.labelLarge,
                            color = AshText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Bottom Primary Play CTA
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onStartAdventure,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .border(1.5.dp, MoltenGold.copy(alpha = 0.78f), RoundedCornerShape(18.dp))
                        .testTag("start_adventure_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmberOrange,
                        contentColor = ObsidianBg
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "INICIAR AVENTURA",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Text(
                    text = "Llega a la puerta de cada reino y vence a su guardián",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AshText.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
