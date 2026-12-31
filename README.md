# Mechanical Integrity: Create 1.21.1-1.0.0-alpha

> **Статус: alpha.** Это первый тестовый выпуск. Канал релиза на Modrinth — **Alpha**; возможны ошибки и изменения функций до стабильного релиза.

Мод для Minecraft **1.21.1 (NeoForge)**, который следит за целостностью кинетических сетей Create, предупреждает о перегрузке и защищает физические конструкции от дюпа предметов.

Первый выпуск объединяет проверенные фиксы из **Create Dupe Fix 1.21.1-1.3** (с сохранением авторства, MIT) и новые функции мониторинга механической нагрузки.

---

## Возможности

### Мониторинг кинетических сетей (новое)

- **Stress Monitor** — периодически проверяет активные кинетические сети сервера и определяет их состояние:
  - `OK` — нагрузка ниже порога предупреждения;
  - `WARNING` — нагрузка достигла `stressWarningPercent` (по умолчанию 85%);
  - `OVERLOADED` — стресс превышает выработку (сеть перегружена).
- **Уведомления** — при входе сети в `WARNING`/`OVERLOADED` мод пишет предупреждение в лог сервера и (если `notifyOperators`) в чат операторам (уровень прав 2). Повторные уведомления ограничены кулдауном `stressAlertCooldownSeconds`; переход `WARNING → OVERLOADED` сообщается сразу. Когда нагрузка возвращается в норму, приходит уведомление о восстановлении.
- **Показания в очках инженера** — при включённом `showStressInGoggles` в подсказке Create для кинетических блоков и генераторов появляется строка `Network load: 87% (435 / 500 SU)` с цветовой индикацией и пометкой `HIGH LOAD` / `OVERLOADED`.
- **Диагностика** — команда `/mechintegrity diagnose` показывает самые нагруженные сети с координатами, нагрузкой в SU, числом блоков и источников.

### Защита от дюпа (из Create Dupe Fix 1.3)

- Дюп предметов из инвентарных блоков Create (вороны/раздатчики, механические руки) при сборке/разборке конструкций Sable/Aeronautics.
- Блокировка `Block.popResource` и принудительное `canSurvive` во время сборки/разборки.
- Блокировка дропа со скатертей/полок (`TableClothBlockEntity.destroy()`).
- Проверка существования соединения цепного конвейера при отключении.
- Совместимость Create Big Cannons и Sable (`CBCSableCompatMixin`, только при установленном Create Big Cannons).
- Копи-блоки Copycats+ обрабатываются автоматически при наличии Copycats+; без него мод работает как обычно.
- Каждый фикс теперь действительно управляется своей опцией в конфиге.

---

## Команды

Команда доступна операторам (уровень прав 2), работает на выделенном сервере, в консоли и через RCON.

| Команда | Описание |
|---|---|
| `/mechintegrity` или `/mechintegrity status` | Версия, состояние всех опций, сводка по сетям, наличие Copycats+ и Create Big Cannons |
| `/mechintegrity diagnose [limit]` | Топ загруженных кинетических сетей: состояние, измерение, координаты, нагрузка, число блоков/источников (`limit` от 1 до 20, по умолчанию 5) |
| `/mechintegrity reload` | Перечитывает `config/mechanical_integrity.json` без перезапуска, сбрасывает историю уведомлений |
| `/mechintegrity reset` | Сбрасывает историю и кулдауны уведомлений |

---

## Конфигурация

Файл создаётся автоматически: `config/mechanical_integrity.json`.

| Параметр | По умолчанию | Описание |
|---|---|---|
| `fixInventoryBlocks` | `true` | Фикс дропа из инвентарных блоков Create при сборке/разборке |
| `fixBlockPopResource` | `true` | Блокировка `Block.popResource` при сборке/разборке |
| `fixAttachments` | `true` | Копи-блоки Copycats+, `canSurvive`, дроп при сборке/разборке |
| `fixTableClothDupe` | `true` | Блокировка дропа со скатертей/полок |
| `fixChainConveyorDupe` | `true` | Проверка соединений цепного конвейера при отключении |
| `fixCBCSableCompat` | `true` | Совместимость Create Big Cannons и Sable |
| `stressMonitorEnabled` | `true` | Включить мониторинг кинетических сетей |
| `stressMonitorIntervalTicks` | `100` | Интервал проверки в тиках (20–72000) |
| `stressWarningPercent` | `85.0` | Порог предупреждения в процентах (1–100) |
| `stressAlertCooldownSeconds` | `60` | Кулдаун повторных уведомлений в секундах (0–86400) |
| `notifyOperators` | `true` | Отправлять уведомления операторам в чат |
| `showStressInGoggles` | `true` | Показывать нагрузку сети в очках инженера |
| `checkForUpdates` | `true` | Проверка обновлений на Modrinth при запуске |
| `enableLogging` | `false` | Дополнительные сообщения в лог |

Особенности загрузки конфига:

- файл читается и пишется в UTF-8;
- отсутствующие в старом файле параметры дополняются значениями по умолчанию;
- битый JSON не роняет мод и **не перезаписывает** файл — используются текущие настройки, а `/mechintegrity reload` сообщает об ошибке;
- запись идёт через временный файл, чтобы не повредить конфиг при сбое.

---

## Совместимость

- Minecraft `1.21.1`
- NeoForge `21.1.228+`
- Create `6.0.10+mc1.21.1` — обязательно
- Sable `2.0.3+mc1.21.1` — обязательно
- Create Aeronautics `1.3.0+mc1.21.1` — обязательно
- Copycats+ `3.0.4+` — необязательно (фиксы включаются автоматически при установке)
- Create Big Cannons — необязательно (совместимость при установке)

---

## Установка

1. Скачайте `mechanical_integrity-1.21.1-1.0.0-alpha.jar`.
2. Поместите файл в папку `mods` клиента или сервера.
3. Запустите игру/сервер — конфиг `config/mechanical_integrity.json` создастся автоматически.
4. При необходимости отредактируйте конфиг и выполните `/mechintegrity reload`.

---

## Сборка

Нужен JDK 21.

```powershell
.\gradlew.bat build
```

Готовый JAR: `build/libs/mechanical_integrity-1.21.1-1.0.0-alpha.jar`.

Запуск в dev-окружении:

```powershell
.\gradlew.bat runClient
.\gradlew.bat runServer
```

---

## Английская версия

**Mechanical Integrity: Create** is a NeoForge 1.21.1 mod for Create that monitors kinetic network stress, alerts operators about overloaded networks, shows network load in engineer's goggles, and protects Sable/Aeronautics contraptions from item duplication.

> **Status: alpha.** This is the first test release. The Modrinth release channel is **Alpha**; features may change and bugs are possible before the stable release.

### Features

- **Stress Monitor**: periodically scans loaded kinetic networks on the server and classifies them as `OK`, `WARNING` (load at or above `stressWarningPercent`, default 85%) or `OVERLOADED` (stress exceeds capacity).
- **Alerts**: warnings go to the server log and, with `notifyOperators`, to players with permission level 2. Repeated alerts respect `stressAlertCooldownSeconds`; escalation from `WARNING` to `OVERLOADED` is reported immediately, and recovery is announced when the network returns to normal.
- **Engineer's goggles readout**: with `showStressInGoggles`, kinetic blocks and generators show `Network load: 87% (435 / 500 SU)` with colour coding and `HIGH LOAD` / `OVERLOADED` markers.
- **Diagnostics**: `/mechintegrity diagnose [limit]` lists the most loaded networks with dimension, coordinates, stress, capacity, member and source counts.
- **Dupe protection**: inventory block drops, `Block.popResource`, attachment survival/drops, tablecloth/shelf drops, chain conveyor connection validation and Create Big Cannons + Sable compatibility. Copycats+ and Create Big Cannons are optional integrations.

### Commands (permission level 2; server console and RCON supported)

- `/mechintegrity` or `/mechintegrity status` — status and summary
- `/mechintegrity diagnose [limit]` — top loaded networks (1–20, default 5)
- `/mechintegrity reload` — reload `config/mechanical_integrity.json`
- `/mechintegrity reset` — clear alert history and cooldowns

### Config

`config/mechanical_integrity.json` is created automatically. Missing options are filled from defaults; malformed JSON never crashes the mod or overwrites the file; saving is atomic.

| Option | Default | Purpose |
|---|---|---|
| `fixInventoryBlocks` | `true` | Block inventory block drops during assembly/disassembly |
| `fixBlockPopResource` | `true` | Block `Block.popResource` during assembly/disassembly |
| `fixAttachments` | `true` | Copycats+ copycat drops, `canSurvive`, attachment drops |
| `fixTableClothDupe` | `true` | Block tablecloth/shelf drops during assembly/disassembly |
| `fixChainConveyorDupe` | `true` | Validate chain conveyor connections on disconnect |
| `fixCBCSableCompat` | `true` | Create Big Cannons + Sable compatibility |
| `stressMonitorEnabled` | `true` | Enable kinetic network monitoring |
| `stressMonitorIntervalTicks` | `100` | Scan interval in ticks (20–72000) |
| `stressWarningPercent` | `85.0` | Warning threshold in percent (1–100) |
| `stressAlertCooldownSeconds` | `60` | Repeat alert cooldown in seconds (0–86400) |
| `notifyOperators` | `true` | Send alerts to operators in chat |
| `showStressInGoggles` | `true` | Show network load in engineer's goggles |
| `checkForUpdates` | `true` | Check Modrinth for updates on startup |
| `enableLogging` | `false` | Extra log messages |

### Build

Requires JDK 21: run `.\gradlew.bat build`; the JAR is placed in `build/libs/`.

---

## Авторство и лицензия

- Автор: **gig0v1ch69**
- Защита от дюпа основана на **Create Dupe Fix 1.21.1-1.3** — Copyright (c) 2026 **Kl_Asdk**, лицензия MIT. Исходный проект: https://github.com/gig0v1ch69/create-dupe-fix
- Лицензия проекта: **MIT** (см. `LICENSE` и `NOTICE`).
