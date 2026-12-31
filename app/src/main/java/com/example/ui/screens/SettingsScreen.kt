package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Nightlight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.data.model.DashboardItemId
import com.example.data.model.RotationPreference
import com.example.data.model.SubtitleColorOption
import com.example.data.prefs.UserPreferences
import com.example.ui.components.FormatUtils
import com.example.ui.components.LuxuryCard
import com.example.ui.components.LuxuryIconBadge
import com.example.ui.components.LuxurySectionHeader
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LuxuryTheme

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    hasAudioPermission: Boolean,
    hasVideoPermission: Boolean,
    hasNotificationPermission: Boolean,
    sleepTimerRemainingSec: Int?,
    onThemeChange: (AppThemeMode) -> Unit,
    onNightModeToggle: (Boolean) -> Unit,
    onNightDimChange: (Float) -> Unit,
    onNightWarmChange: (Float) -> Unit,
    onOpenEqualizer: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onSleepTimerStart: (Int) -> Unit,
    onSleepTimerCancel: () -> Unit,
    onRotationChange: (RotationPreference) -> Unit,
    onSubtitleStyleChange: (Float, SubtitleColorOption, Float) -> Unit,
    onResumePlaybackToggle: (Boolean) -> Unit,
    onBgVideoAudioToggle: (Boolean) -> Unit,
    onMoveDashboardItem: (DashboardItemId, Boolean) -> Unit,
    onToggleDashboardItem: (DashboardItemId) -> Unit,
    onResetDashboard: () -> Unit,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors
    var showCustomizeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(lux.screenGradient),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Personalize your luxury audio & cinema studio",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Theme Selector
        item {
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsRowHeader(Icons.Rounded.Palette, "Theme", prefs.themeMode.label, useGold = true)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppThemeMode.entries) { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(mode.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // Night Mode
        item {
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SettingsRowHeader(
                            Icons.Rounded.Nightlight,
                            "Night Mode",
                            "Dim & warm eye-comfort overlay",
                            useGold = false,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = prefs.nightModeEnabled,
                            onCheckedChange = onNightModeToggle,
                            colors = SwitchDefaults.colors(checkedTrackColor = lux.gold)
                        )
                    }
                    if (prefs.nightModeEnabled) {
                        Text(
                            "Screen Dimness: ${(prefs.nightDimAlpha * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = prefs.nightDimAlpha,
                            onValueChange = onNightDimChange,
                            valueRange = 0f..0.6f,
                            colors = SliderDefaults.colors(thumbColor = lux.gold, activeTrackColor = lux.purpleGlow)
                        )
                        Text(
                            "Warm Amber Tint: ${(prefs.nightWarmTintAlpha * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = prefs.nightWarmTintAlpha,
                            onValueChange = onNightWarmChange,
                            valueRange = 0f..0.38f,
                            colors = SliderDefaults.colors(thumbColor = lux.gold, activeTrackColor = lux.gold)
                        )
                    }
                }
            }
        }

        // Equalizer & Audio Effects
        item {
            LuxuryCard(
                highlighted = true,
                onClick = onOpenEqualizer,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_equalizer_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SettingsRowHeader(
                        Icons.Rounded.Equalizer,
                        "Equalizer & Audio Effects",
                        "5-Band EQ, Bass Boost, Virtualizer & Reverb",
                        useGold = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text("Open", color = lux.gold, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Playback Speed & Toggles
        item {
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsRowHeader(
                        Icons.Rounded.Speed,
                        "Default Playback Speed",
                        FormatUtils.formatSpeed(prefs.defaultPlaybackSpeed),
                        useGold = false
                    )
                    val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(speeds) { speed ->
                            FilterChip(
                                selected = kotlin.math.abs(prefs.defaultPlaybackSpeed - speed) < 0.01f,
                                onClick = { onSpeedChange(speed) },
                                label = { Text(FormatUtils.formatSpeed(speed)) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Resume Playback", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Continue videos from your last timestamp",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = prefs.resumePlaybackEnabled, onCheckedChange = onResumePlaybackToggle)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Background Video Audio", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Keep video audio playing when minimized",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = prefs.backgroundVideoAudioEnabled, onCheckedChange = onBgVideoAudioToggle)
                    }
                }
            }
        }

        // Sleep Timer
        item {
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val subtitle = if (sleepTimerRemainingSec != null) {
                        "Active: ${FormatUtils.formatDuration(sleepTimerRemainingSec * 1000L)} remaining"
                    } else "Auto-pause playback with gentle fade"
                    SettingsRowHeader(Icons.Rounded.Bedtime, "Sleep Timer", subtitle, useGold = false)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val presets = listOf(10, 15, 30, 45, 60, 90)
                        items(presets) { min ->
                            FilterChip(
                                selected = false,
                                onClick = { onSleepTimerStart(min) },
                                label = { Text("${min}m") }
                            )
                        }
                        if (sleepTimerRemainingSec != null) {
                            item {
                                FilterChip(
                                    selected = true,
                                    onClick = onSleepTimerCancel,
                                    label = { Text("Cancel") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = lux.danger,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Screen Rotation
        item {
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsRowHeader(
                        Icons.Rounded.ScreenRotation,
                        "Screen Rotation",
                        prefs.rotationPreference.label,
                        useGold = false
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(RotationPreference.entries) { rot ->
                            FilterChip(
                                selected = prefs.rotationPreference == rot,
                                onClick = { onRotationChange(rot) },
                                label = { Text(rot.label) }
                            )
                        }
                    }
                }
            }
        }

        // Subtitle Settings
        item {
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsRowHeader(
                        Icons.Rounded.Subtitles,
                        "Subtitle Settings",
                        "${prefs.subtitleFontSizeSp.toInt()}sp • ${prefs.subtitleColor.label}",
                        useGold = false
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF141418))
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sample Subtitle Preview",
                            fontSize = prefs.subtitleFontSizeSp.sp,
                            color = Color(prefs.subtitleColor.colorArgb),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = prefs.subtitleBgOpacity))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text("Font Size: ${prefs.subtitleFontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = prefs.subtitleFontSizeSp,
                        onValueChange = { onSubtitleStyleChange(it, prefs.subtitleColor, prefs.subtitleBgOpacity) },
                        valueRange = 12f..28f
                    )
                    Text("Background Opacity: ${(prefs.subtitleBgOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = prefs.subtitleBgOpacity,
                        onValueChange = { onSubtitleStyleChange(prefs.subtitleFontSizeSp, prefs.subtitleColor, it) },
                        valueRange = 0f..0.95f
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SubtitleColorOption.entries) { colorOpt ->
                            FilterChip(
                                selected = prefs.subtitleColor == colorOpt,
                                onClick = {
                                    onSubtitleStyleChange(prefs.subtitleFontSizeSp, colorOpt, prefs.subtitleBgOpacity)
                                },
                                label = { Text(colorOpt.label) }
                            )
                        }
                    }
                }
            }
        }

        // Customise Dashboard Items
        item {
            LuxuryCard(
                onClick = { showCustomizeDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_customize_dashboard")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SettingsRowHeader(
                        Icons.Rounded.DashboardCustomize,
                        "Customise Dashboard Items",
                        "Reorder or hide Home studio cards",
                        useGold = true,
                        modifier = Modifier.weight(1f)
                    )
                    Text("Edit", color = lux.gold, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Storage & Notification Permissions
        item {
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SettingsRowHeader(
                        Icons.Rounded.FolderOpen,
                        "Storage & Media Permissions",
                        "Required for automatic MediaStore scanning",
                        useGold = false
                    )
                    PermissionStatusLine("Audio Library", hasAudioPermission)
                    PermissionStatusLine("Video Library", hasVideoPermission)
                    PermissionStatusLine("Notifications", hasNotificationPermission)
                    if (!hasAudioPermission || !hasVideoPermission || !hasNotificationPermission) {
                        Button(
                            onClick = onRequestPermissions,
                            colors = ButtonDefaults.buttonColors(containerColor = lux.gold, contentColor = Color(0xFF1A1002)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Grant Missing Permissions")
                        }
                    }
                }
            }
        }

        // About App & Version
        item {
            LuxuryCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_brand_crown),
                        contentDescription = "Premium Music Player",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, lux.gold, RoundedCornerShape(14.dp))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Premium Music Player",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                            style = MaterialTheme.typography.bodySmall,
                            color = lux.gold
                        )
                        Text(
                            text = "Powered by AndroidX Media3 ExoPlayer • Package: ${BuildConfig.APPLICATION_ID}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showCustomizeDialog) {
        AlertDialog(
            onDismissRequest = { showCustomizeDialog = false },
            title = { Text("Customise Dashboard") },
            text = {
                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(prefs.dashboardOrder, key = { it.name }) { itemId ->
                        val hidden = itemId in prefs.hiddenDashboardItems
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    itemId.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (hidden) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(onClick = { onMoveDashboardItem(itemId, true) }) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onMoveDashboardItem(itemId, false) }) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onToggleDashboardItem(itemId) }) {
                                Icon(
                                    if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (hidden) "Show" else "Hide",
                                    tint = if (hidden) MaterialTheme.colorScheme.onSurfaceVariant else lux.gold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showCustomizeDialog = false }) { Text("Done") }
            },
            dismissButton = {
                OutlinedButton(onClick = onResetDashboard) { Text("Reset") }
            }
        )
    }
}

@Composable
private fun SettingsRowHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    useGold: Boolean,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        LuxuryIconBadge(icon = icon, size = 40.dp, iconSize = 20.dp, useGold = useGold)
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PermissionStatusLine(label: String, granted: Boolean) {
    val lux = LuxuryTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (granted) lux.success else lux.gold,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                if (granted) "Granted" else "Not granted",
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) lux.success else lux.gold
            )
        }
    }
}
