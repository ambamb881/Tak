package com.example.ui.utils

import java.text.DecimalFormat

object Formatters {
    private val df = DecimalFormat("#.##")

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val index = digitGroups.coerceIn(0, units.size - 1)
        val value = bytes / Math.pow(1024.0, index.toDouble())
        return "${df.format(value)} ${units[index]}"
    }

    fun formatBitrate(bps: Long): String {
        if (bps <= 0) return "0 bps"
        val kbps = bps / 1000.0
        val mbps = kbps / 1000.0
        val gbps = mbps / 1000.0
        return when {
            gbps >= 1.0 -> "${df.format(gbps)} Gbps"
            mbps >= 1.0 -> "${df.format(mbps)} Mbps"
            kbps >= 1.0 -> "${df.format(kbps)} Kbps"
            else -> "$bps bps"
        }
    }
}
