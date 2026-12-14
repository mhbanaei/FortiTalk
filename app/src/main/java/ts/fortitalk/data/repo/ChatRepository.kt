package ts.fortitalk.data.repo

import kotlinx.coroutines.flow.Flow
import ts.fortitalk.data.db.ChatMessageDao
import ts.fortitalk.data.db.ChatMessageEntity

class ChatRepository(private val dao: ChatMessageDao) {
    fun observeChannel(channelId: Int): Flow<List<ChatMessageEntity>> = dao.observeByChannel(channelId)
    suspend fun append(channelId: Int, senderId: Int, senderName: String, text: String, isPrivate: Boolean = false): Long =
        dao.insert(ChatMessageEntity(channelId = channelId, senderId = senderId, senderName = senderName, text = text, timestamp = System.currentTimeMillis(), isPrivate = isPrivate))
    suspend fun clear(channelId: Int) = dao.clearChannel(channelId)
}