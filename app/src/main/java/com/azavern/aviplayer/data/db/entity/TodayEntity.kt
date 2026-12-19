package com.azavern.aviplayer.data.db.entity

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "today_state")
data class TodayStateEntity(@PrimaryKey val id: Int = 1, val day: String, val deletedAt: Long = 0L)

@Entity(tableName = "today_media")
data class TodayMediaEntity(@PrimaryKey val mediaId: Long, val path: String, val excluded: Boolean = false)
