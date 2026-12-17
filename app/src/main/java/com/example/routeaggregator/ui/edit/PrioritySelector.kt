package com.example.routeaggregator.ui.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.routeaggregator.domain.model.RoutePriority
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme

/**
 * Русская подпись для приоритета маршрута.
 */
private fun RoutePriority.label(): String = when (this) {
    RoutePriority.LOW -> "Низкий"
    RoutePriority.USUAL -> "Обычный"
    RoutePriority.HIGH -> "Высокий"
}

/**
 * Выбор приоритета маршрута: три чипа LOW / USUAL / HIGH.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrioritySelector(
    selectedPriority: RoutePriority,
    onPrioritySelected: (RoutePriority) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RoutePriority.entries.forEach { priority ->
            FilterChip(
                selected = priority == selectedPriority,
                onClick = { onPrioritySelected(priority) },
                label = { Text(priority.label()) }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PrioritySelectorPreview() {
    RouteAggregatorTheme {
        PrioritySelector(
            selectedPriority = RoutePriority.USUAL,
            onPrioritySelected = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PrioritySelectorLowPreview() {
    RouteAggregatorTheme {
        PrioritySelector(
            selectedPriority = RoutePriority.LOW,
            onPrioritySelected = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PrioritySelectorHighPreview() {
    RouteAggregatorTheme {
        PrioritySelector(
            selectedPriority = RoutePriority.HIGH,
            onPrioritySelected = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 200)
@Composable
private fun PrioritySelectorLandscapePreview() {
    RouteAggregatorTheme {
        PrioritySelector(
            selectedPriority = RoutePriority.USUAL,
            onPrioritySelected = {}
        )
    }
}
