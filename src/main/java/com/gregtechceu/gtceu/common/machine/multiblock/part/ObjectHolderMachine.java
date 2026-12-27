package com.gregtechceu.gtceu.common.machine.multiblock.part;

import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.capability.recipe.IO;
import com.gregtechceu.gtceu.api.machine.feature.IFancyUIMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;
import com.gregtechceu.gtceu.api.machine.multiblock.part.MultiblockPartMachine;
import com.gregtechceu.gtceu.api.machine.trait.notifiable.NotifiableItemStackHandler;
import com.gregtechceu.gtceu.api.multiblock.pattern.PatternState;
import com.gregtechceu.gtceu.api.sync_system.annotations.SaveField;
import com.gregtechceu.gtceu.api.sync_system.annotations.SyncToClient;
import com.gregtechceu.gtceu.api.transfer.item.CustomItemStackHandler;
import com.gregtechceu.gtceu.common.data.item.GTDataComponents;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

import lombok.Getter;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ObjectHolderMachine extends MultiblockPartMachine implements IFancyUIMachine {

    @SaveField
    private final NotifiableItemStackHandler heldItems;
    @Getter
    @SaveField
    @SyncToClient
    private boolean isLocked;

    public ObjectHolderMachine(BlockEntityCreationInfo info) {
        super(info);
        heldItems = attachTrait(new NotifiableItemStackHandler(2, IO.IN, IO.BOTH, ObjectHolderStorage::new));
    }

    public void setLocked(boolean locked) {
        isLocked = locked;
        syncDataHolder.markClientSyncFieldDirty("isLocked");
    }

    public ItemStack getHeldItem(boolean remove) {
        return getHeldItem(0, remove);
    }

    public void setHeldItem(ItemStack heldItem) {
        heldItems.setStackInSlot(0, heldItem);
    }

    public ItemStack getDataItem(boolean remove) {
        return getHeldItem(1, remove);
    }

    public void setDataItem(ItemStack dataItem) {
        heldItems.setStackInSlot(1, dataItem);
    }

    private ItemStack getHeldItem(int slot, boolean remove) {
        ItemStack stackInSlot = heldItems.getStackInSlot(slot);
        if (remove && stackInSlot != ItemStack.EMPTY) {
            heldItems.setStackInSlot(slot, ItemStack.EMPTY);
        }
        return stackInSlot;
    }

    @Override
    @Override
    public com.lowdragmc.lowdraglib.gui.widget.Widget createUIWidget() {
        var group = new com.lowdragmc.lowdraglib.gui.widget.WidgetGroup(0, 0, 130, 75);
        group.addWidget(new com.lowdragmc.lowdraglib.gui.widget.ImageWidget(
                46, 15, 84, 60, com.gregtechceu.gtceu.api.gui.GuiTextures.PROGRESS_BAR_RESEARCH_STATION_BASE));
        group.addWidget(new com.gregtechceu.gtceu.api.gui.widget.BlockableSlotWidget(heldItems.storage, 0, 79, 36)
                .setIsBlocked(this::isLocked)
                .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT,
                        com.gregtechceu.gtceu.api.gui.GuiTextures.RESEARCH_STATION_OVERLAY));
        group.addWidget(new com.gregtechceu.gtceu.api.gui.widget.BlockableSlotWidget(heldItems.storage, 1, 15, 36)
                .setIsBlocked(this::isLocked)
                .setBackground(com.gregtechceu.gtceu.api.gui.GuiTextures.SLOT,
                        com.gregtechceu.gtceu.api.gui.GuiTextures.DATA_ORB_OVERLAY));
        return group;
    }

    @Override
    public void setFrontFacing(Direction frontFacing) {
        super.setFrontFacing(frontFacing);
        var controllers = getControllers();
        for (var controller : controllers) {
            if (controller.isFormed()) {
                PatternState patternState = controller.getPatternState(MultiblockControllerMachine.DEFAULT_STRUCTURE);
                if (!patternState.getState().isValid()) {
                    controller.checkDefaultStructurePattern();
                }
            }
        }
    }

    private class ObjectHolderStorage extends CustomItemStackHandler {

        public ObjectHolderStorage(int size) {
            super(size);
        }

        // only allow a single item, no stack size
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        // prevent extracting the item while running
        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (isLocked()) {
                return ItemStack.EMPTY;
            }
            return super.extractItem(slot, amount, simulate);
        }

        // only allow data items in the second slot, and nothing at all while running
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (isLocked()) {
                return false;
            }
            if (stack.isEmpty()) {
                return true;
            }

            boolean isDataItem = stack.has(GTDataComponents.DATA_ITEM);
            if (slot == 0 && !isDataItem) {
                return true;
            } else return slot == 1 && isDataItem;
        }
    }
}
