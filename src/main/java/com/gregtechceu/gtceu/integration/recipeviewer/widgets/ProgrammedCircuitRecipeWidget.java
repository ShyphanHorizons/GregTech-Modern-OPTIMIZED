package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.common.item.behavior.IntCircuitBehaviour;

import net.neoforged.neoforge.items.ItemStackHandler;

import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

public class ProgrammedCircuitRecipeWidget extends WidgetGroup {

    private static final int CIRCUT_COUNT = 33;
    private static final int COLUMNS = 11;
    private static final int SLOT_SIZE = 18;

    public ProgrammedCircuitRecipeWidget() {
        super(0, 0, 4 + COLUMNS * SLOT_SIZE, 4 + 3 * SLOT_SIZE);
        ItemStackHandler circuits = new ItemStackHandler(CIRCUT_COUNT);
        for (int circuit = 0; circuit < CIRCUT_COUNT; circuit++) {
            circuits.setStackInSlot(circuit, IntCircuitBehaviour.stack(circuit));
            int x = 4 + (circuit % COLUMNS) * SLOT_SIZE;
            int y = 4 + (circuit / COLUMNS) * SLOT_SIZE;
            addWidget(new SlotWidget(circuits, circuit, x, y, true, false)
                    .setBackgroundTexture(new GuiTextureGroup(GuiTextures.SLOT)));
        }
    }
}
