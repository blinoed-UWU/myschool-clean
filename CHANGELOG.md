# Changelog

## v9.3.0 (2026-12-28)

### Web SPA, PWA и локальный помощник (`web/`)
- Добавлен офлайн-готовый Service Worker (`web/sw.js`) для статики с полным запретом кэширования `/api/*`, `/auth/*`, `/health` и сторонних доменов.
- Добавлены сортировка предметов в «Оценках» (`А–Я / Ниже / Выше`), выбор и запоминание учебника GDZ.ru (`#gdz-modal`), окно горячих клавиш (`?`), клавиши `[` / `]` / `T` / `Space` (вне кнопок и полей ввода), живой счётчик `#rail-hw-count`, отметка времени последней синхронизации, очистка заметок при выходе и автообновление токена Моей школы МО при `401/403` в `fetchWeekEvents` и `toggleHomeworkDone`.
- Расширен `web/api.js`: поддержка дробных и трёхчастных номеров ГДЗ (`14.3`, `§ 2.1`, `1-15-3`), ограниченные кэши `gdzBooksCache`/`gdzBookHtmlCache`, сворачивание строк `.ics` по 72 символа и `PRODID 9.3.0`.
- Усилена защита `web/server.js`: строгая проверка `Origin` (`403`) на `/api/proxy` и `/api/gdz-page`, ручные проверки хостов при редиректах, потоковое ограничение размера ответов, заголовки `X-Content-Type-Options: nosniff`, `Referrer-Policy: no-referrer`, `X-Frame-Options: DENY`, обработка битых URI (`400`), TTL и лимит cookie-хранилища GDZ, `Cache-Control: no-store` для `sw.js`.
- Добавлена таблица стилей `@media print` в `web/styles.css`.

### Desktop Electron (`desktop/`)
- Включён `sandbox: true` для основного окна и окна входа, добавлен строгий `<meta http-equiv="Content-Security-Policy">`, проверка отправителя IPC (`assertSenderIsMain`), белый список `ALLOWED_STORES` и атомарная запись с правами `0o600`.
- Добавлена проверка `state` в OAuth, ручной контроль редиректов и лимиты размера для `api:request` (10 МБ, срез токенов при смене хоста) и `gdz:fetch-page` (2 МБ, TTL 30 мин), строгая не-восьмеричная проверка IPv4 и приоритет `192.168.*` в сопряжении часов.
- Исправлены smoke-test для Electron 31/35, контраст `--text-3` (WCAG AA), специфичность Liquid Glass, `transition: all`, вёрстка узких окон, фильтрация будущих каникул, сравнение уведомлений об оценках по ID, очистка заметок при выходе, пауза погоды и маскота в фоне и защита `auth` при временных сбоях сети.

### Android и Wear OS (`app/`)
- Обновлена версия до `9.3.0` / `9.3.0-watch` (`versionCode = 194`).
- Добавлена полная очистка кэша (`cachePrefs.clear()` + `DataService.reset()`) при входе в другой аккаунт; исправлен зависающий флаг `loadingStarted` при попадании в кэш в `NavScreen` и вынесена запись кэша на `Dispatchers.IO`.
- Переписаны сетевые запросы `GdzResolver`: выделенный `navScope`, неблокирующий `suspendCancellableCoroutine` с `call.cancel()` и `delay(350L)`, LRU-кэш страниц на 16 записей, динамический клиент под текущий прокси и поддержка номеров `14.3` / `1-15-3`.
- Оптимизированы `CosmicSolarMarks`, `JusticeAngelOverlay`, `WeatherOverlay` и `GravityChaos` (пауза циклов в фоне, отложенное чтение состояния внутри `Canvas`/`offset`/`graphicsLayer`, `SENSOR_DELAY_UI` в простое, `try/finally` вокруг флагов перетаскивания).
- Исправлены сброс привязки в `RankingMemberCard`, авторизованная загрузка аватарок в `ProfileChooser`, `BackHandler` в `SettingsDialog`, запрос текущего ПИН-кода перед отключением в `Security`, сброс `Keystore` после смены биометрии, DST-округление в `AcademicInsightsEngine`, троттлинг прогресса `AppUpdater` и тихий первичный снимок `mark_ids` в `DiarySyncWorker`.
- Улучшены Wear OS-модули: подсказка при пустых оценках в `WatchGradeSimulator`, пауза по жизненному циклу и надёжная вибрация в `WatchLessonChronograph`, `Semaphore(4)` и 60-секундная блокировка после 5 неверных ПИН-кодов в `WatchPairingServer`.
- Расширены модульные тесты в `CoreLogicTest.kt` и `WatchLogicTest.kt`.

### GitHub, CI и документация
- Удалён устаревший `NEXT_AI_REBUILD_PROMPT.md`.
- Исправлен `.github/workflows/deploy-web.yml`: на GitHub Pages теперь выгружается только статический набор файлов (без `web/server.js`).
- В `.github/workflows/android-ci.yml` добавлена папка `web` в `zero-emoji-gate` и новая задача `web-check`.
- Обновлены `desktop/arch/PKGBUILD` (реальный `sha256sum`, лицензия MIT, иконка `512x512`), `scripts/sync-watch-login.sh` (очистка `logcat` до и после запуска, поддержка `TOKEN`), шаблоны issue/PR, `docs/banner.svg`, `docs/architecture.svg` и вся документация.

## v9.2.0 (2026-12-22)

### Нарисованный маскот «Ангел справедливости» (Android и Desktop)
- Вместо векторного кота добавлен настоящий нарисованный монохромный чиби-персонаж **«Ангел справедливости»** с 6 прозрачными спрайтами (`idle`, `walk`, `happy`, `dragged`, `dizzy`, `study`) для Android (`drawable-nodpi`) и Desktop (`desktop/assets/mascot`).
- Реализована интерактивная прогулка по нижней границе экрана (включена по умолчанию): можно схватить, поднять вверх, бросить с физикой гравитации и отскоками от стен, увидеть реакцию на встряхивание и головокружение, а при нажатии — услышать контекстные фразы под текущий раздел.
- Оверлей пропускает все касания сквозь прозрачную область (интерактивен только сам спрайт) и не отображается на Wear OS. В настройках добавлены отдельные переключатели показа, прогулки, реплик и ползунок масштаба (`75%–135%`).

### Крупные карточки уроков в режиме «Список» и умный старт «Заданий»
- На телефонах/планшетах и Desktop увеличены карточки уроков в режиме «Список»: добавлены круговой номер, живой прогресс текущего занятия, оценка, бейдж `ГДЗ`, 2-строчное превью ДЗ (с резервным поиском по `homeworks`) и 1-строчный фолбэк темы урока.
- Раздел «Задания» при открытии автоматически выбирает **Сегодня**, если уроки ещё не закончились, или **Завтра**, если учебный день уже завершён (на Android и Desktop), добавлена компактная полоса `Выполнено X из Y` и направленная анимация переключения дней.

### Реальные аватарки и имена в рейтинге класса
- В `DSchoolAPI.classMembers` добавлен заголовок `Authorization: Bearer ...`, а в `DataService.updateRanking` — сохранение кэша при ошибке, повтор с `profileType = "parent"` и обновление `dataVersion`.
- В `RankingMemberCard`, `RankingList` (включая пьедестал Топ-3) и `SubjectRatingBottomSheet` добавлена загрузка реальных аватарок через Glide с авторизованными заголовками поверх монохромного круга инициалов, индикатор изменения позиции (`+N` / `-N`) и диалог локальной/профильной привязки одноклассника или имени (`od_class_members_assignments`).

### Глубокие исправления Авто-ГДЗ (`gdz.ru`)
- Добавлен выделенный клиент с in-memory `CookieJar` для DDoS-Guard (`__ddg*`), отслеживание редиректов (`finalPath` + резервное определение префикса книги, например `/baranov/` -> `/baranova/`), таймауты `6.5/8 с` (Desktop `7.5 с`), ограничение параллельных запросов и дедупликация.
- Расширена поддержка форматов ссылок (`1-prt-145` / `2-prt-145` с учётом `ч. 2`, страничных книг Spotlight `42-s` с резервным перебором соседних страниц/параграфов), парсинг союза `и`, буквенных номеров (`412а`), исключение дат и времени, выбор рабочих тетрадей по подсказке `РТ`/`WB`, приоритет учебника «Вероятность и статистика» и распознавание сокращений предметов.

### Оптическое матовое стекло, направленные переходы и анимации текста
- Стиль кнопок «Стекло» переписан на настоящее многослойное матовое стекло (полупрозрачный дымчатый корпус, вертикальный градиент, гиро-зависимый внутренний блик и градиентная фаска) на Android и Desktop.
- Единый fade-in заменён на направленные переходы экранов и вкладок (`DIRECTIONAL`, `DEPTH_ZOOM`, `ELASTIC`, `MINIMAL`), добавлены пружинные модальные поверхности (`AnimatedModalSurface`), 4 стиля анимации текста (`SLIDE_MASK`, `DOT_DECODE`, `CASCADE`, `OFF`) и анимированные счётчики-одометры на главной.
- Исправлена инверсия вертикального импульса при броске маскота вверх на Desktop и смешивание систем координат `VelocityTracker` на Android.

## v9.1.1 (2026-12-17)

### Прямое открытие ГДЗ на `GDZ.ru` в системном браузере (Android и Desktop)
- **Немедленное открытие в браузере телефона:** убран встроенный `GdzWebViewDialog`, который ранее рендерился за окном карточки задания (`Dialog`) и становился виден только после выхода из задания. Нажатие на любую кнопку `ГДЗ № ...` теперь сразу запускает внешний браузер телефона (`ACTION_VIEW` + `CATEGORY_BROWSABLE`) поверх любого экрана и модального окна.
- **Прямые ссылки `https://gdz.ru/...` вместо поиска `site:`:** полностью удалены поисковые ссылки Яндекса и Google с оператором `site:gdz.ru`. Новый `GdzDirectNavigator` (на Android и Desktop через IPC `gdz:fetch-page`) загружает каталог `https://gdz.ru/class-{grade}/{slug}/`, выбирает основной учебник (или сохранённый учебник пользователя), парсит реальные ссылки упражнений на странице учебника (`task-412`, `88-nom`, `11-chapter-1025`, `42-str`, `1-19-1`) и открывает сразу нужную страницу на `gdz.ru`.
- **Исправлены slug-и предметов `gdz.ru`:** `geometria`, `english`, `nemeckiy_yazik`, `francuzskiy_yazik`, `spanish`, `obshhestvoznanie`, `okruzhajushhij_mir`, `cherchenie`.
- **Выбор реального учебника с `GDZ.ru`:** в диалоге «Учебник» на Android и Desktop загружается реальный список учебников с `gdz.ru` для текущего предмета и класса (с отметкой рабочих тетрадей и пособий) и сохраняется в локальных настройках; в настройках убраны лишние переключатели встроенного WebView и поисковиков `site:`.
- **Усилена безопасность Desktop:** `ALLOWED_EXTERNAL_HOSTS` ограничен исключительно доменами `gdz.ru` и `www.gdz.ru`, добавлена строгая проверка путей `/class-{1..11}/.../` в `gdz:fetch-page`.

## v9.1.0 (2026-12-17)

### Исправление ошибки HTTP 403 при обновлении (Android, Wear OS, Desktop)
- Переведен запрос активации `acl/api/users/profile_info` (`updateUserId`) в безопасный best-effort режим (как на Desktop), чтобы HTTP 403/WAF на `myschool.mosreg.ru` больше не прерывал обновление данных и не выводил ошибку снизу.
- Удален ложный вывод глобальной ошибки `403` в `updateMealBalance` (`meals/v2/clients`) для аккаунтов без привязанного питания «Москвенок»; теперь `updateVisits` и остальная синхронизация продолжаются без ошибок.
- Добавлено автоматическое принудительное обновление токена (`TokenRefreshCoordinator.refreshIfNeeded(force = true)`) при получении `401` или `403` от `family/mobile/v1/profile` на Android и Desktop.
- В `SecondaryAPI.events` добавлен заголовок `auth-token` и автоповтор со сменой `X-Mes-Role` (`student` <-> `parent`) при `403`; для `subject_marks` добавлен автоматический резервный переход на `subject_marks/short`; для `homeworks` добавлен повтор узкого окна `сегодня..+7д` и сохранение кеша при сбое подзапросов.
- Добавлен чистый парсер HTTP-ошибок (`formatPortalHttpError`): убран вывод сырого JSON/HTML и внутренних имен классов в Snackbar, добавлена кнопка «Войти» при истечении сессии.

### Умный Авто-ГДЗ (`GdzResolver`) на Android и Desktop
- Автоматическое определение предмета (с отсевом неакадемических предметов вроде Физкультуры и Музыки), класса ученика из профиля (`class_level_id` / `class_name`, с возможностью ручного выбора `1–11`) и номеров упражнений, диапазонов (`412-415`), страниц (`стр. 42`) и параграфов (`§ 19`) в тексте ДЗ.
- Кнопки быстрого открытия `ГДЗ № ...` встроены прямо на карточки заданий в разделе «Задания», в карточку подробностей задания и в блок ДЗ внутри уроков (в списках и пузырях) на Android и Desktop.
- На Android добавлен изолированный встроенный просмотрщик `GdzWebViewDialog` (без передачи школьных cookies `aupd_token` на сторонние домены) с автоматическим распознаванием учебника на `gdz.ru`: кнопка «Запомнить» сохраняет шаблон URL учебника для предмета и класса, чтобы следующие номера открывались на `gdz.ru` напрямую в 1 нажатие.
- Добавлены пресеты популярных авторов ФГОС и раздел настроек «Помощник ГДЗ» (вкл/выкл, способ поиска `Яндекс -> GDZ.ru / Google -> GDZ.ru / Каталог GDZ.ru`, встроенное окно / браузер, ручной класс, сброс учебников).
- На Desktop добавлен защищенный IPC `shell:open-external` со строгим HTTPS-списком разрешенных доменов ГДЗ (`gdz.ru`, `yandex.ru`, `google.com`, `megaresheba.ru`, `reshak.ru`).

## v9.0.0 (2026-12-17)

### Android Core, Domain Engines & Home-Screen Widgets
- Bumped Android release to `9.0.0` / `9.0.0-watch` (`versionCode = 190`, `archivesName = "myschool-clean-9.0.0"`).
- Fixed `MarkListSubjectItem.currentPeriod` end-of-day boundary bug (now inclusive through `23:59:59.999` with `resolveCurrentPeriod` fallback to the latest period containing marks).
- Fixed `StatusWidget` tap handler (launches `MainActivity`), added manual monochrome `ОБН` refresh button (`RefreshWidgetsAction`), filtered cancelled events, deduplicated rooms (`formatWidgetRoom`), and forced white `Chronometer`/`TextClock` `RemoteViews`.
- Fixed `CustomizationPrefs` sanitization clamps (`liquidGlassOverflow` `0f..1.6f`, `weather.particleCount` `8..140`) and added configurable `@Keep` fields: `gpaFiveThreshold` (`4.50..4.90`), `gpaFourThreshold` (`3.50..3.90`), `bellPresetId`, `showUpcomingTestsCard`, and `showAttendanceCard`.
- Expanded `DataService` and `DiarySyncWorker` homework sync range to `-7d..+14d`, expanded schedule sync to cover current and next week (`weeksAfter = 1`), added `contractId` extraction from child or profile so attendance/visits hydrate across both MES and MySchool MO, added locale-safe `computeWeekBounds` and thread-safe `AtomicInteger` completion, and hardened `LessonResponse`/`Details` for Gson null safety.
- Added `BellPreset` profiles (`STANDARD_830`, `EARLY_800`, `SHORTENED_35`, `SECOND_SHIFT_1330`, `CUSTOM`) and reactive `bellsVersion` in `LocalNotesStore`.
- Extended `GradeRadarEngine` with configurable thresholds, `roundGrade`, `computeOverallGpa`, cumulative weighted `computeMarkDynamics`, and `computePeriodComparison`.
- Added `AcademicInsightsEngine` (`extractUpcomingTests` with post-review/cancelled filtering and `buildAttendanceSummary` merging turnstile visits with missed lessons across MES & MySchool MO).
- Added `IcsExporter` for RFC 5545 `.ics` schedule export (UTC timestamps, CRLF, 75-byte folding, escaped fields) with `FileProvider` `cache/exports/` sharing (`res/xml/file_paths.xml`).
- Added two monochrome Jetpack Glance home-screen widgets: `ScheduleWidget` (daily schedule with rooms and active highlight) and `GpaWidget` (overall GPA, active homework count, and Quarter GPA Radar), refreshed automatically via `WidgetUpdater.updateAllWidgets` in `DiarySyncWorker`.
- Expanded JVM unit test suite in `CoreLogicTest.kt` (51 tests passing across both `phone` and `watch` flavors).

### Android Phone & Tablet UI and Settings
- Fixed critical Wear OS nested-scroll crash in `MainActivity` (`WatchFullScreenModal` now uses bounded containers so all `LazyColumn` sheets scroll cleanly) and hooked `WatchTopArcHeader.onTitleClick` + Dashboard Watch `"Меню"` pill to `WatchQuickToolsModal`.
- Wired `FinalsScreen` as the 3rd monochrome tab (`Итоги`, icon-only Watch tab bar) in `MarksScreen` with period GPA comparison chips, delta, Year GPA, and `Все / Итоговые / Риск` filters; restored monochrome Period Selector pills in `MarksBySubject`.
- Added zero-dependency Canvas `MarkDynamicsSparkline` (3.0/4.0/5.0 guides, dashed threshold line, `#E55353` risk/drop segments) in `SubjectCard`, `MarkCalculator`, and `PortfolioAnalyticsSheet`, and fixed unweighted GPA calculation in portfolio analytics.
- Fixed `MarkCalculator` bug where tapping grade pills ignored selected mark weight; added `x1/x2/x3/x5` weights, Reset action, and synced rounding thresholds from `LocalAppCustomization`.
- Added **Контрольные и тесты** card (with `#E55353` `Сегодня`/`Завтра` badges and tap-to-jump) and upgraded **Посещаемость** Bento card on `DashboardScreen`; surfaced **Посещаемость** and **Итоговые** on `ProfileScreen2` for both MES and MySchool MO, eliminating nested `MealDialog` crashes.
- Upgraded `LessonSheetContent` and `DropletSpreadOverlay` to surface `lessonTopic`, `theme`, `additionalMaterials`, `isMissedLesson`, `control`, inline homework Done toggles, and local notes; added `КР`, `Н`, `Отменён`, `Замена` badges across schedule views; restyled `VisitsList`, `School`, `ClassInfo`, `PersonalData`, `Documents`, `ExamResults`, `NotificationsFeed`, and `Meal` to strict `#000000`/`#FFFFFF`/`#E55353` monochrome and cleaned up legacy naming.
- Added Phone-only `.ics` schedule share action (`shareScheduleAsIcs`) in `ScheduleScreen` and settings.
- Reorganized `SettingsDialog` into 4 clean sections (with 1-column Watch layout), deleted 4 dead/unwired switches in `AudioAndMotion`, replaced misleading WorkManager sync intervals with honest `15 / 30 / 60 / 120` min options, gated watch-only toggles to Wear OS builds, and added **Порог округления балла** (presets + fine sliders) and **Расписание звонков** (`BellPreset` + custom slot editor) in `Common`.

### Wear OS Smart Watch Edition (`ru.myschool.clean.wear`)
- Added **Watch Quick Tools Hub (`WatchQuickToolsModal`)**: round-safe 6-node circular radial wrist launcher with rotary crown stepping, synchronized bezel tick highlight, live center hub, alert badges, and 1-tap access to Chronograph, Grade Simulator, Focus Timer, Upcoming Tests, Attendance, and Bell Schedule (`BellPreset` switcher).
- Upgraded `WatchRoundChrome`: added pure chord geometry clamping (`192dp-260dp` round screens), `WatchTopArcHeader.onTitleClick`, backdrop tap absorption, and throttled `CLOCK_TICK` rotary crown detent haptics.
- Upgraded `WatchLessonChronograph`: fixed `[start, finish)` active boundary and cancelled-lesson filtering, added bell-schedule fallback + non-destructive wrist bell-mode override (`Уроки / 35м / 2 см / Звонки`), tap-to-toggle countdown vs live wall clock, next-class room chip, true-black AMOLED Ambient mode with anti-burn-in pixel shift (`1.5dp/min`), and silent 2-min + boundary haptic pulses.
- Upgraded `WatchGradeSimulator`: added `x1 / x2 / x3 / x5` weights, tap-to-cycle GPA thresholds (`4.50 / 4.60 / 4.65 / 4.70`) synced with `LocalAppCustomization`, Undo + Reset, `DataService.dataVersion` observation, and fixed fractional fallback truncation.
- Hardened `WatchPairingServer`, `WatchLoginScreen`, `WatchCompanionClient`, and `scripts/sync-watch-login.sh`: dynamic `BuildConfig.VERSION_NAME`, `SO_REUSEADDR`, spaced PIN support, JSON responses, live pairing status + ESIA retry, custom-port parsing + transient I/O retry, and crash-safe `hasWatchWebView()` guards.
- Added dedicated `WatchLogicTest.kt` (6 test suites; 58 total JVM unit tests passing on `watch` flavor).

### Electron Desktop (`Linux / Windows / macOS`)
- Bumped Desktop packaging (`desktop/package.json`, `desktop/arch/PKGBUILD`, `desktop/src/index.html`) to `9.0.0`.
- Fixed critical `auth:refresh` bug for MySchool MO (`authedu.mosreg.ru/v2/token/refresh`) using `GET` instead of `POST`, and added strict proxy host validation in `net:set-proxy` preventing Chromium proxy-rule injection while preserving `ALLOWED_API_HOSTS` SSRF allowlist and `escapeHtml()`.
- Fixed Home `kpi-avg` to use weighted `subjectMarks` GPA consistently, immediate clock refresh after saving bells, in-place manual sync, `list` view selection highlight, weather sliders, inactive-tab `solar3d.js` overhead, and on-demand live week fetching beyond the initial `-14..+21d` cache window.
- Upgraded subject marks fetch to `family/mobile/v1/subject_marks` (with `/short` fallback) to load periods, fixed marks, year marks, and class ranking; added visits/absences fetching and enriched demo data.
- Added **Finals (`Итоги`)** quarter comparison subtab, interactive full-width monochrome **SVG Mark Dynamics Chart** (with target threshold line and tooltips) + per-subject mini SVG sparklines, **Attendance / Visits** panel in Tab 5 (`Фокус и визиты`) + Home summary, **Upcoming Control Works / Tests** radar + `КР`/`Н`/`Замена` badges, and upgraded **Weighted Grade Calculator** (`x1/x2/x3/x5`, `+5/+4/+3/+2`, Reset, custom threshold).
- Added 4 **Bell Schedule Presets** (`08:30 / 08:00 / 35 мин / 2-я смена`) and safe `export:save-ics` Electron dialog **`.ics` Calendar Export** (Lessons, Profile, `Ctrl+K`).
- Added **Layout Density** (`Стандартная / Компактная`), configurable GPA threshold (`4.50 / 4.60 / 4.65 / 4.70` + custom input), Home module toggles, **Keyboard Shortcuts Modal (`?`, `R`, `[`/`]`, `T`, `Space`, `1-6`, `Ctrl+K`, `Esc`)**, and 3D Solar System asteroid belt, smooth zoom/inertia, `Pause`/`Mono` toggles, simulated date HUD, and anti-overlap planet labels.

### GitHub Presentation, Documentation & CI/CD
- Added custom monochrome Nothing dot-matrix SVG hero banner (`docs/banner.svg`) and multi-platform architecture schematic (`docs/architecture.svg`).
- Completely reworked `README.md` with platform support matrix, v9.0.0 feature breakdown, 1-click Wear OS pairing guide, desktop shortcuts table, architecture/security overview, and build commands.
- Added `CONTRIBUTING.md`, `SECURITY.md`, `docs/ARCHITECTURE.md`, `docs/WATCH_PAIRING.md`, `.github/ISSUE_TEMPLATE/{bug_report,feature_request,config}.yml`, and `.github/PULL_REQUEST_TEMPLATE.md`.
- Upgraded `.github/workflows/android-ci.yml`: expanded zero-emoji gate to cover `docs/`, `scripts/`, `CONTRIBUTING.md`, `SECURITY.md`, `.svg`, `.sh`, and `PKGBUILD`; added `desktop-check` (`npm run check`) and `aapt2` Phone/Watch APK badging integrity checks.
- Hardened `.github/workflows/desktop-release.yml`: updated default release tag to `v9.0.0`, added per-platform `workflow_dispatch` selector (`all / linux / windows / macos`), job timeouts, artifact presence checks, and pinned `macos-build` to `macos-15` with `continue-on-error: true` to insulate releases from hosted macOS arm64 runner capacity timeouts.

## v8.1.0 (2026-12-16)

### Wear OS Smart Watch Edition (`ru.myschool.clean.wear`)
- Unified Android project into two Gradle product flavors (`phone` and `watch`, `versionCode = 181`) with clean flavor-specific manifests, themes, and resources.
- Built full Wear OS round AMOLED shell (`WATCH_ROUND`, tested on Xiaomi Watch 2 466x466 / Wear OS 4): non-clipping top/bottom arc capsules, optional 60-tick bezel overlay, `windowSwipeToDismiss=false`, `WatchFullScreenModal` round-safe overlays for every lesson/homework/planet dialog, and full rotary crown scrolling (`onRotaryScrollEvent`).
- Added **Wrist Lesson Chronograph (`WatchLessonChronograph`)**: pure `#000000` AMOLED radial bezel progress arc, center Nothing dot-matrix `MM:SS` countdown, cabinet pill, keep-awake toggle, and optional silent double wrist vibration 2 minutes before the bell.
- Added **Wrist Grade Simulator (`WatchGradeSimulator`)**: weighted average projection with `+5 / +4 / +3 / +2` pills and exact count of `5`s needed to reach `4.50` / `3.50`.
- Added rotary crown 3D zoom and right-chord `+`/`-` zoom pills on the 3D Solar System marks screen.
- Added resilient Wear OS DNS resolver with wake-backoff retry and verified IPv4 fallback preserving TLS SNI hostnames, plus crash-safe `hasWatchWebView()` guards.
- Disabled intrusive self-update checks/UI and removed `REQUEST_INSTALL_PACKAGES` / `FileProvider` from the `watch` flavor; hardened `AppUpdater.parseReleaseJson` on `phone` builds to ignore watch APKs.

### 1-Click Phone & Desktop Watch Pairing
- Added local LAN auto-discovery (`GET /ping` on port `8788`) and private-LAN IPv4 validation in `WatchPairingServer`, `WatchCompanionClient`, and Desktop IPC (`watch:discover` / `watch:pair`).
- Added **«Смарт-часы Wear OS»** 1-click pairing panel in Android Phone (`Настройки -> Сеть и фон`) and Desktop (`Настройки -> Часы Wear OS`), plus [scripts/sync-watch-login.sh](scripts/sync-watch-login.sh) for ADB sync.

### CI & Documentation
- Upgraded `.github/workflows/android-ci.yml` to build and test both `phone` and `watch` flavors.
- Updated `README.md`, `CHANGELOG.md`, `desktop/package.json`, and `desktop/arch/PKGBUILD` to `8.1.0`.

## v8.0.0 (2026-12-16)

### Android Core & Security
- Eliminated all `lateinit var` fields in `DataService`, replacing them with safe defaults, `configureSession(...)`, `currentChildOrNull()`, reactive `StateFlow<DiaryUiState>`, and `dataVersion`.
- Added Android Keystore AES-256/GCM token encryption (`SecureTokenStore`) for `access_token`, `mos_refresh_token`, and `client_secret` with transparent legacy plaintext migration.
- Added single-flight `TokenRefreshCoordinator` to prevent parallel token refresh races.
- Replaced reflection-based cache serialization with explicit R8-safe `DiaryCacheManager` (`SCHEMA_VERSION = 2`).
- Migrated background sync from `AlarmManager` to `WorkManager` (`DiarySyncWorker`) with network constraints, HTTP 401 refresh retry, notification deduplication, main-thread `DataService` sync, and `StatusWidget` updates.

### Android Features & Visuals
- Added Quarter GPA Radar (`GradeRadarEngine`) card on Dashboard with customizable visibility toggle.
- Upgraded Focus Timer to persistent app-scoped `FocusTimerController` with `15/25/45/60` min presets, daily completed session & streak statistics, and a live `MM:SS` TopAppBar pill.
- Added 3D Solar System Orbital Time Machine (`-30d / -7d / Today / +7d / +30d`), Saturn Cassini dual-ring division, depth-sorted 3D orbiting Earth Moon, and Mars polar ice caps.
- Added one-tap plain-text copy for daily schedule and active homeworks plus homework urgency badges (`Просрочено`, `Сегодня`, `Завтра`).

### Desktop & Cross-Platform Packaging
- Added 3rd lesson view mode `"Лента"` (cable timeline with breaks), rubber-band bubble dragging with live SVG Bezier updates, and liquid-glass shockwave ripple on stage click.
- Added Quarter GPA Radar on Home, 3D Orbital Time Machine with J2000 planetary longitudes + Cassini division + 3D Moon, one-tap day/homework copy, homework urgency badges, `60 min` + custom focus presets, daily focus statistics, and single-flight token refresh mutex.
- Expanded cross-platform packaging to Linux (`AppImage` + `.deb`), Windows (`portable .exe` + `NSIS Setup .exe`), Arch Linux (`PKGBUILD`), and macOS (`.dmg`).
- Added `.github/workflows/android-ci.yml` and upgraded `.github/workflows/desktop-release.yml`.

## v7.0.1 (2026-12-16)

- Hardened offline-first cache fallback, PIN hashing/lockout, Electron SSRF host allowlist, XSS escaping, and JUnit + Electron smoke test coverage.
