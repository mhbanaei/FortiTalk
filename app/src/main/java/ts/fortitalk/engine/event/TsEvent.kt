package ts.fortitalk.engine.event

import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.MemberId
import ts.fortitalk.engine.model.MessageId

sealed interface TsEvent {
    data class Message(val id: MessageId, val channelId: ChannelId, val senderId: MemberId, val text: String, val timestamp: Long) : TsEvent
    data class Poke(val fromId: MemberId, val message: String) : TsEvent
    data class MemberJoined(val member: MemberInfo) : TsEvent
    data class MemberLeft(val memberId: MemberId) : TsEvent
    data class MemberMoved(val memberId: MemberId, val newChannelId: ChannelId) : TsEvent
    data class MemberUpdated(val member: MemberInfo) : TsEvent
    data class ChannelCreated(val channel: ChannelInfo) : TsEvent
    data class ChannelUpdated(val channel: ChannelInfo) : TsEvent
    data class ChannelDeleted(val channelId: ChannelId) : TsEvent
    data class VideoStarted(val memberId: MemberId) : TsEvent
    data class VideoStopped(val memberId: MemberId) : TsEvent
    data class TransferUpdated(val transferId: String, val progress: Float) : TsEvent
    data class Kicked(val reason: String) : TsEvent
    data class Banned(val reason: String) : TsEvent
    data class ServerMessage(val text: String) : TsEvent
    data class ConnectionLost(val reason: String) : TsEvent
    data class EngineError(val error: String) : TsEvent
}

data class MemberInfo(val id: MemberId, val nickname: String, val channelId: ChannelId)
data class ChannelInfo(val id: ChannelId, val name: String, val parentId: ChannelId?)