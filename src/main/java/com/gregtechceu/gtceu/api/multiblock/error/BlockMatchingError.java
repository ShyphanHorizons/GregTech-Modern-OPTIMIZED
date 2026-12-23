package com.gregtechceu.gtceu.api.multiblock.error;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;

import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

public class BlockMatchingError extends PatternError {

    // spotless:off
    public static final MapCodec<BlockMatchingError> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(PatternError::pos),
            BuiltInRegistries.BLOCK.byNameCodec().listOf().fieldOf("blocks").forGetter(BlockMatchingError::getBlocks))
    .apply(instance, BlockMatchingError::new));
    //spotless:on

    @Getter
    private final List<Block> blocks;

    public BlockMatchingError(BlockPos pos, List<Block> blocks) {
        super(pos);
        this.blocks = blocks;
    }

    @Override
    public PatternErrorUI getPatternErrorUIModifier() {
        return (parent) -> {
            int y = 0;
            for (Block block : blocks) {
                PatternErrorUI.addText(parent, block.getName(), y);
                y += 15;
            }
            PatternErrorUI.addText(parent,
                    Component.translatable("multiblock.gtceu.pattern_error.block_match_error",
                            pos.getX(), pos.getY(), pos.getZ()),
                    y);
        };
    }

    @Override
    public PatternErrorType type() {
        return GTPatternErrors.BLOCK_MATCHING_ERROR.value();
    }
}
