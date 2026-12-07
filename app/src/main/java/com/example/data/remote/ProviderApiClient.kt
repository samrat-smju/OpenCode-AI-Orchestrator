package com.example.data.remote

import com.example.data.local.ProviderType
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class ProviderTestResult(
  val success: Boolean,
  val latencyMs: Long,
  val message: String,
  val discoveredModels: List<DiscoveredModel> = emptyList(),
)

class ProviderApiClient(
  private val httpClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(10, TimeUnit.SECONDS)
    .readTimeout(90, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()
) {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  suspend fun testConnectionAndDiscoverModels(
    provider: ProviderType,
    apiKey: String,
    baseUrl: String,
  ): ProviderTestResult = withContext(Dispatchers.IO) {
    val cleanBase = baseUrl.trim().trimEnd('/').ifEmpty { provider.defaultBaseUrl }
    val start = System.currentTimeMillis()
    try {
      if (provider == ProviderType.GEMINI) {
        val req = Request.Builder()
          .url("$cleanBase/v1beta/models?key=$apiKey")
          .get()
          .build()
        httpClient.newCall(req).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          val latency = System.currentTimeMillis() - start
          if (!resp.isSuccessful) {
            val err = OpenCodeClient.classifyMessageToFailure(resp.code, body)
            return@withContext ProviderTestResult(false, latency, "HTTP ${resp.code}: ${err.message}")
          }
          val models = parseGeminiModels(body)
          return@withContext ProviderTestResult(
            success = true,
            latencyMs = latency,
            message = "Connected • ${models.size} models discovered",
            discoveredModels = models,
          )
        }
      } else {
        val modelsUrl =
          if (cleanBase.endsWith("/v1")) "$cleanBase/models"
          else "$cleanBase/models"
        val builder = Request.Builder()
          .url(modelsUrl)
          .header("Authorization", "Bearer $apiKey")
          .get()
        if (provider == ProviderType.OPENROUTER) {
          builder.header("HTTP-Referer", "https://opencode.ai")
          builder.header("X-Title", "OpenCode Companion")
        }
        httpClient.newCall(builder.build()).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          val latency = System.currentTimeMillis() - start
          if (!resp.isSuccessful) {
            val err = OpenCodeClient.classifyMessageToFailure(resp.code, body)
            return@withContext ProviderTestResult(false, latency, "HTTP ${resp.code}: ${err.message}")
          }
          val models = parseOpenAiCompatibleModels(provider, body)
          return@withContext ProviderTestResult(
            success = true,
            latencyMs = latency,
            message = "Connected • ${models.size} models discovered",
            discoveredModels = models,
          )
        }
      }
    } catch (e: IOException) {
      ProviderTestResult(
        success = false,
        latencyMs = System.currentTimeMillis() - start,
        message = e.localizedMessage ?: "Network error",
      )
    } catch (e: Exception) {
      ProviderTestResult(
        success = false,
        latencyMs = System.currentTimeMillis() - start,
        message = e.localizedMessage ?: "Unexpected error",
      )
    }
  }

  suspend fun generateCompletion(
    provider: ProviderType,
    apiKey: String,
    baseUrl: String,
    modelId: String,
    history: List<ChatTurn>,
    systemPrompt: String,
  ): Result<LlmResponse> = withContext(Dispatchers.IO) {
    val cleanBase = baseUrl.trim().trimEnd('/').ifEmpty { provider.defaultBaseUrl }
    val start = System.currentTimeMillis()
    runCatching {
      if (provider == ProviderType.GEMINI) {
        val contents = JSONArray()
        for (turn in history) {
          val role = if (turn.role == "assistant") "model" else "user"
          contents.put(
            JSONObject().apply {
              put("role", role)
              put("parts", JSONArray().put(JSONObject().put("text", turn.content)))
            }
          )
        }
        val payload = JSONObject().apply {
          if (systemPrompt.isNotBlank()) {
            put(
              "systemInstruction",
              JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))),
            )
          }
          put("contents", contents)
        }
        val cleanModel = modelId.removePrefix("models/")
        val req = Request.Builder()
          .url("$cleanBase/v1beta/models/$cleanModel:generateContent")
          .header("x-goog-api-key", apiKey)
          .post(payload.toString().toRequestBody(jsonMediaType))
          .build()

        httpClient.newCall(req).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          val latency = System.currentTimeMillis() - start
          if (!resp.isSuccessful) {
            throw OpenCodeClient.classifyMessageToFailure(resp.code, body)
          }
          val root = JSONObject(body)
          val candidates = root.optJSONArray("candidates")
          val text =
            candidates
              ?.optJSONObject(0)
              ?.optJSONObject("content")
              ?.optJSONArray("parts")
              ?.let { parts ->
                buildString {
                  for (i in 0 until parts.length()) {
                    append(parts.optJSONObject(i)?.optString("text").orEmpty())
                  }
                }
              }
              ?.trim()
              .orEmpty()
          if (text.isBlank()) {
            throw ProviderFailureException(
              ProviderErrorType.SERVER_ERROR,
              resp.code,
              "Empty response from Gemini",
            )
          }
          LlmResponse(
            text = text,
            providerId = provider.id,
            modelId = modelId,
            routedVia = "${provider.displayName} API",
            latencyMs = latency,
          )
        }
      } else {
        val messages = JSONArray()
        if (systemPrompt.isNotBlank()) {
          messages.put(JSONObject().apply {
            put("role", "system")
            put("content", systemPrompt)
          })
        }
        for (turn in history) {
          messages.put(JSONObject().apply {
            put("role", if (turn.role == "assistant") "assistant" else "user")
            put("content", turn.content)
          })
        }
        val payload = JSONObject().apply {
          put("model", modelId)
          put("messages", messages)
          put("temperature", 0.2)
        }
        val chatUrl = "$cleanBase/chat/completions"
        val builder = Request.Builder()
          .url(chatUrl)
          .header("Authorization", "Bearer $apiKey")
          .post(payload.toString().toRequestBody(jsonMediaType))
        if (provider == ProviderType.OPENROUTER) {
          builder.header("HTTP-Referer", "https://opencode.ai")
          builder.header("X-Title", "OpenCode Companion")
        }
        httpClient.newCall(builder.build()).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          val latency = System.currentTimeMillis() - start
          if (!resp.isSuccessful) {
            throw OpenCodeClient.classifyMessageToFailure(resp.code, body)
          }
          val root = JSONObject(body)
          val content =
            root.optJSONArray("choices")
              ?.optJSONObject(0)
              ?.optJSONObject("message")
              ?.optString("content")
              ?.trim()
              .orEmpty()
          if (content.isBlank()) {
            throw ProviderFailureException(
              ProviderErrorType.SERVER_ERROR,
              resp.code,
              "Empty response from ${provider.displayName}",
            )
          }
          LlmResponse(
            text = content,
            providerId = provider.id,
            modelId = modelId,
            routedVia = "${provider.displayName} API",
            latencyMs = latency,
          )
        }
      }
    }.recoverCatching { throwable ->
      when (throwable) {
        is ProviderFailureException -> throw throwable
        is IOException -> throw ProviderFailureException(
          ProviderErrorType.NETWORK_ERROR,
          null,
          throwable.localizedMessage ?: "Network unreachable",
        )
        else -> throw throwable
      }
    }
  }

  private fun parseGeminiModels(body: String): List<DiscoveredModel> {
    val root = JSONObject(body)
    val array = root.optJSONArray("models") ?: return emptyList()
    val list = mutableListOf<DiscoveredModel>()
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val methods = obj.optJSONArray("supportedGenerationMethods")
      var supportsGenerate = false
      if (methods != null) {
        for (j in 0 until methods.length()) {
          if (methods.optString(j) == "generateContent") {
            supportsGenerate = true
            break
          }
        }
      }
      if (!supportsGenerate) continue
      val rawName = obj.optString("name").removePrefix("models/")
      if (rawName.contains("embedding", ignoreCase = true) || rawName.contains("tts", ignoreCase = true)) {
        continue
      }
      val displayName = obj.optString("displayName").ifBlank { rawName }
      val ctx = obj.optInt("inputTokenLimit", 128_000)
      val isFree =
        rawName.contains("flash", ignoreCase = true) ||
          rawName.contains("gemma", ignoreCase = true) ||
          rawName.contains("2.5-pro", ignoreCase = true)
      list += DiscoveredModel(
        providerId = ProviderType.GEMINI.id,
        modelId = rawName,
        displayName = displayName,
        isFreeTier = isFree,
        contextWindow = ctx,
        discoveredFrom = "provider_api",
      )
    }
    return list.sortedByDescending { it.isFreeTier }
  }

  private fun parseOpenAiCompatibleModels(provider: ProviderType, body: String): List<DiscoveredModel> {
    val trimmed = body.trim()
    val array =
      if (trimmed.startsWith("[")) JSONArray(trimmed)
      else JSONObject(trimmed).optJSONArray("data") ?: JSONArray()
    val list = mutableListOf<DiscoveredModel>()
    for (i in 0 until array.length()) {
      val obj = array.optJSONObject(i) ?: continue
      val id = obj.optString("id").ifBlank { continue }
      if (id.contains("whisper", ignoreCase = true) || id.contains("tts", ignoreCase = true)) {
        continue
      }
      val name = obj.optString("name").ifBlank { id }
      val ctx = obj.optInt("context_length", obj.optInt("context_window", 32768))
      val pricing = obj.optJSONObject("pricing")
      val promptPrice = pricing?.optString("prompt")?.toDoubleOrNull()
      val isFree =
        when (provider) {
          ProviderType.OPENROUTER -> id.endsWith(":free") || promptPrice == 0.0
          ProviderType.GROQ,
          ProviderType.CEREBRAS,
          ProviderType.NVIDIA_NIM,
          ProviderType.HUGGING_FACE -> true
          else -> id.contains("free", ignoreCase = true)
        }
      list += DiscoveredModel(
        providerId = provider.id,
        modelId = id,
        displayName = name,
        isFreeTier = isFree,
        contextWindow = ctx,
        discoveredFrom = "provider_api",
      )
    }
    return list.sortedWith(compareByDescending<DiscoveredModel> { it.isFreeTier }.thenBy { it.displayName })
  }
}
