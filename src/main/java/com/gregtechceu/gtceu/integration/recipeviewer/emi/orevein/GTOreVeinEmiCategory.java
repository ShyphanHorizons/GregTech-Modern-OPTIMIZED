package com.gregtechceu.gtceu.integration.recipeviewer.emi.orevein;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.worldgen.GTOreDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.OreVeinRecipeWidget;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class GTOreVeinEmiCategory extends EmiRecipeCategory {

    public static final GTOreVeinEmiCategory CATEGORY = new GTOreVeinEmiCategory();

    public GTOreVeinEmiCategory() {
        super(GTCEu.id("ore_vein_diagram"), EmiStack.of(Items.RAW_IRON));
    }

    public static void registerDisplays(EmiRegistry registry) {
        Minecraft.getInstance().level.registryAccess().registryOrThrow(GTRegistries.Keys.ORE_VEIN).holders()
                .filter(holder -> holder.value().canGenerate())
                .forEach(holder -> registry.addRecipe(new GTEmiOreVein(holder)));
    }

    public static void registerWorkStations(EmiRegistry registry) {
        registry.addWorkstation(CATEGORY, EmiStack.of(GTItems.PROSPECTOR_LV.asStack()));
        registry.addWorkstation(CATEGORY, EmiStack.of(GTItems.PROSPECTOR_HV.asStack()));
        registry.addWorkstation(CATEGORY, EmiStack.of(GTItems.PROSPECTOR_LuV.asStack()));
    }

    @Override
    public Component getName() {
        return Component.translatable("recipeviewer.gtceu.category.ore_veins");
    }

    public static class GTEmiOreVein extends ModularEmiRecipe<OreVeinRecipeWidget> {

        private final Holder<GTOreDefinition> oreDefinition;

        public GTEmiOreVein(Holder<GTOreDefinition> oreDefinition) {
            super(() -> new OreVeinRecipeWidget(oreDefinition.value()));
            this.oreDefinition = oreDefinition;
        }

        @Override
        public ResourceLocation getId() {
            return Objects.requireNonNull(oreDefinition.getKey()).location().withPrefix("/ore_vein_diagram/");
        }

        @Override
        public EmiRecipeCategory getCategory() {
            return CATEGORY;
        }

        @Override
        public int getDisplayWidth() {
            return OreVeinRecipeWidget.WIDTH;
        }

        @Override
        public int getDisplayHeight() {
            return OreVeinRecipeWidget.getOreHeight(oreDefinition.value());
        }

        @Override
        public List<EmiIngredient> getInputs() {
            return Arrays.stream(OreVeinRecipeWidget.getDimensionMarkers(oreDefinition.value().dimensionFilter()))
                    .map(marker -> EmiIngredient.of(List.of(EmiStack.of(marker.getIcon())))).toList();
        }

        @Override
        public List<EmiStack> getOutputs() {
            return OreVeinRecipeWidget.getContainedOresAndBlocks(oreDefinition.value()).stream()
                    .filter(stack -> !stack.isEmpty())
                    .map(EmiStack::of).toList();
        }
    }
}
