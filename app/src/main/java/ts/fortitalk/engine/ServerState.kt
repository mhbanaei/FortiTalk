package ts.fortitalk.engine

import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.MemberId

data class ServerState(
    val status: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val serverName: String = "",
    val channels: List<Channel> = emptyList(),
    val members: List<Member> = emptyList(),
    val myMemberId: MemberId? = null,
    val subscribedChannelIds: Set<ChannelId> = emptySet()
)

enum class ConnectionStatus { DISCONNECTED, CONNECTING, CONNECTED, RECONNECTING }

data class Channel(
    val id: ChannelId,
    val name: String,
    val parentId: ChannelId? = null,
    val order: Int = 0
)

data class Member(
    val id: MemberId,
    val nickname: String,
    val channelId: ChannelId,
    val isTalking: Boolean = false
)