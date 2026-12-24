package com.gregtechceu.gtceu.integration.recipeviewer.emi;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.item.behavior.IntCircuitBehaviour;
import com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe.GTEmiSimpleRecipe;

import net.minecraft.network.chat.Component;

import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;
import java.util.stream.IntStream;

public class ProgrammedCircuitEmiCategory extends EmiRecipeCategory {

    public static final ProgrammedCircuitEmiCategory CATEGORY = new ProgrammedCircuitEmiCategory();
    private static final int CIRCUIT_COUNT = 33;
    private static final int COLUMNS = 11;
    private static final int SLOT_SIZE = 18;

    public ProgrammedCircuitEmiCategory() {
        super(GTCEu.id("programmed_circuit"), EmiStack.of(GTItems.PROGRAMMED_CIRCUIT.asItem()));
    }

    public static void registerDisplays(EmiRegistry registry) {
        registry.addRecipe(new GTProgrammedCircuitWrapper());
    }

    @Override
    public Component getName() {
        return Component.translatable("recipeviewer.gtceu.category.programmed_circuit");
    }

    public static class GTProgrammedCircuitWrapper extends GTEmiSimpleRecipe {

        @Override
        public net.minecraft.resources.ResourceLocation getId() {
            return GTCEu.id("programmed_circuit");
        }

        @Override
        public EmiRecipeCategory getCategory() {
            return CATEGORY;
        }

        @Override
        public List<EmiIngredient> getInputs() {
            return List.of();
        }

        @Override
        public List<EmiStack> getOutputs() {
            return IntStream.range(0, CIRCUIT_COUNT).mapToObj(IntCircuitBehaviour::stack).map(EmiStack::of).toList();
        }

        @Override
        public int getDisplayWidth() {
            return 4 + COLUMNS * SLOT_SIZE;
        }

        @Override
        public int getDisplayHeight() {
            return 4 + 3 * SLOT_SIZE;
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            for (int circuit = 0; circuit < CIRCUIT_COUNT; circuit++) {
                int x = 4 + (circuit % COLUMNS) * SLOT_SIZE;
                int y = 4 + (circuit / COLUMNS) * SLOT_SIZE;
                widgets.addSlot(EmiIngredient.of(List.of(EmiStack.of(IntCircuitBehaviour.stack(circuit)))), x, y).drawBack(true);
            }
        }

        @Override
        public boolean supportsRecipeTree() {
            return false;
        }

        @Override
        public boolean hideCraftable() {
            return true;
        }
    }
}
