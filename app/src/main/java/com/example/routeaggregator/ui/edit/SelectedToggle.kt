package com.example.routeaggregator.ui.edit

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme

/**
 * Переключатель «В истории поездок» (isSelected).
 */
@Composable
fun SelectedToggle(
    isSelected: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = isSelected,
            onCheckedChange = onCheckedChange
        )
        Text(
            text = "В истории поездок",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SelectedTogglePreview() {
    RouteAggregatorTheme {
        SelectedToggle(isSelected = false, onCheckedChange = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun SelectedToggleCheckedPreview() {
    RouteAggregatorTheme {
        SelectedToggle(isSelected = true, onCheckedChange = {})
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 200)
@Composable
private fun SelectedToggleLandscapePreview() {
    RouteAggregatorTheme {
        SelectedToggle(isSelected = true, onCheckedChange = {})
    }
}
