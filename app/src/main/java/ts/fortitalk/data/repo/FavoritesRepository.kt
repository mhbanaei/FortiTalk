package ts.fortitalk.data.repo

import kotlinx.coroutines.flow.Flow
import ts.fortitalk.data.db.FavoriteServerDao
import ts.fortitalk.data.db.FavoriteServerEntity
import ts.fortitalk.security.IdentityCrypto

class FavoritesRepository(
    private val dao: FavoriteServerDao,
    private val crypto: IdentityCrypto? = null,
) {
    fun observeAll(): Flow<List<FavoriteServerEntity>> = dao.observeAll()

    suspend fun add(name: String, host: String, port: Int, nickname: String, password: String = ""): Long {
        val enc = if (password.isEmpty() || crypto == null) "" else crypto.encrypt(password)
        val existing = dao.getByHostPort(host, port)
        if (existing.isNotEmpty()) {
            val server = existing.first()
            dao.update(server.copy(name = name, nickname = nickname, passwordEncrypted = enc, lastUsed = System.currentTimeMillis()))
            return server.id
        }
        return dao.insert(
            FavoriteServerEntity(
                name = name,
                host = host,
                port = port,
                nickname = nickname,
                passwordEncrypted = enc,
                lastUsed = System.currentTimeMillis()
            )
        )
    }

    suspend fun remove(id: Long) = dao.deleteById(id)

    suspend fun touch(id: Long) {
        dao.getById(id)?.let { dao.update(it.copy(lastUsed = System.currentTimeMillis())) }
    }

    fun decryptPassword(entity: FavoriteServerEntity): String {
        if (entity.passwordEncrypted.isBlank() || crypto == null) return ""
        return try {
            crypto.decrypt(entity.passwordEncrypted)
        } catch (e: Exception) {
            ""
        }
    }
}
