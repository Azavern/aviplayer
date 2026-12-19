package com.azavern.aviplayer.data.model

enum class AudioChannel { SPLASH, BACKGROUND }

data class AudioLevel(
    val enabled: Boolean = true,
    val percent: Int = DEFAULT_PERCENT
) {
    val gain: Float
        get() = if (enabled) percent.coerceIn(0, 100) / 100f else 0f

    companion object {
        const val DEFAULT_PERCENT = 50
    }
}

data class AudioConfig(
    val splash: AudioLevel = AudioLevel(),
    val background: AudioLevel = AudioLevel(),
    val source: BackgroundSource = BackgroundSource()
)
