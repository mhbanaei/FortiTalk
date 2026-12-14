package ts.fortitalk.core

object Validation {
    fun validateHost(input: String): Outcome<String> {
        if (input.isBlank()) return Outcome.Err(AppError.Validation("host empty"))
        if (input.length > 253) return Outcome.Err(AppError.Validation("host too long"))
        // IPv6 in brackets
        if (input.startsWith("[") && input.endsWith("]")) {
            val inner = input.substring(1, input.length - 1)
            if (inner.contains(":") && inner.all { it.isHexDigit() || it == ':' }) return Outcome.Ok(input)
            return Outcome.Err(AppError.Validation("invalid ipv6"))
        }
        // IPv4 dotted quad
        if (input.matches(Regex("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$"))) {
            val parts = input.split(".")
            if (parts.all { it.toIntOrNull() in 0..255 }) return Outcome.Ok(input)
            return Outcome.Err(AppError.Validation("invalid ipv4"))
        }
        // hostname labels
        val labels = input.trimEnd('.').split(".")
        for (label in labels) {
            if (label.isEmpty() || label.length > 63) return Outcome.Err(AppError.Validation("bad label"))
            if (label.startsWith("-") || label.endsWith("-")) return Outcome.Err(AppError.Validation("bad label"))
            if (!label.all { it.isLetterOrDigit() || it == '-' }) return Outcome.Err(AppError.Validation("bad char"))
        }
        if (input.contains(" ") || input.any { it.code < 0x20 }) return Outcome.Err(AppError.Validation("control char"))
        return Outcome.Ok(input)
    }

    fun validatePort(input: String): Outcome<Int> {
        if (input.isEmpty()) return Outcome.Err(AppError.Validation("port empty"))
        if (input.length > 1 && input.startsWith("0")) return Outcome.Err(AppError.Validation("leading zero"))
        val n = input.toIntOrNull() ?: return Outcome.Err(AppError.Validation("not int"))
        if (n < 1 || n > 65535) return Outcome.Err(AppError.Validation("out of range"))
        return Outcome.Ok(n)
    }

    fun validateNickname(input: String): Outcome<String> {
        val trimmed = input.trim()
        if (trimmed.length < 3 || trimmed.length > 30) return Outcome.Err(AppError.Validation("bad length"))
        if (trimmed.isBlank()) return Outcome.Err(AppError.Validation("blank"))
        if (trimmed.any { it.code < 0x20 }) return Outcome.Err(AppError.Validation("control char"))
        if (trimmed.all { it.isCombiningMark() }) return Outcome.Err(AppError.Validation("only combining"))
        return Outcome.Ok(trimmed)
    }

    fun validateChannelName(input: String): Outcome<String> {
        if (input.isEmpty() || input.length > 40) return Outcome.Err(AppError.Validation("bad length"))
        if (input.startsWith("/")) return Outcome.Err(AppError.Validation("starts slash"))
        if (input.any { it.code < 0x20 }) return Outcome.Err(AppError.Validation("control char"))
        return Outcome.Ok(input)
    }

    fun validateFilePath(input: String): Outcome<String> {
        if (!input.startsWith("/")) return Outcome.Err(AppError.Validation("not absolute"))
        if (input.length > 1024) return Outcome.Err(AppError.Validation("too long"))
        if (input.contains("\u0000")) return Outcome.Err(AppError.Validation("null byte"))
        if (input.contains("\\")) return Outcome.Err(AppError.Validation("backslash"))
        val segments = input.split("/")
        for (seg in segments) {
            if (seg == "..") return Outcome.Err(AppError.Validation("dotdot"))
            if (seg.length > 255) return Outcome.Err(AppError.Validation("segment too long"))
        }
        return Outcome.Ok(input)
    }

    fun validatePassword(input: String): Outcome<String> {
        if (input.length > 255) return Outcome.Err(AppError.Validation("too long"))
        if (input.any { it.code < 0x20 }) return Outcome.Err(AppError.Validation("control char"))
        return Outcome.Ok(input)
    }

    fun validateBanMinutes(input: Int): Outcome<Int> {
        if (input < 0 || input > 525600) return Outcome.Err(AppError.Validation("out of range"))
        return Outcome.Ok(input)
    }
}

private fun Char.isHexDigit(): Boolean = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'
private fun Char.isCombiningMark(): Boolean = this.code in 0x0300..0x036F || this.code in 0x1AB0..0x1AFF || this.code in 0x1DC0..0x1DFF || this.code in 0x20D0..0x20FF || this.code in 0xFE20..0xFE2F