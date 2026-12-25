package com.kingtech1120.gravity.core.agent

object SpokenResponseFormatter {

    private val fencedCodeBlockRegex = Regex("```[\\s\\S]*?```")
    private val inlineCodeRegex = Regex("`([^`]+)`")
    private val markdownLinkRegex = Regex("\\[([^\\]]+)]\\([^)]+\\)")
    private val markdownSymbolsRegex = Regex("[#*_>]+")

    /**
     * Converts an assistant response into concise, safe spoken text:
     * - Redacts any secrets via [SecretRedactionFilter]
     * - Replaces fenced code blocks with a brief summary
     * - Strips Markdown formatting and truncates overly long responses
     */
    fun formatForSpeech(rawResponse: String, maxChars: Int = 360): String {
        if (rawResponse.isBlank()) return ""

        val redacted = SecretRedactionFilter.redactSecrets(rawResponse)
        val withoutCodeBlocks = fencedCodeBlockRegex.replace(redacted, " Code snippet omitted; see chat for details. ")
        val withoutLinks = markdownLinkRegex.replace(withoutCodeBlocks, "$1")
        val withoutInlineCode = inlineCodeRegex.replace(withoutLinks, "$1")
        val cleaned = markdownSymbolsRegex.replace(withoutInlineCode, " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        return if (cleaned.length <= maxChars) {
            cleaned
        } else {
            val cut = cleaned.take(maxChars).substringBeforeLast(' ', cleaned.take(maxChars))
            "$cut. See chat for full details."
        }
    }
}
