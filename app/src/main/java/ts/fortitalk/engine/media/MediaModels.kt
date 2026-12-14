package ts.fortitalk.engine.media

import ts.fortitalk.engine.model.ChannelId
import ts.fortitalk.engine.model.MemberId

enum class VideoKind { CAMERA, SCREEN_SHARE }

data class VideoParticipant(
    val memberId: MemberId,
    val kind: VideoKind,
    val isSelf: Boolean = false,
)

data class ChannelFile(
    val name: String,
    val path: String,
    val sizeBytes: Long = 0,
    val isDirectory: Boolean = false,
)

enum class VoiceMode { PUSH_TO_TALK, VOICE_ACTIVATION, OFF }

data class VoiceSettings(
    val mode: VoiceMode = VoiceMode.OFF,
    val thresholdDb: Int = -40,
    val pushToTalkKey: String = "PTT",
)
