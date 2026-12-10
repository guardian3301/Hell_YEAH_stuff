package com.example.hell_yeah_stuff.mixin;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import java.util.Arrays;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.SurfaceRuleData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(SurfaceRuleData.class)
public abstract class SurfaceRuleDataMixin {
    @ModifyArgs(method = "overworldLike", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/SurfaceRules;isBiome([Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/level/levelgen/SurfaceRules$ConditionSource;"))
    private static void includeConiferousSoil(Args args) {
        ResourceKey<Biome>[] biomes = args.get(0);
        if (Arrays.asList(biomes).contains(Biomes.OLD_GROWTH_SPRUCE_TAIGA)) {
            ResourceKey<Biome>[] expanded = Arrays.copyOf(biomes, biomes.length + 1);
            expanded[biomes.length] = ResourceKey.create(Registries.BIOME,
                    ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "coniferous_forest"));
            args.set(0, expanded);
        }
    }
}