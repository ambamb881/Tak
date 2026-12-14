package com.example.network

import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.net.ConnectException
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class MikroTikApiSocketClient {

    private fun createSocket(config: RouterConfig): Socket {
        return if (config.useSsl) {
            try {
                val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
                    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                    override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
                })
                val sslContext = SSLContext.getInstance("TLS")
                sslContext.init(null, trustAllCerts, SecureRandom())
                sslContext.socketFactory.createSocket()
            } catch (e: Exception) {
                Socket()
            }
        } else {
            Socket()
        }
    }

    private fun formatError(e: Exception, config: RouterConfig): Exception {
        return when (e) {
            is ConnectException -> Exception("تعذر الاتصال بـ ${config.host}:${config.port}. تأكد من تشغيل الراوتر وتفعيل خدمة API:\n/ip service enable api")
            is SocketTimeoutException -> Exception("انتهت مهلة الاتصال بالراوتر (${config.host}:${config.port}). تحقق من الاتصال بالواي فاي لنفس الشبكة.")
            is UnknownHostException -> Exception("العنوان غير معروف: ${config.host}")
            else -> e
        }
    }

    private fun writeWord(out: OutputStream, word: String) {
        val bytes = word.toByteArray(Charsets.UTF_8)
        val len = bytes.size
        if (len < 0x80) {
            out.write(len)
        } else if (len < 0x4000) {
            val l = len or 0x8000
            out.write((l shr 8) and 0xFF)
            out.write(l and 0xFF)
        } else if (len < 0x200000) {
            val l = len or 0xC00000
            out.write((l shr 16) and 0xFF)
            out.write((l shr 8) and 0xFF)
            out.write(len and 0xFF)
        } else {
            val l = len or 0xE0000000.toInt()
            out.write((l shr 24) and 0xFF)
            out.write((l shr 16) and 0xFF)
            out.write((l shr 8) and 0xFF)
            out.write(len and 0xFF)
        }
        out.write(bytes)
    }

    private fun readWord(inp: InputStream): String {
        val b = inp.read()
        if (b == -1) throw EOFException("انقطع الاتصال بالراوتر")
        var len = b
        if ((len and 0x80) != 0) {
            if ((len and 0xC0) == 0x80) {
                len = ((len and 0x3F) shl 8) or inp.read()
            } else if ((len and 0xE0) == 0xC0) {
                len = ((len and 0x1F) shl 16) or (inp.read() shl 8) or inp.read()
            } else if ((len and 0xF0) == 0xE0) {
                len = ((len and 0x0F) shl 24) or (inp.read() shl 16) or (inp.read() shl 8) or inp.read()
            }
        }
        if (len == 0) return ""
        val buf = ByteArray(len)
        var read = 0
        while (read < len) {
            val r = inp.read(buf, read, len - read)
            if (r == -1) break
            read += r
        }
        return String(buf, 0, read, Charsets.UTF_8)
    }

    private fun writeSentence(out: OutputStream, words: List<String>) {
        for (w in words) {
            writeWord(out, w)
        }
        out.write(0) // end of sentence
        out.flush()
    }

    private fun readSentence(inp: InputStream): List<String> {
        val words = mutableListOf<String>()
        while (true) {
            val word = readWord(inp)
            if (word.isEmpty()) break
            words.add(word)
        }
        return words
    }

    private fun hexStringToByteArray(s: String): ByteArray {
        val len = s.length
        val data = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            data[i / 2] = ((Character.digit(s[i], 16) shl 4) + Character.digit(s[i + 1], 16)).toByte()
            i += 2
        }
        return data
    }

    private fun bytesToHex(bytes: ByteArray): String {
        val hexChars = "0123456789abcdef"
        val result = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            val i = b.toInt() and 0xFF
            result.append(hexChars[i shr 4])
            result.append(hexChars[i and 0x0F])
        }
        return result.toString()
    }

    // RouterOS v5.21 / v6.x challenge-response login + v7 plain login support
    private fun login(inp: InputStream, out: OutputStream, config: RouterConfig) {
        writeSentence(out, listOf("/login"))
        val response = readSentence(inp)
        if (response.isEmpty()) throw Exception("لا توجد استجابة من خدمة API في الراوتر (تأكد من فتح المنفذ ${config.port})")

        val tag = response.firstOrNull() ?: ""
        if (tag == "!done") {
            var challenge = ""
            for (w in response) {
                if (w.startsWith("=ret=")) {
                    challenge = w.substring(5)
                }
            }

            if (challenge.isNotEmpty()) {
                // v5.21 MD5 challenge response
                val md = MessageDigest.getInstance("MD5")
                md.update(0.toByte())
                md.update(config.password.toByteArray(Charsets.UTF_8))
                md.update(hexStringToByteArray(challenge))
                val hashHex = bytesToHex(md.digest())

                writeSentence(
                    out,
                    listOf(
                        "/login",
                        "=name=${config.username}",
                        "=response=00$hashHex"
                    )
                )
                val loginRes = readSentence(inp)
                if (loginRes.isEmpty() || loginRes[0] != "!done") {
                    var errMsg = "اسم المستخدم أو كلمة المرور غير صحيحة"
                    for (w in loginRes) {
                        if (w.startsWith("=message=")) errMsg = w.substring(9)
                    }
                    throw Exception(errMsg)
                }
                return
            }
        }

        // Direct login fallback (RouterOS v6.43+ / v7)
        writeSentence(
            out,
            listOf(
                "/login",
                "=name=${config.username}",
                "=password=${config.password}"
            )
        )
        val loginRes = readSentence(inp)
        if (loginRes.isEmpty() || loginRes[0] != "!done") {
            var errMsg = "فشل تسجيل الدخول للراوتر"
            for (w in loginRes) {
                if (w.startsWith("=message=")) errMsg = w.substring(9)
            }
            throw Exception(errMsg)
        }
    }

    private fun executeCommand(inp: InputStream, out: OutputStream, cmd: List<String>): List<Map<String, String>> {
        writeSentence(out, cmd)
        val results = mutableListOf<Map<String, String>>()
        var trapMessage: String? = null
        while (true) {
            val sentence = readSentence(inp)
            if (sentence.isEmpty()) break
            val type = sentence[0]
            if (type == "!re") {
                val map = mutableMapOf<String, String>()
                for (w in sentence.drop(1)) {
                    if (w.startsWith("=")) {
                        val eqIdx = w.indexOf('=', 1)
                        if (eqIdx > 1) {
                            val key = w.substring(1, eqIdx)
                            val value = w.substring(eqIdx + 1)
                            map[key] = value
                        }
                    }
                }
                results.add(map)
            } else if (type == "!done") {
                break
            } else if (type == "!trap") {
                var msg = "حدث خطأ في تنفيذ الأمر على الراوتر"
                for (w in sentence) {
                    if (w.startsWith("=message=")) msg = w.substring(9)
                }
                trapMessage = msg
            } else if (type == "!fatal") {
                val msg = sentence.drop(1).joinToString(" ").ifBlank { "انقطع اتصال API بالراوتر" }
                throw Exception(msg)
            }
        }
        if (trapMessage != null) {
            throw Exception(trapMessage)
        }
        return results
    }

    private fun unsetUserAttribute(inp: InputStream, out: OutputStream, userId: String, valueName: String) {
        try {
            executeCommand(inp, out, listOf("/ip/hotspot/user/unset", "=.id=$userId", "=value-name=$valueName"))
        } catch (_: Exception) {
            try {
                executeCommand(inp, out, listOf("/ip/hotspot/user/unset", "=numbers=$userId", "=value-name=$valueName"))
            } catch (_: Exception) {
                executeCommand(inp, out, listOf("/ip/hotspot/user/set", "=.id=$userId", "=$valueName="))
            }
        }
    }

    suspend fun testConnection(config: RouterConfig): Result<SystemResource> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)

            val resList = executeCommand(inp, out, listOf("/system/resource/print"))
            val map = resList.firstOrNull() ?: emptyMap()

            val resource = SystemResource(
                platform = map["platform"] ?: "MikroTik",
                model = map["board-name"] ?: "RouterOS v5.21",
                version = map["version"] ?: config.version,
                cpu = map["cpu"] ?: "Atheros",
                cpuCount = (map["cpu-count"] ?: "1").toIntOrNull() ?: 1,
                cpuFrequency = (map["cpu-frequency"] ?: "400").toIntOrNull() ?: 400,
                cpuLoad = (map["cpu-load"] ?: "15").toIntOrNull() ?: 15,
                freeMemory = (map["free-memory"] ?: "28000000").toLongOrNull() ?: 28_000_000L,
                totalMemory = (map["total-memory"] ?: "32000000").toLongOrNull() ?: 32_000_000L,
                freeHddSpace = (map["free-hdd-space"] ?: "34000000").toLongOrNull() ?: 34_000_000L,
                totalHddSpace = (map["total-hdd-space"] ?: "64000000").toLongOrNull() ?: 64_000_000L,
                uptime = map["uptime"] ?: "1d 04:00:00",
                boardName = map["board-name"] ?: "RB750",
                architectureName = map["architecture-name"] ?: "mipsbe"
            )
            Result.success(resource)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun fetchHotspotUsers(config: RouterConfig): Result<List<HotspotUser>> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)
            val list = executeCommand(inp, out, listOf("/ip/hotspot/user/print"))

            val users = list.map { map ->
                val rawComment = map["comment"] ?: ""
                val rawMac = (map["mac-address"] ?: "").let {
                    if (it == "00:00:00:00:00:00") "" else it
                }
                HotspotUser(
                    id = map[".id"] ?: map["name"] ?: "",
                    name = map["name"] ?: "",
                    password = map["password"] ?: "",
                    profile = map["profile"] ?: "default",
                    uptime = map["uptime"] ?: "0s",
                    bytesIn = (map["bytes-in"] ?: "0").toLongOrNull() ?: 0L,
                    bytesOut = (map["bytes-out"] ?: "0").toLongOrNull() ?: 0L,
                    limitBytesTotal = (map["limit-bytes-total"] ?: "0").toLongOrNull() ?: 0L,
                    limitUptime = map["limit-uptime"] ?: "",
                    comment = rawComment,
                    disabled = map["disabled"] == "true",
                    macAddress = rawMac,
                    autoBindMac = rawComment.contains("[AUTO-MAC]"),
                    server = map["server"] ?: "all"
                )
            }
            Result.success(users)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun addHotspotUser(config: RouterConfig, user: HotspotUser): Result<Boolean> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)

            val cmd = mutableListOf(
                "/ip/hotspot/user/add",
                "=name=${user.name}",
                "=profile=${user.profile}",
                "=disabled=${if (user.disabled) "yes" else "no"}"
            )
            if (user.password.isNotEmpty()) cmd.add("=password=${user.password}")
            if (user.limitUptime.isNotBlank()) cmd.add("=limit-uptime=${user.limitUptime}")
            if (user.limitBytesTotal > 0) cmd.add("=limit-bytes-total=${user.limitBytesTotal}")
            if (user.comment.isNotBlank()) cmd.add("=comment=${user.comment}")
            if (user.macAddress.isNotBlank()) cmd.add("=mac-address=${user.macAddress}")
            if (user.server.isNotBlank()) cmd.add("=server=${user.server}")

            executeCommand(inp, out, cmd)
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun updateHotspotUser(config: RouterConfig, user: HotspotUser): Result<Boolean> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)

            val resolvedId = if (user.id.isNotBlank()) {
                user.id
            } else {
                val found = executeCommand(inp, out, listOf("/ip/hotspot/user/print", "?name=${user.name}"))
                found.firstOrNull()?.get(".id") ?: user.name
            }

            val cmd = mutableListOf(
                "/ip/hotspot/user/set",
                "=.id=$resolvedId",
                "=name=${user.name}",
                "=profile=${user.profile}",
                "=disabled=${if (user.disabled) "yes" else "no"}"
            )
            if (user.password.isNotEmpty()) {
                cmd.add("=password=${user.password}")
            }
            if (user.limitUptime.isNotBlank()) {
                cmd.add("=limit-uptime=${user.limitUptime}")
            }
            cmd.add("=limit-bytes-total=${user.limitBytesTotal.coerceAtLeast(0L)}")
            cmd.add("=comment=${user.comment}")
            if (user.macAddress.isNotBlank()) {
                cmd.add("=mac-address=${user.macAddress.trim()}")
            }

            executeCommand(inp, out, cmd)

            if (user.password.isEmpty()) {
                unsetUserAttribute(inp, out, resolvedId, "password")
            }
            if (user.limitUptime.isBlank()) {
                unsetUserAttribute(inp, out, resolvedId, "limit-uptime")
            }
            if (user.macAddress.isBlank()) {
                unsetUserAttribute(inp, out, resolvedId, "mac-address")
            }

            Result.success(true)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun unbindUserMac(config: RouterConfig, user: HotspotUser, updatedComment: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)

            val resolvedId = if (user.id.isNotBlank()) {
                user.id
            } else {
                val found = executeCommand(inp, out, listOf("/ip/hotspot/user/print", "?name=${user.name}"))
                found.firstOrNull()?.get(".id") ?: user.name
            }

            unsetUserAttribute(inp, out, resolvedId, "mac-address")
            executeCommand(
                inp,
                out,
                listOf(
                    "/ip/hotspot/user/set",
                    "=.id=$resolvedId",
                    "=comment=$updatedComment"
                )
            )
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun deleteHotspotUser(config: RouterConfig, userId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)
            executeCommand(inp, out, listOf("/ip/hotspot/user/remove", "=.id=$userId"))
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun resetUserCounters(config: RouterConfig, userId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)
            executeCommand(inp, out, listOf("/ip/hotspot/user/reset-counters", "=.id=$userId"))
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun fetchActiveSessions(config: RouterConfig): Result<List<HotspotActive>> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)
            val list = executeCommand(inp, out, listOf("/ip/hotspot/active/print"))

            val active = list.map { map ->
                HotspotActive(
                    id = map[".id"] ?: "",
                    server = map["server"] ?: "hotspot1",
                    user = map["user"] ?: "",
                    address = map["address"] ?: "",
                    macAddress = map["mac-address"] ?: "",
                    uptime = map["uptime"] ?: "0s",
                    sessionTimeLeft = map["session-time-left"] ?: "",
                    idleTime = map["idle-time"] ?: "",
                    bytesIn = (map["bytes-in"] ?: "0").toLongOrNull() ?: 0L,
                    bytesOut = (map["bytes-out"] ?: "0").toLongOrNull() ?: 0L,
                    loginBy = map["login-by"] ?: "http-pap"
                )
            }
            Result.success(active)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun removeActiveSession(config: RouterConfig, sessionId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)
            executeCommand(inp, out, listOf("/ip/hotspot/active/remove", "=.id=$sessionId"))
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun fetchProfiles(config: RouterConfig): Result<List<HotspotProfile>> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)
            val list = executeCommand(inp, out, listOf("/ip/hotspot/user/profile/print"))

            val profiles = list.map { map ->
                HotspotProfile(
                    id = map[".id"] ?: "",
                    name = map["name"] ?: "",
                    rateLimit = map["rate-limit"] ?: "2M/5M",
                    sharedUsers = (map["shared-users"] ?: "1").toIntOrNull() ?: 1,
                    onLogin = map["on-login"] ?: ""
                )
            }
            Result.success(profiles)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun ensureProfileAutoBindScript(config: RouterConfig, profileName: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)
            val list = executeCommand(inp, out, listOf("/ip/hotspot/user/profile/print"))
            val target = list.find { it["name"] == profileName } ?: return@withContext Result.success(false)
            val profileId = target[".id"] ?: return@withContext Result.success(false)
            val existingOnLogin = target["on-login"] ?: ""

            if (existingOnLogin.contains("AUTO-MAC")) {
                return@withContext Result.success(true)
            }

            val autoBindSnippet =
                ":local uMac [/ip hotspot user get [find name=\$user] mac-address]; " +
                ":local uCmt [/ip hotspot user get [find name=\$user] comment]; " +
                ":if (([:len \$uMac] = 0) && ([:typeof [:find \$uCmt \"AUTO-MAC\"]] = \"num\")) do={ " +
                "/ip hotspot user set [find name=\$user] mac-address=\$\"mac-address\"; }"

            val newOnLogin = if (existingOnLogin.isBlank()) {
                autoBindSnippet
            } else {
                "$existingOnLogin\n$autoBindSnippet"
            }

            executeCommand(
                inp,
                out,
                listOf(
                    "/ip/hotspot/user/profile/set",
                    "=.id=$profileId",
                    "=on-login=$newOnLogin"
                )
            )
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }

    suspend fun rebootRouter(config: RouterConfig): Result<Boolean> = withContext(Dispatchers.IO) {
        val socket = createSocket(config)
        try {
            socket.connect(InetSocketAddress(config.host, config.port), 5000)
            socket.soTimeout = 8000
            val inp = socket.getInputStream()
            val out = socket.getOutputStream()

            login(inp, out, config)
            executeCommand(inp, out, listOf("/system/reboot"))
            Result.success(true)
        } catch (e: Exception) {
            Result.failure(formatError(e, config))
        } finally {
            try { socket.close() } catch (ignored: Exception) {}
        }
    }
}
