package com.kingtech1120.gravity.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class GravityColors(
    val absoluteBlack: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceElevated: Color,
    val onSurfaceElevated: Color,
    val surfaceSecondary: Color,
    val onSurfaceSecondary: Color,
    val primary: Color,
    val onPrimary: Color,
    val electricBlue: Color,
    val softBlueGlow: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val border: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val isDark: Boolean,
)

val DarkGravityColors = GravityColors(
    absoluteBlack = Color(0xFF000000),
    surface = Color(0xFF080808),
    onSurface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFF121212),
    onSurfaceElevated = Color(0xFFFFFFFF),
    surfaceSecondary = Color(0xFF191919),
    onSurfaceSecondary = Color(0xFFFFFFFF),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF080808),
    electricBlue = Color(0xFF3B82F6),
    softBlueGlow = Color(0xFF60A5FA),
    accentContainer = Color(0xFF002E6A),
    onAccentContainer = Color(0xFFD8E2FF),
    border = Color(0xFF292929),
    textSecondary = Color(0xFFA1A1AA),
    textMuted = Color(0xFF71717A),
    success = Color(0xFF22C55E),
    warning = Color(0xFFF59E0B),
    error = Color(0xFFEF4444),
    isDark = true,
)

val LightGravityColors = GravityColors(
    absoluteBlack = Color(0xFF000000),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF080808),
    surfaceElevated = Color(0xFFFFFFFF),
    onSurfaceElevated = Color(0xFF080808),
    surfaceSecondary = Color(0xFFF4F4F5),
    onSurfaceSecondary = Color(0xFF080808),
    primary = Color(0xFF080808),
    onPrimary = Color(0xFFFFFFFF),
    electricBlue = Color(0xFF3B82F6),
    softBlueGlow = Color(0xFF60A5FA),
    accentContainer = Color(0xFFEDF0FF),
    onAccentContainer = Color(0xFF002E6A),
    border = Color(0xFFE4E4E7),
    textSecondary = Color(0xFF52525B),
    textMuted = Color(0xFF71717A),
    success = Color(0xFF22C55E),
    warning = Color(0xFFF59E0B),
    error = Color(0xFFEF4444),
    isDark = false,
)
