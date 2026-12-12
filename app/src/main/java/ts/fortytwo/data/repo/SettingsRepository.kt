package ts.fortytwo.data.repo

import ts.fortytwo.engine.media.VoiceMode
import ts.fortytwo.security.SecureStore

class SettingsRepository(private val store: SecureStore) {
    fun setLastHost(host: String) = store.putString("last_host", host)
    fun getLastHost(): String = store.getString("last_host", "demo.example.com")
    fun setLastPort(port: Int) = store.putString("last_port", port.toString())
    fun getLastPort(): Int = store.getString("last_port", "9987").toIntOrNull() ?: 9987
    fun setLastNickname(nick: String) = store.putString("last_nick", nick)
    fun getLastNickname(): String = store.getString("last_nick", "User")
    fun setDemoBannerAcknowledged(v: Boolean) = store.putString("demo_banner_ack", v.toString())
    fun isDemoBannerAcknowledged(): Boolean = store.getString("demo_banner_ack") == "true"

    fun setCheckForUpdates(v: Boolean) = store.putString("check_updates", v.toString())
    fun isCheckForUpdates(): Boolean = store.getString("check_updates", "true") != "false"

    fun setVoiceMode(mode: VoiceMode) = store.putString("voice_mode", mode.name)
    fun getVoiceMode(): VoiceMode = VoiceMode.entries.firstOrNull { it.name == store.getString("voice_mode") } ?: VoiceMode.OFF
    fun setVoiceThresholdDb(db: Int) = store.putString("voice_threshold_db", db.toString())
    fun getVoiceThresholdDb(): Int = store.getString("voice_threshold_db", "-40").toIntOrNull() ?: -40

    fun setIdentityPassword(serverKey: String, password: String) =
        store.putString("identity_pw_$serverKey", password)

    fun getIdentityPassword(serverKey: String): String = store.getString("identity_pw_$serverKey")

    fun setLastChannelId(id: Int) = store.putString("last_channel", id.toString())
    fun getLastChannelId(): Int = store.getString("last_channel", "1").toIntOrNull() ?: 1
}
