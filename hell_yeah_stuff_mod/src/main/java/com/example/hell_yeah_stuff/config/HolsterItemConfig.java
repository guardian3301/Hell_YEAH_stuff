package com.example.hell_yeah_stuff.config;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;

/**
 * JSON-конфиг предметов кобуры — единственный источник настроек. Поза
 * (позиция и поворот вместе, без дублирования по разным секциям) задаётся
 * по категориям и по отдельным предметам; белый список разрешённых
 * привязывает предмет к категории.
 *
 * <p>Файл — {@code config/hell_yeah_stuff/holster_items.json}, читается и на
 * сервере (проверка «можно ли положить»), и на клиенте (поза на рендере).
 * Перезагружается командой {@code /reload} и при запуске.
 *
 * <p>Формат:
 * <ul>
 *   <li>{@code categories} — поза категории: {@code x}/{@code y}/{@code z} +
 *       {@code yaw}/{@code pitch}/{@code roll} одним объектом. Категории:
 *       {@code crossbow} / {@code sword} / {@code large_items} / {@code tool} / {@code default};
 *       {@code default} — общий запасной вариант. Отсутствующее поле
 *       наследуется от встроенного значения;</li>
 *   <li>{@code item_presets} — поза по id предмета; перекрывает категорию,
 *       отсутствующие поля берутся из категории;</li>
 *   <li>{@code allowed_items} — <b>только legacy</b> (файлы старше
 *       {@link #FORMAT_VERSION}): объект {@code id → категория}, значение
 *       {@code none} запрещает предмет. При апгрейде значения переносятся в
 *       {@code item_presets}, а секция из файла удаляется.</li>
 * </ul>
 *
 * <p>Без записи в {@code item_presets} разрешение берётся из встроенного
 * списка: мечи, инструменты, луки, арбалеты, трезубец, булава плюс тег
 * {@code hell_yeah_stuff:holsterable}.
 *
 * <p>Ключи предметов — полный id реестра ({@code minecraft:diamond_sword});
 * id без пространства имён ({@code spyglass}) дополняется до
 * {@code minecraft:}. Конфиг работает и для чужих предметов.
 */
@EventBusSubscriber(modid = HellYeahStuffMod.MODID)
public final class HolsterItemConfig {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Path FILE = FMLPaths.CONFIGDIR.get()
            .resolve("hell_yeah_stuff/holster_items.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    /** Legacy-значение категории в {@code allowed_items}, запрещающее предмет. */
    private static final String DENIED = "none";
    private static final int FORMAT_VERSION = 3;
    private static final String LARGE_ITEMS = "large_items";
    /** Порядок категорий в шаблоне конфига. */
    private static final String[] CATEGORY_ORDER =
            {"crossbow", "sword", "tool", "default", LARGE_ITEMS};

    private static volatile boolean loaded;
    /** Позы {x,y,z,yaw,pitch,roll} по категориям; отсутствующие поля = NaN. */
    private static volatile Map<String, float[]> categories = Map.of();
    private record ItemPreset(Boolean allowed, String category, float[] pose) {}
    private static volatile Map<String, ItemPreset> items = Map.of();

    /**
     * Итоговая поза предмета {@code {x, y, z, yaw, pitch, roll}} в осях тела
     * модели: предмет → категория → встроенные значения.
     */
    public static float[] poseFor(ItemStack stack) {
        ensureLoaded();
        String category = categoryFor(stack);
        float[] pose = builtinPose(category);
        overlay(pose, categories.get(category));
        ItemPreset preset = items.get(id(stack));
        if (preset != null) overlay(pose, preset.pose());
        return pose;
    }

    /** Дописывает в позу все заданные (не NaN) поля записи конфига. */
    private static void overlay(float[] pose, float[] values) {
        if (values == null) {
            return;
        }
        for (int i = 0; i < pose.length && i < values.length; i++) {
            if (!Float.isNaN(values[i])) {
                pose[i] = values[i];
            }
        }
    }

    /**
     * Встроенная поза категории — ровно те же значения, что попадают в шаблон
     * конфига, чтобы правка шаблона и запасные значения не расходились.
     * Порядок элементов: {@code x, y, z, yaw, pitch, roll}.
     */
    private static float[] builtinPose(String category) {
        return switch (category) {
            case "crossbow" -> new float[] {-0.27F, 0.75F, 0.13F, 180.0F, 60.0F, -90.0F};
            case "sword" -> new float[] {-0.27F, 0.75F, -0.13F, 0.0F, 70.0F, 0.0F};
            case LARGE_ITEMS -> new float[] {-0.19F, 0.60F, 0.19F, 0.0F, 0.0F, -45.0F};
            // tool и default: рукоять вверх, лезвие назад, за спину.
            default -> new float[] {-0.27F, 0.75F, 0.13F, 180.0F, 90.0F, 0.0F};
        };
    }

    /** Категория предмета: {@code category} из {@code item_presets} или класс предмета. */
    public static String categoryFor(ItemStack stack) {
        ensureLoaded();
        ItemPreset preset = items.get(id(stack));
        return preset != null && preset.category() != null
                ? preset.category() : defaultCategory(stack.getItem());
    }

    public static boolean isLargeItem(ItemStack stack) {
        return LARGE_ITEMS.equals(categoryFor(stack));
    }

    /** Категория по умолчанию для предмета без явной привязки в конфиге. */
    private static String defaultCategory(net.minecraft.world.item.Item item) {
        return item instanceof net.minecraft.world.item.CrossbowItem ? "crossbow"
                : item instanceof net.minecraft.world.item.SwordItem ? "sword"
                : item instanceof net.minecraft.world.item.DiggerItem ? "tool"
                : "default";
    }

    /**
     * Можно ли предмет положить в кобуру. Список в конфиге дополняет
     * встроенный: {@code none} запрещает отдельный предмет.
     */
    public static boolean isAllowed(ItemStack stack) {
        ensureLoaded();
        ItemPreset preset = items.get(id(stack));
        if (preset != null && preset.allowed() != null) {
            return preset.allowed();
        }
        return defaultAllowed(stack.getItem());
    }

    /** Читает JSON; если файла нет — создаёт с шаблоном. */
    public static synchronized void load() {
        loaded = true;
        try {
            if (!Files.exists(FILE)) {
                writeTemplate();
            }
            JsonObject json = GSON.fromJson(
                    sanitize(Files.readString(FILE, StandardCharsets.UTF_8)), JsonObject.class);
            if (json == null) {
                // Пустой файл: Gson возвращает null вместо исключения.
                LOGGER.error("Holster item config {} is empty; using built-in values", FILE);
                return;
            }
            boolean upgraded = !json.has("format_version") || json.get("format_version").getAsInt() < FORMAT_VERSION;
            if (upgraded) upgrade(json);
            parse(json);
            if (upgraded) saveUpgrade(json);
        } catch (Exception e) {
            // Конфиг правится руками — ошибка не должна ронять игру:
            // остаются встроенные позы (или предыдущий удачный разбор).
            LOGGER.error("Failed to read {}: {}; using built-in values", FILE, e.toString());
        }
    }

    /**
     * Чистит две типичные ошибки ручного редактирования, на которых Gson
     * падает даже в lenient-режиме: BOM в начале файла (его добавляет
     * «Блокнот») и «висячие» запятые перед {@code }} / {@code ]}.
     * Внутри строковых литералов текст не меняется.
     */
    private static String sanitize(String text) {
        int start = !text.isEmpty() && text.charAt(0) == '\uFEFF' ? 1 : 0;
        StringBuilder out = new StringBuilder(text.length() - start);
        boolean inString = false;
        boolean escaped = false;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                out.append(c);
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == ',' && closesNext(text, i + 1)) {
                continue; // висячая запятая — выбрасываем
            }
            out.append(c);
        }
        return out.toString();
    }

    /** Первый значимый символ после {@code from} — {@code }} или {@code ]}. */
    private static boolean closesNext(String text, int from) {
        for (int i = from; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '}' || c == ']') {
                return true;
            }
            if (!Character.isWhitespace(c)) {
                return false;
            }
        }
        return false;
    }

    private static void ensureLoaded() {
        if (!loaded) {
            load();
        }
    }

    /** Повторное чтение конфига на /reload. */
    @SubscribeEvent
    private static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new ResourceManagerReloadListener() {
            @Override
            public void onResourceManagerReload(ResourceManager resourceManager) {
                load();
            }
        });
    }

    private static void parse(JsonObject json) {
        Map<String, ItemPreset> presets = new HashMap<>();
        if (json.has("allowed_items") && json.get("allowed_items").isJsonObject()) {
            // Старый формат задавал разрешение и категорию отдельно от позы.
            JsonObject obj = json.getAsJsonObject("allowed_items");
            for (String key : obj.keySet()) {
                if (!obj.get(key).isJsonPrimitive()) {
                    LOGGER.warn("Holster item config: allowed_items '{}' is not a string; skipped", key);
                    continue;
                }
                String category = obj.get(key).getAsString();
                boolean allow = !DENIED.equals(category);
                presets.put(normalizeId(key), new ItemPreset(allow, allow ? category : null, null));
            }
        }
        if (json.has("item_presets") && json.get("item_presets").isJsonObject()) {
            JsonObject entries = json.getAsJsonObject("item_presets");
            for (String key : entries.keySet()) {
                if (!entries.get(key).isJsonObject()) {
                    LOGGER.warn("Holster item config: invalid item_presets entry '{}'", key);
                    continue;
                }
                String id = normalizeId(key);
                JsonObject entry = entries.getAsJsonObject(key);
                ItemPreset legacy = presets.get(id);
                Boolean allow = legacy == null ? null : legacy.allowed();
                String category = legacy == null ? null : legacy.category();
                if (entry.has("allowed")) {
                    if (!entry.get("allowed").isJsonPrimitive() || !entry.getAsJsonPrimitive("allowed").isBoolean()) {
                        throw new IllegalArgumentException("Expected boolean allowed for " + key);
                    }
                    allow = entry.get("allowed").getAsBoolean();
                }
                if (entry.has("category")) category = entry.get("category").getAsString();
                presets.put(id, new ItemPreset(allow, category, readPose(entry)));
            }
        }
        categories = readPoses(json, "categories", false);
        items = Map.copyOf(presets);
    }

    /**
     * Читает секцию поз ({@code categories} / {@code item_presets}).
     * Отсутствующее поле записи = NaN — на рендере оно наследуется
     * из следующего слоя (предмет → категория → встроенные значения).
     */
    private static Map<String, float[]> readPoses(JsonObject json, String key,
                                                  boolean normalizeKeys) {
        if (!json.has(key) || !json.get(key).isJsonObject()) {
            return Map.of();
        }
        Map<String, float[]> poses = new HashMap<>();
        JsonObject obj = json.getAsJsonObject(key);
        for (String entry : obj.keySet()) {
            if (!obj.get(entry).isJsonObject()) {
                LOGGER.warn("Holster item config: {} entry '{}' is not an object; skipped", key, entry);
                continue;
            }
            String mapKey = normalizeKeys ? normalizeId(entry) : entry;
            poses.put(mapKey, readPose(obj.getAsJsonObject(entry)));
        }
        return Map.copyOf(poses);
    }

    /** {x, y, z, yaw, pitch, roll}; отсутствующее поле = NaN. */
    private static float[] readPose(JsonObject obj) {
        return new float[] {
                opt(obj, "x"),
                opt(obj, "y"),
                opt(obj, "z"),
                opt(obj, "yaw"),
                opt(obj, "pitch"),
                opt(obj, "roll")
        };
    }

    /** Числовое поле или NaN, если его нет. */
    private static float opt(JsonObject obj, String key) {
        return obj.has(key) && obj.get(key).isJsonPrimitive()
                ? obj.get(key).getAsFloat() : Float.NaN;
    }

    /** Создаёт файл с шаблоном при первом запуске. */
    private static void writeTemplate() {
        try {
            Files.createDirectories(FILE.getParent());
            JsonObject root = new JsonObject();
            // Порядок ключей как в эталонном holster_items.json: _info, categories,
            // item_presets, format_version — так шаблон читается сверху вниз.
            root.add("_info", infoObject());
            root.add("categories", categoriesObject());
            root.add("item_presets", presetsObject());
            root.addProperty("format_version", FORMAT_VERSION);
            try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to write holster item config template: {}", e.toString());
        }
    }

    /** Переносим старые разрешения, сохраняя приоритет уже заданных полей пресета. */
    private static void upgrade(JsonObject root) {
        JsonObject presets = objectSection(root, "item_presets");
        Map<String, String> keys = new HashMap<>();
        for (String key : presets.keySet()) keys.put(normalizeId(key), key);
        if (root.has("allowed_items")) {
            JsonObject legacy = root.getAsJsonObject("allowed_items");
            for (var binding : legacy.entrySet()) {
                String id = normalizeId(binding.getKey());
                String category = binding.getValue().getAsString();
                JsonObject preset = objectSection(presets, keys.getOrDefault(id, id));
                if (!preset.has("allowed")) preset.addProperty("allowed", !DENIED.equals(category));
                if (!DENIED.equals(category) && !preset.has("category")) preset.addProperty("category", category);
            }
            root.remove("allowed_items");
        }
        // Пустые поля позы наследуют настройки категории, включая пользовательские.
        JsonObject syringe = presets.getAsJsonObject("hell_yeah_stuff:battle_syringe");
        if (syringe != null && !syringe.has("allowed")) syringe.addProperty("allowed", true);
        JsonObject fields = objectSection(objectSection(root, "_info"), "fields");
        JsonObject help = infoObject().getAsJsonObject("fields");
        fields.add("categories", help.get("categories"));
        fields.add("item_presets", help.get("item_presets"));
        fields.remove("allowed_items");
        root.addProperty("format_version", FORMAT_VERSION);
    }

    private static JsonObject objectSection(JsonObject parent, String key) {
        if (!parent.has(key)) parent.add(key, new JsonObject());
        return parent.getAsJsonObject(key);
    }

    private static void saveUpgrade(JsonObject root) throws IOException {
        Path backup = FILE.resolveSibling(FILE.getFileName() + ".bak");
        if (!Files.exists(backup)) Files.copy(FILE, backup);
        Path temp = Files.createTempFile(FILE.getParent(), "holster_items-", ".tmp");
        try {
            Files.writeString(temp, GSON.toJson(root), StandardCharsets.UTF_8);
            try {
                Files.move(temp, FILE, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(temp, FILE, StandardCopyOption.REPLACE_EXISTING);
            }
            LOGGER.info("Updated holster config {} to format {} (backup: {})", FILE, FORMAT_VERSION, backup);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /**
     * Пресеты предметов шаблона: поза задана явно там, где предмет должен
     * лежать иначе, чем вся категория; остальные наследуют позу категории,
     * поэтому правка категории действует и на них.
     */
    private static JsonObject presetsObject() {
        JsonObject items = new JsonObject();
        JsonObject syringe = pose(-0.27F, 0.70F, -0.18F, 0.0F, -90.0F, 0.0F);
        syringe.addProperty("allowed", true);
        items.add("hell_yeah_stuff:battle_syringe", syringe);
        JsonObject spyglass = pose(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        spyglass.addProperty("allowed", true);
        spyglass.addProperty("category", "tool");
        items.add("minecraft:spyglass", spyglass);
        return items;
    }

    /** Категории шаблона: ровно значения из {@link #builtinPose}. */
    private static JsonObject categoriesObject() {
        JsonObject categories = new JsonObject();
        for (String name : CATEGORY_ORDER) {
            float[] base = builtinPose(name);
            categories.add(name, pose(base[0], base[1], base[2], base[3], base[4], base[5]));
        }
        return categories;
    }

    /** JSON-объект позы: позиция (x, y, z) и поворот (yaw, pitch, roll) вместе. */
    private static JsonObject pose(float x, float y, float z,
                                   float yaw, float pitch, float roll) {
        JsonObject obj = new JsonObject();
        obj.addProperty("x", x);
        obj.addProperty("y", y);
        obj.addProperty("z", z);
        obj.addProperty("yaw", yaw);
        obj.addProperty("pitch", pitch);
        obj.addProperty("roll", roll);
        return obj;
    }

    /** Пояснение формата и системы координат — пишется в поле _info конфига. */
    private static JsonObject infoObject() {
        JsonObject info = new JsonObject();
        info.addProperty("coordinates",
                "НЕ мировые: оси тела модели игрока (PlayerModel#body, якорь на уровне плеч, y = 0). "
                        + "Якорь вращается и наклоняется вместе с корпусом — при повороте игрока и в приседе "
                        + "предмет остаётся на бедре, а не «висит в мире».");
        info.addProperty("axes",
                "+X — влево игрока (правый бок — минус, дефолт -0.27 — правое бедро); "
                        + "+Y — вниз (таз на 0.75); +Z — назад, за спину (как ванильный плащ). "
                        + "Единица — блок (16 пикселей модели).");
        info.addProperty("rotation", "yaw/pitch/roll в градусах, порядок: yaw → pitch → roll.");
        JsonObject fields = new JsonObject();
        fields.addProperty("categories",
                "поза категории: x/y/z + yaw/pitch/roll одним объектом; large_items — большие предметы, default — запасной вариант "
                        + "для всего, чего нет в других категориях. Отсутствующее поле наследует "
                        + "встроенное значение.");
        fields.addProperty("item_presets",
                "Для каждого ID: allowed (true разрешает, false запрещает), category и при необходимости "
                        + "x/y/z, yaw/pitch/roll. Пропущенные координаты и углы наследуются от категории. "
                        + "Без allowed действует старый allowed_items или встроенное правило.");
        info.add("fields", fields);
        info.addProperty("reload", "перечитывается командой /reload и при запуске.");
        return info;
    }

    /** id без пространства имён дополняется до {@code minecraft:}. */
    private static String normalizeId(String id) {
        return id.contains(":") ? id : "minecraft:" + id;
    }

    private static String id(ItemStack stack) {
        ResourceLocation key = net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(stack.getItem());
        return key.toString();
    }

    private static boolean defaultAllowed(net.minecraft.world.item.Item item) {
        return item instanceof net.minecraft.world.item.SwordItem
                || item instanceof net.minecraft.world.item.DiggerItem
                || item instanceof net.minecraft.world.item.BowItem
                || item instanceof net.minecraft.world.item.CrossbowItem
                || item instanceof net.minecraft.world.item.TridentItem
                || item instanceof net.minecraft.world.item.MaceItem
                || item.builtInRegistryHolder().is(
                        com.example.hell_yeah_stuff.item.TacticalHolsterItem.HOLSTERABLE_TAG);
    }

    private HolsterItemConfig() {}
}
