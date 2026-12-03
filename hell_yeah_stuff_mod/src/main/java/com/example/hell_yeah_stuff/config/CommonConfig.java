package com.example.hell_yeah_stuff.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * COMMON-конфиг мода: мульти-арбалет и скелет-стрелок. Регистрируется в HellYeahStuffMod.
 */
public final class CommonConfig {
    public static final ModConfigSpec SPEC;
    public static final CommonConfig INSTANCE;

    /** Шанс, что обычный скелет заспавнится с мульти-арбалетом (25 % всех скелетов). */
    public final ModConfigSpec.DoubleValue skeletonMultiCrossbowChance;
    /** Шанс, что скелет с мульти-арбалетом получит аметистовый боезапас. */
    public final ModConfigSpec.DoubleValue skeletonAmethystAmmoChance;
    /** Шанс, что разбойник с топором заспавнится с малахитовой тапангой (20 %). */
    public final ModConfigSpec.DoubleValue tapangaVindicatorChance;
    /** Шанс выпадения тапанги из убитого разбойника. */
    public final ModConfigSpec.DoubleValue tapangaDropChance;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        INSTANCE = new CommonConfig(b);
        SPEC = b.build();
    }

    private CommonConfig(ModConfigSpec.Builder b) {
        b.push("multicrossbow");
        skeletonMultiCrossbowChance = b.comment("Chance (0.0-1.0) that a naturally spawned skeleton carries the multi crossbow. Spawn eggs, commands and spawners always arm the skeleton.")
                .defineInRange("skeleton_multi_crossbow_chance", 0.25, 0.0, 1.0);
        skeletonAmethystAmmoChance = b.comment("Chance (0.0-1.0) that a skeleton armed with the multi crossbow gets amethyst ammo instead of bolts (a shard fires a shotgun-like spread of amethyst shards). Rolled once per skeleton when it is armed.")
                .defineInRange("skeleton_amethyst_ammo_chance", 0.25, 0.0, 1.0);
        b.pop();

        b.push("malachite_tapanga");
        tapangaVindicatorChance = b.comment("Chance (0.0-1.0) that an axe-wielding illager (vindicator) spawns with the Malachite Tapanga instead of its iron axe. Rolled once per illager when it spawns; illagers loaded from disk keep the gear they were saved with.")
                .defineInRange("tapanga_vindicator_chance", 0.2, 0.0, 1.0);
        tapangaDropChance = b.comment("Drop chance (0.0-1.0) of the Malachite Tapanga from an illager that carries it. 1.0 means it always drops when the illager is killed by a player.")
                .defineInRange("tapanga_drop_chance", 1.0, 0.0, 1.0);
        b.pop();
    }

}
