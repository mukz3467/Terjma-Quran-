package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.StudioPreferences
import com.example.data.model.QuranSurahCatalog
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.UrduFontChoice

@Composable
fun SettingsScreen(
    preferences: StudioPreferences,
    onSetThemeMode: (String) -> Unit,
    onSetExportPreset: (String) -> Unit,
    onSetDefaultFont: (String) -> Unit,
    onSaveAudioSettings: (String, Boolean) -> Unit,
    onSaveWhisperUrl: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    var baseUrlInput by remember(preferences.authorizedBaseAudioUrl) {
        mutableStateOf(preferences.authorizedBaseAudioUrl)
    }
    var offlinePermitted by remember(preferences.offlineDownloadPermitted) {
        mutableStateOf(preferences.offlineDownloadPermitted)
    }
    var whisperInput by remember(preferences.selfHostedWhisperUrl) {
        mutableStateOf(preferences.selfHostedWhisperUrl)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "Theme, rendering preset, Urdu typography, & source permissions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Theme Selection
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = preferences.themeMode == mode.id,
                                onClick = { onSetThemeMode(mode.id) },
                                label = { Text(mode.label) },
                                modifier = Modifier.testTag("theme_chip_${mode.id}")
                            )
                        }
                    }
                }
            }
        }

        // Export Preset (4GB RAM Optimization)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("MP4 Export Quality", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "720×1280 is recommended for smooth, reliable exports on 4GB RAM Android devices.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferences.exportPreset == "720p",
                            onClick = { onSetExportPreset("720p") },
                            label = { Text("720p (Recommended)") }
                        )
                        FilterChip(
                            selected = preferences.exportPreset == "1080p",
                            onClick = { onSetExportPreset("1080p") },
                            label = { Text("1080p Full HD") }
                        )
                    }
                }
            }
        }

        // Default Nastaliq Urdu Font
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Default Urdu Font", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(UrduFontChoice.entries) { choice ->
                            FilterChip(
                                selected = preferences.defaultUrduFontId == choice.id,
                                onClick = { onSetDefaultFont(choice.id) },
                                label = { Text("${choice.urduSample}  ${choice.displayName}") }
                            )
                        }
                    }
                }
            }
        }

        // Authorized Audio Source Settings
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Authorized Audio Stream Source", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Optional HTTPS directory serving legally licensed 001.mp3–114.mp3 Urdu-only Shamshad Ali Khan files. Leave blank to import local files from your device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = baseUrlInput,
                        onValueChange = { baseUrlInput = it },
                        label = { Text("Authorized HTTPS Base URL") },
                        placeholder = { Text("https://example.com/urdu-quran") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "I hold permission for offline downloads",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = offlinePermitted,
                            onCheckedChange = { offlinePermitted = it }
                        )
                    }
                    Button(
                        onClick = {
                            onSaveAudioSettings(baseUrlInput, offlinePermitted)
                            onNotify("Audio source settings saved.")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Audio Source")
                    }
                }
            }
        }

        // Optional Free Self-Hosted Whisper Endpoint
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Speech-to-Text Engine (Free)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Built-in mode uses on-device Android SpeechRecognizer (ur-PK) + real PCM silence alignment + authentic Jalandhari Urdu text. No paid API is used. Optionally connect your own free self-hosted Whisper HTTPS server below:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = whisperInput,
                        onValueChange = { whisperInput = it },
                        label = { Text("Optional Self-Hosted Whisper URL") },
                        placeholder = { Text("https://whisper.yourdomain.com/v1/audio/transcriptions") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onSaveWhisperUrl(whisperInput)
                            onNotify("Caption engine endpoint saved.")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Whisper Endpoint")
                    }
                }
            }
        }

        // Attribution Summary
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Tarjuma Studio • Credits & Transparency", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${QuranSurahCatalog.TRANSLATION_AUTHOR}\n" +
                            "Requested Narrator: ${QuranSurahCatalog.NARRATOR_NAME}\n" +
                            "Audio Stream: Archive.org (The Choice — Urdu-only 114 MP3s; narrator metadata is not explicitly listed in the archive header, verify licensing before redistributing).\n" +
                            "Text API: AlQuran.cloud (ur.jalandhry, public free API)\n" +
                            "Arabic Calligraphy Library: 19 genuine SIL OFL 1.1 font families (Amiri Quran, Aref Ruqaa, Katibeh, Vibes, Rakkas, Amiri, Harmattan, Noto Naskh Arabic, Scheherazade New, Mirza, Lateef, Markazi Text, Gulzar, Noto Nastaliq Urdu, Lalezar, Reem Kufi, Noto Kufi Arabic, El Messiri, Cairo) × 16 trending palettes × 11 ornaments = 3,344 distinct presets.\n" +
                            "Urdu Auto-Caption Styles: 12 Urdu/Arabic SIL OFL 1.1 font families × 16 trending palettes × 10 floating/frame treatments = 1,920 distinct presets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}
