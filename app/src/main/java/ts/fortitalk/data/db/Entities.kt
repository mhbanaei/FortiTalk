package ts.fortitalk.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_servers")
data class FavoriteServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val host: String,
    val port: Int,
    val nickname: String,
    val passwordEncrypted: String = "",
    val lastUsed: Long = 0
)

@Entity(tableName = "identities")
data class IdentityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val blobEncrypted: String,
    val createdAt: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Int,
    val senderId: Int,
    val senderName: String,
    val text: String,
    val timestamp: Long,
    val isPrivate: Boolean = false
)

@Entity(tableName = "transfers")
data class TransferEntity(
    @PrimaryKey val id: String,
    val name: String,
    val path: String,
    val size: Long,
    val progress: Float = 0f,
    val status: String = "pending"
)