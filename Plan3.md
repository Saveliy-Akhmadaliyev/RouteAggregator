# Plan3.md — План развития: цвета транспорта, сортировка и фильтры

План пошаговой реализации четырёх идей из раздела «Идеи для развития» в `AGENTS.md`
плюс четвёртая идея про «красную карточку» при малом остатке билетов.

Всё делается в рамках уже принятой архитектуры однонаправленного потока
(`State → Action → Reducer → Service → Action → Reducer`, см. `AGENTS.md` →
«Архитектура главного экрана»): новые признаки — это поля `RouteListState`,
новые действия — подклассы `RouteListAction`, ветки — в `RouteListReducer`,
а визуальные решения (серый/красный) — производные функции в представлении,
которые не трогают состояние напрямую.

---

## Идея 1. Свой цвет каждому виду транспорта

**Правило:**
- прямой автобус (Кировград) — синий;
- транзитный автобус (через Невьянск) — зелёный, а если в `routeName` есть слово «Южный» — тёмно-зелёный;
- «Финист» — красный;
- простая электричка — белый.

### 1.1. Новая доменная модель `TransportType`

Новый файл `domain/model/TransportType.kt`:

```kotlin
enum class TransportType {
    DIRECT_BUS,   // прямой автобус до Кировграда
    TRANSIT_BUS,  // автобус с пересадкой через Невьянск
    FINIST,       // скоростной поезд «Финист»
    ELECTRIC,     // обычная пригородная электричка
    MANUAL        // маршрут, созданный пользователем через «+» (без авто-цвета)
}

fun TransportType.defaultColor(routeName: String): Int = when (this) {
    DIRECT_BUS  -> 0xFF2196F3.toInt()                                   // синий
    TRANSIT_BUS -> if (routeName.contains("Южный", ignoreCase = true))
                       0xFF2E7D32.toInt() else 0xFF4CAF50.toInt()      // тёмно-/зелёный
    FINIST      -> 0xFFEF5350.toInt()                                   // красный
    ELECTRIC    -> 0xFFFFFFFF.toInt()                                   // белый
    MANUAL      -> 0xFFFFFFFF.toInt()                                   // без авто-цвета
}
```

Цвета — это `Int`-литералы ARGB, без `android.graphics.Color`, поэтому правило 5
AGENTS.md (без новых Android-зависимостей в `domain`) не нарушается.

### 1.2. Поле в `RouteItem`

Добавить `val transportType: TransportType = TransportType.MANUAL` в
`domain/model/RouteItem.kt`.

### 1.3. Вывод типа в маппере

В `domain/mapping/BusTripMapper.kt` (`BusTrip.toRouteItem(cityParams, targetDate)`)
вычислить тип по `cityParams` + `routeName`:

- `RouteParams.KIROVGRAD` → `DIRECT_BUS`;
- `RouteParams.NEVIANSK_B` → `TRANSIT_BUS`;
- `RouteParams.NEVIANSK_T` → `if (routeName.startsWith("Финист")) FINIST else ELECTRIC`.

Тип кладётся в `RouteItem` при создании. Повторная синхронизация пере-выводит тип
из источника (это факт источника, как `routeName`), поэтому в merge его отдельно
сохранять не нужно.

### 1.4. `RouteItemJson.kt` — ДА, менять нужно

**Моё мнение: изменения в `RouteItemJson.kt` обязательны.**

Причины:
1. `transportType` — новое поле `RouteItem`; без сериализации оно после перезапуска
   приложения потеряется (станет `MANUAL`), и авто-цвет исчезнет.
2. Выводить тип «на лету» из `uid`/`routeName` ненадёжно: у созданных через «+»
   маршрутов `uid` случайный (`UUID`), а «Финист»/«Южный» — магические строки.
   Явное поле надёжнее.

Что менять:
- `RouteItemJson.kt`: добавить `KEY_TRANSPORT_TYPE = "transportType"`;
  в `RouteItem.json` писать `put(KEY_TRANSPORT_TYPE, transportType.name)` (можно
  пропускать `MANUAL`, как сейчас пропускают `color == WHITE`);
- в `parseRouteItem` читать с фолбэком: если ключа нет (старые сохранённые файлы) —
  вывести тип из `uid` (префикс `KIROVGRAD|`/`NEVIANSK_B|`/`NEVIANSK_T|`) и из
  `routeName` («Финист»/«Электричка»), иначе `MANUAL`. Без `!!`, ошибки → `null`
  (как уже принято).

### 1.5. Отображение в `RouteListItem`

Левая цветовая полоска сейчас `Color(item.color)`. Заменить на авто-цвет, оставив
пользовательский цвет как override:

```kotlin
val stripColor = if (item.color != Color.WHITE.toArgb())
    Color(item.color)                                     // пользовательский override
else
    Color(item.transportType.defaultColor(item.routeName)) // авто-цвет по транспорту
```

`ColorSelector`/`ColorPicker` в `RouteEditScreen` не трогаем — они остаются как
ручной override. (Если решим убрать ручной выбор цвета вообще — тогда удаляем
`ColorSelector` и поле `color`, но это отдельное решение, по умолчанию НЕ делаем.)

### 1.6. Шаги

1. `domain/model/TransportType.kt` — enum + `defaultColor()`.
2. `domain/model/RouteItem.kt` — поле `transportType`.
3. `domain/mapping/BusTripMapper.kt` — вывод типа.
4. `domain/serialization/RouteItemJson.kt` — ключ + запись + разбор с фолбэком.
5. `ui/screens/RouteListItem.kt` — полоска = авто-цвет с override.
6. Unit-тесты: `TransportType.defaultColor` (все 5 веток + «Южный»), круговой тест
   `parseRouteItem(item.json) == item` для нового поля.

---

## Идея 2. Сортировка (по времени отправления / по времени в дороге)

**Правило:** пользователь выбирает режим сортировки списка маршрутов.

### 2.1. Состояние и действие

- `ui/screens/RouteListState.kt`: поле `sortMode: SortMode = SortMode.NONE`.
- Новый файл `ui/screens/SortMode.kt` (или положить enum в `RouteListState.kt`):

```kotlin
enum class SortMode { NONE, BY_DEPARTURE, BY_DURATION }
```

- `ui/screens/RouteListAction.kt`: `data class SortModeSelected(val mode: SortMode)`.
- `ui/screens/RouteListReducer.kt`: ветка `is SortModeSelected -> state.copy(sortMode = action.mode)`.

### 2.2. Длительность в дороге

Чистая функция (например, в `ui/screens/` или `domain/`): время в дороге =
`arrivalDateTime - departureDateTime`. Считать через `Instant` в `TimeZone.UTC`
(как в `TransferPlanner`), потому что пересадка может уводить на следующий день.
Итог — `Duration` или минуты.

### 2.3. Производный список (не дублируем состояние)

Сортировка — производная от `routes` + `sortMode`, её НЕ храним отдельно. Чистая
функция:

```kotlin
fun sortedRoutes(state: RouteListState): List<RouteItem> = when (state.sortMode) {
    SortMode.NONE -> state.routes
    SortMode.BY_DEPARTURE -> state.routes.sortedBy { it.departureDateTime }
    SortMode.BY_DURATION -> state.routes.sortedBy { it.travelDuration() }
}
```

`RouteNavHost` передаёт в `RouteListScreen` уже `sortedRoutes(state)` — представление
остаётся «глупым», состояние одно, редюсер не разрастается.

### 2.4. UI

В `RouteListScreen` (в `TopAppBar` или над списком) — переключатель/меню сортировки,
который вызывает `onSortModeSelected(mode)`. В `RouteNavHost` — проброс
`onAction(SortModeSelected(mode))`.

### 2.5. Шаги

1. `SortMode` + поле в `RouteListState`.
2. `SortModeSelected` в `RouteListAction` + ветка в `RouteListReducer`.
3. `travelDuration()` + `sortedRoutes()`.
4. UI-контрол в `RouteListScreen` + проброс в `RouteNavHost`.
5. Unit-тест: `sortedRoutes` для трёх режимов; тест reducer на `SortModeSelected`.

---

## Идея 3. Фильтры по времени + серый при отсутствии билетов

**Правило:** два фильтра — по времени отправления из Екатеринбурга и по времени
прибытия в Кировград. Отдельно: если на рейс не осталось билетов — карточка сереет
как уже отбывший рейс.

### 3.1. Состояние и действия

- `RouteListState`: `departureFromMillis: Long? = null` и `arrivalUntilMillis: Long? = null`.
- `RouteListAction`:
  - `data class DepartureFromChanged(val millis: Long?)`
  - `data class ArrivalUntilChanged(val millis: Long?)`
- `RouteListReducer`: две ветки, `state.copy(departureFromMillis = ..., ...)`.

### 3.2. Производный список (вместе с сортировкой)

Расширить функцию из идеи 2 до `displayedRoutes(state)`:

```kotlin
state.routes
    .filter { state.departureFromMillis == null || it.departureEpochMillis >= state.departureFromMillis }
    .filter { state.arrivalUntilMillis == null || it.arrivalEpochMillis <= state.arrivalUntilMillis }
    .let { sort(it, state.sortMode) }
```

Сравнение по `epochMillis` (UTC) — нужны маленькие helper'ы
`RouteItem.departureEpochMillis`/`arrivalEpochMillis` (или считать на месте).

### 3.3. Серый при отсутствии билетов (view, без состояния)

В `ui/screens/RouteListItem.kt` уже есть логика `isPast` (отправление прошло → серый
`Modifier.alpha(0.5f)`). Добавить к ней условие «нет билетов»:

```kotlin
val soldOut = item.freeSeats.minSeats() <= 0   // 0 или «свободных мест нет»
val greyed = isPast || soldOut
```

`FreeSeats.minSeats()` уже есть (`"0"`, `"25+"` → для «25+» вернёт 25, поэтому
`soldOut` лучше считать как `item.freeSeats.raw == "0"` или `minSeats() == 0` — уточнить
на тестах). Это чистая производная от модели, состояние не трогает.

### 3.4. UI фильтров

Два тайм-пикера (или пара `Slider`) над списком/в меню; диспатчат
`DepartureFromChanged`/`ArrivalUntilChanged`. `Material3` `TimePicker` уже доступен
(новых зависимостей не добавляем).

### 3.5. Шаги

1. Поля + действия + ветки reducer.
2. Helper'ы `epochMillis` и `displayedRoutes()` (сортировка + фильтры).
3. UI-контролы + проброс.
4. `RouteListItem`: условие `soldOut` → серый.
5. Unit-тесты: фильтрация по обеим границам, `soldOut` на `"0"`/`"25+"`.

---

## Идея 4. Красная карточка при малом остатке билетов

**Правило:**
- автобус: осталось 1–5 билетов → вся карточка краснеет;
- электричка: осталось 1–50 билетов → вся карточка краснеет.
  («Как если бы создал через „+“» — просто красный акцент; отдельной связи с
  созданием маршрута нет.)

### 4.1. Зависимость от идеи 1

Нужен `TransportType` (отличить автобус от электрички), поэтому **идея 4 делается
после идеи 1**. «Финист» пользователь не упомянул — предложение: применять правило
электрички (1–50) или исключить; уточнить.

### 4.2. Логика порога (чистая функция)

```kotlin
fun RouteItem.isLowSeats(): Boolean {
    val free = freeSeats.minSeats()
    return when (transportType) {
        TransportType.DIRECT_BUS, TransportType.TRANSIT_BUS -> free in 1..5
        TransportType.ELECTRIC -> free in 1..50
        TransportType.FINIST, TransportType.MANUAL -> false  // уточнить
    }
}
```

Положить в `domain` (чистая функция от модели) или рядом с UI — но без Android.

### 4.3. Отображение

В `RouteListItem` покрасить весь фон карточки в красный, когда `item.isLowSeats()`
(приоритет ниже, чем `isSelected`-жёлтый? уточнить порядок приоритетов подсветок:
`isPast`/`soldOut` → серый, `isSelected` → тёмно-жёлтый, `isLowSeats` → красный).
Сейчас фон карточки выбирается в `CardDefaults.cardColors(containerColor = ...)`;
добавить ветку.

### 4.4. Шаги

1. `isLowSeats()` (после идеи 1).
2. `RouteListItem`: ветка `containerColor = красный` при `isLowSeats()`.
3. Unit-тесты порогов: автобус 1/5/6, электричка 1/50/51, «0» (это уже серый из
   идеи 3 — приоритет серого над красным).

---

## Порядок реализации и проверка

1. **Идея 1** (TransportType + цвет) — фундамент для идей 4 и частично 1.
2. **Идея 3** (серый при 0 билетов) — не зависит от 1, можно параллельно.
3. **Идея 2** (сортировка) — независимая.
4. **Идея 4** (красный при малом остатке) — после идеи 1.

После каждого шага: `./gradlew test` (unit-тесты reducer/домена/маппера/JSON без
эмулятора) и `./gradlew assembleDebug`. UI-состояния проверять `@Preview`-ами
(`RouteListItem` для каждого цвета/серого/красного).

### Чек-лист соответствия архитектуре

- [ ] Новые критерии списка — поля `RouteListState`, изменения — через `reduce`, ветка `else` не появляется.
- [ ] Фильтры/сортировка — производная `displayedRoutes(state)`, состояние не дублируется.
- [ ] Серый/красный/цвет — производные функции от `RouteItem`, без присваиваний в состояние.
- [ ] `TransportType` добавлен в `RouteItemJson` (запись + разбор с фолбэком для старых файлов).
- [ ] Без `!!`, без новых Android-зависимостей в `domain` (цвета — `Int`-литералы ARGB).
- [ ] Новые зависимости — только через `gradle/libs.versions.toml` (по возможности не нужны).
