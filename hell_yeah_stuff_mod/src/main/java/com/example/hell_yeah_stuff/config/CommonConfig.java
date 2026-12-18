package com.example.hell_yeah_stuff.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * COMMON-конфиг мода: мульти-арбалет и скелет-стрелок. Регистрируется в HellYeahStuffMod.
 */
public final class CommonConfig {
    public static final ModConfigSpec SPEC;
    public static final CommonConfig INSTANCE;

    /** Автоматическая выдача арбалетов мода скелетам; по умолчанию отключена. */
    public final ModConfigSpec.BooleanValue skeletonCrossbowsEnabled;
    /** Шанс, что обычный скелет заспавнится с мульти-арбалетом при включённой выдаче. */
    public final ModConfigSpec.DoubleValue skeletonMultiCrossbowChance;
    /** Шанс, что скелет с мульти-арбалетом получит аметистовый боезапас. */
    public final ModConfigSpec.DoubleValue skeletonAmethystAmmoChance;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        INSTANCE = new CommonConfig(b);
        SPEC = b.build();
    }

    private CommonConfig(ModConfigSpec.Builder b) {
        b.push("multicrossbow");
        skeletonCrossbowsEnabled = b.comment("Allow automatically equipping skeletons with mod crossbows. Disabled by default for every spawn type, including spawn eggs, commands and spawners. Does not remove existing or explicitly assigned equipment.")
                .translation("hell_yeah_stuff.configuration.skeleton_crossbows_enabled")
                .define("skeleton_crossbows_enabled", false);
        skeletonMultiCrossbowChance = b.comment("Chance (0.0-1.0) that a naturally spawned skeleton carries the multi crossbow when skeleton_crossbows_enabled is true. Spawn eggs, commands and spawners always arm the skeleton when enabled.")
                .translation("hell_yeah_stuff.configuration.skeleton_multi_crossbow_chance")
                .defineInRange("skeleton_multi_crossbow_chance", 0.25, 0.0, 1.0);
        skeletonAmethystAmmoChance = b.comment("Chance (0.0-1.0) that a skeleton armed with the multi crossbow gets amethyst ammo instead of bolts (a shard fires a shotgun-like spread of amethyst shards). Rolled once per skeleton when it is armed.")
                .translation("hell_yeah_stuff.configuration.skeleton_amethyst_ammo_chance")
                .defineInRange("skeleton_amethyst_ammo_chance", 0.25, 0.0, 1.0);
        b.pop();
    }

}
