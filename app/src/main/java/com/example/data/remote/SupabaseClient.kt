package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.SupabaseSession
import com.example.data.model.SupabaseUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
data class SupabaseErrorBody(
    val error: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
    val message: String? = null,
    val msg: String? = null,
    val code: String? = null
)

@Serializable
data class SignUpResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long = 3600L,
    val user: SupabaseUser? = null
)

@Serializable
data class SignedUrlResponse(
    @SerialName("signedURL") val signedUrl: String = ""
)

@Serializable
data class AiAssistantResponse(
    val reply: String = "",
    val mode: String = "ai"
)

class SupabaseException(message: String, val statusCode: Int = 0) : Exception(message)

class SupabaseClient {
    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val baseUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    val anonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY.trim()

    fun isConfigured(): Boolean {
        return baseUrl.startsWith("https://") &&
            !baseUrl.contains("YOUR_PROJECT_REF") &&
            anonKey.isNotBlank() &&
            !anonKey.contains("YOUR_SUPABASE_ANON_KEY")
    }

    private fun requireConfigured() {
        if (!isConfigured()) {
            throw SupabaseException(
                "Supabase is not configured. Add SUPABASE_URL and SUPABASE_ANON_KEY in AI Studio Secrets."
            )
        }
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private fun extractErrorMessage(body: String, fallback: String): String {
        return runCatching {
            val err = json.decodeFromString<SupabaseErrorBody>(body)
            err.errorDescription ?: err.message ?: err.msg ?: err.error ?: fallback
        }.getOrDefault(fallback)
    }

    // --- AUTH ---

    suspend fun signUp(email: String, password: String, fullName: String): SignUpResponse =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val payload = buildJsonObject {
                put("email", email.trim())
                put("password", password)
                put("data", buildJsonObject { put("full_name", fullName.trim()) })
            }
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/signup")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            executeJson(req)
        }

    suspend fun signIn(email: String, password: String): SupabaseSession =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val payload = buildJsonObject {
                put("email", email.trim())
                put("password", password)
            }
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=password")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            executeJson(req)
        }

    suspend fun refreshSession(refreshToken: String): SupabaseSession =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val payload = buildJsonObject {
                put("refresh_token", refreshToken)
            }
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/token?grant_type=refresh_token")
                .addHeader("apikey", anonKey)
                .addHeader("Content-Type", "application/json")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            executeJson(req)
        }

    suspend fun recoverPassword(email: String) = withContext(Dispatchers.IO) {
        requireConfigured()
        val payload = buildJsonObject { put("email", email.trim()) }
        val req = Request.Builder()
            .url("$baseUrl/auth/v1/recover")
            .addHeader("apikey", anonKey)
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        executeUnit(req)
    }

    suspend fun updatePassword(accessToken: String, newPassword: String) =
        withContext(Dispatchers.IO) {
            requireConfigured()
            val payload = buildJsonObject { put("password", newPassword) }
            val req = Request.Builder()
                .url("$baseUrl/auth/v1/user")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .addHeader("Content-Type", "application/json")
                .put(payload.toString().toRequestBody(jsonMediaType))
                .build()
            executeUnit(req)
        }

    suspend fun signOut(accessToken: String) = withContext(Dispatchers.IO) {
        if (!isConfigured() || accessToken.isBlank()) return@withContext
        val req = Request.Builder()
            .url("$baseUrl/auth/v1/logout")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .post("{}".toRequestBody(jsonMediaType))
            .build()
        runCatching { httpClient.newCall(req).execute().close() }
    }

    // --- POSTGREST ---

    suspend inline fun <reified T> select(
        table: String,
        query: String = "select=*",
        accessToken: String
    ): List<T> = withContext(Dispatchers.IO) {
        val raw = getRaw("$baseUrl/rest/v1/$table?$query", accessToken)
        json.decodeFromString(raw)
    }

    suspend inline fun <reified P, reified R> insert(
        table: String,
        payload: P,
        accessToken: String
    ): List<R> = withContext(Dispatchers.IO) {
        val bodyStr = json.encodeToString(payload)
        val raw = postRaw("$baseUrl/rest/v1/$table", bodyStr, accessToken, prefer = "return=representation")
        json.decodeFromString(raw)
    }

    suspend inline fun <reified P, reified R> upsert(
        table: String,
        payload: P,
        onConflict: String,
        accessToken: String
    ): List<R> = withContext(Dispatchers.IO) {
        val bodyStr = json.encodeToString(payload)
        val raw = postRaw(
            "$baseUrl/rest/v1/$table?on_conflict=$onConflict",
            bodyStr,
            accessToken,
            prefer = "resolution=merge-duplicates,return=representation"
        )
        json.decodeFromString(raw)
    }

    suspend inline fun <reified P, reified R> update(
        table: String,
        filterQuery: String,
        payload: P,
        accessToken: String
    ): List<R> = withContext(Dispatchers.IO) {
        val bodyStr = json.encodeToString(payload)
        val raw = patchRaw("$baseUrl/rest/v1/$table?$filterQuery", bodyStr, accessToken)
        json.decodeFromString(raw)
    }

    suspend fun delete(
        table: String,
        filterQuery: String,
        accessToken: String
    ) = withContext(Dispatchers.IO) {
        requireConfigured()
        val req = Request.Builder()
            .url("$baseUrl/rest/v1/$table?$filterQuery")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .delete()
            .build()
        executeUnit(req)
    }

    fun getRaw(url: String, accessToken: String): String {
        requireConfigured()
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        return executeString(req)
    }

    fun postRaw(url: String, body: String, accessToken: String, prefer: String): String {
        requireConfigured()
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", prefer)
            .post(body.toRequestBody(jsonMediaType))
            .build()
        return executeString(req)
    }

    fun patchRaw(url: String, body: String, accessToken: String): String {
        requireConfigured()
        val req = Request.Builder()
            .url(url)
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .addHeader("Prefer", "return=representation")
            .patch(body.toRequestBody(jsonMediaType))
            .build()
        return executeString(req)
    }

    // --- PRIVATE STORAGE BUCKET: receipts ---

    suspend fun uploadReceiptBytes(
        userId: String,
        fileName: String,
        bytes: ByteArray,
        mimeType: String,
        accessToken: String
    ): String = withContext(Dispatchers.IO) {
        requireConfigured()
        val storagePath = "$userId/$fileName"
        val req = Request.Builder()
            .url("$baseUrl/storage/v1/object/receipts/$storagePath")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("x-upsert", "true")
            .post(bytes.toRequestBody(mimeType.toMediaType()))
            .build()
        executeString(req)
        storagePath
    }

    suspend fun createSignedReceiptUrl(
        storagePath: String,
        expiresInSec: Int = 3600,
        accessToken: String
    ): String? = withContext(Dispatchers.IO) {
        if (!isConfigured() || storagePath.isBlank()) return@withContext null
        val body = buildJsonObject { put("expiresIn", expiresInSec) }.toString()
        val req = Request.Builder()
            .url("$baseUrl/storage/v1/object/sign/receipts/$storagePath")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .post(body.toRequestBody(jsonMediaType))
            .build()
        runCatching {
            val resp = executeJson<SignedUrlResponse>(req)
            if (resp.signedUrl.startsWith("http")) {
                resp.signedUrl
            } else {
                "$baseUrl/storage/v1${resp.signedUrl}"
            }
        }.getOrNull()
    }

    suspend fun deleteReceiptObject(storagePath: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            if (!isConfigured() || storagePath.isBlank()) return@withContext
            val req = Request.Builder()
                .url("$baseUrl/storage/v1/object/receipts/$storagePath")
                .addHeader("apikey", anonKey)
                .addHeader("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            runCatching { executeUnit(req) }
        }

    // --- EDGE FUNCTION ---

    suspend fun invokeAiAssistant(
        prompt: String,
        financialContext: JsonObject,
        accessToken: String
    ): AiAssistantResponse? = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext null
        val payload = buildJsonObject {
            put("prompt", prompt)
            put("financialContext", financialContext)
        }.toString()
        val req = Request.Builder()
            .url("$baseUrl/functions/v1/ai-budget-assistant")
            .addHeader("apikey", anonKey)
            .addHeader("Authorization", "Bearer $accessToken")
            .addHeader("Content-Type", "application/json")
            .post(payload.toRequestBody(jsonMediaType))
            .build()
        runCatching { executeJson<AiAssistantResponse>(req) }.getOrNull()
    }

    // --- INTERNAL HTTP ---

    private inline fun <reified T> executeJson(request: Request): T {
        val str = executeString(request)
        return json.decodeFromString(str)
    }

    private fun executeString(request: Request): String {
        try {
            httpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val msg = extractErrorMessage(bodyStr, "Request failed (${response.code})")
                    throw SupabaseException(msg, response.code)
                }
                return bodyStr
            }
        } catch (e: IOException) {
            throw SupabaseException("Network error: ${e.localizedMessage ?: "Unable to reach Supabase"}")
        }
    }

    private fun executeUnit(request: Request) {
        try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val bodyStr = response.body?.string().orEmpty()
                    val msg = extractErrorMessage(bodyStr, "Request failed (${response.code})")
                    throw SupabaseException(msg, response.code)
                }
            }
        } catch (e: IOException) {
            throw SupabaseException("Network error: ${e.localizedMessage ?: "Unable to reach Supabase"}")
        }
    }
}

class SupabaseRealtimeClient(
    private val client: SupabaseClient,
    private val scope: CoroutineScope
) {
    private val _changes = MutableSharedFlow<Unit>(extraBufferCapacity = 16)
    val changes: SharedFlow<Unit> = _changes.asSharedFlow()

    private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null

    fun connect(accessToken: String) {
        disconnect()
        if (!client.isConfigured() || accessToken.isBlank()) return

        val wsUrl = client.baseUrl
            .replace("https://", "wss://")
            .replace("http://", "ws://") +
            "/realtime/v1/websocket?apikey=${client.anonKey}&vsn=1.0.0"

        val request = Request.Builder().url(wsUrl).build()
        webSocket = client.httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val joinMsg = """
                    {
                      "topic": "realtime:public",
                      "event": "phx_join",
                      "payload": {
                        "config": {
                          "postgres_changes": [
                            {"event": "*", "schema": "public"}
                          ]
                        },
                        "access_token": "$accessToken"
                      },
                      "ref": "1"
                    }
                """.trimIndent()
                webSocket.send(joinMsg)
                heartbeatJob = scope.launch(Dispatchers.IO) {
                    while (isActive) {
                        delay(25_000L)
                        webSocket.send("""{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"hb"}""")
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runCatching {
                    val el: JsonElement = client.json.parseToJsonElement(text)
                    val event = el.jsonObject["event"]?.jsonPrimitive?.content
                    if (event == "postgres_changes") {
                        _changes.tryEmit(Unit)
                    }
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                heartbeatJob?.cancel()
            }
        })
    }

    fun disconnect() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        webSocket?.close(1000, "Closed")
        webSocket = null
    }
}
