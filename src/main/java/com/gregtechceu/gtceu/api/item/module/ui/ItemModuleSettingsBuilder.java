package com.gregtechceu.gtceu.api.item.module.ui;

import com.lowdragmc.lowdraglib.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib.gui.texture.TextTexture;
import com.lowdragmc.lowdraglib.gui.widget.ButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;

import net.minecraft.network.chat.Component;

import java.util.function.*;

public final class ItemModuleSettingsBuilder extends WidgetGroup {

    private int currentY = 4;

    public ItemModuleSettingsBuilder() {
        super(0, 0, 176, 160);
    }

    private ItemModuleSettingsBuilder addLabel(Component label) {
        addWidget(new LabelWidget(4, currentY, label.getString()));
        currentY += 18;
        return this;
    }

    public ItemModuleSettingsBuilder custom(Component label, Widget widget) {
        addLabel(label);
        widget.setSelfPosition(new com.lowdragmc.lowdraglib.utils.Position(4, currentY));
        addWidget(widget);
        currentY += Math.max(18, widget.getSize().height + 2);
        return this;
    }

    public ItemModuleSettingsBuilder bool(Component label, BooleanSupplier getter, Consumer<Boolean> setter) {
        addLabel(label);
        addWidget(new ButtonWidget(148, currentY - 18, 20, 16, IGuiTexture.EMPTY, click -> {
            if (!click.isRemote) setter.accept(!getter.getAsBoolean());
        }));
        addWidget(new LabelWidget(126, currentY - 18, () -> getter.getAsBoolean() ? "ON" : "OFF"));
        return this;
    }

    public ItemModuleSettingsBuilder num(Component label, IntSupplier getter, IntConsumer setter, int min, int max) {
        addLabel(label);
        addWidget(new ButtonWidget(112, currentY - 18, 16, 16, new TextTexture("-"), click -> {
            if (!click.isRemote) setter.accept(Math.max(min, getter.getAsInt() - 1));
        }));
        addWidget(new LabelWidget(130, currentY - 18, () -> String.valueOf(getter.getAsInt())));
        addWidget(new ButtonWidget(158, currentY - 18, 16, 16, new TextTexture("+"), click -> {
            if (!click.isRemote) setter.accept(Math.min(max, getter.getAsInt() + 1));
        }));
        return this;
    }

    public ItemModuleSettingsBuilder num(Component label, IntSupplier getter, IntConsumer setter, int min, int max,
                                          String sliderLabel) {
        addLabel(label);
        addWidget(new ButtonWidget(112, currentY - 18, 16, 16, new TextTexture("-"), click -> {
            if (!click.isRemote) setter.accept(Math.max(min, getter.getAsInt() - 1));
        }));
        addWidget(new LabelWidget(130, currentY - 18, () -> sliderLabel.formatted(getter.getAsInt())));
        addWidget(new ButtonWidget(158, currentY - 18, 16, 16, new TextTexture("+"), click -> {
            if (!click.isRemote) setter.accept(Math.min(max, getter.getAsInt() + 1));
        }));
        return this;
    }

    public ItemModuleSettingsBuilder num(Component label, DoubleSupplier getter, DoubleConsumer setter, double min,
                                         double max) {
        return num(label, getter, setter, min, max, "%.2f"::formatted);
    }

    public ItemModuleSettingsBuilder num(Component label, DoubleSupplier getter, DoubleConsumer setter, double min,
                                         double max, DoubleFunction<String> sliderLabel) {
        addLabel(label);
        double step = Math.max((max - min) / 100.0, 0.01);
        addWidget(new ButtonWidget(112, currentY - 18, 16, 16, new TextTexture("-"), click -> {
            if (!click.isRemote) setter.accept(Math.max(min, getter.getAsDouble() - step));
        }));
        addWidget(new LabelWidget(130, currentY - 18,
                () -> sliderLabel.apply(getter.getAsDouble())));
        addWidget(new ButtonWidget(158, currentY - 18, 16, 16, new TextTexture("+"), click -> {
            if (!click.isRemote) setter.accept(Math.min(max, getter.getAsDouble() + step));
        }));
        return this;
    }

    public ItemModuleSettingsBuilder str(Component label, Supplier<String> getter, Consumer<String> setter) {
        addLabel(label);
        addWidget(new LabelWidget(4, currentY - 18, () -> getter.get()));
        return this;
    }

    public ItemModuleSettingsBuilder progress(Component label, DoubleSupplier getter, DoubleFunction<String> rightLabel) {
        addLabel(label);
        addWidget(new LabelWidget(4, currentY - 18, () -> rightLabel.apply(getter.getAsDouble())));
        return this;
    }
}
