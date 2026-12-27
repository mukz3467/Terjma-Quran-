package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedColorPaletteEntity
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.model.CalligraphyCatalog
import com.example.data.model.HeadingColorMode

enum class ColorSlot(val label: String) {
    PRIMARY("Primary"),
    SECONDARY("Secondary"),
    TERTIARY("Tertiary"),
    OUTLINE("Outline"),
    SHADOW("Shadow"),
    GLOW("Glow")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalligraphyColorsTabContent(
    style: SurahHeadingStyleEntity,
    savedPalettes: List<SavedColorPaletteEntity>,
    onStyleChange: (SurahHeadingStyleEntity) -> Unit,
    onSavePalette: (String, SurahHeadingStyleEntity) -> Unit,
    onDeletePalette: (Long) -> Unit
) {
    var activeSlot by remember { mutableStateOf(ColorSlot.PRIMARY) }
    var hexInput by remember(activeSlot, style) {
        val currentArgb = slotColor(style, activeSlot)
        mutableStateOf(argbToHex(currentArgb))
    }
    var paletteName by remember { mutableStateOf("") }

    val selectedArgb = slotColor(style, activeSlot)
    val rVal = ((selectedArgb shr 16) and 0xFF).toFloat()
    val gVal = ((selectedArgb shr 8) and 0xFF).toFloat()
    val bVal = (selectedArgb and 0xFF).toFloat()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Color Mode Selector
        Text("Color & Gradient Mode", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeadingColorMode.entries.forEach { mode ->
                FilterChip(
                    selected = style.colorMode == mode.id,
                    onClick = { onStyleChange(style.copy(colorMode = mode.id)) },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("color_mode_${mode.id}")
                )
            }
        }

        // Target Color Slot Selector
        Text("Edit Color Target", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ColorSlot.entries.forEach { slot ->
                val col = Color(slotColor(style, slot))
                FilterChip(
                    selected = activeSlot == slot,
                    onClick = { activeSlot = slot },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                        )
                    },
                    label = { Text(slot.label) }
                )
            }
        }

        // 12 Solid Color Swatches
        Text("12 Classic Swatches (${activeSlot.label})", style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CalligraphyCatalog.solidSwatches.forEach { (name, argb) ->
                val isSelected = (slotColor(style, activeSlot) and 0xFFFFFFL) == (argb and 0xFFFFFFL)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = CircleShape
                        )
                        .clickable {
                            onStyleChange(updateSlotColor(style, activeSlot, argb))
                        }
                        .semantics { contentDescription = "$name swatch" }
                        .testTag("swatch_${name.lowercase().replace(" ", "_")}")
                )
            }
        }

        // Custom HEX + RGB Sliders
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Custom HEX & RGB (${activeSlot.label})", style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(selectedArgb))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val cleaned = raw.uppercase().filter { it in "0123456789ABCDEF#" }.take(7)
                            hexInput = cleaned
                            parseHexToArgb(cleaned)?.let { parsed ->
                                val preservedAlpha = selectedArgb and 0xFF000000L
                                val alpha = if (preservedAlpha == 0L) 0xFF000000L else preservedAlpha
                                onStyleChange(updateSlotColor(style, activeSlot, alpha or (parsed and 0xFFFFFFL)))
                            }
                        },
                        label = { Text("HEX (#RRGGBB)") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("heading_hex_input")
                    )
                }

                RgbChannelSlider("R", rVal, Color(0xFFE05252)) { nr ->
                    val argb = combineArgb(selectedArgb, nr.toInt(), gVal.toInt(), bVal.toInt())
                    onStyleChange(updateSlotColor(style, activeSlot, argb))
                }
                RgbChannelSlider("G", gVal, Color(0xFF42B883)) { ng ->
                    val argb = combineArgb(selectedArgb, rVal.toInt(), ng.toInt(), bVal.toInt())
                    onStyleChange(updateSlotColor(style, activeSlot, argb))
                }
                RgbChannelSlider("B", bVal, Color(0xFF4A90E2)) { nb ->
                    val argb = combineArgb(selectedArgb, rVal.toInt(), gVal.toInt(), nb.toInt())
                    onStyleChange(updateSlotColor(style, activeSlot, argb))
                }
            }
        }

        // Opacity & Backdrop
        Text("Heading Opacity: ${(style.opacity * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = style.opacity,
            onValueChange = { onStyleChange(style.copy(opacity = it)) },
            valueRange = 0.35f..1f
        )
        Text("Backdrop Plate Transparency: ${(style.backdropAlpha * 100).toInt()}%", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = style.backdropAlpha,
            onValueChange = { onStyleChange(style.copy(backdropAlpha = it)) },
            valueRange = 0f..0.85f
        )

        // Save Custom Palette
        Text("Custom Color Palettes", style = MaterialTheme.typography.titleMedium)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = paletteName,
                onValueChange = { paletteName = it },
                placeholder = { Text("Palette name (e.g. Kaaba Gold)") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_palette_name_input")
            )
            Button(
                onClick = {
                    onSavePalette(paletteName.ifBlank { "My Palette ${savedPalettes.size + 1}" }, style)
                    paletteName = ""
                },
                modifier = Modifier.testTag("save_palette_button")
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save")
            }
        }

        if (savedPalettes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                savedPalettes.forEach { pal ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onStyleChange(
                                    style.copy(
                                        colorMode = pal.colorMode,
                                        primaryColorArgb = pal.primaryArgb,
                                        secondaryColorArgb = pal.secondaryArgb,
                                        tertiaryColorArgb = pal.tertiaryArgb,
                                        outlineColorArgb = pal.outlineArgb
                                    )
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(pal.primaryArgb),
                                                Color(pal.secondaryArgb),
                                                Color(pal.tertiaryArgb)
                                            )
                                        )
                                    )
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pal.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    HeadingColorMode.fromId(pal.colorMode).label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onDeletePalette(pal.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete palette ${pal.name}")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RgbChannelSlider(label: String, value: Float, tint: Color, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label ${value.toInt()}",
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            modifier = Modifier.width(48.dp)
        )
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun slotColor(style: SurahHeadingStyleEntity, slot: ColorSlot): Long = when (slot) {
    ColorSlot.PRIMARY -> style.primaryColorArgb
    ColorSlot.SECONDARY -> style.secondaryColorArgb
    ColorSlot.TERTIARY -> style.tertiaryColorArgb
    ColorSlot.OUTLINE -> style.outlineColorArgb
    ColorSlot.SHADOW -> style.shadowColorArgb
    ColorSlot.GLOW -> style.glowColorArgb
}

private fun updateSlotColor(style: SurahHeadingStyleEntity, slot: ColorSlot, argb: Long): SurahHeadingStyleEntity =
    when (slot) {
        ColorSlot.PRIMARY -> style.copy(primaryColorArgb = argb)
        ColorSlot.SECONDARY -> style.copy(secondaryColorArgb = argb)
        ColorSlot.TERTIARY -> style.copy(tertiaryColorArgb = argb)
        ColorSlot.OUTLINE -> style.copy(outlineColorArgb = argb)
        ColorSlot.SHADOW -> style.copy(shadowColorArgb = argb)
        ColorSlot.GLOW -> style.copy(glowColorArgb = argb)
    }

private fun combineArgb(existing: Long, r: Int, g: Int, b: Int): Long {
    val alpha = if ((existing and 0xFF000000L) == 0L) 0xFF000000L else (existing and 0xFF000000L)
    return alpha or ((r.coerceIn(0, 255).toLong()) shl 16) or ((g.coerceIn(0, 255).toLong()) shl 8) or b.coerceIn(0, 255).toLong()
}

private fun argbToHex(argb: Long): String =
    String.format("#%06X", argb and 0xFFFFFFL)

private fun parseHexToArgb(raw: String): Long? {
    val hex = raw.removePrefix("#")
    if (hex.length != 6) return null
    return hex.toLongOrNull(16)?.let { 0xFF000000L or it }
}
