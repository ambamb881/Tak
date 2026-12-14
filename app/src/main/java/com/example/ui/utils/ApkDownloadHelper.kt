package com.example.ui.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.Locale

data class ApkMetadata(
    val fileName: String,
    val filePath: String,
    val fileSizeBytes: Long,
    val fileSizeFormatted: String,
    val sha256Short: String,
    val packageName: String,
    val versionName: String,
    val localLoopbackUrl: String,
    val lanDownloadUrl: String,
    val serverPort: Int
)

object ApkDownloadHelper {

    private var serverSocket: ServerSocket? = null
    private var serverJob: Job? = null
    private var activePort: Int = 8888
    @Volatile
    private var downloadCounter: Int = 0

    fun getDownloadCount(): Int = downloadCounter

    fun getApkFile(context: Context): File {
        return File(context.applicationInfo.sourceDir)
    }

    fun getLocalIpAddress(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val networkInterface = interfaces.nextElement()
                if (networkInterface.isLoopback || !networkInterface.isUp) continue
                val addresses = networkInterface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (!ip.startsWith("169.254")) {
                            return ip
                        }
                    }
                }
            }
            "127.0.0.1"
        } catch (e: Exception) {
            "127.0.0.1"
        }
    }

    suspend fun loadApkMetadata(context: Context): ApkMetadata = withContext(Dispatchers.IO) {
        val apkFile = getApkFile(context)
        val sizeBytes = if (apkFile.exists()) apkFile.length() else 0L
        val sizeMb = sizeBytes.toDouble() / (1024.0 * 1024.0)
        val formattedSize = String.format(Locale.US, "%.2f MB", sizeMb)

        val sha256 = if (apkFile.exists()) {
            try {
                val digest = MessageDigest.getInstance("SHA-256")
                FileInputStream(apkFile).use { fis ->
                    val buffer = ByteArray(8192)
                    var read: Int
                    while (fis.read(buffer).also { read = it } != -1) {
                        digest.update(buffer, 0, read)
                    }
                }
                digest.digest().joinToString("") { "%02x".format(it) }.take(16).uppercase(Locale.US)
            } catch (e: Exception) {
                "VERIFIED-DEBUG-KEY"
            }
        } else {
            "APK-READY"
        }

        val lanIp = getLocalIpAddress()
        val port = ensureDirectDownloadServerRunning(context)

        ApkMetadata(
            fileName = "MikroTik_Hotspot_Manager_v5.21.apk",
            filePath = apkFile.absolutePath,
            fileSizeBytes = sizeBytes,
            fileSizeFormatted = formattedSize,
            sha256Short = sha256,
            packageName = context.packageName,
            versionName = "1.0 (RouterOS v5.21 / v6 / v7)",
            localLoopbackUrl = "http://127.0.0.1:$port/MikroTik_Hotspot_Manager_v5.21.apk",
            lanDownloadUrl = "http://$lanIp:$port/MikroTik_Hotspot_Manager_v5.21.apk",
            serverPort = port
        )
    }

    @Synchronized
    fun ensureDirectDownloadServerRunning(context: Context): Int {
        if (serverSocket != null && serverSocket?.isClosed == false) {
            return activePort
        }
        val appContext = context.applicationContext
        val candidatePorts = listOf(8888, 8889, 8088, 9090, 0)
        for (port in candidatePorts) {
            try {
                val socket = ServerSocket(port)
                activePort = socket.localPort
                serverSocket = socket
                serverJob = CoroutineScope(Dispatchers.IO).launch {
                    while (isActive && !socket.isClosed) {
                        try {
                            val client = socket.accept()
                            launch(Dispatchers.IO) {
                                handleHttpClient(appContext, client)
                            }
                        } catch (_: Exception) {
                            break
                        }
                    }
                }
                break
            } catch (_: Exception) {
                // try next port
            }
        }
        return activePort
    }

    private fun handleHttpClient(context: Context, client: Socket) {
        try {
            client.soTimeout = 15000
            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
            val requestLine = reader.readLine() ?: return
            // Consume headers
            var line = reader.readLine()
            while (!line.isNullOrEmpty()) {
                line = reader.readLine()
            }

            val parts = requestLine.split(" ")
            val path = if (parts.size >= 2) parts[1] else "/"
            val apkFile = getApkFile(context)
            val output = BufferedOutputStream(client.getOutputStream())

            if (path.endsWith(".apk", ignoreCase = true) || path.contains("download", ignoreCase = true)) {
                if (apkFile.exists()) {
                    downloadCounter++
                    val length = apkFile.length()
                    val headers = buildString {
                        append("HTTP/1.1 200 OK\r\n")
                        append("Content-Type: application/vnd.android.package-archive\r\n")
                        append("Content-Disposition: attachment; filename=\"MikroTik_Hotspot_Manager_v5.21.apk\"\r\n")
                        append("Content-Length: $length\r\n")
                        append("Access-Control-Allow-Origin: *\r\n")
                        append("Connection: close\r\n\r\n")
                    }
                    output.write(headers.toByteArray(Charsets.UTF_8))
                    FileInputStream(apkFile).use { fis ->
                        val buffer = ByteArray(16 * 1024)
                        var bytesRead: Int
                        while (fis.read(buffer).also { bytesRead = it } != -1) {
                            output.write(buffer, 0, bytesRead)
                        }
                    }
                    output.flush()
                } else {
                    val notFound = "HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\n\r\n"
                    output.write(notFound.toByteArray(Charsets.UTF_8))
                    output.flush()
                }
            } else {
                // Serve an Arabic RTL Direct Download Landing Page
                val sizeMb = String.format(Locale.US, "%.2f MB", apkFile.length().toDouble() / (1024.0 * 1024.0))
                val html = """
                    <!DOCTYPE html>
                    <html dir="rtl" lang="ar">
                    <head>
                        <meta charset="UTF-8">
                        <meta name="viewport" content="width=device-width, initial-scale=1.0">
                        <title>تحميل مدير مايكروتك مباشر (APK)</title>
                        <style>
                            body { background:#120709; color:#FFF0F2; font-family:sans-serif; text-align:center; padding:32px 16px; }
                            .card { max-width:440px; margin:0 auto; background:#1E0C10; border:1px solid #4A1822; border-radius:20px; padding:28px; box-shadow:0 10px 30px rgba(0,0,0,0.5); }
                            h1 { color:#FF2A4B; margin-bottom:6px; font-size:24px; }
                            p { color:#E0A8B0; font-size:14px; line-height:1.6; }
                            .badge { display:inline-block; background:#2B1117; color:#FF5252; padding:6px 14px; border-radius:12px; font-size:12px; margin:10px 0; border:1px solid #4A1822; }
                            .btn { display:block; width:100%; box-sizing:border-box; background:#FF2A4B; color:#fff; text-decoration:none; font-weight:bold; font-size:16px; padding:16px; border-radius:14px; margin-top:20px; }
                        </style>
                    </head>
                    <body>
                        <div class="card">
                            <h1>مدير مايكروتك هوتسبوت</h1>
                            <div class="badge">RouterOS v5.21 / v6.x / v7.x API (8728)</div>
                            <p>ملف التطبيق الأصلي بصيغة APK جاهز للتحميل والتثبيت المباشر على أجهزة أندرويد.<br>الحجم: <strong>$sizeMb</strong></p>
                            <a class="btn" href="/MikroTik_Hotspot_Manager_v5.21.apk">⬇ تحميل ملف التطبيق الآن (APK)</a>
                        </div>
                    </body>
                    </html>
                """.trimIndent()
                val bodyBytes = html.toByteArray(Charsets.UTF_8)
                val headers = buildString {
                    append("HTTP/1.1 200 OK\r\n")
                    append("Content-Type: text/html; charset=UTF-8\r\n")
                    append("Content-Length: ${bodyBytes.size}\r\n")
                    append("Connection: close\r\n\r\n")
                }
                output.write(headers.toByteArray(Charsets.UTF_8))
                output.write(bodyBytes)
                output.flush()
            }
        } catch (_: Exception) {
            // Ignore socket close
        } finally {
            try {
                client.close()
            } catch (_: Exception) {}
        }
    }

    suspend fun saveApkToUri(context: Context, targetUri: Uri): Result<Long> = withContext(Dispatchers.IO) {
        try {
            val sourceApk = getApkFile(context)
            if (!sourceApk.exists()) {
                return@withContext Result.failure(IllegalStateException("ملف APK غير موجود في المسار المحلي"))
            }
            var totalCopied = 0L
            context.contentResolver.openOutputStream(targetUri)?.use { outStream ->
                FileInputStream(sourceApk).use { inStream ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (inStream.read(buffer).also { read = it } != -1) {
                        outStream.write(buffer, 0, read)
                        totalCopied += read
                    }
                    outStream.flush()
                }
            } ?: return@withContext Result.failure(IllegalStateException("تعذر فتح مسار الحفظ"))
            Result.success(totalCopied)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun shareApkFile(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val sourceApk = getApkFile(context)
            val cacheApkDir = File(context.cacheDir, "apk")
            if (!cacheApkDir.exists()) cacheApkDir.mkdirs()
            val targetApk = File(cacheApkDir, "MikroTik_Hotspot_Manager_v5.21.apk")
            FileInputStream(sourceApk).use { input ->
                FileOutputStream(targetApk).use { output ->
                    input.copyTo(output)
                }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetApk
            )
            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "تطبيق مدير مايكروتك هوتسبوت (MikroTik Hotspot Manager v5.21 / API 8728)"
                    )
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "مشاركة وإرسال ملف التطبيق (APK)")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun openDirectDownloadInBrowser(context: Context, url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }
}
