package com.example.hell_yeah_stuff.worldgen;

import com.example.hell_yeah_stuff.HellYeahStuffMod;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public final class ConiferTreeFeature extends Feature<NoneFeatureConfiguration> {
    private static final DiamondSquareRegionCache FIELD = new DiamondSquareRegionCache();
    private static final Block[] TEMPLATE_BLOCKS = {
            Blocks.SPRUCE_LOG, Blocks.DARK_OAK_WOOD, Blocks.SPRUCE_LEAVES,
            Blocks.STRIPPED_SPRUCE_LOG, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_SLAB
    };
    private static final int PLATFORM_RARITY = 1000;

    public ConiferTreeFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        BlockPos pos = context.origin();
        if (!soil(level, pos.below())) {
            return false;
        }
        double field = FIELD.sample(level.getSeed(), pos.getX(), pos.getZ());
        var source = context.chunkGenerator().getBiomeSource();
        var sampler = level.getLevel().getChunkSource().randomState().sampler();
        // Keep vanilla biome zoom, but sample the generator instead of requesting
        // chunks outside WorldGenRegion's available generation dependencies.
        BiomeManager biomes = level.getBiomeManager().withDifferentSource(
                (x, y, z) -> source.getNoiseBiome(x, y, z, sampler));
        boolean large = ConiferBiomeCheck.isLarge(field, biomes, pos);
        int variant = context.random().nextInt(large ? 6 : 8) + 1;
        String templatePath = "spruce/" + (large ? "large/" : "small/") + variant;
        if (large) {
            int special = context.random().nextInt(PLATFORM_RARITY);
            if (special == 0) {
                templatePath = "spruce/branch_platform/" + (context.random().nextInt(2) + 1);
            } else if (special <= 200) {
                templatePath = "spruce/branch/" + (context.random().nextInt(2) + 1);
            }
        }
        var id = ResourceLocation.fromNamespaceAndPath(HellYeahStuffMod.MODID,
                templatePath);
        var optional = level.getLevel().getStructureManager().get(id);
        if (optional.isEmpty()) return false;
        StructureTemplate template = optional.get();
        var settings = new StructurePlaceSettings().setRotation(Rotation.getRandom(context.random()));
        // Follow the tallest trunk column down to its foot. The platform tree has
        // spreading roots, so the first block on the bottom layer is off-center.
        List<StructureTemplate.StructureBlockInfo> trunk = new ArrayList<>();
        for (Block block : new Block[]{Blocks.SPRUCE_LOG, Blocks.DARK_OAK_WOOD}) {
            trunk.addAll(template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), block));
        }
        BlockPos top = null;
        for (var info : trunk) {
            if (top == null || info.pos().getY() > top.getY()) top = info.pos();
        }
        if (top == null) return false;
        BlockPos foot = top;
        for (var info : trunk) {
            BlockPos candidate = info.pos();
            if (candidate.getX() == top.getX() && candidate.getZ() == top.getZ()
                    && candidate.getY() < foot.getY()) foot = candidate;
        }
        BlockPos rotatedFoot = StructureTemplate.calculateRelativePosition(settings, foot);
        BlockPos origin = pos.subtract(rotatedFoot);
        List<StructureTemplate.StructureBlockInfo> blocks = new ArrayList<>();
        for (Block block : TEMPLATE_BLOCKS) blocks.addAll(template.filterBlocks(origin, settings, block));
        // Preflight the complete canopy before writing anything, including chunk limits.
        for (var info : blocks) {
            BlockPos target = info.pos();
            if (level.isOutsideBuildHeight(target) || !level.ensureCanWrite(target)
                    || !level.getFluidState(target).isEmpty()) return false;
            var existing = level.getBlockState(target);
            if (!existing.canBeReplaced() && !existing.is(BlockTags.LEAVES)) return false;
        }
        for (var info : blocks) {
            var state = info.state();
            if (state.hasProperty(LeavesBlock.PERSISTENT)) state = state.setValue(LeavesBlock.PERSISTENT, true);
            level.setBlock(info.pos(), state, 2);
        }
        level.setBlock(pos.below(), Blocks.PODZOL.defaultBlockState(), 2);
        return true;
    }

    static boolean soil(WorldGenLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL) || state.is(Blocks.DIRT)
                || state.is(Blocks.COARSE_DIRT);
    }
}