package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PlayerProfileEntity::class, MatchRecordEntity::class],
    version = 2,
    exportSchema = false
)
abstract class EmeraldDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE player_profile ADD COLUMN ownedDiceSkinsCsv TEXT NOT NULL DEFAULT 'ivory_bone'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN equippedDiceSkin TEXT NOT NULL DEFAULT 'ivory_bone'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN ownedHopTrailsCsv TEXT NOT NULL DEFAULT 'classic'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN equippedHopTrail TEXT NOT NULL DEFAULT 'classic'")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN lastDailyChestDayEpoch INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE player_profile ADD COLUMN dailyBonusAdDayEpoch INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: EmeraldDatabase? = null

        fun getInstance(context: Context): EmeraldDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    EmeraldDatabase::class.java,
                    "emerald_wilds.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
