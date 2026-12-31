package com.example.zamerpro

import android.app.Application
import com.example.zamerpro.data.AppDatabase
import com.example.zamerpro.data.HouseMediaRepository
import com.example.zamerpro.data.HouseMediaRepositoryImpl
import com.example.zamerpro.data.HouseRepository
import com.example.zamerpro.data.HouseRepositoryImpl
import com.example.zamerpro.data.MaterialsRepository
import com.example.zamerpro.data.MaterialsRepositoryImpl
import com.example.zamerpro.data.WorkRepository
import com.example.zamerpro.data.WorkRepositoryImpl
import com.example.zamerpro.data.auth.AuthApi
import com.example.zamerpro.data.auth.HttpAuthApi
import com.example.zamerpro.data.auth.PrefsSessionStore
import com.example.zamerpro.data.auth.SessionStore
import com.example.zamerpro.data.chat.ChatApi
import com.example.zamerpro.data.chat.HttpChatApi
import com.example.zamerpro.data.chat.PrefsSiteLinkStore
import com.example.zamerpro.data.chat.SiteLinkStore
import com.example.zamerpro.data.net.Http
import com.yandex.mapkit.MapKitFactory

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

    val mediaRepository: HouseMediaRepository by lazy {
        HouseMediaRepositoryImpl(database.mediaDao())
    }

    private val http by lazy { Http(BuildConfig.AUTH_BASE_URL) }

    val authApi: AuthApi by lazy { HttpAuthApi(http) }

    val chatApi: ChatApi by lazy { HttpChatApi(http) }

    val sessionStore: SessionStore by lazy { PrefsSessionStore(this) }

    val siteLinkStore: SiteLinkStore by lazy { PrefsSiteLinkStore(this) }

    override fun onCreate() {
        super.onCreate()
        // Ключ получают в кабинете разработчика Яндекса и кладут в local.properties
        // как MAPKIT_API_KEY=... (см. local.properties.example). Без ключа карта не
        // инициализируется, а выбор местоположения на экране объекта работает через
        // ручной ввод координат.
        if (BuildConfig.MAPKIT_API_KEY.isNotBlank()) {
            MapKitFactory.setApiKey(BuildConfig.MAPKIT_API_KEY)
            MapKitFactory.initialize(this)
        }
    }
}
