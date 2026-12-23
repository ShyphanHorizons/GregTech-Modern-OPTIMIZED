package com.gregtechceu.gtceu.integration.recipeviewer.emi;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.machine.MultiblockMachineDefinition;
import com.gregtechceu.gtceu.api.registry.GTRegistries;
import com.gregtechceu.gtceu.common.data.machines.GTMultiMachines;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.MultiblockPreviewWidget;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.MultiblockSchemaInfo;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

import java.util.ArrayList;
import java.util.List;

public class MultiblockInfoEmiCategory extends EmiRecipeCategory {

    public static final MultiblockInfoEmiCategory CATEGORY = new MultiblockInfoEmiCategory();

    private MultiblockInfoEmiCategory() {
        super(GTCEu.id("multiblock_info"), EmiStack.of(GTMultiMachines.ELECTRIC_BLAST_FURNACE));
    }

    public static void registerDisplays(EmiRegistry registry) {
        GTRegistries.MACHINES.stream()
                .filter(MultiblockMachineDefinition.class::isInstance)
                .map(MultiblockMachineDefinition.class::cast)
                .filter(MultiblockMachineDefinition::isRenderXEIPreview)
                .map(MultiblockInfoEmiWrapper::new)
                .forEach(registry::addRecipe);
    }

    @Override
    public Component getName() {
        return Component.translatable("recipeviewer.gtceu.category.multiblock_info");
    }

    public static class MultiblockInfoEmiWrapper extends ModularEmiRecipe<MultiblockPreviewWidget> {

        private final MultiblockMachineDefinition definition;
        private final MultiblockSchemaInfo schemaInfo;
        private List<EmiIngredient> cachedInputs;

        public MultiblockInfoEmiWrapper(MultiblockMachineDefinition definition) {
            this(definition, MultiblockSchemaInfo.getOrCreate(definition));
        }

        private MultiblockInfoEmiWrapper(MultiblockMachineDefinition definition, MultiblockSchemaInfo schemaInfo) {
            super(() -> new MultiblockPreviewWidget(definition, schemaInfo, 200, 180, false));
            this.definition = definition;
            this.schemaInfo = schemaInfo;
        }

        @Override
        public ResourceLocation getId() {
            return definition.getId().withPrefix("multi_info/");
        }

        @Override
        public EmiRecipeCategory getCategory() {
            return CATEGORY;
        }

        @Override
        public int getDisplayWidth() {
            return 200;
        }

        @Override
        public int getDisplayHeight() {
            return 180;
        }

        @Override
        public List<EmiIngredient> getInputs() {
            if (cachedInputs == null) {
                cachedInputs = new ArrayList<>();
                schemaInfo.getBlockCounts()
                        .forEach((block, count) -> cachedInputs.add(
                                EmiIngredient.of(List.of(EmiStack.of(block.asItem(), count)))));
            }
            return cachedInputs;
        }

        @Override
        public List<EmiStack> getOutputs() {
            return List.of(EmiStack.of(definition.getBlock()));
        }
    }
}
