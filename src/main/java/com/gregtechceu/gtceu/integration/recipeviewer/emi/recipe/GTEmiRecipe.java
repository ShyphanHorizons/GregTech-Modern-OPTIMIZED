package com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import dev.emi.emi.api.neoforge.NeoForgeEmiStack;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.List;

public class GTEmiRecipe implements EmiRecipe {

    final EmiRecipeCategory category;
    final GTRecipe recipe;

    public GTEmiRecipe(GTRecipe recipe, EmiRecipeCategory category) {
        this.category = category;
        this.recipe = recipe;
    }

    @Override
    public net.minecraft.resources.ResourceLocation getId() {
        return recipe.getId();
    }

    // GregTech CEu 7.0.2 used two independently-sized slot groups with a central
    // progress area. Keep that arrangement instead of stacking every output vertically.
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_PADDING = 4;
    private static final int GRID_COLUMNS = 3;
    private static final int GRID_WIDTH = GRID_COLUMNS * SLOT_SIZE + SLOT_PADDING * 2;
    private static final int CENTER_GAP = 40;

    @Override
    public int getDisplayWidth() {
        return GRID_WIDTH * 2 + CENTER_GAP;
    }

    @Override
    public int getDisplayHeight() {
        int rows = Math.max(rows(getInputs().size()), rows(getOutputs().size()));
        return Math.max(26, rows * SLOT_SIZE + SLOT_PADDING * 2);
    }

    private static int rows(int slots) {
        return Math.max(1, (slots + GRID_COLUMNS - 1) / GRID_COLUMNS);
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        int inputIndex = 0;
        for (EmiIngredient ingredient : getInputs()) {
            int x = SLOT_PADDING + (inputIndex % GRID_COLUMNS) * SLOT_SIZE;
            int y = SLOT_PADDING + (inputIndex / GRID_COLUMNS) * SLOT_SIZE;
            widgets.addSlot(ingredient, x, y).drawBack(true);
            inputIndex++;
        }

        int outputIndex = 0;
        int outputStartX = GRID_WIDTH + CENTER_GAP + SLOT_PADDING;
        for (EmiStack output : getOutputs()) {
            int x = outputStartX + (outputIndex % GRID_COLUMNS) * SLOT_SIZE;
            int y = SLOT_PADDING + (outputIndex / GRID_COLUMNS) * SLOT_SIZE;
            widgets.addSlot(EmiIngredient.of(List.of(output)), x, y).drawBack(true);
            outputIndex++;
        }
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return category;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        List<EmiIngredient> ingredients = new ObjectArrayList<>();

        var items = recipe.getInputContents(ItemRecipeCapability.CAP);
        var fluids = recipe.getInputContents(FluidRecipeCapability.CAP);

        for (var itemContent : items) {
            float chance = (float) itemContent.chance() / itemContent.maxChance();

            var mapped = ItemRecipeCapability.CAP.of(itemContent.content()).getItems();

            for (var stack : mapped) {
                ingredients.add(EmiIngredient.of(List.of(EmiStack.of(stack).setChance(chance))));
            }
        }

        for (var fluidContent : fluids) {
            float chance = (float) fluidContent.chance() / fluidContent.maxChance();

            var mapped = FluidRecipeCapability.CAP.of(fluidContent.content()).getFluids();

            for (var stack : mapped) {
                ingredients.add(EmiIngredient.of(List.of(NeoForgeEmiStack.of(stack).setChance(chance))));
            }
        }

        return ingredients;
    }

    @Override
    public List<EmiStack> getOutputs() {
        List<EmiStack> outputs = new ObjectArrayList<>();

        var items = recipe.getOutputContents(ItemRecipeCapability.CAP);
        var fluids = recipe.getOutputContents(FluidRecipeCapability.CAP);

        for (var itemContent : items) {
            float chance = (float) itemContent.chance() / itemContent.maxChance();

            var mapped = ItemRecipeCapability.CAP.of(itemContent.content()).getItems();

            if (mapped.length > 0) outputs.add(EmiStack.of(mapped[0]).setChance(chance));
        }

        for (var fluidContent : fluids) {
            float chance = (float) fluidContent.chance() / fluidContent.maxChance();

            var mapped = FluidRecipeCapability.CAP.of(fluidContent.content()).getFluids();
            if (mapped.length > 0) outputs.add(NeoForgeEmiStack.of(mapped[0]).setChance(chance));
        }

        return outputs;
    }
}
