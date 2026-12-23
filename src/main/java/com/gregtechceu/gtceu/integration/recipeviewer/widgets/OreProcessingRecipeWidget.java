package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.data.chemical.material.Material;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

/**
 * Compact LDLib recipe-viewer summary for the ore-processing chain.
 * The full input/output lists remain exposed through GTOreByProduct for JEI/EMI filtering.
 */
public class OreProcessingRecipeWidget extends WidgetGroup {

    public OreProcessingRecipeWidget(Material material) {
        super(0, 0, 176, 166);
        setRecipe(new GTOreByProduct(material));
    }

    public void setRecipe(GTOreByProduct recipe) {
        int y = 4;
        addWidget(new LabelWidget(4, y, "Ore processing chain"));
        y += 14;
        addWidget(new LabelWidget(4, y,
                "Inputs: " + recipe.getItemInputs().size() + " item groups, " + recipe.getFluidInputs().size() + " fluid groups"));
        y += 14;
        addWidget(new LabelWidget(4, y, "Possible outputs: " + recipe.getItemOutputs().stream()
                .filter(stack -> !stack.isEmpty()).count()));
        y += 14;

        for (var entry : recipe.getItemInputs()) {
            if (entry.isEmpty()) continue;
            for (ItemStack stack : entry.getStacks()) {
                if (stack.isEmpty()) continue;
                addWidget(new LabelWidget(8, y, stack.getHoverName().getString()));
                y += 12;
                if (y > 150) return;
                break;
            }
        }
        for (var entry : recipe.getFluidInputs()) {
            if (entry.isEmpty()) continue;
            for (FluidStack stack : entry.getStacks()) {
                if (stack.isEmpty()) continue;
                addWidget(new LabelWidget(8, y, stack.getHoverName().getString()));
                y += 12;
                if (y > 150) return;
                break;
            }
        }
    }
}
