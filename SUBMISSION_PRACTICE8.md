# Практика 8 — «Многомодульность»

Франгу Никита Николаевич · Rick and Morty API

[Задание](https://github.com/AndroidUrfuAutumn2025/ConsecutivePracticesReadme/blob/main/Practice%208.md).
Ветка `practice8`, база PR — `practice7`.

## Реализация

Из `app` выделена одна Android-библиотека [`profile`](profile/build.gradle.kts).

| Модуль | Ответственность |
| --- | --- |
| `app` | Запуск приложения, тема, общая навигация, каталог, фильтры и избранное. |
| `profile` | Профиль и его редактирование, ViewModel, сохранение данных и черновика, фото, PDF и напоминания. |

Направление зависимости: **`app → profile`**. Обратной зависимости нет.
В библиотеку также перенесены её разрешения, FileProvider, BroadcastReceiver, ресурсы и 10 тестов профиля.

Единственная точка входа для приложения — [`ProfileFeature`](profile/src/main/java/ru/urfumobile/profile/ProfileFeature.kt)
с двумя Compose-экранами `Screen` и `EditScreen`. Навигация передаётся через callbacks, остальные классы реализации — `internal` (кроме системного receiver).
Общий `OkHttpClient` передаётся при создании feature, поэтому скачивание PDF использует прежние сетевые настройки и Chucker.

Цвета профиль получает через `MaterialTheme`, а уведомление открывает приложение через launcher intent без ссылки на `MainActivity`.
Имена классов модели и receiver, ключи SharedPreferences и authority FileProvider сохранены для совместимости с предыдущей версией.

## Проверки

Библиотека отдельно, без сборки `app`:

```text
gradlew.bat :profile:assembleDebug :profile:testDebugUnitTest :profile:lintDebug
```

Приложение с подключённой библиотекой:

```text
gradlew.bat :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease
```

Обе проверки прошли: 10 тестов в `profile`, 15 в `app`, debug/release APK собираются.
Lint — без ошибок; предупреждения относятся только к доступным обновлениям зависимостей.

На Pixel 8 / Android 17 проверены:

- установка поверх практики 7: имя, аватарка, ссылка на PDF и время сохранились;
- редактирование, отмена и сохранение; восстановление черновика после поворота и завершения фонового процесса;
- съёмка камерой и загрузка снимка в черновик через перенесённый FileProvider;
- срабатывание напоминания и открытие приложения нажатием на уведомление;
- скачивание PDF и открытие локального файла в просмотрщике; сообщение об ошибке при недоступной сети.
