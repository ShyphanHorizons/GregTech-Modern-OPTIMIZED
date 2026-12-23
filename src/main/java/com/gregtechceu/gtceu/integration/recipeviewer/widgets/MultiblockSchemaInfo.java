package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;

import net.minecraft.world.level.block.Block;

import java.util.LinkedHashMap;
import java.util.Map;

/** Lightweight LDLib recipe-viewer schema summary for multiblock information pages. */
public final class MultiblockSchemaInfo {

    private final Map<Block, Integer> blockCounts = new LinkedHashMap<>();

    public MultiblockSchemaInfo(MultiblockMachineDefinition definition) {
        blockCounts.put(definition.getBlock(), 1);
    }

    public Map<Block, Integer> getBlockCounts() {
        return Map.copyOf(blockCounts);
    }
}
