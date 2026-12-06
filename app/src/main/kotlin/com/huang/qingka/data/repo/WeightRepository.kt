package com.huang.qingka.data.repo

import com.huang.qingka.data.db.WeightDao
import com.huang.qingka.data.db.WeightEntry
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class WeightRepository @Inject constructor(
  private val weightDao: WeightDao,
) {
  fun observeAllDesc(): Flow<List<WeightEntry>> = weightDao.observeAllDesc()

  fun observeAllAsc(): Flow<List<WeightEntry>> = weightDao.observeAllAsc()

  fun observeLatest(): Flow<WeightEntry?> = weightDao.observeLatest()

  fun observeRangeAsc(startDay: Long, endDay: Long): Flow<List<WeightEntry>> =
    weightDao.observeRangeAsc(startDay, endDay)

  suspend fun addWeight(epochDay: Long, kg: Double): Long =
    weightDao.insert(WeightEntry(epochDay = epochDay, kg = kg))

  suspend fun deleteWeight(id: Long) = weightDao.deleteById(id)
}
