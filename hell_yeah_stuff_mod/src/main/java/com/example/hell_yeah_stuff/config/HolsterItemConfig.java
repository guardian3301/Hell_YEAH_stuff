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
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
 *       {@code crossbow} / {@code sword} / {@code tool} / {@code default};
 *       {@code default} — общий запасной вариант. Отсутствующее поле
 *       наследуется от встроенного значения;</li>
 *   <li>{@code item_presets} — поза по id предмета; перекрывает категорию,
 *       отсутствующие поля берутся из категории;</li>
 *   <li>{@code allowed_items} — дополнение к встроенному белому списку:
 *       объект {@code id → категория}; предмет получает позу этой категории,
 *       значение {@code none} запрещает предмет. Встроенно разрешены мечи,
 *       инструменты, луки, арбалеты, трезубец, булава плюс тег
 *       {@code hell_yeah_stuff:holsterable}.</li>
 * </ul>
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
    /** Значение категории в allowed_items, запрещающее предмет. */
    private static final String DENIED = "none";

    private static volatile boolean loaded;
    /** Позы {x,y,z,yaw,pitch,roll} по категориям; отсутствующие поля = NaN. */
    private static volatile Map<String, float[]> categories = Map.of();
    /** Позы по id предмета; перекрывают категорию. */
    private static volatile Map<String, float[]> itemPoses = Map.of();
    /** id → категория (дополнение к встроенному списку) или {@code none}. */
    private static volatile Map<String, String> allowed = Map.of();

    /**
     * Итоговая поза предмета {@code {x, y, z, yaw, pitch, roll}} в осях тела
     * модели: предмет → категория → встроенные значения.
     */
    public static float[] poseFor(ItemStack stack) {
        ensureLoaded();
        String category = categoryFor(stack);
        float[] pose = builtinPose(category);
        overlay(pose, categories.get(category));
        overlay(pose, itemPoses.get(id(stack)));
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

    /** Встроенная поза категории: общая позиция и поворот по классу предмета. */
    private static float[] builtinPose(String category) {
        float yaw;
        float pitch;
        float roll;
        switch (category) {
            case "crossbow" -> {
                yaw = 180.0F;
                pitch = 60.0F;
                roll = -90.0F;
            }
            case "sword" -> {
                yaw = -90.0F;
                pitch = 90.0F;
                roll = -90.0F;
            }
            case "tool" -> {
                yaw = 90.0F;
                pitch = 90.0F;
                roll = -90.0F;
            }
            default -> {
                yaw = -90.0F;
                pitch = 90.0F;
                roll = -90.0F;
            }
        }
        return new float[] {-0.27F, 0.75F, 0.13F, yaw, pitch, roll};
    }

    /** Категория предмета: привязка из {@code allowed_items} или класс предмета. */
    public static String categoryFor(ItemStack stack) {
        ensureLoaded();
        String bound = allowed.get(id(stack));
        return bound != null && !DENIED.equals(bound)
                ? bound : defaultCategory(stack.getItem());
    }

    /** Категория предмета по классу: crossbow / sword / tool / default. */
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
        String binding = allowed.get(id(stack));
        if (binding != null) {
            return !DENIED.equals(binding);
        }
        return defaultAllowed(stack.getItem());
    }

    /** Читает JSON; если файла нет — создаёт с шаблоном. */
    public static void load() {
        loaded = true;
        if (!Files.exists(FILE)) {
            writeTemplate();
            return;
        }
        try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            parse(json);
        } catch (Exception e) {
            LOGGER.error("Failed to read {}: {}", FILE, e.toString());
        }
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
        // Категории — ключи как есть; предметы — нормализованные id.
        categories = readPoses(json, "categories", false);
        itemPoses = readPoses(json, "item_presets", true);
        if (json.has("allowed_items") && json.get("allowed_items").isJsonObject()) {
            Map<String, String> bindings = new HashMap<>();
            JsonObject obj = json.getAsJsonObject("allowed_items");
            for (String key : obj.keySet()) {
                bindings.put(normalizeId(key), obj.get(key).getAsString());
            }
            allowed = Map.copyOf(bindings);
        } else {
            allowed = Map.of();
        }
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
            root.add("_info", infoObject());
            root.add("categories", categoriesObject());
            JsonObject items = new JsonObject();
            items.add("hell_yeah_stuff:battle_syringe",
                    pose(-0.27F, 0.75F, 0.13F, -90.0F, 90.0F, -90.0F));
            root.add("item_presets", items);
            JsonObject allowed = new JsonObject();
            allowed.addProperty("minecraft:spyglass", "tool");
            root.add("allowed_items", allowed);
            try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
                GSON.toJson(root, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to write holster item config template: {}", e.toString());
        }
    }

    private static JsonObject categoriesObject() {
        JsonObject categories = new JsonObject();
        categories.add("crossbow", pose(-0.27F, 0.75F, 0.13F, 180.0F, 60.0F, -90.0F));
        categories.add("sword", pose(-0.27F, 0.75F, 0.13F, -90.0F, 90.0F, -90.0F));
        categories.add("tool", pose(-0.27F, 0.75F, 0.13F, 90.0F, 90.0F, -90.0F));
        categories.add("default", pose(-0.27F, 0.75F, 0.13F, -90.0F, 90.0F, -90.0F));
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
                "поза категории: x/y/z + yaw/pitch/roll одним объектом; default — запасной вариант "
                        + "для всего, чего нет в других категориях. Отсутствующее поле наследует "
                        + "встроенное значение.");
        fields.addProperty("item_presets",
                "поза по id предмета, перекрывает категорию; отсутствующие поля берутся из категории. "
                        + "Для hell_yeah_stuff:battle_syringe запись уже есть.");
        fields.addProperty("allowed_items",
                "дополнение к встроенному списку: id → категория; предмет получает позу этой категории; "
                        + "значение none запрещает предмет. Встроенно разрешены мечи, инструменты, луки, "
                        + "арбалеты, трезубец, булава + тег hell_yeah_stuff:holsterable.");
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
