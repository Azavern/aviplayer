package com.azavern.aviplayer.data.db

import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.migration.AutoMigrationSpec
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.azavern.aviplayer.data.db.dao.AudioTrackPreferenceDao
import com.azavern.aviplayer.data.db.dao.PlaybackStateDao
import com.azavern.aviplayer.data.db.dao.PlaylistDao
import com.azavern.aviplayer.data.db.dao.PlaylistEntryDao
import com.azavern.aviplayer.data.db.dao.SubtitlePreferenceDao
import com.azavern.aviplayer.data.db.entity.AudioTrackPreferenceEntity
import com.azavern.aviplayer.data.db.entity.PlaybackStateEntity
import com.azavern.aviplayer.data.db.entity.PlaylistEntity
import com.azavern.aviplayer.data.db.entity.PlaylistEntryEntity
import com.azavern.aviplayer.data.db.entity.SubtitleFolderEntity
import com.azavern.aviplayer.data.db.entity.SubtitleDocumentEntity
import com.azavern.aviplayer.data.db.entity.SubtitlePreferenceEntity

/**
 * Database Room aplikasi (Blueprint Bagian 7).
 *
 * Versi 1 (Milestone 2): PlaybackStateEntity.
 * Versi 2 (Milestone 10): + PlaylistEntity & PlaylistEntryEntity.
 * Migrasi 1→2 memakai @AutoMigration karena hanya menambah tabel —
 * data posisi putar (playback_state) tidak disentuh sama sekali.
 * Modul ini Android-only (bukan KMP), jadi `@ConstructedBy` tidak
 * diperlukan — builder memakai `Room.databaseBuilder` klasik dengan
 * driver `AndroidSQLiteDriver` (lihat AppModule).
 */
@Database(
    entities = [
        PlaybackStateEntity::class,
        PlaylistEntity::class,
        PlaylistEntryEntity::class,
        AudioTrackPreferenceEntity::class,
        SubtitlePreferenceEntity::class,
        SubtitleDocumentEntity::class,
        SubtitleFolderEntity::class
    ],
    version = 7,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5, spec = SeedSubtitleDocuments::class),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7)
    ]
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun audioTrackPreferenceDao(): AudioTrackPreferenceDao

    abstract fun subtitlePreferenceDao(): SubtitlePreferenceDao

    abstract fun playbackStateDao(): PlaybackStateDao

    abstract fun playlistDao(): PlaylistDao

    abstract fun playlistEntryDao(): PlaylistEntryDao
}

class SeedSubtitleDocuments : AutoMigrationSpec {
    override suspend fun onPostMigrate(connection: SQLiteConnection) {
        connection.execSQL(
            "INSERT INTO subtitle_document (videoId, documentUri, displayName) " +
                "SELECT videoId, documentUri, NULL FROM subtitle_preference WHERE documentUri IS NOT NULL"
        )
    }
}
