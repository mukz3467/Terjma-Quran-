package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "surah_audio_records")
data class SurahAudioEntity(
    @PrimaryKey val surahNumber: Int,
    val localAudioUri: String? = null,
    val offlineFilePath: String? = null,
    val authorizedStreamUrl: String? = null,
    val durationMs: Long = 0L,
    val lastPositionMs: Long = 0L,
    val isFavorite: Boolean = false,
    val isOfflinePermitted: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "caption_segments")
data class CaptionSegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val surahNumber: Int,
    val orderIndex: Int,
    val startMs: Long,
    val endMs: Long,
    val urduText: String,
    val source: String = "manual" // "manual", "jalandhry_api", "speech_recognizer", "srt_import", "vad_aligned"
)

@Entity(tableName = "caption_styles")
data class CaptionStyleEntity(
    @PrimaryKey val surahNumber: Int,
    val fontId: String = "noto_nastaliq",
    val fontSizeSp: Float = 26f,
    val colorArgb: Long = 0xFFFFFFFFL,
    val positionFractionY: Float = 0.62f, // 0.14 top .. 0.88 bottom
    val positionFractionX: Float = 0.50f, // 0.15 left .. 0.85 right
    val backgroundPillOpacity: Float = 0.0f,
    val showShadow: Boolean = true,
    val showSurahHeader: Boolean = true,
    val presetId: String = "noto_nastaliq__viral_white_reel__floating_reel",
    val secondaryColorArgb: Long = 0xFFF4EFE6L,
    val boxColorArgb: Long = 0xFF061511L,
    val accentColorArgb: Long = 0xFFD4AF37L,
    val boxStyle: String = "floating_reel",
    val outlineWidth: Float = 0f,
    val glowEnabled: Boolean = true,
    val syncOffsetMs: Long = 0L // Positive = delay text later to wait for voice; Negative = show text earlier
) {
    companion object {
        fun fromPreset(
            surahNumber: Int,
            preset: com.example.data.model.UrduCaptionStylePreset,
            existing: CaptionStyleEntity? = null
        ): CaptionStyleEntity {
            val isBorderless = preset.boxStyle == com.example.data.model.CaptionBoxStyle.SUBTITLE_CINEMA ||
                preset.boxStyle == com.example.data.model.CaptionBoxStyle.FLOATING_REEL ||
                preset.boxStyle == com.example.data.model.CaptionBoxStyle.GOLD_UNDERLINE
            return CaptionStyleEntity(
                surahNumber = surahNumber,
                fontId = preset.fontChoice.id,
                fontSizeSp = existing?.fontSizeSp ?: 26f,
                colorArgb = preset.palette.textPrimaryArgb,
                positionFractionY = existing?.positionFractionY ?: 0.62f,
                positionFractionX = existing?.positionFractionX ?: 0.50f,
                backgroundPillOpacity = if (isBorderless) 0f else preset.palette.boxOpacity,
                showShadow = true,
                showSurahHeader = existing?.showSurahHeader ?: true,
                presetId = preset.id,
                secondaryColorArgb = preset.palette.textSecondaryArgb,
                boxColorArgb = preset.palette.boxColorArgb,
                accentColorArgb = preset.palette.accentColorArgb,
                boxStyle = preset.boxStyle.id,
                outlineWidth = if (preset.boxStyle == com.example.data.model.CaptionBoxStyle.OUTLINE_BOLD) 2.8f else 0f,
                glowEnabled = preset.boxStyle == com.example.data.model.CaptionBoxStyle.SOFT_GLOW ||
                    preset.boxStyle == com.example.data.model.CaptionBoxStyle.FLOATING_REEL,
                syncOffsetMs = existing?.syncOffsetMs ?: 0L
            )
        }
    }
}

@Entity(tableName = "video_projects")
data class VideoProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val surahNumber: Int,
    val backgroundId: String,
    val backgroundType: String, // BUNDLED_IMAGE, LOCAL_IMAGE, LOCAL_VIDEO, ATMOSPHERIC_SCENE
    val backgroundLocalUri: String? = null,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val audioTrimStartMs: Long = 0L,
    val audioTrimEndMs: Long = 0L,
    val audioVolume: Float = 1.0f,
    val backgroundVolume: Float = 0.0f,
    val showCaptions: Boolean = true,
    val showHeading: Boolean = true,
    val updatedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "exported_videos")
data class ExportedVideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val surahNumber: Int,
    val filePath: String,
    val mediaStoreUri: String? = null,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val resolutionLabel: String, // "720x1280" or "1080x1920"
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "imported_backgrounds")
data class ImportedBackgroundEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val uri: String,
    val isVideo: Boolean,
    val durationMs: Long = 0L,
    val addedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "surah_heading_styles")
data class SurahHeadingStyleEntity(
    @PrimaryKey val surahNumber: Int,
    val presetId: String = "amiri_quran__viral_pearl_gold__quran_crest",
    val fontFamilyId: String = "amiri_quran",
    val colorMode: String = "solid",
    val primaryColorArgb: Long = 0xFFFFFFFFL,
    val secondaryColorArgb: Long = 0xFFF2C94CL,
    val tertiaryColorArgb: Long = 0xFFD4AF37L,
    val outlineColorArgb: Long = 0xFF06090CL,
    val outlineWidth: Float = 3.8f,
    val shadowColorArgb: Long = 0xF5000000L,
    val shadowRadius: Float = 18f,
    val glowColorArgb: Long = 0xCCF2C94CL,
    val glowRadius: Float = 12f,
    val embossDepth: Float = 1.6f,
    val opacity: Float = 1.0f,
    val backdropAlpha: Float = 0.0f,
    val ornamentType: String = "quran_crest",
    val fontSizeSp: Float = 44f,
    val positionFractionY: Float = 0.25f,
    val positionFractionX: Float = 0.50f,
    val showDiacritics: Boolean = true,
    val showSubtitle: Boolean = true
) {
    companion object {
        fun defaultFor(surahNumber: Int): SurahHeadingStyleEntity =
            fromPreset(surahNumber, com.example.data.model.CalligraphyCatalog.defaultPreset())

        fun fromPreset(
            surahNumber: Int,
            preset: com.example.data.model.CalligraphyStylePreset,
            existing: SurahHeadingStyleEntity? = null
        ): SurahHeadingStyleEntity {
            val isCrestOrViral = preset.ornament == com.example.data.model.HeadingOrnamentType.QURAN_CREST ||
                preset.colorPreset.highlightHarakatGold ||
                preset.isTrending
            return SurahHeadingStyleEntity(
                surahNumber = surahNumber,
                presetId = preset.id,
                fontFamilyId = preset.fontDef.id,
                colorMode = preset.colorPreset.mode.id,
                primaryColorArgb = preset.colorPreset.primaryArgb,
                secondaryColorArgb = preset.colorPreset.secondaryArgb,
                tertiaryColorArgb = preset.colorPreset.tertiaryArgb,
                outlineColorArgb = preset.colorPreset.outlineArgb,
                outlineWidth = when {
                    preset.ornament == com.example.data.model.HeadingOrnamentType.METALLIC_OUTLINE -> 4.6f
                    isCrestOrViral -> 3.8f
                    else -> 2.4f
                },
                shadowColorArgb = preset.colorPreset.shadowArgb,
                shadowRadius = if (isCrestOrViral) 18f else 14f,
                glowColorArgb = preset.colorPreset.glowArgb,
                glowRadius = if (preset.ornament == com.example.data.model.HeadingOrnamentType.RADIAL_HALO) 22f else 10f,
                embossDepth = when {
                    preset.ornament == com.example.data.model.HeadingOrnamentType.EMBOSSED_3D -> 3.6f
                    isCrestOrViral -> 1.6f
                    else -> 0.8f
                },
                opacity = existing?.opacity ?: 1.0f,
                backdropAlpha = preset.colorPreset.backdropAlpha,
                ornamentType = preset.ornament.id,
                fontSizeSp = existing?.fontSizeSp?.coerceAtLeast(40f) ?: 44f,
                positionFractionY = existing?.positionFractionY ?: 0.25f,
                positionFractionX = existing?.positionFractionX ?: 0.50f,
                showDiacritics = existing?.showDiacritics ?: true,
                showSubtitle = existing?.showSubtitle ?: true
            )
        }
    }
}

@Entity(tableName = "favorite_calligraphy_styles")
data class FavoriteStyleEntity(
    @PrimaryKey val styleId: String,
    val isFavorite: Boolean = false,
    val lastUsedAtMs: Long = 0L
)

@Entity(tableName = "saved_color_palettes")
data class SavedColorPaletteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorMode: String,
    val primaryArgb: Long,
    val secondaryArgb: Long,
    val tertiaryArgb: Long,
    val outlineArgb: Long,
    val createdAtMs: Long = System.currentTimeMillis()
)
