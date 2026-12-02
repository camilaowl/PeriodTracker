package com.ca.periodtracker.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.core.designsystem.theme.Theme

@Composable
fun ControlCard(
    title: String,
    description: String,
    icon: Painter,
    modifier: Modifier = Modifier,
    control: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = Theme.shapes.medium,
        color = Theme.colors.surfaceContainerLowest,
        contentColor = Theme.colors.onSurface,
        border = BorderStroke(1.dp, Theme.colors.outlineVariant.copy(alpha = 0.42f)),
        shadowElevation = Theme.elevations.low,
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val inlineControl = maxWidth >= 320.dp && LocalDensity.current.fontScale <= 1.2f
            Column(
                modifier = Modifier.padding(start = 12.dp, top = 12.dp, end = 6.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(Theme.spacing.small),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Theme.spacing.small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(Theme.colors.primaryContainer, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp), tint = Theme.colors.primary)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Theme.spacing.extraSmall),
                    ) {
                        Text(title, style = Theme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(description, style = Theme.typography.bodySmall, color = Theme.colors.onSurfaceVariant)
                    }
                    if (inlineControl) control()
                }
                if (!inlineControl) control()
            }
        }
    }
}
