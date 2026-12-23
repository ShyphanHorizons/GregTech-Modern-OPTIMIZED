package com.gregtechceu.gtceu.integration.recipeviewer.widgets;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.common.item.behavior.IntCircuitBehaviour;

import net.neoforged.neoforge.items.ItemStackHandler;

import com.lowdragmc.lowdraglib.gui.texture.GuiTextureGroup;
import com.lowdragmc.lowdraglib.gui.widget.SlotWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

public class ProgrammedCircuitRecipeWidget extends WidgetGroup {

    public ProgrammedCircuitRecipeWidget() {
        super(0, 0, 150, 80);
        ItemStackHandler circuits = new ItemStackHandler(32);
        for (int i = 0; i < 32; i++) {
            circuits.setStackInSlot(i, IntCircuitBehaviour.stack(i + 1));
            int x = 4 + (i % 8) * 18;
            int y = 4 + (i / 8) * 18;
            addWidget(new SlotWidget(circuits, i, x, y, true, false)
                    .setBackgroundTexture(new GuiTextureGroup(GuiTextures.SLOT)));
        }
    }
}
