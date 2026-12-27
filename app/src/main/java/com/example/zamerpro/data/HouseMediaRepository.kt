package com.example.zamerpro.data

import com.example.zamerpro.di.Result
import com.example.zamerpro.di.safeCall
import com.example.zamerpro.model.HouseMedia
import com.example.zamerpro.model.MediaType
import kotlinx.coroutines.flow.Flow

interface HouseMediaRepository {
    fun getForHouse(houseId: String): Flow<List<HouseMedia>>
    suspend fun addMedia(houseId: String, uri: String, type: MediaType): Result<Unit>
    suspend fun deleteMedia(media: HouseMedia): Result<Unit>
}

class HouseMediaRepositoryImpl(
    private val mediaDao: MediaDao,
) : HouseMediaRepository {

    override fun getForHouse(houseId: String): Flow<List<HouseMedia>> =
        mediaDao.getForHouse(houseId)

    override suspend fun addMedia(houseId: String, uri: String, type: MediaType): Result<Unit> =
        safeCall { mediaDao.insert(HouseMedia(houseId = houseId, type = type, uri = uri)) }

    override suspend fun deleteMedia(media: HouseMedia): Result<Unit> =
        safeCall { mediaDao.delete(media) }
}
