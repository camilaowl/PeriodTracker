package com.ca.periodtracker.ui.designsystem.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.annotation.PluralsRes
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.ca.periodtracker.R
import com.ca.periodtracker.core.domain.CycleStatus
import com.ca.periodtracker.core.domain.PeriodValidationError
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun formatDate(date: LocalDate): String = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

@Composable
fun countText(@PluralsRes resource: Int, count: Long): String = pluralStringResource(resource, count.coerceIn(0, Int.MAX_VALUE.toLong()).toInt(), count)

@Composable
fun ScreenColumn(
    title: String,
    horizontalPadding: Dp = 20.dp,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = MaterialTheme.typography.headlineLarge,
    titleColor: Color = Color.Unspecified,
    titleAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxSize().testTag("screen_scroll").verticalScroll(rememberScrollState())
            .padding(horizontal = horizontalPadding, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (titleAction == null) {
            Text(title, style = titleStyle, color = titleColor)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f), style = titleStyle, color = titleColor)
                titleAction()
            }
        }
        content()
    }
}

@Composable
fun Notice(message: String) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
        Text(message, Modifier.fillMaxWidth().padding(16.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun LoadingOrError(loading: Boolean, failed: Boolean, onRetry: () -> Unit) {
    if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (failed) {
        Text(stringResource(R.string.load_failed), color = MaterialTheme.colorScheme.error)
        OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

fun PeriodValidationError.resourceId(): Int = when (this) {
    PeriodValidationError.StartDateInFuture -> R.string.start_future_error
    PeriodValidationError.EndDateInFuture -> R.string.end_future_error
    PeriodValidationError.EndBeforeStart -> R.string.end_before_start_error
    PeriodValidationError.OverlapsExistingPeriod -> R.string.overlap_error
    PeriodValidationError.OngoingPeriodAlreadyExists -> R.string.existing_ongoing_error
}

fun CycleStatus.resourceId(): Int = when (this) {
    CycleStatus.Menstruation -> R.string.status_menstruation
    CycleStatus.EstimatedOvulation -> R.string.status_ovulation
    CycleStatus.EstimatedFertileWindow -> R.string.status_fertile
    CycleStatus.OutsideEstimatedWindow -> R.string.status_outside
}
