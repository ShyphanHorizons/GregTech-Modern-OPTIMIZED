package com.gregtechceu.gtceu.common.machine.trait;

import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.fancy.IFancyConfigurator;

import net.minecraft.network.chat.Component;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

public final class AutoOutputFancyConfigurator implements IFancyConfigurator {

    private final AutoOutputTrait trait;

    public AutoOutputFancyConfigurator(AutoOutputTrait trait) {
        this.trait = trait;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("gtceu.gui.auto_output.title");
    }

    @Override
    public IGuiTexture getIcon() {
        return GuiTextures.TOOL_AUTO_OUTPUT;
    }

    @Override
    public Widget createConfigurator() {
        WidgetGroup group = new WidgetGroup(0, 0, 174, 88);
        group.addWidget(new LabelWidget(8, 6, getTitle().getString()));
        int y = 24;
        if (trait.supportsAutoOutputItems()) {
            group.addWidget(new LabelWidget(8, y, () -> "Items: " + (trait.isAutoOutputItems() ? "ON" : "OFF")));
            group.addWidget(new ButtonWidget(130, y - 2, 36, 18, new TextTexture("Toggle"), click -> {
                if (!click.isRemote) trait.setAllowAutoOutputItems(!trait.isAutoOutputItems());
            }));
            y += 22;
            group.addWidget(
                    new LabelWidget(8, y, () -> "Allow input from item output: " + (trait.allowsItemInputFromOutputSide() ? "ON" : "OFF")));
            group.addWidget(new ButtonWidget(130, y - 2, 36, 18, new TextTexture("Toggle"), click -> {
                if (!click.isRemote) trait.setAllowItemInputFromOutputSide(!trait.allowsItemInputFromOutputSide());
            }));
            y += 22;
        }
        if (trait.supportsAutoOutputFluids()) {
            group.addWidget(new LabelWidget(8, y, () -> "Fluids: " + (trait.isAutoOutputFluids() ? "ON" : "OFF")));
            group.addWidget(new ButtonWidget(130, y - 2, 36, 18, new TextTexture("Toggle"), click -> {
                if (!click.isRemote) trait.setAllowAutoOutputFluids(!trait.isAutoOutputFluids());
            }));
            y += 22;
            group.addWidget(new LabelWidget(8, y,
                    () -> "Allow input from fluid output: " + (trait.allowsFluidInputFromOutputSide() ? "ON" : "OFF")));
            group.addWidget(new ButtonWidget(130, y - 2, 36, 18, new TextTexture("Toggle"), click -> {
                if (!click.isRemote) trait.setAllowFluidInputFromOutputSide(!trait.allowsFluidInputFromOutputSide());
            }));
        }
        return group;
    }
}
