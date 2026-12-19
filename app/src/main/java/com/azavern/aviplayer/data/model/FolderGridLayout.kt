package com.azavern.aviplayer.data.model

enum class FolderGridLayout(val columns: Int) {
    LIST(1),
    GRID(2),
    MEDIUM(3),
    COMPACT(4);

    companion object {
        val Default = COMPACT

        fun fromColumns(columns: Int?): FolderGridLayout =
            entries.firstOrNull { it.columns == columns } ?: Default
    }
}
