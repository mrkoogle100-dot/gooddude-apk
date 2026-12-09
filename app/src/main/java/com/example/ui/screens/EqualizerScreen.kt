package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.player.EqualizerController
import com.example.player.EqualizerUiState
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    eqState: EqualizerUiState,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (String) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit,
    onVirtualizerChange: (Int) -> Unit,
    onLoudnessGainChange: (Int) -> Unit,
    onBalanceChange: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Audio Equalizer") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                TextButton(onClick = { onSelectPreset("Flat"); onBassBoostChange(0); onVirtualizerChange(0); onLoudnessGainChange(0); onBalanceChange(0f) }) {
                    Text("Reset")
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Master Equalizer", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (eqState.audioSessionId == 0) {
                                    "Play any song to bind live hardware audio session"
                                } else if (eqState.isSupported) {
                                    "${eqState.bandCount}-band DSP active (Session #${eqState.audioSessionId})"
                                } else {
                                    "Hardware EQ unavailable on this output device"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = eqState.isEnabled,
                            onCheckedChange = onToggleEnabled,
                            modifier = Modifier.testTag("eq_master_switch"),
                        )
                    }
                }
            }

            item {
                Text("Presets", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EqualizerController.BUILT_IN_PRESETS.keys.toList()) { preset ->
                        FilterChip(
                            selected = eqState.selectedPreset == preset,
                            onClick = { onSelectPreset(preset) },
                            label = { Text(preset) },
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Frequency Bands", style = MaterialTheme.typography.titleMedium)
                        eqState.bandLevelsMb.forEachIndexed { idx, levelMb ->
                            val freqHz = eqState.centerFreqsHz.getOrElse(idx) { 1000 }
                            val freqLabel = if (freqHz >= 1000) "${freqHz / 1000} kHz" else "$freqHz Hz"
                            val db = levelMb / 100f
                            Column {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(freqLabel, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        String.format(Locale.getDefault(), "%+.1f dB", db),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Slider(
                                    value = levelMb.toFloat(),
                                    onValueChange = { onBandLevelChange(idx, it.roundToInt()) },
                                    valueRange = eqState.minLevelMb.toFloat()..eqState.maxLevelMb.toFloat(),
                                    enabled = eqState.isEnabled,
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Audio Effects & Spatial", style = MaterialTheme.typography.titleMedium)

                        EffectSliderRow(
                            title = "Bass Boost",
                            valueText = if (eqState.bassBoostSupported) "${eqState.bassBoostStrength / 10}%" else "Unsupported on device",
                            value = eqState.bassBoostStrength.toFloat(),
                            range = 0f..1000f,
                            enabled = eqState.isEnabled && eqState.bassBoostSupported,
                            onValueChange = { onBassBoostChange(it.roundToInt()) },
                        )

                        EffectSliderRow(
                            title = "Virtualizer / Surround",
                            valueText = if (eqState.virtualizerSupported) "${eqState.virtualizerStrength / 10}%" else "Unsupported on device",
                            value = eqState.virtualizerStrength.toFloat(),
                            range = 0f..1000f,
                            enabled = eqState.isEnabled && eqState.virtualizerSupported,
                            onValueChange = { onVirtualizerChange(it.roundToInt()) },
                        )

                        EffectSliderRow(
                            title = "Preamp / Loudness Boost",
                            valueText = if (eqState.loudnessSupported) "+${eqState.loudnessGainMb / 100} dB" else "Unsupported on device",
                            value = eqState.loudnessGainMb.toFloat(),
                            range = 0f..1500f,
                            enabled = eqState.isEnabled && eqState.loudnessSupported,
                            onValueChange = { onLoudnessGainChange(it.roundToInt()) },
                        )

                        val balPct = (eqState.balance * 100).roundToInt()
                        val balText = when {
                            balPct == 0 -> "Center"
                            balPct < 0 -> "${-balPct}% Left"
                            else -> "${balPct}% Right"
                        }
                        EffectSliderRow(
                            title = "Channel Balance (L / R)",
                            valueText = balText,
                            value = eqState.balance,
                            range = -1f..1f,
                            enabled = true,
                            onValueChange = onBalanceChange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectSliderRow(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            enabled = enabled,
        )
    }
}
