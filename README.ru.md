<p align="center">
  <img src="src/main/resources/logo.png" alt="Логотип Project Gambling" width="160" height="160">
</p>

<p align="center"><a href="README.md">English</a> · <strong>Русский</strong></p>

<h1 align="center">Project Gambling</h1>

<p align="center">Четыре мини-игры на EMC прямо в столе или планшете трансмутации ProjectE.</p>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/projecte-gambling"><img src="https://img.shields.io/badge/CurseForge-Download-F16436?style=for-the-badge&amp;logo=curseforge&amp;logoColor=white" alt="Скачать на CurseForge"></a>
  <a href="https://github.com/LockDoor3/ProjectE-Gambling"><img src="https://img.shields.io/badge/GitHub-Source-24292F?style=for-the-badge&amp;logo=github" alt="Исходники на GitHub"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.20.1-4D7C36?style=flat-square" alt="Minecraft 1.20.1">
  <img src="https://img.shields.io/badge/Forge-47.4.28%2B-E09542?style=flat-square" alt="Forge от 47.4.28 в ветке 47.x">
  <img src="https://img.shields.io/badge/Java-17-C55530?style=flat-square" alt="Java 17">
  <img src="https://img.shields.io/badge/Forge_release-1.0.2-8652C7?style=flat-square" alt="Версия Forge 1.0.2">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-238357?style=flat-square" alt="Лицензия MIT"></a>
</p>

## Быстрый старт

1. Скачай [Project Gambling с CurseForge][curseforge] и [ProjectE PE1.0.1][projecte].
2. Положи оба JAR в папку `mods/` профиля с **Minecraft 1.20.1**, **Java 17** и **Forge 47.4.28 или новее в ветке 47.x**.
3. Открой **стол** или **планшет трансмутации** и нажми **«Азартные игры»**.

Подробности для одиночной игры, выделенного сервера и обновления со старой сборки есть в [инструкции по установке](docs/INSTALL.ru.md).

> Все ставки и выплаты используют только внутриигровой EMC.

## Мини-игры

| Режим | Как играть |
| --- | --- |
| **Краш** | Множитель растёт. Забери выплату до обвала или задай множитель для автовывода. |
| **Рулетка** | Выбери чётное, нечётное, ноль или одну из трёх дюжин. Когда лента остановится, появятся выпавшее число и чистый итог ставки. |
| **Апгрейдер** | Укажи желаемую выплату и посмотри шанс успеха. Можно выбрать готовый множитель или процент. |
| **Сапёр** | Выстави от 1 до 24 мин на поле 5×5. Открывай безопасные клетки для роста множителя и забери выплату, пока не попалась мина. Автооткрытие выбирает по одной клетке за раз. |

## История, настройки и языки

- **История и статистика.** Последние 50 раундов с фильтром по играм. В статистике есть оборот, общая сумма выплат, чистый итог и процент побед.
- **Сокращения EMC.** Можно вводить `1k`, `1kk` или `1m`, `1b` и `1t`. Сокращение вроде `1.5k` тоже работает, если в итоге получается целое число EMC.
- **Настройки.** Можно менять длительность прокрутки рулетки и апгрейдера и громкость звуков результатов. Язык интерфейса берётся из настроек Minecraft.

Поддерживаются 15 языков, включая русский, английский, украинский, немецкий, французский, испанский, итальянский, польский, чешский, турецкий, бразильский португальский, японский, корейский и две версии китайского.

## Документация

| Раздел | Что внутри |
| --- | --- |
| [Установка](docs/INSTALL.ru.md) | Скачивание, версии, настройка клиента и сервера |
| [Руководство по игре](GUIDE.md) | Правила, управление, ввод ставок и настройки сервера · EN |
| [Список изменений](CHANGELOG.md) | Изменения в версиях Forge и NeoForge · EN |
| [Сторонние материалы](THIRD-PARTY.md) | Сведения об аудио и зависимостях · EN |

### Для разработчиков

Положи `ProjectE-1.20.1-PE1.0.1.jar` в `libs/`. Запусти `gradlew.bat build` на Windows или `./gradlew build` на Linux и macOS. JAR появится в `build/libs/`. Задача `gamblingMathTest` запускает проверки игровых правил, а `checkLocales` проверяет ключи переводов.

Код распространяется по [лицензии MIT](LICENSE). Автор — **SSS_Loc**. Project Gambling — независимый неофициальный аддон для ProjectE. Проект не связан с разработчиками ProjectE.

[curseforge]: https://www.curseforge.com/minecraft/mc-mods/projecte-gambling
[projecte]: https://www.curseforge.com/minecraft/mc-mods/projecte/files/4901949
