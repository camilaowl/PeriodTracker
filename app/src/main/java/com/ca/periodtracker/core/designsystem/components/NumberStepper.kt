package com.ca.periodtracker.core.designsystem.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.R
import com.ca.periodtracker.core.designsystem.theme.Theme

@Composable
fun NumberStepper(
    valueText: String,
    decreaseLabel: String,
    increaseLabel: String,
    decreaseEnabled: Boolean,
    increaseEnabled: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        StepperButton(R.drawable.ic_minus, decreaseLabel, decreaseEnabled, onDecrease)
        Box(Modifier.widthIn(min = 24.dp), contentAlignment = Alignment.Center) {
            Text(
                valueText,
                color = Theme.colors.onSurface,
                style = Theme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        StepperButton(R.drawable.ic_plus, increaseLabel, increaseEnabled, onIncrease)
    }
}

@Composable
private fun StepperButton(
    @DrawableRes icon: Int,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val alpha = if (enabled) Theme.alphas.full else Theme.alphas.disabled
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(48.dp)) {
        Box(
            modifier = Modifier.size(28.dp).background(Theme.colors.primaryContainer.copy(alpha = alpha), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = Theme.colors.primary.copy(alpha = alpha),
            )
        }
    }
}
