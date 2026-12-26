package com.gregtechceu.gtceu.integration.recipeviewer.emi.recipe;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.recipe.type.EquipmentFoundryRecipe;
import com.gregtechceu.gtceu.integration.recipeviewer.widgets.EquipmentFoundryRecipeWidget;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

import com.lowdragmc.lowdraglib.emi.ModularEmiRecipe;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;

import java.util.ArrayList;
import java.util.List;

public class GTModuleEMIRecipe extends ModularEmiRecipe<EquipmentFoundryRecipeWidget> {

    public static final EmiRecipeCategory CATEGORY = new EmiRecipeCategory(
            GTCEu.id("equipment_foundry"), EmiStack.of(GTMachines.EQUIPMENT_FOUNDRY.asStack()));

    private final RecipeHolder<EquipmentFoundryRecipe> holder;
    private final EquipmentFoundryRecipe recipe;

    public GTModuleEMIRecipe(RecipeHolder<EquipmentFoundryRecipe> holder) {
        super(() -> new EquipmentFoundryRecipeWidget(holder.value()));
        this.holder = holder;
        this.recipe = holder.value();
    }

    @Override
    public ResourceLocation getId() {
        return holder.id();
    }

    @Override
    public EmiRecipeCategory getCategory() {
        return CATEGORY;
    }

    @Override
    public List<EmiIngredient> getInputs() {
        List<EmiIngredient> ingredients = new ArrayList<>();
        ingredients.add(EmiIngredient.of(recipe.getEquipment()));
        recipe.getEntries().stream().map(EquipmentFoundryRecipe.TierEntry::ingredient)
                .forEach(ingredient -> ingredients.add(EmiIngredient.of(ingredient)));
        return ingredients;
    }

    @Override
    public List<EmiStack> getOutputs() {
        return java.util.Arrays.stream(recipe.getEquipment().getItems())
                .filter(stack -> !stack.isEmpty())
                .map(EmiStack::of)
                .toList();
    }

    @Override
    public List<EmiIngredient> getCatalysts() {
        return List.of(EmiIngredient.of(Ingredient.of(GTMachines.EQUIPMENT_FOUNDRY)));
    }

    @Override
    public int getDisplayWidth() {
        return 180;
    }

    @Override
    public int getDisplayHeight() {
        return 220;
    }

    public static void addRecipes(EmiRegistry registry) {
        registry.getRecipeManager().getAllRecipesFor(GTRecipeTypes.EQUIPMENT_FOUNDRY_RECIPES.get()).stream()
                .map(GTModuleEMIRecipe::new).forEach(registry::addRecipe);
    }
}
