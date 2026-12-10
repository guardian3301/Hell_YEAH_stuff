package com.example.hell_yeah_stuff.mixin;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(OverworldBiomeBuilder.class)
public abstract class OverworldBiomeBuilderMixin {
    @ModifyArg(method = "addBiomes", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/OverworldBiomeBuilder;addInlandBiomes(Ljava/util/function/Consumer;)V"))
    private Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> hys$replaceOldGrowthTaiga(
            Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer) {
        ResourceKey<Biome> forest = ResourceKey.create(Registries.BIOME,
                ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID, "coniferous_forest"));
        return entry -> {
            ResourceKey<Biome> biome = entry.getSecond();
            if (biome.equals(Biomes.OLD_GROWTH_SPRUCE_TAIGA) || biome.equals(Biomes.OLD_GROWTH_PINE_TAIGA)) {
                consumer.accept(Pair.of(entry.getFirst(), forest));
            } else {
                consumer.accept(entry);
            }
        };
    }
}