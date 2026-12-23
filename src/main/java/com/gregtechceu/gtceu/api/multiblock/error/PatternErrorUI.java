package com.gregtechceu.gtceu.api.multiblock.error;

import com.lowdragmc.lowdraglib.gui.widget.TextTextureWidget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.network.chat.Component;

@FunctionalInterface
public interface PatternErrorUI {

    void apply(WidgetGroup parent);

    static void addText(WidgetGroup parent, Component component, int y) {
        parent.addWidget(new TextTextureWidget(0, y, 320, 15, component.getString()));
    }
}
