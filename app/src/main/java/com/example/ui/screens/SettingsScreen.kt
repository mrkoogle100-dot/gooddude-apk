package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.FolderItem
import com.example.data.model.LibraryStats
import com.example.data.model.VisualizerStyle
import com.example.data.prefs.AppThemeId
import com.example.data.prefs.ArtworkShape
import com.example.data.prefs.CardStyle
import com.example.data.prefs.StartupTab
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserSettings
import com.example.ui.components.hasAudioPermission
import com.example.ui.components.hasNotificationPermission
import com.example.ui.components.openAppPermissionSettings
import com.example.ui.viewmodel.ToolsViewModel
import com.example.util.formatDuration
import com.example.util.formatFileSize
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    stats: LibraryStats,
    folders: List<FolderItem>,
    bannerMessage: String?,
    toolsVm: ToolsViewModel,
    onBack: () -> Unit,
    onRescanLibrary: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onClearSearchHistory: () -> Unit,
    onClearPlaybackHistory: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onDismissBanner: () -> Unit,
) {
    val context = LocalContext.current
    var showExcludedDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri: Uri? ->
        uri?.let { toolsVm.exportLibraryBackup(it) }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        uri?.let { toolsVm.restoreLibraryBackup(it) }
    }

    val customAccents = listOf(
        0xFF00E5FF, 0xFFFF6B6B, 0xFF34D399, 0xFFC084FC,
        0xFF60A5FA, 0xFFFB923C, 0xFFF472B6, 0xFFFACC15,
    )

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Settings") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            bannerMessage?.let { msg ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().clickable { onDismissBanner() },
                    ) {
                        Text(msg, modifier = Modifier.padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            // A. APPEARANCE SETTINGS
            item {
                SettingsSectionCard("A. Appearance & Themes") {
                    Text("Live Theme Presets (10 Themes)", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AppThemeId.entries) { theme ->
                            val selected = settings.themeId == theme
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(92.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(14.dp),
                                    )
                                    .background(Color(theme.bgHex))
                                    .clickable { toolsVm.setTheme(theme) }
                                    .padding(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color(if (theme == AppThemeId.CUSTOM) settings.customAccentColor else theme.accentHex)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = theme.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (theme == AppThemeId.LIGHT_MINIMAL) Color.Black else Color.White,
                                    maxLines = 2,
                                )
                            }
                        }
                    }

                    Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { toolsVm.setThemeMode(mode) },
                                label = { Text(mode.label) },
                            )
                        }
                    }

                    Text("Custom Accent Color", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        customAccents.forEach { argb ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(argb))
                                    .border(
                                        width = if (settings.customAccentColor == argb && settings.themeId == AppThemeId.CUSTOM) 2.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape,
                                    )
                                    .clickable { toolsVm.setCustomAccent(argb) },
                            )
                        }
                    }

                    Text("Card Style", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CardStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.cardStyle == style,
                                onClick = { toolsVm.setCardStyle(style) },
                                label = { Text(style.label) },
                            )
                        }
                    }

                    Text("Album Artwork Shape", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ArtworkShape.entries.forEach { shape ->
                            FilterChip(
                                selected = settings.artworkShape == shape,
                                onClick = { toolsVm.setArtworkShape(shape) },
                                label = { Text(shape.label) },
                            )
                        }
                    }

                    Text("Corner Radius: ${settings.cornerRadiusDp} dp", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.cornerRadiusDp.toFloat(),
                        onValueChange = { toolsVm.setCornerRadius(it.roundToInt()) },
                        valueRange = 4f..28f,
                    )

                    Text("Font Scale: ${(settings.fontScale * 100).roundToInt()}%", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.fontScale,
                        onValueChange = { toolsVm.setFontScale((it * 20).roundToInt() / 20f) },
                        valueRange = 0.85f..1.25f,
                    )

                    SettingSwitchRow("Animated UI", "Smooth transitions & vinyl animations", settings.animatedUi, toolsVm::setAnimatedUi)
                    SettingSwitchRow("Dynamic Artwork Colors", "Extract player palette from album art", settings.dynamicArtworkColors, toolsVm::setDynamicArtworkColors)
                }
            }

            // B. PLAYBACK SETTINGS
            item {
                SettingsSectionCard("B. Playback") {
                    Text("Default Playback Speed: ${settings.playbackSpeed}x", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                            FilterChip(
                                selected = settings.playbackSpeed == spd,
                                onClick = { onSelectSpeed(spd) },
                                label = { Text("${spd}x") },
                            )
                        }
                    }
                    Text("Crossfade: ${if (settings.crossfadeSeconds == 0) "Off" else "${settings.crossfadeSeconds}s"}", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.crossfadeSeconds.toFloat(),
                        onValueChange = { toolsVm.setCrossfade(it.roundToInt()) },
                        valueRange = 0f..12f,
                    )
                    Text("Seek Interval: ${settings.seekIntervalSeconds}s", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15, 30).forEach { sec ->
                            FilterChip(
                                selected = settings.seekIntervalSeconds == sec,
                                onClick = { toolsVm.setSeekInterval(sec) },
                                label = { Text("${sec}s") },
                            )
                        }
                    }
                    SettingSwitchRow("Gapless Playback", "Seamless transitions between album tracks", settings.gaplessPlayback, toolsVm::setGapless)
                    SettingSwitchRow("Skip Silence", "Trim silent passages during playback", settings.skipSilence, toolsVm::setSkipSilence)
                    SettingSwitchRow("Resume Last Playback", "Restore last queue after app restart", settings.resumeLastPlayback, toolsVm::setResumeLast)
                    SettingSwitchRow("Remember Playback Position", "Save timestamp within current track", settings.rememberPosition, toolsVm::setRememberPos)
                    SettingSwitchRow("Audio Focus Management", "Duck or pause during calls & notifications", settings.audioFocusEnabled, toolsVm::setAudioFocus)
                    SettingSwitchRow("Pause on Headphone Disconnect", "Auto pause when unplugged", settings.pauseOnHeadphoneDisconnect, toolsVm::setPauseDisconnect)
                    SettingSwitchRow("Resume on Headphone Connect", "Auto resume when wired headset connects", settings.resumeOnHeadphoneConnect, toolsVm::setResumeConnect)
                    SettingSwitchRow("Volume Normalization", "Apply gentle loudness stabilization", settings.volumeNormalization, toolsVm::setVolumeNorm)
                }
            }

            // C. AUDIO & VISUALIZER SETTINGS
            item {
                SettingsSectionCard("C. Audio & Visualizer") {
                    Button(onClick = onOpenEqualizer, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Built-in Audio Equalizer & Effects")
                    }
                    SettingSwitchRow("Enable Audio Visualizer", "Animated spectrum on Now Playing", settings.visualizerEnabled, toolsVm::setVisualizerEnabled)
                    Text("Visualizer Style", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VisualizerStyle.entries.forEach { st ->
                            FilterChip(
                                selected = settings.visualizerStyle == st.name,
                                onClick = { toolsVm.setVisualizerStyle(st.name) },
                                label = { Text(st.label) },
                            )
                        }
                    }
                }
            }

            // D. LIBRARY SETTINGS
            item {
                SettingsSectionCard("D. Music Library & Scanner") {
                    SettingSwitchRow("Automatic Scanning on Launch", "Detect new and deleted songs automatically", settings.autoScanOnLaunch, toolsVm::setAutoScan)
                    SettingSwitchRow("Scan Internal Storage", "Include primary internal device audio", settings.scanInternalStorage, toolsVm::setScanInternal)
                    SettingSwitchRow("Scan External Storage", "Include accessible SD card volumes", settings.scanExternalStorage, toolsVm::setScanExternal)

                    Text("Ignore Tracks Shorter Than: ${settings.ignoreShortAudioSec}s", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.ignoreShortAudioSec.toFloat(),
                        onValueChange = { toolsVm.setIgnoreShortSec(it.roundToInt()) },
                        valueRange = 0f..60f,
                    )
                    Text("Ignore Files Smaller Than: ${settings.ignoreSmallFilesKb} KB", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.ignoreSmallFilesKb.toFloat(),
                        onValueChange = { toolsVm.setIgnoreSmallKb(it.roundToInt()) },
                        valueRange = 0f..500f,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showExcludedDialog = true }, modifier = Modifier.weight(1f)) {
                            Text("Excluded (${settings.excludedFolders.size})")
                        }
                        Button(onClick = onRescanLibrary, modifier = Modifier.weight(1f)) {
                            Text("Rescan Now")
                        }
                    }
                    Text(
                        "Stats: ${stats.totalSongs} tracks • ${stats.totalAlbums} albums • ${formatDuration(stats.totalDurationMs)} • ${formatFileSize(stats.totalSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // E. LYRICS SETTINGS
            item {
                SettingsSectionCard("E. Lyrics") {
                    SettingSwitchRow("Enable Lyrics", "Load embedded & .lrc lyrics", settings.lyricsEnabled, toolsVm::setLyricsEnabled)
                    SettingSwitchRow("Auto Scroll", "Follow synced lyric timestamps", settings.lyricsAutoScroll, toolsVm::setLyricsAutoScroll)
                    SettingSwitchRow("Highlight Current Line", "Emphasize active lyric line", settings.lyricsHighlightLine, toolsVm::setLyricsHighlight)
                    Text("Lyrics Font Size: ${settings.lyricsFontSizeSp} sp", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.lyricsFontSizeSp.toFloat(),
                        onValueChange = { toolsVm.setLyricsFontSize(it.roundToInt()) },
                        valueRange = 14f..32f,
                    )
                    Text("Default Sync Offset: ${settings.lyricsDefaultOffsetMs} ms", style = MaterialTheme.typography.bodySmall)
                    Slider(
                        value = settings.lyricsDefaultOffsetMs.toFloat(),
                        onValueChange = { toolsVm.setLyricsDefaultOffset((it / 100f).roundToInt() * 100L) },
                        valueRange = -5000f..5000f,
                    )
                }
            }

            // F. NOTIFICATION SETTINGS
            item {
                SettingsSectionCard("F. Notification & Lock Screen") {
                    SettingSwitchRow("Playback Notification", "Show persistent media controls", settings.showPlaybackNotification, toolsVm::setShowNotification)
                    SettingSwitchRow("Notification Artwork", "Display album art in media shade", settings.showNotificationArtwork, toolsVm::setShowNotificationArt)
                    SettingSwitchRow("Lock Screen Controls", "Allow skip & play/pause when locked", settings.showLockScreenControls, toolsVm::setShowLockScreen)
                }
            }

            // G. STORAGE & MAINTENANCE
            item {
                SettingsSectionCard("G. Storage & Maintenance") {
                    Button(onClick = onOpenDuplicates, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Duplicate Audio File Detector")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { exportBackupLauncher.launch("pulsewave_backup.json") }, modifier = Modifier.weight(1f)) {
                            Text("Export Backup")
                        }
                        OutlinedButton(onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.weight(1f)) {
                            Text("Restore Backup")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = toolsVm::clearCache, modifier = Modifier.weight(1f)) {
                            Text("Clear Cache")
                        }
                        OutlinedButton(onClick = onClearSearchHistory, modifier = Modifier.weight(1f)) {
                            Text("Clear Searches")
                        }
                    }
                    OutlinedButton(onClick = onClearPlaybackHistory, modifier = Modifier.fillMaxWidth()) {
                        Text("Clear Playback History")
                    }
                }
            }

            // H. PRIVACY & PERMISSIONS
            item {
                val audioGranted = hasAudioPermission(context)
                val notifGranted = hasNotificationPermission(context)
                SettingsSectionCard("H. Privacy & Permissions") {
                    Text(
                        "Audio Access: ${if (audioGranted) "Granted" else "Denied"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (audioGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    )
                    Text(
                        "Notification Permission: ${if (notifGranted) "Granted" else "Not Granted"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (notifGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "PulseWave processes all audio files, hashes, playlists, and lyrics strictly on-device. No personal data or audio leaves your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = { openAppPermissionSettings(context) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Manage Android Permissions")
                    }
                }
            }

            // I. GENERAL SETTINGS
            item {
                SettingsSectionCard("I. General & About") {
                    Text("Startup Tab", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StartupTab.entries.forEach { tab ->
                            FilterChip(
                                selected = settings.startupTab == tab,
                                onClick = { toolsVm.setStartupTab(tab) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                    Text("Language", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en" to "English", "ur" to "Urdu", "hi" to "Hindi", "es" to "Spanish", "ar" to "Arabic").forEach { (code, name) ->
                            FilterChip(
                                selected = settings.languageCode == code,
                                onClick = { toolsVm.setLanguageCode(code) },
                                label = { Text(name) },
                            )
                        }
                    }
                    SettingSwitchRow("Haptic Feedback", "Subtle touch vibration on player actions", settings.hapticFeedback, toolsVm::setHapticFeedback)
                    SettingSwitchRow("Keep Screen Awake", "Prevent sleep while PulseWave is open", settings.keepScreenAwake, toolsVm::setKeepScreenAwake)
                    OutlinedButton(onClick = { showResetDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Reset All Settings to Defaults")
                    }
                    HorizontalDivider()
                    Text("PulseWave Pro Offline Audio Player • Version 1.0.0", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showExcludedDialog) {
        AlertDialog(
            onDismissRequest = { showExcludedDialog = false },
            title = { Text("Exclude Folders from Scan") },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(folders, key = { it.path }) { folder ->
                        val excluded = folder.path in settings.excludedFolders
                        ListItem(
                            headlineContent = { Text(folder.name) },
                            supportingContent = { Text(folder.path) },
                            trailingContent = {
                                Switch(
                                    checked = excluded,
                                    onCheckedChange = { toolsVm.toggleExcludedFolder(folder.path) },
                                )
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showExcludedDialog = false; onRescanLibrary() }) {
                    Text("Apply & Rescan")
                }
            },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Settings?") },
            text = { Text("Restore all appearance, playback, equalizer, and library settings to defaults?") },
            confirmButton = {
                TextButton(onClick = { toolsVm.resetAllSettings(); showResetDialog = false }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
