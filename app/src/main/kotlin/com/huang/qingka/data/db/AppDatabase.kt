package com.huang.qingka.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities = [FoodEntry::class, WeightEntry::class, ExerciseEntry::class],
  version = 1,
  exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun foodDao(): FoodDao
  abstract fun weightDao(): WeightDao
  abstract fun exerciseDao(): ExerciseDao
}
