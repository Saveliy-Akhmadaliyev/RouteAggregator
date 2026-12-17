package com.example.routeaggregator.ui.edit

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.routeaggregator.ui.theme.RouteAggregatorTheme

/**
 * Растущее по содержимому поле названия маршрута с минимальной высотой.
 *
 * Подтягивает в видимую область нижнюю строку поля (там, где курсор), а не
 * всё поле целиком: и при фокусе (открытии клавиатуры), и при росте
 * содержимого. Иначе текст прячется под клавиатурой.
 */
@Composable
fun RouteNameField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    var fieldHeight by remember { mutableIntStateOf(0) }
    var isFocused by remember { mutableStateOf(false) }

    // Ключ — фокус и высота поля. Высота обновляется уже после компоновки
    // (onSizeChanged), поэтому скроллим по актуальным границам. Целимся в нижнюю
    // строку поля (курсор), чтобы поле не «упиралось» верхом в экран.
    LaunchedEffect(isFocused, fieldHeight) {
        if (fieldHeight == 0) return@LaunchedEffect
        if (isFocused) {
            val bottom = fieldHeight.toFloat()
            val top = (bottom - 1f).coerceAtLeast(0f)
            bringIntoViewRequester.bringIntoView(Rect(left = 0f, top = top, right = 1f, bottom = bottom))
        }
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .onSizeChanged { fieldHeight = it.height }
            .onFocusChanged { isFocused = it.isFocused }
            .bringIntoViewRequester(bringIntoViewRequester),
        label = { Text("Название маршрута") },
        minLines = 1,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Default
        )
    )
}

@Preview(showBackground = true)
@Composable
private fun RouteNameFieldEmptyPreview() {
    RouteAggregatorTheme {
        RouteNameField(value = "", onValueChange = {})
    }
}

@Preview(showBackground = true)
@Composable
private fun RouteNameFieldLongPreview() {
    RouteAggregatorTheme {
        RouteNameField(
            value = "Очень длинное название маршрута, которое не помещается в одну строку и должно переноситься на несколько строк по мере набора текста",
            onValueChange = {}
        )
    }
}
