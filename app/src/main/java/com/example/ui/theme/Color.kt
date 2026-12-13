package com.example.ui.theme

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.Color

val isDarkThemeEnabled = mutableStateOf(true)
val isProUserEnabled = mutableStateOf(false)

// Crisp Obsidian Dark palette with Emerald & Amber accents
val BgMidnight: Color get() = if (isDarkThemeEnabled.value) Color(0xFF070A0F) else Color(0xFFF6F8FB)
val SurfaceDark: Color get() = if (isDarkThemeEnabled.value) Color(0xFF111622) else Color(0xFFFFFFFF)
val SurfaceCard: Color get() = if (isDarkThemeEnabled.value) Color(0xFF171E2E) else Color(0xFFF0F4F8)
val BullGreen: Color get() = Color(0xFF00D09C)   // Emerald
val BearRed: Color get() = Color(0xFFEF4444)     // Crimson
val AccentOrange: Color get() = Color(0xFFF59E0B) // Warm Amber
val ChartGridLine: Color get() = if (isDarkThemeEnabled.value) Color(0xFF1A2233) else Color(0xFFE2E8F0)
val TextWhite: Color get() = if (isDarkThemeEnabled.value) Color(0xFFF8FAFC) else Color(0xFF0F172A)
val TextMuted: Color get() = if (isDarkThemeEnabled.value) Color(0xFF8A94A6) else Color(0xFF64748B)
val BorderNavy: Color get() = if (isDarkThemeEnabled.value) Color(0xFF222B3E) else Color(0xFFE2E8F0)
