package com.example.zamerpro.di

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.zamerpro.ZamerProApplication
import com.example.zamerpro.ui.auth.AuthViewModel
import com.example.zamerpro.ui.chat.ChatViewModel
import com.example.zamerpro.ui.home.HouseViewModel

import com.example.zamerpro.ui.houses.HousesListViewModel
import com.example.zamerpro.ui.materials.MaterialsViewModel
import com.example.zamerpro.ui.price.PriceViewModel
import com.example.zamerpro.ui.report.HouseReportViewModel
import com.example.zamerpro.ui.room.RoomViewModel
import com.example.zamerpro.ui.sites.SiteViewModel
import com.example.zamerpro.ui.sites.SitesViewModel

class AppViewModelProvider(
    private val application: Application,
    private val houseId: String? = null,
    private val roomId: Int? = null,
    private val siteId: String? = null,
    private val peerId: String? = null,
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val app = application as ZamerProApplication

        return when {
            modelClass.isAssignableFrom(AuthViewModel::class.java) -> {
                AuthViewModel(api = app.authApi, store = app.sessionStore) as T
            }
            modelClass.isAssignableFrom(ChatViewModel::class.java) -> {
                ChatViewModel(requireSiteId(), peerId, app.chatApi, app.sessionStore, app.cacheDir) as T
            }
            modelClass.isAssignableFrom(SitesViewModel::class.java) -> {
                SitesViewModel(app.chatApi, app.sessionStore, app.siteLinkStore) as T
            }
            modelClass.isAssignableFrom(SiteViewModel::class.java) -> {
                SiteViewModel(requireSiteId(), app.chatApi, app.sessionStore) as T
            }
            modelClass.isAssignableFrom(HousesListViewModel::class.java) -> {
                HousesListViewModel(houseRepository = app.houseRepository) as T
            }
            modelClass.isAssignableFrom(HouseViewModel::class.java) -> {
                HouseViewModel(
                    currentHouseId = requireHouseId(),
                    houseRepository = app.houseRepository,
                    mediaRepository = app.mediaRepository,
                ) as T
            }
            modelClass.isAssignableFrom(MaterialsViewModel::class.java) -> {
                MaterialsViewModel(
                    houseId = requireHouseId(),
                    materialsRepository = app.materialsRepository,
                    houseRepository = app.houseRepository,
                ) as T
            }
            modelClass.isAssignableFrom(PriceViewModel::class.java) -> {
                PriceViewModel(
                    idHouse = requireHouseId(),
                    houseRepository = app.houseRepository,
                    workRepository = app.workRepository,
                ) as T
            }
            modelClass.isAssignableFrom(HouseReportViewModel::class.java) -> {
                HouseReportViewModel(
                    application = app,
                    houseId = requireHouseId(),
                    houseRepository = app.houseRepository,
                    materialsRepository = app.materialsRepository,
                    workRepository = app.workRepository,
                ) as T
            }
            modelClass.isAssignableFrom(RoomViewModel::class.java) -> {
                RoomViewModel(
                    houseId = requireHouseId(),
                    currentRoomId = roomId,
                    repository = app.houseRepository,
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }

    private fun requireSiteId(): String =
        siteId ?: throw IllegalArgumentException("siteId is required")

    private fun requireHouseId(): String {
        return houseId ?: throw IllegalArgumentException("houseId is required")
    }
}
