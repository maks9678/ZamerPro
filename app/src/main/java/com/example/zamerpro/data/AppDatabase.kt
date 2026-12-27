package com.example.zamerpro.data

import android.content.Context
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.zamerpro.model.House
import com.example.zamerpro.model.HouseMedia
import com.example.zamerpro.model.Material
import com.example.zamerpro.model.Opening
import com.example.zamerpro.model.Room
import com.example.zamerpro.model.Work

@Database(
    entities = [House::class, Room::class, Opening::class, Material::class, Work::class, HouseMedia::class],
    version = 23,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun houseDao(): HomeDao
    abstract fun roomDao(): RoomDao
    abstract fun materialsDao(): MaterialsDao
    abstract fun workDao(): WorkDao
    abstract fun mediaDao(): MediaDao

    companion object {
        /** Описание и фото/видео объекта, выбор местоположения на карте. */
        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE houses ADD COLUMN description TEXT")
                db.execSQL("ALTER TABLE houses ADD COLUMN latitude REAL")
                db.execSQL("ALTER TABLE houses ADD COLUMN longitude REAL")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS house_media (" +
                        "id INTEGER NOT NULL, houseId TEXT NOT NULL, type TEXT NOT NULL, " +
                        "uri TEXT NOT NULL, createdAt INTEGER NOT NULL, PRIMARY KEY(id), " +
                        "FOREIGN KEY(houseId) REFERENCES houses(id) ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_house_media_houseId ON house_media(houseId)")
            }
        }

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
                    .addMigrations(MIGRATION_22_23)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
