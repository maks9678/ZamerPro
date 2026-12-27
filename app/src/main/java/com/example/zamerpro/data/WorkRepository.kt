package com.example.zamerpro.data

import com.example.zamerpro.model.Supplies
import com.example.zamerpro.model.Work
import com.example.zamerpro.di.Result
import com.example.zamerpro.di.safeCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull

interface WorkRepository {
    fun getAllWorks(): Flow<List<Work>>
    fun getHouseWorks(houseId: String): Flow<List<Work>>
    suspend fun insert(work: Work): Long
    suspend fun update(work: Work)
    suspend fun addWorkToHouse(houseId: String, workId: Int): Result<Unit>
    suspend fun removeWorkFromHouse(houseId: String, workId: Int): Result<Unit>
    suspend fun addSupplies(houseId: String, supplies: Supplies): Result<Unit>
    suspend fun deleteSupplies(houseId: String, supplies: Supplies): Result<Unit>
}

class WorkRepositoryImpl(
    private val workDao: WorkDao,
    private val homeDao: HomeDao,
) : WorkRepository {

    override fun getAllWorks(): Flow<List<Work>> = workDao.getAllWorks()

    override fun getHouseWorks(houseId: String): Flow<List<Work>> {
        return combine(
            workDao.getAllWorks(),
            homeDao.getHouseByIdFlow(houseId).filterNotNull()
        ) { works, house ->
            works.filter { it.idWork in house.listWork }
        }
    }

    override suspend fun insert(work: Work): Long = workDao.insertWork(work)

    override suspend fun update(work: Work) = workDao.updateWork(work)

    override suspend fun addWorkToHouse(houseId: String, workId: Int): Result<Unit> = safeCall {
        val house = homeDao.getHouseByIdSuspend(houseId) ?: return@safeCall
        if (workId in house.listWork) return@safeCall
        homeDao.updateHouse(house.copy(listWork = house.listWork + workId))
    }

    override suspend fun removeWorkFromHouse(houseId: String, workId: Int): Result<Unit> = safeCall {
        val house = homeDao.getHouseByIdSuspend(houseId) ?: return@safeCall
        homeDao.updateHouse(house.copy(listWork = house.listWork.filter { it != workId }))
    }

    override suspend fun addSupplies(houseId: String, supplies: Supplies): Result<Unit> = safeCall {
        val house = homeDao.getHouseByIdSuspend(houseId) ?: return@safeCall
        homeDao.updateHouse(house.copy(listSupplies = house.listSupplies + supplies))
    }

    override suspend fun deleteSupplies(houseId: String, supplies: Supplies): Result<Unit> =
        safeCall {
            val house = homeDao.getHouseByIdSuspend(houseId) ?: return@safeCall
            val updated = house.listSupplies.toMutableList()
            val index = updated.indexOfFirst {
                it.id == supplies.id && it.name == supplies.name && it.price == supplies.price
            }
            if (index >= 0) updated.removeAt(index)
            homeDao.updateHouse(house.copy(listSupplies = updated))
        }
}
