package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SurahAudioDao {
    @Query("SELECT * FROM surah_audio_records ORDER BY surahNumber ASC")
    fun observeAll(): Flow<List<SurahAudioEntity>>

    @Query("SELECT * FROM surah_audio_records WHERE surahNumber = :surahNumber LIMIT 1")
    suspend fun getBySurah(surahNumber: Int): SurahAudioEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: SurahAudioEntity)

    @Query("UPDATE surah_audio_records SET lastPositionMs = :positionMs, durationMs = CASE WHEN :durationMs > 0 THEN :durationMs ELSE durationMs END, updatedAtMs = :now WHERE surahNumber = :surahNumber")
    suspend fun updatePlaybackPosition(surahNumber: Int, positionMs: Long, durationMs: Long, now: Long = System.currentTimeMillis())

    @Query("UPDATE surah_audio_records SET isFavorite = :favorite WHERE surahNumber = :surahNumber")
    suspend fun updateFavorite(surahNumber: Int, favorite: Boolean)
}

@Dao
interface CaptionDao {
    @Query("SELECT * FROM caption_segments WHERE surahNumber = :surahNumber ORDER BY startMs ASC, orderIndex ASC")
    fun observeBySurah(surahNumber: Int): Flow<List<CaptionSegmentEntity>>

    @Query("SELECT * FROM caption_segments WHERE surahNumber = :surahNumber ORDER BY startMs ASC, orderIndex ASC")
    suspend fun getBySurah(surahNumber: Int): List<CaptionSegmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(segment: CaptionSegmentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(segments: List<CaptionSegmentEntity>)

    @Query("DELETE FROM caption_segments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM caption_segments WHERE surahNumber = :surahNumber")
    suspend fun clearForSurah(surahNumber: Int)

    @Query("SELECT * FROM caption_styles WHERE surahNumber = :surahNumber LIMIT 1")
    fun observeStyle(surahNumber: Int): Flow<CaptionStyleEntity?>

    @Query("SELECT * FROM caption_styles WHERE surahNumber = :surahNumber LIMIT 1")
    suspend fun getStyle(surahNumber: Int): CaptionStyleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStyle(style: CaptionStyleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllStyles(styles: List<CaptionStyleEntity>)
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM video_projects ORDER BY updatedAtMs DESC")
    fun observeAll(): Flow<List<VideoProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: VideoProjectEntity): Long

    @Query("DELETE FROM video_projects WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ExportedVideoDao {
    @Query("SELECT * FROM exported_videos ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<ExportedVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(video: ExportedVideoEntity): Long

    @Query("DELETE FROM exported_videos WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE exported_videos SET mediaStoreUri = :uri WHERE id = :id")
    suspend fun updateMediaStoreUri(id: Long, uri: String)
}

@Dao
interface ImportedBackgroundDao {
    @Query("SELECT * FROM imported_backgrounds ORDER BY addedAtMs DESC")
    fun observeAll(): Flow<List<ImportedBackgroundEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ImportedBackgroundEntity): Long

    @Query("DELETE FROM imported_backgrounds WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HeadingStyleDao {
    @Query("SELECT * FROM surah_heading_styles ORDER BY surahNumber ASC")
    fun observeAll(): Flow<List<SurahHeadingStyleEntity>>

    @Query("SELECT * FROM surah_heading_styles WHERE surahNumber = :surahNumber LIMIT 1")
    fun observeBySurah(surahNumber: Int): Flow<SurahHeadingStyleEntity?>

    @Query("SELECT * FROM surah_heading_styles WHERE surahNumber = :surahNumber LIMIT 1")
    suspend fun getBySurah(surahNumber: Int): SurahHeadingStyleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(style: SurahHeadingStyleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(styles: List<SurahHeadingStyleEntity>)

    @Query("DELETE FROM surah_heading_styles WHERE surahNumber = :surahNumber")
    suspend fun deleteForSurah(surahNumber: Int)

    @Query("SELECT * FROM favorite_calligraphy_styles ORDER BY lastUsedAtMs DESC")
    fun observeFavoritesAndRecents(): Flow<List<FavoriteStyleEntity>>

    @Query("SELECT * FROM favorite_calligraphy_styles WHERE styleId = :styleId LIMIT 1")
    suspend fun getFavoriteEntry(styleId: String): FavoriteStyleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFavoriteEntry(entry: FavoriteStyleEntity)

    @Query("SELECT * FROM saved_color_palettes ORDER BY createdAtMs DESC")
    fun observePalettes(): Flow<List<SavedColorPaletteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPalette(palette: SavedColorPaletteEntity): Long

    @Query("DELETE FROM saved_color_palettes WHERE id = :id")
    suspend fun deletePalette(id: Long)
}
