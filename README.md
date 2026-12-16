# MySchool Clean

Монохромный клиент электронного дневника МЭШ (`school.mos.ru`) и Моей школы МО (`authedu.mosreg.ru`) для **Android**, **Wear OS (смарт-часы Xiaomi Watch 2 и др.)**, **Linux (Arch / Debian / Ubuntu)**, **Windows** и **macOS**.

- Без рекламы, без трекеров, без лишних разрешений, единая палитра `#000000` / `#FFFFFF` с точечными красными акцентами `#E55353` только для выходных, каникул, просроченных заданий и ошибок.
- Актуальная версия: **8.1.0** (`versionCode = 181`):
  - Android смартфоны и планшеты: `ru.myschool.clean` (`myschool-clean-8.1.0.apk`)
  - Wear OS смарт-часы: `ru.myschool.clean.wear` (`myschool-clean-watch-8.1.0.apk`, `8.1.0-watch`)
  - Desktop: `MySchool-Clean-8.1.0.AppImage`, `myschool-clean_8.1.0_amd64.deb`, `MySchool-Clean-8.1.0.exe`, `MySchool-Clean-Setup-8.1.0.exe`, `MySchool-Clean-8.1.0.dmg`, `PKGBUILD`

---

## Возможности v8.1.0

### Wear OS — Смарт-часы (`myschool-clean-watch-8.1.0.apk`)
Отдельная сборка (`watch` flavor, `ru.myschool.clean.wear`) для круглых AMOLED-экранов 466×466 (протестирована на живых **Xiaomi Watch 2**, Wear OS 4 / API 34) без навязчивых автообновлений и без лишних разрешений:
- **Геометрия круглого безеля:** верхняя дуговая капсула (`100dp`) и нижний док (`116dp × 30dp`) вписаны в круглый экран без обрезания по краям, 60 декоративных рисок по безелю (отключаются в настройках), `windowSwipeToDismiss=false`, полноэкранные круглые модалки (`WatchFullScreenModal`) для всех деталей уроков, ДЗ и планет.
- **Циферблат урока (`WatchLessonChronograph`):** чистый `#000000` AMOLED-экран с круговой дугой прогресса урока/перемены по безелю, крупными точечными часами обратного отсчета `MM:SS`, бейджем кабинета, переключателем «Экран вкл / Автосон» и тихим двойным вибро-звонком на запястье за 2 минуты до конца урока.
- **Калькулятор балла на запястье (`WatchGradeSimulator`):** мгновенный прогноз среднего балла по любому предмету кнопками `+5 / +4 / +3 / +2` с учетом весов и точным подсчетом, сколько пятерок не хватает до `4.50` / `3.50`.
- **Управление коронкой/безелем (`onRotaryScrollEvent`):** прокрутка списков, деталей, настроек и плавный 3D-зум Солнечной системы оценок вращением коронки (плюс однопальцевые кнопки `+`/`-` на правой хорде экрана).
- **Вход на часах без клавиатуры и без WebView:**
  - **Вход по Wi-Fi в 1 клик с телефона или ПК:** встроенный локальный сервер на порту `8788` с одноразовым 4-значным PIN и автопоиском `/ping`. Из приложения **MySchool Clean** на телефоне или ПК достаточно нажать «Найти часы в Wi-Fi» и ввести 4 цифры с экрана часов.
  - Резервные способы: локальная веб-страница `http://<IP_ЧАСОВ>:8788`, deep-link `myschoolwatch://auth`, ручной ввод токена, скрипт [scripts/sync-watch-login.sh](scripts/sync-watch-login.sh) и демо-режим.
- **Устойчивый DNS для Wear OS:** автоматический повтор при выходе часов из сна (`standby-default`) и резервные IPv4-адреса порталов с сохранением имени хоста для строгого TLS.

### Android — Смартфоны и планшеты (`myschool-clean-8.1.0.apk`)
- **Безопасность и надежность ядра:** отказ от `lateinit var` в `DataService`, шифрование токенов через Android Keystore AES-256/GCM (`SecureTokenStore`), единый `TokenRefreshCoordinator`, не-рефлексивный кэш `DiaryCacheManager`, фоновая синхронизация на `WorkManager` (`DiarySyncWorker`) и виджет `StatusWidget`.
- **Новые функции:**
  - **Подключение часов Wear OS в 1 клик** прямо в `Настройки → Сеть и фон → Смарт-часы Wear OS` (автопоиск часов в Wi-Fi + отправка сессии по 4-значному PIN).
  - **Циферблат урока** и **Калькулятор балла** доступны прямо с главной страницы.
  - **Радар четверти (`GradeRadarEngine`):** предметы в одном шаге от повышения оценки и в зоне риска.
  - **Фоновый фокус-таймер (`FocusTimerController`):** работает после закрытия окна, показывает живую капсулу `MM:SS` в верхней панели, ведет дневную статистику и серию дней (`15 / 25 / 45 / 60 мин`).
  - **3D Солнечная система с машиной времени:** `-30д / -7д / Сегодня / +7д / +30д`, двойные кольца Сатурна с делением Кассини, объемная 3D-Луна, полярные шапки Марса, зум до 10x и притягивание звезд.
  - **Адаптивность и кастомизация:** смартфоны, компактные экраны и планшеты, маскот Люм, 4 режима уроков («Пузыри», «Список», «Лента», «Конструктор»), редактор элементов, погода, JSON-конфиги и маршрутизация VPN/прокси.

### Desktop (`AppImage`, `.deb`, `portable .exe`, `Setup .exe`, `.dmg`, `PKGBUILD`)
- Десктопное приложение на Electron с единой монохромной темой, маскотом Люмом, треем, нативными уведомлениями, безопасным хранилищем `safeStorage` и мьютексом обновления токена.
- **Новый раздел «Часы Wear OS» в настройках:** автопоиск часов в локальной сети Wi-Fi и передача активного аккаунта ПК на часы в 1 клик по 4-значному PIN.
- **Три режима уроков** («Пузыри» с живыми связями Безье и волной Liquid Glass, «Лента», «Список») + правый инспектор с локальными заметками, **Радар четверти**, **3D-машина времени**, **фокус-таймер** (`1-180 мин`), копирование расписания и ДЗ, палитра команд `Ctrl+K` и клавиши `1`-`6`.

---

## Установка

### Wear OS (Xiaomi Watch 2, Galaxy Watch, Pixel Watch)
1. На часах откройте **Настройки → О часах → Версия ПО** (нажмите 7 раз) → **Для разработчиков → Отладка по Wi-Fi** (включите).
2. Скачайте `myschool-clean-watch-8.1.0.apk` из GitHub Releases и установите по ADB:
   ```bash
   adb pair <IP_ЧАСОВ>:<ПОРТ_СОПРЯЖЕНИЯ>
   adb connect <IP_ЧАСОВ>:<ПОРТ_ОТЛАДКИ>
   adb install -r myschool-clean-watch-8.1.0.apk
   ```
3. Запустите **MySchool Watch** на часах → нажмите **«Вход по Wi-Fi»**.
4. На телефоне или ПК откройте **MySchool Clean → Настройки → Часы Wear OS** → нажмите **«Найти часы в Wi-Fi»**, введите 4-значный PIN с экрана часов и нажмите **«Передать аккаунт на часы»**.

### Android (смартфоны и планшеты)
Скачайте подписанный `myschool-clean-8.1.0.apk` из раздела GitHub Releases и установите на устройство (Android 8.0+).

### Linux (Arch / Debian / Ubuntu)
- **AppImage:**
  ```bash
  chmod +x MySchool-Clean-8.1.0.AppImage
  ./MySchool-Clean-8.1.0.AppImage
  ```
- **Debian / Ubuntu (`.deb`):**
  ```bash
  sudo apt install ./myschool-clean_8.1.0_amd64.deb
  ```
- **Arch Linux (`PKGBUILD`, системный пакет `electron`):**
  ```bash
  cd desktop/arch
  makepkg -si
  ```

### Windows и macOS
- **Windows:** портативный `MySchool-Clean-8.1.0.exe` (без установки) или установщик `MySchool-Clean-Setup-8.1.0.exe`.
- **macOS:** образ `MySchool-Clean-8.1.0.dmg`.

---

## Сборка из исходников

### Android (Phone + Wear OS Watch, JDK 21)
```bash
# Тесты обоих flavor
./gradlew testPhoneDebugUnitTest testWatchDebugUnitTest

# Релизный APK для смартфонов/планшетов (ru.myschool.clean)
./gradlew assemblePhoneRelease -x lintVitalAnalyzePhoneRelease -x lintVitalPhoneRelease

# Релизный APK для смарт-часов Wear OS (ru.myschool.clean.wear)
./gradlew assembleWatchRelease -x lintVitalAnalyzeWatchRelease -x lintVitalWatchRelease
```

### Desktop
```bash
cd desktop
npm run check
npm install
npm run build:linux   # AppImage + deb
npm run build:win     # portable .exe + NSIS Setup .exe
npm run build:mac     # macOS .dmg
```
Локальный запуск с системным Electron:
```bash
electron desktop
```
