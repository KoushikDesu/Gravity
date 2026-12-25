package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.ContextAssemblyResult
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.ceil

@Singleton
class ContextManager @Inject constructor() {

    fun estimateTokens(text: String): Int {
        if (text.isEmpty()) return 0
        // Conservative ~3.5 chars per token + framing overhead
        return ceil(text.length / 3.5).toInt() + 4
    }

    fun estimateMessagesTokens(messages: List<Pair<String, String>>): Int =
        messages.sumOf { (_, content) -> estimateTokens(content) + 4 }

    /**
     * Assembles conversation context within [contextWindowTokens] while reserving [responseBudgetTokens].
     * Always preserves system instructions and the latest user prompt, prioritizing recent turns
     * and summarizing trimmed middle turns when needed.
     */
    fun assembleContext(
        systemInstructions: String,
        history: List<Pair<String, String>>,
        currentPrompt: String,
        contextWindowTokens: Int,
        responseBudgetTokens: Int = 4_096,
    ): ContextAssemblyResult {
        val availableBudget = (contextWindowTokens - responseBudgetTokens).coerceAtLeast(1_024)
        val resultMessages = mutableListOf<Pair<String, String>>()
        var usedTokens = 0

        if (systemInstructions.isNotBlank()) {
            val sysTokens = estimateTokens(systemInstructions)
            resultMessages.add("system" to systemInstructions)
            usedTokens += sysTokens
        }

        val promptTokens = estimateTokens(currentPrompt)
        val remainingForHistory = availableBudget - usedTokens - promptTokens

        if (remainingForHistory <= 0) {
            resultMessages.add("user" to currentPrompt)
            val total = estimateMessagesTokens(resultMessages)
            return ContextAssemblyResult(
                messages = resultMessages,
                estimatedTokens = total,
                contextWindowTokens = contextWindowTokens,
                trimmedMessageCount = history.size,
                summaryInserted = false,
                overflowsWindow = total > availableBudget,
            )
        }

        val keptHistory = mutableListOf<Pair<String, String>>()
        var historyTokens = 0
        var trimmedCount = 0

        for (msg in history.asReversed()) {
            val msgTokens = estimateTokens(msg.second) + 4
            if (historyTokens + msgTokens <= remainingForHistory - 120) {
                keptHistory.add(0, msg)
                historyTokens += msgTokens
            } else {
                trimmedCount++
            }
        }

        var summaryInserted = false
        if (trimmedCount > 0) {
            val summaryNote = "[Earlier context summarized: $trimmedCount prior messages omitted to fit the ${contextWindowTokens}-token window while preserving system rules and recent turns.]"
            resultMessages.add("system" to summaryNote)
            summaryInserted = true
        }

        resultMessages.addAll(keptHistory)
        resultMessages.add("user" to currentPrompt)

        val totalEstimated = estimateMessagesTokens(resultMessages)
        return ContextAssemblyResult(
            messages = resultMessages,
            estimatedTokens = totalEstimated,
            contextWindowTokens = contextWindowTokens,
            trimmedMessageCount = trimmedCount,
            summaryInserted = summaryInserted,
            overflowsWindow = totalEstimated > availableBudget,
        )
    }
}
