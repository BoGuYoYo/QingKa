package com.huang.qingka.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
  entities = [FoodEntry::class, WeightEntry::class, ExerciseEntry::class],
  version = 2,
  exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun foodDao(): FoodDao
  abstract fun weightDao(): WeightDao
  abstract fun exerciseDao(): ExerciseDao

  companion object {
    val MIGRATION_1_2 = object : Migration(1, 2) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE food_entries ADD COLUMN subItemsJson TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE food_entries ADD COLUMN aiNote TEXT NOT NULL DEFAULT ''")
      }
    }
  }
}
