# Структура Focus Space (Kotlin + XML)

- `MainActivity.kt` — маршрутизация экранов и обработчики UI.
- `SimpleTextWatcher.kt` — наблюдение за поисковым полем.
- `auth/LocalAuthManager.kt` — локальная демо-авторизация.
- `api/DailyQuoteApi.kt` — запрос цитаты дня.
- `notifications/ReminderWorker.kt` — локальные напоминания.
- `notifications/FocusMessagingService.kt` — приём FCM сообщений (требуется Firebase config).
- `ui/FocusViewModel.kt` — presentation слой и StateFlow.
- `domain/` — use cases и валидация.
- `data/` — Room entities, DAO, database и repository.
- `res/layout/` — редактируемые XML-макеты всех экранов и элементов.
- `res/values/` и `res/values-night/` — ресурсы и палитры тем.
- `src/test/` — unit-тесты.

Основной язык — Kotlin. Интерфейс реализован XML Views с Material Components, Compose удалён из конфигурации сборки.
