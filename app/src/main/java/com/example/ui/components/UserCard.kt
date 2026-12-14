package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.HotspotUser
import com.example.ui.theme.*
import com.example.ui.utils.Formatters

@Composable
fun HotspotUserCard(
    user: HotspotUser,
    onClick: () -> Unit = {},
    onToggleDisabled: () -> Unit,
    onEdit: () -> Unit,
    onResetCounters: () -> Unit,
    onUnbindMac: () -> Unit = {},
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }

    val statusColor = when {
        user.disabled -> DangerRed
        user.isExpired -> WarningAmber
        else -> TechGreen
    }

    val statusLabel = when {
        user.disabled -> "معطل"
        user.isExpired -> "منتهي"
        else -> "نشط"
    }

    val usageFraction = if (user.limitBytesTotal > 0) {
        (user.bytesTotal.toFloat() / user.limitBytesTotal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(
                1.dp,
                if (user.disabled) DangerRed.copy(alpha = 0.4f) else BorderSubtle,
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .testTag("user_card_${user.name}"),
        colors = CardDefaults.cardColors(
            containerColor = if (user.disabled) DarkNavyCard.copy(alpha = 0.6f) else DarkNavyCard
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Username + Status + Menu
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
                            .background(ElectricBlue.copy(alpha = 0.15f)),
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = user.name,
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            // Profile badge
                            Surface(
                                color = DarkNavyCardAlt,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = user.profile,
                                    color = NeonCyan,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (user.displayComment.isNotBlank()) {
                            Text(
                                text = user.displayComment,
                                color = TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Status Badge
                    Surface(
                        color = statusColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusLabel,
                                color = statusColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.testTag("user_options_${user.name}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "خيارات العميل",
                                tint = TextSecondary
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(DarkNavySurface)
                        ) {
                            DropdownMenuItem(
                                text = { Text("الدخول لحساب العميل (الاستهلاك والتجديد)", color = NeonCyan, fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.ManageAccounts,
                                        contentDescription = null,
                                        tint = NeonCyan
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onClick()
                                }
                            )
                            HorizontalDivider(color = BorderSubtle)
                            DropdownMenuItem(
                                text = { Text(if (user.disabled) "تفعيل العميل" else "تعطيل العميل", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (user.disabled) Icons.Default.CheckCircle else Icons.Default.Block,
                                        contentDescription = null,
                                        tint = if (user.disabled) TechGreen else WarningAmber
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onToggleDisabled()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("تعديل البيانات والسرعة", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = NeonCyan
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onEdit()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("تصفير العداد والاستهلاك", color = TextPrimary) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = null,
                                        tint = ElectricBlue
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onResetCounters()
                                }
                            )
                            if (user.macAddress.isNotBlank()) {
                                DropdownMenuItem(
                                    text = { Text("فك ربط الماك (إعادة الربط التلقائي)", color = WarningAmber) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.PhonelinkErase,
                                            contentDescription = null,
                                            tint = WarningAmber
                                        )
                                    },
                                    onClick = {
                                        showMenu = false
                                        onUnbindMac()
                                    }
                                )
                            }
                            HorizontalDivider(color = BorderSubtle)
                            DropdownMenuItem(
                                text = { Text("حذف العميل نهائياً", color = DangerRed) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = DangerRed
                                    )
                                },
                                onClick = {
                                    showMenu = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Usage & Limits Stats Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Data Transfer
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.DataUsage,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "استهلاك البيانات",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (user.limitBytesTotal > 0) {
                            "${Formatters.formatBytes(user.bytesTotal)} / ${Formatters.formatBytes(user.limitBytesTotal)}"
                        } else {
                            Formatters.formatBytes(user.bytesTotal) + " (غير محدود)"
                        },
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Uptime & Time Limit
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "وقت الاتصال / الحد",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (user.limitUptime.isNotBlank()) {
                            "${user.uptime} / ${user.limitUptime}"
                        } else {
                            "${user.uptime} (مفتوح)"
                        },
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Progress bar if there is a data limit
            if (user.limitBytesTotal > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { usageFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (usageFraction >= 0.9f) DangerRed else NeonCyan,
                    trackColor = DarkNavyCardAlt
                )
            }

            if (user.macAddress.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "MAC: ${user.macAddress}",
                        color = TextSecondary,
                        fontSize = 10.sp
                    )
                    if (user.autoBindMac) {
                        Surface(
                            color = NeonCyan.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "مربوط تلقائياً",
                                color = NeonCyan,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            } else if (user.autoBindMac) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PhonelinkLock,
                        contentDescription = null,
                        tint = WarningAmber,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "ربط تلقائي: في انتظار أول MAC يسجل الدخول",
                        color = WarningAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
