package ts.fortytwo.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteServerDao {
    @Query("SELECT * FROM favorite_servers ORDER BY lastUsed DESC")
    fun observeAll(): Flow<List<FavoriteServerEntity>>

    @Query("SELECT * FROM favorite_servers WHERE id = :id")
    suspend fun getById(id: Long): FavoriteServerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: FavoriteServerEntity): Long

    @Update
    suspend fun update(entity: FavoriteServerEntity)

    @Delete
    suspend fun delete(entity: FavoriteServerEntity)

    @Query("DELETE FROM favorite_servers WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface IdentityDao {
    @Query("SELECT * FROM identities ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<IdentityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: IdentityEntity): Long

    @Delete
    suspend fun delete(entity: IdentityEntity)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE channelId = :channelId ORDER BY timestamp ASC")
    fun observeByChannel(channelId: Int): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insert(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE channelId = :channelId")
    suspend fun clearChannel(channelId: Int)
}

@Dao
interface TransferDao {
    @Query("SELECT * FROM transfers ORDER BY rowid DESC")
    fun observeAll(): Flow<List<TransferEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: TransferEntity)

    @Query("UPDATE transfers SET progress = :progress, status = :status WHERE id = :id")
    suspend fun updateProgress(id: String, progress: Float, status: String)

    @Query("DELETE FROM transfers WHERE id = :id")
    suspend fun deleteById(id: String)
}