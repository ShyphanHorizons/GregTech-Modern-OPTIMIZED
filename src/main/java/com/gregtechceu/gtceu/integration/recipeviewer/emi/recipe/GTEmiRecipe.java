package com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe;

import com.gregtechceu.gtceu.api.capability.recipe.FluidRecipeCapability;
import com.gregtechceu.gtceu.api.capability.recipe.ItemRecipeCapability;
import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import dev.emi.emi.api.neoforge.NeoForgeEmiStack;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.widget.WidgetHolder;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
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
            int y = 4 + outputIndex * 18;
            widgets.addSlot(EmiIngredient.of(output), x, y).drawBack(true);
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

            var mapped = ItemRecipeCapability
                    .mapIngredientToEntryList(ItemRecipeCapability.CAP.of(itemContent.content()));

            for (var stack : mapped.getStacks()) {
                ingredients.add(EmiIngredient.of(EmiStack.of(stack).setChance(chance)));
            }
        }

        for (var fluidContent : fluids) {
            float chance = (float) fluidContent.chance() / fluidContent.maxChance();

            var mapped = FluidRecipeCapability
                    .mapIngredientToEntryList(FluidRecipeCapability.CAP.of(fluidContent.content()));

            for (var stack : mapped.getStacks()) {
                ingredients.add(EmiIngredient.of(NeoForgeEmiStack.of(stack).setChance(chance)));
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

            var mapped = ItemRecipeCapability
                    .mapIngredientToEntryList(ItemRecipeCapability.CAP.of(itemContent.content()));

            outputs.add(EmiStack.of(mapped.getStacks().get(0)).setChance(chance));
        }

        for (var fluidContent : fluids) {
            float chance = (float) fluidContent.chance() / fluidContent.maxChance();

            var mapped = FluidRecipeCapability
                    .mapIngredientToEntryList(FluidRecipeCapability.CAP.of(fluidContent.content()));
            outputs.add(NeoForgeEmiStack.of(mapped.getStacks().get(0)).setChance(chance));
        }

        return outputs;
    }
}
