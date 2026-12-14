package ts.fortitalk.engine.link

import ts.fortitalk.engine.model.ConnectParams

object TeamSpeakLinkParser {
    fun parse(raw: String): ConnectParams? {
        val s = raw.trim()
        var hostPort = s
        var password = ""
        var nickname = ""
        when {
            s.startsWith("ts3server://") -> hostPort = s.removePrefix("ts3server://")
            s.startsWith("teamspeak://") -> hostPort = s.removePrefix("teamspeak://")
            s.contains("://") -> return null
        }
        val query = hostPort.substringAfter("?", "")
        hostPort = hostPort.substringBefore("?").substringBefore("#").trim('/')
        if (hostPort.isBlank()) return null
        query.split('&').forEach { pair ->
            val k = pair.substringBefore("=")
            val v = parseQueryValue(pair.substringAfter("=", ""))
            when (k.lowercase()) {
                "password" -> password = v
                "nickname", "nick" -> nickname = v
            }
        }
        val bracketed = hostPort.startsWith("[")
        val hostEnd = if (bracketed) hostPort.indexOf(']') + 1 else hostPort.indexOf(':').let { if (it < 0) hostPort.length else it }
        val host = hostPort.substring(0, hostEnd)
        val portPart = hostPort.substring(hostEnd).trimStart(':')
        val port = portPart.toIntOrNull() ?: 9987
        if (port !in 1..65535 || host.isBlank()) return null
        return ConnectParams(host = host, port = port, nickname = nickname, password = password)
    }

    private fun parseQueryValue(v: String): String = try {
        java.net.URLDecoder.decode(v, "UTF-8")
    } catch (e: Exception) {
        v
    }
}
