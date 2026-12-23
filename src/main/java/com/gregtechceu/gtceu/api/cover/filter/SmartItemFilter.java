package com.gregtechceu.gtceu.api.cover.filter;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.cover.CoverBehavior;
import com.gregtechceu.gtceu.api.machine.MachineCoverContainer;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.recipe.content.Content;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.utils.ItemStackHashStrategy;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.ResourceTexture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2IntOpenCustomHashMap;
import lombok.Getter;
import org.jetbrains.annotations.Range;

import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;
import java.util.function.Supplier;

public class SmartItemFilter extends Filter<ItemStack> {

    public static final Codec<SmartItemFilter> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SmartFilteringMode.CODEC.fieldOf("filterMode").forGetter(v -> v.filterMode))
            .apply(instance, SmartItemFilter::new));

    @Getter
    private SmartFilteringMode filterMode;

    public SmartItemFilter() {
        filterMode = SmartFilteringMode.ELECTROLYZER;
    }

    public SmartItemFilter(SmartFilteringMode filterMode) {
        this.filterMode = filterMode;
    }

    private void setFilterMode(SmartFilteringMode filterMode) {
        this.filterMode = filterMode;
        updateAndSaveFilter();
    }

    @Override
    public void onFilterLoaded(FilterHandler<ItemStack> handler) {
        if (handler.getParentSyncObject() instanceof CoverBehavior cover &&
                cover.coverHolder instanceof MachineCoverContainer mcc) {
            setModeFromMachine(mcc.getMachine().getDefinition().getName());
        }
    }

        @Override
    public boolean supportsAmounts() {
        return true;
    }

    @Override
    public boolean test(ItemStack itemStack) {
        return testAmount(itemStack) > 0;
    }

    @Override
    @Range(from = 0, to = Integer.MAX_VALUE)
    public int testAmount(ItemStack itemStack) {
        return filterMode.cache.computeIfAbsent(itemStack, this::lookup);
    }

    @Override
    public Filter<ItemStack> createCopy() {
        return new SmartItemFilter(filterMode);
    }

    private int lookup(ItemStack itemStack) {
        ItemStack copy = itemStack.copyWithCount(Integer.MAX_VALUE);
        var recipe = filterMode.recipeType.get().db()
                .find(Collections.singletonMap(ItemRecipeCapability.CAP, Collections.singletonList(copy)), r -> true);
        if (recipe == null) {
            return 0;
        }
        for (Content content : recipe.getInputContents(ItemRecipeCapability.CAP)) {
            var stacks = ItemRecipeCapability.CAP.of(content.content()).getItems();
            for (var stack : stacks) {
                if (ItemStack.isSameItem(stack, itemStack)) return stack.getCount();
            }
        }
        return 0;
    }

    public void setModeFromMachine(String machineName) {
        for (SmartFilteringMode mode : SmartFilteringMode.VALUES) {
            if (machineName.contains(mode.localeName)) {
                setFilterMode(mode);
                return;
            }
        }
    }

    @Override
    public final boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof SmartItemFilter that)) return false;

        return filterMode == that.filterMode;
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(filterMode);
    }

    @MethodsReturnNonnullByDefault
    public enum SmartFilteringMode implements StringRepresentable {

        ELECTROLYZER("electrolyzer", GTRecipeTypes.ELECTROLYZER_RECIPES),
        CENTRIFUGE("centrifuge", GTRecipeTypes.CENTRIFUGE_RECIPES),
        SIFTER("sifter", GTRecipeTypes.SIFTER_RECIPES);

        public static final Codec<SmartFilteringMode> CODEC = StringRepresentable.fromEnum(SmartFilteringMode::values);
        private static final SmartFilteringMode[] VALUES = values();
        private final String localeName;
        private final Supplier<GTRecipeType> recipeType;
        private final Object2IntOpenCustomHashMap<ItemStack> cache = new Object2IntOpenCustomHashMap<>(
                ItemStackHashStrategy.comparingAllButCount());

        SmartFilteringMode(String localeName, Supplier<GTRecipeType> type) {
            this.localeName = localeName;
            this.recipeType = type;
        }

        @Override
        public String getSerializedName() {
            return localeName;
        }

        public String getTooltip() {
            return "cover.gtceu.smart_item_filter.filtering_mode." + localeName;
        }

        public static IGuiTexture[] getTextures() {
            return Arrays.stream(VALUES)
                    .map(v -> new ResourceTexture(GTCEu.id(
                            "textures/block/machines/" + v.localeName + "/overlay_front.png")))
                    .toArray(IGuiTexture[]::new);
        }
    }
}
