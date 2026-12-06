package com.huang.qingka.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
  @Query("SELECT * FROM food_entries WHERE epochDay = :epochDay ORDER BY createdAt DESC")
  fun observeByDay(epochDay: Long): Flow<List<FoodEntry>>

  @Query("SELECT * FROM food_entries WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay ASC, createdAt ASC")
  fun observeRange(startDay: Long, endDay: Long): Flow<List<FoodEntry>>

  @Query("SELECT * FROM food_entries WHERE id = :id LIMIT 1")
  suspend fun getById(id: Long): FoodEntry?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: FoodEntry): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAll(entries: List<FoodEntry>)

  @Update
  suspend fun update(entry: FoodEntry)

  @Query("SELECT COUNT(*) FROM food_entries WHERE photoPath = :photoPath")
  suspend fun countByPhotoPath(photoPath: String): Int

  @Query("DELETE FROM food_entries WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface WeightDao {
  @Query("SELECT * FROM weight_entries ORDER BY epochDay DESC, createdAt DESC")
  fun observeAllDesc(): Flow<List<WeightEntry>>

  @Query("SELECT * FROM weight_entries ORDER BY epochDay DESC, createdAt DESC LIMIT 1")
  fun observeLatest(): Flow<WeightEntry?>

  @Query("SELECT * FROM weight_entries WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay ASC, createdAt ASC")
  fun observeRangeAsc(startDay: Long, endDay: Long): Flow<List<WeightEntry>>

  @Query("SELECT * FROM weight_entries ORDER BY epochDay ASC, createdAt ASC")
  fun observeAllAsc(): Flow<List<WeightEntry>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: WeightEntry): Long

  @Query("DELETE FROM weight_entries WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface ExerciseDao {
  @Query("SELECT * FROM exercise_entries WHERE epochDay = :epochDay ORDER BY createdAt DESC")
  fun observeByDay(epochDay: Long): Flow<List<ExerciseEntry>>

  @Query("SELECT * FROM exercise_entries WHERE epochDay BETWEEN :startDay AND :endDay ORDER BY epochDay ASC")
  fun observeRange(startDay: Long, endDay: Long): Flow<List<ExerciseEntry>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(entry: ExerciseEntry): Long

  @Query("DELETE FROM exercise_entries WHERE id = :id")
  suspend fun deleteById(id: Long)
}
