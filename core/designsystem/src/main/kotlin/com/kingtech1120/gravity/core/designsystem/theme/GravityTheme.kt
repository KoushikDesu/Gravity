package com.kingtech1120.gravity.core.designsystem.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.kingtech1120.gravity.core.model.AppThemeMode

val LocalGravityColors = staticCompositionLocalOf { DarkGravityColors }
val LocalGravitySpacing = staticCompositionLocalOf { GravitySpacing() }
val LocalReducedMotion = staticCompositionLocalOf { false }

object GravityTheme {
    val colors: GravityColors
        @Composable
        @ReadOnlyComposable
        get() = LocalGravityColors.current

    val spacing: GravitySpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalGravitySpacing.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

@Composable
fun GravityTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    reducedMotionOverride: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }

    val gravityColors = if (useDark) DarkGravityColors else LightGravityColors

    val systemAnimatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
    }
    val reducedMotion = reducedMotionOverride || systemAnimatorScale == 0f

    val materialColorScheme = if (useDark) {
        darkColorScheme(
            primary = gravityColors.primary,
            onPrimary = gravityColors.onPrimary,
            secondary = gravityColors.electricBlue,
            onSecondary = gravityColors.onSurface,
            background = gravityColors.surface,
            onBackground = gravityColors.onSurface,
            surface = gravityColors.surfaceElevated,
            onSurface = gravityColors.onSurfaceElevated,
            surfaceVariant = gravityColors.surfaceSecondary,
            onSurfaceVariant = gravityColors.textSecondary,
            outline = gravityColors.border,
            error = gravityColors.error,
        )
    } else {
        lightColorScheme(
            primary = gravityColors.primary,
            onPrimary = gravityColors.onPrimary,
            secondary = gravityColors.electricBlue,
            onSecondary = gravityColors.surfaceElevated,
            background = gravityColors.surface,
            onBackground = gravityColors.onSurface,
            surface = gravityColors.surfaceElevated,
            onSurface = gravityColors.onSurfaceElevated,
            surfaceVariant = gravityColors.surfaceSecondary,
            onSurfaceVariant = gravityColors.textSecondary,
            outline = gravityColors.border,
            error = gravityColors.error,
        )
    }

    CompositionLocalProvider(
        LocalGravityColors provides gravityColors,
        LocalGravitySpacing provides GravitySpacing(),
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = GravityTypography.toMaterialTypography(),
            shapes = GravityShapes.toMaterialShapes(),
            content = content,
        )
    }
}
