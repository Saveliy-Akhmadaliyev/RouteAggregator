package com.example.routeaggregator.ui.edit

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme

/**
 * Предустановленные цвета для быстрого выбора.
 */
val PresetColors = listOf(
    Color(0xFFEF5350), // Красный
    Color(0xFFFF9800), // Оранжевый
    Color(0xFFFFEB3B), // Жёлтый
    Color(0xFF4CAF50), // Зелёный
    Color(0xFF2196F3), // Синий
    Color(0xFF9C27B0), // Фиолетовый
    Color(0xFFF06292), // Розовый
)

/**
 * Радужный градиент, имитирующий палитру на квадратике кастомного цвета.
 */
private val PaletteGradient = listOf(
    Color(0xFFEF5350),
    Color(0xFFFF9800),
    Color(0xFFFFEB3B),
    Color(0xFF4CAF50),
    Color(0xFF2196F3),
    Color(0xFF9C27B0),
)

/** Сторона квадрата цвета. */
private val SquareSize = 40.dp

/**
 * Ряд цветных квадратиков для выбора цвета маршрута.
 *
 * Каждый квадратик «не знает», выбран ли он: о выбранном состоянии ему сообщают
 * параметром, а о нажатии он сообщает наверх колбэком. Последний квадратик —
 * палитра кастомного цвета: по долгому нажатию открывается ColorPicker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorSelector(
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    onOpenColorPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCustomSelected = PresetColors.none { it == selectedColor }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PresetColors.forEach { color ->
            ColorSquare(
                color = color,
                selected = color == selectedColor,
                onClick = { onColorSelected(color) }
            )
        }
        PaletteSquare(
            customColor = selectedColor.takeIf { isCustomSelected },
            selected = isCustomSelected,
            onLongClick = onOpenColorPicker
        )
    }
}

/**
 * Квадрат предустановленного цвета с чёрной рамкой и галочкой на выбранном.
 */
@Composable
private fun ColorSquare(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(SquareSize)
            .background(color)
            .border(1.dp, Color.Black)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            SelectedCheck(background = color)
        }
    }
}

/**
 * Квадрат-«палитра» для кастомного цвета. Показывает либо текущий кастомный цвет,
 * либо радужный градиент (пока выбран один из пресетов). Открывает ColorPicker
 * по долгому нажатию.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PaletteSquare(
    customColor: Color?,
    selected: Boolean,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val background = customColor?.let { color ->
        Modifier.background(color)
    } ?: Modifier.background(Brush.linearGradient(PaletteGradient))

    Box(
        modifier = modifier
            .size(SquareSize)
            .then(background)
            .border(1.dp, Color.Black)
            .combinedClickable(onClick = {}, onLongClick = onLongClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            SelectedCheck(background = customColor ?: Color.White)
        }
    }
}

/**
 * Галочка-индикатор выбранного цвета: контрастный цвет подбирается по яркости фона.
 */
@Composable
private fun SelectedCheck(background: Color) {
    Icon(
        imageVector = Icons.Filled.Check,
        contentDescription = "Выбранный цвет",
        tint = if (background.luminance() > 0.5f) Color.Black else Color.White
    )
}

@Preview(showBackground = true)
@Composable
private fun ColorSelectorPresetPreview() {
    RouteAggregatorTheme {
        ColorSelector(
            selectedColor = PresetColors.first(),
            onColorSelected = {},
            onOpenColorPicker = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ColorSelectorCustomPreview() {
    RouteAggregatorTheme {
        ColorSelector(
            selectedColor = Color(0xFF00BCD4),
            onColorSelected = {},
            onOpenColorPicker = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 200)
@Composable
private fun ColorSelectorLandscapePreview() {
    RouteAggregatorTheme {
        ColorSelector(
            selectedColor = PresetColors.first(),
            onColorSelected = {},
            onOpenColorPicker = {}
        )
    }
}
