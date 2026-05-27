package com.example.ui

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ThemeStyles.glassBorder

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val theme by viewModel.activeTheme.collectAsState()
    val activeTrack by viewModel.currentTrack.collectAsState()
    val stats by viewModel.genreStats.collectAsState(initial = emptyList())

    val accentColor = ThemeStyles.getAccentColor(theme)
    val secondaryColor = ThemeStyles.getSecondaryAccentColor(theme)
    val cardBg = ThemeStyles.getCardColor(theme)
    val context = LocalContext.current

    // Tag Editor states
    var editTitle by remember(activeTrack) { mutableStateOf(activeTrack?.title ?: "") }
    var editArtist by remember(activeTrack) { mutableStateOf(activeTrack?.artist ?: "") }
    var editAlbum by remember(activeTrack) { mutableStateOf(activeTrack?.album ?: "") }
    var editGenre by remember(activeTrack) { mutableStateOf(activeTrack?.genre ?: "") }

    // Ringtone Cutter state
    var startSec by remember { mutableStateOf(0f) }
    var endSec by remember { mutableStateOf(30f) }
    val trackDuration = (activeTrack?.duration ?: 180).toFloat()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_scroller"),
        contentPadding = PaddingValues(bottom = 90.dp, top = 16.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 1. SKIN & APPEARANCE PICKER
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Brush, contentDescription = null, tint = accentColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Responsive UI/UX Palette", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AudioTheme.values().forEach { key ->
                            val isSelected = theme == key
                            val displayStr = when (key) {
                                AudioTheme.ATMOSPHERIC -> "Immersive"
                                AudioTheme.MATERIAL_YOU -> "Material You"
                                AudioTheme.GLASSMORPHISM -> "Glassmorphism"
                                AudioTheme.AMOLED_DARK -> "Amoled"
                                AudioTheme.NEON_CYBERPUNK -> "Cyber Punk"
                                AudioTheme.RETRO_CASSETTE -> "Tape Retro"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) accentColor else Color.DarkGray.copy(alpha = 0.3f))
                                    .clickable { viewModel.setTheme(key) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    displayStr,
                                    color = if (isSelected) Color.Black else Color.White,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. STATS & ANALYTICS DASHBOARD
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.BarChart, contentDescription = null, tint = secondaryColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Listening Statistics Dashboard", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Aggregated database listener sessions", color = Color.Gray, fontSize = 11.sp)

                    Spacer(modifier = Modifier.height(16.dp))

                    if (stats.isEmpty()) {
                        // Display beautiful mockup chart if database is fresh
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        ) {
                            val data = listOf(0.8f, 0.4f, 0.65f, 0.3f, 0.9f)
                            val labels = listOf("Synth", "Lofi", "Zen", "Pop", "Folk")
                            val barWidth = 32.dp.toPx()
                            val spacing = (size.width - (barWidth * data.size)) / (data.size + 1)

                            for (i in data.indices) {
                                val x = spacing + i * (barWidth + spacing)
                                val h = size.height * data[i] * 0.85f
                                val y = size.height - h

                                drawRoundRect(
                                    color = secondaryColor.copy(alpha = 0.5f + data[i] * 0.5f),
                                    topLeft = Offset(x, y),
                                    size = androidx.compose.ui.geometry.Size(barWidth, h),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    } else {
                        // Draw real-time dynamic database chart
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                        ) {
                            val maxCount = stats.maxOf { it.count }.toFloat().coerceAtLeast(1f)
                            val barWidth = 32.dp.toPx()
                            val spacing = (size.width - (barWidth * stats.size)) / (stats.size + 1)

                            for (i in stats.indices) {
                                val item = stats[i]
                                val fraction = item.count.toFloat() / maxCount
                                val x = spacing + i * (barWidth + spacing)
                                val h = size.height * fraction * 0.82f
                                val y = size.height - h

                                drawRoundRect(
                                    color = secondaryColor.copy(alpha = 0.4f + fraction * 0.6f),
                                    topLeft = Offset(x, y),
                                    size = androidx.compose.ui.geometry.Size(barWidth, h),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. TAGS METADATA EDITOR
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Label, contentDescription = null, tint = accentColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Music Tag Editor Studio", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    if (activeTrack == null) {
                        Text("Play a track to customize tags.", color = Color.Gray, fontSize = 12.sp)
                    } else {
                        OutlinedTextField(
                            value = editTitle,
                            onValueChange = { editTitle = it },
                            label = { Text("Song Title", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedBorderColor = accentColor, unfocusedBorderColor = Color.DarkGray
                            )
                        )
                        OutlinedTextField(
                            value = editArtist,
                            onValueChange = { editArtist = it },
                            label = { Text("Artist Name", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedBorderColor = accentColor, unfocusedBorderColor = Color.DarkGray
                            )
                        )
                        OutlinedTextField(
                            value = editGenre,
                            onValueChange = { editGenre = it },
                            label = { Text("Genre Class", color = Color.Gray) },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                                focusedBorderColor = accentColor, unfocusedBorderColor = Color.DarkGray
                            )
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.updateTags(editTitle, editArtist, editAlbum, editGenre)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Save Metadata Strings", color = Color.Black, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 4. RINGTONE CUTTER & AUDIO CLIP STUDIO
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, tint = secondaryColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Ringtone Ring Maker & Audio Cutter", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Clip boundaries: ${startSec.toInt()}s to ${endSec.toInt()}s", color = Color.LightGray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(10.dp))

                    // Dual trim sliders
                    Slider(
                        value = startSec,
                        onValueChange = { startSec = it.coerceAtMost(endSec - 5f) },
                        valueRange = 0f..trackDuration,
                        colors = SliderDefaults.colors(activeTrackColor = secondaryColor)
                    )
                    Slider(
                        value = endSec,
                        onValueChange = { endSec = it.coerceAtLeast(startSec + 5f) },
                        valueRange = 0f..trackDuration,
                        colors = SliderDefaults.colors(activeTrackColor = secondaryColor)
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.saveRingtonesCutter(startSec.toInt(), endSec.toInt()) },
                        colors = ButtonDefaults.buttonColors(containerColor = secondaryColor),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Compile Ringtone Signal")
                    }
                }
            }
        }

        // 5. CACHE OPTIMIZATION & BACKUP PORTALS
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = accentColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Memory & Portals Optimizers", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.optimizeCache(context.cacheDir) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear Cache", fontSize = 11.sp)
                        }

                        Button(
                            onClick = {},
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cloud Backup", fontSize = 11.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Wifi, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Wi-Fi Sync streaming server available: PORT 8080", color = Color.Gray, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
