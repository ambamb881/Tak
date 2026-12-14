package com.example.network

import android.content.Context
import android.content.SharedPreferences
import androidx.room.Room
import com.example.data.*
import com.example.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

sealed class ConnectionStatus {
    object Disconnected : ConnectionStatus()
    object Connecting : ConnectionStatus()
    data class Connected(val model: String, val ip: String) : ConnectionStatus()
    data class Error(val message: String) : ConnectionStatus()
}

class MikroTikRepository(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(Dispatchers.IO)
    private val apiClient = MikroTikApiClient()
    private val socketClient = MikroTikApiSocketClient()
    private val authPrefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val database = Room.databaseBuilder(
        appContext,
        AppDatabase::class.java,
        "mikrotik_manager.db"
    ).fallbackToDestructiveMigration().build()

    private val initialSavedConfig: RouterConfig? = loadPinnedConfigFromPrefs()

    private val _hasSavedLogin = MutableStateFlow(initialSavedConfig != null)
    val hasSavedLogin: StateFlow<Boolean> = _hasSavedLogin.asStateFlow()

    private val _currentConfig = MutableStateFlow(
        initialSavedConfig ?: RouterConfig()
    )
    val currentConfig: StateFlow<RouterConfig> = _currentConfig.asStateFlow()

    private val _connectionStatus = MutableStateFlow<ConnectionStatus>(
        if (initialSavedConfig != null) ConnectionStatus.Connecting else ConnectionStatus.Disconnected
    )
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    // Live router data states (empty until connected to a real router)
    private val _users = MutableStateFlow<List<HotspotUser>>(emptyList())
    val users: StateFlow<List<HotspotUser>> = _users.asStateFlow()

    private val _activeSessions = MutableStateFlow<List<HotspotActive>>(emptyList())
    val activeSessions: StateFlow<List<HotspotActive>> = _activeSessions.asStateFlow()

    private val _profiles = MutableStateFlow<List<HotspotProfile>>(emptyList())
    val profiles: StateFlow<List<HotspotProfile>> = _profiles.asStateFlow()

    private val _systemResource = MutableStateFlow(SystemResource())
    val systemResource: StateFlow<SystemResource> = _systemResource.asStateFlow()

    private val _traffic = MutableStateFlow(
        InterfaceTraffic("Hotspot", rxBps = 0L, txBps = 0L)
    )
    val traffic: StateFlow<InterfaceTraffic> = _traffic.asStateFlow()

    private val _logs = MutableStateFlow<List<MikroTikLog>>(emptyList())
    val logs: StateFlow<List<MikroTikLog>> = _logs.asStateFlow()

    val savedBatches: Flow<List<VoucherBatchEntity>> = database.voucherDao().getAllBatches()
    val savedRouters: Flow<List<RouterEntity>> = database.routerDao().getAllRouters()

    init {
        startResourceMonitor()
        // Auto-login on startup if pinned router credentials exist
        scope.launch {
            val startupConfig = initialSavedConfig ?: database.routerDao().getDefaultRouter()?.toConfig()?.also {
                savePinnedConfigToPrefs(it)
                _currentConfig.value = it
                _hasSavedLogin.value = true
            }
            if (startupConfig != null) {
                updateConfigAndConnect(startupConfig, pinLogin = true)
            }
        }
    }

    private fun startResourceMonitor() {
        scope.launch {
            while (true) {
                delay(4000)
                if (_connectionStatus.value is ConnectionStatus.Connected) {
                    val cfg = _currentConfig.value
                    val resResult = if (isApiSocket(cfg)) {
                        socketClient.testConnection(cfg)
                    } else {
                        apiClient.testConnection(cfg)
                    }
                    resResult.onSuccess { res ->
                        _systemResource.value = res
                    }
                }
            }
        }
    }

    private fun isApiSocket(config: RouterConfig): Boolean {
        return config.connectionType == "API" || config.port == 8728 || config.port == 8729 || config.version.startsWith("v5") || config.version.startsWith("v6")
    }

    suspend fun updateConfigAndConnect(newConfig: RouterConfig, pinLogin: Boolean = true) {
        val cleanHost = newConfig.host.trim().ifBlank { "192.168.88.1" }
        val cleanUser = newConfig.username.trim().ifBlank { "admin" }
        val stableId = "router_${cleanHost}_${newConfig.port}"
        val normalizedConfig = newConfig.copy(
            id = stableId,
            name = newConfig.name.trim().ifBlank { "راوتر مايكروتك ($cleanHost)" },
            host = cleanHost,
            username = cleanUser
        )

        _currentConfig.value = normalizedConfig
        _connectionStatus.value = ConnectionStatus.Connecting

        if (pinLogin) {
            savePinnedConfigToPrefs(normalizedConfig)
            _hasSavedLogin.value = true
            database.routerDao().clearDefaultFlags()
            database.routerDao().insertRouter(
                RouterEntity(
                    id = normalizedConfig.id,
                    name = normalizedConfig.name,
                    host = normalizedConfig.host,
                    port = normalizedConfig.port,
                    username = normalizedConfig.username,
                    passwordEncrypted = normalizedConfig.password,
                    useSsl = normalizedConfig.useSsl,
                    version = normalizedConfig.version,
                    connectionType = normalizedConfig.connectionType,
                    isDefault = true
                )
            )
        }

        val test = if (isApiSocket(normalizedConfig)) {
            socketClient.testConnection(normalizedConfig)
        } else {
            apiClient.testConnection(normalizedConfig)
        }

        test.fold(
            onSuccess = { res ->
                _systemResource.value = res
                _connectionStatus.value = ConnectionStatus.Connected(res.model, normalizedConfig.host)
                addLog("system,info", "تم الاتصال بنجاح بالراوتر ${res.model} (${normalizedConfig.host}:${normalizedConfig.port})")
                refreshData()
            },
            onFailure = { error ->
                val isLocalIp = normalizedConfig.host.startsWith("192.168.") ||
                    normalizedConfig.host.startsWith("10.") ||
                    normalizedConfig.host.startsWith("172.")
                val hint = if (isLocalIp) {
                    " (تأكد من الاتصال بنفس شبكة الواي فاي وتفعيل خدمة API في الراوتر)"
                } else ""
                val msg = (error.message ?: "تعذر الوصول للراوتر على ${normalizedConfig.host}:${normalizedConfig.port}") + hint
                _connectionStatus.value = ConnectionStatus.Error(msg)
                addLog("system,error", "فشل الاتصال بالراوتر ${normalizedConfig.host}: ${error.message ?: "خطأ في الشبكة"}")
            }
        )
    }

    suspend fun reconnectPinnedRouter() {
        val cfg = loadPinnedConfigFromPrefs() ?: _currentConfig.value
        updateConfigAndConnect(cfg, pinLogin = _hasSavedLogin.value)
    }

    suspend fun logoutAndClearPinnedLogin() {
        clearPinnedConfigFromPrefs()
        database.routerDao().clearDefaultFlags()
        _hasSavedLogin.value = false
        _currentConfig.value = RouterConfig()
        _connectionStatus.value = ConnectionStatus.Disconnected
        _users.value = emptyList()
        _activeSessions.value = emptyList()
        _profiles.value = emptyList()
        _systemResource.value = SystemResource()
        _traffic.value = InterfaceTraffic("Hotspot", 0L, 0L)
        _logs.value = emptyList()
    }

    suspend fun refreshData() {
        val config = _currentConfig.value

        // Fetch live users
        val usersResult = if (isApiSocket(config)) {
            socketClient.fetchHotspotUsers(config)
        } else {
            apiClient.fetchHotspotUsers(config)
        }
        usersResult.onSuccess { liveUsers ->
            _users.value = liveUsers
        }

        // Fetch live active sessions
        val activeResult = if (isApiSocket(config)) {
            socketClient.fetchActiveSessions(config)
        } else {
            apiClient.fetchActiveSessions(config)
        }
        activeResult.onSuccess { liveActive ->
            _activeSessions.value = liveActive
        }

        // Fallback App-Side Auto-Bind MAC: if any autoBindMac user is currently active and has empty MAC, lock it immediately
        val currentUsers = _users.value
        val currentActive = _activeSessions.value
        var boundAny = false
        for (user in currentUsers) {
            if (user.autoBindMac && user.macAddress.isBlank()) {
                val activeSession = currentActive.firstOrNull {
                    it.user.equals(user.name, ignoreCase = true) && it.macAddress.isNotBlank()
                }
                if (activeSession != null) {
                    val updatedUser = user.copy(macAddress = activeSession.macAddress)
                    val bindResult = if (isApiSocket(config)) {
                        socketClient.updateHotspotUser(config, updatedUser)
                    } else {
                        apiClient.updateHotspotUser(config, updatedUser)
                    }
                    if (bindResult.isSuccess) {
                        boundAny = true
                        addLog("hotspot,info", "تم ربط الماك تلقائياً للحساب ${user.name} -> ${activeSession.macAddress}")
                    }
                }
            }
        }
        if (boundAny) {
            val reFetch = if (isApiSocket(config)) {
                socketClient.fetchHotspotUsers(config)
            } else {
                apiClient.fetchHotspotUsers(config)
            }
            reFetch.onSuccess { _users.value = it }
        }

        // Fetch profiles
        val profilesResult = if (isApiSocket(config)) {
            socketClient.fetchProfiles(config)
        } else {
            apiClient.fetchProfiles(config)
        }
        profilesResult.onSuccess { liveProfiles ->
            if (liveProfiles.isNotEmpty()) {
                _profiles.value = liveProfiles
            }
        }
    }

    suspend fun addHotspotUser(user: HotspotUser): Result<Unit> {
        val config = _currentConfig.value
        val shouldAutoBind = user.autoBindMac && user.macAddress.isBlank()
        val taggedComment = if (shouldAutoBind) {
            val base = user.comment.replace("[AUTO-MAC]", "").trim()
            if (base.isBlank()) "[AUTO-MAC]" else "$base [AUTO-MAC]"
        } else {
            user.comment.trim()
        }
        val preparedUser = user.copy(
            comment = taggedComment,
            macAddress = if (shouldAutoBind) "" else user.macAddress.trim(),
            autoBindMac = shouldAutoBind
        )

        val result = if (isApiSocket(config)) {
            socketClient.addHotspotUser(config, preparedUser)
        } else {
            apiClient.addHotspotUser(config, preparedUser)
        }
        return result.map {
            if (shouldAutoBind) {
                if (isApiSocket(config)) {
                    socketClient.ensureProfileAutoBindScript(config, preparedUser.profile)
                } else {
                    apiClient.ensureProfileAutoBindScript(config, preparedUser.profile)
                }
            }
            refreshData()
            val macNote = if (shouldAutoBind) " (ربط تلقائي بأول ماك)" else ""
            addLog("hotspot,info", "تمت إضافة العميل ${preparedUser.name}$macNote")
        }
    }

    suspend fun updateHotspotUser(user: HotspotUser): Result<Unit> {
        val config = _currentConfig.value
        val result = if (isApiSocket(config)) {
            socketClient.updateHotspotUser(config, user)
        } else {
            apiClient.updateHotspotUser(config, user)
        }
        return result.map {
            refreshData()
            addLog("hotspot,info", "تم تعديل العميل ${user.name}")
        }
    }

    suspend fun unbindUserMac(userId: String): Result<Unit> {
        val config = _currentConfig.value
        val user = _users.value.find { it.id == userId || it.name == userId }
            ?: return Result.failure(Exception("العميل غير موجود"))

        // Disconnect any currently active session for this user so the old device isn't immediately rebound
        val activeForUser = _activeSessions.value.filter {
            it.user.equals(user.name, ignoreCase = true)
        }
        for (session in activeForUser) {
            if (session.id.isNotBlank()) {
                if (isApiSocket(config)) {
                    socketClient.removeActiveSession(config, session.id)
                } else {
                    apiClient.removeActiveSession(config, session.id)
                }
            }
        }

        val baseComment = user.comment.replace("[AUTO-MAC]", "").trim()
        val updatedComment = if (baseComment.isBlank()) "[AUTO-MAC]" else "$baseComment [AUTO-MAC]"

        val result = if (isApiSocket(config)) {
            socketClient.unbindUserMac(config, user, updatedComment)
        } else {
            apiClient.unbindUserMac(config, user, updatedComment)
        }
        return result.map {
            if (isApiSocket(config)) {
                socketClient.ensureProfileAutoBindScript(config, user.profile)
            } else {
                apiClient.ensureProfileAutoBindScript(config, user.profile)
            }
            refreshData()
            addLog("hotspot,info", "تم فك ربط الماك للعميل ${user.name} وتجهيزه لأول جهاز جديد")
        }
    }

    suspend fun toggleUserStatus(userId: String, currentDisabled: Boolean): Result<Unit> {
        val user = _users.value.find { it.id == userId } ?: return Result.failure(Exception("العميل غير موجود"))
        val updated = user.copy(disabled = !currentDisabled)
        return updateHotspotUser(updated)
    }

    suspend fun deleteHotspotUser(userId: String): Result<Unit> {
        val config = _currentConfig.value
        val user = _users.value.find { it.id == userId }
        val result = if (isApiSocket(config)) {
            socketClient.deleteHotspotUser(config, userId)
        } else {
            apiClient.deleteHotspotUser(config, userId)
        }
        return result.map {
            refreshData()
            addLog("hotspot,info", "تم حذف العميل ${user?.name ?: userId}")
        }
    }

    suspend fun resetUserCounters(userId: String): Result<Unit> {
        val config = _currentConfig.value
        val user = _users.value.find { it.id == userId }
        val result = if (isApiSocket(config)) {
            socketClient.resetUserCounters(config, userId)
        } else {
            apiClient.resetUserCounters(config, userId)
        }
        return result.map {
            refreshData()
            addLog("hotspot,info", "تم تصفير عدادات العميل ${user?.name ?: userId}")
        }
    }

    suspend fun renewHotspotUser(
        user: HotspotUser,
        newProfile: String,
        newLimitBytesTotal: Long,
        newLimitUptime: String,
        resetCounters: Boolean = true,
        enableAccount: Boolean = true
    ): Result<Unit> {
        val config = _currentConfig.value
        val updatedUser = user.copy(
            profile = newProfile,
            limitBytesTotal = newLimitBytesTotal,
            limitUptime = newLimitUptime,
            disabled = if (enableAccount) false else user.disabled,
            bytesIn = if (resetCounters) 0L else user.bytesIn,
            bytesOut = if (resetCounters) 0L else user.bytesOut,
            uptime = if (resetCounters) "0s" else user.uptime
        )

        if (resetCounters) {
            if (isApiSocket(config)) {
                socketClient.resetUserCounters(config, user.id)
            } else {
                apiClient.resetUserCounters(config, user.id)
            }
        }

        val updateRes = if (isApiSocket(config)) {
            socketClient.updateHotspotUser(config, updatedUser)
        } else {
            apiClient.updateHotspotUser(config, updatedUser)
        }

        return updateRes.map {
            refreshData()
            addLog("hotspot,info", "تم تجديد باقة العميل ${user.name} بنجاح")
        }
    }

    suspend fun kickActiveSession(sessionId: String): Result<Unit> {
        val config = _currentConfig.value
        val session = _activeSessions.value.find { it.id == sessionId }
        val result = if (isApiSocket(config)) {
            socketClient.removeActiveSession(config, sessionId)
        } else {
            apiClient.removeActiveSession(config, sessionId)
        }
        return result.map {
            refreshData()
            addLog("hotspot,info", "تم فصل الجلسة النشطة ${session?.user ?: sessionId}")
        }
    }

    suspend fun addProfile(profile: HotspotProfile): Result<Unit> {
        val config = _currentConfig.value
        val result = apiClient.addProfile(config, profile)
        return result.map { refreshData() }
    }

    suspend fun rebootRouter(): Result<Unit> {
        val config = _currentConfig.value
        val result = if (isApiSocket(config)) {
            socketClient.rebootRouter(config)
        } else {
            apiClient.rebootRouter(config)
        }
        return result.map {
            _connectionStatus.value = ConnectionStatus.Connecting
            addLog("system,warning", "تم إرسال أمر Reboot للراوتر بنجاح")
        }
    }

    // Batch Hotspot Card / Voucher Generator
    suspend fun generateVoucherBatch(
        count: Int,
        prefix: String,
        profile: String,
        price: Double,
        timeLimit: String,
        dataLimitBytes: Long,
        samePasswordAsCode: Boolean
    ): VoucherBatch {
        val cards = mutableListOf<VoucherCard>()
        val batchId = UUID.randomUUID().toString().take(8)
        val config = _currentConfig.value
        var uploadedCount = 0

        for (i in 1..count) {
            val randomDigits = Random.nextInt(100000, 999999).toString()
            val code = if (prefix.isNotBlank()) "$prefix$randomDigits" else randomDigits
            val password = if (samePasswordAsCode) code else Random.nextInt(1000, 9999).toString()

            val hotspotUser = HotspotUser(
                id = "*v_${code}",
                name = code,
                password = password,
                profile = profile,
                limitUptime = timeLimit,
                limitBytesTotal = dataLimitBytes,
                comment = "كرت $price ج - $batchId"
            )

            val uploadRes = if (isApiSocket(config)) {
                socketClient.addHotspotUser(config, hotspotUser)
            } else {
                apiClient.addHotspotUser(config, hotspotUser)
            }
            if (uploadRes.isSuccess) {
                uploadedCount++
            }

            val card = VoucherCard(
                code = code,
                password = password,
                profile = profile,
                price = price,
                timeLimit = timeLimit,
                dataLimitBytes = dataLimitBytes,
                comment = "Batch #$batchId - $price EGP",
                isUploadedToRouter = uploadRes.isSuccess
            )
            cards.add(card)
        }

        val batchTitle = if (count == 1) "كرت هوتسبوت جديد ($profile)" else "دفعة كروت $profile ($count كرت)"

        val batch = VoucherBatch(
            id = batchId,
            title = batchTitle,
            createdAt = System.currentTimeMillis(),
            profile = profile,
            count = count,
            price = price,
            timeLimit = timeLimit,
            dataLimitBytes = dataLimitBytes,
            vouchers = cards
        )

        // Save in Room Database
        val entity = VoucherBatchEntity(
            id = batchId,
            title = batch.title,
            createdAt = batch.createdAt,
            profile = batch.profile,
            count = batch.count,
            price = batch.price,
            timeLimit = batch.timeLimit,
            dataLimitBytes = batch.dataLimitBytes,
            cardsJson = Converters().fromCardsList(cards)
        )
        database.voucherDao().insertBatch(entity)

        if (uploadedCount > 0) {
            refreshData()
        }

        val logMessage = if (count == 1) {
            "تم إنشاء كرت هوتسبوت جديد لبروفايل $profile (تم رفع $uploadedCount/$count)"
        } else {
            "تم توليد دفعة كروت بعدد $count كرت لبروفايل $profile (تم رفع $uploadedCount/$count)"
        }
        addLog("hotspot,info", logMessage)
        return batch
    }

    suspend fun testConnectionOnly(config: RouterConfig): Result<SystemResource> {
        return if (isApiSocket(config)) {
            socketClient.testConnection(config)
        } else {
            apiClient.testConnection(config)
        }
    }

    suspend fun deleteSavedRouter(id: String) {
        val currentPinned = loadPinnedConfigFromPrefs()
        database.routerDao().deleteRouter(id)
        if (currentPinned?.id == id) {
            logoutAndClearPinnedLogin()
        }
    }

    private fun savePinnedConfigToPrefs(config: RouterConfig) {
        authPrefs.edit()
            .putBoolean(KEY_IS_PINNED, true)
            .putString(KEY_ID, config.id)
            .putString(KEY_NAME, config.name)
            .putString(KEY_HOST, config.host)
            .putInt(KEY_PORT, config.port)
            .putString(KEY_USERNAME, config.username)
            .putString(KEY_PASSWORD, config.password)
            .putBoolean(KEY_USE_SSL, config.useSsl)
            .putString(KEY_VERSION, config.version)
            .putString(KEY_CONN_TYPE, config.connectionType)
            .apply()
    }

    private fun loadPinnedConfigFromPrefs(): RouterConfig? {
        if (!authPrefs.getBoolean(KEY_IS_PINNED, false)) return null
        val host = authPrefs.getString(KEY_HOST, null) ?: return null
        if (host.isBlank()) return null
        val port = authPrefs.getInt(KEY_PORT, 8728)
        val version = authPrefs.getString(KEY_VERSION, if (port == 80 || port == 443) "v7.x" else "v5.21") ?: "v5.21"
        val connType = authPrefs.getString(KEY_CONN_TYPE, if (version.startsWith("v7")) "REST" else "API") ?: "API"
        return RouterConfig(
            id = authPrefs.getString(KEY_ID, "router_${host}_${port}") ?: "router_${host}_${port}",
            name = authPrefs.getString(KEY_NAME, "راوتر مايكروتك") ?: "راوتر مايكروتك",
            host = host,
            port = port,
            username = authPrefs.getString(KEY_USERNAME, "admin") ?: "admin",
            password = authPrefs.getString(KEY_PASSWORD, "") ?: "",
            useSsl = authPrefs.getBoolean(KEY_USE_SSL, false),
            version = version,
            connectionType = connType
        )
    }

    private fun clearPinnedConfigFromPrefs() {
        authPrefs.edit().clear().apply()
    }

    private fun RouterEntity.toConfig(): RouterConfig = RouterConfig(
        id = id,
        name = name,
        host = host,
        port = port,
        username = username,
        password = passwordEncrypted,
        useSsl = useSsl,
        version = version,
        connectionType = connectionType
    )

    private fun addLog(topics: String, message: String) {
        val timeNow = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
        val newLog = MikroTikLog(
            id = UUID.randomUUID().toString(),
            time = timeNow,
            topics = topics,
            message = message
        )
        _logs.update { listOf(newLog) + it.take(25) }
    }

    companion object {
        private const val PREFS_NAME = "mikrotik_pinned_auth"
        private const val KEY_IS_PINNED = "is_login_pinned"
        private const val KEY_ID = "pinned_id"
        private const val KEY_NAME = "pinned_name"
        private const val KEY_HOST = "pinned_host"
        private const val KEY_PORT = "pinned_port"
        private const val KEY_USERNAME = "pinned_username"
        private const val KEY_PASSWORD = "pinned_password"
        private const val KEY_USE_SSL = "pinned_use_ssl"
        private const val KEY_VERSION = "pinned_version"
        private const val KEY_CONN_TYPE = "pinned_conn_type"
    }
}
