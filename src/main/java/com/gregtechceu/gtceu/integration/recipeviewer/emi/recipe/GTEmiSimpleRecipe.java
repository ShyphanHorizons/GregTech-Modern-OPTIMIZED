package com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe;

import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;

import java.util.List;

public abstract class GTEmiSimpleRecipe implements EmiRecipe {

    @Override
    public int getDisplayWidth() {
        return 176;
    }

    @Override
    public int getDisplayHeight() {
        return 166;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        int inputIndex = 0;
        for (EmiIngredient ingredient : getInputs()) {
            int x = 4 + (inputIndex % 3) * 18;
            int y = 4 + (inputIndex / 3) * 18;
            widgets.addSlot(ingredient, x, y).drawBack(true);
            inputIndex++;
        }

        int outputIndex = 0;
        for (EmiStack output : getOutputs()) {
            int x = 154;
            int y = 4 + (outputIndex % 7) * 18;
            widgets.addSlot(EmiIngredient.of(List.of(output)), x, y).drawBack(true);
            outputIndex++;
        }
    }
}
