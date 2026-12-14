package ts.fortitalk.engine

enum class Capability {
    CONNECT, CHANNELS, CHAT, FILES, VIDEO, AUDIO, ADMIN, OFFLINE_MESSAGES
}

data class EngineInfo(
    val id: String,
    val displayName: String,
    val isSimulated: Boolean,
    val supports: Set<Capability>
)