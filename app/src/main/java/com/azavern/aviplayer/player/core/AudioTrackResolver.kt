package com.azavern.aviplayer.player.core

import com.azavern.aviplayer.data.model.AudioTrackIdentity
import com.azavern.aviplayer.data.model.AudioTrackRules
import com.azavern.aviplayer.data.model.normalizedAudioLanguage

/** Null leaves Media3 on its automatic selection for this item. */
internal fun resolveAudioTrack(rules: AudioTrackRules, tracks: List<AudioTrackOption>): AudioTrackOption? {
    val supported = tracks.filter { it.isSupported }
    fun languageTrack(language: String): AudioTrackOption? {
        val matching = supported.filter { normalizedAudioLanguage(it.language) == language }
        return matching.firstOrNull { it.isDefault } ?: matching.firstOrNull()
    }

    if (rules.settings.useVideo) {
        rules.video?.let { preference ->
            val identity = preference.track ?: return null
            val matching = supported.filter { it.matches(identity) }
            if (identity.containerId != null) {
                matching.firstOrNull { it.containerId == identity.containerId }?.let { return it }
            }
            matching.singleOrNull()?.let { return it }
            matching.firstOrNull { it.number == identity.number }?.let { return it }
        }
    }
    if (rules.settings.useFolder) {
        rules.folder?.let { preference ->
            val language = preference.language ?: return null
            languageTrack(language)?.let { return it }
        }
    }
    return if (rules.settings.useGlobal) rules.settings.globalLanguage?.let(::languageTrack) else null
}

private fun AudioTrackOption.matches(identity: AudioTrackIdentity): Boolean =
    normalizedAudioLanguage(language) == normalizedAudioLanguage(identity.language) &&
        label == identity.label && codec == identity.codec && channelCount == identity.channels
