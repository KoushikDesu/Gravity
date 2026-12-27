package com.kingtech1120.gravity.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingtech1120.gravity.core.designsystem.theme.GravityShapes
import com.kingtech1120.gravity.core.designsystem.theme.GravityTheme
import com.kingtech1120.gravity.core.designsystem.theme.GravityTypography

@Composable
fun GravityKsBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    isAccentActive: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val colors = GravityTheme.colors
    val borderColor = if (isAccentActive) colors.electricBlue else colors.border
    val bgColor = if (isAccentActive) colors.accentContainer else colors.surfaceSecondary
    val textColor = if (isAccentActive) colors.onAccentContainer else colors.onSurface
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics { contentDescription = "King Tech 1120 Gravity brand mark" },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "KS",
            style = GravityTypography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
            color = textColor,
        )
    }
}

@Composable
fun GravityIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = GravityTheme.colors.onSurface,
    containerColor: Color = GravityTheme.colors.surfaceElevated,
    borderColor: Color = GravityTheme.colors.border,
) {
    Surface(
        modifier = modifier.size(44.dp),
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun GravityButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isPrimary: Boolean = true,
    icon: ImageVector? = null,
    isDestructive: Boolean = false,
) {
    val colors = GravityTheme.colors
    if (isPrimary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.heightIn(min = 44.dp),
            shape = GravityShapes.full,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isDestructive) colors.error else colors.primary,
                contentColor = if (isDestructive) Color.White else colors.onPrimary,
                disabledContainerColor = colors.surfaceSecondary,
                disabledContentColor = colors.textMuted,
            ),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = GravityTypography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.heightIn(min = 44.dp),
            shape = GravityShapes.full,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            border = BorderStroke(1.dp, if (isDestructive) colors.error else colors.border),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = colors.surfaceElevated,
                contentColor = if (isDestructive) colors.error else colors.onSurface,
            ),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = GravityTypography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GravityDropdownSelector(
    label: String,
    selectedText: String,
    options: List<String>,
    onOptionSelected: (Int, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = GravityTheme.colors
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = GravityShapes.md,
            color = colors.surfaceElevated,
            border = BorderStroke(1.dp, if (expanded) colors.electricBlue else colors.border),
            onClick = { expanded = true },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(label, style = GravityTypography.labelSmall, color = colors.textMuted)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = selectedText,
                        style = GravityTypography.bodyMedium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                Text("▼", style = GravityTypography.labelSmall, color = colors.electricBlue)
            }
        }
        if (options.size > 10 && expanded) {
            var searchQuery by remember { mutableStateOf("") }
            val filtered = remember(options, searchQuery) {
                val indexed = options.mapIndexed { idx, opt -> idx to opt }
                if (searchQuery.isBlank()) indexed
                else indexed.filter { (_, opt) -> opt.contains(searchQuery.trim(), ignoreCase = true) }
            }
            AlertDialog(
                onDismissRequest = { expanded = false },
                containerColor = colors.surfaceElevated,
                title = {
                    Text(
                        text = "$label (${options.size})",
                        style = GravityTypography.labelLarge,
                        color = colors.onSurface,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GravityTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Search $label...",
                        )
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            itemsIndexed(filtered, key = { _, pair -> "${pair.first}_${pair.second}" }) { _, (originalIdx, opt) ->
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = GravityShapes.sm,
                                    color = if (opt == selectedText) colors.accentContainer else colors.surfaceSecondary,
                                    onClick = {
                                        expanded = false
                                        onOptionSelected(originalIdx, opt)
                                    },
                                ) {
                                    Text(
                                        text = opt,
                                        style = GravityTypography.bodyMedium,
                                        color = if (opt == selectedText) colors.electricBlue else colors.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { expanded = false }) {
                        Text("Close", color = colors.textSecondary)
                    }
                },
            )
        } else {
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(colors.surfaceElevated)
                    .heightIn(max = 280.dp),
            ) {
                options.forEachIndexed { idx, opt ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = opt,
                                style = GravityTypography.bodyMedium,
                                color = if (opt == selectedText) colors.electricBlue else colors.onSurface,
                            )
                        },
                        onClick = {
                            expanded = false
                            onOptionSelected(idx, opt)
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun GravityCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = GravityTheme.colors.border,
    containerColor: Color = GravityTheme.colors.surfaceElevated,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = GravityShapes.lg
    if (onClick != null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            onClick = onClick,
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
        ) {
            Column(modifier = Modifier.padding(16.dp), content = content)
        }
    }
}

@Composable
fun GravityTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 6,
) {
    val colors = GravityTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = GravityShapes.md,
        color = colors.surfaceSecondary,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = GravityTypography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    maxLines = maxLines,
                    textStyle = GravityTypography.bodyMedium.copy(color = colors.onSurface),
                    cursorBrush = SolidColor(colors.electricBlue),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun GravityTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = GravityTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            GravityIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Navigate back",
                onClick = onBack,
            )
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = GravityTypography.headlineSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = GravityTypography.monoSmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}

@Composable
fun GravityBadge(
    text: String,
    color: Color = GravityTheme.colors.electricBlue,
    containerColor: Color = GravityTheme.colors.accentContainer,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = GravityShapes.full,
        color = containerColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Text(
            text = text,
            style = GravityTypography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun GravityStatusIndicator(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = GravityTypography.monoSmall,
            color = GravityTheme.colors.textSecondary,
        )
    }
}

@Composable
fun GravitySettingsRow(
    title: String,
    subtitle: String? = null,
    valueText: String? = null,
    valueColor: Color = GravityTheme.colors.textSecondary,
    icon: ImageVector? = null,
    iconTint: Color = GravityTheme.colors.electricBlue,
    showChevron: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = GravityTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = GravityTypography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = colors.onSurface,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = GravityTypography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        if (!valueText.isNullOrBlank()) {
            Text(
                text = valueText,
                style = GravityTypography.monoSmall,
                color = valueColor,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier
                    .padding(start = 6.dp)
                    .size(18.dp),
            )
        }
    }
}

@Composable
fun GravitySwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = GravityTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White,
            checkedTrackColor = colors.electricBlue,
            uncheckedThumbColor = colors.textSecondary,
            uncheckedTrackColor = colors.surfaceSecondary,
            uncheckedBorderColor = colors.border,
        ),
    )
}

@Composable
fun GravityLoadingIndicator(
    label: String = "Loading...",
    modifier: Modifier = Modifier,
) {
    val colors = GravityTheme.colors
    Row(
        modifier = modifier.padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = colors.electricBlue,
        )
        Text(text = label, style = GravityTypography.bodyMedium, color = colors.textSecondary)
    }
}

@Composable
fun GravityEmptyState(
    title: String,
    subtitle: String,
    icon: ImageVector,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = GravityTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.border, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = GravityTypography.headlineSmall,
            color = colors.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = GravityTypography.bodyMedium,
            color = colors.textSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            GravityButton(text = actionLabel, onClick = onAction)
        }
    }
}

@Composable
fun GravityErrorState(
    title: String,
    message: String,
    retryLabel: String = "Retry",
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = GravityTheme.colors
    GravityCard(
        modifier = modifier,
        borderColor = colors.error.copy(alpha = 0.5f),
    ) {
        Text(text = title, style = GravityTypography.labelLarge, color = colors.error)
        Spacer(Modifier.height(4.dp))
        Text(text = message, style = GravityTypography.bodyMedium, color = colors.textSecondary)
        if (onRetry != null) {
            Spacer(Modifier.height(12.dp))
            GravityButton(text = retryLabel, onClick = onRetry, isPrimary = false)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GravityBottomSheet(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = GravityTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = colors.surfaceElevated,
        contentColor = colors.onSurface,
        shape = GravityShapes.xxl,
        content = content,
    )
}

@Composable
fun GravityDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String = "Cancel",
    isDestructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = GravityTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        titleContentColor = colors.onSurface,
        textContentColor = colors.textSecondary,
        title = { Text(text = title, style = GravityTypography.headlineSmall) },
        text = { Text(text = message, style = GravityTypography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(
                    text = confirmLabel,
                    style = GravityTypography.labelLarge,
                    color = if (isDestructive) colors.error else colors.electricBlue,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = dismissLabel,
                    style = GravityTypography.labelLarge,
                    color = colors.textSecondary,
                )
            }
        },
    )
}
