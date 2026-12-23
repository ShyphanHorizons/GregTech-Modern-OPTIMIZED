package com.gregtechceu.gtceu.integration.recipeviewer.emi.orevein;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.worldgen.bedrockfluid.BedrockFluidDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.data.GTMaterials;
import com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe.GTEmiSimpleRecipe;
import com.gregtechceu.gtceu.integration.recipeviewer.emi.GTBedrockFluidEmiCategory;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.OreVeinRecipeWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;

import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.neoforge.NeoForgeEmiStack;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class GTBedrockFluidEmiCategory extends EmiRecipeCategory {

    public static final GTBedrockFluidEmiCategory CATEGORY = new GTBedrockFluidEmiCategory();

    public GTBedrockFluidEmiCategory() {
        super(GTCEu.id("bedrock_fluid_diagram"), EmiStack.of(GTMaterials.Oil.getFluid().getBucket().asItem()));
    }

    public static void registerDisplays(EmiRegistry registry) {
        var fluids = Minecraft.getInstance().level.registryAccess().registryOrThrow(GTRegistries.Keys.BEDROCK_FLUID);
        fluids.holders().filter(fluid -> fluid.value().canGenerate())
                .forEach(fluid -> registry.addRecipe(new GTBedrockFluid(fluid)));
    }

    public static void registerWorkStations(EmiRegistry registry) {
        registry.addWorkstation(CATEGORY, EmiStack.of(GTItems.PROSPECTOR_HV.asStack()));
        registry.addWorkstation(CATEGORY, EmiStack.of(GTItems.PROSPECTOR_LuV.asStack()));
    }

    @Override
    public Component getName() {
        return Component.translatable("recipeviewer.gtceu.category.bedrock_fluids");
    }

    public static class GTBedrockFluid extends GTEmiSimpleRecipe {

        private final Holder<BedrockFluidDefinition> fluid;

        public GTBedrockFluid(Holder<BedrockFluidDefinition> fluid) {
            this.fluid = fluid;
        }

        @Override
        public net.minecraft.resources.ResourceLocation getId() {
            return Objects.requireNonNull(fluid.getKey()).location().withPrefix("/bedrock_fluid_diagram/");
        }

        @Override
        public EmiRecipeCategory getCategory() {
            return CATEGORY;
        }

        @Override
        public List<EmiIngredient> getInputs() {
            return Arrays.stream(OreVeinRecipeWidget.getDimensionMarkers(fluid.value().dimensionFilter))
                    .map(marker -> EmiIngredient.of(EmiStack.of(marker.getIcon()))).toList();
        }

        @Override
        public List<EmiStack> getOutputs() {
            return List.of(NeoForgeEmiStack.of(fluid.value().getStoredFluid()));
        }
    }
}
