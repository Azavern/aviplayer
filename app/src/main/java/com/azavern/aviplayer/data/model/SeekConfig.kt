package com.azavern.aviplayer.data.model

/** Durasi double-tap dalam detik. Maju dan mundur diatur terpisah. */
data class SeekConfig(
    val forwardSeconds: Int = DEFAULT_SECONDS,
    val backwardSeconds: Int = DEFAULT_SECONDS
) {
    val forwardMs: Long get() = forwardSeconds * 1000L
    val backwardMs: Long get() = backwardSeconds * 1000L

    companion object {
        const val DEFAULT_SECONDS = 10
        const val MIN_SECONDS = 1
        const val MAX_SECONDS = 180
        private const val MAX_INPUT_DIGITS = 3

        val Default = SeekConfig()
        val PRESETS = listOf(5, 10, 15, 30)

        fun sanitize(seconds: Int): Int =
            if (seconds in MIN_SECONDS..MAX_SECONDS) seconds else DEFAULT_SECONDS

        fun acceptsInput(input: String): Boolean =
            input.length <= MAX_INPUT_DIGITS && input.all { it in '0'..'9' }

        fun parseCustomSeconds(input: String): Int? =
            if (acceptsInput(input)) input.toIntOrNull()?.takeIf { it in MIN_SECONDS..MAX_SECONDS }
            else null
    }
}
