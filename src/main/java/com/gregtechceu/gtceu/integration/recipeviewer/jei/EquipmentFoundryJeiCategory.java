package com.gregtechceu.gtceu.integration.recipeviewer.jei;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.common.data.GTMachines;
import com.gregtechceu.gtceu.common.data.GTRecipeTypes;
import com.gregtechceu.gtceu.common.recipe.type.EquipmentFoundryRecipe;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.List;

public class EquipmentFoundryJeiCategory extends GTJeiSimpleCategory<EquipmentFoundryRecipe> {

    public static final RecipeType<EquipmentFoundryRecipe> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("equipment_foundry"), EquipmentFoundryRecipe.class);

    private static final int SLOT_SIZE = 18;
    private static final int MODULE_COLUMNS = 7;

    public EquipmentFoundryJeiCategory(IJeiHelpers helpers) {
        // The module list is a real slot grid. A taller category prevents the
        // second and subsequent module rows from being clipped by JEI.
        super(helpers, RECIPE_TYPE, Component.translatable("machine.gtceu.equipment_foundry"),
                GTMachines.EQUIPMENT_FOUNDRY.asStack(), 180, 220);
    }

    public static void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(RECIPE_TYPE, Minecraft.getInstance().level.getRecipeManager()
                .getAllRecipesFor(GTRecipeTypes.EQUIPMENT_FOUNDRY_RECIPES.get()).stream()
                .map(holder -> holder.value()).toList());
    }

    public static void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(GTMachines.EQUIPMENT_FOUNDRY.asStack(), RECIPE_TYPE);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, EquipmentFoundryRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 4, 4)
                .addIngredients(recipe.getEquipment());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 4, 40)
                .addIngredients(recipe.getEquipment());

        List<EquipmentFoundryRecipe.TierEntry> entries = recipe.getEntries();
        for (int index = 0; index < entries.size(); index++) {
            int x = 40 + (index % MODULE_COLUMNS) * SLOT_SIZE;
            int y = 4 + (index / MODULE_COLUMNS) * SLOT_SIZE;
            builder.addSlot(RecipeIngredientRole.INPUT, x, y)
                    .addIngredients(entries.get(index).ingredient());
        }
    }
}
