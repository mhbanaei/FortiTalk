package ts.fortitalk.engine.model

data class ConnectParams(
    val host: String,
    val port: Int,
    val nickname: String,
    val password: String = "",
    val identityId: String? = null
)