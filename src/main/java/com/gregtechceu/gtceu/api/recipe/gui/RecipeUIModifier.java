package com.gregtechceu.gtceu.api.recipe.gui;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.network.chat.Component;

@FunctionalInterface
public interface RecipeUIModifier {

    void buildRecipeUI(GTRecipe recipe, WidgetGroup widget);

    static RecipeUIModifier textLine(Component text) {
        return (recipe, widget) -> widget.addWidget(new LabelWidget(0, widget.getSize().height, text.getString()));
    }

    default RecipeUIModifier then(RecipeUIModifier... modifiers) {
        return (recipe, widget) -> {
            buildRecipeUI(recipe, widget);
            for (var modifier : modifiers) {
                modifier.buildRecipeUI(recipe, widget);
            }
        };
    }

    static RecipeUIModifier all(RecipeUIModifier... modifiers) {
        return (recipe, widget) -> {
            for (var modifier : modifiers) {
                modifier.buildRecipeUI(recipe, widget);
            }
        };
    }
}
