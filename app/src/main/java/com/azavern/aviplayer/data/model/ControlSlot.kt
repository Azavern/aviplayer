package com.azavern.aviplayer.data.model

import kotlinx.serialization.Serializable

/**
 * Jenis tombol yang bisa menempati slot kontrol player
 * (Blueprint Bagian 8). Diserialkan sebagai nama enum di JSON layout.
 *
 * SCREEN_RATIO mengganti FIT dan FILL. EMPTY menandai posisi kosong
 * di editor. Nama enum dipertahankan untuk pembacaan JSON lama.
 */
@Serializable
enum class ControlSlot {
    PLAY_PAUSE,
    PREVIOUS,
    NEXT,
    LOCK,
    ORIENTATION,
    CAPTURE,
    SPEED,
    SCREEN_RATIO,
    MUTE,
    EMPTY
}
