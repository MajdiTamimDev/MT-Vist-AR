package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val DeepSpaceBg = Color(0xFF070B14)
val CardSurface = Color(0xFF10192C)
val CardSurfaceElevated = Color(0xFF17243E)

val ElectricBlue = Color(0xFF2563EB)
val CyanNeon = Color(0xFF38BDF8)
val RoyalIndigo = Color(0xFF4F8CFF)
val GoldAccent = Color(0xFFFBBF24)
val AmberGlow = Color(0xFFF59E0B)
val PurpleNeon = Color(0xFF9333EA)
val EmeraldNeon = Color(0xFF10B981)
val CoralDanger = Color(0xFFEF4444)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFF94A3B8)
val BorderGlow = Color(0x6638BDF8)

val TopBarStart = Color(0xFF0F2557)
val TopBarMid = Color(0xFF1D4ED8)
val TopBarEnd = Color(0xFF0284C7)

val TopBarHorizontalGradient = Brush.horizontalGradient(
    colors = listOf(TopBarStart, TopBarMid, TopBarEnd)
)

val SpaceRadialGlow = Brush.radialGradient(
    colors = listOf(Color(0xFF13244A), DeepSpaceBg)
)
