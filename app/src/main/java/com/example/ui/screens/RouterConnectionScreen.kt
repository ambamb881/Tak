package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RouterEntity
import com.example.model.RouterConfig
import com.example.network.ConnectionStatus
import com.example.ui.theme.*
import com.example.viewmodel.MikroTikViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouterConnectionScreen(
    viewModel: MikroTikViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Intercept hardware back button
    BackHandler {
        onBack()
    }

    val context = LocalContext.current
    val currentConfig by viewModel.currentConfig.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val hasSavedLogin by viewModel.hasSavedLogin.collectAsState()
    val savedRouters by viewModel.savedRouters.collectAsState(initial = emptyList())
    val isTesting by viewModel.isTestingConnection.collectAsState()
    val testResult by viewModel.testConnectionResult.collectAsState()

    // Form inputs initialized from currentConfig
    var routerName by remember(currentConfig) { mutableStateOf(currentConfig.name) }
    var host by remember(currentConfig) { mutableStateOf(currentConfig.host) }
    var selectedVersion by remember(currentConfig) { mutableStateOf(currentConfig.version.ifBlank { "v5.21" }) }
    var connectionType by remember(currentConfig) {
        mutableStateOf(if (selectedVersion.startsWith("v7")) "REST" else "API")
    }
    var portText by remember(currentConfig) {
        mutableStateOf(currentConfig.port.toString().ifBlank { if (connectionType == "API") "8728" else "80" })
    }
    var username by remember(currentConfig) { mutableStateOf(currentConfig.username) }
    var password by remember(currentConfig) { mutableStateOf(currentConfig.password) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var useSsl by remember(currentConfig) { mutableStateOf(currentConfig.useSsl) }
    var pinLogin by remember { mutableStateOf(true) }

    var copyNotification by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkNavyBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "الاتصال بمايكروتك (API)",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "إدخال بيانات الاعتماد والاتصال بالراوتر",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("back_from_connection_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    if (hasSavedLogin) {
                        Surface(
                            color = DangerRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .clickable { viewModel.logoutAndUnpinRouter() }
                                .padding(end = 12.dp)
                                .testTag("logout_unpin_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Logout,
                                    contentDescription = "تسجيل الخروج",
                                    tint = DangerRed,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "إلغاء التثبيت",
                                    color = DangerRed,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkNavyBackground
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 40.dp)
        ) {
            // 1. Connection Status Card
            item {
                ConnectionStatusBanner(
                    status = connectionStatus,
                    currentConfig = currentConfig,
                    hasSavedLogin = hasSavedLogin,
                    onRetryConnect = { viewModel.reconnectRouter() }
                )
            }

            // 2. Test Result Banner (if tested)
            if (testResult != null) {
                item {
                    val isSuccess = testResult!!.startsWith("تم الاتصال")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (isSuccess) TechGreen else DangerRed,
                                RoundedCornerShape(14.dp)
                            ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSuccess) TechGreen.copy(alpha = 0.12f) else DangerRed.copy(alpha = 0.12f)
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.Error,
                                contentDescription = null,
                                tint = if (isSuccess) TechGreen else DangerRed,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = testResult!!,
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Router Credentials Form Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp)),
                    colors = CardDefaults.cardColors(containerColor = DarkNavySurface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VpnKey,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "بيانات اعتماد الراوتر (Credentials)",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "أدخل عنوان الـ IP والمنفذ وبيانات الدخول للاتصال المباشر",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // RouterOS Version Selector Chips
                        Text(
                            text = "إصدار نظام التشغيل (RouterOS Version):",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                Triple("v5.21 (API 8728)", "v5.21", "API"),
                                Triple("v6.x (API 8728)", "v6.x", "API"),
                                Triple("v7.x (REST 80)", "v7.x", "REST")
                            ).forEach { (label, ver, type) ->
                                val isSelected = selectedVersion == ver
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedVersion = ver
                                        connectionType = type
                                        portText = if (type == "API") (if (useSsl) "8729" else "8728") else "80"
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NeonCyan.copy(alpha = 0.25f),
                                        selectedLabelColor = NeonCyan,
                                        containerColor = DarkNavyCard
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("router_version_${ver}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // IP Address Field
                        Text(
                            text = "عنوان الآي بي للراوتر (Router IP / DDNS):",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = host,
                            onValueChange = { host = it },
                            placeholder = { Text("مثال: 192.168.88.1 أو host.ddns.net") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Router,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = BorderSubtle,
                                focusedContainerColor = DarkNavyCard,
                                unfocusedContainerColor = DarkNavyCard
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("router_ip_input")
                        )

                        // Quick IP chips
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = "اقتراحات سريعة:",
                                color = TextMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            listOf("192.168.88.1", "10.0.0.1", "192.168.1.1", "172.16.0.1").forEach { ipPreset ->
                                Surface(
                                    color = if (host == ipPreset) NeonCyan.copy(alpha = 0.2f) else DarkNavyCardAlt,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.clickable { host = ipPreset }
                                ) {
                                    Text(
                                        text = ipPreset,
                                        color = if (host == ipPreset) NeonCyan else TextSecondary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Port and Username Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Port field
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "المنفذ (Port):",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = portText,
                                    onValueChange = { portText = it },
                                    placeholder = { Text(if (connectionType == "API") "8728" else "80") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = BorderSubtle,
                                        focusedContainerColor = DarkNavyCard,
                                        unfocusedContainerColor = DarkNavyCard
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("router_port_input")
                                )
                            }

                            // Username field
                            Column(modifier = Modifier.weight(1.3f)) {
                                Text(
                                    text = "اسم المستخدم:",
                                    color = TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = username,
                                    onValueChange = { username = it },
                                    placeholder = { Text("admin") },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = RubyAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = NeonCyan,
                                        unfocusedBorderColor = BorderSubtle,
                                        focusedContainerColor = DarkNavyCard,
                                        unfocusedContainerColor = DarkNavyCard
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("router_username_input")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Password Field
                        Text(
                            text = "كلمة المرور (Password):",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = { Text("اتركها فارغة إن لم تكن هناك كلمة مرور") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = RubyAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                    Icon(
                                        imageVector = if (isPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (isPasswordVisible) "إخفاء" else "إظهار",
                                        tint = TextMuted
                                    )
                                }
                            },
                            visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = BorderSubtle,
                                focusedContainerColor = DarkNavyCard,
                                unfocusedContainerColor = DarkNavyCard
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("router_password_input")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Router Name (friendly label)
                        Text(
                            text = "اسم الراوتر / تسمية مخصصة (اختياري):",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = routerName,
                            onValueChange = { routerName = it },
                            placeholder = { Text("مثال: راوتر الشبكة الرئيسية") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Label,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = BorderSubtle,
                                focusedContainerColor = DarkNavyCard,
                                unfocusedContainerColor = DarkNavyCard
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("router_name_input")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // SSL Toggle Row
                        Surface(
                            color = DarkNavyCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = if (useSsl) TechGreen else TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "الاتصال المشفر SSL",
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (useSsl) "منفذ 8729 عبر شهادة SSL" else "اتصال غير مشفر (المنفذ الافتراضي 8728)",
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Switch(
                                    checked = useSsl,
                                    onCheckedChange = {
                                        useSsl = it
                                        if (it && connectionType == "API") portText = "8729"
                                        else if (!it && connectionType == "API") portText = "8728"
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = NeonCyan
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Save & Pin Login Toggle Row
                        Surface(
                            color = DarkNavyCard,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (pinLogin) TechGreen.copy(alpha = 0.4f) else BorderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PushPin,
                                        contentDescription = null,
                                        tint = if (pinLogin) TechGreen else TextMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "حفظ وتثبيت عملية الدخول",
                                            color = TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (pinLogin) "سيتم حفظ البيانات والاتصال تلقائياً عند فتح التطبيق" else "اتصال لمرة واحدة فقط بدون حفظ",
                                            color = TextMuted,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                                Switch(
                                    checked = pinLogin,
                                    onCheckedChange = { pinLogin = it },
                                    modifier = Modifier.testTag("pin_login_switch"),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = TechGreen
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Primary Action: Connect via API & Pin Login
                        val targetConfig = remember(routerName, host, portText, username, password, selectedVersion, connectionType, useSsl) {
                            val cleanHost = host.trim().ifBlank { "192.168.88.1" }
                            val parsedPort = portText.toIntOrNull() ?: if (connectionType == "API") 8728 else 80
                            RouterConfig(
                                id = "router_${cleanHost}_${parsedPort}",
                                name = routerName.trim().ifBlank { "راوتر مايكروتك ($cleanHost)" },
                                host = cleanHost,
                                port = parsedPort,
                                username = username.trim().ifBlank { "admin" },
                                password = password,
                                useSsl = useSsl,
                                version = selectedVersion,
                                connectionType = connectionType
                            )
                        }

                        Button(
                            onClick = {
                                viewModel.connectToRouter(targetConfig, pinLogin = pinLogin)
                                onBack()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("submit_connect_router_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sensors,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (pinLogin) "تسجيل الدخول وتثبيت الاتصال (${targetConfig.port})" else "اتصال مباشر (منفذ ${targetConfig.port})",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Secondary Action: Test Connection Only
                        OutlinedButton(
                            onClick = {
                                viewModel.testRouterConnection(targetConfig)
                            },
                            enabled = !isTesting,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = NeonCyan
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("test_connection_button")
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = NeonCyan,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جاري فحص الاتصال بالراوتر...", fontSize = 13.sp)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "فحص واختبار الاتصال (Test Connection)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // 4. MikroTik Terminal Commands Guide Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonCyan.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
                    colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Terminal,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "أوامر تفعيل الـ API في مايكروتك Terminal",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "إذا واجهت مشكلة في الاتصال، افتح WinBox أو WebFig ونفّذ الأوامر التالية في Terminal لتفعيل خدمة API:",
                            color = TextSecondary,
                            fontSize = 12.sp,
                            lineHeight = 18.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Terminal Code Box
                        Surface(
                            color = Color(0xFF070406),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "/ip service enable api\n/ip service set api port=8728",
                                    color = NeonCyanLight,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Copy Button
                        FilledTonalButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("MikroTik Commands", "/ip service enable api\n/ip service set api port=8728")
                                clipboard.setPrimaryClip(clip)
                                copyNotification = true
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = NeonCyan.copy(alpha = 0.15f),
                                contentColor = NeonCyan
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("copy_terminal_commands_button")
                        ) {
                            Icon(
                                imageVector = if (copyNotification) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (copyNotification) "تم نسخ أوامر التيرمينال!" else "نسخ أوامر التيرمينال للحافظة",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 5. Saved Routers (Room Database History)
            if (savedRouters.isNotEmpty()) {
                item {
                    Text(
                        text = "الراوترات المحفوظة سابقاً (${savedRouters.size}):",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                items(savedRouters) { saved ->
                    SavedRouterCard(
                        router = saved,
                        isActive = currentConfig.host == saved.host && currentConfig.port == saved.port && hasSavedLogin,
                        onSelect = {
                            val cfg = RouterConfig(
                                id = saved.id,
                                name = saved.name,
                                host = saved.host,
                                port = saved.port,
                                username = saved.username,
                                password = saved.passwordEncrypted,
                                useSsl = saved.useSsl,
                                version = saved.version,
                                connectionType = saved.connectionType
                            )
                            viewModel.connectToRouter(cfg, pinLogin = true)
                            onBack()
                        },
                        onDelete = {
                            viewModel.deleteSavedRouter(saved.id)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectionStatusBanner(
    status: ConnectionStatus,
    currentConfig: RouterConfig,
    hasSavedLogin: Boolean,
    onRetryConnect: () -> Unit
) {
    val (statusColor, statusTitle, statusDesc) = when (status) {
        is ConnectionStatus.Connected -> Triple(
            TechGreen,
            "متصل بنجاح: ${status.model}",
            "الراوتر: ${status.ip} (${currentConfig.version} - منفذ ${currentConfig.port})${if (hasSavedLogin) " • الدخول مثبت" else ""}"
        )
        is ConnectionStatus.Connecting -> Triple(
            WarningAmber,
            "جاري محاولة الاتصال...",
            "جاري فحص الاتصال بالمايكروتك على ${currentConfig.host}:${currentConfig.port}"
        )
        is ConnectionStatus.Error -> Triple(
            DangerRed,
            "فشل الاتصال بالراوتر",
            status.message
        )
        is ConnectionStatus.Disconnected -> Triple(
            TextMuted,
            "بانتظار تسجيل الدخول للراوتر",
            "أدخل عنوان الآي بي واسم المستخدم وكلمة المرور لتثبيت الدخول الدائم"
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, statusColor.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                if (status is ConnectionStatus.Connecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = statusColor,
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Icon(
                        imageVector = when (status) {
                            is ConnectionStatus.Connected -> Icons.Default.CheckCircle
                            is ConnectionStatus.Error -> Icons.Default.Error
                            else -> Icons.Default.Router
                        },
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusTitle,
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = statusDesc,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }

            if (hasSavedLogin && status is ConnectionStatus.Error) {
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onRetryConnect,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = NeonCyan.copy(alpha = 0.18f),
                        contentColor = NeonCyan
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("إعادة", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SavedRouterCard(
    router: RouterEntity,
    isActive: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isActive) NeonCyan else BorderSubtle,
                RoundedCornerShape(14.dp)
            ),
        colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (isActive) TechGreen.copy(alpha = 0.2f) else DarkNavyCardAlt),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Router,
                        contentDescription = null,
                        tint = if (isActive) TechGreen else TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = router.name,
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (isActive) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = TechGreen.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "النشط حالياً",
                                    color = TechGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${router.host}:${router.port} (المستخدم: ${router.username})",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isActive) {
                    IconButton(
                        onClick = onSelect,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Login,
                            contentDescription = "اتصال",
                            tint = NeonCyan
                        )
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "حذف",
                        tint = DangerRed.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
