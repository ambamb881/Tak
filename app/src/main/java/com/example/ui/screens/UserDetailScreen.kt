package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.HotspotProfile
import com.example.model.HotspotUser
import com.example.ui.theme.*
import com.example.ui.utils.ApkDownloadHelper
import com.example.ui.utils.Formatters
import com.example.viewmodel.MikroTikViewModel
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserDetailScreen(
    userId: String,
    viewModel: MikroTikViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val users by viewModel.users.collectAsState()
    val activeSessions by viewModel.activeSessions.collectAsState()
    val profiles by viewModel.profiles.collectAsState()

    val user = users.find { it.id == userId || it.name == userId }

    LaunchedEffect(user) {
        if (user == null) {
            onBack()
        }
    }
    if (user == null) return

    val activeSession = activeSessions.firstOrNull {
        it.user.equals(user.name, ignoreCase = true)
    }

    var showRenewDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    // Editable state synchronized when user record updates
    var password by remember(user.id, user.password) { mutableStateOf(user.password) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var selectedProfile by remember(user.id, user.profile) { mutableStateOf(user.profile) }
    var profileExpanded by remember { mutableStateOf(false) }

    val initialQuotaPair = remember(user.id, user.limitBytesTotal) {
        bytesToReadablePair(user.limitBytesTotal)
    }
    var isUnlimitedData by remember(user.id, user.limitBytesTotal) {
        mutableStateOf(user.limitBytesTotal <= 0L)
    }
    var quotaValueText by remember(user.id, user.limitBytesTotal) {
        mutableStateOf(initialQuotaPair.first)
    }
    var quotaUnit by remember(user.id, user.limitBytesTotal) {
        mutableStateOf(initialQuotaPair.second)
    }
    var timeLimit by remember(user.id, user.limitUptime) {
        mutableStateOf(user.limitUptime)
    }
    var autoBindMac by remember(user.id, user.autoBindMac) {
        mutableStateOf(user.autoBindMac)
    }
    var macAddress by remember(user.id, user.macAddress) {
        mutableStateOf(user.macAddress)
    }
    var comment by remember(user.id, user.comment) {
        mutableStateOf(user.displayComment)
    }
    var disabled by remember(user.id, user.disabled) {
        mutableStateOf(user.disabled)
    }

    val editedDataBytes: Long = if (isUnlimitedData) {
        0L
    } else {
        parseQuotaToBytes(quotaValueText, quotaUnit)
    }

    val statusColor = when {
        user.disabled -> DangerRed
        user.isExpired -> WarningAmber
        else -> TechGreen
    }
    val statusText = when {
        user.disabled -> "معطل"
        user.isExpired -> "منتهي الباقة"
        else -> "نشط"
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkNavyBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = user.name,
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = statusColor.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = statusText,
                                    color = statusColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = "ملف حساب العميل • ${user.profile}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("user_detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "الرجوع",
                            tint = NeonCyan
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refreshAll() },
                        modifier = Modifier.testTag("user_detail_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "تحديث البيانات",
                            tint = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("user_detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف العميل",
                            tint = DangerRed
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkNavyBackground)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. LIVE USAGE & REMAINING BALANCE CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DataUsage,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "استهلاك الباقة والرصيد المتبقي",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "إحصائيات الاستهلاك المباشر من المايكروتك",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        if (user.limitBytesTotal > 0L) {
                            val pct = ((user.bytesTotal.toDouble() / user.limitBytesTotal.toDouble()) * 100.0)
                                .coerceIn(0.0, 100.0)
                                .roundToInt()
                            Surface(
                                color = if (pct >= 90) DangerRed.copy(alpha = 0.2f) else TechGreen.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "$pct% مستهلك",
                                    color = if (pct >= 90) DangerRed else TechGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val usageFraction = if (user.limitBytesTotal > 0L) {
                        (user.bytesTotal.toFloat() / user.limitBytesTotal.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    if (user.limitBytesTotal > 0L) {
                        LinearProgressIndicator(
                            progress = { usageFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (usageFraction >= 0.9f) DangerRed else NeonCyan,
                            trackColor = DarkNavyCardAlt
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // 3 Usage Stat Boxes
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UsageStatBox(
                            label = "المستهلك الكلي",
                            value = Formatters.formatBytes(user.bytesTotal),
                            accent = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        UsageStatBox(
                            label = "الحد المسموح",
                            value = if (user.limitBytesTotal > 0L) Formatters.formatBytes(user.limitBytesTotal) else "غير محدود",
                            accent = ElectricBlue,
                            modifier = Modifier.weight(1f)
                        )
                        val remainingBytes = (user.limitBytesTotal - user.bytesTotal).coerceAtLeast(0L)
                        UsageStatBox(
                            label = "المتبقي",
                            value = if (user.limitBytesTotal > 0L) Formatters.formatBytes(remainingBytes) else "مفتوح",
                            accent = if (user.limitBytesTotal > 0L && remainingBytes == 0L) DangerRed else TechGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Download / Upload / Time breakdown
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkNavyCardAlt)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("تنزيل ↓ (In)", color = TextMuted, fontSize = 10.sp)
                            Text(Formatters.formatBytes(user.bytesIn), color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column {
                            Text("رفع ↑ (Out)", color = TextMuted, fontSize = 10.sp)
                            Text(Formatters.formatBytes(user.bytesOut), color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("الوقت المستهلك / الحد", color = TextMuted, fontSize = 10.sp)
                            Text(
                                text = "${user.uptime} / ${user.limitUptime.ifBlank { "مفتوح" }}",
                                color = WarningAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Active session live box if user is online right now
                    if (activeSession != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            color = TechGreen.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, TechGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(TechGreen)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "متصل الآن بالشبكة",
                                            color = TechGreen,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "IP: ${activeSession.address} • MAC: ${activeSession.macAddress}",
                                        color = TextSecondary,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    if (activeSession.sessionTimeLeft.isNotBlank()) {
                                        Text(
                                            text = "الوقت المتبقي للجلسة: ${activeSession.sessionTimeLeft}",
                                            color = TextMuted,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { viewModel.kickActiveSession(activeSession.id, user.name) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("فصل", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 2. QUICK MANAGEMENT ACTIONS (تصفير / تجديد / فك الماك / تعطيل)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonCyan.copy(alpha = 0.4f), RoundedCornerShape(18.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "إجراءات الحساب السريعة",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showRenewDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = TechGreen, contentColor = Color.Black),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("user_detail_renew_button")
                        ) {
                            Icon(imageVector = Icons.Default.Autorenew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تجديد الباقة", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { viewModel.resetUserCounters(user.id, user.name) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlue.copy(alpha = 0.2f),
                                contentColor = ElectricBlue
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("user_detail_reset_button")
                        ) {
                            Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تصفير العداد", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.toggleUserDisabled(user.id, user.disabled) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (user.disabled) TechGreen else WarningAmber
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("user_detail_toggle_status_button")
                        ) {
                            Icon(
                                imageVector = if (user.disabled) Icons.Default.CheckCircle else Icons.Default.Block,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (user.disabled) "تفعيل الحساب" else "تعطيل الحساب",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        OutlinedButton(
                            onClick = { viewModel.unbindUserMac(user.id, user.name) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("user_detail_unbind_mac_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhonelinkErase,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("فك ربط الماك", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 3. FULL EDIT ACCOUNT CARD (تعديل بيانات العميل الكاملة)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderSubtle, RoundedCornerShape(18.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "تعديل بيانات وحصة العميل",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    // Password Field with copy & visibility
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور (Password)") },
                        singleLine = true,
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = ElectricBlue)
                        },
                        trailingIcon = {
                            Row {
                                IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                    Icon(
                                        imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "إظهار كلمة المرور",
                                        tint = TextSecondary
                                    )
                                }
                                IconButton(onClick = {
                                    ApkDownloadHelper.copyToClipboard(context, "User Credentials", "${user.name} / $password")
                                    viewModel.emitSnackbarMessage("تم نسخ اسم المستخدم وكلمة المرور")
                                }) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "نسخ",
                                        tint = NeonCyan
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkNavyCardAlt,
                            unfocusedContainerColor = DarkNavyCardAlt,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    // Profile Dropdown
                    ExposedDropdownMenuBox(
                        expanded = profileExpanded,
                        onExpandedChange = { profileExpanded = !profileExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedProfile,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("بروفايل السرعة (Profile)") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Speed, contentDescription = null, tint = TechPurple)
                            },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = profileExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DarkNavyCardAlt,
                                unfocusedContainerColor = DarkNavyCardAlt,
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = BorderSubtle,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = profileExpanded,
                            onDismissRequest = { profileExpanded = false },
                            modifier = Modifier.background(DarkNavySurface)
                        ) {
                            profiles.forEach { prof ->
                                DropdownMenuItem(
                                    text = { Text("${prof.name} (${prof.rateLimit})", color = TextPrimary) },
                                    onClick = {
                                        selectedProfile = prof.name
                                        profileExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Manual Data Limit Editor (GB / MB / Unlimited)
                    Text(
                        text = "تعديل حد البيانات (جيجا / ميجا):",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = if (isUnlimitedData) "" else quotaValueText,
                            onValueChange = { raw ->
                                val normalized = normalizeDigits(raw)
                                if (normalized != null) {
                                    isUnlimitedData = false
                                    quotaValueText = normalized
                                }
                            },
                            label = { Text("الكمية") },
                            placeholder = { Text(if (isUnlimitedData) "مفتوح" else "2.5") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("user_detail_quota_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = DarkNavyCardAlt,
                                unfocusedContainerColor = DarkNavyCardAlt,
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = BorderSubtle,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            )
                        )
                        FilterChip(
                            selected = !isUnlimitedData && quotaUnit == "GB",
                            onClick = { isUnlimitedData = false; quotaUnit = "GB" },
                            label = { Text("GB", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = !isUnlimitedData && quotaUnit == "MB",
                            onClick = { isUnlimitedData = false; quotaUnit = "MB" },
                            label = { Text("MB", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                        )
                        FilterChip(
                            selected = isUnlimitedData,
                            onClick = { isUnlimitedData = !isUnlimitedData },
                            label = { Text("مفتوح", fontSize = 11.sp) }
                        )
                    }

                    // Time limit editor
                    OutlinedTextField(
                        value = timeLimit,
                        onValueChange = { timeLimit = it },
                        label = { Text("الحد الزمني (limit-uptime)") },
                        placeholder = { Text("مثال: 1d 00:00:00 أو اتركه فارغاً لمفتوح") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.AccessTime, contentDescription = null, tint = WarningAmber)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkNavyCardAlt,
                            unfocusedContainerColor = DarkNavyCardAlt,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    // MAC & Auto-bind toggle
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(DarkNavyCardAlt)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "الربط التلقائي بأول ماك (Auto-Bind MAC)",
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (macAddress.isNotBlank()) "الماك الحالي: $macAddress" else "سيُربط بأول جهاز يدخل",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = autoBindMac,
                            onCheckedChange = { enabled ->
                                autoBindMac = enabled
                                if (enabled) macAddress = ""
                            }
                        )
                    }

                    OutlinedTextField(
                        value = macAddress,
                        onValueChange = { macAddress = it },
                        label = { Text("عنوان الماك (MAC Address)") },
                        placeholder = { Text("اتركه فارغاً للربط التلقائي") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Fingerprint, contentDescription = null, tint = NeonCyan)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkNavyCardAlt,
                            unfocusedContainerColor = DarkNavyCardAlt,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    // Notes / Comment
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("ملاحظات العميل") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Notes, contentDescription = null, tint = TextSecondary)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkNavyCardAlt,
                            unfocusedContainerColor = DarkNavyCardAlt,
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = BorderSubtle,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("حالة الحساب (مفعل / معطل)", color = TextPrimary, fontSize = 13.sp)
                        Switch(
                            checked = !disabled,
                            onCheckedChange = { disabled = !it }
                        )
                    }

                    Button(
                        onClick = {
                            val cleanCmt = comment.replace("[AUTO-MAC]", "").trim()
                            val finalCmt = if (autoBindMac) {
                                if (cleanCmt.isBlank()) "[AUTO-MAC]" else "$cleanCmt [AUTO-MAC]"
                            } else cleanCmt

                            val updated = user.copy(
                                password = password.trim(),
                                profile = selectedProfile,
                                limitBytesTotal = editedDataBytes,
                                limitUptime = timeLimit.trim(),
                                macAddress = macAddress.trim(),
                                autoBindMac = autoBindMac,
                                comment = finalCmt,
                                disabled = disabled
                            )
                            viewModel.updateUser(updated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DarkNavyBackground),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("user_detail_save_button")
                    ) {
                        Icon(imageVector = Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("حفظ التعديلات على الراوتر", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // RENEW SUBSCRIPTION DIALOG
    if (showRenewDialog) {
        RenewSubscriptionDialog(
            user = user,
            profiles = profiles,
            onDismiss = { showRenewDialog = false },
            onConfirmRenew = { newProfile, finalLimitBytes, finalUptime, resetCounters ->
                showRenewDialog = false
                viewModel.renewUser(
                    user = user,
                    newProfile = newProfile,
                    newLimitBytesTotal = finalLimitBytes,
                    newLimitUptime = finalUptime,
                    resetCounters = resetCounters,
                    enableAccount = true
                )
            }
        )
    }

    // DELETE CONFIRMATION DIALOG
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text("حذف العميل ${user.name}", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "هل أنت متأكد من حذف هذا الحساب نهائياً من راوتر المايكروتك؟",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteUser(user.id, user.name)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White)
                ) {
                    Text("حذف نهائي")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            },
            containerColor = DarkNavySurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RenewSubscriptionDialog(
    user: HotspotUser,
    profiles: List<HotspotProfile>,
    onDismiss: () -> Unit,
    onConfirmRenew: (newProfile: String, newLimitBytes: Long, newUptime: String, resetCounters: Boolean) -> Unit
) {
    var renewMode by remember { mutableIntStateOf(0) } // 0 = Full Renew & Reset, 1 = Add Extra Quota (Top-up)
    var selectedProfile by remember { mutableStateOf(user.profile) }
    var profileExpanded by remember { mutableStateOf(false) }

    val defaultPair = remember(user.limitBytesTotal) {
        if (user.limitBytesTotal > 0L) bytesToReadablePair(user.limitBytesTotal) else "5" to "GB"
    }
    var quotaText by remember { mutableStateOf(defaultPair.first) }
    var quotaUnit by remember { mutableStateOf(defaultPair.second) }
    var isUnlimited by remember { mutableStateOf(false) }
    var timeLimit by remember { mutableStateOf(user.limitUptime.ifBlank { "30d 00:00:00" }) }

    val enteredBytes = if (isUnlimited) 0L else parseQuotaToBytes(quotaText, quotaUnit)
    val resultingLimitBytes = if (renewMode == 0) {
        enteredBytes
    } else {
        if (isUnlimited) 0L else (user.limitBytesTotal.coerceAtLeast(0L) + enteredBytes)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .border(1.dp, TechGreen.copy(alpha = 0.5f), RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = DarkNavySurface),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(imageVector = Icons.Default.Autorenew, contentDescription = null, tint = TechGreen)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "تجديد اشتراك: ${user.name}",
                            color = TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تصفير الاستهلاك أو إضافة جيجات جديدة",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }

                // Mode toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = renewMode == 0,
                        onClick = { renewMode = 0 },
                        label = { Text("تجديد + تصفير العداد", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = renewMode == 1,
                        onClick = { renewMode = 1; isUnlimited = false },
                        label = { Text("إضافة جيجات للرصيد (+)", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Profile dropdown
                ExposedDropdownMenuBox(
                    expanded = profileExpanded,
                    onExpandedChange = { profileExpanded = !profileExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedProfile,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("البروفايل (السرعة)") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = profileExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = profileExpanded,
                        onDismissRequest = { profileExpanded = false },
                        modifier = Modifier.background(DarkNavySurface)
                    ) {
                        profiles.forEach { prof ->
                            DropdownMenuItem(
                                text = { Text("${prof.name} (${prof.rateLimit})", color = TextPrimary) },
                                onClick = {
                                    selectedProfile = prof.name
                                    profileExpanded = false
                                }
                            )
                        }
                    }
                }

                // Manual GB/MB input
                Text(
                    text = if (renewMode == 0) "سعة الباقة الجديدة:" else "كمية البيانات المراد إضافتها:",
                    color = TextSecondary,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = if (isUnlimited) "" else quotaText,
                        onValueChange = { raw ->
                            val norm = normalizeDigits(raw)
                            if (norm != null) {
                                isUnlimited = false
                                quotaText = norm
                            }
                        },
                        label = { Text("الكمية") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    FilterChip(
                        selected = !isUnlimited && quotaUnit == "GB",
                        onClick = { isUnlimited = false; quotaUnit = "GB" },
                        label = { Text("GB", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = !isUnlimited && quotaUnit == "MB",
                        onClick = { isUnlimited = false; quotaUnit = "MB" },
                        label = { Text("MB", fontSize = 11.sp) }
                    )
                    if (renewMode == 0) {
                        FilterChip(
                            selected = isUnlimited,
                            onClick = { isUnlimited = !isUnlimited },
                            label = { Text("مفتوح", fontSize = 11.sp) }
                        )
                    }
                }

                // Quick time limit chips
                Text(text = "المدة الزمنية:", color = TextSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "يوم" to "1d 00:00:00",
                        "أسبوع" to "7d 00:00:00",
                        "شهر" to "30d 00:00:00",
                        "بدون حد" to ""
                    ).forEach { (lbl, valStr) ->
                        FilterChip(
                            selected = timeLimit == valStr,
                            onClick = { timeLimit = valStr },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }

                Surface(
                    color = DarkNavyCardAlt,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (renewMode == 0) {
                            "سيتم تصفير العداد وتعيين الحد الجديد: ${if (isUnlimited) "غير محدود" else Formatters.formatBytes(resultingLimitBytes)}"
                        } else {
                            "الحد الجديد الإجمالي سيكون: ${Formatters.formatBytes(resultingLimitBytes)} (بدون تصفير المستهلك)"
                        },
                        color = TechGreen,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onConfirmRenew(
                                selectedProfile,
                                resultingLimitBytes,
                                timeLimit.trim(),
                                renewMode == 0
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TechGreen, contentColor = Color.Black),
                        modifier = Modifier.testTag("confirm_renew_subscription_button")
                    ) {
                        Text("تأكيد التجديد", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageStatBox(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = DarkNavyCardAlt,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, color = TextSecondary, fontSize = 10.sp)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = accent,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun bytesToReadablePair(bytes: Long): Pair<String, String> {
    if (bytes <= 0L) return "2" to "GB"
    val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1.0) {
        val formatted = if (gb % 1.0 == 0.0) gb.toInt().toString() else String.format(Locale.US, "%.2f", gb).trimEnd('0').trimEnd('.')
        formatted to "GB"
    } else {
        val mb = bytes.toDouble() / (1024.0 * 1024.0)
        val formatted = if (mb % 1.0 == 0.0) mb.toInt().toString() else String.format(Locale.US, "%.1f", mb).trimEnd('0').trimEnd('.')
        formatted to "MB"
    }
}

private fun normalizeDigits(input: String): String? {
    val mapped = buildString {
        for (ch in input) {
            when (ch) {
                in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                '٫', ',' -> append('.')
                in '0'..'9', '.' -> append(ch)
                else -> return null
            }
        }
    }
    if (mapped.count { it == '.' } > 1) return null
    return mapped
}

private fun parseQuotaToBytes(valueStr: String, unit: String): Long {
    val num = valueStr.toDoubleOrNull() ?: return 0L
    if (num <= 0.0) return 0L
    val multiplier = if (unit == "GB") 1024.0 * 1024.0 * 1024.0 else 1024.0 * 1024.0
    return (num * multiplier).toLong()
}
