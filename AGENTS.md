# Для агентов/разработчиков, продолжающих работу над Graff

## Что это
Форк Telegram-Android (upstream TelegramMessenger/Telegram-Android 13.5.0). Мод-клиент «Graff», бренд: енот, «Модифицировано Nott». Чек-лист: GRAFF_CHECKLIST.md (отмечать статусы там).

## Правила
- Весь код мода — в пакете `ir.finni.graff.*` (TMessagesProj/src/main/java/ir/finni/graff/). В файлах upstream — только короткие вызовы-хуки с комментарием `// Graff: ...`.
- Каждая функция включается/выключается тумблером в «Настройки Graff»; настройки — SharedPreferences "graff" через `GraffConfig`.
- Код можно брать из GPL-форков (AyuGram4A, Nagram, Nekogram, exteraGram, Cherrygram, OctoGram) с сохранением копирайтов и ссылкой на источник в шапке файла. Upstream — "GPL v2 or later", поэтому проект распространяется под GPL-3.
- Код Graph / Telegraph (p2021) и чужие dex/.so НЕ использовать. Раздел «Не делаем» в чек-листе не реализовывать.
- Имя приложения не должно быть «Telegram». Пакет: ir.finni.graff (сборка .web → ir.finni.graff.web).
- Conventional commits (feat/fix/docs/chore).
- Пересборки APK — редко, крупными пачками, объём согласуется с владельцем заранее.

## Сборка
- `.github/workflows/build.yml`, ручной запуск (workflow_dispatch) на master; push запускает только при изменении build.yml или graff/**. ~2 ч. Артефакт `graff-apk` (arm64-v8a).
- Секреты (необязательно): TELEGRAM_API_ID, TELEGRAM_API_HASH, GRAFF_KEYSTORE_*.

## Где хуки (13.5.0)
- Призрак: `ConnectionsManager.sendRequestInternal` (фильтр по типу запроса: setTyping, readHistory, stories.readStories/incrementStoryViews, account.updateStatus).
- Локальная расшифровка: `MessagesController.speechToTextAllowed()`; `TranscribeButton.useLocal`, `DictationAsr`, `DictationModels`; кнопка — `ChatMessageCell.updateWaveform`.
- Реклама: `MessagesController.getSponsoredMessages`, `VideoAds`; спонсор прокси: `checkPromoInfo` (help.getPromoData).
- Удалённые/изменённые: `MessagesController.processUpdateArray` (updateDeleteMessages, updateDeleteChannelMessages, updateEditMessage). Образец — AyuGram4A com.radolyn.ayugram.
- Иконки graff_fg/graff_bg лежат в модуле TMessagesProj_AppStandalone → из TMessagesProj брать через getIdentifier.

## Текущее состояние
См. GRAFF_CHECKLIST.md и историю коммитов.
