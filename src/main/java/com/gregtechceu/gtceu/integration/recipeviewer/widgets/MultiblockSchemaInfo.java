package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Recipe-viewer schema data generated from the machine's real multiblock pattern.
 *
 * <p>
 * The schema is deliberately generated from the same structure helper used by the
 * in-game multiblock preview. This keeps JEI/EMI ingredient filters in sync with the
 * actual structure instead of treating the controller as the only required block.
 * </p>
 */
public final class MultiblockSchemaInfo {

    private static final Map<ResourceLocation, MultiblockSchemaInfo> CACHE = new ConcurrentHashMap<>();

    private final Map<Block, Integer> blockCounts = new LinkedHashMap<>();
    private final Map<BlockPos, BlockInfo> structureBlocks = new LinkedHashMap<>();

    public static MultiblockSchemaInfo getOrCreate(MultiblockMachineDefinition definition) {
        return CACHE.computeIfAbsent(definition.getId(), id -> new MultiblockSchemaInfo(definition));
    }

    public MultiblockSchemaInfo(MultiblockMachineDefinition definition) {
        com.gregtechceu.gtceu.api.mui.MultiblockSchemaInfo schema = new com.gregtechceu.gtceu.api.mui.MultiblockSchemaInfo(definition);
        schema.refreshSchema(definition, definition.getRotationState().defaultDirection,
                Direction.UP, false, null);

        schema.getStructureBlocks().forEach((pos, info) -> {
            if (info == null || info.isAir()) return;
            structureBlocks.put(pos.immutable(), info);
            blockCounts.merge(info.getBlockState().getBlock(), 1, Integer::sum);
        });

        // A malformed or unsupported pattern should not make the recipe disappear.
        // Keep the controller as a useful minimum fallback, while preserving all
        // generated structure data whenever the pattern is supported.
        if (blockCounts.isEmpty()) {
            blockCounts.put(definition.getBlock(), 1);
            structureBlocks.put(BlockPos.ZERO, BlockInfo.fromBlockState(definition.defaultBlockState()));
        }
    }

    public Map<Block, Integer> getBlockCounts() {
        return Map.copyOf(blockCounts);
    }

    public Map<BlockPos, BlockInfo> getStructureBlocks() {
        return Map.copyOf(structureBlocks);
    }
}
