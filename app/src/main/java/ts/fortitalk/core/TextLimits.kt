package ts.fortitalk.core

object TextLimits {
    fun capForDisplay(s: String, max: Int): String {
        if (s.length <= max) return s
        val sb = StringBuilder()
        var i = 0
        while (i < s.length && sb.length < max - 1) {
            val cp = s.codePointAt(i)
            val chars = Character.charCount(cp)
            if (sb.length + chars > max - 1) break
            sb.append(s, i, i + chars)
            i += chars
        }
        sb.append("\u2026")
        return sb.toString()
    }
}