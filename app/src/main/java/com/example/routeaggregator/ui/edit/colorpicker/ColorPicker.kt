package com.example.routeaggregator.ui.edit.colorpicker

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme
import kotlin.math.abs

/**
 * Представление цвета в модели HSV (оттенок / насыщенность / яркость).
 */
private data class Hsv(val hue: Float, val saturation: Float, val value: Float)

/**
 * Отчуждаемый компонент выбора цвета.
 *
 * Принимает текущий цвет параметром [color] и отдаёт изменения колбэком
 * [onColorChange]. Сам ничего не хранит — состояние живёт в родителе, поэтому
 * выбранный цвет переживает и уход с экрана, и поворот устройства.
 *
 * Состав: квадрат текущего цвета со скруглением, ползунок яркости (влияет и на
 * квадрат, и на градиент), градиентная палитра с прицелом, кнопка подтверждения.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ColorPicker(
    color: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier,
    onConfirm: () -> Unit = {}
) {
    val hsv = color.toHsv()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Квадрат текущего цвета со скруглёнными углами.
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(color, RoundedCornerShape(12.dp))
                    .border(1.dp, Color.Black, RoundedCornerShape(12.dp))
            )
            // Ползунок яркости: меняет и квадрат, и градиент палитры ниже.
            Slider(
                value = hsv.value,
                onValueChange = { value ->
                    onColorChange(hsv.copy(value = value).toColor())
                },
                modifier = Modifier.weight(1f)
            )
        }

        // Градиентная палитра (оттенок по вертикали, насыщенность по горизонтали).
        HueSaturationPalette(
            color = color,
            onColorChange = onColorChange,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 220.dp)
        )

        // Кнопка подтверждения выбора.
        Button(
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Готово")
        }
    }
}

/**
 * Градиентная палитра: оттенок по вертикали, насыщенность по горизонтали,
 * яркость задаётся ползунком родителя. Прицел залит текущим цветом и управляется
 * пальцем — цвет меняется непрерывно при перемещении.
 */
@Composable
private fun HueSaturationPalette(
    color: Color,
    onColorChange: (Color) -> Unit,
    modifier: Modifier = Modifier
) {
    val hsv = color.toHsv()
    val brightness = hsv.value

    // Долгоживущий обработчик жестов читает актуальные значения через State.
    val currentOnColorChange by rememberUpdatedState(onColorChange)
    val currentBrightness by rememberUpdatedState(brightness)

    // Оттенок по вертикали при полной насыщенности и текущей яркости.
    val hueColors = List(13) { i ->
        Hsv(i * 360f / 12f, 1f, brightness).toColor()
    }

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .pointerInput(Unit) {
                fun emitColor(position: Offset) {
                    val saturation = (position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    val hue = (position.y / size.height.toFloat()).coerceIn(0f, 1f) * 360f
                    currentOnColorChange(Hsv(hue, saturation, currentBrightness).toColor())
                }

                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    emitColor(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: break
                        if (!change.pressed) break
                        emitColor(change.position)
                        change.consume()
                    }
                }
            }
    ) {
        // Базовый градиент оттенка.
        drawRect(Brush.verticalGradient(hueColors))
        // Наложение насыщенности: белый слева → полностью насыщенный справа.
        drawRect(Brush.horizontalGradient(listOf(Color.White, Color.Transparent)))

        // Прицел, залитый текущим цветом, с чёрной обводкой.
        val center = Offset(
            x = hsv.saturation * size.width,
            y = hsv.hue / 360f * size.height
        )
        val radius = 12.dp.toPx()
        drawCircle(color = color, radius = radius, center = center)
        drawCircle(
            color = Color.Black,
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

/** Перевод sRGB → HSV. */
private fun Color.toHsv(): Hsv {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val delta = max - min

    val value = max
    val saturation = if (max == 0f) 0f else delta / max
    val rawHue = when {
        delta == 0f -> 0f
        max == red -> 60f * (((green - blue) / delta) % 6f)
        max == green -> 60f * (((blue - red) / delta) + 2f)
        else -> 60f * (((red - green) / delta) + 4f)
    }
    val hue = ((rawHue % 360f) + 360f) % 360f
    return Hsv(hue, saturation, value)
}

/** Перевод HSV → sRGB. */
private fun Hsv.toColor(): Color {
    val h = hue % 360f
    val c = value * saturation
    val x = c * (1f - abs((h / 60f) % 2f - 1f))
    val m = value - c

    val (r, g, b) = when {
        h < 60f -> Triple(c, x, 0f)
        h < 120f -> Triple(x, c, 0f)
        h < 180f -> Triple(0f, c, x)
        h < 240f -> Triple(0f, x, c)
        h < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    return Color(r + m, g + m, b + m)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ColorPickerPreview() {
    RouteAggregatorTheme {
        ColorPicker(
            color = Color(0xFF2196F3),
            onColorChange = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ColorPickerRedPreview() {
    RouteAggregatorTheme {
        ColorPicker(
            color = Color(0xFFEF5350),
            onColorChange = {}
        )
    }
}

@Preview(showBackground = true, widthDp = 840, heightDp = 420)
@Composable
private fun ColorPickerLandscapePreview() {
    RouteAggregatorTheme {
        ColorPicker(
            color = Color(0xFF2196F3),
            onColorChange = {}
        )
    }
}
