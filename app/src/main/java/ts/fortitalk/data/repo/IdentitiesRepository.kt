package ts.fortitalk.data.repo

import kotlinx.coroutines.flow.Flow
import ts.fortitalk.data.db.IdentityDao
import ts.fortitalk.data.db.IdentityEntity
import ts.fortitalk.security.IdentityCrypto

class IdentitiesRepository(private val dao: IdentityDao, private val crypto: IdentityCrypto) {
    fun observeAll(): Flow<List<IdentityEntity>> = dao.observeAll()
    suspend fun create(name: String, rawBlob: String): Long =
        dao.insert(IdentityEntity(name = name, blobEncrypted = crypto.encrypt(rawBlob), createdAt = System.currentTimeMillis()))
    suspend fun delete(entity: IdentityEntity) = dao.delete(entity)
    fun decrypt(entity: IdentityEntity): String = crypto.decrypt(entity.blobEncrypted)
}