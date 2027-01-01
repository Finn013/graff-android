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

## Проверка компиляции
- `.github/workflows/compile.yml` («Graff compile check») — быстрая проверка, что Java-код компилируется: `:TMessagesProj:compileReleaseJavaWithJavac` (+ генерация tlgen/LocalizationUtils как зависимости), без сборки натива (CMake/externalNativeBuild отключены init-скриптом только в этом workflow) и без APK. ~3–5 мин. Лог — артефакт `compile-log`, ошибки javac — в Summary запуска.
- Запускается сам на push в master при изменениях в `TMessagesProj/src/**` или в самом compile.yml; есть ручной запуск (workflow_dispatch). Новый push отменяет предыдущую проверку.
- После КАЖДОГО коммита с кодом дождаться зелёного compile.yml (`GET /repos/Finn013/graff-android/actions/runs?workflow_id=compile.yml`). Красный — чинить отдельным коммитом (`fix(...)`), пока не станет зелёным.
- Полную сборку APK (build.yml, ~2 ч) запускать только по согласованию с владельцем.

## Где хуки (13.5.0)
- Призрак: `ConnectionsManager.sendRequestInternal` (фильтр по типу запроса: setTyping, readHistory, stories.readStories/incrementStoryViews, account.updateStatus).
- Локальная расшифровка: `MessagesController.speechToTextAllowed()`; `TranscribeButton.useLocal`, `DictationAsr`, `DictationModels`; кнопка — `ChatMessageCell.updateWaveform`.
- Реклама: `MessagesController.getSponsoredMessages`, `VideoAds.load`, `DialogsSearchAdapter` (contacts.getSponsoredPeers); спонсор прокси: `checkPromoInfoInternal` (help.getPromoData → ветка noDialog, подсказки сохраняются).
- «В тренде» стикеров: `MediaDataController.loadFeaturedStickers` / `getFeaturedStickerSets` / `getUnreadStickerSets`.
- Секретные чаты: `SecretChatHelper.processUpdateEncryption` (encryptedChatRequested → declineSecretChat). Превью ссылок: `ChatActivityEnterView.messageWebPageSearch`.
- Локальная расшифровка: `ir.finni.graff.GraffTranscribe` + хуки в `speechToTextAllowed`, `ChatMessageCell.updateWaveform`, `TranscribeButton` (тост без моделей).
- Ускорение загрузки: `FileLoadOperation.updateParams`.
- Удалённые/изменённые: `MessagesController.processUpdateArray` (updateDeleteMessages, updateDeleteChannelMessages, updateEditMessage). Образец — AyuGram4A com.radolyn.ayugram.
- Иконки graff_fg/graff_bg лежат в модуле TMessagesProj_AppStandalone → из TMessagesProj брать через getIdentifier.

- Файлы/загрузки: имя файла — `MediaController.saveFile` (Android 10+ → `GraffFiles.savedFileName`); папка загрузок — `ImageLoader.createMediaPaths` (`GraffFiles.downloadDir`); Android/data — `GraffDocumentsProvider` (провайдер в AndroidManifest.xml, authority `${applicationId}.graff.documents`); менеджер загрузок — `GraffDownloadsActivity` (SearchDownloadsContainer).
- Истории в галерею: `PeerStoriesView` (условие Premium в меню, allowShare сохраняет noforwards).
- Голос: `AudioCapture.startCapture/stopCapture/readOnce` и `RoundVideoCodecRecorder` → `GraffVoice` (эффекты), `GraffVoiceChanger` (pitch).
- Чат: меню ⋮ — `ChatActivity` (`GraffChatMenu.ALL_MEDIA` = 990); сворачивание — `MessageObject.generateLayout` + `ChatActivity.didPressUrl` (`GraffCollapse`); цвет пузырей — `MessageDrawable.setTop`/отрисовка (`GraffBubbles`); щипок — `chatListView.onInterceptTouchEvent/onTouchEvent` (`GraffPinch`).

- Инструменты сообщений и пересылка (п. 30–47): настройки — `GraffToolsSection` (секции «Инструменты сообщений», «Пересылка», id 200–299, флаги `GraffConfig.KEY_*`). Меню долгого тапа — `GraffMessageMenu` (хуки в `ChatActivity.fillMessageMenu` и `default:` в `processSelectedOption`, option id 1950–1999). Меню ⋮ чата — `GraffChatMenu.addItems/onItem` (id 990–999; 995 — кнопка Graff в панели выделения `GraffSelection`, доступ к выделенным — `ChatActivity.graffGetSelectedMessages()`). Поле ввода — `EditTextCaption` (конструктор и action mode → `GraffInputTools`), `ChatActivityEnterView.processSendingText` (`GraffTextReplacer`) и `sendMessageInternal` (`GraffForward.sendCommentAfter`). Пересылка — `MessagePreviewParams` (конструктор), `DialogsActivity` (условие мультивыбора), `ChatActivity.didSelectDialogs`. Вибрация — `AndroidUtilities.vibrate*`, `BotWebViewVibrationEffect.vibrate`, `LaunchActivity.onResume`; undo — конец `UndoView.showWithAction`. Репост истории — `PeerStoriesView.openRepostStory`. Недавние чаты — `ChatActivity.onResume`.
- Список чатов и интерфейс (п. 48–56): настройки — `GraffUi.register()` → `GraffToolsSection` (секции «Список чатов и вкладки», «Главное меню (⋮)», «Оформление», id 300–399). Вкладки папок — `DialogsActivity.updateFilterTabs` (скрыть «Все чаты»), `getTabCounter` (без счётчиков), `updateContextViewPosition` / onMeasure списка / `calculateListViewPaddingBottom` (вкладки внизу). Избранные чаты — `DialogsActivity.createActionMode` (подпункт id 990) и обработчик action mode. Главное меню — `DialogsActivity.showItemOptions` (`GraffMainMenu.show(...)`, `addItems`). «Прочитать все» — меню вкладки (`didSelectTab`) и `showItemOptions`. Истории — `updateStoriesVisibility`; подсказки — `updateDialogsHint`; «Новости» — `MessagesController.newsFeedAllowed`. Material You — `Theme.refreshThemeColors` (`GraffMonet.accent`). Затемнение — `LaunchActivity.onResume` (`GraffDimOverlay.apply`). Предпросмотр чата — `DialogsActivity` перед `new ChatActivity(args)` и `ChatActivity.onFragmentCreate` (`initialMessagesSize`).

## Текущее состояние
См. GRAFF_CHECKLIST.md и историю коммитов.
