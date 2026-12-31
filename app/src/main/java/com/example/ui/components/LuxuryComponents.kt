package com.example.ui.components

import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.ChampagneWhite
import com.example.ui.theme.LuxuryTheme
import java.util.Locale

@Composable
fun LuxuryCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val lux = LuxuryTheme.colors
    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            listOf(
                lux.gold.copy(alpha = 0.72f),
                lux.purpleGlow.copy(alpha = 0.55f),
                lux.goldDeep.copy(alpha = 0.35f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                lux.goldBorder,
                lux.purpleBorder,
                Color.Transparent
            )
        )
    }

    val containerColor = if (highlighted) {
        MaterialTheme.colorScheme.surfaceVariant
    } else {
        MaterialTheme.colorScheme.surface
    }

    val baseModifier = modifier
        .clip(shape)
        .border(BorderStroke(1.dp, borderBrush), shape)

    Surface(
        modifier = if (onClick != null) baseModifier.clickable(onClick = onClick) else baseModifier,
        shape = shape,
        color = containerColor,
        tonalElevation = if (highlighted) 4.dp else 1.dp,
        content = content
    )
}

@Composable
fun LuxuryIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    iconSize: Dp = 24.dp,
    useGold: Boolean = false,
    tintOverride: Color? = null
) {
    val lux = LuxuryTheme.colors
    val gradient = if (useGold) lux.goldGradient else lux.purpleGradient
    val iconColor = tintOverride ?: if (useGold) Color(0xFF1A1002) else Color.White
    val rimColor = if (useGold) lux.goldBright.copy(alpha = 0.65f) else lux.gold.copy(alpha = 0.45f)

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(14.dp),
                ambientColor = if (useGold) lux.gold else lux.purpleGlow,
                spotColor = if (useGold) lux.gold else lux.purpleGlow
            )
            .clip(RoundedCornerShape(14.dp))
            .background(gradient)
            .border(1.dp, rimColor, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun GlowingPlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 68.dp,
    useGoldFill: Boolean = true,
    testTag: String = "play_pause_button"
) {
    val lux = LuxuryTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 450f),
        label = "play_scale"
    )

    val pulseTransition = rememberInfiniteTransition(label = "glow_pulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = if (isPlaying) 0.35f else 0.18f,
        targetValue = if (isPlaying) 0.72f else 0.32f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )

    val glowColor = if (useGoldFill) lux.purpleGlow else lux.gold
    val fillBrush = if (useGoldFill) lux.goldGradient else lux.purpleGradient
    val iconTint = if (useGoldFill) Color(0xFF1A1002) else Color.White

    Box(
        modifier = modifier
            .size(size)
            .scale(scale)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = glowAlpha), Color.Transparent),
                        radius = this.size.maxDimension * 0.85f
                    )
                )
            }
            .clip(CircleShape)
            .background(fillBrush)
            .border(
                width = 1.5.dp,
                color = if (useGoldFill) lux.goldBright.copy(alpha = 0.9f) else lux.gold.copy(alpha = 0.75f),
                shape = CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = iconTint,
            modifier = Modifier.size(size * 0.52f)
        )
    }
}

@Composable
fun LuxurySectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = lux.gold
                )
            }
        }
    }
}

@Composable
fun MediaArtwork(
    artworkUri: Uri?,
    isVideo: Boolean,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    isPlayingIndicator: Boolean = false
) {
    val lux = LuxuryTheme.colors
    val context = LocalContext.current
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(lux.heroStart, MaterialTheme.colorScheme.surfaceVariant)
                )
            )
            .border(1.dp, lux.goldBorder, shape),
        contentAlignment = Alignment.Center
    ) {
        if (artworkUri != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(artworkUri)
                    .crossfade(true)
                    .build(),
                contentDescription = if (isVideo) "Video thumbnail" else "Album artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                error = {
                    FallbackArtworkIcon(isVideo = isVideo)
                },
                loading = {
                    FallbackArtworkIcon(isVideo = isVideo)
                }
            )
        } else {
            FallbackArtworkIcon(isVideo = isVideo)
        }

        if (isPlayingIndicator) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = "Now playing",
                    tint = lux.gold,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun FallbackArtworkIcon(isVideo: Boolean) {
    val lux = LuxuryTheme.colors
    Icon(
        imageVector = if (isVideo) Icons.Rounded.Videocam else Icons.Rounded.MusicNote,
        contentDescription = null,
        tint = lux.gold.copy(alpha = 0.78f),
        modifier = Modifier.size(26.dp)
    )
}

@Composable
fun PermissionBannerCard(
    title: String,
    message: String,
    onGrantClick: () -> Unit,
    onPickFileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors
    LuxuryCard(
        modifier = modifier.fillMaxWidth(),
        highlighted = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(lux.heroStart.copy(alpha = 0.85f), MaterialTheme.colorScheme.surface)
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LuxuryIconBadge(
                    icon = Icons.Rounded.FolderOpen,
                    useGold = true,
                    size = 44.dp,
                    iconSize = 22.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = ChampagneWhite
                    )
                    Text(
                        text = "Scan local songs & HD videos",
                        style = MaterialTheme.typography.bodySmall,
                        color = lux.gold
                    )
                }
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = ChampagneWhite.copy(alpha = 0.82f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGrantClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = lux.gold,
                        contentColor = Color(0xFF1A1002)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("grant_permission_button")
                ) {
                    Text("Grant Access", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onPickFileClick,
                    border = BorderStroke(1.dp, lux.gold.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ChampagneWhite),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("pick_file_button")
                ) {
                    Text("Pick File")
                }
            }
        }
    }
}

@Composable
fun EmptyLibraryView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onRefresh: () -> Unit,
    onPickFile: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lux = LuxuryTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LuxuryIconBadge(
            icon = icon,
            size = 76.dp,
            iconSize = 36.dp,
            useGold = false
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onRefresh,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("empty_refresh_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Refresh")
            }
            if (onPickFile != null) {
                OutlinedButton(
                    onClick = onPickFile,
                    border = BorderStroke(1.dp, lux.gold.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = lux.gold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.testTag("empty_pick_file_button")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick File")
                }
            }
        }
    }
}

object FormatUtils {
    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0:00"
        val totalSeconds = ms / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun formatSpeed(speed: Float): String {
        val cleaned = String.format(Locale.US, "%.2f", speed)
            .trimEnd('0')
            .trimEnd('.')
        return "${cleaned}x"
    }
}
