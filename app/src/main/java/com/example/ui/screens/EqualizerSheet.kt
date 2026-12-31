package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AudioEffectsUiState
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryIconBadge
import com.example.ui.theme.LuxuryTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerSheet(
    effectsState: AudioEffectsUiState,
    reverbPresetNames: List<String>,
    onEqEnabledChange: (Boolean) -> Unit,
    onBandLevelChange: (Int, Short) -> Unit,
    onPresetSelected: (Int) -> Unit,
    onBassBoostChange: (Short) -> Unit,
    onVirtualizerChange: (Short) -> Unit,
    onReverbPresetChange: (Short) -> Unit,
    onDismiss: () -> Unit
) {
    val lux = LuxuryTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LuxuryIconBadge(Icons.Rounded.Equalizer, useGold = true, size = 44.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Audio Studio", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Hardware Equalizer & FX",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close audio studio")
                }
            }

            if (!effectsState.statusNote.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(lux.gold.copy(alpha = 0.12f))
                        .border(1.dp, lux.gold.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = lux.gold)
                    Text(
                        text = effectsState.statusNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Equalizer Card
            LuxuryCard(highlighted = effectsState.eqEnabled, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Equalizer", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (effectsState.eqSupported) "${effectsState.eqBandFreqsHz.size}-Band live processor"
                                else "Not supported until audio starts or unavailable on device hardware",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = effectsState.eqEnabled,
                            enabled = effectsState.eqSupported,
                            onCheckedChange = onEqEnabledChange,
                            colors = SwitchDefaults.colors(checkedTrackColor = lux.gold)
                        )
                    }

                    if (effectsState.eqSupported) {
                        if (effectsState.eqPresets.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(effectsState.eqPresets) { preset ->
                                    FilterChip(
                                        selected = effectsState.selectedPresetIndex == preset.id,
                                        onClick = { onPresetSelected(preset.id) },
                                        label = { Text(preset.name) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }

                        effectsState.eqBandFreqsHz.forEachIndexed { idx, hz ->
                            val levelMb = effectsState.eqBandLevelsMb.getOrElse(idx) { 0 }
                            val label = if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz"
                            val dbText = String.format("%+.1f dB", levelMb / 100f)

                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                    Text(dbText, style = MaterialTheme.typography.labelMedium, color = lux.gold)
                                }
                                Slider(
                                    value = levelMb.toFloat(),
                                    onValueChange = { onBandLevelChange(idx, it.toInt().toShort()) },
                                    valueRange = effectsState.eqMinLevelMb.toFloat()..effectsState.eqMaxLevelMb.toFloat(),
                                    enabled = effectsState.eqEnabled,
                                    colors = SliderDefaults.colors(
                                        thumbColor = lux.gold,
                                        activeTrackColor = lux.purpleGlow
                                    )
                                )
                            }
                        }
                    } else {
                        UnsupportedEffectNote("Start playing a track to bind the Equalizer. If this remains disabled, your device audio engine does not expose a hardware Equalizer.")
                    }
                }
            }

            // Bass Boost
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Bass Boost", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (effectsState.bassBoostSupported) "${effectsState.bassBoostStrength / 10}%" else "Unavailable",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (effectsState.bassBoostSupported) lux.gold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (effectsState.bassBoostSupported) {
                        Slider(
                            value = effectsState.bassBoostStrength.toFloat(),
                            onValueChange = { onBassBoostChange(it.toInt().toShort()) },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(thumbColor = lux.gold, activeTrackColor = lux.gold)
                        )
                    } else {
                        UnsupportedEffectNote("Hardware Bass Boost is not supported on this device's active audio output.")
                    }
                }
            }

            // Virtualizer
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("3D Virtualizer", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (effectsState.virtualizerSupported) "${effectsState.virtualizerStrength / 10}%" else "Unavailable",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (effectsState.virtualizerSupported) lux.gold else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (effectsState.virtualizerSupported) {
                        Slider(
                            value = effectsState.virtualizerStrength.toFloat(),
                            onValueChange = { onVirtualizerChange(it.toInt().toShort()) },
                            valueRange = 0f..1000f,
                            colors = SliderDefaults.colors(thumbColor = lux.orchid, activeTrackColor = lux.purpleGlow)
                        )
                    } else {
                        UnsupportedEffectNote("Spatial Virtualizer is not exposed by this device's audio hardware.")
                    }
                }
            }

            // Reverb
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Preset Reverb", style = MaterialTheme.typography.titleMedium)
                    if (effectsState.reverbSupported) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(reverbPresetNames.indices.toList()) { idx ->
                                FilterChip(
                                    selected = effectsState.reverbPreset.toInt() == idx,
                                    onClick = { onReverbPresetChange(idx.toShort()) },
                                    label = { Text(reverbPresetNames[idx]) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    } else {
                        UnsupportedEffectNote("Preset Reverb is not supported by this device's audio hardware.")
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun UnsupportedEffectNote(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(10.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
