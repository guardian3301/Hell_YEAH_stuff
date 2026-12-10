package com.example.hell_yeah_stuff.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class CustomBushFeature extends Feature<NoneFeatureConfiguration> {
    public CustomBushFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        BlockPos pos = context.origin();
        if (!ConiferTreeFeature.soil(level, pos.below())) return false;
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                for (int y = 0; y <= 1; y++) {
                    if (y == 1 && Math.abs(x) + Math.abs(z) > 1) continue;
                    BlockPos target = pos.offset(x, y, z);
                    if (!level.ensureCanWrite(target) || level.isOutsideBuildHeight(target)
                            || !level.getBlockState(target).canBeReplaced()
                            || !level.getFluidState(target).isEmpty()) return false;
                }
            }
        }
        var leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                level.setBlock(pos.offset(x, 0, z), leaves, 2);
                if (Math.abs(x) + Math.abs(z) <= 1) level.setBlock(pos.offset(x, 1, z), leaves, 2);
            }
        }
        level.setBlock(pos, Blocks.SPRUCE_LOG.defaultBlockState(), 2);
        return true;
    }
}