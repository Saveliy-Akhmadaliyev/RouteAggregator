# AGENTS.md

Инструкции для AI-агентов и разработчиков, которые будут работать с этим проектом.

## Что это за проект

Android-приложение на Kotlin: агрегатор маршрутов **Екатеринбург → Кировград** (включая пересадку через Невьянск). Приложение собирает расписание автобусов с `e-traffic.ru` и электричек с `api.svrpk.ru`, приводит данные к доменной модели `RouteItem` и сохраняет их локально.

- **Пакет:** `com.example.routeaggregator`
- **minSdk:** 24, **targetSdk / compileSdk:** 37
- **UI:** Jetpack Compose + Material 3
- **Сборка:** Gradle Kotlin DSL + version catalog (`gradle/libs.versions.toml`)

## Структура и правила размещения кода

```text
com.example.routeaggregator
├── MainActivity.kt          # точка входа: состояние + вызов RouteNavHost
├── data/
│   ├── local/               # кэш на Room (RouteLocalDataSource + room/)
│   ├── remote/<provider>/   # HTTP-клиенты и парсеры источников
│   └── sync/                # оркестрация: RouteSyncService + RouteRepository
├── domain/
│   ├── model/               # иммутабельные модели
│   ├── mapping/             # преобразование BusTrip -> RouteItem
│   ├── serialization/       # ручной JSON для RouteItem
│   └── transfer/            # расписание и расчёт пересадок
├── ui/
│   ├── edit/                # экран создания/редактирования маршрута (+ colorpicker/)
│   ├── navigation/          # Navigation-Compose: RouteNavHost + маршруты
│   ├── screens/             # экраны списка маршрутов и выбора даты
│   └── theme/               # Compose-тема
└── util/                    # общие расширения (даты/время)
```

Правила:

1. **Один основной класс/функция на файл**, имя файла — `PascalCase` и совпадает с именем класса (например, `RouteStorage.kt`).
2. Новый источник данных оформляется как пакет `data/remote/<provider>/` с двумя файлами: `*Client.kt` (сеть) и `*Parser.kt` (разбор).
3. Бизнес-логика не должна находиться в `MainActivity` или в UI-слое. Для оркестрации используйте `data/sync/` (`RouteRepository`, `RouteSyncService`).
4. Доменные модели — только `val`, без изменяемого состояния. Обновление — через `copy()`.
5. Доменный слой не должен импортировать Android-классы, кроме уже существующего `android.graphics.Color` в `RouteItem`. Новые Android-зависимости в `domain` не добавлять.
6. Идентификаторы — на английском, комментарии и пользовательские строки — на русском.
7. Не использовать `!!` при разборе внешних данных. Ошибки парсинга должны возвращать `null`/пустой список, а не ронять приложение.
8. Навигация — через Navigation-Compose (`NavHost`/`NavController`), без отдельных `Activity`. Маршруты описаны в `ui/navigation/RouteNavHost.kt`. Новых зависимостей без необходимости не добавлять (версии — только через `gradle/libs.versions.toml`).

## Ключевой поток данных

```text
MainActivity (RouteAggregatorApp)
  -> RouteRepository.load()                        // чтение сохранённых с диска при старте
  -> RouteRepository.sync(date)                    // по выбору даты на экране DateSelectionScreen
       -> RouteSyncService.sync(date, storage)
            -> SvrpkClient.fetchAllTrains(date)     // Финисты + электрички
            -> ETrafficClient.fetchScheduleHtml(...) // автобусы
            -> ETrafficParser.parseDirectTrips(html)
            -> BusTrip.toRouteItem(destination, date) // детерминированный uid + расчёт пересадки
            -> merge по uid (сохраняет isSelected/color/priority)
            -> RoomRouteLocalDataSource.saveAll() (запись в Room)
  -> RouteRepository.save(item) / remove(uid)      // правки из экрана RouteEditScreen
```

- `RouteItem.uid` — **детерминированный**: `"<RouteParams.name>|<routeName>|<departureDateTime>"`, вычисляется в `BusTripMapper.toRouteItem` при синхронизации. При редактировании uid **не меняется** (`copy()` без передачи uid), поэтому повторная синхронизация той же даты не плодит дубли.
- При повторной синхронизации сохраняются пользовательские пометки `isSelected` / `color` / `priority`; `routeName` и `departureDateTime` обновляются из источника.
- `TransferPlanner` закладывает **+10 минут** на переход с поезда и **−20 минут** для проходящего автобуса.
- Часовой пояс расчётов — `UTC` (так было в исходной логике), для API Свердловской области используется `Asia/Yekaterinburg`.
- Кэш `RoomRouteLocalDataSource` лениво удаляет рейсы, отправление которых прошло более 15 минут назад, кроме `isSelected == true`.

## Архитектура главного экрана (однонаправленный поток)

Главный экран (`RouteListScreen`) построен по схеме **State → Action → Reducer → Service → Action → Reducer**. Любой новый экран, у которого есть загрузка или правка данных, строится по этому же образцу.

```text
Представление (RouteNavHost, RouteListScreen)
   │  событие пользователя → onAction(...) / dispatch(Action)
   ▼
RouteListStore (держит state, маршрутизирует эффекты)
   │  reduce(state, action)
   ▼
RouteListReducer (чистая функция: State + Action → State)
   │  ответ хранилища → новое Action
   ▼
RouteEffectHandler (интерфейс сервиса; реализация — RouteRepositoryEffectHandler)
   ▼
RouteRepository → RoomRouteLocalDataSource / RouteSyncService
```

Файлы (пакет `ui/screens`, один класс на файл):

- `RouteListState.kt` — `data class RouteListState`, единственное место правды о главном экране (содержит `inFlightSyncId` для защиты от гонки).
- `RouteListAction.kt` — `sealed class RouteListAction`: намерения пользователя + ответы хранилища.
- `RouteListReducer.kt` — `fun reduce(state, action): RouteListState`, чистая функция.
- `RouteListStore.kt` — держатель состояния: `dispatch()` + запуск эффектов.
- `RouteEffectHandler.kt` — интерфейс сервиса (нужен для подмены в тестах).
- `RouteRepositoryEffectHandler.kt` — реализация поверх `RouteRepository`.

Правила:

1. **Все изменения состояния — только через `reduce`.** В представлении нет прямых присваиваний в состояние и нет походов за данными — только `onAction(...)` / `dispatch(...)`.
2. **В `when` по действиям в reducer'е нет ветки `else`** — компилятор напоминает о необработанных случаях.
3. **Данные читаются/пишутся только в сервисе** (`RouteEffectHandler`), результат возвращается новым действием. Сервис получает зависимости через конструктор.
4. **Зависимости собирает `di/AppContainer`** (конструкторная инъекция). В коде не должно остаться конструкторов с параметрами по умолчанию вида `= SomethingImpl()`.
5. **Reducer тестируется без Android и без реального хранилища** (unit-тесты в `app/src/test/`); гонку проверяют фейковым `RouteEffectHandler` с задержкой.
6. **Защита от гонки**: у `RouteListState` есть `inFlightSyncId`; ответы `Synced`/`SyncFailed` с `requestId != inFlightSyncId` игнорируются в reducer'е. Новые асинхронные операции нумеруются так же.

## Экраны

Граф навигации (Navigation-Compose, `ui/navigation/RouteNavHost.kt`): `"list"` (стартовый) → `"edit?uid={uid}"` (пустой `uid` = новый маршрут), `"date"` (выбор даты), `"colorPicker"` (выбор цвета, анимация снизу).

- `ui/screens/DateSelectionScreen` — выбор даты поездки (календарь), запускает синхронизацию.
- `ui/screens/RouteListScreen` — список маршрутов с состояниями загрузки / ошибки (retry) / пусто; FAB «+», свайп-удаление со Snackbar «Отменить».
- `ui/screens/RouteListItem` — карточка маршрута: время, места, пересадка, приоритет, цветовая полоска; сереет, если отправление прошло; подсвечивается тёмно-жёлтым, если `isSelected`.
- `ui/edit/RouteEditScreen` — создание/редактирование маршрута (`RouteCard`, `RouteNameField`, `DepartureDateField`, `SelectedToggle`, `ColorSelector`, `PrioritySelector`, `colorpicker/ColorPicker`); цвет маршрута поднят наверх и живёт в корне.

## Сборка и проверки

```bash
./gradlew assembleDebug   # сборка
./gradlew test            # unit-тесты
./gradlew lint            # lint
```

- `local.properties` содержит локальный путь к Android SDK и **не коммитится**.
- Перед добавлением зависимости обновляйте `gradle/libs.versions.toml`, а не пишите версию напрямую в `app/build.gradle.kts`.
- Плагин `kotlin-serialization` должен использовать ту же версию Kotlin, что и проект (`kotlin` в version catalog).
- Для сетевых запросов уже добавлено разрешение `android.permission.INTERNET`.

## Тестирование

- Unit-тесты размещайте в `app/src/test/java/com/example/routeaggregator/`.
- Парсеры и мапперы тестируйте на сохранённых HTML/JSON-фикстурах, без реальных сетевых запросов.
- Для `RouteItemJson` полезен круговой тест: `parseRouteItem(item.json) == item`.
- Инструментальные тесты — в `app/src/androidTest/`.

## Ограничения и следующие шаги

- ViewModel-слоя нет: состояние живёт в composable и перечитывается из файла. При необходимости добавить `lifecycle-viewmodel-compose` + Repository-паттерн уже частично есть (`RouteRepository`).
- Правки `routeName` и `departureDateTime` при повторной синхронизации перетираются источником (сохраняются только `isSelected`/`color`/`priority`). При необходимости добавить `routeName` в список сохраняемых полей merge.
- `ScheduleStorage` и `ETrafficClient.fetchActualRacesHtml` сейчас не используются в основном потоке, но сохранены как рабочие альтернативы.
- Не коммитить: `local.properties`, `build/`, `.gradle/`, `.kotlin/`, `.idea/workspace.xml`, ключи и keystore-файлы.

## Идеи для развития (не реализовано)

- Каждому виду транспорта свой цвет (автобус / электричка / финист).
- Сортировка маршрутов по времени в дороге и по времени отправления.
- Фильтры по времени отправления из Екатеринбурга и по времени прибытия в Кировград.
