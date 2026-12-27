package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.CaptionStyleEntity
import com.example.data.local.SurahHeadingStyleEntity
import com.example.data.model.ArchiveUrduAudioCatalog
import com.example.ui.StudioViewModel
import com.example.ui.components.CaptionStyleLibrarySheet
import com.example.ui.components.PersistentMiniPlayerBar
import com.example.ui.screens.AudioLibraryScreen
import com.example.ui.screens.BackgroundLibraryScreen
import com.example.ui.screens.CalligraphyLibraryScreen
import com.example.ui.screens.CaptionEditorScreen
import com.example.ui.screens.ExportsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SurahSelectionScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.theme.TarjumaStudioTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.ExperimentalCoroutinesApi

object Routes {
    const val HOME = "home"
    const val AUDIO = "audio"
    const val SURAH_SELECTION = "surah_selection"
    const val CALLIGRAPHY = "calligraphy"
    const val BACKGROUNDS = "backgrounds"
    const val CAPTIONS = "captions"
    const val EDITOR = "editor"
    const val EXPORTS = "exports"
    const val SETTINGS = "settings"
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryNavItems = listOf(
    TopNavItem(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TopNavItem(Routes.AUDIO, "Audio", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_audio"),
    TopNavItem(Routes.BACKGROUNDS, "Visuals", Icons.Rounded.Wallpaper, Icons.Outlined.Wallpaper, "nav_visuals"),
    TopNavItem(Routes.EDITOR, "Studio", Icons.Rounded.MovieCreation, Icons.Outlined.MovieCreation, "nav_studio"),
    TopNavItem(Routes.EXPORTS, "Exports", Icons.Rounded.VideoLibrary, Icons.Outlined.VideoLibrary, "nav_exports")
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainActivity : ComponentActivity() {
    private val viewModel: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefs by viewModel.preferencesFlow.collectAsStateWithLifecycle()
            val themeMode = ThemeMode.fromId(prefs.themeMode)

            TarjumaStudioTheme(themeMode = themeMode) {
                TarjumaStudioRoot(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@Composable
private fun TarjumaStudioRoot(viewModel: StudioViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val prefs by viewModel.preferencesFlow.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val audioRecords by viewModel.surahAudioRecords.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val exports by viewModel.exportedVideos.collectAsStateWithLifecycle()
    val importedBackgrounds by viewModel.importedBackgrounds.collectAsStateWithLifecycle()
    val selectedSurahForCaptions by viewModel.selectedSurahForCaptions.collectAsStateWithLifecycle()
    val captions by viewModel.currentCaptions.collectAsStateWithLifecycle()
    val currentCaptionsStyleEntity by viewModel.currentCaptionStyle.collectAsStateWithLifecycle()
    val allHeadingStyles by viewModel.allHeadingStyles.collectAsStateWithLifecycle()
    val currentHeadingStyleEntity by viewModel.currentHeadingStyle.collectAsStateWithLifecycle()
    val favoritesAndRecents by viewModel.favoritesAndRecents.collectAsStateWithLifecycle()
    val savedPalettes by viewModel.savedPalettes.collectAsStateWithLifecycle()
    val editorDraft by viewModel.editorDraft.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val vadProgress by viewModel.vadProgress.collectAsStateWithLifecycle()
    val captionsLoadingSurah by viewModel.captionsLoadingSurah.collectAsStateWithLifecycle()
    val captionsError by viewModel.captionsError.collectAsStateWithLifecycle()
    var showCaptionStyleSheet by remember { mutableStateOf(false) }

    val effectiveCaptionStyle = currentCaptionsStyleEntity ?: CaptionStyleEntity(
        surahNumber = selectedSurahForCaptions,
        fontId = prefs.defaultUrduFontId
    )
    val effectiveHeadingStyle = currentHeadingStyleEntity
        ?: SurahHeadingStyleEntity.defaultFor(selectedSurahForCaptions)
    val activeMiniCaptionText = remember(
        captions,
        playbackState.currentSurahNumber,
        playbackState.currentPositionMs,
        playbackState.durationMs,
        selectedSurahForCaptions,
        effectiveCaptionStyle.syncOffsetMs
    ) {
        if (playbackState.currentSurahNumber == selectedSurahForCaptions) {
            com.example.captions.SubtitleParser.findActiveCaption(
                captions = captions,
                positionMs = playbackState.currentPositionMs,
                actualDurationMs = playbackState.durationMs,
                syncOffsetMs = effectiveCaptionStyle.syncOffsetMs,
                showFallbackBeforeStart = false
            )?.urduText
        } else null
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    primaryNavItems.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTop(item.route) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    Column(
                        modifier = if (useRail) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier
                    ) {
                        if (playbackState.hasActiveMedia && currentRoute != Routes.SETTINGS) {
                            PersistentMiniPlayerBar(
                                playbackState = playbackState,
                                activeCaptionText = activeMiniCaptionText,
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onPrevious = { viewModel.skipSurah(-1) },
                                onNext = { viewModel.skipSurah(1) },
                                onOpenAudio = { navigateTop(Routes.AUDIO) }
                            )
                        }
                        if (!useRail) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                primaryNavItems.forEach { item ->
                                    val selected = currentRoute == item.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTop(item.route) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = { Text(item.label) },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                importedRecords = audioRecords,
                                projects = projects,
                                exportedCount = exports.size,
                                onNavigateAudio = { navigateTop(Routes.AUDIO) },
                                onNavigateSurahs = { navController.navigate(Routes.SURAH_SELECTION) },
                                onNavigateCalligraphy = { navController.navigate(Routes.CALLIGRAPHY) },
                                onNavigateBackgrounds = { navigateTop(Routes.BACKGROUNDS) },
                                onNavigateCaptions = { navController.navigate(Routes.CAPTIONS) },
                                onNavigateEditor = { navigateTop(Routes.EDITOR) },
                                onNavigateExports = { navigateTop(Routes.EXPORTS) },
                                onNavigateSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenProject = { project ->
                                    viewModel.loadProjectIntoEditor(project)
                                    navigateTop(Routes.EDITOR)
                                }
                            )
                        }

                        composable(Routes.SURAH_SELECTION) {
                            SurahSelectionScreen(
                                headingStyles = allHeadingStyles,
                                onBack = { navController.popBackStack() },
                                onPlaySurah = { num ->
                                    viewModel.playSurah(num)
                                    navigateTop(Routes.AUDIO)
                                },
                                onDesignHeading = { num ->
                                    viewModel.selectSurahContext(num)
                                    navController.navigate(Routes.CALLIGRAPHY)
                                },
                                onEditCaptions = { num ->
                                    viewModel.selectSurahContext(num)
                                    navController.navigate(Routes.CAPTIONS)
                                },
                                onOpenEditor = { num ->
                                    viewModel.selectSurahContext(num)
                                    navigateTop(Routes.EDITOR)
                                }
                            )
                        }

                        composable(Routes.CALLIGRAPHY) {
                            CalligraphyLibraryScreen(
                                surahNumber = selectedSurahForCaptions,
                                currentStyle = effectiveHeadingStyle,
                                previewBackground = editorDraft.selectedBackground,
                                favoritesAndRecents = favoritesAndRecents,
                                savedPalettes = savedPalettes,
                                onBack = { navController.popBackStack() },
                                onApplyPreset = { num, preset -> viewModel.applyHeadingPresetToSurah(num, preset) },
                                onUpdateStyle = { style -> viewModel.updateHeadingStyle(style) },
                                onApplyToAllSurahs = { style -> viewModel.applyHeadingStyleToAllSurahs(style) },
                                onResetSurahStyle = { num -> viewModel.resetHeadingStyle(num) },
                                onToggleFavorite = { id -> viewModel.toggleFavoriteStyle(id) },
                                onSavePalette = { name, style -> viewModel.saveCustomPalette(name, style) },
                                onDeletePalette = { id -> viewModel.deleteCustomPalette(id) }
                            )
                        }

                        composable(Routes.AUDIO) {
                            val playerCaptions = if (playbackState.currentSurahNumber == selectedSurahForCaptions) captions else emptyList()
                            AudioLibraryScreen(
                                playbackState = playbackState,
                                records = audioRecords,
                                preferences = prefs,
                                activeCaptions = playerCaptions,
                                captionsLoading = captionsLoadingSurah == playbackState.currentSurahNumber,
                                captionsError = if (selectedSurahForCaptions == playbackState.currentSurahNumber) captionsError else null,
                                captionStyle = effectiveCaptionStyle,
                                onRetryAutoCaptions = { num -> viewModel.ensureCaptionsLoadedForSurah(num, forceRefresh = true) },
                                onOpenCaptionStyles = { showCaptionStyleSheet = true },
                                onPlaySurah = { viewModel.playSurah(it) },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onSeek = { viewModel.seekAudio(it) },
                                onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onImportAudioForSurah = { num, uri -> viewModel.importAudioForSurah(num, uri) },
                                onBatchImportFolder = { uri -> viewModel.batchImportAudioFolder(uri) },
                                onDownloadOffline = { viewModel.downloadSurahOfflineIfPermitted(it) },
                                onOpenCaptions = { num ->
                                    viewModel.selectSurahContext(num)
                                    navController.navigate(Routes.CAPTIONS)
                                },
                                onOpenEditor = { num ->
                                    viewModel.selectSurahContext(num)
                                    navigateTop(Routes.EDITOR)
                                }
                            )
                        }

                        composable(Routes.BACKGROUNDS) {
                            BackgroundLibraryScreen(
                                selectedBackgroundId = editorDraft.selectedBackground.id,
                                importedBackgrounds = importedBackgrounds,
                                onSelectBackground = { asset, dur -> viewModel.selectBackgroundForEditor(asset, dur) },
                                onImportMedia = { uri, isVideo -> viewModel.importBackgroundMedia(uri, isVideo) },
                                onDeleteImported = { viewModel.deleteImportedBackground(it) },
                                onUseInEditor = { navigateTop(Routes.EDITOR) }
                            )
                        }

                        composable(Routes.CAPTIONS) {
                            CaptionEditorScreen(
                                surahNumber = selectedSurahForCaptions,
                                background = editorDraft.selectedBackground,
                                playbackState = playbackState,
                                captions = captions,
                                captionStyle = effectiveCaptionStyle,
                                headingStyle = effectiveHeadingStyle,
                                isBusy = isBusy,
                                vadProgress = vadProgress,
                                whisperConfigured = prefs.selfHostedWhisperUrl.startsWith("https://"),
                                onFetchAndAlignJalandhari = { viewModel.fetchAndAlignJalandhariUrdu(it) },
                                onRunSelfHostedWhisper = { viewModel.runSelfHostedWhisperForSurah(it) },
                                onImportSubtitles = { num, uri -> viewModel.importSubtitlesFromUri(num, uri) },
                                onAddDictatedUrdu = { viewModel.appendDictatedUrduCaption(it) },
                                onAddManualCaption = { viewModel.addManualCaption(it) },
                                onUpdateCaption = { viewModel.updateCaption(it) },
                                onDeleteCaption = { viewModel.deleteCaption(it) },
                                onSplitCaption = { viewModel.splitCaption(it) },
                                onMergeCaptions = { a, b -> viewModel.mergeCaptions(a, b) },
                                onUpdateStyle = { viewModel.updateCaptionStyle(it) },
                                onApplyStyleToAllSurahs = { viewModel.applyCaptionStyleToAllSurahs(it) },
                                onBakeSyncOffset = { num, offset -> viewModel.bakeCaptionSyncOffset(num, offset) },
                                onSnapCaptionToVoice = { seg -> viewModel.snapCaptionAndFollowingToVoice(seg) },
                                onUpdateHeadingStyle = { viewModel.updateHeadingStyle(it) },
                                onOpenCaptionStyleLibrary = { showCaptionStyleSheet = true },
                                onSeekAndPlay = { ms ->
                                    if (playbackState.currentSurahNumber != selectedSurahForCaptions) {
                                        viewModel.playSurah(selectedSurahForCaptions)
                                    }
                                    viewModel.seekAudio(ms)
                                },
                                onNotify = { viewModel.notifyMessage(it) }
                            )
                        }

                        composable(Routes.EDITOR) {
                            val editorSurahDur = audioRecords.firstOrNull { it.surahNumber == editorDraft.surahNumber }
                                ?.durationMs?.takeIf { it > 0L }
                                ?: ArchiveUrduAudioCatalog.durationMsFor(editorDraft.surahNumber)
                            val editorHeading = allHeadingStyles.firstOrNull { it.surahNumber == editorDraft.surahNumber }
                                ?: effectiveHeadingStyle.copy(surahNumber = editorDraft.surahNumber)
                            VideoEditorScreen(
                                draft = editorDraft,
                                playbackState = playbackState,
                                captions = captions,
                                captionStyle = effectiveCaptionStyle,
                                headingStyle = editorHeading,
                                audioDurationMs = editorSurahDur,
                                exportState = exportState,
                                exportPresetLabel = if (prefs.exportPreset == "1080p") "1080×1920" else "720×1280",
                                onUpdateDraft = { viewModel.updateEditorDraft(it) },
                                onSelectBackground = { viewModel.selectBackgroundForEditor(it) },
                                onOpenBackgrounds = { navigateTop(Routes.BACKGROUNDS) },
                                onOpenCalligraphy = {
                                    viewModel.selectSurahContext(editorDraft.surahNumber)
                                    navController.navigate(Routes.CALLIGRAPHY)
                                },
                                onOpenAudio = { navigateTop(Routes.AUDIO) },
                                onOpenCaptions = { navController.navigate(Routes.CAPTIONS) },
                                onUpdateHeadingStyle = { viewModel.updateHeadingStyle(it) },
                                onUpdateCaptionStyle = { viewModel.updateCaptionStyle(it) },
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onSaveProject = { viewModel.saveCurrentProject() },
                                onStartExport = { viewModel.startMp4Export() },
                                onCancelExport = { viewModel.cancelExport() },
                                onDismissExportDialog = { viewModel.dismissExportStatus() },
                                onSaveToGallery = { viewModel.saveExportToGallery(it) }
                            )
                        }

                        composable(Routes.EXPORTS) {
                            ExportsScreen(
                                exports = exports,
                                onSaveToGallery = { viewModel.saveExportToGallery(it) },
                                onDeleteExport = { viewModel.deleteExport(it) },
                                onOpenEditor = { navigateTop(Routes.EDITOR) }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                preferences = prefs,
                                onSetThemeMode = { viewModel.setThemeMode(it) },
                                onSetExportPreset = { viewModel.setExportPreset(it) },
                                onSetDefaultFont = { viewModel.setDefaultUrduFont(it) },
                                onSaveAudioSettings = { url, permitted -> viewModel.saveAudioSourceSettings(url, permitted) },
                                onSaveWhisperUrl = { viewModel.saveWhisperUrl(it) },
                                onNotify = { viewModel.notifyMessage(it) }
                            )
                        }
                    }
                }
            }
        }

        if (showCaptionStyleSheet) {
            CaptionStyleLibrarySheet(
                surahNumber = selectedSurahForCaptions,
                sampleText = activeMiniCaptionText ?: captions.firstOrNull()?.urduText.orEmpty(),
                currentStyle = effectiveCaptionStyle,
                onDismiss = { showCaptionStyleSheet = false },
                onApplyPreset = { preset ->
                    viewModel.applyCaptionPreset(selectedSurahForCaptions, preset)
                },
                onUpdateStyle = { style ->
                    viewModel.updateCaptionStyle(style)
                },
                onApplyToAllSurahs = { style ->
                    viewModel.applyCaptionStyleToAllSurahs(style)
                }
            )
        }
    }
}
