package com.example.routeaggregator.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.routeaggregator.domain.model.FreeSeats
import com.example.routeaggregator.domain.model.RouteItem
import com.example.routeaggregator.domain.model.RoutePriority
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme
import com.example.routeaggregator.util.toDisplayDateTime
import com.example.routeaggregator.util.toDisplayTime
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant

/**
 * Тёмно-жёлтый цвет выбранного маршрута (DarkGoldenrod).
 */
private val SelectedColor = Color(0xFFB8860B)

/**
 * Русская подпись для приоритета маршрута.
 */
private fun RoutePriority.label(): String = when (this) {
    RoutePriority.LOW -> "Низкий"
    RoutePriority.USUAL -> "Обычный"
    RoutePriority.HIGH -> "Высокий"
}

/**
 * Карточка одного маршрута в списке. Сереет, если отправление уже прошло;
 * выбранный маршрут подсвечивается тёмно-жёлтым с галочкой.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteListItem(
    item: RouteItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPast = item.departureDateTime.toInstant(TimeZone.currentSystemDefault()) < Clock.System.now()

    Card(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isPast) 0.5f else 1f),
        colors = CardDefaults.cardColors(
            containerColor = if (item.isSelected) {
                SelectedColor
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (item.isSelected) {
                Color.White
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .fillMaxHeight()
                    .background(Color(item.color))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.routeName,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "В истории поездок",
                            tint = Color.White
                        )
                    }
                }
                Text(
                    text = "Отправление: ${item.departureDateTime.toDisplayDateTime()}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Прибытие: ${item.arrivalDateTime.toDisplayTime()}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Свободных мест: ${item.freeSeats.raw}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Приоритет: ${item.priority.label()}",
                    style = MaterialTheme.typography.bodySmall
                )
                item.transferInfo?.let {
                    Text(
                        text = "Пересадка: $it",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

private fun sampleRouteItem(
    routeName: String = "Екатеринбург → Кировград",
    departureDateTime: LocalDateTime = LocalDateTime(2026, 12, 20, 7, 0),
    arrivalDateTime: LocalDateTime = LocalDateTime(2026, 12, 20, 9, 20),
    isSelected: Boolean = false
) = RouteItem(
    routeName = routeName,
    departureDateTime = departureDateTime,
    arrivalDateTime = arrivalDateTime,
    totalSeats = 45,
    freeSeats = FreeSeats("12"),
    priority = RoutePriority.USUAL,
    color = 0xFF2196F3.toInt(),
    transferInfo = "Невьянск 08:00 - Кировград 08:50",
    isSelected = isSelected
)

@Preview(showBackground = true)
@Composable
private fun RouteListItemPreview() {
    RouteAggregatorTheme {
        RouteListItem(item = sampleRouteItem(), onClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteListItemSelectedPreview() {
    RouteAggregatorTheme {
        RouteListItem(item = sampleRouteItem(isSelected = true), onClick = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteListItemPastPreview() {
    RouteAggregatorTheme {
        RouteListItem(
            item = sampleRouteItem(
                departureDateTime = LocalDateTime(2020, 1, 1, 7, 0),
                arrivalDateTime = LocalDateTime(2020, 1, 1, 9, 20)
            ),
            onClick = {}
        )
    }
}
