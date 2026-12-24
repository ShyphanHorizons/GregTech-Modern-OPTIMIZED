package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;
import com.gregtechceu.gtceu.integration.recipeviewer.entry.item.ItemEntryList;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import java.util.ArrayList;
import java.util.List;

public class OreProcessingRecipeWidget extends WidgetGroup {

    private static final int WIDTH = 176;
    private static final int INPUT_COLUMNS = 2;
    private static final int OUTPUT_COLUMNS = 3;
    private static final int STEP = 24;

    public OreProcessingRecipeWidget(Material material) {
        this(new GTOreByProduct(material));
    }

    private OreProcessingRecipeWidget(GTOreByProduct recipe) {
        super(0, 0, WIDTH, calculateHeight(recipe));
        setRecipe(recipe);
    }

    private static List<ItemStack> flattenItems(List<ItemEntryList> itemInputs) {
        List<ItemStack> result = new ArrayList<>();
        itemInputs.forEach(list -> {
            if (list != null && !list.isEmpty()) {
                for (ItemStack stack : list.getStacks()) {
                    if (stack != null && !stack.isEmpty()) result.add(stack);
                }
            }
        });
        return result;
    }

    private static int calculateHeight(GTOreByProduct recipe) {
        int inputRows = rows(flattenItems(recipe.getItemInputs()).size(), INPUT_COLUMNS);
        int outputRows = rows(recipe.getItemOutputs().stream().filter(stack -> !stack.isEmpty()).toList().size(),
                OUTPUT_COLUMNS);
        int fluidRows = rows(recipe.getFluidInputs().stream()
                .mapToInt(list -> list == null || list.isEmpty() ? 0 : list.getStacks().size()).sum(), 1);
        return Math.max(100, 38 + Math.max(Math.max(inputRows, outputRows), fluidRows) * STEP);
    }

    private static int rows(int count, int columns) {
        return Math.max(1, (count + columns - 1) / columns);
    }

    public void setRecipe(GTOreByProduct recipe) {
        addWidget(new LabelWidget(4, 4, "Ore processing chain"));
        List<ItemStack> inputs = flattenItems(recipe.getItemInputs());
        List<ItemStack> outputs = recipe.getItemOutputs().stream().filter(stack -> !stack.isEmpty()).toList();

        addWidget(new LabelWidget(4, 20, "Item inputs"));
        for (int index = 0; index < inputs.size(); index++) {
            int x = 4 + (index % INPUT_COLUMNS) * STEP;
            int y = 34 + (index / INPUT_COLUMNS) * STEP;
            addWidget(new ImageWidget(x, y, 16, 16, new ItemStackTexture(inputs.get(index))));
        }

        addWidget(new LabelWidget(58, 20, "Fluid inputs"));
        int fluidIndex = 0;
        int fluidY = 34;
        for (var entry : recipe.getFluidInputs()) {
            if (entry == null || entry.isEmpty()) continue;
            for (FluidStack stack : entry.getStacks()) {
                if (stack == null || stack.isEmpty()) continue;
                int x = 58;
                int y = fluidY + fluidIndex * 12;
                addWidget(new LabelWidget(x, y, stack.getHoverName().getString()));
                fluidIndex++;
            }
        }

        addWidget(new LabelWidget(112, 20, "Outputs"));
        for (int index = 0; index < outputs.size(); index++) {
            int x = 112 + (index % OUTPUT_COLUMNS) * STEP;
            int y = 34 + (index / OUTPUT_COLUMNS) * STEP;
            addWidget(new ImageWidget(x, y, 16, 16, new ItemStackTexture(outputs.get(index))));
        }
    }
}
