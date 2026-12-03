package com.example.milipercent.data.social

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

data class SupabaseConfig(val url: String, val publishableKey: String) {
    val configured: Boolean get() = url.isNotBlank() && publishableKey.isNotBlank() && runCatching { validate() }.isSuccess
    fun validate() {
        val uri = URI(url)
        require(uri.scheme == "https" && uri.host?.endsWith(".supabase.co") == true && uri.rawQuery == null && uri.rawUserInfo == null && uri.port == -1 && uri.path in listOf("", "/")) { "올바른 Supabase 프로젝트 주소가 필요합니다." }
        require(publishableKey.startsWith("sb_publishable_") && publishableKey.length >= 30) { "앱에는 공개 Publishable key만 사용할 수 있습니다." }
    }
}

data class CloudResponse(val status: Int, val body: String)
fun interface CloudTransport {
    fun send(method: String, path: String, token: String?, payload: ByteArray?, contentType: String): CloudResponse
}

class SupabaseHttpTransport(private val config: SupabaseConfig) : CloudTransport {
    override fun send(method: String, path: String, token: String?, payload: ByteArray?, contentType: String): CloudResponse {
        config.validate()
        require(path.startsWith("/") && !path.startsWith("//") && '\\' !in path && '\r' !in path && '\n' !in path)
        val connection = URL(config.url.trimEnd('/') + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("apikey", config.publishableKey)
            if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
            connection.setRequestProperty("Content-Type", contentType)
            connection.setRequestProperty("Prefer", if (path.startsWith("/rest/v1/")) "return=representation, timezone=Asia/Seoul" else "return=representation")
            if (payload != null) { connection.doOutput = true; connection.outputStream.use { it.write(payload) } }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(output.size() + n <= 2 * 1024 * 1024) { "서버 응답 크기가 제한을 넘었습니다." }
                    output.write(buffer, 0, n)
                }
                output.toString("UTF-8")
            }.orEmpty()
            return CloudResponse(status, body)
        } finally { connection.disconnect() }
    }
}

class CloudFailure(val status: Int, message: String) : IOException(message)

class SupabaseClient(val config: SupabaseConfig, private val transport: CloudTransport = SupabaseHttpTransport(config)) {
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    suspend fun call(method: String, path: String, token: String? = null, payload: JsonElement? = null): JsonElement =
        callBytes(method, path, token, payload?.toString()?.toByteArray(Charsets.UTF_8), "application/json")

    suspend fun callBytes(method: String, path: String, token: String?, payload: ByteArray?, mime: String): JsonElement = withContext(Dispatchers.IO) {
        check(config.configured) { "공유 서버 연결이 아직 설정되지 않았습니다." }
        val result = transport.send(method, path, token, payload, mime)
        if (result.status !in 200..299) throw CloudFailure(result.status, when (result.status) {
            400 -> "입력 내용이나 이메일 인증 상태를 확인해 주세요."
            401 -> "로그인이 필요하거나 로그인 정보가 올바르지 않습니다."
            403 -> "이 작업을 수행할 권한이 없습니다."
            404 -> "서버에 등록되지 않은 항목입니다."
            409 -> "이미 등록된 항목이거나 연결된 데이터가 있어 변경할 수 없습니다."
            413 -> "사진 또는 요청 크기가 너무 큽니다."
            429 -> "요청이 많습니다. 잠시 뒤 다시 시도해 주세요."
            else -> "서버에 연결하지 못했습니다. 잠시 뒤 다시 시도해 주세요."
        })
        if (result.body.isBlank()) JsonObject(emptyMap()) else json.parseToJsonElement(result.body)
    }

    suspend fun signIn(email: String, password: String): CloudSession {
        val response = call("POST", "/auth/v1/token?grant_type=password", payload = buildJsonObject { put("email", email.trim()); put("password", password) })
        return parseSession(response.jsonObject)
    }

    suspend fun signUp(email: String, name: String, password: String, militaryType: String = "ACTIVE"): CloudSession? {
        require(name.trim().length in 1..40) { "이름은 1~40자로 입력해 주세요." }
        require(password.length >= 8) { "비밀번호는 8자 이상 입력해 주세요." }
        require(militaryType in listOf("ACTIVE", "SOCIAL_SERVICE", "CAREER", "RESERVE", "COMPANION"))
        val result = call("POST", "/auth/v1/signup", payload = buildJsonObject {
            put("email", email.trim()); put("password", password)
            put("data", buildJsonObject { put("display_name", name.trim()); put("military_type", militaryType) })
        }).jsonObject
        return if (result["access_token"]?.jsonPrimitive?.contentOrNull != null) parseSession(result) else null
    }

    suspend fun refresh(refreshToken: String): CloudSession = parseSession(call("POST", "/auth/v1/token?grant_type=refresh_token", payload = buildJsonObject { put("refresh_token", refreshToken) }).jsonObject)

    private fun parseSession(obj: JsonObject): CloudSession {
        val u = obj.getValue("user").jsonObject
        val id = u.getValue("id").jsonPrimitive.content
        val name = u["user_metadata"]?.jsonObject?.get("display_name")?.jsonPrimitive?.contentOrNull ?: "전우"
        return CloudSession(obj.getValue("access_token").jsonPrimitive.content, obj.getValue("refresh_token").jsonPrimitive.content,
            obj["expires_at"]?.jsonPrimitive?.longOrNull ?: (System.currentTimeMillis() / 1000 + (obj["expires_in"]?.jsonPrimitive?.longOrNull ?: 3600)),
            SharedUser(id, u["email"]?.jsonPrimitive?.contentOrNull.orEmpty(), name))
    }

    suspend fun signedPhoto(path: String, bucket: String = "review-media", token: String? = null): String {
        require(bucket in listOf("review-media", "business-media"))
        require(path.split('/').all { Regex("[A-Za-z0-9_.-]+").matches(it) && it != ".." })
        val result = call("POST", "/storage/v1/object/sign/$bucket/$path", token, buildJsonObject { put("expiresIn", 600) }).jsonObject
        val signed = result.getValue("signedURL").jsonPrimitive.content
        val url = if (signed.startsWith("/")) config.url.trimEnd('/') + "/storage/v1" + signed else signed
        require(URI(url).host == URI(config.url).host && URI(url).scheme == "https")
        return url
    }

    companion object {
        fun query(value: String): String = URLEncoder.encode(value, "UTF-8")
        fun safeBusinessId(id: String): String { require(Regex("[A-Za-z0-9_-]{1,160}").matches(id)); return id }
    }
}
