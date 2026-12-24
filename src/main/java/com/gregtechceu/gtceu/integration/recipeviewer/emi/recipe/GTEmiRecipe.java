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

    @Override
    public int getDisplayWidth() {
        return recipe.recipeType.getUiLayout().getRecipeViewerSize().width;
    }

    @Override
    public int getDisplayHeight() {
        return recipe.recipeType.getUiLayout().getRecipeViewerSize().height;
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        var layout = recipe.recipeType.getUiLayout();
        var itemInputs = recipe.getInputContents(ItemRecipeCapability.CAP);
        var fluidInputs = recipe.getInputContents(FluidRecipeCapability.CAP);
        var itemOutputs = recipe.getOutputContents(ItemRecipeCapability.CAP);
        var fluidOutputs = recipe.getOutputContents(FluidRecipeCapability.CAP);
        for (int i = 0; i < itemInputs.size(); i++) {
            var content = itemInputs.get(i);
            var stacks = ItemRecipeCapability.CAP.of(content.content()).getItems();
            float chance = (float) content.chance() / content.maxChance();
            var alternatives = java.util.Arrays.stream(stacks)
                    .map(stack -> EmiStack.of(stack).setChance(chance)).toList();
            var pos = layout.getSlotPosition(com.gregtechceu.gtceu.api.capability.recipe.IO.IN,
                    ItemRecipeCapability.CAP, i);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(true);
        }
        for (int i = 0; i < fluidInputs.size(); i++) {
            var content = fluidInputs.get(i);
            var stacks = FluidRecipeCapability.CAP.of(content.content()).getFluids();
            float chance = (float) content.chance() / content.maxChance();
            var alternatives = java.util.Arrays.stream(stacks)
                    .map(stack -> NeoForgeEmiStack.of(stack).setChance(chance)).toList();
            var pos = layout.getSlotPosition(com.gregtechceu.gtceu.api.capability.recipe.IO.IN,
                    FluidRecipeCapability.CAP, i);
            widgets.addSlot(EmiIngredient.of(alternatives), pos.x, pos.y).drawBack(true);
        }
        int outputStartX = layout.getOutputStartX();
        for (int i = 0; i < itemOutputs.size(); i++) {
            var content = itemOutputs.get(i);
            var stacks = ItemRecipeCapability.CAP.of(content.content()).getItems();
            float chance = (float) content.chance() / content.maxChance();
            var alternatives = java.util.Arrays.stream(stacks)
                    .map(stack -> EmiStack.of(stack).setChance(chance)).toList();
            var pos = layout.getSlotPosition(com.gregtechceu.gtceu.api.capability.recipe.IO.OUT,
                    ItemRecipeCapability.CAP, i);
            widgets.addSlot(EmiIngredient.of(alternatives), outputStartX + pos.x, pos.y).drawBack(true);
        }
        for (int i = 0; i < fluidOutputs.size(); i++) {
            var content = fluidOutputs.get(i);
            var stacks = FluidRecipeCapability.CAP.of(content.content()).getFluids();
            float chance = (float) content.chance() / content.maxChance();
            var alternatives = java.util.Arrays.stream(stacks)
                    .map(stack -> NeoForgeEmiStack.of(stack).setChance(chance)).toList();
            var pos = layout.getSlotPosition(com.gregtechceu.gtceu.api.capability.recipe.IO.OUT,
                    FluidRecipeCapability.CAP, i);
            widgets.addSlot(EmiIngredient.of(alternatives), outputStartX + pos.x, pos.y).drawBack(true);
        }
        widgets.addFillingArrow(layout.getOutputStartX() - 30, layout.getRecipeViewerProgressY(), recipe.duration);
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
