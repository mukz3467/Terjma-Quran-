package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.captions.SubtitleParser
import com.example.data.local.CaptionStyleEntity
import com.example.ui.theme.CaptionAccentSwatches
import com.example.ui.theme.CaptionBoxColorSwatches
import com.example.ui.theme.CaptionColorSwatches
import java.util.Locale
import kotlin.math.roundToLong

private fun parseHexColorArgb(input: String): Long? {
    val cleaned = input.trim().removePrefix("#").uppercase(Locale.US)
    return when (cleaned.length) {
        6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it }
        8 -> cleaned.toLongOrNull(16)
        else -> null
    }
}

private fun formatOffsetSec(offsetMs: Long): String {
    val sec = offsetMs / 1000f
    return when {
        offsetMs > 0L -> String.format(Locale.US, "+%.1fs", sec)
        offsetMs < 0L -> String.format(Locale.US, "%.1fs", sec)
        else -> "0.0s"
    }
}

/**
 * Interactive Voice-to-Caption Sync Offset Card.
 * Fixes captions appearing before the narrator's voice by letting users delay (+) or advance (-)
 * the entire Surah with instant feedback in both live player AND exported MP4 videos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptionVoiceSyncCard(
    captionStyle: CaptionStyleEntity,
    currentAudioPosMs: Long,
    firstCaptionStartMs: Long?,
    isPlaying: Boolean,
    onUpdateOffset: (Long) -> Unit,
    onBakeShiftToTimestamps: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val offsetMs = captionStyle.syncOffsetMs
    val statusHint = when {
        offsetMs > 0L -> "Text delayed ${formatOffsetSec(offsetMs)} (waits for voice)"
        offsetMs < 0L -> "Text advanced ${formatOffsetSec(offsetMs)} (shows earlier)"
        else -> "Auto-aligned with intro pause"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Sync, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Voice Sync Timing", style = MaterialTheme.typography.titleMedium)
                        Text(statusHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Text(
                    text = formatOffsetSec(offsetMs),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (firstCaptionStartMs != null) {
                Text(
                    text = "Voice: ${SubtitleParser.formatTimeMs(currentAudioPosMs)}${if (isPlaying) " (Playing)" else ""} • First line starts at ${SubtitleParser.formatTimeMs((firstCaptionStartMs + offsetMs).coerceAtLeast(0L))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = "Text pehle a raha ho to +0.5s ya +1.0s dabayein (text voice ke baad ayega).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Slider(
                value = offsetMs.toFloat().coerceIn(-6000f, 15000f),
                onValueChange = { raw ->
                    val snapped = ((raw / 100f).roundToLong() * 100L).coerceIn(-6000L, 15000L)
                    onUpdateOffset(snapped)
                },
                valueRange = -6000f..15000f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("caption_sync_offset_slider")
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(-1000L to "-1.0s", -500L to "-0.5s", 500L to "+0.5s", 1000L to "+1.0s", 2000L to "+2.0s").forEach { (delta, label) ->
                    OutlinedButton(
                        onClick = { onUpdateOffset((offsetMs + delta).coerceIn(-6000L, 15000L)) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("sync_nudge_$label")
                    ) {
                        Text(label, style = MaterialTheme.typography.labelSmall)
                    }
                }
                OutlinedButton(
                    onClick = { onUpdateOffset(0L) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("sync_reset_btn")
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset sync", modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", style = MaterialTheme.typography.labelSmall)
                }
            }

            if (offsetMs != 0L) {
                Button(
                    onClick = { onBakeShiftToTimestamps(offsetMs) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bake_sync_offset_btn")
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save ${formatOffsetSec(offsetMs)} Into All Line Timestamps")
                }
            }
        }
    }
}

/**
 * Full Urdu Auto-Caption Color, Gradient, Glow/Accent, Backdrop & Outline Customizer.
 * Reused inside both CaptionEditorScreen and CaptionStyleLibrarySheet Colors tab.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptionColorCustomizerContent(
    style: CaptionStyleEntity,
    onStyleChange: (CaptionStyleEntity) -> Unit,
    onApplyColorsToAllSurahs: ((CaptionStyleEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isGradient = (style.colorArgb and 0xFFFFFFL) != (style.secondaryColorArgb and 0xFFFFFFL)
    var hexInput by remember(style.colorArgb) {
        mutableStateOf(String.format(Locale.US, "#%06X", style.colorArgb and 0xFFFFFFL))
    }
    var hexError by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Fill mode toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text("Text Fill", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.weight(1f))
            FilterChip(
                selected = !isGradient,
                onClick = { onStyleChange(style.copy(secondaryColorArgb = style.colorArgb)) },
                label = { Text("Solid") },
                modifier = Modifier.testTag("cap_color_mode_solid")
            )
            FilterChip(
                selected = isGradient,
                onClick = {
                    val alt = if (style.colorArgb == 0xFFFFFFFFL) 0xFFFFD84DL else 0xFFFFFFFFL
                    onStyleChange(style.copy(secondaryColorArgb = alt))
                },
                label = { Text("Gradient") },
                modifier = Modifier.testTag("cap_color_mode_gradient")
            )
        }

        // Primary font color swatches
        Text(
            if (isGradient) "Top Gradient Color" else "Font Color",
            style = MaterialTheme.typography.labelLarge
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CaptionColorSwatches.forEach { (argb, label) ->
                val selected = (style.colorArgb and 0xFFFFFFL) == (argb and 0xFFFFFFL)
                ColorCircleSwatch(
                    colorArgb = argb,
                    selected = selected,
                    contentDesc = label,
                    onClick = {
                        onStyleChange(
                            if (isGradient) style.copy(colorArgb = argb)
                            else style.copy(colorArgb = argb, secondaryColorArgb = argb)
                        )
                    }
                )
            }
        }

        // Secondary gradient color swatches
        if (isGradient) {
            Text("Bottom Gradient Color", style = MaterialTheme.typography.labelLarge)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CaptionColorSwatches.forEach { (argb, label) ->
                    val selected = (style.secondaryColorArgb and 0xFFFFFFL) == (argb and 0xFFFFFFL)
                    ColorCircleSwatch(
                        colorArgb = argb,
                        selected = selected,
                        contentDesc = "Gradient bottom $label",
                        onClick = { onStyleChange(style.copy(secondaryColorArgb = argb)) }
                    )
                }
            }
        }

        // Custom Hex Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = hexInput,
                onValueChange = {
                    hexInput = it
                    hexError = false
                },
                label = { Text("Custom Hex (e.g. #FFD84D)") },
                isError = hexError,
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cap_custom_hex_input")
            )
            Button(
                onClick = {
                    val parsed = parseHexColorArgb(hexInput)
                    if (parsed != null) {
                        onStyleChange(
                            if (isGradient) style.copy(colorArgb = parsed)
                            else style.copy(colorArgb = parsed, secondaryColorArgb = parsed)
                        )
                        hexError = false
                    } else {
                        hexError = true
                    }
                },
                modifier = Modifier.testTag("cap_custom_hex_apply")
            ) {
                Text("Apply")
            }
        }

        // Accent / Glow / Underline / Border color
        Text("Glow, Underline & Border Accent", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CaptionAccentSwatches.forEach { (argb, label) ->
                ColorCircleSwatch(
                    colorArgb = argb,
                    selected = (style.accentColorArgb and 0xFFFFFFL) == (argb and 0xFFFFFFL),
                    contentDesc = "Accent $label",
                    onClick = { onStyleChange(style.copy(accentColorArgb = argb)) }
                )
            }
        }

        // Backdrop Box color + opacity
        Text("Backdrop Box Color", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CaptionBoxColorSwatches.forEach { (argb, label) ->
                ColorCircleSwatch(
                    colorArgb = argb,
                    selected = (style.boxColorArgb and 0xFFFFFFL) == (argb and 0xFFFFFFL),
                    contentDesc = "Box $label",
                    onClick = { onStyleChange(style.copy(boxColorArgb = argb)) }
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Backdrop", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(82.dp))
            Slider(
                value = style.backgroundPillOpacity,
                onValueChange = { onStyleChange(style.copy(backgroundPillOpacity = it)) },
                valueRange = 0f..0.90f,
                modifier = Modifier.weight(1f)
            )
            Text("${(style.backgroundPillOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Outline", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(82.dp))
            Slider(
                value = style.outlineWidth,
                onValueChange = { onStyleChange(style.copy(outlineWidth = it)) },
                valueRange = 0f..5f,
                modifier = Modifier.weight(1f)
            )
            Text("${"%.1f".format(style.outlineWidth)}", style = MaterialTheme.typography.labelSmall)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Enable Glow Halo", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = style.glowEnabled,
                onCheckedChange = { onStyleChange(style.copy(glowEnabled = it)) }
            )
        }

        if (onApplyColorsToAllSurahs != null) {
            OutlinedButton(
                onClick = { onApplyColorsToAllSurahs(style) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apply_caption_colors_all_btn")
            ) {
                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Apply Colors & Style to All 114 Surahs")
            }
        }
    }
}

@Composable
private fun ColorCircleSwatch(
    colorArgb: Long,
    selected: Boolean,
    contentDesc: String,
    onClick: () -> Unit
) {
    val swatchColor = Color(colorArgb)
    val checkColor = if (swatchColor.luminance() > 0.55f) Color(0xFF101815) else Color.White
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(CircleShape)
            .background(swatchColor)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                shape = CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = contentDesc,
                tint = checkColor,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
