package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// MikroTik Red Edition High-Tech Color Palette
val NeonRed = Color(0xFFFF2A55)          // Primary Electric Neon Red
val NeonRedLight = Color(0xFFFF6B88)
val NeonRedDark = Color(0xFFC7002E)
val CrimsonScarlet = Color(0xFFFF334B)
val RubyAccent = Color(0xFFFF5252)

// Compatibility aliases so all existing UI tokens transform cleanly to Red
val NeonCyan = NeonRed
val NeonCyanLight = NeonRedLight
val ElectricBlue = RubyAccent
val TechPurple = Color(0xFFFF4081)

val DarkRedBackground = Color(0xFF0F080A) // Deep Obsidian Red
val DarkRedSurface = Color(0xFF180D11)    // Dark Crimson Surface
val DarkRedCard = Color(0xFF221218)       // Dark Ruby Card
val DarkRedCardAlt = Color(0xFF321A23)    // Elevated Crimson Slate
val BorderRedSubtle = Color(0xFF4E2332)   // Subtle Wine Red Border

val DarkNavyBackground = DarkRedBackground
val DarkNavySurface = DarkRedSurface
val DarkNavyCard = DarkRedCard
val DarkNavyCardAlt = DarkRedCardAlt
val BorderSubtle = BorderRedSubtle

val TechGreen = Color(0xFF00E676)         // Online/Active remains clear green
val WarningAmber = Color(0xFFFFB300)
val DangerRed = Color(0xFFFF1744)

val TextPrimary = Color(0xFFFFF0F2)       // Crisp Rose-White Text
val TextSecondary = Color(0xFFCBAAB2)     // Soft Rose Gray
val TextMuted = Color(0xFF8F6D76)         // Subdued Rose Gray

// Material 3 Color definitions
val PrimaryLight = Color(0xFFBA002C)
val OnPrimaryLight = Color(0xFFFFFFFF)
val PrimaryContainerLight = Color(0xFFFFDADA)
val OnPrimaryContainerLight = Color(0xFF40000A)

val PrimaryDark = NeonRed
val OnPrimaryDark = Color(0xFF4D000F)
val PrimaryContainerDark = Color(0xFF75001C)
val OnPrimaryContainerDark = Color(0xFFFFDADA)

val SecondaryDark = RubyAccent
val OnSecondaryDark = Color(0xFF4D000A)
val SecondaryContainerDark = Color(0xFF730013)
val OnSecondaryContainerDark = Color(0xFFFFDAD9)

val SurfaceDark = DarkRedSurface
val BackgroundDark = DarkRedBackground
val CardSurfaceDark = DarkRedCard
