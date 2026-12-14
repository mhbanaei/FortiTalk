package ts.fortitalk.engine.demo

import ts.fortitalk.engine.ServerState
import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.MemberId
import ts.fortitalk.engine.Channel
import ts.fortitalk.engine.Member

object DemoWorld {
    fun channels(): List<Channel> = listOf(
        Channel(ChannelId(1), "Lobby", null, 0),
        Channel(ChannelId(2), "Gaming", null, 1),
        Channel(ChannelId(3), "Voice 1", ChannelId(1), 0),
        Channel(ChannelId(4), "Voice 2", ChannelId(1), 1),
        Channel(ChannelId(5), "Text Chat", ChannelId(2), 0)
    )

    fun members(): List<Member> = listOf(
        Member(MemberId(1), "You", ChannelId(1)),
        Member(MemberId(2), "Alice", ChannelId(1)),
        Member(MemberId(3), "Bob", ChannelId(2))
    )

    fun channelName(id: ChannelId): String = channels().firstOrNull { it.id == id }?.name ?: ""
}