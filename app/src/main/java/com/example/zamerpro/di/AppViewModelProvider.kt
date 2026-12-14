package com.example.zamerpro.di

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.zamerpro.Dao.AppDatabase
import com.example.zamerpro.Dao.HouseRepositoryImpl
import com.example.zamerpro.home.HouseViewModel
import com.example.zamerpro.homes.HousesListViewModel

class AppViewModelProvider(
    private val application: Application,
    private val houseId: String? = null
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val database = AppDatabase.getDatabase(application)
        val repository = HouseRepositoryImpl(
            database.houseDao(), database.roomDao()
        )

        if (modelClass.isAssignableFrom(HousesListViewModel::class.java)) {
            return HousesListViewModel(
                houseRepository = repository
            ) as T
        }
        if (modelClass.isAssignableFrom(HouseViewModel::class.java)) {
            val id =
                houseId ?: throw IllegalArgumentException("houseId is required for HouseViewModel")
            return HouseViewModel(
                currentHouseId = id,
                houseRepository = repository,
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}