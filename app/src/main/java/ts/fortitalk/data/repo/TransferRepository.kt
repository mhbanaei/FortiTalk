package ts.fortitalk.data.repo

import kotlinx.coroutines.flow.Flow
import ts.fortitalk.data.db.TransferDao
import ts.fortitalk.data.db.TransferEntity

class TransferRepository(private val dao: TransferDao) {
    fun observeAll(): Flow<List<TransferEntity>> = dao.observeAll()
    suspend fun create(id: String, name: String, path: String, size: Long) =
        dao.insert(TransferEntity(id = id, name = name, path = path, size = size))
    suspend fun updateProgress(id: String, progress: Float, status: String) =
        dao.updateProgress(id, progress, status)
    suspend fun remove(id: String) = dao.deleteById(id)
}