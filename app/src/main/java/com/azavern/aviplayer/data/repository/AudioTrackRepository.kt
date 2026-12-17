package com.azavern.aviplayer.data.repository

import com.azavern.aviplayer.data.db.AppDatabase
import com.azavern.aviplayer.data.db.entity.AudioTrackPreferenceEntity
import com.azavern.aviplayer.data.model.AudioTrackIdentity
import com.azavern.aviplayer.data.model.AudioTrackPreference
import com.azavern.aviplayer.data.model.AudioTrackRules
import com.azavern.aviplayer.data.model.AudioTrackScope
import com.azavern.aviplayer.data.model.AudioTrackSettings
import com.azavern.aviplayer.data.model.StoredFolderAudio
import com.azavern.aviplayer.data.model.normalizedAudioLanguage
import com.azavern.aviplayer.data.source.PreferenceDataSource
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class AudioTrackRepository @Inject constructor(
    database: AppDatabase,
    private val prefs: PreferenceDataSource
) {
    private val dao = database.audioTrackPreferenceDao()
    val settings = prefs.audioTrackSettings()
    val folders = dao.folders().map { rows -> rows.map { StoredFolderAudio(it.mediaKey, it.language) } }

    fun folderKey(path: String): String? = File(path).takeIf { it.isAbsolute }?.parentFile
        ?.normalize()?.path

    suspend fun rules(videoId: String, path: String): AudioTrackRules {
        val rows = dao.forItem(videoId, folderKey(path))
        return AudioTrackRules(
            settings = settings.first(),
            video = rows.firstOrNull { it.scope == AudioTrackScope.FILE.name }?.preference(),
            folder = rows.firstOrNull { it.scope == AudioTrackScope.FOLDER.name }?.preference()
        )
    }

    suspend fun updateSettings(update: (AudioTrackSettings) -> AudioTrackSettings) =
        prefs.updateAudioTrackSettings(update)

    suspend fun save(scope: AudioTrackScope, videoId: String, path: String, track: AudioTrackIdentity?) {
        val language = normalizedAudioLanguage(track?.language)
        require(scope == AudioTrackScope.FILE || track == null || language != null)
        if (scope == AudioTrackScope.GLOBAL) {
            updateSettings { it.copy(globalLanguage = language) }
            return
        }
        val key = if (scope == AudioTrackScope.FILE) videoId else requireNotNull(folderKey(path))
        val identity = track.takeIf { scope == AudioTrackScope.FILE }
        dao.upsert(
            AudioTrackPreferenceEntity(
                scope = scope.name,
                mediaKey = key,
                language = language,
                containerId = identity?.containerId,
                label = identity?.label,
                codec = identity?.codec,
                channels = identity?.channels,
                trackNumber = identity?.number
            )
        )
    }

    suspend fun deleteFolder(key: String) = dao.deleteFolder(key)

    suspend fun resetVideos() = dao.resetVideos()

    private fun AudioTrackPreferenceEntity.preference() = AudioTrackPreference(
        language = language,
        track = trackNumber?.let { AudioTrackIdentity(containerId, language, label, codec, channels, it) }
    )
}
