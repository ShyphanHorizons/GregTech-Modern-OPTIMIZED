package com.gregtechceu.gtceu.integration.ae2.machine.feature.multiblock;

import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.gui.GuiTextures;
import com.gregtechceu.gtceu.api.gui.widget.IntInputWidget;
import com.gregtechceu.gtceu.api.gui.widget.ToggleButtonWidget;
import com.lowdragmc.lowdraglib.gui.widget.LabelWidget;
import com.lowdragmc.lowdraglib.gui.widget.Widget;
import com.lowdragmc.lowdraglib.gui.widget.WidgetGroup;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.integration.ae2.slot.IConfigurableSlotList;

import appeng.api.stacks.GenericStack;
import org.jetbrains.annotations.Nullable;

public interface IMEStockingPart extends IAutoPullPart, IFancyUIMachine {

    default void addedToController(MultiblockControllerMachine controller, String name) {
        // ensure that no other stocking bus on this multiblock is configured to hold the same item.
        // that we have in our own bus.
        setAutoPullTest(stack -> !this.testConfiguredInOtherPart(stack));
        // also ensure that our current config is valid given other inputs
        // wait for 1 tick
        // we should not access the part list at this time
        controller.scheduleForNextServerTick(this::validateConfig);
    }

    default void removedFromController(MultiblockControllerMachine controller) {
        setAutoPullTest($ -> false);
        if (isAutoPull()) {
            getSlotList().clearInventory(0);
        }
    }

    IConfigurableSlotList getSlotList();

    /**
     * @return True if the passed stack is found as a configuration in any other stocking buses on the multiblock.
     */
    boolean testConfiguredInOtherPart(@Nullable GenericStack config);

    /**
     * Test for if any of our configured items are in another stocking bus on the multi
     * we are attached to. Prevents dupes in certain situations.
     */
    default void validateConfig() {
        var slots = getSlotList();
        for (int i = 0; i < slots.getConfigurableSlots(); i++) {
            var slot = slots.getConfigurableSlot(i);
            if (slot.getConfig() != null) {
                GenericStack configuredStack = slot.getConfig();
                if (testConfiguredInOtherPart(configuredStack)) {
                    slot.setConfig(null);
                    slot.setStock(null);
                }
            }
        }
    }

    int getMinStackSize();

    void setMinStackSize(int newSize);

    int getTicksPerCycle();

    void setTicksPerCycle(int newSize);

    @Override
    default Widget createUIWidget() {
        WidgetGroup group = new WidgetGroup(0, 0, 176, 112);
        group.addWidget(new ToggleButtonWidget(4, 4, 20, 20, GuiTextures.TOGGLE_BUTTON_BACK,
                this::isAutoPull, this::setAutoPull));
        group.addWidget(new LabelWidget(28, 8, () -> "Auto pull: " + (isAutoPull() ? "enabled" : "disabled")));
        group.addWidget(new LabelWidget(4, 32, "Minimum stock size"));
        group.addWidget(new IntInputWidget(4, 46, 168, 20, this::getMinStackSize,
                value -> setMinStackSize(Math.max(1, value))));
        group.addWidget(new LabelWidget(4, 72, "Ticks per cycle"));
        group.addWidget(new IntInputWidget(4, 86, 168, 20, this::getTicksPerCycle,
                value -> setTicksPerCycle(Math.max(1, Math.min(200, value)))));
        return group;
    }
}
