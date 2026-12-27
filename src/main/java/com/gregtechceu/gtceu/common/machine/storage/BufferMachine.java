package com.gregtechceu.gtceu.common.machine.storage;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.TieredMachine;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableFluidTank;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.common.machine.trait.AutoOutputTrait;

import lombok.Getter;

import java.util.List;

public class BufferMachine extends TieredMachine implements IFancyUIMachine {

    public static final int TANK_SIZE = 64000;

    @SaveField
    @Getter
    protected final NotifiableItemStackHandler inventory;

    @SaveField
    @Getter
    protected final NotifiableFluidTank tank;
    @SaveField
    @SyncToClient
    public final AutoOutputTrait autoOutput;

    public BufferMachine(BlockEntityCreationInfo info, int tier) {
        super(info, tier);
        this.inventory = attachTrait(new NotifiableItemStackHandler(getInventorySize(tier), IO.BOTH));
        this.tank = attachTrait(new NotifiableFluidTank(getTankSize(tier), TANK_SIZE, IO.BOTH));
        this.autoOutput = attachTrait(new AutoOutputTrait(List.of(inventory), List.of(tank)));
    }

    ////////////////////////////////
    // ***** Initialization ******//
    ////////////////////////////////

    public static int getInventorySize(int tier) {
        return (int) Math.pow(tier + 2, 2);
    }

    public static int getTankSize(int tier) {
        return tier + 2;
    }

    @Override
    public com.lowdragmc.lowdraglib.gui.widget.Widget createUIWidget() {
        int columns = Math.max(1, (int) Math.ceil(Math.sqrt(inventory.getSlots())));
        int rows = (inventory.getSlots() + columns - 1) / columns;
        int width = 30 + columns * 18;
        int height = 42 + Math.max(rows, tank.getTanks()) * 18;
        var group = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0, width, height);
        for (int i = 0; i < inventory.getSlots(); i++) {
            group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.SlotWidget(inventory.storage, i,
                    4 + (i % columns) * 18, 4 + (i / columns) * 18)
                    .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT));
        }
        for (int i = 0; i < tank.getTanks(); i++) {
            group.addWidget(new com.gregtechceu.gtceu.api.gui.widget.TankWidget(tank, i,
                    4 + columns * 18 + 4, 4 + i * 18, true, true));
        }
        return group;
    }
}
