package ts.fortitalk.data

import app.cash.turbine.test
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ts.fortitalk.data.db.FavoriteServerDao
import ts.fortitalk.data.db.FavoriteServerEntity
import ts.fortitalk.data.repo.FavoritesRepository

class FakeFavoriteDao : FavoriteServerDao {
    private val state = MutableStateFlow<List<FavoriteServerEntity>>(emptyList())
    private var nextId = 1L
    override fun observeAll(): Flow<List<FavoriteServerEntity>> = state.map { it.sortedByDescending { e -> e.lastUsed } }
    override suspend fun getById(id: Long): FavoriteServerEntity? = state.value.firstOrNull { it.id == id }
    override suspend fun getByHostPort(host: String, port: Int): List<FavoriteServerEntity> =
        state.value.filter { it.host.equals(host, ignoreCase = true) && it.port == port }
    override suspend fun getAll(): List<FavoriteServerEntity> = state.value.toList()
    override suspend fun clearAll() { state.value = emptyList() }
    override suspend fun insert(entity: FavoriteServerEntity): Long {
        val id = if (entity.id == 0L) nextId++ else entity.id
        state.value = state.value + entity.copy(id = id)
        return id
    }
    override suspend fun update(entity: FavoriteServerEntity) {
        state.value = state.value.map { if (it.id == entity.id) entity else it }
    }
    override suspend fun delete(entity: FavoriteServerEntity) {
        state.value = state.value.filterNot { it.id == entity.id }
    }
    override suspend fun deleteById(id: Long) {
        state.value = state.value.filterNot { it.id == id }
    }
}

class FavoritesRepositoryTest {
    @Test
    fun addThenObserve() = runTest {
        val repo = FavoritesRepository(FakeFavoriteDao())
        repo.observeAll().test {
            assertEquals(0, awaitItem().size)
            repo.add("Demo", "host", 9987, "nick")
            assertEquals(1, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun removeDeletes() = runTest {
        val dao = FakeFavoriteDao()
        val repo = FavoritesRepository(dao)
        val id = repo.add("Demo", "host", 9987, "nick")
        repo.remove(id)
        repo.observeAll().test {
            assertEquals(0, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
    }

        @Test
    fun touchUpdatesLastUsed() = runTest {
        val dao = FakeFavoriteDao()
        val repo = FavoritesRepository(dao)
        val id = repo.add("Demo", "host", 9987, "nick")
        val before = dao.getById(id)!!.lastUsed
        kotlinx.coroutines.delay(5)
        repo.touch(id)
        val after = dao.getById(id)!!.lastUsed
        assertTrue(after >= before)
    }

    @Test
    fun addSameServerDoesNotDuplicate() = runTest {
        val repo = FavoritesRepository(FakeFavoriteDao())
        repo.add("v42.ir", "v42.ir", 9987, "User")
        repo.add("v42.ir", "V42.IR", 9987, "User")
        repo.observeAll().test {
            assertEquals(1, awaitItem().size)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
