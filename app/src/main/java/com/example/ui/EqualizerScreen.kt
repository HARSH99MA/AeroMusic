package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ThemeStyles.glassBorder

@Composable
fun EqualizerScreen(viewModel: MainViewModel) {
    val theme by viewModel.activeTheme.collectAsState()
    val eqBands by viewModel.playbackEngine.eqBands.collectAsState()
    val activePreset by viewModel.eqActivePreset.collectAsState()

    // Collect variables directly of active parameters
    val bassBoost by viewModel.playbackEngine.bassBoost.collectAsState()
    val surrWidth by viewModel.playbackEngine.surroundWidth.collectAsState()
    val reverbModel by viewModel.playbackEngine.reverbType.collectAsState()
    val speed by viewModel.playbackEngine.playbackSpeed.collectAsState()
    val pitch by viewModel.playbackEngine.pitchScale.collectAsState()
    val balance by viewModel.playbackEngine.audioBalance.collectAsState()
    val isMono by viewModel.playbackEngine.isMonoMode.collectAsState()
    val isDrc by viewModel.playbackEngine.isDrcEnabled.collectAsState()
    val enhancer by viewModel.playbackEngine.loudnessEnhancer.collectAsState()

    val accentColor = ThemeStyles.getAccentColor(theme)
    val secondaryAccent = ThemeStyles.getSecondaryAccentColor(theme)
    val cardBg = ThemeStyles.getCardColor(theme)

    val freqLabels = listOf("31Hz", "62Hz", "125Hz", "250Hz", "500Hz", "1kHz", "2kHz", "4kHz", "8kHz", "16kHz")
    val presets = listOf("Flat/Normal", "Heavy Bass Boost", "Aero Space Pop", "Cyber Grind Electro", "Acoustic Warm Live", "Vibrational Zen")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("equalizer_pane"),
        contentPadding = PaddingValues(bottom = 90.dp, top = 16.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Preset selector header chips
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = accentColor)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Equalizer Preset Matrix", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text("Current Active: $activePreset", color = Color.Gray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(presets) { preset ->
                        val isSelected = activePreset == preset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isSelected) accentColor else Color.DarkGray.copy(alpha = 0.5f))
                                .clickable { viewModel.applyEqPreset(preset) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(preset, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 10-Band EQ board inside horizontal scroll or vertical grid
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("10-Band Sliders (PCM Synthesis Dampening)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    // Displaying EQ sliders inside clean scrolling list
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        eqBands.forEachIndexed { idx, gain ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    freqLabels[idx],
                                    color = Color.LightGray,
                                    fontSize = 11.sp,
                                    modifier = Modifier.width(55.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Slider(
                                    value = gain,
                                    onValueChange = { newVal ->
                                        viewModel.applyEqualizerBand(idx, newVal)
                                    },
                                    valueRange = 0.0f..2.0f,
                                    modifier = Modifier.weight(1f),
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = accentColor,
                                        thumbColor = accentColor,
                                        inactiveTrackColor = Color.DarkGray
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = String.format("%.1f x", gain),
                                    color = accentColor,
                                    fontSize = 11.sp,
                                    modifier = Modifier.width(36.dp),
                                    textAlign = TextAlign.End
                                )
                            }
                        }
                    }
                }
            }
        }

        // Dynamic Bass, SURROUND, and Reverb modes panel
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Bass boost
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .glassBorder(theme, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = cardBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Sub-Bass Gain", color = Color.Gray, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(String.format("+%.1f dB", bassBoost * 6f), color = accentColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        Slider(
                            value = bassBoost,
                            onValueChange = { viewModel.playbackEngine.bassBoost.value = it },
                            valueRange = 0.0f..2.0f,
                            colors = SliderDefaults.colors(activeTrackColor = accentColor, thumbColor = accentColor)
                        )
                    }
                }

                // Surround Width
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .glassBorder(theme, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = cardBg)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("3D Spatial Surr", color = Color.Gray, fontSize = 11.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(String.format("%.0f%% Width", surrWidth * 100f), color = secondaryAccent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(10.dp))
                        Slider(
                            value = surrWidth,
                            onValueChange = { viewModel.playbackEngine.surroundWidth.value = it },
                            valueRange = 0.0f..1.0f,
                            colors = SliderDefaults.colors(activeTrackColor = secondaryAccent, thumbColor = secondaryAccent)
                        )
                    }
                }
            }
        }

        // Reverb Modes Section
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Reverb Environment Space", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("None", "Studio", "Chamber", "Cathedral", "Stadium").forEach { space ->
                            val isActive = reverbModel == space
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isActive) secondaryAccent else Color.DarkGray.copy(alpha = 0.3f))
                                    .clickable { viewModel.playbackEngine.reverbType.value = space }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(space, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Speed & Pitch section
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Speed & Pitch Controls", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(14.dp))

                    // Speed
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Playback Speed", color = Color.LightGray, fontSize = 11.sp, modifier = Modifier.width(90.dp))
                        Slider(
                            value = speed,
                            onValueChange = { viewModel.playbackEngine.playbackSpeed.value = it },
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(activeTrackColor = accentColor, thumbColor = accentColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(String.format("%.2fx", speed), color = accentColor, fontSize = 11.sp, modifier = Modifier.width(40.dp))
                    }

                    // Pitch
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Musical Key Pitch", color = Color.LightGray, fontSize = 11.sp, modifier = Modifier.width(90.dp))
                        Slider(
                            value = pitch,
                            onValueChange = { viewModel.playbackEngine.pitchScale.value = it },
                            valueRange = 0.5f..2.0f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(activeTrackColor = secondaryAccent, thumbColor = secondaryAccent)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(String.format("%.2fx", pitch), color = secondaryAccent, fontSize = 11.sp, modifier = Modifier.width(40.dp))
                    }
                }
            }
        }

        // Stereo adjustments & details (Balance, Mono toggle, Loudness soft-clipper, DRC)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Mono Stereo Matrix", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Mono Matrix Downmix", color = Color.White, fontSize = 13.sp)
                            Text("Combines Left and Right panned voice signals.", color = Color.Gray, fontSize = 10.sp)
                        }
                        Switch(
                            checked = isMono,
                            onCheckedChange = { viewModel.playbackEngine.isMonoMode.value = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = accentColor, checkedTrackColor = accentColor.copy(alpha = 0.5f))
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Dynamic Range Compression (DRC)", color = Color.White, fontSize = 13.sp)
                            Text("Auto-caps waveform amplitude peaks.", color = Color.Gray, fontSize = 10.sp)
                        }
                        Switch(
                            checked = isDrc,
                            onCheckedChange = { viewModel.playbackEngine.isDrcEnabled.value = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = secondaryAccent, checkedTrackColor = secondaryAccent.copy(alpha = 0.5f))
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Stereo balancing
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Spatial Balance", color = Color.LightGray, fontSize = 11.sp, modifier = Modifier.width(90.dp))
                        Slider(
                            value = balance,
                            onValueChange = { viewModel.playbackEngine.audioBalance.value = it },
                            valueRange = -1.0f..1.0f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(activeTrackColor = accentColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (balance < -0.05f) "L" else if (balance > 0.05f) "R" else "C",
                            color = Color.White,
                            fontSize = 11.sp,
                            modifier = Modifier.width(20.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
