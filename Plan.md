# Plan.md — ДЗ3: экран редактирования маршрута

## Маппинг (ToDo → наш маршрут)
- экран редактирования дела → экран редактирования `RouteItem`
- текст дела → `routeName` (растущее поле)
- дедлайн → **дата поездки** (календарь, усложнение 1)
- флаг «сделано» → `isSelected` (семантика «история поездок», модель **не трогаем**)
- «карточка сереет» → карточка сереет, если момент отправления уже прошёл (`departureDateTime < now`)
- выбранный маршрут (`isSelected == true`) → цвет **тёмно-жёлтый** `0xFFB8860B` (DarkGoldenrod)
- выбор цвета + ColorPicker → поле `color`
- важность → `RoutePriority` (LOW / USUAL / HIGH)

## Файлы (все в `ui/edit/`, один компонент на файл, PascalCase)
```
ui/edit/
├── RouteEditScreen.kt      # контейнер: состояние (rememberSaveable) + @Preview
├── RouteCard.kt            # карточка маршрута (сереет / тёмно-жёлтый)
├── RouteNameField.kt       # растущее текстовое поле
├── DepartureDateField.kt   # кнопка даты + DatePickerDialog
├── SelectedToggle.kt       # чекбокс isSelected («история поездок»)
├── ColorSelector.kt        # ряд цветных квадратиков (усложнение 2)
├── PrioritySelector.kt     # 3 варианта RoutePriority
└── colorpicker/
    └── ColorPicker.kt      # отчуждаемый ColorPicker (усложнение 3)
```

## Состояние (живёт в `RouteEditScreen`, всё через rememberSaveable)
- `routeName: String`
- `departureMillis: Long` (epoch — чтобы пережило поворот)
- `isSelected: Boolean`
- `priority: String` (имя RoutePriority)
- `customColor: Long` (ARGB) — кастомный цвет из ColorPicker
- `showColorPicker: Boolean`

Каждый дочерний блок получает значение + колбэк (подъём состояния). Квадратик/чекбокс «не знает», выбран ли, — ему сообщают параметром.

## Шаги
1. **RouteEditScreen** — `Scaffold`, `Column` с `verticalScroll` + `imePadding()`. Держит всё состояние выше. Показывает `RouteCard` + все поля.
2. **RouteNameField** — `TextField` с `minLines = 1`, без `maxLines`, `Modifier.heightIn(min = 56.dp)`: растёт по содержимому с минимальной высотой.
3. **DepartureDateField** — `OutlinedButton` с подписью выбранной даты; открывает `DatePickerDialog` + `rememberDatePickerState(initialSelectedDateMillis = departureMillis)`; выбор сохраняется в `departureMillis`.
4. **SelectedToggle** — `Checkbox` + подпись «В истории поездок»; привязан к `isSelected`.
5. **RouteCard** — показывает `routeName` + дату поездки. Состояния:
   - `departureMillis < Clock.System.now()` → сереет (`Modifier.alpha(0.5f)` + приглушённые цвета);
   - `isSelected` → тёмно-жёлтый `Color(0xFFB8860B)`.
6. **ColorSelector** — список предустановленных цветов, `forEach`; `Box` 40.dp: фон = цвет, чёрная рамка, галочка (`Icon` Check) на выбранном. Плюс квадратик-«палитра» → по `combinedClickable`/долгому нажатию `showColorPicker = true`.
7. **PrioritySelector** — 3 варианта `RoutePriority` (чипы/радио): LOW, USUAL, HIGH.
8. **ColorPicker** (`colorpicker/ColorPicker.kt`) — отчуждаемый `@Composable(color: Color, onColorChange: (Color) -> Unit)`, рисуется в `@Preview` **без заглушек**. Состав: квадрат текущего цвета слева-вверху со скруглением (`RoundedCornerShape`), ползунок яркости (влияет и на цвет, и на градиент), градиентная палитра с «прицелом», залитым текущим цветом, кнопка подтверждения. Движение пальца меняет цвет непрерывно.
9. **Сохранение кастомного цвета** — `customColor` хранится через `rememberSaveable` в `RouteEditScreen` (родителе, который остаётся в композиции), чтобы пережить и уход на экран ColorPicker/возврат, и поворот. ColorPicker сам ничего не хранит.
10. **@Preview** на каждую функцию: длинный текст, пустое значение, `isSelected = true`, прошедшая дата (серый), плюс альбомная ориентация/крупный экран.

## Правила и ловушки
- **НЕ скачивать `.gradle`**: стоит симлинк на кеш Windows. Если `./gradlew` тянет зависимости / падает — **остановиться** (токенов мало), проверку делаем через `@Preview`.
- Новых зависимостей не добавлять: `DatePicker`/`DatePickerDialog` уже в Material3 (BOM 2026.02.01). Если что-то нужно — только через `gradle/libs.versions.toml`.
- Без бизнес-логики в `ui/`; только UI-состояние.
- Идентификаторы — на английском, комментарии/строки — на русском. Без `!!`.
- Цвет в состоянии храним как `Long`, в Compose конвертируем `Color(long)`.
