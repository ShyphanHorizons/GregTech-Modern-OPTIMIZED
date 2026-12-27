package com.gregtechceu.gtceu.api.machine.feature;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.RecipeCapability;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.EnumSelectorWidget;

import net.minecraft.util.StringRepresentable;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

import java.util.function.Predicate;

public interface IVoidable extends IMachineFeature {

    default boolean canVoidRecipeOutputs(RecipeCapability<?> capability) {
        return getVoidingMode().canVoid(capability) ||
                self().getDefinition().getRecipeOutputLimits().getOrDefault(capability, -1) == 0;
    }

    default Reference2IntMap<RecipeCapability<?>> getOutputLimits() {
        return self().getDefinition().getRecipeOutputLimits();
    }

    default void setVoidingMode(VoidingMode mode) {}

    default VoidingMode getVoidingMode() {
        return VoidingMode.VOID_NONE;
    }

    enum VoidingMode implements StringRepresentable, EnumSelectorWidget.SelectableEnum {

        VOID_NONE("common.gtceu.voiding_mode.none", cap -> false),
        VOID_ITEMS("common.gtceu.voiding_mode.item", cap -> cap == ItemRecipeCapability.CAP),
        VOID_FLUIDS("common.gtceu.voiding_mode.fluid", cap -> cap == FluidRecipeCapability.CAP),
        VOID_ITEMS_FLUIDS("common.gtceu.voiding_mode.all",
                cap -> cap == ItemRecipeCapability.CAP || cap == FluidRecipeCapability.CAP);

        public static final VoidingMode[] VALUES = values();

        @Getter
        private final String tooltip;
        private final Predicate<RecipeCapability<?>> canVoid;

        VoidingMode(String name, Predicate<RecipeCapability<?>> canVoid) {
            this.tooltip = name;
            this.canVoid = canVoid;
        }

        public boolean canVoid(RecipeCapability<?> capability) {
            return canVoid.test(capability);
        }

        @Override
        public @NotNull String getSerializedName() {
            return tooltip;
        }

        @Override
        public IGuiTexture getIcon() {
            return GuiTextures.BUTTON_VOID_MULTIBLOCK.getSubTexture(0, ordinal() * 0.25, 1, 0.25);
        }
    }
}
