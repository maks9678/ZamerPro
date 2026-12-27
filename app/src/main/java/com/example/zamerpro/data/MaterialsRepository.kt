package com.example.zamerpro.data

import com.example.zamerpro.model.Material
import com.example.zamerpro.di.Result
import com.example.zamerpro.di.safeCall
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

interface MaterialsRepository {
    fun getAllMaterials(): Flow<List<Material>>
    fun getMaterialsByIds(ids: List<Int>): Flow<List<Material>>
    fun getHouseMaterials(houseId: String): Flow<List<Material>>
    suspend fun insert(material: Material): Long
    suspend fun update(material: Material)
    suspend fun delete(material: Material)
    suspend fun addMaterialToHouse(houseId: String, materialId: Int): Result<Unit>
    suspend fun removeMaterialFromHouse(houseId: String, materialId: Int): Result<Unit>
}

class MaterialsRepositoryImpl(
    private val materialsDao: MaterialsDao,
    private val homeDao: HomeDao,
) : MaterialsRepository {

    override fun getAllMaterials(): Flow<List<Material>> = materialsDao.getAllMaterials()

    override fun getMaterialsByIds(ids: List<Int>): Flow<List<Material>> {
        if (ids.isEmpty()) return flowOf(emptyList())
        return materialsDao.getMaterialsByIds(ids)
    }

    override fun getHouseMaterials(houseId: String): Flow<List<Material>> {
        return homeDao.getHouseByIdFlow(houseId).flatMapLatest { house ->
            getMaterialsByIds(house?.listMaterial.orEmpty())
        }
    }

    override suspend fun insert(material: Material): Long = materialsDao.insert(material)

    override suspend fun update(material: Material) = materialsDao.update(material)

    override suspend fun delete(material: Material) = materialsDao.delete(material)

    override suspend fun addMaterialToHouse(houseId: String, materialId: Int): Result<Unit> =
        safeCall {
            val house = homeDao.getHouseByIdSuspend(houseId) ?: return@safeCall
            if (materialId in house.listMaterial) return@safeCall
            homeDao.updateHouse(house.copy(listMaterial = house.listMaterial + materialId))
        }

    override suspend fun removeMaterialFromHouse(houseId: String, materialId: Int): Result<Unit> =
        safeCall {
            val house = homeDao.getHouseByIdSuspend(houseId) ?: return@safeCall
            homeDao.updateHouse(house.copy(listMaterial = house.listMaterial.filter { it != materialId }))
        }
}
