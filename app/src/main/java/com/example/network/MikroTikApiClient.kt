package com.example.network

import com.example.model.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.security.SecureRandom
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class MikroTikApiClient {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()

    // Unsafe OkHttpClient to handle local router IP self-signed SSL certs
    private val client: OkHttpClient by lazy {
        val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
            override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
            override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
        })

        val sslContext = SSLContext.getInstance("SSL")
        sslContext.init(null, trustAllCerts, SecureRandom())

        OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    private fun getBaseUrl(config: RouterConfig): String {
        val scheme = if (config.useSsl) "https" else "http"
        return "$scheme://${config.host}:${config.port}/rest"
    }

    private fun createAuthHeader(config: RouterConfig): String {
        return Credentials.basic(config.username, config.password)
    }

    suspend fun testConnection(config: RouterConfig): Result<SystemResource> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/system/resource"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string() ?: ""
                    val resource = parseSystemResource(bodyString)
                    Result.success(resource)
                } else {
                    Result.failure(Exception("فشل الاتصال: كود ${response.code} (${response.message})"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchHotspotUsers(config: RouterConfig): Result<List<HotspotUser>> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/ip/hotspot/user"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string() ?: ""
                    val users = parseUsersJson(bodyString)
                    Result.success(users)
                } else {
                    Result.failure(Exception("خطأ في جلب المستخدمين: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addHotspotUser(config: RouterConfig, user: HotspotUser): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/ip/hotspot/user"
            val jsonMap = mutableMapOf<String, Any>(
                "name" to user.name,
                "profile" to user.profile,
                "disabled" to if (user.disabled) "true" else "false"
            )
            if (user.password.isNotEmpty()) jsonMap["password"] = user.password
            if (user.comment.isNotBlank()) jsonMap["comment"] = user.comment
            if (user.limitUptime.isNotBlank()) jsonMap["limit-uptime"] = user.limitUptime
            if (user.limitBytesTotal > 0) jsonMap["limit-bytes-total"] = user.limitBytesTotal.toString()
            if (user.macAddress.isNotBlank()) jsonMap["mac-address"] = user.macAddress

            val jsonBody = moshi.adapter(Map::class.java).toJson(jsonMap)
            val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .put(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful || response.code == 201) {
                    Result.success(true)
                } else {
                    Result.failure(Exception("تعذر إضافة المستخدم: ${response.code} ${response.message}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun unsetUserFieldRest(config: RouterConfig, userId: String, fieldName: String): Boolean {
        val unsetUrl = "${getBaseUrl(config)}/ip/hotspot/user/unset"
        val body = moshi.adapter(Map::class.java).toJson(
            mapOf("numbers" to userId, "value-name" to fieldName)
        ).toRequestBody("application/json".toMediaType())
        val req = Request.Builder()
            .url(unsetUrl)
            .header("Authorization", createAuthHeader(config))
            .post(body)
            .build()
        client.newCall(req).execute().use { resp ->
            return resp.isSuccessful
        }
    }

    suspend fun updateHotspotUser(config: RouterConfig, user: HotspotUser): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/ip/hotspot/user/${user.id}"
            val jsonMap = mutableMapOf<String, Any>(
                "name" to user.name,
                "profile" to user.profile,
                "disabled" to if (user.disabled) "true" else "false",
                "comment" to user.comment,
                "limit-bytes-total" to user.limitBytesTotal.coerceAtLeast(0L).toString()
            )
            if (user.password.isNotEmpty()) jsonMap["password"] = user.password
            if (user.limitUptime.isNotBlank()) jsonMap["limit-uptime"] = user.limitUptime
            if (user.macAddress.isNotBlank()) jsonMap["mac-address"] = user.macAddress.trim()

            val jsonBody = moshi.adapter(Map::class.java).toJson(jsonMap)
            val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .patch(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(Exception("تعذر تعديل المستخدم: ${response.code}"))
                }
            }

            if (user.password.isEmpty()) {
                unsetUserFieldRest(config, user.id, "password")
            }
            if (user.limitUptime.isBlank()) {
                unsetUserFieldRest(config, user.id, "limit-uptime")
            }
            if (user.macAddress.isBlank()) {
                unsetUserFieldRest(config, user.id, "mac-address")
            }
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun unbindUserMac(config: RouterConfig, user: HotspotUser, updatedComment: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val unsetOk = unsetUserFieldRest(config, user.id, "mac-address")
            val url = "${getBaseUrl(config)}/ip/hotspot/user/${user.id}"
            val jsonMap = mutableMapOf<String, Any>("comment" to updatedComment)
            if (!unsetOk) {
                jsonMap["mac-address"] = ""
            }
            val jsonBody = moshi.adapter(Map::class.java).toJson(jsonMap)
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .patch(jsonBody.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(Exception("تعذر فك ربط الماك: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteHotspotUser(config: RouterConfig, userId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/ip/hotspot/user/$userId"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .delete()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(true)
                } else {
                    Result.failure(Exception("تعذر حذف المستخدم: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetUserCounters(config: RouterConfig, userId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/ip/hotspot/user/reset-counters"
            val jsonBody = "{\"numbers\": \"$userId\"}".toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .post(jsonBody)
                .build()

            client.newCall(request).execute().use { response ->
                Result.success(response.isSuccessful)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchActiveSessions(config: RouterConfig): Result<List<HotspotActive>> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/ip/hotspot/active"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string() ?: ""
                    val sessions = parseActiveJson(bodyString)
                    Result.success(sessions)
                } else {
                    Result.failure(Exception("خطأ في جلب الجلسات النشطة: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeActiveSession(config: RouterConfig, sessionId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/ip/hotspot/active/$sessionId"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .delete()
                .build()

            client.newCall(request).execute().use { response ->
                Result.success(response.isSuccessful)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchProfiles(config: RouterConfig): Result<List<HotspotProfile>> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/ip/hotspot/user/profile"
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val bodyString = response.body?.string() ?: ""
                    val profiles = parseProfilesJson(bodyString)
                    Result.success(profiles)
                } else {
                    Result.failure(Exception("خطأ في جلب البروفايلات: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addProfile(config: RouterConfig, profile: HotspotProfile): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/ip/hotspot/user/profile"
            val jsonMap = mutableMapOf<String, Any>(
                "name" to profile.name,
                "rate-limit" to profile.rateLimit,
                "shared-users" to profile.sharedUsers.toString()
            )
            val jsonBody = moshi.adapter(Map::class.java).toJson(jsonMap)
            val requestBody = jsonBody.toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .put(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                Result.success(response.isSuccessful)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureProfileAutoBindScript(config: RouterConfig, profileName: String): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val profilesRes = fetchProfiles(config)
            val profile = profilesRes.getOrNull()?.find { it.name == profileName }
                ?: return@withContext Result.success(false)

            if (profile.onLogin.contains("AUTO-MAC")) {
                return@withContext Result.success(true)
            }

            val autoBindSnippet =
                ":local uMac [/ip hotspot user get [find name=\$user] mac-address]; " +
                ":local uCmt [/ip hotspot user get [find name=\$user] comment]; " +
                ":if (([:len \$uMac] = 0) && ([:typeof [:find \$uCmt \"AUTO-MAC\"]] = \"num\")) do={ " +
                "/ip hotspot user set [find name=\$user] mac-address=\$\"mac-address\"; }"

            val newOnLogin = if (profile.onLogin.isBlank()) {
                autoBindSnippet
            } else {
                "${profile.onLogin}\n$autoBindSnippet"
            }

            val url = "${getBaseUrl(config)}/ip/hotspot/user/profile/${profile.id}"
            val jsonBody = moshi.adapter(Map::class.java).toJson(mapOf("on-login" to newOnLogin))
            val requestBody = jsonBody.toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .patch(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                Result.success(response.isSuccessful)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rebootRouter(config: RouterConfig): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val url = "${getBaseUrl(config)}/system/reboot"
            val requestBody = "{}".toRequestBody("application/json".toMediaType())
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader(config))
                .post(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                Result.success(response.isSuccessful)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // JSON parsing helpers
    private fun parseSystemResource(json: String): SystemResource {
        return try {
            val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
            val adapter = moshi.adapter<Map<String, Any>>(type)
            val map = adapter.fromJson(json) ?: emptyMap()
            SystemResource(
                model = (map["board-name"] ?: map["platform"] ?: "MikroTik Router").toString(),
                version = (map["version"] ?: "RouterOS v7").toString(),
                cpu = (map["cpu"] ?: "MIPS").toString(),
                cpuCount = (map["cpu-count"] as? Number)?.toInt() ?: 2,
                cpuLoad = (map["cpu-load"] as? Number)?.toInt() ?: 15,
                freeMemory = (map["free-memory"] as? Number)?.toLong() ?: 128_000_000L,
                totalMemory = (map["total-memory"] as? Number)?.toLong() ?: 256_000_000L,
                freeHddSpace = (map["free-hdd-space"] as? Number)?.toLong() ?: 10_000_000L,
                totalHddSpace = (map["total-hdd-space"] as? Number)?.toLong() ?: 16_000_000L,
                uptime = (map["uptime"] ?: "1d 02:00:00").toString()
            )
        } catch (e: Exception) {
            SystemResource()
        }
    }

    private fun parseUsersJson(json: String): List<HotspotUser> {
        return try {
            val type = Types.newParameterizedType(List::class.java, Map::class.java)
            val adapter = moshi.adapter<List<Map<String, Any>>>(type)
            val list = adapter.fromJson(json) ?: emptyList()
            list.map { item ->
                val rawComment = (item["comment"] ?: "").toString()
                val rawMac = (item["mac-address"] ?: "").toString().let {
                    if (it == "00:00:00:00:00:00") "" else it
                }
                HotspotUser(
                    id = (item[".id"] ?: item["id"] ?: "").toString(),
                    name = (item["name"] ?: "").toString(),
                    password = (item["password"] ?: "").toString(),
                    profile = (item["profile"] ?: "default").toString(),
                    uptime = (item["uptime"] ?: "0s").toString(),
                    bytesIn = (item["bytes-in"] as? Number)?.toLong() ?: 0L,
                    bytesOut = (item["bytes-out"] as? Number)?.toLong() ?: 0L,
                    limitBytesTotal = (item["limit-bytes-total"] as? Number)?.toLong() ?: 0L,
                    limitUptime = (item["limit-uptime"] ?: "").toString(),
                    comment = rawComment,
                    disabled = item["disabled"] == "true" || item["disabled"] == true,
                    macAddress = rawMac,
                    autoBindMac = rawComment.contains("[AUTO-MAC]")
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parseActiveJson(json: String): List<HotspotActive> {
        return try {
            val type = Types.newParameterizedType(List::class.java, Map::class.java)
            val adapter = moshi.adapter<List<Map<String, Any>>>(type)
            val list = adapter.fromJson(json) ?: emptyList()
            list.map { item ->
                HotspotActive(
                    id = (item[".id"] ?: item["id"] ?: "").toString(),
                    user = (item["user"] ?: "").toString(),
                    address = (item["address"] ?: "").toString(),
                    macAddress = (item["mac-address"] ?: "").toString(),
                    uptime = (item["uptime"] ?: "0s").toString(),
                    sessionTimeLeft = (item["session-time-left"] ?: "").toString(),
                    idleTime = (item["idle-time"] ?: "").toString(),
                    bytesIn = (item["bytes-in"] as? Number)?.toLong() ?: 0L,
                    bytesOut = (item["bytes-out"] as? Number)?.toLong() ?: 0L
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun parseProfilesJson(json: String): List<HotspotProfile> {
        return try {
            val type = Types.newParameterizedType(List::class.java, Map::class.java)
            val adapter = moshi.adapter<List<Map<String, Any>>>(type)
            val list = adapter.fromJson(json) ?: emptyList()
            list.map { item ->
                HotspotProfile(
                    id = (item[".id"] ?: item["id"] ?: "").toString(),
                    name = (item["name"] ?: "").toString(),
                    rateLimit = (item["rate-limit"] ?: "").toString(),
                    sharedUsers = (item["shared-users"] as? Number)?.toInt() ?: 1,
                    onLogin = (item["on-login"] ?: "").toString()
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
