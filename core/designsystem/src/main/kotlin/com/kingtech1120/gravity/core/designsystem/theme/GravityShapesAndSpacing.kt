package com.kingtech1120.gravity.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object GravityShapes {
    val sm = RoundedCornerShape(8.dp)
    val md = RoundedCornerShape(12.dp)
    val lg = RoundedCornerShape(16.dp)
    val xl = RoundedCornerShape(20.dp)
    val xxl = RoundedCornerShape(24.dp)
    val full = CircleShape

    fun toMaterialShapes(): Shapes = Shapes(
        small = sm,
        medium = md,
        large = lg,
        extraLarge = xxl,
    )
}

@Immutable
data class GravitySpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val section: Dp = 32.dp,
    val pageMargin: Dp = 16.dp,
    val minTouchTarget: Dp = 48.dp,
)
