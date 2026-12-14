package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.network.ConnectionStatus
import com.example.ui.theme.*
import com.example.ui.utils.Formatters
import com.example.viewmodel.MikroTikViewModel

@Composable
fun RouterControlScreen(
    viewModel: MikroTikViewModel,
    modifier: Modifier = Modifier
) {
    val currentConfig by viewModel.currentConfig.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val systemResource by viewModel.systemResource.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val profiles by viewModel.profiles.collectAsState()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 10.dp, bottom = 100.dp)
    ) {
        // Active Connection Profile Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderSubtle, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = DarkNavyCard),
                shape = RoundedCornerShape(16.dp)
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
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = 0.15f)),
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
                                    text = currentConfig.name,
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${currentConfig.host}:${currentConfig.port} (اتصال مباشر ${currentConfig.version})",
                                    color = TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.openRouterConnectionScreen() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan.copy(alpha = 0.15f),
                                contentColor = NeonCyan
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("change_router_settings_button")
                        ) {
                            Text("تغيير الاتصال", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val statusBadgeText = when (connectionStatus) {
                        is ConnectionStatus.Connected -> "متصل"
                        is ConnectionStatus.Connecting -> "جاري الاتصال..."
                        is ConnectionStatus.Error -> "تعذر الاتصال"
                        is ConnectionStatus.Disconnected -> "غير متصل"
                    }
                    val statusBadgeColor = when (connectionStatus) {
                        is ConnectionStatus.Connected -> TechGreen
                        is ConnectionStatus.Connecting -> WarningAmber
                        is ConnectionStatus.Error -> DangerRed
                        is ConnectionStatus.Disconnected -> TextMuted
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DarkNavyCardAlt)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "المستخدم: ${currentConfig.username}", color = TextSecondary, fontSize = 11.sp)
                        Text(text = "الإصدار: ${currentConfig.version}", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(text = "${currentConfig.connectionType} (${currentConfig.port})", color = TextSecondary, fontSize = 11.sp)
                        Text(
                            text = statusBadgeText,
                            color = statusBadgeColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.reconnectRouter() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("router_control_reconnect_button")
                        ) {
                            Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إعادة الاتصال", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = { viewModel.logoutAndUnpinRouter() },
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("router_control_logout_button")
                        ) {
                            Icon(imageVector = Icons.Default.Logout, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تسجيل الخروج", color = DangerRed, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Hardware Specs Card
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
                        text = "مواصفات عتاد المايكروتك (Hardware Specs)",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    SpecItem(label = "طراز المايكروتك (Board):", value = systemResource.model)
                    SpecItem(label = "إصدار النظام (RouterOS):", value = systemResource.version)
                    SpecItem(label = "نوع المعالج (CPU):", value = "${systemResource.cpu} (${systemResource.cpuCount} أنوية @ ${systemResource.cpuFrequency}MHz)")
                    SpecItem(label = "معمارية المعالج (Arch):", value = systemResource.architectureName)
                    SpecItem(label = "إجمالي الذاكرة (RAM):", value = Formatters.formatBytes(systemResource.totalMemory))
                    SpecItem(label = "سعة التخزين الداخلية (Disk):", value = Formatters.formatBytes(systemResource.totalHddSpace))
                    SpecItem(label = "مدة عمل الراوتر (Uptime):", value = systemResource.uptime)
                }
            }
        }

        // System Control Actions (Reboot, Sync)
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
                        text = "عمليات وتحكم النظام (System Operations)",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Reboot Button
                        Button(
                            onClick = { viewModel.openRebootConfirmDialog() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DangerRed.copy(alpha = 0.2f),
                                contentColor = DangerRed
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("reboot_router_button")
                        ) {
                            Icon(imageVector = Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إعادة تشغيل (Reboot)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        // Sync Refresh Button
                        Button(
                            onClick = { viewModel.refreshAll() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlue.copy(alpha = 0.2f),
                                contentColor = ElectricBlue
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("sync_router_button")
                        ) {
                            Icon(imageVector = Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مزامنة البيانات", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = { viewModel.openApkDownloadDialog() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("router_control_apk_download_button")
                    ) {
                        Icon(imageVector = Icons.Default.Download, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إنشاء رابط وتحميل ملف التطبيق (APK)", color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Profiles list summary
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
                        text = "بروفايلات السرعات المتاحة (${profiles.size})",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    profiles.forEach { profile ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = profile.name, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Surface(
                                color = DarkNavyCardAlt,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = profile.rateLimit,
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Logs
        item {
            Text(
                text = "سجل أحداث الراوتر الكامل (/log)",
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        items(logs) { log ->
            LogItemRow(log = log)
        }
    }
}

@Composable
private fun SpecItem(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = TextSecondary, fontSize = 12.sp)
        Text(text = value, color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
