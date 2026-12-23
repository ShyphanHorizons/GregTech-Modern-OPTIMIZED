package com.gregtechceu.gtceu.api.machine.multiblock;

import com.lowdragmc.lowdraglib.gui.widget.Widget;

import java.util.Collections;
import java.util.List;

@FunctionalInterface
public interface AdditionalDisplayWidgetProvider {

    AdditionalDisplayWidgetProvider DEFAULT = machine -> Collections.emptyList();

    List<Widget> getAdditionalWidgets(MultiblockControllerMachine machine);
}
