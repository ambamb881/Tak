package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MikroTikLog
import com.example.model.SystemResource
import com.example.network.ConnectionStatus
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.utils.Formatters
import com.example.viewmodel.MikroTikViewModel

@Composable
fun DashboardScreen(
    viewModel: MikroTikViewModel,
    modifier: Modifier = Modifier
) {
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val users by viewModel.users.collectAsState()
    val activeSessions by viewModel.activeSessions.collectAsState()
    val systemResource by viewModel.systemResource.collectAsState()
    val traffic by viewModel.traffic.collectAsState()
    val logs by viewModel.logs.collectAsState()

    val totalUsers = users.size
    val activeCount = activeSessions.size
    val disabledCount = users.count { it.disabled }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp)
    ) {
        // Hero Banner Card with visual asset
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        painter = painterResource(id = R.drawable.mikrotik_banner_red_1791622413913),
                        contentDescription = "MikroTik Network Control",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Dark gradient scrim for legibility
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DarkNavyBackground.copy(alpha = 0.55f))
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "لوحة تحكم مايكروتك",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = NeonCyan.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = systemResource.version,
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Text(
                            text = "موديل الراوتر: ${systemResource.model} • وقت التشغيل: ${systemResource.uptime}",
                            color = TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Connection Banner
        item {
            ConnectionBanner(
                status = connectionStatus,
                onConfigureClick = { viewModel.openRouterConnectionScreen() }
            )
        }

        // Direct APK Download & Export Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .clickable { viewModel.openApkDownloadDialog() }
                    .testTag("dashboard_apk_download_card"),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCardAlt),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(NeonCyan.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Android,
                                contentDescription = "APK",
                                tint = NeonCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "تحميل واستخراج ملف التطبيق مباشر (APK)",
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "رابط HTTP مباشر + حفظ ملف الحزمة الأصلي ومشاركته",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Surface(
                        color = NeonCyan,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "تحميل APK",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Live Traffic Speed Card
        item {
            LiveTrafficCard(
                rxBps = traffic.rxBps,
                txBps = traffic.txBps,
                interfaceName = traffic.name
            )
        }

        // Quick Stats Row (3 Cards)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricStatCard(
                    title = "إجمالي العملاء",
                    value = "$totalUsers",
                    subtitle = "$disabledCount معطل",
                    icon = Icons.Default.People,
                    accentColor = ElectricBlue,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(1) }
                )

                MetricStatCard(
                    title = "الجلسات النشطة",
                    value = "$activeCount",
                    subtitle = "متصلون الآن",
                    icon = Icons.Default.WifiTethering,
                    accentColor = TechGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(2) }
                )

                MetricStatCard(
                    title = "استهلاك اليوم",
                    value = Formatters.formatBytes(users.sumOf { it.bytesTotal }),
                    subtitle = "كل المشتركين",
                    icon = Icons.Default.Speed,
                    accentColor = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // System Resource Hardware Monitors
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
                        text = "موارد العتاد والأداء (Hardware & Resources)",
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        CpuLoadGauge(loadPercent = systemResource.cpuLoad)

                        // RAM & Disk bars
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // RAM
                            val ramUsed = (systemResource.totalMemory - systemResource.freeMemory).coerceAtLeast(0L)
                            val ramFraction = if (systemResource.totalMemory > 0L) {
                                (ramUsed.toFloat() / systemResource.totalMemory.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "الذاكرة العشوائية RAM",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "${Formatters.formatBytes(ramUsed)} / ${Formatters.formatBytes(systemResource.totalMemory)}",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { ramFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = ElectricBlue,
                                    trackColor = DarkNavyCardAlt
                                )
                            }

                            // HDD Disk
                            val hddUsed = (systemResource.totalHddSpace - systemResource.freeHddSpace).coerceAtLeast(0L)
                            val hddFraction = if (systemResource.totalHddSpace > 0L) {
                                (hddUsed.toFloat() / systemResource.totalHddSpace.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "مساحة التخزين HDD",
                                        color = TextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = "${Formatters.formatBytes(hddUsed)} / ${Formatters.formatBytes(systemResource.totalHddSpace)}",
                                        color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { hddFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = TechPurple,
                                    trackColor = DarkNavyCardAlt
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Grid
        item {
            Text(
                text = "الإجراءات السريعة",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionButton(
                    icon = Icons.Default.PersonAdd,
                    label = "إضافة عميل",
                    color = NeonCyan,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.openAddUserDialog() }
                )
                QuickActionButton(
                    icon = Icons.Default.ConfirmationNumber,
                    label = "توليد كروت",
                    color = WarningAmber,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.selectTab(3) }
                )
                QuickActionButton(
                    icon = Icons.Default.RestartAlt,
                    label = "إعادة تشغيل",
                    color = DangerRed,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.openRebootConfirmDialog() }
                )
                QuickActionButton(
                    icon = Icons.Default.Refresh,
                    label = "تحديث",
                    color = TechGreen,
                    modifier = Modifier.weight(1f),
                    onClick = { viewModel.refreshAll() }
                )
            }
        }

        // Recent Router Logs Feed
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سجل أحداث الراوتر (Live Logs)",
                    color = TextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { viewModel.selectTab(4) }) {
                    Text("عرض الكل", color = NeonCyan, fontSize = 12.sp)
                }
            }
        }

        items(logs.take(4)) { log ->
            LogItemRow(log = log)
        }
    }
}

@Composable
fun QuickActionButton(
    icon: ImageVector,
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("quick_action_${label}"),
        colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
fun LogItemRow(log: MikroTikLog) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp)),
        color = DarkNavyCard,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = DarkNavyCardAlt,
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = log.time,
                    color = NeonCyan,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = log.message,
                color = TextSecondary,
                fontSize = 12.sp,
                maxLines = 2,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
