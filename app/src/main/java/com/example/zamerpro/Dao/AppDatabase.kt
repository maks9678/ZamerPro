package com.example.zamerpro.Dao

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.zamerpro.Class.House
import androidx.room.TypeConverters
import com.example.zamerpro.Class.Converters
import com.example.zamerpro.Class.Material
import com.example.zamerpro.Class.DimensionItem
import com.example.zamerpro.Class.Room
import com.example.zamerpro.Class.Work

@Database(entities = [House::class, Room::class, DimensionItem::class, Material::class, Work::class], version = 22, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun houseDao(): HomeDao
    abstract fun roomDao(): RoomDao
    abstract fun materialsDao(): MaterialsDao
    abstract fun workDao(): WorkDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = androidx.room.Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "zamer_pro_database"
                )
                    // Стираются только базы версий 1..21, созданные до релиза.
                    // Для каждой следующей версии нужна Migration.
                    .fallbackToDestructiveMigrationFrom(true, *IntArray(21) { it + 1 })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}



