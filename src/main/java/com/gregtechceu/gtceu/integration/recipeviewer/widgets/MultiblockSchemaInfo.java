package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.multiblock.MultiPredicate;
import com.gregtechceu.gtceu.api.multiblock.pattern.IBlockPattern;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine.DEFAULT_STRUCTURE;

/**
 * Recipe-viewer schema data generated from the machine's real multiblock pattern.
 *
 * <p>The mutable schema object retains slice dimensions and block preferences so
 * the preview can refresh the rendered structure when the user changes a layer,
 * orientation, flip state, or an alternative block.</p>
 */
public final class MultiblockSchemaInfo {

    private static final Map<ResourceLocation, MultiblockSchemaInfo> CACHE = new ConcurrentHashMap<>();

    private final MultiblockMachineDefinition definition;
    private final com.gregtechceu.gtceu.api.mui.MultiblockSchemaInfo schema;
    private final Map<Block, Integer> blockCounts = new LinkedHashMap<>();
    private final Map<BlockPos, BlockInfo> structureBlocks = new LinkedHashMap<>();

    public static MultiblockSchemaInfo getOrCreate(MultiblockMachineDefinition definition) {
        return CACHE.computeIfAbsent(definition.getId(), id -> new MultiblockSchemaInfo(definition));
    }

    public MultiblockSchemaInfo(MultiblockMachineDefinition definition) {
        this.definition = definition;
        this.schema = new com.gregtechceu.gtceu.api.mui.MultiblockSchemaInfo(definition);
        refreshSchema(definition.getRotationState().defaultDirection, Direction.UP, false);
    }

    public synchronized void refreshSchema(Direction frontFacing, Direction upFacing, boolean flipped) {
        schema.refreshSchema(definition, frontFacing, upFacing, flipped, null);
        structureBlocks.clear();
        blockCounts.clear();

        schema.getStructureBlocks().forEach((pos, info) -> {
            if (info == null || info.isAir()) return;
            structureBlocks.put(pos.immutable(), info);
            blockCounts.merge(info.getBlockState().getBlock(), 1, Integer::sum);
        });

        // A malformed or unsupported pattern should not make the recipe disappear.
        if (blockCounts.isEmpty()) {
            blockCounts.put(definition.getBlock(), 1);
            structureBlocks.put(BlockPos.ZERO, BlockInfo.fromBlockState(definition.defaultBlockState()));
        }
    }

    public synchronized void setBlockPreference(BlockPos pos, BlockInfo preference,
                                                Direction frontFacing, Direction upFacing, boolean flipped) {
        schema.getUserGlobalBlockPreferences().put(pos.immutable(), preference);
        refreshSchema(frontFacing, upFacing, flipped);
    }

    public MultiPredicate getPredicate(BlockPos pos, Direction frontFacing, Direction upFacing, boolean flipped) {
        var helper = schema.getStructureHelper();
        if (helper == null) return null;
        var patternSupplier = definition.getStructurePatterns().get(DEFAULT_STRUCTURE);
        if (patternSupplier == null) return null;
        IBlockPattern pattern = patternSupplier.get();
        return helper.getPredicateFromPos(pattern, pos, frontFacing, upFacing, flipped);
    }

    public Map<Block, Integer> getBlockCounts() {
        synchronized (this) {
            return Map.copyOf(blockCounts);
        }
    }

    public Map<BlockPos, BlockInfo> getStructureBlocks() {
        synchronized (this) {
            return Map.copyOf(structureBlocks);
        }
    }
}
