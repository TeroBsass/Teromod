# Владыка Бездны (Abyssal Sovereign) — как всё устроено и как это улучшать

## Что добавлено
| Что | Где |
|---|---|
| Храм Бездны (структура в Крае, ~33×45, крыша 23 блока) | `data/teromod/structure/abyssal_temple.nbt` + `worldgen/*/abyssal_temple*.json` |
| Блоки: Бездонный кирпич, Бездонная колонна, Алтарь Бога-Дракона | `ModBlocks`, `DragonAltar*.java` |
| Предмет призыва: Печать Бездны (3D-модель, крафт) | `ModItems.ABYSSAL_SIGIL`, `models/item/abyssal_sigil.json`, `recipe/abyssal_sigil.json` |
| GUI алтаря (текст «печатается», слот печати) | `DragonAltarScreen`, `DragonAltarMenu`, `textures/gui/dragon_altar_gui.png` |
| Кинематограф призыва (130 тиков) | `DragonAltarBlockEntity` |
| Босс (логика) | `boss/AbyssalSovereign.java`, `boss/SovereignAction.java` |
| Босс (модель/рендер) | `boss/SovereignModel`, `SovereignRenderer`, `SovereignLayer` (генерируется), текстура `textures/entity/abyssal_sovereign.png` |
| Анимации (JSON, ваши, не ванильные) | `assets/teromod/neoforge/animations/entity/sovereign_*.json` |
| Настройки | `Config.java` → `teromod-common.toml` (секция `boss`) |

Рецепт печати: `E N E / D H D / E S E` — E = Enderite Core, N = Nether Star, D = Dragon's Breath, H = Dragon Head, S = Enderite Ingot. В храмовых сундуках есть небольшой шанс найти редкий слиток/блок алмазов, панцирь шалкера или осколок эха.

## Фазы
1. **Катана** — SLASH_A / SLASH_B / CROSS / LUNGE, парирование, блинк. Урон гасится на 65 % (`boss.armorReduction`), зачарования на оружии предсказуемо «пробивают» броню (Breach 0.25/ур., Sharpness/Smite/Bane/Density/Power/Impaling 0.015/ур., остальные 0.05/ур.); случайного пробития брони у босса нет.
2. **Полёт** — порыв сносит крышу (блоки превращаются в падающие), DIVE-налёты с рубящим ударом катаной, KNEEL (катана в землю → поле лечения со щитом; пока щит не сломан, лечится), LASER с неба. Крыша храма начинается ровно в 10 блоках над алтарём — это сохраняет зазор для взлёта во второй фазе.
3. **Полудракон** — масштаб больше, BREATH (огонь), STOMP (откидывание), CAST (фиолетовые шары). Пробития брони уже нет — урон просто огромный.

Зачарование игрока Imperception тоже игнорирует броню цели по шансу; его уровни теперь дают 15/30/45 % вместо 25/50/75 %.

Три полосы здоровья по `boss.healthPerPhase` (1024 — максимум ванильного атрибута; три фазы = 3072 «жизни» против 200 у дракона, поэтому «в 10 раз больше» достигается ограничением урона за удар `boss.maxDamagePerHit` и лечением). Если нужно ещё жирнее — увеличьте `maxDamagePerHit` вниз (меньше) или `shieldHealth`/`healPerPulse` вверх.

## Как улучшать анимации (главное)
Анимации — это обычные NeoForge JSON-анимации (формат как у Blockbench). Файлы: `assets/teromod/neoforge/animations/entity/sovereign_<имя>.json`.

**Способ А — руками в Blockbench**
1. Создайте модель Modded Entity, кости назовите как в `tools/boss/model_spec.py` (body, head, r_arm, r_forearm, katana, wing_r, tail1 …).
2. Анимируйте, экспортируйте как JSON-анимацию (Animation → Export) и положите поверх нужного `sovereign_*.json`.
3. Имя анимации = имя файла; длительность в тиках берётся из `boss/SovereignAction.java` (поле `length`) — меняйте её, если сделали анимацию длиннее.

**Способ Б — скриптом**: `tools/boss/gen_anim.py` описывает каждую анимацию списками ключевых кадров `(время_с, (x,y,z))`. Добавляйте кадры, меняйте `interp` (`minecraft:linear` / `minecraft:catmullrom`), запускайте `python3 tools/boss/gen_anim.py`.

Важно: анимации **аддитивны** к позе покоя; неповторяющиеся анимации держат последний кадр.

## Как добавить новую атаку
1. Добавьте константу в `SovereignAction` (`NEW(«new», длина_в_тиках)`) и файл `sovereign_new.json`.
2. В `AbyssalSovereign.chooseAttack()` добавьте её в нужную фазу (вес/условие).
3. В `tickAction()` добавьте `case NEW ->` с логикой по `actionTicks` (урон в нужный момент через `meleeHit` / `hurtVictim`, частицы через `level.sendParticles`).
4. Анимация проиграется сама: рендерер читает `actionStates[action]`.

## Как менять модель/текстуру
- Части и размеры: `tools/boss/model_spec.py` (единый источник). Запустите `python tools/boss/gen_tex.py` из корня репозитория: скрипт перерисует текстуру и пересоздаст `SovereignLayer.java`. Рендерер намеренно не накладывает полнояркий emissive-слой, чтобы не было белого свечения.
- Рисовать текстуру можно и вручную в любом редакторе (256×256, UV из `SovereignLayer.java`).

### Разовый экспорт в Blockbench
- Запустите `.\gradlew.bat exportSovereignBlockbench` (Windows) или `./gradlew exportSovereignBlockbench` (Linux/macOS). Python 3 должен быть доступен как `python`.
- Откройте `run/mod-assets/abyssal_sovereign.bbmodel` через **File → Open Model** в Blockbench. Это редактируемый проект Modded Entity: иерархия костей, кубы, позиции/размеры, повороты и UV для текстуры 256×256; PNG текстуры встроен в файл.
- Экспорт — снимок текущего `tools/boss/model_spec.py`, той же спецификации, из которой `gen_tex.py` создаёт `SovereignLayer.java` и UV-раскладку. Gradle не перезаписывает существующий файл, поэтому ручные правки в Blockbench сохраняются. Чтобы намеренно получить свежий снимок, сначала удалите старый `.bbmodel`, затем повторите команду.
- Изменения в `.bbmodel` сами по себе не меняют игру. Чтобы применить геометрию, перенесите нужные pivot/rotation/cube/UV обратно в `tools/boss/model_spec.py` и запустите `python tools/boss/gen_tex.py`; проверьте diff `SovereignLayer.java` и текстуры.

## Идеи для дальнейших улучшений
- Больше ключевых кадров и «follow-through» (запаздывание крыльев/шубы), второй слой шубы.
- Звуки: свой `sounds.json` для ударов, парирования, рёва, лазеров, музыка боссбара.
- Если понадобится emissive-свечение, слой `_glow` можно вернуть отдельно; сейчас он не накладывается, чтобы не было белого свечения.
- Шейдер/частицы: кастомные `ParticleType` для «разреза» вместо ванильных.
- Телеграфирование атак (линии/круги на земле) — частицами перед ударом.
- Заменить рендер на GeckoLib, если захочется Blockbench-анимации с событиями (звук/частицы по кадрам).
- Новый лут: оружие босса (катана) как отдельный предмет.
- Отдельная арена при отсутствии храма (спавн вручную командой `summon teromod:abyssal_sovereign`).

## Честные оговорки
- Код написан без возможности скомпилировать в окружении: возможны мелкие ошибки API NeoForge 26.3 — пришлите лог `gradlew runClient`, исправлю.
- Числа World Bosses не удалось найти, значения в конфиге с запасом — подкрутите в `teromod-common.toml`.
- «Эффекты не накладываются при зачаровании нагрудника» реализовано буквально: любая чара на нагруднике блокирует эффекты.
