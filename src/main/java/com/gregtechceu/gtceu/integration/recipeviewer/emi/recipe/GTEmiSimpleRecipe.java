package com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;

/**
 * Shared responsive slot layout for GTCEu informational EMI recipes.
 *
 * Inputs and outputs occupy independent three-column grids. The recipe height
 * grows with the larger grid so long ingredient/output lists are never drawn
 * outside the recipe card.
 */
public abstract class GTEmiSimpleRecipe implements EmiRecipe {

    private static final int GRID_COLUMNS = 3;
    private static final int SLOT_SIZE = 18;
    private static final int TOP = 4;
    private static final int LEFT_INPUT = 4;
    private static final int LEFT_OUTPUT = 112;

    @Override
    public int getDisplayWidth() {
        return 176;
    }

    @Override
    public int getDisplayHeight() {
        int inputRows = rows(getInputs().size());
        int outputRows = rows(getOutputs().size());
        return Math.max(54, TOP + Math.max(inputRows, outputRows) * SLOT_SIZE + 4);
    }

    private static int rows(int slots) {
        return (slots + GRID_COLUMNS - 1) / GRID_COLUMNS;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        List<EmiIngredient> inputs = getInputs();
        for (int index = 0; index < inputs.size(); index++) {
            int x = LEFT_INPUT + (index % GRID_COLUMNS) * SLOT_SIZE;
            int y = TOP + (index / GRID_COLUMNS) * SLOT_SIZE;
            widgets.addSlot(inputs.get(index), x, y).drawBack(true);
        }

        List<EmiStack> outputs = getOutputs();
        for (int index = 0; index < outputs.size(); index++) {
            int x = LEFT_OUTPUT + (index % GRID_COLUMNS) * SLOT_SIZE;
            int y = TOP + (index / GRID_COLUMNS) * SLOT_SIZE;
            widgets.addSlot(EmiIngredient.of(List.of(outputs.get(index))), x, y).drawBack(true);
        }
    }
}
