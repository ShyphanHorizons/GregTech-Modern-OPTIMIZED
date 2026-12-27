package com.gregtechceu.gtceu.integration.recipeviewer.jei;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.common.data.GTItems;
import com.gregtechceu.gtceu.common.item.behavior.IntCircuitBehaviour;

import net.minecraft.network.chat.Component;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IJeiHelpers;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;

public class ProgrammedCircuitJeiCategory extends GTJeiSimpleCategory<Object> {

    public static final RecipeType<Object> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("programmed_circuit"), Object.class);
    private static final int CIRCUIT_COUNT = 32;
    private static final int COLUMNS = 8;
    private static final int SLOT_SIZE = 18;

    public ProgrammedCircuitJeiCategory(IJeiHelpers helpers) {
        super(helpers, RECIPE_TYPE, Component.translatable("recipeviewer.gtceu.category.programmed_circuit"),
                GTItems.PROGRAMMED_CIRCUIT.asStack(), 150, 80);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Object recipe, IFocusGroup focuses) {
        for (int circuit = 0; circuit < CIRCUIT_COUNT; circuit++) {
            int x = 3 + (circuit % COLUMNS) * SLOT_SIZE;
            int y = (circuit / COLUMNS) * SLOT_SIZE;
            RecipeIngredientRole role = circuit == CIRCUIT_COUNT - 1 ?
                    RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT;
            builder.addSlot(role, x, y)
                    .addIngredient(VanillaTypes.ITEM_STACK, IntCircuitBehaviour.stack(circuit + 1));
        }
    }
}
