package com.example.zamerpro

import android.app.Application
import com.example.zamerpro.Dao.AppDatabase
import com.example.zamerpro.Dao.HouseRepository
import com.example.zamerpro.Dao.HouseRepositoryImpl
import com.example.zamerpro.Dao.MaterialsRepository
import com.example.zamerpro.Dao.MaterialsRepositoryImpl
import com.example.zamerpro.Dao.WorkRepository
import com.example.zamerpro.Dao.WorkRepositoryImpl

class ZamerProApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }

    val houseRepository: HouseRepository by lazy {
        HouseRepositoryImpl(database.houseDao(), database.roomDao())
    }

    val materialsRepository: MaterialsRepository by lazy {
        MaterialsRepositoryImpl(database.materialsDao(), database.houseDao())
    }

    val workRepository: WorkRepository by lazy {
        WorkRepositoryImpl(database.workDao(), database.houseDao())
    }
}
