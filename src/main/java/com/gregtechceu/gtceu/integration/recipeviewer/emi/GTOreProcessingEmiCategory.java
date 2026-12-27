package com.gregtechceu.gtceu.integration.recipeviewer.emi;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags;
import com.gregtechceu.gtceu.api.machine.MachineDefinition;
import com.gregtechceu.gtceu.api.recipe.GTRecipeType;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.GTOreByProduct;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.OreProcessingRecipeWidget;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

import java.util.ArrayList;
import java.util.List;

import static com.gregtechceu.gtceu.api.data.chemical.material.properties.PropertyKey.ORE;
import static com.gregtechceu.gtceu.common.data.GTRecipeTypes.*;

public class GTOreProcessingEmiCategory extends EmiRecipeCategory {

    public static final GTOreProcessingEmiCategory CATEGORY = new GTOreProcessingEmiCategory();

    public GTOreProcessingEmiCategory() {
        super(GTCEu.id("ore_processing_diagram"), EmiStack.of(Items.RAW_IRON));
    }

    public static void registerDisplays(EmiRegistry registry) {
        for (Material material : GTRegistries.MATERIALS) {
            if (material.hasProperty(ORE) && !material.hasFlag(MaterialFlags.NO_ORE_PROCESSING_TAB)) {
                registry.addRecipe(new GTEmiOreProcessingWrapper(material));
            }
        }
    }

    public static void registerWorkStations(EmiRegistry registry) {
        List<MachineDefinition> registeredMachines = new ArrayList<>();
        GTRecipeType[] validTypes = new GTRecipeType[] {
                MACERATOR_RECIPES.value(), ORE_WASHER_RECIPES.value(), THERMAL_CENTRIFUGE_RECIPES.value(),
                CENTRIFUGE_RECIPES.value(), CHEMICAL_BATH_RECIPES.value(),
                ELECTROMAGNETIC_SEPARATOR_RECIPES.value(), SIFTER_RECIPES.value()
        };
        for (MachineDefinition machine : GTEMIPlugin.SORTED_MACHINES) {
            for (GTRecipeType type : machine.getRecipeTypes()) {
                for (GTRecipeType validType : validTypes) {
                    if (type == validType && !registeredMachines.contains(machine)) {
                        registry.addWorkstation(CATEGORY, EmiStack.of(machine.asStack()));
                        registeredMachines.add(machine);
                    }
                }
            }
        }
    }

    @Override
    public Component getName() {
        return Component.translatable("recipeviewer.gtceu.category.ore_processing");
    }

    public static class GTEmiOreProcessingWrapper extends ModularEmiRecipe<OreProcessingRecipeWidget> {

        private final Material material;
        private final GTOreByProduct byProduct;

        public GTEmiOreProcessingWrapper(Material material) {
            super(() -> new OreProcessingRecipeWidget(material));
            this.material = material;
            this.byProduct = new GTOreByProduct(material);
        }

        @Override
        public net.minecraft.resources.ResourceLocation getId() {
            return material.getResourceLocation().withPrefix("/ore_proc/");
        }

        @Override
        public EmiRecipeCategory getCategory() {
            return CATEGORY;
        }

        @Override
        public int getDisplayWidth() {
            return 176;
        }

        @Override
        public int getDisplayHeight() {
            return 166;
        }

        @Override
        public List<EmiIngredient> getInputs() {
            List<EmiIngredient> ingredients = new ArrayList<>();
            for (var entry : byProduct.getItemInputs()) {
                if (entry != null && !entry.isEmpty() && !entry.getStacks().isEmpty()) {
                    ingredients.add(EmiIngredient.of(entry.getStacks().stream().map(EmiStack::of).toList()));
                }
            }
            for (var entry : byProduct.getFluidInputs()) {
                if (entry != null && !entry.isEmpty() && !entry.getStacks().isEmpty()) {
                    ingredients.add(EmiIngredient.of(entry.getStacks().stream()
                            .map(dev.emi.emi.api.neoforge.NeoForgeEmiStack::of).toList()));
                }
            }
            return ingredients;
        }

        @Override
        public List<EmiStack> getOutputs() {
            return byProduct.getItemOutputs().stream().filter(stack -> !stack.isEmpty()).map(EmiStack::of).toList();
        }

        @Override
        public boolean supportsRecipeTree() {
            return false;
        }
    }
}
