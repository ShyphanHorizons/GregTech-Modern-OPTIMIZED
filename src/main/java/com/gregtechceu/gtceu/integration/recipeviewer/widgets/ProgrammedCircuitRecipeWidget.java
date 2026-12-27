package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.SlotWidget;
import com.gregtechceu.gtceu.common.item.behavior.IntCircuitBehaviour;

import net.neoforged.neoforge.items.ItemStackHandler;

import com.lowdragmc.lowdraglib.gui.widget.ImageWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.lowdragmc.lowdraglib.jei.IngredientIO;

public class ProgrammedCircuitRecipeWidget extends WidgetGroup {

    private static final int CIRCUIT_COUNT = 32;
    private static final int COLUMNS = 8;
    private static final int SLOT_SIZE = 18;

    public ProgrammedCircuitRecipeWidget() {
        super(0, 0, 150, 80);
        setClientSideWidget();
        addWidget(new ImageWidget(39, 0, 36, 36, GuiTextures.SLOT));

        ItemStackHandler circuits = new ItemStackHandler(CIRCUIT_COUNT);
        for (int index = 0; index < CIRCUIT_COUNT; index++) {
            circuits.setStackInSlot(index, IntCircuitBehaviour.stack(index + 1));
            int x = 3 + SLOT_SIZE * (index % COLUMNS);
            int y = SLOT_SIZE * (index / COLUMNS);
            addWidget(new SlotWidget(circuits, index, x, y, false, false)
                    .setIngredientIO(index == CIRCUIT_COUNT - 1 ? IngredientIO.OUTPUT : IngredientIO.BOTH));
        }
    }
}
