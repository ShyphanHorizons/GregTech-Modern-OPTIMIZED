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

import java.util.stream.IntStream;

public class ProgrammedCircuitJeiCategory extends GTJeiSimpleCategory<Object> {

    public static final RecipeType<Object> RECIPE_TYPE = new RecipeType<>(
            GTCEu.id("programmed_circuit"), Object.class);

    public ProgrammedCircuitJeiCategory(IJeiHelpers helpers) {
        super(helpers, RECIPE_TYPE, Component.translatable("recipeviewer.gtceu.category.programmed_circuit"),
                GTItems.PROGRAMMED_CIRCUIT.asStack(), 250, 250);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Object recipe, IFocusGroup focuses) {
        IntStream.range(0, 33).mapToObj(IntCircuitBehaviour::stack)
                .forEach(stack -> builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT)
                        .addIngredient(VanillaTypes.ITEM_STACK, stack));
    }
}
