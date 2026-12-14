package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Converters
import com.example.data.VoucherBatchEntity
import com.example.model.VoucherBatch
import com.example.ui.components.PrintableVoucherTicket
import com.example.ui.theme.*
import com.example.ui.utils.Formatters
import com.example.viewmodel.MikroTikViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoucherGeneratorScreen(
    viewModel: MikroTikViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profiles by viewModel.profiles.collectAsState()
    val savedBatches by viewModel.savedBatches.collectAsState(initial = emptyList())
    val previewBatch by viewModel.previewBatch.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Generator, 1 = History

    // Generator inputs
    var count by remember { mutableIntStateOf(10) }
    var prefix by remember { mutableStateOf("NET") }
    var selectedProfile by remember { mutableStateOf(profiles.firstOrNull()?.name ?: "default") }
    var priceText by remember { mutableStateOf("5") }
    var timeLimit by remember { mutableStateOf("1d 00:00:00") }
    var dataLimitBytes by remember { mutableLongStateOf(2L * 1024L * 1024L * 1024L) } // 2GB
    var samePasswordAsCode by remember { mutableStateOf(true) }
    var profileExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(profiles) {
        if (selectedProfile == "default" && profiles.isNotEmpty()) {
            selectedProfile = profiles.first().name
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        // Tabs: Generator vs History
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = DarkNavyCard,
            contentColor = NeonCyan,
            divider = {},
            modifier = Modifier.clip(RoundedCornerShape(12.dp))
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("توليد كروت جديدة", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                modifier = Modifier.testTag("tab_voucher_generate")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("سجل الدفعات السابقة (${savedBatches.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp) },
                modifier = Modifier.testTag("tab_voucher_history")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            // GENERATOR FORM
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 100.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
                        colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "إعدادات كروت الهوتسبوت",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            // Count Selection
                            Text(
                                text = if (count == 1) "العدد المحدد: كرت واحد فقط (1)" else "عدد الكروت المطلوب توليدها: $count",
                                color = if (count == 1) NeonCyan else TextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (count == 1) FontWeight.Bold else FontWeight.Normal
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(1, 5, 10, 25, 50, 100).forEach { num ->
                                    val isSelected = count == num
                                    Surface(
                                        color = if (isSelected) NeonCyan.copy(alpha = 0.2f) else DarkNavyCardAlt,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { count = num }
                                            .border(
                                                1.dp,
                                                if (isSelected) NeonCyan else BorderSubtle,
                                                RoundedCornerShape(10.dp)
                                            )
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (num == 1) "1 كرت" else "$num",
                                                color = if (isSelected) NeonCyan else TextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Prefix & Price Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = prefix,
                                    onValueChange = { prefix = it },
                                    label = { Text("بادئة الكرت (Prefix)") },
                                    placeholder = { Text("مثال: NET") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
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

                                OutlinedTextField(
                                    value = priceText,
                                    onValueChange = { priceText = it },
                                    label = { Text("السعر (ج.م)") },
                                    placeholder = { Text("5") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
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

                            Spacer(modifier = Modifier.height(14.dp))

                            // Profile selector
                            ExposedDropdownMenuBox(
                                expanded = profileExpanded,
                                onExpandedChange = { profileExpanded = !profileExpanded }
                            ) {
                                OutlinedTextField(
                                    value = selectedProfile,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("بروفايل السرعة (Profile)") },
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

                            Spacer(modifier = Modifier.height(14.dp))

                            // Time Limit Presets
                            Text(text = "صلاحية الوقت (Time Limit):", color = TextSecondary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "ساعة" to "01:00:00",
                                    "يوم" to "1d 00:00:00",
                                    "أسبوع" to "7d 00:00:00",
                                    "شهر" to "30d 00:00:00"
                                ).forEach { (label, valStr) ->
                                    val isSelected = timeLimit == valStr
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { timeLimit = valStr },
                                        label = { Text(label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ElectricBlue.copy(alpha = 0.2f),
                                            selectedLabelColor = ElectricBlue
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Data Limit Presets
                            Text(text = "سعة التحميل (Data Quota):", color = TextSecondary, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "1 جيجا" to 1L * 1024L * 1024L * 1024L,
                                    "2 جيجا" to 2L * 1024L * 1024L * 1024L,
                                    "5 جيجا" to 5L * 1024L * 1024L * 1024L,
                                    "مفتوح" to 0L
                                ).forEach { (label, bytes) ->
                                    val isSelected = dataLimitBytes == bytes
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { dataLimitBytes = bytes },
                                        label = { Text(label, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NeonCyan.copy(alpha = 0.2f),
                                            selectedLabelColor = NeonCyan
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // User = Password Switch
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "المستخدم = كلمة المرور",
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "يسهل على العميل تسجيل الدخول بكود واحد",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Switch(
                                    checked = samePasswordAsCode,
                                    onCheckedChange = { samePasswordAsCode = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = DarkNavyBackground,
                                        checkedTrackColor = NeonCyan
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            // Generate Button
                            Button(
                                onClick = {
                                    val price = priceText.toDoubleOrNull() ?: 5.0
                                    viewModel.generateVouchers(
                                        count = count,
                                        prefix = prefix,
                                        profile = selectedProfile,
                                        price = price,
                                        timeLimit = timeLimit,
                                        dataLimitBytes = dataLimitBytes,
                                        samePasswordAsCode = samePasswordAsCode
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("generate_vouchers_submit_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = NeonCyan,
                                    contentColor = DarkNavyBackground
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Bolt, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (count == 1) "توليد كرت واحد وإضافته للمايكروتك الآن" else "توليد $count كرت وإضافتها للمايكروتك الآن",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // If previewBatch exists, display it immediately below!
                if (previewBatch != null) {
                    val batch = previewBatch!!
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, TechGreen, RoundedCornerShape(16.dp)),
                            colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "تم التوليد بنجاح! (${batch.count} كرت)",
                                            color = TechGreen,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "دفعة #${batch.id} • ${batch.profile}",
                                            color = TextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        // Copy all codes
                                        IconButton(
                                            onClick = {
                                                val allCodes = batch.vouchers.joinToString("\n") {
                                                    "${it.code} (Pass: ${it.password}) - ${it.price} EGP"
                                                }
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                clipboard.setPrimaryClip(ClipData.newPlainText("MikroTik Vouchers", allCodes))
                                            }
                                        ) {
                                            Icon(imageVector = Icons.Default.ContentCopy, contentDescription = "نسخ كل الأكواد", tint = NeonCyan)
                                        }

                                        // Share
                                        IconButton(
                                            onClick = {
                                                val text = buildString {
                                                    append("كروت شبكة مايكروتك - دفعة ${batch.profile}\n")
                                                    batch.vouchers.forEach {
                                                        append("كود: ${it.code} | سر: ${it.password} | سعر: ${it.price} ج\n")
                                                    }
                                                }
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, text)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "مشاركة كروت الهوتسبوت"))
                                            }
                                        ) {
                                            Icon(imageVector = Icons.Default.Share, contentDescription = "مشاركة", tint = ElectricBlue)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(text = "معاينة نماذج الكروت الجاهزة للطباعة والبيع:", color = TextSecondary, fontSize = 11.sp)
                                Spacer(modifier = Modifier.height(8.dp))

                                batch.vouchers.take(3).forEach { card ->
                                    PrintableVoucherTicket(voucher = card)
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                if (batch.vouchers.size > 3) {
                                    Text(
                                        text = "+ ${batch.vouchers.size - 3} كروت أخرى تم حفظها وإضافتها للراوتر",
                                        color = TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // HISTORY TAB
            if (savedBatches.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 100.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ConfirmationNumber,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "لا توجد أي دفعات كروت سابقة محفوظة",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(savedBatches) { batchEntity ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp)),
                            colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = batchEntity.title,
                                            color = TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${batchEntity.count} كرت • ${batchEntity.price} ج.م للكرت",
                                            color = NeonCyan,
                                            fontSize = 12.sp
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val cards = Converters().toCardsList(batchEntity.cardsJson)
                                            val batch = VoucherBatch(
                                                id = batchEntity.id,
                                                title = batchEntity.title,
                                                createdAt = batchEntity.createdAt,
                                                profile = batchEntity.profile,
                                                count = batchEntity.count,
                                                price = batchEntity.price,
                                                timeLimit = batchEntity.timeLimit,
                                                dataLimitBytes = batchEntity.dataLimitBytes,
                                                vouchers = cards
                                            )
                                            viewModel.setPreviewBatch(batch)
                                            selectedTab = 0
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DarkNavyCardAlt,
                                            contentColor = TextPrimary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("معاينة الكروت", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
