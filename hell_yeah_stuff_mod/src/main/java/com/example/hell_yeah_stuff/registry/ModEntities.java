package com.example.hell_yeah_stuff.registry;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.example.hell_yeah_stuff.entity.AmethystDartEntity;
import com.example.hell_yeah_stuff.entity.AmethystGrenadeEntity;
import com.example.hell_yeah_stuff.entity.AmethystShardEntity;
import com.example.hell_yeah_stuff.entity.BoltEntity;
import com.example.hell_yeah_stuff.entity.ExplosiveBoltEntity;
import com.example.hell_yeah_stuff.entity.GrappleBoltEntity;
import com.example.hell_yeah_stuff.entity.IronDartEntity;
import com.example.hell_yeah_stuff.entity.SyringeDartEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, HellYeahStuffMod.MODID);
    public static final DeferredHolder<EntityType<?>, EntityType<com.example.hell_yeah_stuff.entity.AcquelebristicHookEntity>> ACQUELEBRISTIC_HOOK =
            ENTITY_TYPES.register("acquelebristic_hook", () -> EntityType.Builder
                    .<com.example.hell_yeah_stuff.entity.AcquelebristicHookEntity>of(com.example.hell_yeah_stuff.entity.AcquelebristicHookEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).build("acquelebristic_hook"));
    public static final DeferredHolder<EntityType<?>, EntityType<BoltEntity>> BOLT =
            ENTITY_TYPES.register("bolt",
                    () -> EntityType.Builder.<BoltEntity>of(BoltEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("bolt"));

    public static final DeferredHolder<EntityType<?>, EntityType<ExplosiveBoltEntity>> EXPLOSIVE_BOLT =
            ENTITY_TYPES.register("explosive_bolt",
                    () -> EntityType.Builder.<ExplosiveBoltEntity>of(ExplosiveBoltEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("explosive_bolt"));

    public static final DeferredHolder<EntityType<?>, EntityType<GrappleBoltEntity>> GRAPPLE_BOLT =
            ENTITY_TYPES.register("grapple_bolt",
                    () -> EntityType.Builder.<GrappleBoltEntity>of(GrappleBoltEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("grapple_bolt"));

    public static final DeferredHolder<EntityType<?>, EntityType<AmethystShardEntity>> AMETHYST_SHARD =
            ENTITY_TYPES.register("amethyst_shard",
                    () -> EntityType.Builder.<AmethystShardEntity>of(AmethystShardEntity::new, MobCategory.MISC)
                            .sized(0.25F, 0.25F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("amethyst_shard"));

    public static final DeferredHolder<EntityType<?>, EntityType<AmethystGrenadeEntity>> AMETHYST_GRENADE =
            ENTITY_TYPES.register("amethyst_grenade",
                    () -> EntityType.Builder.<AmethystGrenadeEntity>of(AmethystGrenadeEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("amethyst_grenade"));

    public static final DeferredHolder<EntityType<?>, EntityType<IronDartEntity>> IRON_DART =
            ENTITY_TYPES.register("iron_dart",
                    () -> EntityType.Builder.<IronDartEntity>of(IronDartEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("iron_dart"));

    public static final DeferredHolder<EntityType<?>, EntityType<AmethystDartEntity>> AMETHYST_DART =
            ENTITY_TYPES.register("amethyst_dart",
                    () -> EntityType.Builder.<AmethystDartEntity>of(AmethystDartEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("amethyst_dart"));

    public static final DeferredHolder<EntityType<?>, EntityType<SyringeDartEntity>> SYRINGE_DART =
            ENTITY_TYPES.register("syringe_dart",
                    () -> EntityType.Builder.<SyringeDartEntity>of(SyringeDartEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("syringe_dart"));


    private ModEntities() {}
}