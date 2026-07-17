package com.example.ui.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import java.util.Calendar
import java.util.TimeZone

/**
 * A beautiful, highly-polished reusable Material 3 DatePicker Dialog.
 * Styled to match the premium dark OS aesthetic of the Personal Finance app.
 *
 * @param initialDateMillis The initially selected date in milliseconds.
 * @param onDateSelected Callback with the selected date in local milliseconds.
 * @param onDismiss Callback when the dialog is dismissed or cancelled.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReusableDatePicker(
    initialDateMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Convert local millisecond timestamp to UTC for DatePickerState
    val localCalendar = Calendar.getInstance().apply {
        timeInMillis = initialDateMillis
    }
    val utcCalendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            localCalendar.get(Calendar.YEAR),
            localCalendar.get(Calendar.MONTH),
            localCalendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = utcCalendar.timeInMillis
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val utcSelected = datePickerState.selectedDateMillis ?: System.currentTimeMillis()
                    // Convert selected UTC midnight back to local timezone milliseconds
                    val calendarUtc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                        timeInMillis = utcSelected
                    }
                    val calendarLocal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, calendarUtc.get(Calendar.YEAR))
                        set(Calendar.MONTH, calendarUtc.get(Calendar.MONTH))
                        set(Calendar.DAY_OF_MONTH, calendarUtc.get(Calendar.DAY_OF_MONTH))
                        // Keep current time or set to start of day
                        set(Calendar.HOUR_OF_DAY, 12)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onDateSelected(calendarLocal.timeInMillis)
                    onDismiss()
                }
            ) {
                Text(
                    text = "Confirm",
                    color = CyanSecondary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Cancel",
                    color = TextSecondary,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        },
        shape = RoundedCornerShape(24.dp),
        colors = DatePickerDefaults.colors(
            containerColor = SurfaceDark
        ),
        modifier = modifier
    ) {
        DatePicker(
            state = datePickerState,
            colors = DatePickerDefaults.colors(
                containerColor = SurfaceDark,
                titleContentColor = TextSecondary,
                headlineContentColor = TextPrimary,
                weekdayContentColor = TextSecondary,
                subheadContentColor = TextSecondary,
                navigationContentColor = CyanSecondary,
                yearContentColor = TextSecondary,
                disabledYearContentColor = TextMuted,
                selectedYearContentColor = Color.Black,
                disabledSelectedYearContentColor = TextMuted,
                selectedYearContainerColor = CyanSecondary,
                disabledSelectedYearContainerColor = GlassBg,
                dayContentColor = TextPrimary,
                disabledDayContentColor = TextMuted,
                selectedDayContentColor = Color.Black,
                disabledSelectedDayContentColor = TextMuted,
                selectedDayContainerColor = CyanSecondary,
                disabledSelectedDayContainerColor = GlassBg,
                todayContentColor = CyanSecondary,
                todayDateBorderColor = CyanSecondary,
                dayInSelectionRangeContentColor = TextPrimary,
                dayInSelectionRangeContainerColor = GlassBg
            )
        )
    }
}
