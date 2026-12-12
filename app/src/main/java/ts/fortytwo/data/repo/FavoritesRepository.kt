package ts.fortytwo.data.repo

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ts.fortytwo.data.db.FavoriteServerDao
import ts.fortytwo.data.db.FavoriteServerEntity

class FavoritesRepository(private val dao: FavoriteServerDao) {
    fun observeAll(): Flow<List<FavoriteServerEntity>> = dao.observeAll()
    suspend fun add(name: String, host: String, port: Int, nickname: String): Long =
        dao.insert(FavoriteServerEntity(name = name, host = host, port = port, nickname = nickname, lastUsed = System.currentTimeMillis()))
    suspend fun remove(id: Long) = dao.deleteById(id)
    suspend fun touch(id: Long) {
        dao.getById(id)?.let { dao.update(it.copy(lastUsed = System.currentTimeMillis())) }
    }
}