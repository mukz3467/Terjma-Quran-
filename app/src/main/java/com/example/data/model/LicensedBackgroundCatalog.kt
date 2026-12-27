package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class BackgroundType {
    BUNDLED_IMAGE,
    LOCAL_IMAGE,
    LOCAL_VIDEO,
    ATMOSPHERIC_SCENE
}

data class BackgroundAsset(
    val id: String,
    val title: String,
    val category: String,
    val type: BackgroundType,
    val licenseNote: String,
    @DrawableRes val drawableRes: Int? = null,
    val localUri: String? = null,
    val sceneColors: List<Long> = emptyList(),
    val sceneEffect: String = "none" // "stars", "rain", "glow", "mist"
)

object LicensedBackgroundCatalog {
    val bundledBackgrounds: List<BackgroundAsset> = listOf(
        BackgroundAsset(
            id = "bg_makkah_night",
            title = "Sacred Arches at Night",
            category = "Makkah",
            type = BackgroundType.BUNDLED_IMAGE,
            licenseNote = "Original Tarjuma Studio artwork • Free to export",
            drawableRes = R.drawable.img_bg_makkah_night_1798295895342
        ),
        BackgroundAsset(
            id = "bg_madinah_dawn",
            title = "Golden Courtyard Dawn",
            category = "Madinah",
            type = BackgroundType.BUNDLED_IMAGE,
            licenseNote = "Original Tarjuma Studio artwork • Free to export",
            drawableRes = R.drawable.img_bg_madinah_dawn_1798295895045
        ),
        BackgroundAsset(
            id = "bg_mountains_mist",
            title = "Emerald Mist Peaks",
            category = "Mountains",
            type = BackgroundType.BUNDLED_IMAGE,
            licenseNote = "Original Tarjuma Studio artwork • Free to export",
            drawableRes = R.drawable.img_bg_mountains_mist_1798295896010
        ),
        BackgroundAsset(
            id = "bg_ocean_rain",
            title = "Moonlit Ocean Rain",
            category = "Ocean",
            type = BackgroundType.BUNDLED_IMAGE,
            licenseNote = "Original Tarjuma Studio artwork • Free to export",
            drawableRes = R.drawable.img_bg_ocean_rain_1798295896439
        ),
        BackgroundAsset(
            id = "scene_emerald_stars",
            title = "Midnight Emerald Sky",
            category = "Sky",
            type = BackgroundType.ATMOSPHERIC_SCENE,
            licenseNote = "Procedural studio canvas • Free to export",
            sceneColors = listOf(0xFF041411L, 0xFF0B352DL, 0xFF071B17L),
            sceneEffect = "stars"
        ),
        BackgroundAsset(
            id = "scene_gentle_rain",
            title = "Slate Rain Horizon",
            category = "Rain",
            type = BackgroundType.ATMOSPHERIC_SCENE,
            licenseNote = "Procedural studio canvas • Free to export",
            sceneColors = listOf(0xFF0C1821L, 0xFF1B2E3AL, 0xFF0A1118L),
            sceneEffect = "rain"
        ),
        BackgroundAsset(
            id = "scene_golden_dusk",
            title = "Warm Amber Serenity",
            category = "Peaceful",
            type = BackgroundType.ATMOSPHERIC_SCENE,
            licenseNote = "Procedural studio canvas • Free to export",
            sceneColors = listOf(0xFF1C130AL, 0xFF3E2914L, 0xFF0F0B07L),
            sceneEffect = "glow"
        ),
        BackgroundAsset(
            id = "scene_pine_mist",
            title = "Calm Valley Mist",
            category = "Nature",
            type = BackgroundType.ATMOSPHERIC_SCENE,
            licenseNote = "Procedural studio canvas • Free to export",
            sceneColors = listOf(0xFF0D211CL, 0xFF1E4439L, 0xFF0A1714L),
            sceneEffect = "mist"
        ),
        BackgroundAsset(
            id = "scene_sunset_glow",
            title = "Horizon Sunset Glow",
            category = "Sunset",
            type = BackgroundType.ATMOSPHERIC_SCENE,
            licenseNote = "Procedural studio canvas • Free to export",
            sceneColors = listOf(0xFF2B1320L, 0xFF7B3E2DL, 0xFF181018L),
            sceneEffect = "glow"
        ),
        BackgroundAsset(
            id = "scene_twilight_landscape",
            title = "Twilight Ridge Landscape",
            category = "Beautiful Landscapes",
            type = BackgroundType.ATMOSPHERIC_SCENE,
            licenseNote = "Procedural studio canvas • Free to export",
            sceneColors = listOf(0xFF0B1C28L, 0xFF1F4E50L, 0xFF08141CL),
            sceneEffect = "stars"
        )
    )

    fun byId(id: String): BackgroundAsset? = bundledBackgrounds.firstOrNull { it.id == id }
}
