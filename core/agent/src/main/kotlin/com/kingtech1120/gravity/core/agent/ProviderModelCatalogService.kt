package com.kingtech1120.gravity.core.agent

import com.kingtech1120.gravity.core.model.ProviderKind
import com.kingtech1120.gravity.core.security.CredentialRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProviderModelCatalogService @Inject constructor(
    private val credentialRepository: CredentialRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchAvailableModels(
        kind: ProviderKind,
        endpointUrl: String,
        providerId: String? = null,
        rawApiKey: String? = null,
    ): List<String> = withContext(Dispatchers.IO) {
        val fallback = kind.suggestedModels()
        val key = rawApiKey?.takeIf { it.isNotBlank() }
            ?: providerId?.let { credentialRepository.readDecryptedApiKey(it) }
        val baseUrl = endpointUrl.ifBlank { kind.defaultBaseUrl }.trimEnd('/')
        if (baseUrl.isBlank()) return@withContext fallback

        val live = runCatching {
            when (kind) {
                ProviderKind.OLLAMA -> {
                    val root = baseUrl.removeSuffix("/v1")
                    val body = httpGet("$root/api/tags", null)
                    val arr = json.parseToJsonElement(body).jsonObject["models"]?.jsonArray.orEmpty()
                    arr.mapNotNull { it.jsonObject["name"]?.jsonPrimitive?.content }
                }
                ProviderKind.GEMINI -> {
                    val root = "https://generativelanguage.googleapis.com/v1beta"
                    val url = if (!key.isNullOrBlank()) "$root/models?key=$key" else "$root/models"
                    val body = httpGet(url, null)
                    val arr = json.parseToJsonElement(body).jsonObject["models"]?.jsonArray.orEmpty()
                    arr.mapNotNull { item ->
                        val obj = item.jsonObject
                        val id = obj["name"]?.jsonPrimitive?.content?.removePrefix("models/") ?: return@mapNotNull null
                        val methods = obj["supportedGenerationMethods"]?.jsonArray
                            ?.mapNotNull { it.jsonPrimitive.content }
                            .orEmpty()
                        val supportsChat = methods.isEmpty() || methods.any { it.equals("generateContent", ignoreCase = true) }
                        val isExcluded = id.contains("embedding", ignoreCase = true) ||
                            id.contains("imagen", ignoreCase = true) ||
                            id.contains("veo", ignoreCase = true) ||
                            id.contains("aqa", ignoreCase = true)
                        if (supportsChat && !isExcluded) id else null
                    }
                }
                ProviderKind.ANTHROPIC -> {
                    val body = httpGet(
                        url = "$baseUrl/models",
                        headers = buildMap {
                            if (!key.isNullOrBlank()) put("x-api-key", key)
                            put("anthropic-version", "2023-06-01")
                        },
                    )
                    val arr = json.parseToJsonElement(body).jsonObject["data"]?.jsonArray.orEmpty()
                    arr.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.content }
                }
                else -> {
                    val body = httpGet(
                        url = "$baseUrl/models",
                        headers = if (!key.isNullOrBlank()) mapOf("Authorization" to "Bearer $key") else emptyMap(),
                    )
                    val arr = json.parseToJsonElement(body).jsonObject["data"]?.jsonArray.orEmpty()
                    arr.mapNotNull { it.jsonObject["id"]?.jsonPrimitive?.content }
                }
            }
        }.getOrDefault(emptyList())

        if (live.isNotEmpty()) (live + fallback).distinct() else fallback
    }

    private fun httpGet(url: String, headers: Map<String, String>?): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/json")
            headers?.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        return try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
