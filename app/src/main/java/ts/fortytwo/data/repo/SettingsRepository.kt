package ts.fortytwo.data.repo

import ts.fortytwo.security.SecureStore

class SettingsRepository(private val store: SecureStore) {
    fun setLastHost(host: String) = store.putString("last_host", host)
    fun getLastHost(): String = store.getString("last_host")
    fun setLastPort(port: Int) = store.putString("last_port", port.toString())
    fun getLastPort(): Int = store.getString("last_port", "9987").toIntOrNull() ?: 9987
    fun setLastNickname(nick: String) = store.putString("last_nick", nick)
    fun getLastNickname(): String = store.getString("last_nick")
    fun setDemoBannerAcknowledged(v: Boolean) = store.putString("demo_banner_ack", v.toString())
    fun isDemoBannerAcknowledged(): Boolean = store.getString("demo_banner_ack") == "true"
}