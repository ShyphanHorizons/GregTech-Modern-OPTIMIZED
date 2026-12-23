package com.gregtechceu.gtceu.api.multiblock.error;

import com.gregtechceu.gtceu.api.multiblock.predicates.SettingsHolder;
import com.gregtechceu.gtceu.api.multiblock.util.BlockInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;

import java.util.List;

public class SinglePredicateError extends PatternError {

    // spotless:off
    public static final MapCodec<SinglePredicateError> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ErrorType.CODEC.fieldOf("error_type").forGetter(e -> e.type),
            Codec.INT.fieldOf("actual_count").forGetter(e -> e.actualCount),
            Codec.INT.fieldOf("pred_min_count").forGetter(e -> e.predMinCount),
            Codec.INT.fieldOf("pred_max_count").forGetter(e -> e.predMaxCount),
            Codec.INT.fieldOf("pred_min_layer_count").forGetter(e -> e.predMinLayerCount),
            Codec.INT.fieldOf("pred_max_layer_count").forGetter(e -> e.predMaxLayerCount),
            Codec.STRING.fieldOf("name").forGetter(e -> e.debugName),
            BlockInfo.CODEC.listOf().fieldOf("candidates").forGetter(e -> e.candidates),
            BlockPos.CODEC.fieldOf("pos").forGetter(PatternError::pos)
    ).apply(instance, SinglePredicateError::new));
    //spotless:on

    public final ErrorType type;
    public final int actualCount;
    // Fields from BasePredicate that we need
    public final List<BlockInfo> candidates;
    public final int predMinCount;
    public final int predMaxCount;
    public final int predMinLayerCount;
    public final int predMaxLayerCount;
    public final String debugName;

    public SinglePredicateError(SettingsHolder<?> holder,
                                List<BlockInfo> candidates, ErrorType type, int actualCount, BlockPos pos) {
        this(type, actualCount,
                holder.getMinCount(),
                holder.getMaxCount(),
                holder.getMinSliceCount(),
                holder.getMaxSliceCount(),
                holder.toString(),
                candidates, pos);
    }

    public SinglePredicateError(ErrorType type, int actualCount, int minCount, int maxCount, int minLayerCount,
                                int maxLayerCount, String name, List<BlockInfo> candidates, BlockPos pos) {
        super(pos);
        this.type = type;
        this.actualCount = actualCount;
        this.candidates = candidates;
        this.predMinCount = minCount;
        this.predMaxCount = maxCount;
        this.predMinLayerCount = minLayerCount;
        this.predMaxLayerCount = maxLayerCount;
        this.debugName = name;
    }

    @Override
    public PatternErrorUI getPatternErrorUIModifier() {
        return (parent) -> {
            PatternErrorUI.addText(parent, this.type.getComponent(this), 0);
            if (!candidates.isEmpty()) {
                String candidateNames = candidates.stream()
                        .map(BlockInfo::getItemStackForm)
                        .map(stack -> stack.getHoverName().getString())
                        .distinct()
                        .reduce((left, right) -> left + ", " + right)
                        .orElse("");
                PatternErrorUI.addText(parent, Component.literal(candidateNames), 15);
            }
        };
    }

    public static SinglePredicateError maxCount(SettingsHolder<?> failingPredicate, List<BlockInfo> candidates,
                                                int actualCount, BlockPos pos) {
        return new SinglePredicateError(failingPredicate, candidates, ErrorType.MAX_COUNT, actualCount, pos);
    }

    public static SinglePredicateError minCount(SettingsHolder<?> failingPredicate, List<BlockInfo> candidates,
                                                int actualCount, BlockPos pos) {
        return new SinglePredicateError(failingPredicate, candidates, ErrorType.MIN_COUNT, actualCount, pos);
    }

    public static SinglePredicateError maxLayerCount(SettingsHolder<?> failingPredicate, List<BlockInfo> candidates,
                                                     int actualCount, BlockPos pos) {
        return new SinglePredicateError(failingPredicate, candidates, ErrorType.MAX_LAYER_COUNT, actualCount, pos);
    }

    public static SinglePredicateError minLayerCount(SettingsHolder<?> failingPredicate, List<BlockInfo> candidates,
                                                     int actualCount, BlockPos pos) {
        return new SinglePredicateError(failingPredicate, candidates, ErrorType.MIN_LAYER_COUNT, actualCount, pos);
    }

    @Getter
    public enum ErrorType implements StringRepresentable {

        MAX_COUNT("max_count"),
        MIN_COUNT("min_count"),
        MAX_LAYER_COUNT("max_layer_count"),
        MIN_LAYER_COUNT("min_layer_count");

        final String name;

        ErrorType(String name) {
            this.name = name;
        }

        public static final Codec<ErrorType> CODEC = StringRepresentable.fromEnum(ErrorType::values);

        @Override
        public String getSerializedName() {
            return getName();
        }

        private void appendComponent(WidgetGroup parent, SinglePredicateError error) {
            PatternErrorUI.addText(parent, getComponent(error), 0);
        }

        private Component getComponent(SinglePredicateError error) {
            return switch (this) {
                case MAX_COUNT -> Component.translatable("multiblock.gtceu.pattern_error.limit_max",
                        error.predMaxCount, error.actualCount);
                case MIN_COUNT -> Component.translatable("multiblock.gtceu.pattern_error.limit_min",
                        error.predMinCount, error.actualCount);
                case MAX_LAYER_COUNT -> Component.translatable("multiblock.gtceu.pattern_error.limit_layer_max",
                        error.predMaxLayerCount, error.actualCount);
                case MIN_LAYER_COUNT -> Component.translatable("multiblock.gtceu.pattern_error.limit_layer_min",
                        error.predMinLayerCount, error.actualCount);
            };
        }
    }

    @Override
    public PatternErrorType type() {
        return GTPatternErrors.SINGLE_PREDICATE_ERROR.value();
    }
}
