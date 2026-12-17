package com.example.routeaggregator.ui.edit

import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme
import com.example.routeaggregator.util.toDisplayDate
import kotlinx.datetime.Clock

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

/**
 * Кнопка выбора даты поездки с календарным диалогом.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartureDateField(
    departureMillis: Long,
    onDateSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { showDialog = true },
        modifier = modifier
    ) {
        Text("Дата поездки: ${departureMillis.toDisplayDate()}")
    }

    if (showDialog) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = departureMillis
        )

        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let(onDateSelected)
                        showDialog = false
                    }
                ) {
                    Text("ОК")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Отмена")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DepartureDateFieldPreview() {
    RouteAggregatorTheme {
        DepartureDateField(
            departureMillis = Clock.System.now().toEpochMilliseconds(),
            onDateSelected = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun DepartureDateFieldPastPreview() {
    RouteAggregatorTheme {
        DepartureDateField(
            departureMillis = Clock.System.now().toEpochMilliseconds() - DAY_MILLIS,
            onDateSelected = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 200)
@Composable
private fun DepartureDateFieldLandscapePreview() {
    RouteAggregatorTheme {
        DepartureDateField(
            departureMillis = Clock.System.now().toEpochMilliseconds() + DAY_MILLIS,
            onDateSelected = {}
        )
    }
}
