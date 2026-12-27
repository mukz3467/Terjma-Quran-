package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SurahAudioEntity::class,
        CaptionSegmentEntity::class,
        CaptionStyleEntity::class,
        VideoProjectEntity::class,
        ExportedVideoEntity::class,
        ImportedBackgroundEntity::class,
        SurahHeadingStyleEntity::class,
        FavoriteStyleEntity::class,
        SavedColorPaletteEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class TarjumaDatabase : RoomDatabase() {
    abstract fun surahAudioDao(): SurahAudioDao
    abstract fun captionDao(): CaptionDao
    abstract fun projectDao(): ProjectDao
    abstract fun exportedVideoDao(): ExportedVideoDao
    abstract fun importedBackgroundDao(): ImportedBackgroundDao
    abstract fun headingStyleDao(): HeadingStyleDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE caption_styles ADD COLUMN presetId TEXT NOT NULL DEFAULT 'noto_nastaliq__alabaster_white__glass_pill'")
                db.execSQL("ALTER TABLE caption_styles ADD COLUMN secondaryColorArgb INTEGER NOT NULL DEFAULT ${0xFFEAE3D2L}")
                db.execSQL("ALTER TABLE caption_styles ADD COLUMN boxColorArgb INTEGER NOT NULL DEFAULT ${0xFF061511L}")
                db.execSQL("ALTER TABLE caption_styles ADD COLUMN accentColorArgb INTEGER NOT NULL DEFAULT ${0xFFD4AF37L}")
                db.execSQL("ALTER TABLE caption_styles ADD COLUMN boxStyle TEXT NOT NULL DEFAULT 'glass_pill'")
                db.execSQL("ALTER TABLE caption_styles ADD COLUMN outlineWidth REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE caption_styles ADD COLUMN glowEnabled INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE caption_styles ADD COLUMN positionFractionX REAL NOT NULL DEFAULT 0.5")
                db.execSQL("ALTER TABLE surah_heading_styles ADD COLUMN positionFractionX REAL NOT NULL DEFAULT 0.5")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE caption_styles ADD COLUMN syncOffsetMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: TarjumaDatabase? = null

        fun getInstance(context: Context): TarjumaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TarjumaDatabase::class.java,
                    "tarjuma_studio.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
