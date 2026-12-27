package com.gregtechceu.gtceu.common.data.machines;

import com.gregtechceu.gtceu.GTCEu;
import com.gregtechceu.gtceu.api.gui.editor.EditableMachineUI;

import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

/** Default LDLib 1.x single-block machine UI template. */
public final class GTSingleblockMachineUIs {

    private GTSingleblockMachineUIs() {}

    public static final EditableMachineUI GENERAL_MACHINE = new EditableMachineUI(
            "machine",
            GTCEu.id("general_machine"),
            () -> new WidgetGroup(0, 0, 176, 28),
            (group, machine) -> group.addWidget(new LabelWidget(4, 4,
                    () -> machine.getDefinition().asStack().getHoverName().getString())));
}
