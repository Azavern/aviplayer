package com.azavern.aviplayer.player.session

internal object BackgroundPlaybackPolicy {
    fun retainAfterStop(serviceHeld: Boolean, explicitAudio: Boolean, autoAudio: Boolean, intendsToPlay: Boolean): Boolean =
        serviceHeld && (explicitAudio || (autoAudio && intendsToPlay))
}
