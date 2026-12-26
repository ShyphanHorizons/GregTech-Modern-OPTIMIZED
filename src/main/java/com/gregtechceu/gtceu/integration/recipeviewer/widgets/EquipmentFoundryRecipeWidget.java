package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.common.recipe.type.EquipmentFoundryRecipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.items.ItemStackHandler;

import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.jei.IngredientIO;

import java.util.Arrays;
import java.util.List;

public class EquipmentFoundryRecipeWidget extends WidgetGroup {

    private static final int WIDTH = 180;
    private static final int HEIGHT = 220;
    private static final int SLOT_SIZE = 18;
    private static final int MODULE_COLUMNS = 7;

    public EquipmentFoundryRecipeWidget(EquipmentFoundryRecipe recipe) {
        super(0, 0, WIDTH, HEIGHT);
        addIngredient(recipe.getEquipment(), 4, 4, IngredientIO.RENDER_ONLY);
        addIngredient(recipe.getEquipment(), 4, 40, IngredientIO.RENDER_ONLY);
        for (int index = 0; index < recipe.getEntries().size(); index++) {
            int x = 40 + (index % MODULE_COLUMNS) * SLOT_SIZE;
            int y = 4 + (index / MODULE_COLUMNS) * SLOT_SIZE;
            addIngredient(recipe.getEntries().get(index).ingredient(), x, y, IngredientIO.RENDER_ONLY);
        }
    }

    private void addIngredient(Ingredient ingredient, int x, int y, IngredientIO ingredientIO) {
        ItemStack[] choices = Arrays.stream(ingredient.getItems())
                .filter(stack -> stack != null && !stack.isEmpty())
                .map(ItemStack::copy)
                .toArray(ItemStack[]::new);
        if (choices.length == 0) return;

        ItemStackHandler handler = new ItemStackHandler(1);
        handler.setStackInSlot(0, choices[0]);
        SlotWidget slot = new SlotWidget(handler, 0, x, y, false, false)
                .setIngredientIO(ingredientIO)
                .setRecipeViewerIngredients(List.of(choices));
        addWidget(slot);
    }
}
