package com.azavern.aviplayer.player.core

import com.azavern.aviplayer.data.model.AudioTrackIdentity

data class AudioTrackOption(
    val id: String,
    val number: Int,
    val label: String?,
    val language: String?,
    val codec: String?,
    val channelCount: Int?,
    val isSupported: Boolean,
    val isSelected: Boolean,
    val isDefault: Boolean = false,
    val containerId: String? = null
) {
    fun identity() = AudioTrackIdentity(containerId, language, label, codec, channelCount, number)
}
