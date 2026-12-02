package com.tanusha.topoff.data

import com.tanusha.topoff.data.db.FillUpDao
import com.tanusha.topoff.data.db.toEntity
import com.tanusha.topoff.data.db.toModel
import com.tanusha.topoff.model.FillUp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The one place the rest of the app goes to for fill-ups. Hides the database details. */
class FillUpRepository(private val dao: FillUpDao) {

    val fillUps: Flow<List<FillUp>> =
        dao.observeAll().map { rows -> rows.map { it.toModel() } }

    suspend fun add(fillUp: FillUp) = dao.insert(fillUp.toEntity())

    suspend fun update(fillUp: FillUp) = dao.update(fillUp.toEntity())

    suspend fun delete(fillUp: FillUp) = dao.delete(fillUp.toEntity())

    suspend fun loadSampleData() {
        dao.deleteAll()
        dao.insertAll(SampleData.fillUps.map { it.copy(id = 0).toEntity() })
    }

    suspend fun clearAll() = dao.deleteAll()
}
