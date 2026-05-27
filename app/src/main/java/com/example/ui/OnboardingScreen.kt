package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OnboardingScreen(onDismiss: () -> Unit) {
    var step by remember { mutableStateOf(0) }

    val gradientBg = Brush.verticalGradient(
        colors = listOf(Color(0xFF04020F), Color(0xFF1E1035), Color(0xFF080014))
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(gradientBg)
            .testTag("onboarding_matrix")
    ) {
        // Decorative synth glow blobs
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(Color(0xFFFF007F).copy(alpha = 0.15f), radius = size.minDimension / 1.5f, center = Offset(0f, 0f))
                    drawCircle(Color(0xFF00F0FF).copy(alpha = 0.12f), radius = size.minDimension / 1.4f, center = Offset(size.width, size.height))
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Logo
            Row(
                modifier = Modifier.padding(top = 24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFFF007F), Color(0xFF00F0FF)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "AERO SOUNDSTAGE",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 3.sp
                )
            }

            // Slides Content Switching
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                when (step) {
                    0 -> OnboardingStepFrame(
                        icon = {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFF00F0FF), modifier = Modifier.size(64.dp))
                        },
                        title = "High-Fidelity Audio Matrix",
                        description = "Indulge in operational PCM procedural audio generation running on real-time hardware timers at 44.1kHz."
                    )
                    1 -> OnboardingStepFrame(
                        icon = {
                            Icon(Icons.Default.Equalizer, contentDescription = null, tint = Color(0xFFFF007F), modifier = Modifier.size(64.dp))
                        },
                        title = "10-Band Studio EQ Board",
                        description = "Take command of sub-bass boost dials, spatial Haas width expanders, and stadium reverberations in our low-latency filter stack."
                    )
                    2 -> OnboardingStepFrame(
                        icon = {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFFE9D5FF), modifier = Modifier.size(64.dp))
                        },
                        title = "Co-Active Gemini DJ AI",
                        description = "Enjoy automated hyper-energetic radio DJ transitions, instant mood recommendations, and on-the-fly lyrics translations synchronized line-by-line."
                    )
                }
            }

            // Footer Steps progress Dots & Button
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Progress Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 24.dp)
                ) {
                    repeat(3) { index ->
                        Box(
                            modifier = Modifier
                                .size(if (step == index) 20.dp else 8.dp, 8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (step == index) Color(0xFF00F0FF) else Color.DarkGray)
                        )
                    }
                }

                // Call To Action button
                Button(
                    onClick = {
                        if (step < 2) {
                            step += 1
                        } else {
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("onboarding_action_button"),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent
                    ),
                    contentPadding = PaddingValues()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFFFF007F), Color(0xFF00F0FF))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (step == 2) "ACTIVATE SOUND MATRIX" else "SCAN INSTRUCTIONS",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingStepFrame(
    icon: @Composable () -> Unit,
    title: String,
    description: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(140.dp)
                .drawBehind {
                    drawCircle(Color(0x13FFFFFF), radius = size.minDimension / 2f)
                },
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = title,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = description,
            color = Color.LightGray,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
            lineHeight = 20.sp
        )
    }
}
