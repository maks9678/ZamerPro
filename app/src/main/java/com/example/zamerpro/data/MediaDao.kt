package com.example.zamerpro.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import com.example.zamerpro.model.HouseMedia
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDao {
    @Query("SELECT * FROM house_media WHERE houseId = :houseId ORDER BY createdAt DESC")
    fun getForHouse(houseId: String): Flow<List<HouseMedia>>

    @Insert
    suspend fun insert(media: HouseMedia): Long

    @Delete
    suspend fun delete(media: HouseMedia)
}
