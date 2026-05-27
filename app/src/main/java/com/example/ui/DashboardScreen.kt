package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Signpost
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.example.ai.Recommendation
import com.example.data.Playlist
import com.example.data.Track
import com.example.ui.ThemeStyles.glassBorder
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale


@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    onNavigateToPlayer: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val theme by viewModel.activeTheme.collectAsState()
    val allTracks by viewModel.allTracks.collectAsState(initial = emptyList())
    val favorites by viewModel.favorites.collectAsState(initial = emptyList())
    val playlists by viewModel.playlists.collectAsState(initial = emptyList())
    val recentlyPlayed by viewModel.recentlyPlayed.collectAsState(initial = emptyList())
    val mostPlayed by viewModel.mostPlayed.collectAsState(initial = emptyList())
    val sleepTimer by viewModel.sleepTimerRemaining.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var selectedMood by remember { mutableStateOf("Cyberpunk Energy") }
    var showSleepTimerDialog by remember { mutableStateOf(false) }

    val accentColor = ThemeStyles.getAccentColor(theme)
    val containerColor = ThemeStyles.getCardColor(theme)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_scroll_view"),
        contentPadding = PaddingValues(bottom = 90.dp, top = 16.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Search & Filter header
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input"),
                placeholder = { Text("Search songs, artists, genres...", color = Color.Gray) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = accentColor) },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = Color.DarkGray,
                    focusedLabelColor = accentColor,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                )
            )
        }

        // Smart Playlist Controls + Sleep Timer Info Card
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .glassBorder(theme, RoundedCornerShape(16.dp))
                        .clickable { showSleepTimerDialog = true }
                        .testTag("sleep_timer_card"),
                    colors = CardDefaults.cardColors(containerColor = containerColor)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.Timer, contentDescription = "Timer", tint = accentColor)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Sleep Timer", color = Color.Gray, fontSize = 12.sp)
                        Text(
                            text = if (sleepTimer > 0) "${sleepTimer / 60}m ${sleepTimer % 60}s" else "Off",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Card(
                    modifier = Modifier
                        .weight(1f)
                        .glassBorder(theme, RoundedCornerShape(16.dp))
                        .clickable { viewModel.toggleSmartShuffle() }
                        .testTag("smart_shuffle_card"),
                    colors = CardDefaults.cardColors(containerColor = containerColor)
                ) {
                    val activeShuffle by viewModel.smartShuffleActive.collectAsState()
                    Column(modifier = Modifier.padding(16.dp)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Shuffle", tint = if (activeShuffle) accentColor else Color.Gray)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Smart AI Shuffle", color = Color.Gray, fontSize = 12.sp)
                        Text(
                            text = if (activeShuffle) "Active" else "Standard",
                            color = if (activeShuffle) accentColor else Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 1. HORIZONTAL LIST: Recently & Most Played Flow (Smart Playlists)
        if (recentlyPlayed.isNotEmpty()) {
            item {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.History, contentDescription = "History", tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Recently Played", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyPlayed) { track ->
                            RecentSongCard(track, accentColor, containerColor) {
                                viewModel.selectAndPlay(track, allTracks)
                                onNavigateToPlayer()
                            }
                        }
                    }
                }
            }
        }

        // 2. MAIN TRACK LIST (With filters)
        item {
            Text("Track Library", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        val filteredTracks = allTracks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
            it.artist.contains(searchQuery, ignoreCase = true) ||
            it.genre.contains(searchQuery, ignoreCase = true)
        }

        if (filteredTracks.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No local synthetic beats match your query.", color = Color.Gray)
                }
            }
        } else {
            items(filteredTracks) { track ->
                SongRowItem(
                    track = track,
                    viewModel = viewModel,
                    accentColor = accentColor,
                    containerColor = containerColor,
                    theme = theme,
                    onPlay = {
                        viewModel.selectAndPlay(track, filteredTracks)
                        onNavigateToPlayer()
                    }
                )
            }
        }

        // 3. PLAYLISTS SECTION
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Your Playlists", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { showCreatePlaylistDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Create Playlist", tint = accentColor)
                }
            }
        }

        if (playlists.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBorder(theme, RoundedCornerShape(16.dp)),
                    colors = CardDefaults.cardColors(containerColor = containerColor)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.PlaylistPlay, contentDescription = "Playlists outline", modifier = Modifier.size(48.dp), tint = Color.Gray)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Create a playlist for customized music cues", color = Color.Gray, fontSize = 14.sp)
                    }
                }
            }
        } else {
            items(playlists) { playlist ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassBorder(theme, RoundedCornerShape(12.dp))
                        .clickable {
                            // Automatically queue and play this playlist's tracks!
                            coroutineScope.launch {
                                viewModel.repository
                                    .getPlaylistTracks(playlist.id)
                                    .collectLatest { tracks ->
                                        if (tracks.isNotEmpty()) {
                                            viewModel.selectAndPlay(tracks.first(), tracks)
                                            onNavigateToPlayer()
                                        }
                                    }
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = containerColor)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(14.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PlaylistPlay, contentDescription = null, tint = accentColor, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(playlist.name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text(playlist.description, color = Color.LightGray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }

    // --- DIALOGS SECTION ---
    if (showCreatePlaylistDialog) {
        var playName by remember { mutableStateOf("") }
        var playDesc by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showCreatePlaylistDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = containerColor,
                modifier = Modifier.glassBorder(theme, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("New Playlist Matrix", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    OutlinedTextField(
                        value = playName,
                        onValueChange = { playName = it },
                        label = { Text("Name", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = Color.DarkGray
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = playDesc,
                        onValueChange = { playDesc = it },
                        label = { Text("Description", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = accentColor,
                            unfocusedBorderColor = Color.DarkGray
                        )
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showCreatePlaylistDialog = false }) {
                            Text("Cancel", color = Color.LightGray)
                        }
                        Button(
                            onClick = {
                                if (playName.isNotBlank()) {
                                    viewModel.createCustomPlaylist(playName, playDesc)
                                    showCreatePlaylistDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accentColor)
                        ) {
                            Text("Create")
                        }
                    }
                }
            }
        }
    }

    if (showSleepTimerDialog) {
        Dialog(onDismissRequest = { showSleepTimerDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = containerColor,
                modifier = Modifier.glassBorder(theme, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Sleep Timer Matrix", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Gradually silences synthesized beats.", color = Color.Gray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(5, 15, 30, 45, 60).forEach { mins ->
                            Button(
                                onClick = {
                                    viewModel.playbackEngine.startSleepTimer(mins)
                                    showSleepTimerDialog = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("${mins}m", fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            viewModel.playbackEngine.cancelSleepTimer()
                            showSleepTimerDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                    ) {
                        Text("Disable Timer")
                    }
                }
            }
        }
    }
}

@Composable
fun RecentSongCard(
    track: Track,
    accentColor: Color,
    containerColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .width(130.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .size(114.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(android.graphics.Color.parseColor(track.primaryColor)).copy(alpha = 0.5f))
                    .drawBehind {
                        // Drawing retro ambient gradient glow inside card album bounds
                        drawCircle(accentColor.copy(alpha = 0.3f), radius = size.minDimension / 2.5f)
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = getArtworkUrlForTrack(track.id),
                    contentDescription = "Album Art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                track.title,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                track.artist,
                color = Color.LightGray,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SongRowItem(
    track: Track,
    viewModel: MainViewModel,
    accentColor: Color,
    containerColor: Color,
    theme: AudioTheme,
    onPlay: () -> Unit
) {
    val isPlaying by viewModel.isPlaying.collectAsState()
    val activeTrack by viewModel.currentTrack.collectAsState()
    val isCurrent = activeTrack?.id == track.id
    val isFav = track.isFavorite

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .glassBorder(theme, RoundedCornerShape(12.dp))
            .clickable { onPlay() }
            .testTag("track_row_${track.id}"),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(android.graphics.Color.parseColor(track.primaryColor)).copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = getArtworkUrlForTrack(track.id),
                    contentDescription = "Album Art",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    track.title,
                    color = if (isCurrent) accentColor else Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1
                )
                Text(
                    "${track.artist} · ${track.genre}",
                    color = Color.LightGray,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
            Text(
                "${track.duration / 60}:${String.format("%02d", track.duration % 60)}",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            IconButton(onClick = { viewModel.toggleFavorite(track.id) }) {
                Icon(
                    imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFav) accentColor else Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
