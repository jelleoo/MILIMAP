package com.example.milipercent.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.milipercent.data.social.SocialCacheDao
import com.example.milipercent.data.social.SocialCacheEntity

@Database(
    entities = [BenefitEntity::class, SeedStateEntity::class, UserEntity::class, FavoriteEntity::class, SocialCacheEntity::class],
    version = 5,
    exportSchema = true,
)
abstract class BenefitDatabase : RoomDatabase() {
    abstract fun benefitDao(): BenefitDao

    abstract fun seedStateDao(): SeedStateDao

    abstract fun accountDao(): AccountDao

    abstract fun favoriteDao(): FavoriteDao

    abstract fun socialCacheDao(): SocialCacheDao

    companion object {
        private const val DATABASE_NAME = "mili_percent.db"

        @Volatile
        private var instance: BenefitDatabase? = null

        fun getInstance(context: Context): BenefitDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BenefitDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
    }
}
