package com.kingtech1120.gravity.core.agent

object SecretRedactionFilter {

    private val secretPatterns = listOf(
        Regex("sk-[A-Za-z0-9_\\-]{16,}"),
        Regex("AIza[0-9A-Za-z_\\-]{20,}"),
        Regex("ghp_[A-Za-z0-9]{20,}"),
        Regex("xox[baprs]-[A-Za-z0-9\\-]{10,}"),
        Regex("(?i)bearer\\s+[A-Za-z0-9._\\-]{12,}"),
        Regex("(?i)(api_key|apikey|secret|password|passwd|auth_token|access_token)\\s*[:=]\\s*\\S+"),
    )

    fun containsSensitiveSecret(text: String): Boolean =
        secretPatterns.any { it.containsMatchIn(text) }

    fun redactSecrets(text: String): String {
        var result = text
        for (pattern in secretPatterns) {
            result = pattern.replace(result, "[REDACTED_SECRET]")
        }
        return result
    }
}
