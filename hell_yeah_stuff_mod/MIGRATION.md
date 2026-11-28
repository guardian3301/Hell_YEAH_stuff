# Миграция: minicrossbow → hell_yeah_stuff + цепкий болт

## Что в архиве

Полное дерево `src/main/java` + `src/main/resources` с новым пакетом
`com.example.hell_yeah_stuff` и MODID `hell_yeah_stuff`.

Новое:
- `item/GrappleBoltItem.java` — предмет «Цепкий болт» (Grapple Bolt),
  боеприпас мульти-арбалета; `extends ArrowItem`
- `entity/GrappleBoltEntity.java` — логика крюка (якорь → подтягивание → отцепление)
- `client/GrappleBoltRenderer.java`, `client/GrappleRopeRenderer.java`,
  `client/GrappleCrosshairOverlay.java`
- Предикат модели `hell_yeah_stuff:grapple` + модель `multi_crossbow_grapple_bolt`
  (в `models/item/multi_crossbow.json`, рядом с `explosive`, `amethyst`, `grenades`)
- Рецепт `recipe/grapple_bolt.json` (shapeless): болт + кожа + 2 нити → 1 цепкий болт

## Механика болта

1. Заряжается в мульти-арбалет как обычный болт (`SUPPORTED_AMMO`).
2. Выстрел → болт втыкается в блок (якорь). Попадание по мобу = обычный
   малый урон стрелы (baseDamage 1.0), без зацепа.
3. Длина троса фиксируется в момент зацепа по дистанции до стрелка и
   ограничена `MIN_ROPE_LENGTH` (1.5) … `MAX_ROPE_LENGTH` (24) блоками.
4. Подтягивание идёт автоматически, пока болт воткнут: сила `PULL_FORCE`
   направлена строго на болт и работает, только если якорь минимум на
   `PULL_MIN_ANCHOR_ABOVE` (1 блок) выше ног. Подтяг останавливается на
   `PULL_STOP_FRACTION` (2/3) исходной длины троса, дальше — чистый маятник.
5. ПКМ с арбалетом в руке при активном болте — отцепление с рывком
   (`DETACH_DASH` 0.85 бл/тик по взгляду, вертикаль не ниже
   `DETACH_DASH_UP` 0.25). Болт при этом уничтожается
   (одноразовый, `pickup = DISALLOWED`).
6. «Верность» болт читает с оружия, из которого стреляли (`Enchantments.LOYALTY`):
   если уровень > 0, после отцепа болт летит к стрелку и подбирается
   (`pickup = ALLOWED`). Ванильная «Верность» на мульти-арбалет не ставится,
   поэтому в обычной игре ветка возврата не срабатывает — она остаётся
   задел на датапак/кастомное зачарование.
7. Один крюк за раз: новый выстрел удаляет старый болт.
8. Трос рвётся, если игрок ушёл дальше `MAX_ROPE_LENGTH × BREAK_FACTOR`
   (24 × 1.25 = 30 блоков); если блок-якорь сломали — крюк слетает.
   Как у любой стрелы, воткнутый болт деспаунится через 60 секунд
   (`AbstractArrow#tickDespawn`, `life >= 1200`).

Настройки в `GrappleBoltEntity`: `PULL_FORCE` (0.08),
`PULL_STOP_FRACTION` (2/3), `PULL_MIN_ANCHOR_ABOVE` (1.0),
`MAX_ROPE_LENGTH` (24), `MIN_ROPE_LENGTH` (1.5), `BREAK_FACTOR` (1.25),
`ROPE_SPRING` (0.25) / `ROPE_SPRING_MAX` (0.35), `SWING_INPUT_FORCE` (0.035),
`SWING_INERTIA` (1.06) / `SWING_MAX_SPEED` (1.6), `DETACH_DASH` (0.85),
`DETACH_DASH_UP` (0.25), `ANCHOR_UNRESOLVED_GRACE_TICKS` (60).

## Что нужно сделать вручную

1. **Переименованные классы.** В старом minicrossbow были `DartEntity` и
   `ExplosiveDartEntity`; сейчас это `entity/IronDartEntity.java` (дротик
   рельсового арбалета) и `entity/ExplosiveBoltEntity.java` (взрывной болт).
   Обычный болт мульти-арбалета — отдельный, новый класс
   `entity/BoltEntity.java`. В своих файлах (если они остались)
   поменяйте первую строку пакета и импорты:
   `com.example.minicrossbow.*` → `com.example.hell_yeah_stuff.*`
   (в IDE: Refactor → Rename Package на корневом пакете сделает всё сразу).
2. **ModItems / ModEntities / ModCreativeTabs** — актуальные версии лежат в
   `registry/`. Маркеров `>>> NEW` в коде больше нет: файлы уже полные,
   ничего построчно переносить не нужно. Если ваши оригиналы отличаются
   (durability, размеры сущностей, вкладки) — сравните их с текущими.
3. **Текстуры**: папка `assets/minicrossbow/textures` переехала в
   `assets/hell_yeah_stuff/textures`. Новые текстуры крюка уже на месте:
   - `textures/item/grapple_bolt.png`
   - `textures/item/multi_crossbow_grapple_bolt.png`
   - `textures/entity/projectiles/grapple_bolt.png`
   Если какой-то из них нет — будет чёрно-фиолетовая заглушка (не краш),
   можно временно указать текстуры болта в json/рендере.
4. **Удалите старые папки** `assets/minicrossbow` и `data/minicrossbow`
   и старый пакет `com/example/minicrossbow`.
5. **gradle.properties / build.gradle**: если там задан `mod_id=minicrossbow` или
   `group=com.example.minicrossbow` — обновите на `hell_yeah_stuff`.
6. Старые миры: предметы/сущности со старым id `minicrossbow:*` исчезнут
   при загрузке мира (смена mod id ломает совместимость сохранений).
