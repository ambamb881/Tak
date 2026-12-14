package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.VoucherBatchEntity
import com.example.model.*
import com.example.network.ConnectionStatus
import com.example.network.MikroTikRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class UserFilter {
    ALL,
    ACTIVE,
    DISABLED,
    EXPIRED
}

class MikroTikViewModel(application: Application) : AndroidViewModel(application) {
    val repository = MikroTikRepository(application)

    val currentConfig = repository.currentConfig
    val connectionStatus = repository.connectionStatus
    val hasSavedLogin = repository.hasSavedLogin
    val users = repository.users
    val activeSessions = repository.activeSessions
    val profiles = repository.profiles
    val systemResource = repository.systemResource
    val traffic = repository.traffic
    val logs = repository.logs
    val savedBatches = repository.savedBatches

    // Navigation tab: 0=Dashboard, 1=Users, 2=Active, 3=Vouchers, 4=Router
    private val _selectedTab = MutableStateFlow(0)
    val selectedTab: StateFlow<Int> = _selectedTab.asStateFlow()

    // Filtering & Search
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _userFilter = MutableStateFlow(UserFilter.ALL)
    val userFilter: StateFlow<UserFilter> = _userFilter.asStateFlow()

    private val _selectedProfileFilter = MutableStateFlow<String?>(null)
    val selectedProfileFilter: StateFlow<String?> = _selectedProfileFilter.asStateFlow()

    // Dialog & Sheet States
    private val _showAddUserScreen = MutableStateFlow(false)
    val showAddUserScreen: StateFlow<Boolean> = _showAddUserScreen.asStateFlow()

    private val _showRouterConnectionScreen = MutableStateFlow(!repository.hasSavedLogin.value)
    val showRouterConnectionScreen: StateFlow<Boolean> = _showRouterConnectionScreen.asStateFlow()

    private val _isTestingConnection = MutableStateFlow(false)
    val isTestingConnection: StateFlow<Boolean> = _isTestingConnection.asStateFlow()

    private val _testConnectionResult = MutableStateFlow<String?>(null)
    val testConnectionResult: StateFlow<String?> = _testConnectionResult.asStateFlow()

    val savedRouters = repository.savedRouters

    private val _showAddUserDialog = MutableStateFlow(false)
    val showAddUserDialog: StateFlow<Boolean> = _showAddUserDialog.asStateFlow()

    private val _editingUser = MutableStateFlow<HotspotUser?>(null)
    val editingUser: StateFlow<HotspotUser?> = _editingUser.asStateFlow()

    private val _selectedUserDetailId = MutableStateFlow<String?>(null)
    val selectedUserDetailId: StateFlow<String?> = _selectedUserDetailId.asStateFlow()

    private val _showRebootConfirmDialog = MutableStateFlow(false)
    val showRebootConfirmDialog: StateFlow<Boolean> = _showRebootConfirmDialog.asStateFlow()

    private val _showApkDownloadDialog = MutableStateFlow(false)
    val showApkDownloadDialog: StateFlow<Boolean> = _showApkDownloadDialog.asStateFlow()

    private val _previewBatch = MutableStateFlow<VoucherBatch?>(null)
    val previewBatch: StateFlow<VoucherBatch?> = _previewBatch.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    fun openApkDownloadDialog() {
        _showApkDownloadDialog.value = true
    }

    fun closeApkDownloadDialog() {
        _showApkDownloadDialog.value = false
    }

    fun emitSnackbarMessage(message: String) {
        viewModelScope.launch {
            _snackbarMessage.emit(message)
        }
    }

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // Derived filtered users
    val filteredUsers: StateFlow<List<HotspotUser>> = combine(
        users,
        searchQuery,
        userFilter,
        selectedProfileFilter
    ) { allUsers, query, filter, profileFilter ->
        allUsers.filter { user ->
            val matchesQuery = query.isBlank() ||
                    user.name.contains(query, ignoreCase = true) ||
                    user.comment.contains(query, ignoreCase = true) ||
                    user.macAddress.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                UserFilter.ALL -> true
                UserFilter.ACTIVE -> !user.disabled && !user.isExpired
                UserFilter.DISABLED -> user.disabled
                UserFilter.EXPIRED -> user.isExpired
            }

            val matchesProfile = profileFilter == null || user.profile == profileFilter

            matchesQuery && matchesFilter && matchesProfile
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectTab(tabIndex: Int) {
        _selectedTab.value = tabIndex
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setUserFilter(filter: UserFilter) {
        _userFilter.value = filter
    }

    fun setProfileFilter(profile: String?) {
        _selectedProfileFilter.value = profile
    }

    fun openAddUserScreen() {
        _showAddUserScreen.value = true
    }

    fun closeAddUserScreen() {
        _showAddUserScreen.value = false
    }

    fun openAddUserDialog() {
        _showAddUserScreen.value = true
    }

    fun closeAddUserDialog() {
        _showAddUserScreen.value = false
        _showAddUserDialog.value = false
    }

    fun openEditUserDialog(user: HotspotUser) {
        _editingUser.value = user
    }

    fun closeEditUserDialog() {
        _editingUser.value = null
    }

    fun openUserDetail(user: HotspotUser) {
        _selectedUserDetailId.value = user.id.ifBlank { user.name }
    }

    fun closeUserDetail() {
        _selectedUserDetailId.value = null
    }

    fun openRouterConnectionScreen() {
        _showRouterConnectionScreen.value = true
    }

    fun closeRouterConnectionScreen() {
        _showRouterConnectionScreen.value = false
    }

    fun openConnectionDialog() {
        _showRouterConnectionScreen.value = true
    }

    fun closeConnectionDialog() {
        _showRouterConnectionScreen.value = false
    }

    fun testRouterConnection(config: RouterConfig) {
        viewModelScope.launch {
            _isTestingConnection.value = true
            _testConnectionResult.value = null
            val res = repository.testConnectionOnly(config)
            _isTestingConnection.value = false
            res.fold(
                onSuccess = { resource ->
                    val info = "تم الاتصال بنجاح! راوتر: ${resource.model} (${resource.version}) - معالج: ${resource.cpuLoad}% - وقت التشغيل: ${resource.uptime}"
                    _testConnectionResult.value = info
                    _snackbarMessage.emit("نجح فحص الاتصال بالراوتر!")
                },
                onFailure = { error ->
                    val msg = error.message ?: "فشل الاتصال بالراوتر"
                    _testConnectionResult.value = "فشل الاتصال: $msg"
                    _snackbarMessage.emit("فشل الاتصال: $msg")
                }
            )
        }
    }

    fun deleteSavedRouter(id: String) {
        viewModelScope.launch {
            repository.deleteSavedRouter(id)
            _snackbarMessage.emit("تم حذف الراوتر المحفوظ")
        }
    }

    fun openRebootConfirmDialog() {
        _showRebootConfirmDialog.value = true
    }

    fun closeRebootConfirmDialog() {
        _showRebootConfirmDialog.value = false
    }

    fun setPreviewBatch(batch: VoucherBatch?) {
        _previewBatch.value = batch
    }

    fun refreshAll() {
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.refreshData()
            _isRefreshing.value = false
            _snackbarMessage.emit("تم تحديث البيانات من الراوتر بنجاح")
        }
    }

    fun connectToRouter(config: RouterConfig, pinLogin: Boolean = true) {
        viewModelScope.launch {
            _showRouterConnectionScreen.value = false
            repository.updateConfigAndConnect(config, pinLogin = pinLogin)
            val savedNote = if (pinLogin) " (تم حفظ وتثبيت الدخول)" else ""
            _snackbarMessage.emit("جاري الاتصال بـ ${config.name}$savedNote...")
        }
    }

    fun reconnectRouter() {
        viewModelScope.launch {
            repository.reconnectPinnedRouter()
            _snackbarMessage.emit("جاري إعادة الاتصال بالراوتر المحفوظ...")
        }
    }

    fun logoutAndUnpinRouter() {
        viewModelScope.launch {
            repository.logoutAndClearPinnedLogin()
            _testConnectionResult.value = null
            _showRouterConnectionScreen.value = true
            _snackbarMessage.emit("تم تسجيل الخروج وإلغاء تثبيت الدخول")
        }
    }

    fun addHotspotUser(
        name: String,
        password: String,
        profile: String,
        limitUptime: String,
        limitBytesTotal: Long,
        comment: String,
        macAddress: String,
        autoBindMac: Boolean = false,
        server: String = "all"
    ) {
        viewModelScope.launch {
            val user = HotspotUser(
                id = "",
                name = name,
                password = password,
                profile = profile,
                limitUptime = limitUptime,
                limitBytesTotal = limitBytesTotal,
                comment = comment,
                macAddress = macAddress,
                autoBindMac = autoBindMac,
                server = server.ifBlank { "all" },
                disabled = false
            )
            val result = repository.addHotspotUser(user)
            result.fold(
                onSuccess = {
                    closeAddUserDialog()
                    val msg = if (autoBindMac && macAddress.isBlank()) {
                        "تم إضافة $name (سيتم الربط تلقائياً عند أول دخول MAC)"
                    } else {
                        "تم إضافة العميل $name بنجاح!"
                    }
                    _snackbarMessage.emit(msg)
                },
                onFailure = {
                    _snackbarMessage.emit("خطأ: ${it.message}")
                }
            )
        }
    }

    fun unbindUserMac(userId: String, userName: String) {
        viewModelScope.launch {
            val result = repository.unbindUserMac(userId)
            result.fold(
                onSuccess = {
                    _snackbarMessage.emit("تم فك ربط الماك لـ $userName — سيتثبت تلقائياً عند أول دخول جديد")
                },
                onFailure = {
                    _snackbarMessage.emit("خطأ: ${it.message}")
                }
            )
        }
    }

    fun updateUser(user: HotspotUser) {
        viewModelScope.launch {
            val result = repository.updateHotspotUser(user)
            result.fold(
                onSuccess = {
                    closeEditUserDialog()
                    _snackbarMessage.emit("تم تعديل بيانات العميل ${user.name}")
                },
                onFailure = {
                    _snackbarMessage.emit("خطأ: ${it.message}")
                }
            )
        }
    }

    fun toggleUserDisabled(userId: String, currentDisabled: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleUserStatus(userId, currentDisabled)
            result.fold(
                onSuccess = {
                    val statusText = if (currentDisabled) "تفعيل" else "تعطيل"
                    _snackbarMessage.emit("تم $statusText العميل بنجاح")
                },
                onFailure = {
                    _snackbarMessage.emit("خطأ: ${it.message}")
                }
            )
        }
    }

    fun deleteUser(userId: String, userName: String) {
        viewModelScope.launch {
            val result = repository.deleteHotspotUser(userId)
            result.fold(
                onSuccess = {
                    _snackbarMessage.emit("تم حذف العميل $userName")
                },
                onFailure = {
                    _snackbarMessage.emit("تعذر الحذف: ${it.message}")
                }
            )
        }
    }

    fun resetUserCounters(userId: String, userName: String) {
        viewModelScope.launch {
            val result = repository.resetUserCounters(userId)
            result.fold(
                onSuccess = {
                    _snackbarMessage.emit("تم تصفير استهلاك العميل $userName")
                },
                onFailure = {
                    _snackbarMessage.emit("تعذر التصفير: ${it.message}")
                }
            )
        }
    }

    fun renewUser(
        user: HotspotUser,
        newProfile: String,
        newLimitBytesTotal: Long,
        newLimitUptime: String,
        resetCounters: Boolean = true,
        enableAccount: Boolean = true
    ) {
        viewModelScope.launch {
            val result = repository.renewHotspotUser(
                user = user,
                newProfile = newProfile,
                newLimitBytesTotal = newLimitBytesTotal,
                newLimitUptime = newLimitUptime,
                resetCounters = resetCounters,
                enableAccount = enableAccount
            )
            result.fold(
                onSuccess = {
                    _snackbarMessage.emit("تم تجديد باقة العميل ${user.name} بنجاح!")
                },
                onFailure = {
                    _snackbarMessage.emit("تعذر التجديد: ${it.message}")
                }
            )
        }
    }

    fun kickActiveSession(sessionId: String, userName: String) {
        viewModelScope.launch {
            val result = repository.kickActiveSession(sessionId)
            result.fold(
                onSuccess = {
                    _snackbarMessage.emit("تم طرد وفصل جلسة المستخدم $userName")
                },
                onFailure = {
                    _snackbarMessage.emit("تعذر الفصل: ${it.message}")
                }
            )
        }
    }

    fun rebootRouter() {
        viewModelScope.launch {
            closeRebootConfirmDialog()
            val result = repository.rebootRouter()
            result.fold(
                onSuccess = {
                    _snackbarMessage.emit("تم إرسال أمر إعادة تشغيل الراوتر (Reboot)")
                },
                onFailure = {
                    _snackbarMessage.emit("فشل إعادة التشغيل: ${it.message}")
                }
            )
        }
    }

    fun generateVouchers(
        count: Int,
        prefix: String,
        profile: String,
        price: Double,
        timeLimit: String,
        dataLimitBytes: Long,
        samePasswordAsCode: Boolean
    ) {
        viewModelScope.launch {
            val batch = repository.generateVoucherBatch(
                count = count,
                prefix = prefix,
                profile = profile,
                price = price,
                timeLimit = timeLimit,
                dataLimitBytes = dataLimitBytes,
                samePasswordAsCode = samePasswordAsCode
            )
            _previewBatch.value = batch
            _snackbarMessage.emit("تم توليد $count كرت بنجاح وإضافتها للهوتسبوت!")
        }
    }
}
