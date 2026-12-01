package com.luxius.luxblox.shell

import org.json.JSONObject
import java.net.CookieManager
import java.net.CookiePolicy
import java.net.HttpURLConnection
import java.net.URL

data class ApiResult(val ok: Boolean, val message: String, val username: String? = null)

object ApiClient {
    private const val BASE_URL = "https://luxblox-api.onrender.com"
    private val cookies = CookieManager().apply { setCookiePolicy(CookiePolicy.ACCEPT_ALL) }

    @Synchronized
    fun login(username: String, password: String): ApiResult =
        accountRequest("/v1/login", JSONObject().put("username", username).put("password", password))

    @Synchronized
    fun signup(username: String, password: String): ApiResult =
        accountRequest("/v2/signup", JSONObject().put("username", username).put("password", password))

    @Synchronized
    fun logout(): ApiResult {
        val first = requestRaw("/v2/logout", JSONObject(), null)
        if (first.first in 200..299) return ApiResult(true, "Вы вышли")
        val csrf = first.third["X-CSRF-TOKEN"]?.firstOrNull()
            ?: first.third["x-csrf-token"]?.firstOrNull()
        if (first.first == 403 && !csrf.isNullOrBlank()) {
            val retry = requestRaw("/v2/logout", JSONObject(), csrf)
            return if (retry.first in 200..299) ApiResult(true, "Вы вышли")
            else ApiResult(false, errorMessage(retry.second, retry.first))
        }
        return ApiResult(false, errorMessage(first.second, first.first))
    }

    @Synchronized
    fun authenticated(): ApiResult {
        val response = requestRaw("/v1/users/authenticated", null, null)
        if (response.first !in 200..299) return ApiResult(false, "Сессия не найдена")
        val json = runCatching { JSONObject(response.second) }.getOrNull()
        val user = json?.optJSONObject("user")
        val name = user?.optString("name")?.takeIf { it.isNotBlank() }
            ?: json?.optString("username")?.takeIf { it.isNotBlank() }
        return ApiResult(true, "Вы вошли", name)
    }

    private fun accountRequest(path: String, body: JSONObject): ApiResult {
        val first = requestRaw(path, body, null)
        if (first.first in 200..299) return parseSuccess(first.second)
        // The prototype API issues its CSRF cookie/token on the first rejected POST.
        val csrf = first.third["X-CSRF-TOKEN"]?.firstOrNull()
            ?: first.third["x-csrf-token"]?.firstOrNull()
        if (first.first == 403 && !csrf.isNullOrBlank()) {
            val retry = requestRaw(path, body, csrf)
            return if (retry.first in 200..299) parseSuccess(retry.second)
            else ApiResult(false, errorMessage(retry.second, retry.first))
        }
        return ApiResult(false, errorMessage(first.second, first.first))
    }

    private fun request(path: String, body: JSONObject?): ApiResult {
        val result = requestRaw(path, body, null)
        return if (result.first in 200..299) ApiResult(true, "Готово")
        else ApiResult(false, errorMessage(result.second, result.first))
    }

    private fun parseSuccess(raw: String): ApiResult {
        val json = runCatching { JSONObject(raw) }.getOrNull()
        val user = json?.optJSONObject("user")
        val name = user?.optString("name")?.takeIf { it.isNotBlank() }
            ?: json?.optString("username")?.takeIf { it.isNotBlank() }
        return ApiResult(true, "Авторизация успешна", name)
    }

    private fun errorMessage(raw: String, code: Int): String {
        val json = runCatching { JSONObject(raw) }.getOrNull()
        return json?.optString("message")?.takeIf { it.isNotBlank() }
            ?: json?.optString("ErrorMessage")?.takeIf { it.isNotBlank() }
            ?: json?.optString("errors")?.takeIf { it.isNotBlank() }
            ?: "Сервер ответил с ошибкой ($code)"
    }

    private fun requestRaw(
        path: String,
        body: JSONObject?,
        csrf: String?
    ): Triple<Int, String, Map<String, List<String>>> {
        val connection = (URL(BASE_URL + path).openConnection() as HttpURLConnection).apply {
            requestMethod = if (body == null) "GET" else "POST"
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("Accept", "application/json")
            cookies.cookieStore.getCookies().forEach {
                setRequestProperty("Cookie", cookies.cookieStore.getCookies().joinToString("; ") { c -> "${c.name}=${c.value}" })
            }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                if (!csrf.isNullOrBlank()) setRequestProperty("X-CSRF-TOKEN", csrf)
            }
        }
        return try {
            if (body != null) {
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            cookies.put(URL(BASE_URL).toURI(), connection.headerFields.filterKeys { it != null })
            Triple(code, text, connection.headerFields.filterKeys { it != null })
        } finally {
            connection.disconnect()
        }
    }
}
