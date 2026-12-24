package com.example.data.remote

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

enum class ProviderErrorType {
  QUOTA_OR_RATE_LIMIT,
  AUTH_ERROR,
  MODEL_UNAVAILABLE,
  NETWORK_ERROR,
  SERVER_ERROR,
}

class ProviderFailureException(
  val errorType: ProviderErrorType,
  val httpCode: Int?,
  override val message: String,
) : Exception(message)

data class OpenCodeHealthResult(
  val isHealthy: Boolean,
  val version: String? = null,
  val latencyMs: Long = 0L,
  val errorMessage: String? = null,
)

data class RemoteOpenCodeProject(
  val id: String,
  val name: String,
  val path: String,
)

data class DiscoveredModel(
  val providerId: String,
  val modelId: String,
  val displayName: String,
  val isFreeTier: Boolean,
  val contextWindow: Int = 32768,
  val discoveredFrom: String,
)

data class LlmResponse(
  val text: String,
  val providerId: String,
  val modelId: String,
  val routedVia: String,
  val latencyMs: Long,
)

data class ChatTurn(
  val role: String, // "user" or "assistant"
  val content: String,
)

class OpenCodeClient(
  private val baseClient: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(5, TimeUnit.SECONDS)
    .readTimeout(90, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .build()
) {
  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  private val quickHealthClient = baseClient.newBuilder()
    .connectTimeout(3, TimeUnit.SECONDS)
    .readTimeout(4, TimeUnit.SECONDS)
    .build()

  private fun Request.Builder.applyAuth(username: String, password: String): Request.Builder {
    if (password.isNotBlank()) {
      header("Authorization", Credentials.basic(username.ifBlank { "opencode" }, password))
    }
    return this
  }

  suspend fun checkHealth(
    baseUrl: String,
    username: String,
    password: String,
  ): OpenCodeHealthResult = withContext(Dispatchers.IO) {
    val cleanUrl = baseUrl.trim().trimEnd('/')
    if (cleanUrl.isBlank()) {
      return@withContext OpenCodeHealthResult(false, errorMessage = "Server URL is empty")
    }
    val start = System.currentTimeMillis()
    try {
      val req = Request.Builder()
        .url("$cleanUrl/global/health")
        .applyAuth(username, password)
        .get()
        .build()

      quickHealthClient.newCall(req).execute().use { resp ->
        val latency = System.currentTimeMillis() - start
        if (resp.isSuccessful) {
          val body = resp.body?.string().orEmpty()
          val json = runCatching { JSONObject(body) }.getOrNull()
          val healthy = json?.optBoolean("healthy", true) ?: true
          val version = json?.optString("version", "")?.takeIf { it.isNotBlank() }
          return@withContext OpenCodeHealthResult(
            isHealthy = healthy,
            version = version,
            latencyMs = latency,
          )
        }
        if (resp.code == 401 || resp.code == 403) {
          return@withContext OpenCodeHealthResult(
            isHealthy = false,
            latencyMs = latency,
            errorMessage = "Authentication failed (HTTP ${resp.code})",
          )
        }
        // Fallback probe for /api/info
        val infoReq = Request.Builder()
          .url("$cleanUrl/api/info")
          .applyAuth(username, password)
          .get()
          .build()
        quickHealthClient.newCall(infoReq).execute().use { infoResp ->
          val infoLatency = System.currentTimeMillis() - start
          if (infoResp.isSuccessful) {
            val body = infoResp.body?.string().orEmpty()
            val json = runCatching { JSONObject(body) }.getOrNull()
            return@withContext OpenCodeHealthResult(
              isHealthy = true,
              version = json?.optString("version", "")?.takeIf { it.isNotBlank() },
              latencyMs = infoLatency,
            )
          }
          return@withContext OpenCodeHealthResult(
            isHealthy = false,
            latencyMs = infoLatency,
            errorMessage = "HTTP ${resp.code}",
          )
        }
      }
    } catch (e: IOException) {
      OpenCodeHealthResult(
        isHealthy = false,
        latencyMs = System.currentTimeMillis() - start,
        errorMessage = e.localizedMessage ?: "Connection refused",
      )
    } catch (e: Exception) {
      OpenCodeHealthResult(
        isHealthy = false,
        latencyMs = System.currentTimeMillis() - start,
        errorMessage = e.localizedMessage ?: "Invalid server URL",
      )
    }
  }

  suspend fun fetchProjects(
    baseUrl: String,
    username: String,
    password: String,
  ): Result<List<RemoteOpenCodeProject>> = withContext(Dispatchers.IO) {
    val cleanUrl = baseUrl.trim().trimEnd('/')
    runCatching {
      val req = Request.Builder()
        .url("$cleanUrl/project")
        .applyAuth(username, password)
        .get()
        .build()
      baseClient.newCall(req).execute().use { resp ->
        val body = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException("OpenCode /project returned HTTP ${resp.code}")
        }
        val results = mutableListOf<RemoteOpenCodeProject>()
        val trimmed = body.trim()
        val array =
          if (trimmed.startsWith("[")) JSONArray(trimmed)
          else JSONObject(trimmed).optJSONArray("projects") ?: JSONArray()
        for (i in 0 until array.length()) {
          val obj = array.optJSONObject(i) ?: continue
          val id = obj.optString("id").ifBlank { "proj_$i" }
          val path = obj.optString("worktree").ifBlank { obj.optString("path", "") }
          val name = obj.optString("name").ifBlank {
            path.substringAfterLast('/').ifBlank { "Project $id" }
          }
          results += RemoteOpenCodeProject(id = id, name = name, path = path)
        }
        results
      }
    }
  }

  suspend fun fetchProvidersAndModels(
    baseUrl: String,
    username: String,
    password: String,
  ): Result<List<DiscoveredModel>> = withContext(Dispatchers.IO) {
    val cleanUrl = baseUrl.trim().trimEnd('/')
    runCatching {
      val req = Request.Builder()
        .url("$cleanUrl/provider")
        .applyAuth(username, password)
        .get()
        .build()
      baseClient.newCall(req).execute().use { resp ->
        val body = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException("OpenCode /provider returned HTTP ${resp.code}")
        }
        val models = mutableListOf<DiscoveredModel>()
        val trimmed = body.trim()
        val providersArray =
          if (trimmed.startsWith("[")) JSONArray(trimmed)
          else {
            val root = JSONObject(trimmed)
            root.optJSONArray("all") ?: root.optJSONArray("providers") ?: JSONArray()
          }
        for (i in 0 until providersArray.length()) {
          val p = providersArray.optJSONObject(i) ?: continue
          val providerId = p.optString("id").ifBlank { continue }
          val modelsObj = p.optJSONObject("models") ?: continue
          val keys = modelsObj.keys()
          while (keys.hasNext()) {
            val modelKey = keys.next()
            val m = modelsObj.optJSONObject(modelKey)
            val modelId = m?.optString("id")?.ifBlank { modelKey } ?: modelKey
            val name = m?.optString("name")?.ifBlank { modelId } ?: modelId
            val costObj = m?.optJSONObject("cost")
            val inputCost = costObj?.optDouble("input", -1.0) ?: -1.0
            // Only label a model free when the server explicitly reports zero input cost
            // or the model identifier carries the provider's explicit :free marker.
            val isFree =
              modelId.contains(":free", ignoreCase = true) ||
                inputCost == 0.0
            val limitObj = m?.optJSONObject("limit")
            val ctx = limitObj?.optInt("context", 32768) ?: 32768
            models += DiscoveredModel(
              providerId = providerId,
              modelId = modelId,
              displayName = name,
              isFreeTier = isFree,
              contextWindow = ctx,
              discoveredFrom = "opencode",
            )
          }
        }
        models
      }
    }
  }

  suspend fun pushProviderAuth(
    baseUrl: String,
    username: String,
    password: String,
    providerId: String,
    apiKey: String,
  ): Result<Unit> = withContext(Dispatchers.IO) {
    val cleanUrl = baseUrl.trim().trimEnd('/')
    runCatching {
      val json = JSONObject().apply {
        put("type", "api")
        put("key", apiKey)
      }
      val req = Request.Builder()
        .url("$cleanUrl/auth/$providerId")
        .applyAuth(username, password)
        .put(json.toString().toRequestBody(jsonMediaType))
        .build()
      baseClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          throw IOException("Failed to sync key to OpenCode (HTTP ${resp.code})")
        }
      }
    }
  }

  suspend fun createSession(
    baseUrl: String,
    username: String,
    password: String,
    title: String,
  ): Result<String> = withContext(Dispatchers.IO) {
    val cleanUrl = baseUrl.trim().trimEnd('/')
    runCatching {
      val payload = JSONObject().apply { put("title", title) }
      val req = Request.Builder()
        .url("$cleanUrl/session")
        .applyAuth(username, password)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .build()
      baseClient.newCall(req).execute().use { resp ->
        val body = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          throw IOException("OpenCode /session returned HTTP ${resp.code}: $body")
        }
        val json = JSONObject(body)
        json.optString("id").ifBlank { throw IOException("OpenCode session id missing") }
      }
    }
  }

  suspend fun sendSessionMessage(
    baseUrl: String,
    username: String,
    password: String,
    sessionId: String,
    providerId: String,
    modelId: String,
    prompt: String,
    systemContext: String,
  ): Result<LlmResponse> = withContext(Dispatchers.IO) {
    val cleanUrl = baseUrl.trim().trimEnd('/')
    val start = System.currentTimeMillis()
    runCatching {
      val payload = JSONObject().apply {
        put(
          "model",
          JSONObject().apply {
            put("providerID", providerId)
            put("modelID", modelId)
          },
        )
        if (systemContext.isNotBlank()) {
          put("system", systemContext)
        }
        put(
          "parts",
          JSONArray().put(
            JSONObject().apply {
              put("type", "text")
              put("text", prompt)
            }
          ),
        )
      }
      val req = Request.Builder()
        .url("$cleanUrl/session/$sessionId/message")
        .applyAuth(username, password)
        .post(payload.toString().toRequestBody(jsonMediaType))
        .build()
      baseClient.newCall(req).execute().use { resp ->
        val body = resp.body?.string().orEmpty()
        val latency = System.currentTimeMillis() - start
        if (!resp.isSuccessful) {
          throw classifyOpenCodeError(resp.code, body)
        }
        val text = extractTextFromOpenCodeResponse(body)
        if (text.isBlank()) {
          throw ProviderFailureException(
            ProviderErrorType.SERVER_ERROR,
            resp.code,
            "OpenCode returned empty message body",
          )
        }
        LlmResponse(
          text = text,
          providerId = providerId,
          modelId = modelId,
          routedVia = "OpenCode Server",
          latencyMs = latency,
        )
      }
    }
  }

  private fun extractTextFromOpenCodeResponse(body: String): String {
    val trimmed = body.trim()
    if (trimmed.isEmpty()) return ""
    return try {
      val root = JSONObject(trimmed)
      val info = root.optJSONObject("info")
      val errorObj = info?.optJSONObject("error") ?: root.optJSONObject("error")
      if (errorObj != null) {
        val errMsg = errorObj.optString("message").ifBlank { errorObj.toString() }
        throw classifyMessageToFailure(null, errMsg)
      }
      val parts = root.optJSONArray("parts")
      if (parts != null) {
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
          val part = parts.optJSONObject(i) ?: continue
          if (part.optString("type") == "text") {
            sb.append(part.optString("text"))
          }
        }
        if (sb.isNotBlank()) return sb.toString().trim()
      }
      root.optString("text").ifBlank { root.optString("content") }
    } catch (e: ProviderFailureException) {
      throw e
    } catch (_: Exception) {
      trimmed
    }
  }

  private fun classifyOpenCodeError(code: Int, body: String): ProviderFailureException {
    return classifyMessageToFailure(code, body)
  }

  companion object {
    fun classifyMessageToFailure(code: Int?, rawMessage: String): ProviderFailureException {
      val lower = rawMessage.lowercase()
      val type =
        when {
          code == 429 ||
            code == 402 ||
            lower.contains("rate limit") ||
            lower.contains("rate_limit") ||
            lower.contains("quota") ||
            lower.contains("resource_exhausted") ||
            lower.contains("too many requests") ||
            lower.contains("credit") ||
            lower.contains("limit exceeded") -> ProviderErrorType.QUOTA_OR_RATE_LIMIT
          code == 401 || code == 403 || lower.contains("unauthorized") || lower.contains("invalid api key") ->
            ProviderErrorType.AUTH_ERROR
          code == 404 || lower.contains("model not found") || lower.contains("not_found") ->
            ProviderErrorType.MODEL_UNAVAILABLE
          code != null && code >= 500 -> ProviderErrorType.SERVER_ERROR
          else -> ProviderErrorType.SERVER_ERROR
        }
      val concise =
        runCatching {
          val obj = JSONObject(rawMessage)
          obj.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            ?: obj.optString("message").takeIf { it.isNotBlank() }
            ?: rawMessage.take(180)
        }.getOrDefault(rawMessage.take(180))
      return ProviderFailureException(type, code, concise)
    }
  }
}
