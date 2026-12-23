package com.turbogamebooster.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.turbogamebooster.achievements.AchievementEntity
import com.turbogamebooster.achievements.AchievementsDao

@Database(
    entities = [
        GameEntity::class,
        GameProfileEntity::class,
        KeyMappingProfileEntity::class,
        KeyMappingControlEntity::class,
        AchievementEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao
    abstract fun gameProfileDao(): GameProfileDao
    abstract fun keyMappingDao(): KeyMappingDao
    abstract fun achievementsDao(): AchievementsDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "turbo_game_booster.db"
                ).build().also { instance = it }
            }
    }
}
