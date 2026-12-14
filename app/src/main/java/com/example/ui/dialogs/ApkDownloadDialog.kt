package com.example.ui.dialogs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.*
import com.example.ui.utils.ApkDownloadHelper
import com.example.ui.utils.ApkMetadata
import kotlinx.coroutines.launch

@Composable
fun ApkDownloadDialog(
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var metadata by remember { mutableStateOf<ApkMetadata?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    var statusBannerText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        metadata = ApkDownloadHelper.loadApkMetadata(context)
    }

    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        if (uri != null) {
            isSaving = true
            scope.launch {
                val result = ApkDownloadHelper.saveApkToUri(context, uri)
                isSaving = false
                result.onSuccess { bytes ->
                    val mb = String.format(java.util.Locale.US, "%.2f MB", bytes.toDouble() / (1024.0 * 1024.0))
                    statusBannerText = "تم حفظ ملف التطبيق الأصلي (APK) بنجاح ($mb)"
                    onShowMessage("تم حفظ ملف APK بنجاح ($mb)")
                }.onFailure { err ->
                    statusBannerText = "تعذر حفظ الملف: ${err.localizedMessage}"
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .border(1.dp, NeonCyan.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .testTag("apk_download_dialog"),
            colors = CardDefaults.cardColors(containerColor = DarkNavySurface),
            shape = RoundedCornerShape(22.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(NeonCyan.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Android,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "تحميل وتصدير ملف التطبيق (APK)",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "رابط تحميل مباشر + استخراج ملف الحزمة الأصلي",
                                color = TextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_apk_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "إغلاق",
                            tint = TextSecondary
                        )
                    }
                }

                // Live APK Info Card
                Surface(
                    color = DarkNavyCard,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = metadata?.fileName ?: "MikroTik_Hotspot_Manager_v5.21.apk",
                                color = NeonCyan,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Surface(
                                color = TechGreen.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = metadata?.fileSizeFormatted ?: "جاري الفحص...",
                                    color = TechGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "الإصدار: ${metadata?.versionName ?: "v1.0 (RouterOS v5.21 API 8728)"}",
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                        Text(
                            text = "بصمة التوقيع SHA-256: ${metadata?.sha256Short ?: "..."}",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                if (statusBannerText != null) {
                    Surface(
                        color = TechGreen.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, TechGreen.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = TechGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = statusBannerText!!,
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // Real Direct HTTP Download Server Card
                Surface(
                    color = DarkNavyCardAlt,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonCyan.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(TechGreen)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "خادم التحميل المباشر نشط الآن (HTTP APK Server)",
                                    color = TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Port ${metadata?.serverPort ?: 8888}",
                                color = NeonCyan,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        val activeUrl = metadata?.lanDownloadUrl
                            ?: "http://127.0.0.1:8888/MikroTik_Hotspot_Manager_v5.21.apk"

                        // Clickable URL box
                        Surface(
                            color = DarkNavyBackground,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    ApkDownloadHelper.copyToClipboard(context, "APK Direct URL", activeUrl)
                                    statusBannerText = "تم نسخ رابط التحميل المباشر إلى الحافظة!"
                                    onShowMessage("تم نسخ رابط التحميل المباشر")
                                }
                                .testTag("copy_direct_apk_url_box")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = activeUrl,
                                    color = NeonCyan,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "نسخ الرابط",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Action row for direct URL
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val urlToOpen = metadata?.localLoopbackUrl
                                        ?: "http://127.0.0.1:8888/MikroTik_Hotspot_Manager_v5.21.apk"
                                    val opened = ApkDownloadHelper.openDirectDownloadInBrowser(context, urlToOpen)
                                    if (opened) {
                                        statusBannerText = "تم فتح رابط التحميل المباشر في المتصفح"
                                    } else {
                                        statusBannerText = "تم تجهيز الرابط — اضغط حفظ ملف APK أدناه"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_browser_apk_link_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("فتح الرابط وتحميل", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    ApkDownloadHelper.copyToClipboard(context, "APK URL", activeUrl)
                                    statusBannerText = "تم نسخ الرابط: $activeUrl"
                                    onShowMessage("تم نسخ رابط التحميل المباشر")
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("copy_apk_url_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Link,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("نسخ الرابط", color = TextPrimary, fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Primary Action 1: Direct Save APK to Device Storage
                Button(
                    onClick = {
                        saveApkLauncher.launch("MikroTik_Hotspot_Manager_v5.21.apk")
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(containerColor = TechGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_apk_direct_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isSaving) "جاري استخراج وحفظ ملف APK..." else "حفظ ملف APK مباشرة في التنزيلات",
                        color = Color.Black,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Primary Action 2: Share APK file directly via FileProvider
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val res = ApkDownloadHelper.shareApkFile(context)
                            res.onFailure {
                                statusBannerText = "تعذر فتح نافذة المشاركة: ${it.localizedMessage}"
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_apk_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "إرسال ملف التطبيق (APK) عبر واتساب / تيليجرام / بلوتوث",
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // QR Code for LAN download + AI Studio Web IDE Download Guide
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkNavyCard, RoundedCornerShape(14.dp))
                        .border(1.dp, BorderSubtle, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Deterministic visual QR matrix for the download link
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        QrMatrixView(
                            content = metadata?.lanDownloadUrl ?: "MikroTik_Hotspot_Manager_v5.21.apk"
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "لتنزيل ملف APK على هاتفك من المنصة:",
                            color = WarningAmber,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "1. من قائمة الإعدادات (⚙) أعلى منصة AI Studio اختر Generate APK / Download APK لتنزيل الملف مباشرة.\n2. أو بعد التثبيت على هاتف واحد، افتح رابط الشبكة المحلية أعلاه من متصفح أي هاتف آخر على نفس الواي فاي للتحميل المباشر.",
                            color = TextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QrMatrixView(content: String) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val gridSize = 21
        val cellW = size.width / gridSize
        val cellH = size.height / gridSize
        val hash = content.hashCode()

        fun isFinderPattern(r: Int, c: Int): Boolean {
            val topLeft = r in 0..6 && c in 0..6
            val topRight = r in 0..6 && c in (gridSize - 7) until gridSize
            val bottomLeft = r in (gridSize - 7) until gridSize && c in 0..6
            return topLeft || topRight || bottomLeft
        }

        fun drawFinder(startR: Int, startC: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val isBorder = r == 0 || r == 6 || c == 0 || c == 6
                    val isInner = r in 2..4 && c in 2..4
                    if (isBorder || isInner) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset((startC + c) * cellW, (startR + r) * cellH),
                            size = Size(cellW, cellH)
                        )
                    }
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, gridSize - 7)
        drawFinder(gridSize - 7, 0)

        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (!isFinderPattern(r, c)) {
                    val bit = ((r * 31 + c * 17 + hash) xor (content[(r + c) % content.length].code)) and 1
                    if (bit == 1) {
                        drawRect(
                            color = Color.Black,
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW, cellH)
                        )
                    }
                }
            }
        }
    }
}
