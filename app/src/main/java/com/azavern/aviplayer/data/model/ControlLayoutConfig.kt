package com.azavern.aviplayer.data.model

import kotlinx.serialization.Serializable

/**
 * Slot kontrol yang dapat ditukar, disimpan sebagai JSON di DataStore. Kiri atas
 * dan elemen tetap kanan atas dikelola UI. Kedua sisi bawah masing-masing punya
 * dua slot, sedangkan posisi kontrol di seluruh area bisa ditukar bebas.
 *
 * Default parameter mempertahankan nilai JSON v1.2.0 yang boleh tidak ditulis
 * serializer. Pakai [Default] untuk instalasi baru dan Reset.
 */
@Serializable
data class ControlLayoutConfig(
    val topLeftSlot: ControlSlot = ControlSlot.EMPTY,
    val topRightSlots: List<ControlSlot> = listOf(ControlSlot.MUTE),
    val centerSlots: List<ControlSlot> = listOf(
        ControlSlot.PREVIOUS, ControlSlot.PLAY_PAUSE, ControlSlot.NEXT
    ),
    val bottomLeftSlots: List<ControlSlot> = listOf(
        ControlSlot.LOCK, ControlSlot.CAPTURE
    ),
    val bottomRightSlots: List<ControlSlot> = listOf(
        ControlSlot.SPEED, ControlSlot.ORIENTATION
    )
) {
    /** Perbaiki layout rusak tanpa menyusun ulang posisi yang sah. */
    fun sanitized(): ControlLayoutConfig {
        if (this == LegacyDefault) return Default

        val seen = mutableSetOf<ControlSlot>()
        fun takeSlot(slot: ControlSlot): ControlSlot? =
            slot.takeIf { it == ControlSlot.EMPTY || seen.add(it) }

        val legacyTopLeft = takeSlot(topLeftSlot)?.takeUnless { it == ControlSlot.EMPTY }
        val topRight = topRightSlots.map(::takeSlot).toMutableList()
        val center = centerSlots.map(::takeSlot).toMutableList()
        val left = bottomLeftSlots.map(::takeSlot)
        val right = bottomRightSlots.map(::takeSlot)
        val bottomLeft = left.take(BOTTOM_LEFT_SIZE).toMutableList()
        val bottomRight = right.take(BOTTOM_RIGHT_SIZE).toMutableList()

        legacyTopLeft?.let { topRight.add(it) }
        topRight.addAll(left.drop(BOTTOM_LEFT_SIZE).filterNotNull())
        topRight.addAll(right.drop(BOTTOM_RIGHT_SIZE).filterNotNull())

        if (seen.add(ControlSlot.SCREEN_RATIO)) {
            val muteIndex = topRight.indexOf(ControlSlot.MUTE)
            topRight.add(if (muteIndex >= 0) muteIndex else topRight.size, ControlSlot.SCREEN_RATIO)
        }

        fun restoreMissing(
            defaults: List<ControlSlot>,
            slots: MutableList<ControlSlot?>
        ) {
            defaults.filter { seen.add(it) }.forEach { slot ->
                val duplicateIndex = slots.indexOf(null)
                when {
                    duplicateIndex >= 0 -> slots[duplicateIndex] = slot
                    slots.size < defaults.size -> slots.add(slot)
                    else -> topRight.add(slot)
                }
            }
        }

        restoreMissing(Default.centerSlots, center)
        restoreMissing(Default.bottomLeftSlots, bottomLeft)
        restoreMissing(Default.bottomRightSlots, bottomRight)
        restoreMissing(listOf(ControlSlot.MUTE), topRight)

        fun List<ControlSlot?>.withEmptySlots(minSize: Int = size): List<ControlSlot> =
            List(maxOf(size, minSize)) { index -> getOrNull(index) ?: ControlSlot.EMPTY }

        return copy(
            topLeftSlot = ControlSlot.EMPTY,
            topRightSlots = topRight.withEmptySlots(),
            centerSlots = center.withEmptySlots(),
            bottomLeftSlots = bottomLeft.withEmptySlots(BOTTOM_LEFT_SIZE),
            bottomRightSlots = bottomRight.withEmptySlots(BOTTOM_RIGHT_SIZE)
        )
    }

    companion object {
        const val BOTTOM_LEFT_SIZE = 2
        const val BOTTOM_RIGHT_SIZE = 2

        private val LegacyDefault = ControlLayoutConfig()

        val Default = ControlLayoutConfig(
            topRightSlots = listOf(ControlSlot.SCREEN_RATIO, ControlSlot.MUTE),
            bottomLeftSlots = listOf(ControlSlot.LOCK, ControlSlot.SPEED),
            bottomRightSlots = listOf(ControlSlot.CAPTURE, ControlSlot.ORIENTATION)
        )
    }
}
