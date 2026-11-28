# Как воспроизвести частицу в стиле «пинга монокля»

Практическое руководство: как сделать плоскую (билборд/фиксированно-ориентированную) частицу
собственного типа и повесить её на снаряд — на примере снаряда-«разреза» (`slash projectile`).

Все сниппеты ниже **скомпилированы** против NeoForge 21.1.262 / Minecraft 1.21.1 и проходят
`javac` без ошибок. Структура файлов повторяет то, как это уже сделано в моде для
`AmethystMonoclePing`, поэтому новый код встанет рядом без конфликтов.

---

## 0. Из чего вообще состоит частица

Частица в NeoForge — это **семь независимых звеньев**. Забыть любое = частица не появится или
упадёт рендер-поток. Порядок ниже — он же порядок реализации.

| № | Звено | Где лежит | Если забыть |
|---|---|---|---|
| 1 | `ParticleType` в реестре | `ModParticles.java` | `/particle` не знает имя, `sendParticles` бросает исключение |
| 2 | JSON-ассет | `assets/<modid>/particles/<id>.json` | частица невидима (нет спрайта) |
| 3 | Текстура(ы) | `assets/<modid>/textures/particle/<...>.png` | битые/чёрные квадраты |
| 4 | Клиентская регистрация провайдера | `ModClientParticles.java` | частица не создаётся вообще |
| 5 | Класс частицы | `particles/custom/` | — |
| 6 | Спавн (сервер или клиент) | способность / снаряд | ничего не появляется |
| 7 | Ориентация и размер квада | внутри класса | квад «в камере» или гигантский |

Ключевая идея «пинга монокля»: **это обычный `TextureSheetParticle`, у которого переопределён
`renderRotatedQuad` и подставлена фиксированная ориентация**. Никакого кастомного
`ParticleRenderType` не нужно — хватает штатного `PARTICLE_SHEET_TRANSLUCENT`.

---

## 1. Тип частицы

### 1.1. Простой вариант — `SimpleParticleType`

Годится, когда частице **не нужны данные** (только позиция). Именно так сделан пинг монокля:
шесть отдельных типов, по одному на грань.

```java
public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
        DeferredRegister.create(Registries.PARTICLE_TYPE, AmethystShield.MOD_ID);

// аргумент true = overrideLimiter (частица игнорирует ванильный лимит дистанции)
public static final Supplier<SimpleParticleType> AMETHYST_MONOCLE_PING_UP =
        PARTICLE_TYPES.register("amethyst_monocle_ping_up", () -> new SimpleParticleType(true));
```

### 1.2. Вариант с данными — для снаряда

Для «разреза» простого типа **не хватает**. Причина: `ParticleProvider#createParticle` получает
`velocityX/Y/Z`, но это **разброс из `sendParticles`**, а не собственная скорость снаряда.
Если выставить разброс нулевым (а для разреза это обязательно, иначе он «дрожит»), направление
полёта до клиента не дойдёт.

Правильное решение — свой `ParticleOptions` с полезной нагрузкой:

```java
public record SlashParticleOptions(Vector3f direction) implements ParticleOptions {

    public static final MapCodec<SlashParticleOptions> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
            ExtraCodecs.VECTOR3F.fieldOf("direction").forGetter(SlashParticleOptions::direction)
    ).apply(builder, SlashParticleOptions::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SlashParticleOptions> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VECTOR3F, SlashParticleOptions::direction,
            SlashParticleOptions::new
    );

    @Override
    public ParticleType<SlashParticleOptions> getType() {
        return ModParticles.SLASH_CUT.get();
    }
}
```

И отдельный класс типа (не анонимный — почему, см. §7.8):

```java
public class SlashParticleType extends ParticleType<SlashParticleOptions> {
    public SlashParticleType() {
        // false = ванильный лимитер может её отбросить; для косметического следа это нормально
        super(false);
    }

    @Override
    public MapCodec<SlashParticleOptions> codec() {
        return SlashParticleOptions.CODEC;
    }

    @Override
    public StreamCodec<? super RegistryFriendlyByteBuf, SlashParticleOptions> streamCodec() {
        return SlashParticleOptions.STREAM_CODEC;
    }
}
```

Регистрация:

```java
public static final Supplier<ParticleType<SlashParticleOptions>> SLASH_CUT =
        PARTICLE_TYPES.register("slash_cut", SlashParticleType::new);
```

> `codec()` и `streamCodec()` обязательны, потому что они абстрактные в `ParticleType`.
> `codec()` нужен для датапаков и `/particle`, `streamCodec()` — для сети.

---

## 2. Ассеты

### 2.1. JSON

`src/main/resources/assets/amyshield/particles/slash_cut.json`

```json
{
  "textures": [
    "amyshield:slash_cut/slash_cut_0",
    "amyshield:slash_cut/slash_cut_1",
    "amyshield:slash_cut/slash_cut_2"
  ]
}
```

Правила:

* имя файла **обязано** совпадать с id типа (`slash_cut`), иначе провайдер не найдёт спрайт;
* пути указываются **без** `textures/particle/` и **без** `.png`;
* порядок в массиве — это кадры анимации. `setSpriteFromAge(sprites)` сам разложит их по
  времени жизни: при `lifetime = 10` и 3 кадрах каждый держится ~3.3 тика;
* один кадр — тоже валидно (так сделан `amethyst_crit_particle.json`).

### 2.2. Текстуры

```
src/main/resources/assets/amyshield/textures/particle/slash_cut/slash_cut_0.png
                                                          /slash_cut_1.png
                                                          /slash_cut_2.png
```

* **обязательно RGBA** (с альфой). Прозрачный фон — часть картинки;
* размер — квадрат, обычно 16×16 или 32×32. Не обязан быть степенью двойки, но так принято;
* рисуйте «кольцо» с отступом от края примерно 12% — тогда при `quadSize = 0.5` видимая часть
  гарантированно остаётся внутри габарита блока (см. §6.2).

---

## 3. Класс частицы

### 3.1. Каркас (тот же, что у пинга)

```java
public class SlashCutParticle extends TextureSheetParticle {
    private static final Vector3f QUAD_NORMAL = new Vector3f(0.0F, 0.0F, 1.0F);

    private final SpriteSet sprites;
    private final Quaternionf rotation;

    protected SlashCutParticle(ClientLevel level, double x, double y, double z,
                               SpriteSet sprites, Vector3f direction) {
        super(level, x, y, z);

        this.sprites = sprites;
        this.rotation = new Quaternionf().rotationTo(QUAD_NORMAL, safeDirection(direction));
        this.age = 0;
        this.lifetime = 10;
        this.quadSize = 0.75F;      // половина стороны квада: рисуется 2 * quadSize блоков
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 1.0F;
        // ОБЯЗАТЕЛЬНО: без спрайта getU0() бросает NPE в рендер-потоке
        this.setSpriteFromAge(sprites);
    }

    /** rotationTo делит на длину: нулевой вектор даст NaN и квад исчезнет. */
    private static Vector3f safeDirection(Vector3f direction) {
        if (direction == null) {
            return new Vector3f(QUAD_NORMAL);
        }
        Vector3f normalized = new Vector3f(direction);
        if (normalized.lengthSquared() < 1.0E-6F) {
            return new Vector3f(QUAD_NORMAL);
        }
        return normalized.normalize();
    }

    @Override
    protected void renderRotatedQuad(VertexConsumer buffer, Quaternionf cameraRotation,
                                     float x, float y, float z, float partialTick) {
        // Игнорируем поворот камеры: «разрез» должен держать ориентацию в мире.
        super.renderRotatedQuad(buffer, this.rotation, x, y, z, partialTick);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
        } else {
            this.setSpriteFromAge(this.sprites);
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
```

### 3.2. Провайдер

```java
@OnlyIn(Dist.CLIENT)
public static class Factory implements ParticleProvider<SlashParticleOptions> {
    private final SpriteSet sprites;

    public Factory(SpriteSet sprites) {
        this.sprites = sprites;
    }

    @Override
    public @Nullable SlashCutParticle createParticle(SlashParticleOptions options, ClientLevel level,
                                                     double x, double y, double z,
                                                     double velocityX, double velocityY, double velocityZ) {
        return new SlashCutParticle(level, x, y, z, this.sprites, options.direction());
    }
}
```

Для `SimpleParticleType` сигнатура та же, только первый параметр — `SimpleParticleType type`.
Так сделано у `AmethystMonoclePing.Factory`, где грань передаётся через конструктор фабрики.

---

## 4. Клиентская регистрация

```java
public static void onRegister(RegisterParticleProvidersEvent event) {
    event.registerSpriteSet(ModParticles.SLASH_CUT.get(), SlashCutParticle.Factory::new);
}
```

Вызов из конструктора клиентского мода (как в `AmethystShieldClient`):

```java
public AmethystShieldClient(IEventBus modEventBus) {
    modEventBus.addListener(this::registerParticles);
}

private void registerParticles(RegisterParticleProvidersEvent event) {
    ModClientParticles.onRegister(event);
}
```

Выбор метода регистрации:

| Метод | Когда |
|---|---|
| `registerSpriteSet(type, SpriteSet -> provider)` | **наш случай**: JSON + анимация кадров |
| `registerSprite(type, ParticleProvider.Sprite)` | один спрайт, без анимации |
| `registerSpecial(type, provider)` | тип **без** JSON-ассета (рисуется кодом) |

> Регистрация должна идти на **mod bus** (`RegisterParticleProvidersEvent` — `IModBusEvent`),
> а не на `NeoForge.EVENT_BUS`. Иначе провайдер не зарегистрируется и частица молча исчезнет.


---

## 5. Спавн

### 5.1. С сервера (для снаряда — правильный путь)

```java
public static void spawnCut(ServerLevel level, Entity projectile) {
    Vec3 motion = projectile.getDeltaMovement();
    if (motion.lengthSqr() < 1.0E-6) {
        return;   // снаряд стоит: направления нет
    }
    Vector3f direction = new Vector3f((float) motion.x, (float) motion.y, (float) motion.z).normalize();

    level.sendParticles(
            new SlashParticleOptions(direction),
            projectile.getX(), projectile.getY(), projectile.getZ(),
            1,              // count
            0.0, 0.0, 0.0,  // delta = разброс: для разреза строго 0
            0.0);           // speed: наш провайдер его не использует
}
```

Разбор `sendParticles(ParticleOptions, x, y, z, count, dx, dy, dz, speed)`:

| Параметр | Смысл | Для разреза |
|---|---|---|
| `count` | сколько частиц создать | `1` |
| `dx, dy, dz` | **разброс** позиции (гаусс), не скорость | `0` |
| `speed` | множитель случайной скорости | `0` |

Ключевой момент: `dx/dy/dz` попадают в провайдер как `velocityX/Y/Z`, но это **разброс**, а не
скорость снаряда. Поэтому направление передаётся в payload, а не через эти аргументы.

### 5.2. С клиента

```java
Minecraft.getInstance().level.addParticle(
        new SlashParticleOptions(direction),
        x, y, z, 0.0, 0.0, 0.0);
```

Клиентский спавн видит только этот клиент. Для мультиплеера — всегда серверный путь.

### 5.3. Ручная проверка без кода

```
/particle amyshield:slash_cut ~ ~1 ~ 0 0 0 0 1
```

Порядок аргументов: `name pos delta speed count`. Если частица появилась — звенья 1–4 рабочие,
остаётся отладка ориентации и размера.


---

## 6. Ориентация и размер — самое тонкое место

### 6.1. Как устроен квад

Из декомпилированного `SingleQuadParticle`:

```java
float f = this.getQuadSize(partialTick);
renderVertex(...,  1.0F, -1.0F, f, ...);
renderVertex(...,  1.0F,  1.0F, f, ...);
renderVertex(..., -1.0F,  1.0F, f, ...);
renderVertex(..., -1.0F, -1.0F, f, ...);
```

а внутри `renderVertex`:

```java
new Vector3f(px, py, 0.0F).rotate(rotation).mul(size).add(x, y, z)
```

Отсюда два практических вывода:

1. **Сторона квада = `2 * quadSize`.** `quadSize = 0.5` → квад ровно 1 блок;
   `quadSize = 0.25` → полблока. Значение по умолчанию —
   `0.1 * (random.nextFloat() * 0.5F + 0.5F) * 2`, то есть 0.1…0.2, поэтому «дефолтная»
   частица такая мелкая.
2. Квад **лежит в плоскости XY и смотрит в +Z**. Значит для разреза нужно повернуть +Z
   на направление полёта: `new Quaternionf().rotationTo(new Vector3f(0, 0, 1), direction)`.

Проверено на JOML 1.10.5 — `rotationTo` корректно отрабатывает и противоположный вектор,
и вертикаль, `+Z` уходит точно в цель:

```
forward  +Z   -> +Z maps to ( 0.00,  0.00,  1.00)
backward -Z   -> +Z maps to ( 0.00,  0.00, -1.00)
up            -> +Z maps to ( 0.00,  1.00,  0.00)
down          -> +Z maps to ( 0.00, -1.00,  0.00)
diag (1,1,1)  -> +Z maps to ( 0.58,  0.58,  0.58)
```

### 6.2. Держим частицу «на блоке» (случай пинга монокля)

Если частица должна визуально сидеть на грани блока, а не висеть в воздухе:

* ставьте её в **центр грани**, а не в точку попадания луча — иначе при `quadSize = 0.5`
  она торчит за край блока;
* смещайте по **нормали грани**, а не по осям вручную. Смещение по неверной оси уводит квад
  **внутрь** блока, где его съедает depth-тест:

```java
private static final double FACE_OFFSET = 0.03;   // ~0.5 пикселя, только против z-fighting

private static Vec3 faceCenter(BlockPos pos, Direction facing) {
    return Vec3.atCenterOf(pos).relative(facing, 0.5 + FACE_OFFSET);
}
```

* при `quadSize = 0.5` (квад 1×1 блок) рисунок должен занимать ~0.75 ширины — тогда до края
  блока остаётся 0.125 блока запаса с каждой стороны.

### 6.3. Ориентация по граням без `switch`

Для пинга монокля ориентация задаётся таблицей поворотов:

| Грань | Поворот |
|---|---|
| `SOUTH` | без поворота (квад уже смотрит в +Z) |
| `NORTH` | `rotateX(180°)` |
| `UP` | `rotateX(-90°)` |
| `DOWN` | `rotateX(+90°)` |
| `WEST` | `rotateY(-90°)` |
| `EAST` | `rotateY(+90°)` |

Реализовано **цепочкой `if`**, а не `switch` по enum — причина в §7.1.


---

## 7. Подводные камни (все проверены на практике)

### 7.1. Не используйте `switch` по enum в пути частицы

`javac` компилирует `switch` по enum в **синтетический switch-map класс** (`ModParticles$2`).
JVM грузит его **лениво**, при первом попадании в `switch`. Если класс не загрузился
(например, jar мода подменили на работающей игре), вы получите `NoClassDefFoundError` ровно
в момент спавна частицы — то есть «краш при первом пинге».

Именно так падал этот мод: `AmethystMonocleItem$2` в `faceCenter` → `pingVein` → `onPing`.
Поэтому и `rotationFor(facing)`, и `spawnPing(...)` написаны цепочкой `if`.

### 7.2. Спрайт обязателен в конструкторе

Без `this.setSpriteFromAge(sprites)` (или `setSprite(...)`) вызов `getU0()` внутри
`renderRotatedQuad` бросит `NullPointerException` **в рендер-потоке**. Это самый частый
вариант «частица не появилась, а игра упала».

### 7.3. Имя JSON = id типа

`assets/<modid>/particles/<id>.json`. Расхождение в один символ — спрайт не найден,
частица не рисуется, при этом **никакой ошибки в логе нет**.

### 7.4. Текстура должна быть RGBA

PNG без альфы даст чёрный квадрат вокруг рисунка. Используйте `PARTICLE_SHEET_TRANSLUCENT`,
а не `..._OPAQUE` (у последнего нет блендинга).

### 7.5. Регистрация — на mod bus

`RegisterParticleProvidersEvent` реализует `IModBusEvent`. Подписка на `NeoForge.EVENT_BUS`
не сработает, и частица молча исчезнет.

### 7.6. `rotationTo` на нулевом векторе даёт NaN

`rotationTo` нормализует вход. Нулевой вектор → деление на 0 → NaN в кватернионе → квад
исчезает или ломает весь батч. Всегда проверяйте длину, как в `safeDirection`.

### 7.7. Порядок кадров = порядок в JSON

`setSpriteFromAge` считает кадр как `age / lifetime * frames`. Если кадры перепутаны,
анимация «прыгает» назад. Нумеруйте файлы в том же порядке, что и массив.

### 7.8. Не делайте анонимный `ParticleType`

```java
// ПЛОХО: превращается в ModParticles$1; javac нумерует анонимные классы по порядку объявления
PARTICLE_TYPES.register("x", () -> new ParticleType<>(false) { ... });
```

Добавление второго анонимного типа переименует первый (`$1` → `$2`), и старый код,
ссылающийся на класс, сломается. Отдельный именованный класс — безопасно.

### 7.9. Частицы не сохраняются в мире

Они живут только в памяти клиента. Перезаход в мир их не восстановит — это нормально.
Для «постоянных» маркеров (как у монокля) частицу спавнят заново по событию.

### 7.10. Лимит частиц

`SimpleParticleType(true)` = `overrideLimiter`: частица игнорирует дистанционный отсев.
Для косметики на снаряде лучше `false`, иначе при массовом спавне просядет FPS.
Глобальный потолок — `MAX_PARTICLES_PER_LAYER = 16384` на слой рендера.


---

## 8. Чек-лист «частица не появилась»

Проверяйте строго по порядку — это порядок звеньев из §0:

1. **Тип зарегистрирован?** `/particle amyshield:slash_cut ~ ~1 ~ 0 0 0 0 1`.
   Ошибка «Unknown particle» → звено 1.
2. **Провайдер зарегистрирован?** Команда не падает, но ничего не видно → звено 4.
   Проверьте, что `registerSpriteSet` вызван на mod bus.
3. **JSON найден?** Ищите в логе `Unable to load particle` / `Missing texture`.
   Имя файла должно совпадать с id типа.
4. **Текстура есть?** В логе — `Using missing texture, unable to load ...`.
   Путь без `textures/particle/` и без `.png`.
5. **Создаётся, но невидима?** `quadSize` слишком мал, `lifetime = 0`,
   или не вызван `setSpriteFromAge`.
6. **Частица «в камере»?** Не переопределён `renderRotatedQuad` — тогда ванильный рендер
   подставляет поворот камеры.
7. **Частица гигантская?** Помните: рисуется `2 * quadSize`.

---

## 9. Сводка отличий: пинг монокля ↔ разрез снаряда

| | Пинг монокля | Разрез снаряда |
|---|---|---|
| Тип | `SimpleParticleType` × 6 (по грани) | `SlashParticleType` + payload |
| Данные | нет | `Vector3f direction` |
| Ориентация | фиксированные повороты по грани | `rotationTo(+Z, direction)` |
| `quadSize` | `0.5` (квад 1 блок) | `0.75` (квад 1.5 блока) |
| `lifetime` | `12` | `10` |
| Позиция | центр грани блока | позиция снаряда |
| Спавн | `sendParticles`, count `1` | `sendParticles`, count `1`, разброс `0` |
| Кадров в JSON | 9 (`mineral_vibration_*`) | 3 (`slash_cut_*`) |
| `overrideLimiter` | `true` | `false` |

---

## 10. Куда класть файлы

```
src/main/java/chaos/amyshield/particles/
├── ModParticles.java                        ← звено 1: регистрация типов
├── client/ModClientParticles.java           ← звено 4: регистрация провайдеров
└── custom/
    ├── SlashParticleType.java               ← тип с payload
    ├── SlashParticleOptions.java            ← payload + codec + streamCodec
    └── SlashCutParticle.java                ← звенья 5/7: класс + Factory

src/main/resources/assets/amyshield/
├── particles/slash_cut.json                 ← звено 2
└── textures/particle/slash_cut/
    ├── slash_cut_0.png                      ← звено 3
    ├── slash_cut_1.png
    └── slash_cut_2.png
```

Существующие файлы, которые надо **дополнить**, а не создавать заново:

* `ModParticles.java` — добавить `SLASH_CUT`;
* `ModClientParticles.java` — добавить `event.registerSpriteSet(...)`;
* место спавна в снаряде — вызов `SlashCutSpawner.spawnCut(level, this)`.

---

## 11. Как это проверялось

Все сниппеты §1–§5 скомпилированы против реального classpath проекта
(NeoForge 21.1.262 / MC 1.21.1) — `javac` завершился с кодом 0, без ошибок и предупреждений
по существу кода.

Поведение `Quaternionf.rotationTo` проверено отдельной программой на JOML 1.10.5: результаты
в §6.1 — фактический вывод, а не предположение.

Геометрия квада (`2 * quadSize`, ориентация в +Z, `renderVertex`) взята из декомпилированных
`SingleQuadParticle` и `TextureSheetParticle` этой же версии Minecraft.

Сигнатуры `sendParticles`, `registerSpriteSet`, `ParticleProvider`, `ParticleType.codec()`
и `streamCodec()` сверены с `javap` по этим же jar'ам.

