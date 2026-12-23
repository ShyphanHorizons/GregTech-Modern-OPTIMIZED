package com.gregtechceu.gtceu.integration.ae2.gui;

import com.gregtechceu.gtceu.integration.ae2.slot.IConfigurableSlotList;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

/**
 * Minimal LDLib 1.x status panel for an ME-configurable part.
 * Configuration itself remains available through the machine's data-stick workflow.
 */
public class AEConfigWidget extends WidgetGroup {

    public AEConfigWidget(IConfigurableSlotList slotList, int slotCount, boolean isFluid) {
        super(0, 0, 146, 40);
        addWidget(new LabelWidget(4, 4, isFluid ? "ME fluid configuration" : "ME item configuration"));
        addWidget(new LabelWidget(4, 20, slotCount + " configurable slots"));
    }
}
