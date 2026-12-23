# ТИК — цветная доска заметок-списков для Android

«ТИК» — самостоятельное нативное Android-приложение для коротких списков дел.
Неоново-лаймовый акцент, чёрная шапка, толстые контуры, жёсткие тени и
разноцветные карточки. Каждая заметка — это заголовок и чек-лист; прогресс
виден прямо на карточке. Приложение полностью офлайн и хранит данные в
локальной SQLite-базе.

<img src="docs/screenshots/main.png" width="330" alt="Доска ТИК"> <img src="docs/screenshots/editor.png" width="330" alt="Редактор ТИК">

## Возможности

- доска из цветных карточек в две колонки (на широких экранах — три);
  карточки разной высоты, поэтому доска выглядит как живой стикер-борд;
- четыре цвета заметки: жёлтый, коралловый, голубой, сиреневый;
- чек-лист в каждой заметке: добавление, удаление, отметка выполнения;
- прогресс-бар и счётчик «выполнено / всего» на карточке и в редакторе;
- превью первых трёх пунктов на карточке и строка «+ ещё N»;
- закрепление заметки (она поднимается выше остальных);
- архив: вкладки «Активные» и «Архив», перенос в архив и возврат обратно;
- лаймовый тикер в шапке показывает количество заметок, пунктов и процент
  выполнения для выбранной вкладки;
- автосохранение через 0,45 с после ввода, при уходе с экрана и при закрытии;
- удаление с подтверждением; пустые строки чек-листа игнорируются, пустые
  заметки не создаются, а очищенная существующая удаляется при закрытии;
- при первом запуске добавляются четыре демонстрационные заметки
  (три активные и одна в архиве); их можно удалить.

Приложение работает в портретной ориентации и рассчитано на телефоны.

## Фронтенд, бэкенд и БД

Отдельного сервера нет: «бэкенд» — локальный слой бизнес-логики над SQLite.
Приложение не требует сети, аккаунта или внешних сервисов.

| Слой | Что делает | Основные файлы |
|---|---|---|
| Фронтенд | Доска, редактор, цветные карточки, кастомный прогресс-бар, отрисовка фона с тенью | `ui/MainActivity.java`, `ui/EditorActivity.java`, `ui/TikAdapter.java`, `ui/StepProgressView.java`, `ui/CardBackgrounds.java`, `ui/ColorPalette.java` |
| Бэкенд | Нормализация заголовка/цвета/пунктов, фильтрация пустых строк, проценты, CRUD-сценарии | `domain/TikRules.java`, `domain/TikRepository.java` |
| БД | Две таблицы (`notes`, `items`), внешний ключ с каскадным удалением, агрегаты для тикера | `data/TikDatabase.java`, `data/TikDao.java`, `data/TikNote.java`, `data/TikItem.java`, `data/BoardStats.java` |
| Утилиты | Компактные даты и русские формы числительных | `util/Dates.java`, `util/RuText.java` |

### Схема базы данных

База `tik.db`, версия схемы 1, внешние ключи включены:

```sql
CREATE TABLE notes (
    _id         INTEGER PRIMARY KEY AUTOINCREMENT,
    title       TEXT    NOT NULL DEFAULT '',
    color_key   TEXT    NOT NULL DEFAULT 'yellow'
                CHECK (color_key IN ('yellow', 'coral', 'sky', 'lilac')),
    is_pinned   INTEGER NOT NULL DEFAULT 0 CHECK (is_pinned IN (0, 1)),
    is_archived INTEGER NOT NULL DEFAULT 0 CHECK (is_archived IN (0, 1)),
    created_at  INTEGER NOT NULL,
    updated_at  INTEGER NOT NULL
);

CREATE TABLE items (
    _id       INTEGER PRIMARY KEY AUTOINCREMENT,
    note_id   INTEGER NOT NULL REFERENCES notes (_id) ON DELETE CASCADE,
    text      TEXT    NOT NULL,
    is_done   INTEGER NOT NULL DEFAULT 0 CHECK (is_done IN (0, 1)),
    position  INTEGER NOT NULL DEFAULT 0
);
```

Сортировка доски: `is_pinned DESC, updated_at DESC, _id DESC`. При сохранении
пункты заметки заменяются целиком внутри одной транзакции; позиции
перенумеровываются по порядку. Агрегаты для тикера считаются SQL-запросом с
учётом выбранной вкладки.

## Структура проекта

```text
tik/
├── app/
│   ├── build.gradle
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/ru/tik/notes/
│       │   │   ├── data/       # TikNote, TikItem, TikDao, TikDatabase, BoardStats
│       │   │   ├── domain/     # TikRules, TikRepository
│       │   │   ├── ui/         # MainActivity, EditorActivity, TikAdapter, ...
│       │   │   └── util/       # Dates, RuText
│       │   └── res/            # layout, drawable, font, values, mipmap
│       └── test/               # JUnit-тесты правил и числительных
├── docs/screenshots/
├── gradle/wrapper/             # Gradle Wrapper 8.13
├── licenses/                   # OFL для шрифтов, Apache 2.0 для иконок
├── build.gradle
├── settings.gradle
└── README.md
```

## Технологии

- Java 17, нативный Android SDK (без Kotlin/Compose);
- minSdk 24 (Android 7.0), compileSdk/targetSdk 35;
- Android Gradle Plugin 8.12.3, Gradle Wrapper 8.13;
- AndroidX AppCompat 1.6.1, Material Components 1.11.0, RecyclerView 1.1.0;
- JUnit 4.13.2 для модульных тестов.

## Сборка и проверка

Нужны JDK 17+ и Android SDK с платформой 35. Путь к SDK можно задать
переменной `ANDROID_HOME` или файлом `local.properties` (`sdk.dir=...`).
Первая сборка скачивает зависимости Gradle из репозиториев Google Maven и
Maven Central.

```bash
# из каталога tik/
./gradlew testDebugUnitTest lintDebug assembleDebug
# Windows:
gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

Готовый APK появится в `app/build/outputs/apk/debug/app-debug.apk`.
Он подписан автоматическим debug-ключом и устанавливается командой:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Для публикации потребуется release-сборка, подписанная собственным ключом.

### Что проверено

- 9 JUnit-тестов (`TikRulesTest`, `RuTextTest`) — все проходят;
- Android Lint — 0 ошибок;
- на эмуляторе Android 16 (API 36, 1080×2400) вручную проверены: запуск,
  создание заметки с русским заголовком и пунктами, добавление и отметка
  пунктов, смена цвета, закрепление, архивирование и возврат из архива,
  переключение вкладок, удаление через диалог, закрытие пустой заметки.

## Приватность и ограничения

- В манифесте нет разрешения `INTERNET`; сетевых запросов и аналитики нет.
- `android:allowBackup="false"`: данные не попадают в облачное резервное
  копирование Android.
- База не зашифрована отдельно и защищена песочницей приложения.
- Нет синхронизации, напоминаний, вложений и экспорта — это простой
  офлайн-блокнот со списками.
- Debug-сборка не предназначена для публикации в магазинах приложений.

## Лицензии

Шрифты Russo One и PT Sans Narrow распространяются по SIL Open Font License 1.1;
тексты лицензий лежат в `licenses/`. Часть системных иконок основана на
Material Icons (Apache License 2.0), текст лицензии также приложен.
