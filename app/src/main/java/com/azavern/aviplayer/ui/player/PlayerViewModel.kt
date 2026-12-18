package com.azavern.aviplayer.ui.player

import androidx.lifecycle.ViewModel
import com.azavern.aviplayer.player.session.PlaybackSession
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** The Activity attaches to the application-owned session. */
@HiltViewModel
class PlayerViewModel @Inject constructor(val session: PlaybackSession) : ViewModel()
