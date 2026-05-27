package com.example.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Track
import com.example.ui.ThemeStyles.glassBorder
import kotlin.math.sin
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

fun getArtworkUrlForTrack(trackId: Int): String {
    val ids = listOf(
        "photo-1614613535308-eb5fbd3d2c17", // Beautiful cyan-magenta mist (from prompt!)
        "photo-1618005182384-a83a8bd57fbe", // Minimal modern cyan wave
        "photo-1574169208507-84376144848b", // Deep dreamy blue fluid art
        "photo-1604871000636-074fa5117945", // Flowing sky color pattern
        "photo-1618005198143-e52834644027", // Soft slate abstract texture
        "photo-1541701494587-cb58502866ab", // Electric blue dynamic shapes
        "photo-1550684848-fac1c5b4e853"  // Creative deep space/art
    )
    val index = (trackId % ids.size).coerceAtLeast(0)
    return "https://images.unsplash.com/${ids[index]}?auto=format&fit=crop&q=80&w=600"
}

@Composable
fun PlayerScreen(
    viewModel: MainViewModel,
    onMinimize: () -> Unit
) {
    val theme by viewModel.activeTheme.collectAsState()
    val track by viewModel.currentTrack.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val seconds by viewModel.seconds.collectAsState()
    val frequencies by viewModel.frequencies.collectAsState()
    val isEdgeLighting by viewModel.isEdgeLightingEnabled.collectAsState()

    val accentColor = ThemeStyles.getAccentColor(theme)
    val secondaryAccent = ThemeStyles.getSecondaryAccentColor(theme)
    val cardBg = ThemeStyles.getCardColor(theme)

    // Infinitely shifting angles for rotation and glow sweeps
    val infiniteTransition = rememberInfiniteTransition(label = "player_rotations")
    val spinningDiskAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vinyl_rotate"
    )

    val edgeGlowPulse by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "edge_glow"
    )

    if (track == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Select a synthetic beat track to initialize output engine.", color = Color.Gray, textAlign = TextAlign.Center)
        }
        return
    }

    val activeTrack = track!!

    // Let's implement Gestational horizontal drags to skip tracks
    var dragAccumulator by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAccumulator > 150f) {
                            viewModel.playPrevious()
                        } else if (dragAccumulator < -150f) {
                            viewModel.playNext()
                        }
                        dragAccumulator = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccumulator += dragAmount
                    }
                )
            }
            // Edge lighting effect implementation using custom drawBehind
            .drawBehind {
                if (isEdgeLighting && isPlaying) {
                    val pulseAlpha = 0.35f * edgeGlowPulse
                    drawRect(
                        brush = Brush.sweepGradient(
                            listOf(accentColor.copy(alpha = pulseAlpha), secondaryAccent.copy(alpha = pulseAlpha), accentColor.copy(alpha = pulseAlpha))
                        ),
                        size = size,
                        style = Stroke(width = 16.dp.toPx())
                    )
                }
            }
            .testTag("now_playing_screen")
    ) {
        // Blurred dynamic background element mimicking dominant track color
        val parsedColor = Color(android.graphics.Color.parseColor(activeTrack.primaryColor))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .blur(90.dp)
                .background(parsedColor.copy(alpha = 0.35f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onMinimize) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Minimize player", tint = Color.White)
                }
                if (theme == AudioTheme.ATMOSPHERIC) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "NOW PLAYING",
                            color = Color.LightGray.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Hi-Res Lossless • 24-bit",
                            color = accentColor,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp
                        )
                    }
                } else {
                    Text(
                        text = "AERO SOUNDSTAGE",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        letterSpacing = 2.sp
                    )
                }
                IconButton(onClick = { viewModel.toggleFavorite(activeTrack.id) }) {
                    val isFav = activeTrack.isFavorite
                    Icon(
                        imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFav) accentColor else Color.Gray
                    )
                }
            }

            // 1. ROTATING CIRCULAR PLAYER / VINYL DISK (or Immersive Album Cover if Atmospheric)
            if (theme == AudioTheme.ATMOSPHERIC) {
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val artworkUrl = getArtworkUrlForTrack(activeTrack.id)
                    
                    // Outer atmospheric halo glow
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .align(Alignment.Center)
                            .blur(50.dp)
                            .background(
                                color = accentColor.copy(alpha = 0.3f),
                                shape = CircleShape
                            )
                    )

                    // Image Card with rounded corners and glowing shadow
                    Card(
                        modifier = Modifier
                            .size(230.dp)
                            .glassBorder(theme, RoundedCornerShape(32.dp)),
                        shape = RoundedCornerShape(32.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = artworkUrl,
                                contentDescription = "Album Art",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f))
                                        )
                                    )
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxWidth()
                        .aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    // Dynamic pulsing glow rings matching the real-time visualizer frequencies!
                    val bassFreq = frequencies.getOrNull(2) ?: 0.5f
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val radius = size.minDimension / 2.3f + (bassFreq * 18.dp.toPx())
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(accentColor.copy(alpha = 0.25f), Color.Transparent)
                            ),
                            radius = radius
                        )
                        drawCircle(
                            color = secondaryAccent.copy(alpha = 0.15f),
                            radius = size.minDimension / 1.9f,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    // Main Vinyl Disk
                    Box(
                        modifier = Modifier
                            .size(230.dp)
                            .graphicsLayer {
                                if (isPlaying) {
                                    rotationZ = spinningDiskAngle
                                }
                            }
                            .drawBehind {
                                // Circular Vinyl groves drawing
                                drawCircle(Color(0xFF131313), radius = size.minDimension / 2f)
                                for (r in 1..4) {
                                    drawCircle(
                                        color = Color(0x33FFFFFF),
                                        radius = (size.minDimension / 2.1f) - (r * 12.dp.toPx()),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }
                            }
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        // Central Center Album Art sticker with customized gradient mapping
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.sweepGradient(
                                        listOf(parsedColor, secondaryAccent, parsedColor)
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }
            }

            // Real-Time 16-Bar Audio Spectrum Visualizer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(55.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                frequencies.forEach { level ->
                    val animatedHeight = level * 52.dp.value
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(animatedHeight.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(accentColor, secondaryAccent)
                                )
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. SONG INFOS & METADATA
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = activeTrack.title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${activeTrack.artist} · ${activeTrack.album}",
                    color = Color.LightGray,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }

            // 3. SECURE WAVEFORM SEEKBAR (Futuristic slider matching synth waveform)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                // Waveform rendering Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(35.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                val fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                                viewModel.seekTo(fraction)
                            }
                        }
                ) {
                    val barWidth = 4.dp.toPx()
                    val barSpacing = 2.dp.toPx()
                    val totalBars = (size.width / (barWidth + barSpacing)).toInt()

                    // Procedural symmetric waveform drawing based on dynamic sine formulas
                    for (b in 0 until totalBars) {
                        val progressFraction = b.toFloat() / totalBars.toFloat()
                        val isPlayed = progressFraction <= progress

                        // Waveform mathematics logic to shape it wider in center and low at edges
                        val centerMultiplier = sin(progressFraction * Math.PI)
                        val barHeight = (size.height * 0.85f) * centerMultiplier.toFloat() * (0.4f + 0.35f * sin(b.toFloat() * 0.25f)).toFloat()

                        val x = b * (barWidth + barSpacing)
                        val y = (size.height - barHeight) / 2f

                        drawRoundRect(
                            color = if (isPlayed) accentColor else Color.DarkGray.copy(alpha = 0.7f),
                            topLeft = Offset(x, y),
                            size = Size(barWidth, barHeight),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Track Timestamps row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${seconds / 60}:${String.format("%02d", seconds % 60)}",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                    if (theme == AudioTheme.ATMOSPHERIC) {
                        Text(
                            text = "AI Enhanced",
                            color = accentColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }
                    Text(
                        text = "${activeTrack.duration / 60}:${String.format("%02d", activeTrack.duration % 60)}",
                        color = Color.LightGray,
                        fontSize = 11.sp
                    )
                }
            }

            // 4. PLAYER CONTROLS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.playPrevious() }) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = "Previous Track", tint = Color.White, modifier = Modifier.size(36.dp))
                }

                if (theme == AudioTheme.ATMOSPHERIC) {
                    Card(
                        onClick = { viewModel.togglePlayPause() },
                        shape = CircleShape,
                        colors = CardDefaults.cardColors(containerColor = accentColor),
                        modifier = Modifier
                            .size(76.dp)
                            .testTag("play_pause_button")
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play Pause",
                                tint = Color.Black,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                } else {
                    IconButton(
                        onClick = { viewModel.togglePlayPause() },
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                            contentDescription = "Play Pause",
                            tint = accentColor,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                IconButton(onClick = { viewModel.playNext() }) {
                    Icon(Icons.Default.SkipNext, contentDescription = "Next Track", tint = Color.White, modifier = Modifier.size(36.dp))
                }
            }
        }
    }
}
