package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.Cinematic3DButton
import com.example.ui.theme.KalarTheme
import com.example.ui.theme.KalarWhite

@Composable
internal fun SettingsSectionHeader(
    icon: ImageVector,
    title: String
) {
    val colors = KalarTheme.colors
    val iconTint = if (colors.isDark) colors.gold else colors.accent
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 10.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(34.dp)
                .shadow(8.dp, RoundedCornerShape(10.dp), ambientColor = colors.accentGlow)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.accent.copy(alpha = if (colors.isDark) 0.34f else 0.16f),
                            colors.accentDeep.copy(alpha = if (colors.isDark) 0.24f else 0.08f)
                        )
                    )
                )
                .border(1.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )
    }
}

@Composable
internal fun SettingsChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    testTagName: String? = null
) {
    val colors = KalarTheme.colors
    val bgBrush = if (selected) {
        Brush.verticalGradient(listOf(colors.accentGlow, colors.accent, colors.accentDeep))
    } else {
        Brush.verticalGradient(listOf(colors.cardTop, colors.cardSurface))
    }

    val tagModifier = if (testTagName != null) Modifier.testTag(testTagName) else Modifier

    Surface(
        shape = RoundedCornerShape(13.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (selected) 1.2.dp else 1.dp,
            color = if (selected) colors.gold else colors.borderSubtle
        ),
        modifier = modifier
            .heightIn(min = 44.dp)
            .then(
                if (selected) Modifier.shadow(10.dp, RoundedCornerShape(13.dp), ambientColor = colors.accentGlow)
                else Modifier
            )
            .clip(RoundedCornerShape(13.dp))
            .background(bgBrush)
            .clickable(onClick = onClick)
            .then(tagModifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) KalarWhite else colors.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = label,
                color = if (selected) KalarWhite else colors.textPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AccentSwatchChip(
    label: String,
    swatchColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = KalarTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) swatchColor.copy(alpha = 0.18f) else colors.cardBottom,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) swatchColor else colors.borderSubtle
        ),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .shadow(if (selected) 10.dp else 4.dp, CircleShape, ambientColor = swatchColor)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.5.dp, KalarWhite.copy(alpha = 0.85f), CircleShape)
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = label,
                        tint = KalarWhite,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = label,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTagName: String? = null
) {
    val colors = KalarTheme.colors
    val iconTint = if (colors.isDark) colors.gold else colors.accent
    val tagMod = if (testTagName != null) Modifier.testTag(testTagName) else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) iconTint else colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) colors.textPrimary else colors.textMuted,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = KalarWhite,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.cardElevated,
                uncheckedBorderColor = colors.borderSubtle
            ),
            modifier = tagMod
        )
    }
}

@Composable
internal fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    badge: String? = null,
    destructive: Boolean = false,
    onClick: () -> Unit,
    testTagName: String? = null
) {
    val colors = KalarTheme.colors
    val tint = if (destructive) colors.accent else if (colors.isDark) colors.gold else colors.accent
    val tagMod = if (testTagName != null) Modifier.testTag(testTagName) else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .then(tagMod),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (destructive) colors.accent else colors.textPrimary,
                fontWeight = FontWeight.Medium
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
        }
        if (!badge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = colors.accent.copy(alpha = 0.14f),
                border = BorderStroke(0.8.dp, colors.accent.copy(alpha = 0.45f))
            ) {
                Text(
                    text = badge,
                    color = tint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
internal fun SettingsConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = KalarTheme.colors
    val highlight = if (colors.isDark) colors.gold else colors.accent
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardSurface,
        titleContentColor = highlight,
        textContentColor = colors.textSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Cinematic3DButton(onClick = onConfirm, height = 42.dp) {
                Text(confirmLabel, color = KalarWhite, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, highlight.copy(alpha = 0.45f))
            ) {
                Text(cancelLabel, color = highlight)
            }
        }
    )
}
