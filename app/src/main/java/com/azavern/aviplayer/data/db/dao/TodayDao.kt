package com.azavern.aviplayer.data.db.dao

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import com.azavern.aviplayer.data.db.entity.TodayStateEntity
import com.azavern.aviplayer.data.db.entity.TodayMediaEntity

@Dao
interface TodayDao {
    @Query("SELECT * FROM today_state WHERE id = 1") suspend fun state(): TodayStateEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun state(value: TodayStateEntity)
    @Query("SELECT * FROM today_media WHERE path = :path LIMIT 1") suspend fun find(path: String): TodayMediaEntity?
    @Query("SELECT * FROM today_media") suspend fun media(): List<TodayMediaEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun media(value: List<TodayMediaEntity>)
    @Query("UPDATE today_media SET excluded = 0") suspend fun restore()
    @Query("DELETE FROM today_media") suspend fun clear()
    @Query("UPDATE today_media SET excluded = 1 WHERE path = :path") suspend fun exclude(path: String)
}
