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
    @Override
    public com.lowdragmc.lowdraglib.gui.widget.Widget createUIWidget() {
        int invTier = getTankSize(tier);
        var group = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0,
                18 * (invTier + 1) + 16, 18 * invTier + 16);
        var container = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(
                4, 4, 18 * (invTier + 1) + 8, 18 * invTier + 8);

        int index = 0;
        for (int y = 0; y < invTier; y++) {
            for (int x = 0; x < invTier; x++) {
                container.addWidget(new com.lowdragmc.lowdraglib.gui.widget.SlotWidget(
                        inventory.storage, index++, 4 + x * 18, 4 + y * 18, true, true)
                        .setBackgroundTexture(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT));
            }
        }

        index = 0;
        for (int y = 0; y < invTier; y++) {
            container.addWidget(new com.lowdragmc.lowdraglib.gui.widget.TankWidget(
                    tank, index++, 4 + invTier * 18, 4 + y * 18, true, true)
                    .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.FLUID_SLOT));
        }

        container.setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.BACKGROUND_INVERSE);
        group.addWidget(container);
        return group;
    }
}
