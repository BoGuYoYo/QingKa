package com.huang.qingka.data.repo

import com.huang.qingka.data.db.ExerciseDao
import com.huang.qingka.data.db.ExerciseEntry
import com.huang.qingka.data.db.FoodDao
import com.huang.qingka.data.db.FoodEntry
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class DiaryRepository @Inject constructor(
  private val foodDao: FoodDao,
  private val exerciseDao: ExerciseDao,
) {
  fun observeFoodsByDay(epochDay: Long): Flow<List<FoodEntry>> = foodDao.observeByDay(epochDay)

  fun observeFoodsInRange(startDay: Long, endDay: Long): Flow<List<FoodEntry>> =
    foodDao.observeRange(startDay, endDay)

  suspend fun getFoodById(id: Long): FoodEntry? = foodDao.getById(id)

  suspend fun addFood(entry: FoodEntry): Long = foodDao.insert(entry)

  suspend fun addFoods(entries: List<FoodEntry>) = foodDao.insertAll(entries)

  suspend fun updateFood(entry: FoodEntry) = foodDao.update(entry)

  suspend fun deleteFood(id: Long): String? {
    val existing = foodDao.getById(id)
    foodDao.deleteById(id)
    val path = existing?.photoPath?.takeIf { it.isNotBlank() } ?: return null
    return if (foodDao.countByPhotoPath(path) == 0) path else null
  }

  fun observeExercisesByDay(epochDay: Long): Flow<List<ExerciseEntry>> =
    exerciseDao.observeByDay(epochDay)

  fun observeExercisesInRange(startDay: Long, endDay: Long): Flow<List<ExerciseEntry>> =
    exerciseDao.observeRange(startDay, endDay)

  suspend fun addExercise(entry: ExerciseEntry): Long = exerciseDao.insert(entry)

  suspend fun deleteExercise(id: Long) = exerciseDao.deleteById(id)
}
