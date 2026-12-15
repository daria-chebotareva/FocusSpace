# Focus Space — интерактивное пространство продуктивности

Учебное Android-приложение на **Kotlin + XML Views**. Интерфейсы находятся в `app/src/main/res/layout/` и открываются в Android Studio через вкладку **Design** или **Split**.

## Экраны и XML-макеты
- `activity_auth.xml` — регистрация и вход.
- `activity_home.xml` — главный экран и цитата дня.
- `activity_tasks.xml` — поиск, фильтры, сортировка и список задач.
- `activity_timer.xml` — Pomodoro-таймер.
- `activity_stats.xml` — статистика и дневная цель.
- `activity_goals.xml` — цели и прогресс.
- `activity_notes.xml` — быстрые заметки.
- `activity_settings.xml` — настройки, переходы и выход.
- `activity_about.xml` — информация о приложении.
- `item_task.xml`, `item_goal.xml`, `item_note.xml` — шаблоны элементов списков.
- `view_bottom_nav.xml` — нижняя навигация.

## Функциональность
- 8 разделов приложения.
- Задачи: добавление, редактирование, удаление, отметка выполнения, поиск, фильтрация, категории, приоритеты, срок выполнения и сортировка.
- Pomodoro-таймер на 15, 25 и 45 минут; завершённые сессии учитываются в статистике.
- Цели с пошаговым прогрессом; быстрые заметки.
- Статистика по времени фокуса, сессиям и выполненным задачам.
- Светлая/тёмная тема; ежедневные локальные напоминания через WorkManager.
- Локальная демо-регистрация/авторизация. Пароль хранится в виде PBKDF2-HMAC-SHA256 хеша с солью.
- Внешний HTTPS API DummyJSON для цитаты дня; есть резервная цитата при отсутствии сети.

## Архитектура
- **UI:** XML Layouts + Android Views + Material Components.
- **Presentation:** `FocusViewModel`, `StateFlow`, Coroutines.
- **Domain:** use cases для добавления, изменения и сортировки задач.
- **Data:** Repository, Room DAO, SQLite.
- **Background:** WorkManager.
- **API:** `DailyQuoteApi`.
- **Тесты:** JUnit для таймера, сортировки и проверки данных.

## Авторизация и Push — ограничения
Авторизация локальная и предназначена для демонстрации учебного проекта. Она не синхронизирует аккаунты между устройствами и не заменяет Firebase Authentication.

Обработчик `FocusMessagingService` подключён, но для фактической доставки Push требуется создать Firebase-проект, зарегистрировать приложение с package name `ru.focusspace.app`, добавить `app/google-services.json` и подключить Google Services Gradle plugin по текущей инструкции Firebase. Локальные напоминания WorkManager работают отдельно.

## Открытие в Android Studio и Design
1. Распаковать архив.
2. В Android Studio выбрать **File → Open** и открыть папку `FocusSpace`, где находятся `settings.gradle.kts` и `app/`.
3. Дождаться Gradle Sync.
4. В панели Project переключить вид на **Android** или **Project**.
5. Открыть `app → res → layout → activity_home.xml`.
6. В правой верхней части редактора выбрать **Design** или **Split**. XML-элементы можно перемещать и изменять в визуальном редакторе.
7. Для других экранов открыть соответствующие `activity_*.xml`.

## Сборка и проверка
- Unit-тесты: Gradle task `test`.
- APK: Gradle task `assembleDebug`.
- APK после успешной сборки: `app/build/outputs/apk/debug/app-debug.apk`.

В среде подготовки архива Android SDK не установлен, поэтому сборка и запуск на эмуляторе здесь не подтверждены. После открытия проекта в Android Studio сначала выполните Sync, затем `test` и `assembleDebug`.
