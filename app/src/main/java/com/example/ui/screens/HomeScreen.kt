package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SurahAudioEntity
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.local.VideoProjectEntity
import com.example.data.model.CalligraphyCatalog
import com.example.data.model.QuranSurahCatalog
import com.example.ui.components.ArabicCalligraphyHeadingView
import com.example.ui.theme.NotoNastaliqUrduFamily
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioTeal

@Composable
fun HomeScreen(
    importedRecords: List<SurahAudioEntity>,
    projects: List<VideoProjectEntity>,
    exportedCount: Int,
    onNavigateAudio: () -> Unit,
    onNavigateSurahs: () -> Unit,
    onNavigateCalligraphy: () -> Unit,
    onNavigateBackgrounds: () -> Unit,
    onNavigateCaptions: () -> Unit,
    onNavigateEditor: () -> Unit,
    onNavigateExports: () -> Unit,
    onNavigateSettings: () -> Unit,
    onOpenProject: (VideoProjectEntity) -> Unit
) {
    val importedCount = importedRecords.count { !it.localAudioUri.isNullOrBlank() || !it.offlineFilePath.isNullOrBlank() }
    val trendingShowcase = remember {
        CalligraphyCatalog.allStyles.filter { it.isTrending }.take(4)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Sleek Pro Studio Header (CapCut / Tarteel minimalism)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(StudioGold, Color(0xFFD89D2B))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF171204),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Tarjuma Studio",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Urdu Quran Video Creator",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onNavigateSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Open settings",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Signature CapCut-style Hero "New Video" Card with generated Obsidian-Gold Courtyard Artwork
        item {
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(R.drawable.img_studio_hero_1798347716828)
            } else null

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(216.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .border(
                        width = 1.dp,
                        color = StudioGold.copy(alpha = 0.34f),
                        shape = RoundedCornerShape(26.dp)
                    )
                    .clickable(onClick = onNavigateEditor)
                    .testTag("home_hero_card")
            ) {
                AsyncImage(
                    model = R.drawable.img_studio_hero_1798347716828,
                    contentDescription = "Obsidian Islamic architectural courtyard at twilight",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFF080A0F).copy(alpha = 0.92f),
                                    Color(0xFF0B0F17).copy(alpha = 0.65f),
                                    Color(0xFF080A0F).copy(alpha = 0.25f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        color = StudioTeal.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(99.dp),
                        modifier = Modifier.border(0.8.dp, StudioTeal.copy(alpha = 0.55f), RoundedCornerShape(99.dp))
                    ) {
                        Text(
                            text = "URDU ONLY • 114 SURAHS",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = StudioTeal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "ترجمہ اسٹوڈیو",
                            fontFamily = NotoNastaliqUrduFamily,
                            fontSize = 29.sp,
                            lineHeight = 46.sp,
                            color = Color(0xFFFFFFFF)
                        )
                        Text(
                            text = "Maulana Fateh Muhammad Jalandhari • Shamshad Ali Khan",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE0E5EE).copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onNavigateEditor,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioGold,
                                contentColor = Color(0xFF171204)
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("home_create_video_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New Project", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1A202E).copy(alpha = 0.86f),
                            modifier = Modifier
                                .border(0.8.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                                .clickable(onClick = onNavigateAudio)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioTeal, modifier = Modifier.size(17.dp))
                                Text("Audio", style = MaterialTheme.typography.labelLarge, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // CapCut-style Horizontal Quick Tools Dock
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item { QuickToolCircle("Audio", Icons.Rounded.GraphicEq, StudioTeal, onNavigateAudio, "tile_audio") }
                item { QuickToolCircle("Calligraphy", Icons.Rounded.AutoAwesome, StudioGold, onNavigateCalligraphy, "tile_calligraphy") }
                item { QuickToolCircle("Captions", Icons.Rounded.ClosedCaption, Color(0xFF7CB8FF), onNavigateCaptions, "tile_captions") }
                item { QuickToolCircle("Visuals", Icons.Rounded.Wallpaper, Color(0xFFD2A3FF), onNavigateBackgrounds, "tile_backgrounds") }
                item { QuickToolCircle("Surahs", Icons.Rounded.MenuBook, Color(0xFFFFB280), onNavigateSurahs, "tile_surah_selection") }
                item { QuickToolCircle("Exports", Icons.Rounded.VideoLibrary, Color(0xFF7CE8C7), onNavigateExports, "tile_exports") }
            }
        }

        // Trending Reels Style Showcase Strip (CapCut Templates feel!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Trending Reel Headings",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "See all ${CalligraphyCatalog.totalStyleCount}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onNavigateCalligraphy)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(trendingShowcase, key = { it.id }) { preset ->
                        val previewEntity = remember(preset) {
                            SurahHeadingStyleEntity.fromPreset(1, preset)
                        }
                        val cardBrush = remember(preset.index) {
                            when (preset.index % 4) {
                                0 -> Brush.verticalGradient(listOf(Color(0xFF1A1530), Color(0xFF3E2347), Color(0xFF141B29)))
                                1 -> Brush.verticalGradient(listOf(Color(0xFF0A1B2E), Color(0xFF1B3A57), Color(0xFF09121C)))
                                2 -> Brush.verticalGradient(listOf(Color(0xFF2B1820), Color(0xFF5A2A35), Color(0xFF14121D)))
                                else -> Brush.verticalGradient(listOf(Color(0xFF1E1912), Color(0xFF42301B), Color(0xFF10141C)))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .width(220.dp)
                                .height(132.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(cardBrush)
                                .border(1.dp, StudioGold.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                                .clickable(onClick = onNavigateCalligraphy)
                        ) {
                            ArabicCalligraphyHeadingView(
                                surahNumber = 1,
                                style = previewEntity,
                                previewScale = 0.60f,
                                showSubtitleOverride = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.Center)
                                    .padding(bottom = 14.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = preset.fontDef.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "TRENDING",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                    color = StudioGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Studio Overview Compact Cards (2-col minimal, crisp hairline borders)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StudioFeatureBanner(
                    title = "114 Surahs",
                    subtitle = if (importedCount > 0) "$importedCount local ready" else "Urdu-only audio",
                    accent = StudioTeal,
                    icon = Icons.Rounded.GraphicEq,
                    onClick = onNavigateAudio,
                    modifier = Modifier.weight(1f)
                )
                StudioFeatureBanner(
                    title = "1,920 Captions",
                    subtitle = "Colors & exact sync",
                    accent = StudioGold,
                    icon = Icons.Rounded.ClosedCaption,
                    onClick = onNavigateCaptions,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Recent Projects (CapCut project list style)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (projects.isNotEmpty()) "Recent Projects" else "Ready to Export",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (exportedCount > 0) {
                    Text(
                        text = "$exportedCount MP4s",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioTeal,
                        modifier = Modifier.clickable(onClick = onNavigateExports)
                    )
                }
            }
        }

        if (projects.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .clickable(onClick = onNavigateEditor)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = StudioGold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Start your first 9:16 Quran video", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Pick a Surah, customize trending calligraphy & synced Urdu captions, and export MP4.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Video Studio",
                            tint = StudioGold
                        )
                    }
                }
            }
        } else {
            items(projects.take(5), key = { it.id }) { project ->
                val surah = QuranSurahCatalog.byNumber(project.surahNumber)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                        .clickable { onOpenProject(project) },
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFF1F2838), Color(0xFF131926)))
                                )
                                .border(0.8.dp, StudioGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${surah.number}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = StudioGold
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Surah ${surah.englishName} • ${if (project.showCaptions) "Urdu Captions On" else "Captions Off"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open project",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolCircle(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, tint.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun StudioFeatureBanner(
    title: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
