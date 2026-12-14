package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.network.ConnectionStatus
import com.example.ui.dialogs.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.viewmodel.MikroTikViewModel
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MikroTikApp()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MikroTikApp(viewModel: MikroTikViewModel = viewModel()) {
    val selectedTab by viewModel.selectedTab.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val users by viewModel.users.collectAsState()
    val activeSessions by viewModel.activeSessions.collectAsState()
    val profiles by viewModel.profiles.collectAsState()
    val currentConfig by viewModel.currentConfig.collectAsState()

    val showAddUserScreen by viewModel.showAddUserScreen.collectAsState()
    val showRouterConnectionScreen by viewModel.showRouterConnectionScreen.collectAsState()
    val showAddUserDialog by viewModel.showAddUserDialog.collectAsState()
    val editingUser by viewModel.editingUser.collectAsState()
    val selectedUserDetailId by viewModel.selectedUserDetailId.collectAsState()
    val showRebootConfirmDialog by viewModel.showRebootConfirmDialog.collectAsState()
    val showApkDownloadDialog by viewModel.showApkDownloadDialog.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (showAddUserScreen) {
        AddUserScreen(
            viewModel = viewModel,
            onBack = { viewModel.closeAddUserScreen() }
        )
    } else if (selectedUserDetailId != null) {
        UserDetailScreen(
            userId = selectedUserDetailId!!,
            viewModel = viewModel,
            onBack = { viewModel.closeUserDetail() }
        )
    } else if (showRouterConnectionScreen) {
        RouterConnectionScreen(
            viewModel = viewModel,
            onBack = { viewModel.closeRouterConnectionScreen() }
        )
    } else {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = DarkNavyBackground,
            snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(NeonCyan.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Router,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "مدير مايكروتك",
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "MikroTik Hotspot Manager",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                },
                actions = {
                    // Status chip
                    val statusDotColor = when (connectionStatus) {
                        is ConnectionStatus.Connected -> TechGreen
                        is ConnectionStatus.Connecting -> WarningAmber
                        else -> DangerRed
                    }
                    val statusTitle = when (connectionStatus) {
                        is ConnectionStatus.Connected -> "متصل"
                        is ConnectionStatus.Connecting -> "اتصال..."
                        else -> "غير متصل"
                    }

                    Surface(
                        color = DarkNavyCardAlt,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .clickable { viewModel.openRouterConnectionScreen() }
                            .padding(end = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusDotColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusTitle,
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.openApkDownloadDialog() },
                        modifier = Modifier.testTag("top_bar_apk_download_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "تحميل ملف التطبيق APK",
                            tint = NeonCyan
                        )
                    }

                    IconButton(
                        onClick = { viewModel.refreshAll() },
                        modifier = Modifier.testTag("top_bar_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "تحديث",
                            tint = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkNavyBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = DarkNavySurface,
                contentColor = NeonCyan,
                tonalElevation = 8.dp,
                modifier = Modifier.testTag("bottom_nav_bar")
            ) {
                // Tab 0: Dashboard
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Default.Dashboard else Icons.Outlined.Dashboard,
                            contentDescription = "الرئيسية"
                        )
                    },
                    label = { Text("الرئيسية", fontSize = 11.sp, fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DarkNavyBackground,
                        indicatorColor = NeonCyan,
                        selectedTextColor = NeonCyan,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    ),
                    modifier = Modifier.testTag("nav_tab_dashboard")
                )

                // Tab 1: Users
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (users.isNotEmpty()) {
                                    Badge(
                                        containerColor = ElectricBlue,
                                        contentColor = TextPrimary
                                    ) {
                                        Text("${users.size}")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selectedTab == 1) Icons.Default.People else Icons.Outlined.People,
                                contentDescription = "العملاء"
                            )
                        }
                    },
                    label = { Text("العملاء", fontSize = 11.sp, fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DarkNavyBackground,
                        indicatorColor = NeonCyan,
                        selectedTextColor = NeonCyan,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    ),
                    modifier = Modifier.testTag("nav_tab_users")
                )

                // Tab 2: Active Sessions
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { viewModel.selectTab(2) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (activeSessions.isNotEmpty()) {
                                    Badge(
                                        containerColor = TechGreen,
                                        contentColor = DarkNavyBackground
                                    ) {
                                        Text("${activeSessions.size}")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selectedTab == 2) Icons.Default.WifiTethering else Icons.Outlined.WifiTethering,
                                contentDescription = "النشطون"
                            )
                        }
                    },
                    label = { Text("النشطون", fontSize = 11.sp, fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DarkNavyBackground,
                        indicatorColor = NeonCyan,
                        selectedTextColor = NeonCyan,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    ),
                    modifier = Modifier.testTag("nav_tab_active")
                )

                // Tab 3: Vouchers
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { viewModel.selectTab(3) },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 3) Icons.Default.ConfirmationNumber else Icons.Outlined.ConfirmationNumber,
                            contentDescription = "الكروت"
                        )
                    },
                    label = { Text("الكروت", fontSize = 11.sp, fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DarkNavyBackground,
                        indicatorColor = NeonCyan,
                        selectedTextColor = NeonCyan,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    ),
                    modifier = Modifier.testTag("nav_tab_vouchers")
                )

                // Tab 4: Router Control
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { viewModel.selectTab(4) },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 4) Icons.Default.Tune else Icons.Outlined.Tune,
                            contentDescription = "الراوتر"
                        )
                    },
                    label = { Text("الراوتر", fontSize = 11.sp, fontWeight = if (selectedTab == 4) FontWeight.Bold else FontWeight.Normal) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = DarkNavyBackground,
                        indicatorColor = NeonCyan,
                        selectedTextColor = NeonCyan,
                        unselectedIconColor = TextMuted,
                        unselectedTextColor = TextMuted
                    ),
                    modifier = Modifier.testTag("nav_tab_router")
                )
            }
        }
    ) { innerPadding ->
        Crossfade(
            targetState = selectedTab,
            modifier = Modifier.padding(innerPadding),
            label = "tab_navigation"
        ) { tab ->
            when (tab) {
                0 -> DashboardScreen(viewModel = viewModel)
                1 -> HotspotUsersScreen(viewModel = viewModel)
                2 -> ActiveSessionsScreen(viewModel = viewModel)
                3 -> VoucherGeneratorScreen(viewModel = viewModel)
                4 -> RouterControlScreen(viewModel = viewModel)
            }
        }
    }
    }

    // Dialogs
    if (showAddUserDialog) {
        AddUserDialog(
            profiles = profiles,
            onDismiss = { viewModel.closeAddUserDialog() },
            onAdd = { name, pass, prof, timeLim, bytesLim, comm, mac, autoBind ->
                viewModel.addHotspotUser(name, pass, prof, timeLim, bytesLim, comm, mac, autoBindMac = autoBind)
            }
        )
    }

    if (editingUser != null) {
        EditUserDialog(
            user = editingUser!!,
            profiles = profiles,
            onDismiss = { viewModel.closeEditUserDialog() },
            onSave = { updatedUser ->
                viewModel.updateUser(updatedUser)
            }
        )
    }

    if (showRebootConfirmDialog) {
        RebootConfirmDialog(
            onDismiss = { viewModel.closeRebootConfirmDialog() },
            onConfirm = { viewModel.rebootRouter() }
        )
    }

    if (showApkDownloadDialog) {
        ApkDownloadDialog(
            onDismiss = { viewModel.closeApkDownloadDialog() },
            onShowMessage = { msg -> viewModel.emitSnackbarMessage(msg) }
        )
    }
}
