package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AiDJScreen
import com.example.ui.DashboardScreen
import com.example.ui.EqualizerScreen
import com.example.ui.MainViewModel
import com.example.ui.MainViewModelFactory
import com.example.ui.OnboardingScreen
import com.example.ui.PlayerScreen
import com.example.ui.SettingsScreen
import com.example.ui.ThemeStyles
import com.example.ui.ThemeStyles.glassBorder
import com.example.ui.getArtworkUrlForTrack
import com.example.ui.theme.MyApplicationTheme
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

enum class SoundStageTab {
    DASHBOARD,
    DSP_EQ,
    AI_DJ,
    ADVANCED
}

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                var showOnboarding by remember { mutableStateOf(true) }
                
                if (showOnboarding) {
                    OnboardingScreen(onDismiss = { showOnboarding = false })
                } else {
                    SoundStageConsole(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun SoundStageConsole(viewModel: MainViewModel) {
    val theme by viewModel.activeTheme.collectAsState()
    var currentTab by remember { mutableStateOf(SoundStageTab.DASHBOARD) }
    var isPlayerExpanded by remember { mutableStateOf(false) }

    val accentColor = ThemeStyles.getAccentColor(theme)
    val secondAccent = ThemeStyles.getSecondaryAccentColor(theme)
    val bgBrush = ThemeStyles.getBackgroundBrush(theme)
    val cardBg = ThemeStyles.getCardColor(theme)

    val currentTrack by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.progress.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Elegant M3 Bottom Navigation bar with pill indicator mappings
            NavigationBar(
                containerColor = Color.Black.copy(alpha = 0.85f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .glassBorder(theme, RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = currentTab == SoundStageTab.DASHBOARD,
                    onClick = { currentTab = SoundStageTab.DASHBOARD },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Soundstage", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = accentColor,
                        indicatorColor = accentColor,
                        unselectedIconColor = Color.LightGray,
                        unselectedTextColor = Color.LightGray
                    )
                )

                NavigationBarItem(
                    selected = currentTab == SoundStageTab.DSP_EQ,
                    onClick = { currentTab = SoundStageTab.DSP_EQ },
                    icon = { Icon(Icons.Default.Equalizer, contentDescription = "DSP Equalizer") },
                    label = { Text("DSP EQ", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = accentColor,
                        indicatorColor = accentColor,
                        unselectedIconColor = Color.LightGray,
                        unselectedTextColor = Color.LightGray
                    )
                )

                NavigationBarItem(
                    selected = currentTab == SoundStageTab.AI_DJ,
                    onClick = { currentTab = SoundStageTab.AI_DJ },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "AI DJ console") },
                    label = { Text("AI Assistant", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = accentColor,
                        indicatorColor = accentColor,
                        unselectedIconColor = Color.LightGray,
                        unselectedTextColor = Color.LightGray
                    )
                )

                NavigationBarItem(
                    selected = currentTab == SoundStageTab.ADVANCED,
                    onClick = { currentTab = SoundStageTab.ADVANCED },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Advanced Settings") },
                    label = { Text("Advanced", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color.Black,
                        selectedTextColor = accentColor,
                        indicatorColor = accentColor,
                        unselectedIconColor = Color.LightGray,
                        unselectedTextColor = Color.LightGray
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .padding(
                    top = WindowInsets.statusBars
                        .asPaddingValues()
                        .calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding()
                )
        ) {
            // Main views injection based on tab
            when (currentTab) {
                SoundStageTab.DASHBOARD -> DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToPlayer = { isPlayerExpanded = true }
                )
                SoundStageTab.DSP_EQ -> EqualizerScreen(viewModel = viewModel)
                SoundStageTab.AI_DJ -> AiDJScreen(viewModel = viewModel)
                SoundStageTab.ADVANCED -> SettingsScreen(viewModel = viewModel)
            }

            // Beautiful overlapping Spotify-style Mini Player
            if (currentTrack != null && !isPlayerExpanded) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 8.dp, end = 8.dp, bottom = 4.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .testTag("mini_player")
                            .glassBorder(theme, RoundedCornerShape(12.dp))
                            .clickable { isPlayerExpanded = true },
                        colors = CardDefaults.cardColors(containerColor = cardBg.copy(alpha = 0.95f))
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(android.graphics.Color.parseColor(currentTrack!!.primaryColor))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = getArtworkUrlForTrack(currentTrack!!.id),
                                            contentDescription = "Album Art",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = currentTrack!!.title,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = currentTrack!!.artist,
                                            color = Color.LightGray,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { viewModel.togglePlayPause() }) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play/Pause",
                                            tint = accentColor
                                        )
                                    }
                                    IconButton(onClick = { viewModel.playNext() }) {
                                        Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = Color.White)
                                    }
                                }
                            }
                            // Flat Mini progress bar
                            LinearProgressIndicator(
                                progress = progress,
                                color = accentColor,
                                trackColor = Color.DarkGray,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                            )
                        }
                    }
                }
            }

            // Expanding Full Overlapping Player Screen Deck
            AnimatedVisibility(
                visible = isPlayerExpanded,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = tween(durationMillis = 400)
                ) + fadeIn(),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = tween(durationMillis = 400)
                ) + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(bgBrush)
                ) {
                    PlayerScreen(
                        viewModel = viewModel,
                        onMinimize = { isPlayerExpanded = false }
                    )
                }
            }
        }
    }
}
