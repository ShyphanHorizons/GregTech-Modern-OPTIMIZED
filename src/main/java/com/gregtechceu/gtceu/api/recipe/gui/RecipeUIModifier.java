package com.gregtechceu.gtceu.api.recipe.gui;

import com.gregtechceu.gtceu.api.recipe.GTRecipe;

import net.minecraft.network.chat.Component;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

@FunctionalInterface
public interface RecipeUIModifier {

    void buildRecipeUI(GTRecipe recipe, WidgetGroup widget);

    static RecipeUIModifier textLine(Component text) {
        return (recipe, widget) -> {
            int y = widget.getSize().height;
            widget.addWidget(new LabelWidget(0, y, text.getString()));
            widget.setSize(new com.lowdragmc.lowdraglib.utils.Size(widget.getSize().width, y + 10));
        };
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
