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
├── MainActivity.kt          # точка входа, Compose-экран
├── data/
│   ├── local/               # файловое хранилище
│   ├── remote/<provider>/   # HTTP-клиенты и парсеры источников
│   └── sync/                # оркестрация загрузки
├── domain/
│   ├── model/               # иммутабельные модели
│   ├── mapping/             # преобразование BusTrip -> RouteItem
│   ├── serialization/       # ручной JSON для RouteItem
│   └── transfer/            # расписание и расчёт пересадок
├── ui/theme/                # Compose-тема
└── util/                    # общие расширения
```

Правила:

1. **Один основной класс/функция на файл**, имя файла — `PascalCase` и совпадает с именем класса (например, `RouteStorage.kt`).
2. Новый источник данных оформляется как пакет `data/remote/<provider>/` с двумя файлами: `*Client.kt` (сеть) и `*Parser.kt` (разбор).
3. Бизнес-логика не должна находиться в `MainActivity` или в UI-слое. Для оркестрации используйте `data/sync/`.
4. Доменные модели — только `val`, без изменяемого состояния. Обновление — через `copy()`.
5. Доменный слой не должен импортировать Android-классы, кроме уже существующего `android.graphics.Color` в `RouteItem`. Новые Android-зависимости в `domain` не добавлять.
6. Идентификаторы — на английском, комментарии и пользовательские строки — на русском.
7. Не использовать `!!` при разборе внешних данных. Ошибки парсинга должны возвращать `null`/пустой список, а не ронять приложение.

## Ключевой поток данных

```text
MainActivity
  -> RouteSyncService.sync(date)
       -> SvrpkClient.fetchAllTrains(date)      // Финисты + электрички
       -> ETrafficClient.fetchScheduleHtml(...) // автобусы
       -> ETrafficParser.parseDirectTrips(html)
       -> BusTrip.toRouteItem(destination, date) // расчёт пересадки
       -> RouteStorage.addAll(...) + saveToFile()
```

- `TransferPlanner` закладывает **+10 минут** на переход с поезда и **−20 минут** для проходящего автобуса.
- Часовой пояс расчётов — `UTC` (так было в исходной логике), для API Свердловской области используется `Asia/Yekaterinburg`.
- `RouteStorage` лениво удаляет рейсы, отправление которых прошло более 15 минут назад, кроме `isSelected == true`.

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

- В `MainActivity` пока нет выбора даты: синхронизация выполняется на текущую дату.
- Нет ViewModel/Repository-слоя и нормального экрана списка маршрутов.
- `RouteSyncService` при каждом запуске создаёт новое хранилище и перезаписывает файл; при необходимости добавьте дедупликацию по содержимому маршрута.
- `ScheduleStorage` и `ETrafficClient.fetchActualRacesHtml` сейчас не используются в основном потоке, но сохранены как рабочие альтернативы.
- Не коммитить: `local.properties`, `build/`, `.gradle/`, `.kotlin/`, `.idea/workspace.xml`, ключи и keystore-файлы.
