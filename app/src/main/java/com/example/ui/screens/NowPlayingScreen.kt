package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.data.model.Song
import com.example.data.model.VisualizerStyle
import com.example.player.PlaybackUiState
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AudioVisualizer
import com.example.ui.theme.LocalUserSettings
import com.example.util.formatDuration

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    dynamicColors: Pair<Color, Color>?,
    onMinimize: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleVinylMode: (Boolean) -> Unit,
    onCycleVisualizerStyle: (String) -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSongOptions: (Song) -> Unit,
) {
    val settings = LocalUserSettings.current
    val song = playbackState.currentSong

    val bgColor by animateColorAsState(
        targetValue = if (settings.dynamicArtworkColors && dynamicColors != null) {
            dynamicColors.first.copy(alpha = 0.85f)
        } else {
            MaterialTheme.colorScheme.background
        },
        label = "np_bg",
    )
    val accentColor by animateColorAsState(
        targetValue = if (settings.dynamicArtworkColors && dynamicColors != null) {
            dynamicColors.second
        } else {
            MaterialTheme.colorScheme.primary
        },
        label = "np_accent",
    )

    var showSpeedDialog by remember { mutableStateOf(false) }
    var verticalDrag by remember { mutableFloatStateOf(0f) }
    var horizontalDrag by remember { mutableFloatStateOf(0f) }
    var sliderDragPos by remember { mutableStateOf<Float?>(null) }

    val vizStyle = remember(settings.visualizerStyle) {
        runCatching { VisualizerStyle.valueOf(settings.visualizerStyle) }.getOrDefault(VisualizerStyle.WAVEFORM)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        bgColor,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface,
                    ),
                ),
            )
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (verticalDrag > 140f) onMinimize()
                        verticalDrag = 0f
                    },
                    onVerticalDrag = { _, delta -> verticalDrag += delta },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        if (song == null) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                IconButton(onClick = onMinimize) {
                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Back")
                }
                Text("No Track Loaded", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(8.dp))
                Text("Pick any track from your library to begin playback.", style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onMinimize,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("np_minimize_btn"),
                    ) {
                        Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Minimize player")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = accentColor)
                        Text(
                            text = "${song.formatLabel} • ${song.album}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { onToggleVinylMode(!settings.vinylSpinningMode) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                Icons.Filled.Album,
                                contentDescription = "Toggle vinyl mode",
                                tint = if (settings.vinylSpinningMode) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onOpenSongOptions(song) },
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Song options")
                        }
                    }
                }

                // Artwork with gestures (swipe left/right, double tap favorite, long press options)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ArtworkImage(
                        artUri = song.albumArtUri,
                        contentDescription = "${song.title} cover art",
                        overrideShape = if (settings.vinylSpinningMode) CircleShape else null,
                        isSpinning = settings.vinylSpinningMode && playbackState.isPlaying,
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .aspectRatio(1f)
                            .pointerInput(song.id) {
                                detectTapGestures(
                                    onDoubleTap = { onToggleFavorite(song) },
                                    onLongPress = { onOpenSongOptions(song) },
                                )
                            }
                            .pointerInput(song.id) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        if (horizontalDrag < -110f) onNext()
                                        else if (horizontalDrag > 110f) onPrevious()
                                        horizontalDrag = 0f
                                    },
                                    onHorizontalDrag = { _, d -> horizontalDrag += d },
                                )
                            },
                    )
                }

                // Audio Visualizer (tap to cycle style)
                if (settings.visualizerEnabled) {
                    AudioVisualizer(
                        style = vizStyle,
                        isPlaying = playbackState.isPlaying,
                        accentColor = accentColor,
                        secondaryColor = MaterialTheme.colorScheme.secondary,
                        height = 46.dp,
                        modifier = Modifier
                            .clickable {
                                val all = VisualizerStyle.entries
                                val next = all[(all.indexOf(vizStyle) + 1) % all.size]
                                onCycleVisualizerStyle(next.name)
                            }
                            .testTag("np_visualizer"),
                    )
                }

                // Song Title, Artist, Favorite, Lyrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onOpenLyrics,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("np_lyrics_btn"),
                    ) {
                        Icon(Icons.Filled.Lyrics, contentDescription = "Open lyrics")
                    }
                    IconButton(
                        onClick = { onToggleFavorite(song) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("np_favorite_btn"),
                    ) {
                        Icon(
                            imageVector = if (song.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (song.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Progress Slider & Timestamps
                val dur = playbackState.durationMs.coerceAtLeast(1L)
                val displayedPos = sliderDragPos?.toLong() ?: playbackState.positionMs
                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = displayedPos.toFloat().coerceIn(0f, dur.toFloat()),
                        onValueChange = { sliderDragPos = it },
                        onValueChangeFinished = {
                            sliderDragPos?.let { onSeekTo(it.toLong()) }
                            sliderDragPos = null
                        },
                        valueRange = 0f..dur.toFloat(),
                        colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(formatDuration(displayedPos), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(formatDuration(playbackState.durationMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                // Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onToggleShuffle, modifier = Modifier.minimumInteractiveComponentSize().testTag("np_shuffle_btn")) {
                        Icon(
                            Icons.Filled.Shuffle,
                            contentDescription = "Shuffle",
                            tint = if (playbackState.shuffleEnabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(54.dp).testTag("np_prev_btn")) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous song", modifier = Modifier.size(34.dp))
                    }
                    FilledIconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.size(68.dp).testTag("np_play_pause_btn"),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = accentColor),
                    ) {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(54.dp).testTag("np_next_btn")) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Next song", modifier = Modifier.size(34.dp))
                    }
                    IconButton(onClick = onCycleRepeat, modifier = Modifier.minimumInteractiveComponentSize().testTag("np_repeat_btn")) {
                        val icon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat
                        val active = playbackState.repeatMode != Player.REPEAT_MODE_OFF
                        Icon(
                            icon,
                            contentDescription = "Repeat mode",
                            tint = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Bottom Utility Bar (Speed, EQ, Sleep Timer, Queue)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.clickable { showSpeedDialog = true }.testTag("np_speed_btn"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.Speed, contentDescription = "Playback speed", modifier = Modifier.size(16.dp))
                            Text("${playbackState.playbackSpeed}x", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    IconButton(onClick = onOpenEqualizer, modifier = Modifier.testTag("np_eq_btn")) {
                        Icon(Icons.Filled.Equalizer, contentDescription = "Equalizer")
                    }

                    IconButton(onClick = onOpenSleepTimer, modifier = Modifier.testTag("np_sleep_btn")) {
                        Icon(
                            Icons.Filled.Bedtime,
                            contentDescription = "Sleep timer",
                            tint = if (playbackState.sleepTimerRemainingMs != null) accentColor else MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    IconButton(onClick = onOpenQueue, modifier = Modifier.testTag("np_queue_btn")) {
                        Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Playback queue")
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f, 3.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    speeds.forEach { spd ->
                        FilterChip(
                            selected = playbackState.playbackSpeed == spd,
                            onClick = { onSelectSpeed(spd); showSpeedDialog = false },
                            label = { Text("${spd}x") },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onSelectSpeed(1.0f); showSpeedDialog = false }) { Text("Reset 1.0x") }
            },
            dismissButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Close") }
            },
        )
    }
}
