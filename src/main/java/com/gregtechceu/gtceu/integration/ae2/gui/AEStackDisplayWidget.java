package com.gregtechceu.gtceu.integration.ae2.gui;

import appeng.api.stacks.GenericStack;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import java.util.List;

/** LDLib 1.x display for one entry in an ME output buffer. */
public class AEStackDisplayWidget extends WidgetGroup {

    public AEStackDisplayWidget(List<GenericStack> source, int index) {
        super(0, 0, 160, 18);
        if (index >= 0 && index < source.size()) {
            GenericStack stack = source.get(index);
            addWidget(new LabelWidget(2, 2, () -> stack.what().getDisplayName().getString() + " x" + stack.amount()));
        }
    }
}
