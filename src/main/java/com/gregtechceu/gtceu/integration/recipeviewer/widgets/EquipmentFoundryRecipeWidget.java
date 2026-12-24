package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.common.recipe.type.EquipmentFoundryRecipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

public class EquipmentFoundryRecipeWidget extends WidgetGroup {

    private static final int WIDTH = 180;
    private static final int HEIGHT = 220;
    private static final int SLOT_SIZE = 18;
    private static final int MODULE_COLUMNS = 7;

    public EquipmentFoundryRecipeWidget(EquipmentFoundryRecipe recipe) {
        super(0, 0, WIDTH, HEIGHT);
        addIngredient(recipe.getEquipment(), 4, 4);
        addIngredient(recipe.getEquipment(), 4, 40);
        for (int index = 0; index < recipe.getEntries().size(); index++) {
            int x = 40 + (index % MODULE_COLUMNS) * SLOT_SIZE;
            int y = 4 + (index / MODULE_COLUMNS) * SLOT_SIZE;
            addIngredient(recipe.getEntries().get(index).ingredient(), x, y);
        }
    }

    private void addIngredient(Ingredient ingredient, int x, int y) {
        ItemStack[] choices = ingredient.getItems();
        if (choices.length == 0 || choices[0].isEmpty()) return;
        ImageWidget slot = new ImageWidget(x, y, 18, 18, new ItemStackTexture(choices[0]));
        slot.setHoverTooltips(choices[0].getHoverName());
        addWidget(slot);
    }
}
