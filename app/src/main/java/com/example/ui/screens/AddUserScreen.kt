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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HotspotProfile
import com.example.ui.theme.*
import com.example.ui.utils.Formatters
import com.example.viewmodel.MikroTikViewModel
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddUserScreen(
    viewModel: MikroTikViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Hardware back handler
    BackHandler {
        onBack()
    }

    val profiles by viewModel.profiles.collectAsState()

    // Form inputs state
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var selectedProfile by remember { mutableStateOf(profiles.firstOrNull()?.name ?: "default") }
    var profileExpanded by remember { mutableStateOf(false) }

    // Data Limit state (always manual-editable, GB or MB)
    var isUnlimitedData by remember { mutableStateOf(false) }
    var customDataValue by remember { mutableStateOf("2") }
    var customDataUnit by remember { mutableStateOf("GB") } // GB or MB
    var dataLimitBytes by remember { mutableLongStateOf(2L * 1024L * 1024L * 1024L) } // 2GB default

    // Time Limit state
    var timeLimit by remember { mutableStateOf("1d 00:00:00") }
    var isCustomTimeMode by remember { mutableStateOf(false) }
    var customTimeText by remember { mutableStateOf("") }

    // MAC Auto-Bind & Advanced fields
    var autoBindFirstMac by remember { mutableStateOf(true) }
    var isAdvancedExpanded by remember { mutableStateOf(false) }
    var macAddress by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var hotspotServer by remember { mutableStateOf("all") }

    // Validation
    var usernameError by remember { mutableStateOf<String?>(null) }
    var quotaError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profiles) {
        if (selectedProfile == "default" && profiles.isNotEmpty()) {
            selectedProfile = profiles.first().name
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = DarkNavyBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "إضافة عميل هوتسبوت جديد",
                            color = TextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "إعداد الحساب وسعة البيانات والسرعة",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("add_user_back_button")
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
                        onClick = {
                            username = ""
                            password = ""
                            isUnlimitedData = false
                            customDataValue = "2"
                            customDataUnit = "GB"
                            dataLimitBytes = 2L * 1024L * 1024L * 1024L
                            timeLimit = "1d 00:00:00"
                            autoBindFirstMac = true
                            comment = ""
                            macAddress = ""
                            usernameError = null
                            quotaError = null
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "إعادة تعيين النموذج",
                            tint = TextMuted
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
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LIVE CLIENT CARD PREVIEW
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(ElectricBlue.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (username.isNotBlank()) username else "اسم المستخدم...",
                                    color = if (username.isNotBlank()) TextPrimary else TextMuted,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "كلمة المرور: ${if (password.isNotBlank()) password else "بدون كلمة مرور"}",
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Surface(
                            color = DarkNavyCardAlt,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = selectedProfile,
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkNavyCardAlt)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.DataUsage, contentDescription = null, tint = TechGreen, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "الحد: ${if (isUnlimitedData) "مفتوح" else Formatters.formatBytes(dataLimitBytes)}",
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.Fingerprint, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when {
                                    autoBindFirstMac -> "ربط تلقائي 1st MAC"
                                    macAddress.isNotBlank() -> macAddress
                                    else -> "بدون قفل MAC"
                                },
                                color = if (autoBindFirstMac) NeonCyan else TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(imageVector = Icons.Default.AccessTime, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = timeLimit.ifBlank { "وقت مفتوح" },
                                color = TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // SECTION 1: USERNAME & PASSWORD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(NeonCyan.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Default.Key, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "بيانات الدخول (Credentials)",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Username Field
                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            if (it.isNotBlank()) usernameError = null
                        },
                        label = { Text("اسم المستخدم (Username) *") },
                        placeholder = { Text("مثال: ahmed_user أو كود الكرت") },
                        singleLine = true,
                        isError = usernameError != null,
                        supportingText = {
                            if (usernameError != null) {
                                Text(text = usernameError!!, color = DangerRed, fontSize = 11.sp)
                            }
                        },
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = NeonCyan)
                        },
                        trailingIcon = {
                            if (username.isNotEmpty()) {
                                IconButton(onClick = { username = "" }) {
                                    Icon(imageVector = Icons.Default.Clear, contentDescription = "مسح", tint = TextMuted)
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_user_screen_name_input"),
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

                    // Quick Username Generator Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionChip(
                            label = "كود عشوائي (6 أرقام)",
                            icon = Icons.Default.Casino,
                            onClick = {
                                val generated = Random.nextInt(100000, 999999).toString()
                                username = generated
                                usernameError = null
                            }
                        )
                        ActionChip(
                            label = "بادئة VIP_",
                            icon = Icons.Default.Star,
                            onClick = {
                                val generated = "VIP_" + Random.nextInt(100, 999)
                                username = generated
                                usernameError = null
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Password Field
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور (اختياري)") },
                        placeholder = { Text("اتركها فارغة للدخول بدون كلمة مرور") },
                        singleLine = true,
                        visualTransformation = if (isPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        leadingIcon = {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = ElectricBlue)
                        },
                        trailingIcon = {
                            IconButton(onClick = { isPasswordVisible = !isPasswordVisible }) {
                                Icon(
                                    imageVector = if (isPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "إظهار كلمة المرور",
                                    tint = TextSecondary
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_user_screen_password_input"),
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

                    // Quick Password Actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ActionChip(
                            label = "تطابق اسم المستخدم (User=Pass)",
                            icon = Icons.Default.ContentCopy,
                            onClick = {
                                if (username.isNotBlank()) {
                                    password = username
                                }
                            }
                        )
                        ActionChip(
                            label = "رمز PIN 4 أرقام",
                            icon = Icons.Default.Dialpad,
                            onClick = {
                                password = Random.nextInt(1000, 9999).toString()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Speed Profile Dropdown
                    ExposedDropdownMenuBox(
                        expanded = profileExpanded,
                        onExpandedChange = { profileExpanded = !profileExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedProfile,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("بروفايل السرعة وباقة الاشتراك (Profile)") },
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
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(prof.name, color = TextPrimary, fontWeight = FontWeight.Medium)
                                            Surface(
                                                color = DarkNavyCardAlt,
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = prof.rateLimit,
                                                    color = NeonCyan,
                                                    fontSize = 11.sp,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    },
                                    onClick = {
                                        selectedProfile = prof.name
                                        profileExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // SECTION 2: DATA LIMITS & QUOTA (حدود البيانات)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(TechGreen.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.DataUsage, contentDescription = null, tint = TechGreen, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "حدود البيانات وحصة الاستهلاك (Data Quota)",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "limit-bytes-total في المايكروتك",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        // Formatted badge
                        Surface(
                            color = TechGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isUnlimitedData) "غير محدود" else Formatters.formatBytes(dataLimitBytes),
                                color = TechGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Always-Visible Manual Data Quota Input (GB / MB)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = if (isUnlimitedData) "" else customDataValue,
                            onValueChange = { rawInput ->
                                val normalized = normalizeNumericInput(rawInput)
                                if (normalized != null) {
                                    isUnlimitedData = false
                                    customDataValue = normalized
                                    dataLimitBytes = calculateQuotaBytes(normalized, customDataUnit)
                                    quotaError = null
                                }
                            },
                            label = { Text("كمية الجيجا / الميجا يدوياً *") },
                            placeholder = { Text(if (isUnlimitedData) "غير محدود" else "مثال: 2.5 أو 500") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            isError = quotaError != null,
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Storage, contentDescription = null, tint = TechGreen)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_data_limit_input"),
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

                        // Unit switcher (GB / MB)
                        Surface(
                            color = DarkNavyCardAlt,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                        ) {
                            Row(modifier = Modifier.padding(4.dp)) {
                                Surface(
                                    color = if (!isUnlimitedData && customDataUnit == "GB") NeonCyan else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clickable {
                                            isUnlimitedData = false
                                            customDataUnit = "GB"
                                            dataLimitBytes = calculateQuotaBytes(customDataValue, "GB")
                                        }
                                        .testTag("unit_gb_button")
                                ) {
                                    Text(
                                        text = "جيجا GB",
                                        color = if (!isUnlimitedData && customDataUnit == "GB") DarkNavyBackground else TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }

                                Surface(
                                    color = if (!isUnlimitedData && customDataUnit == "MB") NeonCyan else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .clickable {
                                            isUnlimitedData = false
                                            customDataUnit = "MB"
                                            dataLimitBytes = calculateQuotaBytes(customDataValue, "MB")
                                        }
                                        .testTag("unit_mb_button")
                                ) {
                                    Text(
                                        text = "ميجا MB",
                                        color = if (!isUnlimitedData && customDataUnit == "MB") DarkNavyBackground else TextSecondary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (quotaError != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = quotaError!!, color = DangerRed, fontSize = 11.sp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "اختصارات سريعة (تعبئة تلقائية):",
                        color = TextSecondary,
                        fontSize = 11.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Preset Quota Chips
                    val quotaPresets = listOf(
                        Triple("500 ميجا", "500", "MB"),
                        Triple("1 جيجا", "1", "GB"),
                        Triple("2 جيجا", "2", "GB"),
                        Triple("5 جيجا", "5", "GB"),
                        Triple("10 جيجا", "10", "GB"),
                        Triple("20 جيجا", "20", "GB"),
                        Triple("مفتوح", "0", "GB")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quotaPresets.forEach { (label, valStr, unitStr) ->
                            val targetBytes = if (valStr == "0") 0L else calculateQuotaBytes(valStr, unitStr)
                            val isSelected = (valStr == "0" && isUnlimitedData) ||
                                (!isUnlimitedData && dataLimitBytes == targetBytes && customDataUnit == unitStr)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    quotaError = null
                                    if (valStr == "0") {
                                        isUnlimitedData = true
                                        dataLimitBytes = 0L
                                    } else {
                                        isUnlimitedData = false
                                        customDataValue = valStr
                                        customDataUnit = unitStr
                                        dataLimitBytes = targetBytes
                                    }
                                },
                                label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TechGreen.copy(alpha = 0.2f),
                                    selectedLabelColor = TechGreen
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Helpful Hint
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUnlimitedData) {
                                "العميل لن يتوقف اتصاله بحجم البيانات (تحميل ورفع غير محدود)."
                            } else {
                                "سيتم إيقاف اتصال العميل فور استهلاك ${Formatters.formatBytes(dataLimitBytes)} بالكامل."
                            },
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // SECTION 3: TIME & UPTIME LIMITS (حدود الوقت والصلاحية)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(WarningAmber.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.AccessTime, contentDescription = null, tint = WarningAmber, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "صلاحية الوقت والاتصال (Uptime Limit)",
                                    color = TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "limit-uptime في المايكروتك",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Surface(
                            color = WarningAmber.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = timeLimit.ifBlank { "مفتوح" },
                                color = WarningAmber,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Preset Time Chips
                    val timePresets = listOf(
                        "ساعة واحدة" to "01:00:00",
                        "6 ساعات" to "06:00:00",
                        "يوم كامل" to "1d 00:00:00",
                        "3 أيام" to "3d 00:00:00",
                        "أسبوع" to "7d 00:00:00",
                        "شهر (30 يوم)" to "30d 00:00:00",
                        "بدون حد زمني" to ""
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timePresets.forEach { (label, valStr) ->
                            val isSelected = !isCustomTimeMode && timeLimit == valStr
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    isCustomTimeMode = false
                                    timeLimit = valStr
                                },
                                label = { Text(label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WarningAmber.copy(alpha = 0.2f),
                                    selectedLabelColor = WarningAmber
                                )
                            )
                        }

                        FilterChip(
                            selected = isCustomTimeMode,
                            onClick = { isCustomTimeMode = true },
                            label = { Text("مدة مخصصة...", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                selectedLabelColor = NeonCyan
                            )
                        )
                    }

                    // Custom Uptime Input
                    AnimatedVisibility(visible = isCustomTimeMode) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            OutlinedTextField(
                                value = customTimeText,
                                onValueChange = {
                                    customTimeText = it
                                    timeLimit = it
                                },
                                label = { Text("صيغة وقت المايكروتك (مثال: 2d 04:00:00 أو 12:00:00)") },
                                placeholder = { Text("1d 00:00:00") },
                                singleLine = true,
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
                        }
                    }
                }
            }

            // SECTION 4: AUTO-BIND FIRST MAC ADDRESS (الربط التلقائي بأول جهاز)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (autoBindFirstMac) NeonCyan.copy(alpha = 0.5f) else BorderSubtle,
                        RoundedCornerShape(16.dp)
                    ),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NeonCyan.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhonelinkLock,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "ربط تلقائي بأول ماك أدرس (Auto-Bind MAC)",
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "تثبيت الحساب على أول جهاز يستخدمه تلقائياً",
                                    color = TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Switch(
                            checked = autoBindFirstMac,
                            onCheckedChange = { enabled ->
                                autoBindFirstMac = enabled
                                if (enabled) {
                                    macAddress = ""
                                }
                            },
                            modifier = Modifier.testTag("auto_bind_mac_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DarkNavyBackground,
                                checkedTrackColor = NeonCyan
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Surface(
                        color = DarkNavyCardAlt,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (autoBindFirstMac) Icons.Default.VerifiedUser else Icons.Default.Devices,
                                contentDescription = null,
                                tint = if (autoBindFirstMac) TechGreen else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (autoBindFirstMac) {
                                    "مفعّل: سيتم قفل الحساب تلقائياً على أول MAC Address يسجل الدخول به عبر سكريبت المايكروتك (on-login) والمزامنة الفورية."
                                } else {
                                    "غير مفعّل: يمكنك كتابة MAC Address يدوياً أدناه أو تركه مفتوحاً لأي جهاز."
                                },
                                color = TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    AnimatedVisibility(visible = !autoBindFirstMac) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            OutlinedTextField(
                                value = macAddress,
                                onValueChange = { macAddress = it },
                                label = { Text("تثبيت عنوان الماك يدوياً (MAC Address)") },
                                placeholder = { Text("مثال: 00:1A:2B:3C:4D:5E (اختياري)") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(imageVector = Icons.Default.Fingerprint, contentDescription = null, tint = TextSecondary)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("manual_mac_input"),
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
                        }
                    }
                }
            }

            // SECTION 5: ADDITIONAL OPTIONS (COLLAPSIBLE)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isAdvancedExpanded = !isAdvancedExpanded },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ElectricBlue.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(imageVector = Icons.Default.Tune, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ملاحظات العميل وخادم الهوتسبوت",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Icon(
                            imageVector = if (isAdvancedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = TextSecondary
                        )
                    }

                    AnimatedVisibility(visible = isAdvancedExpanded) {
                        Column(modifier = Modifier.padding(top = 14.dp)) {
                            // Comment / Notes
                            OutlinedTextField(
                                value = comment,
                                onValueChange = { comment = it },
                                label = { Text("ملاحظات (رقم هاتف العميل أو الاسم)") },
                                placeholder = { Text("مثال: 01012345678 - اشتراك كافيه") },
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

                            Spacer(modifier = Modifier.height(10.dp))

                            // Server Field
                            OutlinedTextField(
                                value = hotspotServer,
                                onValueChange = { hotspotServer = it },
                                label = { Text("خادم الهوتسبوت (Server)") },
                                placeholder = { Text("all") },
                                singleLine = true,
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
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // PRIMARY SUBMIT BUTTON & CANCEL
            Button(
                onClick = {
                    if (username.isBlank()) {
                        usernameError = "يرجى إدخال اسم المستخدم"
                        return@Button
                    }
                    if (!isUnlimitedData && dataLimitBytes <= 0L) {
                        quotaError = "يرجى إدخال سعة بيانات صحيحة أو اختيار غير محدود"
                        return@Button
                    }
                    val finalPassword = password.trim()
                    val finalDataBytes = if (isUnlimitedData) 0L else dataLimitBytes

                    viewModel.addHotspotUser(
                        name = username.trim(),
                        password = finalPassword,
                        profile = selectedProfile,
                        limitUptime = timeLimit.trim(),
                        limitBytesTotal = finalDataBytes,
                        comment = comment.trim(),
                        macAddress = if (autoBindFirstMac) "" else macAddress.trim(),
                        autoBindMac = autoBindFirstMac,
                        server = hotspotServer.trim().ifBlank { "all" }
                    )
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_add_user_screen_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCyan,
                    contentColor = DarkNavyBackground
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Default.PersonAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "حفظ وإضافة العميل إلى راوتر مايكروتك",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
            ) {
                Text("إلغاء والرجوع", fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        color = DarkNavyCardAlt,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .border(1.dp, BorderSubtle, RoundedCornerShape(8.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
    }
}

private fun normalizeNumericInput(input: String): String? {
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

private fun calculateQuotaBytes(valueStr: String, unit: String): Long {
    val value = valueStr.toDoubleOrNull() ?: return 0L
    if (value <= 0.0) return 0L
    val multiplier = if (unit == "GB") {
        1024.0 * 1024.0 * 1024.0
    } else {
        1024.0 * 1024.0
    }
    return (value * multiplier).toLong()
}
