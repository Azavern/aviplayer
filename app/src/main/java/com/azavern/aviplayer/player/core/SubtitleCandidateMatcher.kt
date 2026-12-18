package com.azavern.aviplayer.player.core

/** Basenames are case-sensitive. Only the subtitle extension is case-insensitive. */
internal fun subtitleMatchRank(videoName: String, subtitleName: String): Int? {
    if (!subtitleName.substringAfterLast('.', "").equals("srt", true) &&
        !subtitleName.substringAfterLast('.', "").equals("vtt", true)) return null
    val videoBase = videoName.substringBeforeLast('.', videoName)
    val subtitleBase = subtitleName.substringBeforeLast('.')
    if (videoBase.isEmpty()) return null
    if (subtitleBase == videoBase) return 0
    val suffix = subtitleBase.removePrefix(videoBase)
    return if (subtitleBase.startsWith(videoBase) && suffix.length > 1 && suffix[0] in "._-") 1 else null
}
