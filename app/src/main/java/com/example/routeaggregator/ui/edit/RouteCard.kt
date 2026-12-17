package com.example.routeaggregator.ui.edit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme
import com.example.routeaggregator.util.toDisplayDate
import kotlinx.datetime.Clock

/**
 * Тёмно-жёлтый цвет выбранного маршрута (DarkGoldenrod).
 */
private val SelectedColor = Color(0xFFB8860B)

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

/**
 * Карточка маршрута: название и дата поездки.
 *
 * Сереет, если момент отправления уже прошёл; выбранный маршрут
 * подсвечивается тёмно-жёлтым.
 */
@Composable
fun RouteCard(
    routeName: String,
    departureMillis: Long,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val now = Clock.System.now().toEpochMilliseconds()
    val isPast = departureMillis < now

    val containerColor = if (isSelected) {
        SelectedColor
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isSelected) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (isPast) 0.5f else 1f),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = routeName,
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "Дата поездки: ${departureMillis.toDisplayDate()}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteCardPreview() {
    RouteAggregatorTheme {
        RouteCard(
            routeName = "Екатеринбург → Кировград (через Невьянск)",
            departureMillis = Clock.System.now().toEpochMilliseconds() + DAY_MILLIS,
            isSelected = false
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteCardSelectedPreview() {
    RouteAggregatorTheme {
        RouteCard(
            routeName = "Выбранный маршрут",
            departureMillis = Clock.System.now().toEpochMilliseconds() + DAY_MILLIS,
            isSelected = true
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteCardPastPreview() {
    RouteAggregatorTheme {
        RouteCard(
            routeName = "Прошедший маршрут",
            departureMillis = Clock.System.now().toEpochMilliseconds() - DAY_MILLIS,
            isSelected = false
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteCardEmptyPreview() {
    RouteAggregatorTheme {
        RouteCard(
            routeName = "",
            departureMillis = Clock.System.now().toEpochMilliseconds() + DAY_MILLIS,
            isSelected = false
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 200)
@Composable
private fun RouteCardLandscapePreview() {
    RouteAggregatorTheme {
        RouteCard(
            routeName = "Екатеринбург → Кировград (через Невьянск)",
            departureMillis = Clock.System.now().toEpochMilliseconds() + DAY_MILLIS,
            isSelected = true
        )
    }
}
