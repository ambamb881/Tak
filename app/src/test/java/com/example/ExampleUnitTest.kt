package com.example

import com.example.model.HotspotUser
import com.example.model.RouterConfig
import com.example.model.VoucherCard
import com.example.ui.utils.Formatters
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun testFormatBytes() {
        assertEquals("0 B", Formatters.formatBytes(0))
        assertEquals("1 KB", Formatters.formatBytes(1024))
        assertEquals("1 MB", Formatters.formatBytes(1024 * 1024))
        assertEquals("2.5 GB", Formatters.formatBytes((2.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun testFormatBitrate() {
        assertEquals("0 bps", Formatters.formatBitrate(0))
        assertEquals("10 Mbps", Formatters.formatBitrate(10_000_000))
    }

    @Test
    fun testHotspotUserExpired() {
        val user = HotspotUser(
            id = "1",
            name = "test_user",
            bytesIn = 2_000_000_000L,
            bytesOut = 1_000_000_000L,
            limitBytesTotal = 2_500_000_000L // 3GB total vs 2.5GB limit
        )
        assertTrue(user.isExpired)
    }

    @Test
    fun testVoucherCardCreation() {
        val voucher = VoucherCard(
            code = "NET8849",
            password = "",
            profile = "Daily_5GB",
            price = 5.0,
            timeLimit = "1d 00:00:00",
            dataLimitBytes = 5L * 1024L * 1024L * 1024L
        )
        assertEquals("NET8849", voucher.code)
        assertEquals(5.0, voucher.price, 0.01)
    }

    @Test
    fun testRouterOSv521Config() {
        val config = RouterConfig()
        assertEquals("v5.21", config.version)
        assertEquals("API", config.connectionType)
        assertEquals(8728, config.port)
    }

    @Test
    fun testAutoBindMacAndDisplayComment() {
        val user = HotspotUser(
            id = "*10",
            name = "ali_5gb",
            limitBytesTotal = (2.5 * 1024 * 1024 * 1024).toLong(),
            comment = "اشتراك علي [AUTO-MAC]",
            autoBindMac = true
        )
        assertTrue(user.autoBindMac)
        assertEquals("اشتراك علي", user.displayComment)
        assertEquals("2.5 GB", Formatters.formatBytes(user.limitBytesTotal))
    }

    @Test
    fun testEmptyPasswordNotAutoFilled() {
        val user = HotspotUser(
            id = "*11",
            name = "ahmed",
            password = ""
        )
        assertEquals("", user.password)
    }
}
