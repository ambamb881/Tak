package com.example.model

data class RouterConfig(
    val id: String = "default_router",
    val name: String = "راوتر مايكروتك الرئيسي",
    val host: String = "192.168.88.1",
    val port: Int = 8728,
    val username: String = "admin",
    val password: String = "",
    val useSsl: Boolean = false,
    val version: String = "v5.21",
    val connectionType: String = "API" // "API" for v5.21/v6.x (port 8728), "REST" for v7.x (port 80)
)

data class HotspotUser(
    val id: String,
    val name: String,
    val password: String = "",
    val profile: String = "default",
    val uptime: String = "0s",
    val bytesIn: Long = 0L,
    val bytesOut: Long = 0L,
    val limitBytesTotal: Long = 0L, // 0 = unlimited
    val limitUptime: String = "", // e.g. "1d 00:00:00" or empty
    val comment: String = "",
    val disabled: Boolean = false,
    val macAddress: String = "",
    val autoBindMac: Boolean = false,
    val server: String = "all",
    val email: String = ""
) {
    val bytesTotal: Long get() = bytesIn + bytesOut
    val isExpired: Boolean get() {
        if (limitBytesTotal > 0 && bytesTotal >= limitBytesTotal) return true
        return false
    }
    val displayComment: String
        get() = comment.replace("[AUTO-MAC]", "").trim()
}

data class HotspotActive(
    val id: String,
    val server: String = "hotspot1",
    val user: String,
    val address: String,
    val macAddress: String,
    val uptime: String,
    val sessionTimeLeft: String = "",
    val idleTime: String = "",
    val bytesIn: Long = 0L,
    val bytesOut: Long = 0L,
    val loginBy: String = "http-pap"
) {
    val bytesTotal: Long get() = bytesIn + bytesOut
}

data class HotspotProfile(
    val id: String,
    val name: String,
    val rateLimit: String = "2M/5M", // rx/tx
    val sharedUsers: Int = 1,
    val sessionTimeout: String = "",
    val keepaliveTimeout: String = "00:02:00",
    val statusAutorefresh: String = "1m",
    val onLogin: String = ""
)

data class HotspotBinding(
    val id: String,
    val macAddress: String,
    val address: String = "",
    val toAddress: String = "",
    val type: String = "bypassed", // bypassed, blocked, regular
    val comment: String = "",
    val disabled: Boolean = false
)

data class SystemResource(
    val platform: String = "MikroTik",
    val model: String = "غير متصل",
    val version: String = "--",
    val cpu: String = "--",
    val cpuCount: Int = 0,
    val cpuFrequency: Int = 0,
    val cpuLoad: Int = 0, // percentage 0-100
    val freeMemory: Long = 0L,
    val totalMemory: Long = 0L,
    val freeHddSpace: Long = 0L,
    val totalHddSpace: Long = 0L,
    val uptime: String = "--",
    val boardName: String = "--",
    val architectureName: String = "--"
)

data class InterfaceTraffic(
    val name: String,
    val rxBps: Long,
    val txBps: Long,
    val rxPackets: Long = 0,
    val txPackets: Long = 0
)

data class MikroTikLog(
    val id: String,
    val time: String,
    val topics: String,
    val message: String
)

data class VoucherCard(
    val code: String,
    val password: String,
    val profile: String,
    val price: Double,
    val timeLimit: String,
    val dataLimitBytes: Long,
    val comment: String = "",
    val isUploadedToRouter: Boolean = true
)

data class VoucherBatch(
    val id: String,
    val title: String,
    val createdAt: Long,
    val profile: String,
    val count: Int,
    val price: Double,
    val timeLimit: String,
    val dataLimitBytes: Long,
    val vouchers: List<VoucherCard>
)
