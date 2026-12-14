package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.HotspotProfile
import com.example.model.HotspotUser
import com.example.model.RouterConfig
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddUserDialog(
    profiles: List<HotspotProfile>,
    onDismiss: () -> Unit,
    onAdd: (name: String, pass: String, profile: String, timeLimit: String, bytesLimit: Long, comment: String, mac: String, autoBindMac: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var selectedProfile by remember { mutableStateOf(profiles.firstOrNull()?.name ?: "default") }
    var timeLimit by remember { mutableStateOf("1d 00:00:00") }
    var quotaText by remember { mutableStateOf("2") }
    var quotaUnit by remember { mutableStateOf("GB") }
    var isUnlimited by remember { mutableStateOf(false) }
    var comment by remember { mutableStateOf("") }
    var macAddress by remember { mutableStateOf("") }
    var autoBindMac by remember { mutableStateOf(true) }
    var profileExpanded by remember { mutableStateOf(false) }

    val computedBytes: Long = if (isUnlimited) 0L else {
        val num = quotaText.toDoubleOrNull() ?: 0.0
        val mult = if (quotaUnit == "GB") 1024.0 * 1024.0 * 1024.0 else 1024.0 * 1024.0
        (num * mult).toLong()
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = DarkNavySurface),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "إضافة عميل هوتسبوت جديد",
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "سيتم إضافة العميل مباشرة إلى قائمة /ip/hotspot/user",
                    color = TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المستخدم (Username)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_user_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور (اختياري)") },
                    placeholder = { Text("اتركها فارغة بدون كلمة مرور") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_user_password_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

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

                Spacer(modifier = Modifier.height(12.dp))

                // Time Limit Presets
                Text(text = "صلاحية الوقت:", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ساعة" to "01:00:00", "يوم" to "1d 00:00:00", "أسبوع" to "7d 00:00:00", "شهر" to "30d 00:00:00").forEach { (lbl, valStr) ->
                        FilterChip(
                            selected = timeLimit == valStr,
                            onClick = { timeLimit = valStr },
                            label = { Text(lbl, fontSize = 11.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Manual Data Quota Input
                Text(text = "سعة التحميل يدوياً (جيجا / ميجا):", color = TextSecondary, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = if (isUnlimited) "" else quotaText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() || it == '.' }) {
                                isUnlimited = false
                                quotaText = input
                            }
                        },
                        label = { Text("الكمية") },
                        placeholder = { Text(if (isUnlimited) "مفتوح" else "2.5") },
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
                    FilterChip(
                        selected = isUnlimited,
                        onClick = { isUnlimited = !isUnlimited },
                        label = { Text("مفتوح", fontSize = 11.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("ملاحظة / هاتف العميل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ربط تلقائي عند أول ماك أدرس (MAC)",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Switch(
                        checked = autoBindMac,
                        onCheckedChange = {
                            autoBindMac = it
                            if (it) macAddress = ""
                        }
                    )
                }

                if (!autoBindMac) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = macAddress,
                        onValueChange = { macAddress = it },
                        label = { Text("تثبيت لماك محدد (اختياري MAC Address)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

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
                            if (name.isNotBlank()) {
                                onAdd(
                                    name.trim(),
                                    password.trim(),
                                    selectedProfile,
                                    timeLimit,
                                    computedBytes,
                                    comment,
                                    if (autoBindMac) "" else macAddress,
                                    autoBindMac
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DarkNavyBackground),
                        modifier = Modifier.testTag("submit_add_user_button")
                    ) {
                        Text("إضافة العميل", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun EditUserDialog(
    user: HotspotUser,
    profiles: List<HotspotProfile>,
    onDismiss: () -> Unit,
    onSave: (HotspotUser) -> Unit
) {
    var password by remember { mutableStateOf(user.password) }
    var selectedProfile by remember { mutableStateOf(user.profile) }
    var comment by remember { mutableStateOf(user.displayComment) }
    var macAddress by remember { mutableStateOf(user.macAddress) }
    var autoBindMac by remember { mutableStateOf(user.autoBindMac) }
    var disabled by remember { mutableStateOf(user.disabled) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .border(1.dp, BorderSubtle, RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(containerColor = DarkNavySurface),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "تعديل العميل: ${user.name}",
                    color = TextPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("كلمة المرور الجديدة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("الملاحظة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = macAddress,
                    onValueChange = { macAddress = it },
                    label = { Text("عنوان الماك (MAC Address)") },
                    placeholder = { Text("اتركه فارغاً للربط التلقائي بأول جهاز") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "ربط تلقائي عند أول MAC جديد", color = TextPrimary, fontSize = 12.sp)
                    Switch(
                        checked = autoBindMac,
                        onCheckedChange = {
                            autoBindMac = it
                            if (it) macAddress = ""
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "حالة العميل (معطل / مفعل)", color = TextPrimary, fontSize = 13.sp)
                    Switch(
                        checked = !disabled,
                        onCheckedChange = { disabled = !it }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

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
                            val cleanCmt = comment.replace("[AUTO-MAC]", "").trim()
                            val finalCmt = if (autoBindMac) {
                                if (cleanCmt.isBlank()) "[AUTO-MAC]" else "$cleanCmt [AUTO-MAC]"
                            } else cleanCmt
                            val updated = user.copy(
                                password = password,
                                profile = selectedProfile,
                                comment = finalCmt,
                                macAddress = macAddress.trim(),
                                autoBindMac = autoBindMac,
                                disabled = disabled
                            )
                            onSave(updated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DarkNavyBackground)
                    ) {
                        Text("حفظ التعديلات", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}


@Composable
fun RebootConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = DangerRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("تأكيد إعادة تشغيل الراوتر", color = TextPrimary)
            }
        },
        text = {
            Text(
                "هل أنت متأكد من إعادة تشغيل راوتر المايكروتك الآن؟ سيتم فصل اتصال جميع عملاء الهوتسبوت لدقائق معدودة.",
                color = TextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = TextPrimary),
                modifier = Modifier.testTag("confirm_reboot_button")
            ) {
                Text("نعم، إعادة التشغيل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextSecondary)
            }
        },
        containerColor = DarkNavySurface
    )
}
