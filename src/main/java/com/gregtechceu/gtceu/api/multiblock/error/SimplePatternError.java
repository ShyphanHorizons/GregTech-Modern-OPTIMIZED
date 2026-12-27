package com.gregtechceu.gtceu.api.multiblock.error;

import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

public class SimplePatternError extends PatternError {

    // spotless:off
    public static final MapCodec<SimplePatternError> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(PatternError::pos),
            BlockInfo.CODEC.listOf().listOf().fieldOf("candidates").forGetter(SimplePatternError::getCandidates))
    .apply(instance, SimplePatternError::new));
    //spotless:on

    @Getter
    private final List<List<BlockInfo>> candidates;

    public SimplePatternError(BlockPos pos, List<List<BlockInfo>> candidates) {
        super(pos);
        this.candidates = candidates;
    }

    @Override
    public PatternErrorUI getPatternErrorUIModifier() {
        return (parent) -> {
            List<Component> lines = new ArrayList<>();

            lines.add(Component.translatable("multiblock.gtceu.pattern_error.block_match_error", pos.getX(), pos.getY(),
                    pos.getZ()));
            for (List<BlockInfo> candidate : candidates) {
                if (!candidate.isEmpty()) {
                    Component c = candidate.get(0).getItemStackForm().getHoverName();
                    lines.add(c);
                    // builder.append(c.toString());
                    // builder.append(COMMA_SEPERATOR_LITERAL);
                }
            }
            for (int i = 0; i < lines.size(); i++) {
                parent.addWidget(new LabelWidget(0, i * 12, lines.get(i).getString()));
            }
        };
    }

    @Override
    public PatternErrorType type() {
        return GTPatternErrors.SIMPLE_PATTERN_ERROR.value();
    }
}
