package com.example.routeaggregator.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme
import kotlinx.datetime.Clock

/**
 * Экран выбора даты поездки с календарём.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateSelectionScreen(
    initialSelectedDateMillis: Long,
    onConfirm: (Long) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialSelectedDateMillis
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Выбор даты поездки",
            style = MaterialTheme.typography.titleLarge
        )
        DatePicker(
            state = datePickerState,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f)
            ) {
                Text("Отмена")
            }
            Button(
                onClick = { datePickerState.selectedDateMillis?.let(onConfirm) },
                modifier = Modifier.weight(1f)
            ) {
                Text("Загрузить")
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DateSelectionScreenPreview() {
    RouteAggregatorTheme {
        DateSelectionScreen(
            initialSelectedDateMillis = Clock.System.now().toEpochMilliseconds(),
            onConfirm = {},
            onCancel = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 420)
@Composable
private fun DateSelectionScreenLandscapePreview() {
    RouteAggregatorTheme {
        DateSelectionScreen(
            initialSelectedDateMillis = Clock.System.now().toEpochMilliseconds(),
            onConfirm = {},
            onCancel = {}
        )
    }
}
