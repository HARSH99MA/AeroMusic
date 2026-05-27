package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ThemeStyles.glassBorder

@Composable
fun AiDJScreen(viewModel: MainViewModel) {
    val theme by viewModel.activeTheme.collectAsState()
    val accentColor = ThemeStyles.getAccentColor(theme)
    val secondaryColor = ThemeStyles.getSecondaryAccentColor(theme)
    val cardBg = ThemeStyles.getCardColor(theme)

    // Gemini states
    val activeTrack by viewModel.currentTrack.collectAsState()
    val lyricsLines by viewModel.activeLyricsLines.collectAsState()
    val activeLyricIdx by viewModel.currentActiveLyricIndex.collectAsState()
    val isGenLyrics by viewModel.isGeneratingLyrics.collectAsState()

    val djConsoleLogs by viewModel.aiDjLog.collectAsState()
    val isGenDj by viewModel.isGeneratingDjIntro.collectAsState()

    val aiSuggestions by viewModel.aiSuggestions.collectAsState()
    val isGenSuggestions by viewModel.isGeneratingSuggestions.collectAsState()

    var moodQuery by remember { mutableStateOf("") }
    var rawMoodInput by remember { mutableStateOf("") }
    var translateLang by remember { mutableStateOf("None") }

    val languages = listOf("French", "Spanish", "Japanese", "German", "Korean", "Hindi")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ai_dj_console"),
        contentPadding = PaddingValues(bottom = 90.dp, top = 16.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // LYRICS PORTAL WITH TRANSLATION SELECTOR
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Interactive Synced Lyrics", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Icon(Icons.Default.Translate, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (activeTrack != null) "Tuned into: ${activeTrack!!.title}" else "Play a track to load timed lyrics code.",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Dynamic Translate selection row
                    Text("Translate Lyrics Matrix:", color = Color.LightGray, fontSize = 11.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(languages) { lang ->
                            val isSelected = translateLang == lang
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) secondaryColor else Color.DarkGray.copy(alpha = 0.4f))
                                    .clickable {
                                        translateLang = lang
                                        if (activeTrack != null) {
                                            viewModel.fetchActiveLyrics(activeTrack!!, lang)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(lang, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isGenLyrics) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = accentColor)
                        }
                    } else if (lyricsLines.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No synced lyrics generated. Start a track to fetch.", color = Color.Gray, fontSize = 12.sp)
                        }
                    } else {
                        // Displaying synchronized scroller column
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            lyricsLines.forEachIndexed { idx, line ->
                                val isRowActive = activeLyricIdx == idx
                                val textColor by animateColorAsState(
                                    targetValue = if (isRowActive) accentColor else Color.White.copy(alpha = 0.5f),
                                    animationSpec = tween(durationMillis = 350)
                                )
                                Text(
                                    text = line,
                                    color = textColor,
                                    fontSize = if (isRowActive) 15.sp else 13.sp,
                                    fontWeight = if (isRowActive) FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Start
                                )
                            }
                        }
                    }
                }
            }
        }

        // AI DJ VOCAL ANNOUNCEMENTS OVERVIEW
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("AI DJ Voice Announcements", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Icon(Icons.Default.Mic, contentDescription = null, tint = secondaryColor, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Announces procedural song handoffs automatically.", color = Color.Gray, fontSize = 11.sp)

                    Spacer(modifier = Modifier.height(14.dp))

                    if (isGenDj) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = secondaryColor, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Announcer tuning dynamic frequency...", color = Color.Gray, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    // DJ Log Terminal View
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.5f))
                            .padding(10.dp)
                    ) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(djConsoleLogs) { log ->
                                Text(
                                    text = log,
                                    color = Color.Green,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 14.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // GEMINI MOOD SUGGESTION SEARCH AGENT
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassBorder(theme, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = cardBg)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Mood-Based Music Discover Engine", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("Cyberpunk Energy", "Rainy Window Cozy", "Zen Yoga Quiet").forEach { presetMood ->
                            val isSelected = moodQuery == presetMood
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) accentColor else Color.DarkGray.copy(alpha = 0.3f))
                                    .clickable {
                                        moodQuery = presetMood
                                        viewModel.getMoodSuggestions(presetMood)
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(presetMood, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = rawMoodInput,
                            onValueChange = { rawMoodInput = it },
                            placeholder = { Text("Or describe your custom vibe...", color = Color.Gray, fontSize = 12.sp) },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = accentColor,
                                unfocusedBorderColor = Color.DarkGray
                            )
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (rawMoodInput.isNotBlank()) {
                                    moodQuery = rawMoodInput
                                    viewModel.getMoodSuggestions(rawMoodInput)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = "Query AI")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isGenSuggestions) {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = accentColor)
                        }
                    } else if (aiSuggestions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("AI Playlist Suggestions for '$moodQuery':", color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            aiSuggestions.forEach { rec ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.3f)),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.DarkGray)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(rec.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(rec.genre, color = secondaryColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                        }
                                        Text("By ${rec.artist}", color = Color.LightGray, fontSize = 11.sp)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(rec.description, color = Color.Gray, fontSize = 11.sp, lineHeight = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
