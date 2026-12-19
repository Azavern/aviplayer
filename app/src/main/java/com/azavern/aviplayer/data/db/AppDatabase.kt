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
        SubtitleFolderEntity::class,
        com.azavern.aviplayer.data.db.entity.TodayStateEntity::class,
        com.azavern.aviplayer.data.db.entity.TodayMediaEntity::class
    ],
    version = 8,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 1, to = 2),
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5, spec = SeedSubtitleDocuments::class),
        AutoMigration(from = 5, to = 6),
        AutoMigration(from = 6, to = 7),
        AutoMigration(from = 7, to = 8, spec = ReserveTodayName::class)
    ]
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun audioTrackPreferenceDao(): AudioTrackPreferenceDao

    abstract fun subtitlePreferenceDao(): SubtitlePreferenceDao

    abstract fun playbackStateDao(): PlaybackStateDao

    abstract fun todayDao(): com.azavern.aviplayer.data.db.dao.TodayDao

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

class ReserveTodayName : AutoMigrationSpec {
    override suspend fun onPostMigrate(connection: SQLiteConnection) {
        val names = mutableSetOf<String>()
        connection.prepare("SELECT name FROM playlists").use { rows ->
            while (rows.step()) names.add(rows.getText(0).lowercase(java.util.Locale.ROOT))
        }
        val ids = mutableListOf<Long>()
        connection.prepare("SELECT id FROM playlists WHERE lower(trim(name)) = 'today' ORDER BY id").use { rows ->
            while (rows.step()) ids.add(rows.getLong(0))
        }
        for (id in ids) {
            var suffix = 2
            while ("today ($suffix)" in names) suffix++
            val name = "Today ($suffix)"
            connection.prepare("UPDATE playlists SET name = ? WHERE id = ?").use { row ->
                row.bindText(1, name); row.bindLong(2, id); row.step()
            }
            names.add(name.lowercase(java.util.Locale.ROOT))
        }
    }
}
